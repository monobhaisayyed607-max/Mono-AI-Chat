package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.data.MonoSettings
import com.example.data.SettingsRepository
import com.example.data.VoiceLanguage
import com.example.ui.components.AssistantOverlay
import kotlinx.coroutines.launch
import com.example.ui.theme.MonoAiTheme
import com.example.voice.VoiceController

class AssistantOverlayActivity : ComponentActivity() {

    private var voiceController: VoiceController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val settingsRepository = SettingsRepository(applicationContext)

        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = MonoSettings(),
            )
            val controller = remember {
                VoiceController(applicationContext).also { voiceController = it }
            }

            val isListening by controller.isListening.collectAsStateWithLifecycle()
            val isProcessing by controller.isProcessingSpeech.collectAsStateWithLifecycle()
            val partialTranscript by controller.partialTranscript.collectAsStateWithLifecycle()
            val rmsLevel by controller.rmsLevel.collectAsStateWithLifecycle()

            var hasMicPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(
                        this@AssistantOverlayActivity,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED,
                )
            }
            var finalTranscript by remember { mutableStateOf("") }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            val scope = rememberCoroutineScope()
            var selectedLanguage by remember(settings.voiceLanguage) {
                mutableStateOf(settings.voiceLanguage)
            }

            val startHeadlessListeningWithLanguage: (VoiceLanguage) -> Unit = { lang ->
                errorMessage = null
                finalTranscript = ""
                controller.startListening(
                    preferredLanguage = lang,
                    onResult = { transcript ->
                        finalTranscript = transcript
                    },
                    onError = { message ->
                        errorMessage = message
                    },
                )
            }

            val startHeadlessListening: () -> Unit = {
                startHeadlessListeningWithLanguage(selectedLanguage)
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasMicPermission = granted
                if (granted) {
                    startHeadlessListening()
                } else {
                    errorMessage = "Microphone permission is required for voice input."
                }
            }

            LaunchedEffect(Unit) {
                if (hasMicPermission) {
                    startHeadlessListening()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    controller.release()
                    voiceController = null
                }
            }

            MonoAiTheme(darkTheme = settings.isDarkTheme) {
                AssistantOverlay(
                    isListening = isListening,
                    isProcessing = isProcessing,
                    hasMicPermission = hasMicPermission,
                    partialTranscript = partialTranscript,
                    finalTranscript = finalTranscript,
                    errorMessage = errorMessage,
                    rmsLevel = rmsLevel,
                    glowOnTouchEnabled = settings.glowOnTouchEnabled,
                    glowIntensityMode = settings.glowIntensityMode,
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = { newLang ->
                        selectedLanguage = newLang
                        controller.setVoiceLanguage(newLang)
                        scope.launch {
                            settingsRepository.updateVoiceLanguage(newLang)
                        }
                        if (isListening && hasMicPermission) {
                            startHeadlessListeningWithLanguage(newLang)
                        }
                    },
                    onToggleListening = {
                        if (isListening) {
                            controller.stopListening()
                        } else if (hasMicPermission) {
                            startHeadlessListening()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onRequestMicPermission = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onExpandToChat = { transcript ->
                        controller.stopListening()
                        openMainChat(transcript)
                    },
                    onSubmitText = { typedPrompt ->
                        controller.stopListening()
                        openMainChat(typedPrompt)
                    },
                    onDismiss = {
                        controller.stopListening()
                        finishWithNoFlash()
                    },
                )
            }
        }
    }

    private fun openMainChat(transcript: String?) {
        val chatIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            if (!transcript.isNullOrBlank()) {
                putExtra(EXTRA_ASSISTANT_TRANSCRIPT, transcript)
            }
        }
        startActivity(chatIntent)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun finishWithNoFlash() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        voiceController?.release()
        voiceController = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ASSISTANT_TRANSCRIPT = "extra_assistant_transcript"
    }
}
