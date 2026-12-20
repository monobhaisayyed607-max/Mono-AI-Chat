package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.VoiceLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"
private const val COMPLETE_SILENCE_MS = 3000L
private const val POSSIBLY_COMPLETE_SILENCE_MS = 2500L

class VoiceController(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    private var isTtsInitializing = false
    private var activeUtterances = 0
    private var onTtsFinishedCallback: (() -> Unit)? = null

    fun setOnTtsFinishedListener(listener: (() -> Unit)?) {
        onTtsFinishedCallback = listener
    }
    private val pendingSpeechQueue = ArrayDeque<PendingUtterance>()

    private data class PendingUtterance(
        val text: String,
        val preferredLanguage: VoiceLanguage,
        val flushExisting: Boolean,
    )

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isProcessingSpeech = MutableStateFlow(false)
    val isProcessingSpeech: StateFlow<Boolean> = _isProcessingSpeech.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _speechEnergy = MutableStateFlow(0f)
    val speechEnergy: StateFlow<Float> = _speechEnergy.asStateFlow()

    private var lastRangePulseTimeMs = 0L
    private var isDecayLoopRunning = false
    private var isFallbackInFlight = false

    private enum class HapticType {
        START,
        STOP,
        TICK,
    }

    private var lastPulseHapticTimeMs = 0L

    private fun performHaptic(type: HapticType) {
        try {
            val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vibratorManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    val effect = when (type) {
                        HapticType.START -> VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE)
                        HapticType.STOP -> VibrationEffect.createOneShot(25L, 100)
                        HapticType.TICK -> VibrationEffect.createOneShot(8L, 35)
                    }
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(25L)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Haptic feedback error", e)
        }
    }

    private val speechDecayRunnable = object : Runnable {
        override fun run() {
            if (!_isSpeaking.value) {
                _speechEnergy.value = 0f
                isDecayLoopRunning = false
                return
            }
            val now = android.os.SystemClock.uptimeMillis()
            val timeSincePulse = now - lastRangePulseTimeMs
            val decayed = (_speechEnergy.value * 0.85f)
            // Keep a gentle syllable cadence fallback if engine doesn't emit onRangeStart frequently
            val cadenceFloor = if (timeSincePulse > 260L) {
                0.28f + 0.20f * kotlin.math.abs(kotlin.math.sin(now * 0.011)).toFloat()
            } else {
                0.24f
            }
            _speechEnergy.value = maxOf(decayed, cadenceFloor).coerceIn(0f, 1f)
            mainHandler.postDelayed(this, 32L)
        }
    }

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechError: ((String) -> Unit)? = null
    private var onLaunchRecognizerFallback: ((Intent) -> Unit)? = null

    init {
        initTextToSpeech()
    }

    private fun startSpeechDecayLoop() {
        if (!isDecayLoopRunning) {
            isDecayLoopRunning = true
            mainHandler.post(speechDecayRunnable)
        }
    }

    private fun stopSpeechDecayLoop() {
        isDecayLoopRunning = false
        mainHandler.removeCallbacks(speechDecayRunnable)
        _speechEnergy.value = 0f
    }

    private fun initTextToSpeech() {
        if (isTtsInitialized || isTtsInitializing) return
        isTtsInitializing = true
        tts = TextToSpeech(appContext) { status ->
            mainHandler.post {
                isTtsInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@post
                    isTtsInitialized = true
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    engine.setSpeechRate(1.02f)
                    engine.setPitch(1.0f)
                    applyTtsLocale("", VoiceLanguage.HINGLISH)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                if (activeUtterances == 0) {
                                    activeUtterances = 1
                                }
                                _isSpeaking.value = true
                                lastRangePulseTimeMs = android.os.SystemClock.uptimeMillis()
                                _speechEnergy.value = 0.72f
                                startSpeechDecayLoop()
                            }
                        }

                        override fun onRangeStart(
                            utteranceId: String?,
                            start: Int,
                            end: Int,
                            frame: Int,
                        ) {
                            mainHandler.post {
                                if (_isSpeaking.value) {
                                    lastRangePulseTimeMs = android.os.SystemClock.uptimeMillis()
                                    val spanBoost = ((end - start).coerceIn(1, 10) / 10f) * 0.28f
                                    _speechEnergy.value = (0.72f + spanBoost).coerceIn(0.4f, 1f)
                                }
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                activeUtterances = (activeUtterances - 1).coerceAtLeast(0)
                                if (activeUtterances == 0) {
                                    _isSpeaking.value = false
                                    stopSpeechDecayLoop()
                                    onTtsFinishedCallback?.invoke()
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                activeUtterances = (activeUtterances - 1).coerceAtLeast(0)
                                if (activeUtterances == 0) {
                                    _isSpeaking.value = false
                                    stopSpeechDecayLoop()
                                }
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            Log.e(TAG, "TextToSpeech utterance error=$errorCode id=$utteranceId")
                            mainHandler.post {
                                activeUtterances = (activeUtterances - 1).coerceAtLeast(0)
                                if (activeUtterances == 0) {
                                    _isSpeaking.value = false
                                    stopSpeechDecayLoop()
                                }
                            }
                        }
                    })
                    Log.d(TAG, "TextToSpeech initialized successfully. defaultEngine=${engine.defaultEngine}")
                    flushPendingSpeechQueue()
                } else {
                    isTtsInitialized = false
                    pendingSpeechQueue.clear()
                    Log.e(TAG, "TextToSpeech initialization failed with status=$status")
                }
            }
        }
    }

    private fun buildSpeechParams(): Bundle {
        return Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC.toString())
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
    }

    private fun flushPendingSpeechQueue() {
        while (pendingSpeechQueue.isNotEmpty()) {
            val next = pendingSpeechQueue.removeFirst()
            performSpeak(next.text, next.preferredLanguage, next.flushExisting)
        }
    }

    private fun performSpeak(
        cleanedText: String,
        preferredLanguage: VoiceLanguage,
        flushExisting: Boolean,
    ) {
        val engine = tts ?: return
        applyTtsLocale(cleanedText, preferredLanguage)
        val queueMode = if (flushExisting || activeUtterances == 0) {
            TextToSpeech.QUEUE_FLUSH
        } else {
            TextToSpeech.QUEUE_ADD
        }
        if (queueMode == TextToSpeech.QUEUE_FLUSH) {
            activeUtterances = 0
        }
        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(cleanedText, queueMode, buildSpeechParams(), utteranceId)
        if (result == TextToSpeech.SUCCESS) {
            activeUtterances++
            _isSpeaking.value = true
            lastRangePulseTimeMs = android.os.SystemClock.uptimeMillis()
            _speechEnergy.value = 0.72f
            startSpeechDecayLoop()
        } else {
            Log.e(TAG, "tts.speak returned ERROR ($result) for utteranceId=$utteranceId")
            if (activeUtterances == 0) {
                _isSpeaking.value = false
                stopSpeechDecayLoop()
            }
        }
    }


    fun startListening(
        preferredLanguage: VoiceLanguage,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        mainHandler.post {
            val hasRecordPermission = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasRecordPermission) {
                _isListening.value = false
                _isProcessingSpeech.value = false
                onError("Microphone permission is required for voice input.")
                return@post
            }

            stopSpeakingInternal()
            onFinalTranscript = onResult
            onSpeechError = onError

            val primaryTag = when (preferredLanguage) {
                VoiceLanguage.HINDI -> "hi-IN"
                VoiceLanguage.HINGLISH, VoiceLanguage.ENGLISH -> "en-IN"
            }
            val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, primaryTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                    COMPLETE_SILENCE_MS,
                )
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                    POSSIBLY_COMPLETE_SILENCE_MS,
                )
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf("hi-IN", "en-IN"))
            }

            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                Log.w(TAG, "SpeechRecognizer service unavailable.")
                _isListening.value = false
                _isProcessingSpeech.value = false
                onError("Speech recognition is unavailable on this device.")
                return@post
            }

            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _isProcessingSpeech.value = false
                        _partialTranscript.value = ""
                        _rmsLevel.value = 0.15f
                        performHaptic(HapticType.START)
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                        _isProcessingSpeech.value = false
                        _rmsLevel.value = 0.35f
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 14f).coerceIn(0.08f, 1f)
                        _rmsLevel.value = normalized
                        if (normalized > 0.62f) {
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - lastPulseHapticTimeMs > 280L) {
                                lastPulseHapticTimeMs = now
                                performHaptic(HapticType.TICK)
                            }
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _isProcessingSpeech.value = true
                        _rmsLevel.value = 0.1f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _isProcessingSpeech.value = false
                        _rmsLevel.value = 0f
                        performHaptic(HapticType.STOP)

                        val bufferedPartial = _partialTranscript.value.trim()
                        if (bufferedPartial.isNotEmpty()) {
                            _partialTranscript.value = ""
                            onFinalTranscript?.invoke(bufferedPartial)
                            return
                        }

                        when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                                // Automatically reset mic back to ready cleanly without flashing error banners
                                _partialTranscript.value = ""
                            }
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                onSpeechError?.invoke("Microphone permission is required for voice input.")
                            }
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                                onSpeechError?.invoke("Network error during voice recognition. Check your connection.")
                            }
                            else -> {
                                _partialTranscript.value = ""
                            }
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _isProcessingSpeech.value = false
                        _rmsLevel.value = 0f
                        performHaptic(HapticType.STOP)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull()?.trim()
                            ?.ifEmpty { _partialTranscript.value.trim() }
                            .orEmpty()
                        _partialTranscript.value = ""
                        if (best.isNotEmpty()) {
                            onFinalTranscript?.invoke(best)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                _isListening.value = true
                _isProcessingSpeech.value = false
                recognizer.startListening(recognizerIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _isListening.value = false
                _isProcessingSpeech.value = false
                _rmsLevel.value = 0f
                performHaptic(HapticType.STOP)
                onError("Failed to start voice recognition: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.w(TAG, "stopListening error", e)
            }
            _isListening.value = false
            _isProcessingSpeech.value = false
            _rmsLevel.value = 0f
            performHaptic(HapticType.STOP)
        }
    }

    fun speakImmediate(text: String, preferredLanguage: VoiceLanguage) {
        val cleaned = cleanTextForSpeech(text)
        if (cleaned.isBlank()) return
        mainHandler.post {
            if (tts == null) {
                initTextToSpeech()
            }
            if (!isTtsInitialized) {
                pendingSpeechQueue.clear()
                pendingSpeechQueue.addLast(
                    PendingUtterance(cleaned, preferredLanguage, flushExisting = true),
                )
                return@post
            }
            performSpeak(cleaned, preferredLanguage, flushExisting = true)
        }
    }

    fun enqueueSpeechChunk(text: String, preferredLanguage: VoiceLanguage) {
        val cleaned = cleanTextForSpeech(text)
        if (cleaned.isBlank()) return
        mainHandler.post {
            if (tts == null) {
                initTextToSpeech()
            }
            if (!isTtsInitialized) {
                pendingSpeechQueue.addLast(
                    PendingUtterance(cleaned, preferredLanguage, flushExisting = false),
                )
                return@post
            }
            performSpeak(cleaned, preferredLanguage, flushExisting = false)
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
        }
    }

    private fun stopSpeakingInternal() {
        pendingSpeechQueue.clear()
        activeUtterances = 0
        _isSpeaking.value = false
        stopSpeechDecayLoop()
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "tts.stop error", e)
        }
    }

    private fun applyTtsLocale(text: String, preferredLanguage: VoiceLanguage) {
        val engine = tts ?: return
        val hasDevanagari = text.any { ch -> ch in '\u0900'..'\u097F' }
        val candidates = if (hasDevanagari || preferredLanguage == VoiceLanguage.HINDI) {
            listOf(Locale("hi", "IN"), Locale("en", "IN"), Locale.US, Locale.ENGLISH, Locale.getDefault())
        } else {
            listOf(Locale("en", "IN"), Locale("hi", "IN"), Locale.US, Locale.ENGLISH, Locale.getDefault())
        }

        for (candidate in candidates) {
            val availability = engine.isLanguageAvailable(candidate)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                val setResult = engine.setLanguage(candidate)
                if (setResult != TextToSpeech.LANG_MISSING_DATA &&
                    setResult != TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    return
                }
            }
        }
        Log.w(TAG, "Preferred TTS locales unavailable ($candidates); using engine default.")
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        mainHandler.post {
            if (isTtsInitialized) {
                applyTtsLocale("", language)
            }
        }
    }

    internal fun cleanTextForSpeech(raw: String): String {
        val markdownStripped = raw
            .replace(Regex("```[\\s\\S]*?```"), " code snippet ")
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
            .replace(Regex("[*_`#~>]"), "")

        val sb = StringBuilder(markdownStripped.length)
        var i = 0
        while (i < markdownStripped.length) {
            val cp = markdownStripped.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (!isEmojiOrPictograph(cp)) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }

        return sb.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isEmojiOrPictograph(cp: Int): Boolean {
        return cp == 0xFE0E ||
            cp == 0xFE0F ||
            cp == 0x200D ||
            cp == 0x20E3 ||
            cp in 0x1F000..0x1FAFF ||
            cp in 0x2600..0x27BF ||
            cp in 0x1F1E6..0x1F1FF ||
            cp in 0x1F3FB..0x1F3FF ||
            Character.getType(cp) == Character.OTHER_SYMBOL.toInt()
    }

    fun release() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
            stopSpeakingInternal()
            try {
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = null
            isTtsInitialized = false
            isTtsInitializing = false
        }
    }
}
