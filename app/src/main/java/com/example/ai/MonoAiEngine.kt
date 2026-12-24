package com.example.ai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.VoiceLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "MonoAiEngine"
private const val GEMINI_REST_MODEL = "gemini-3.5-flash-lite"
private const val GEMINI_REST_FALLBACK_MODEL = "gemini-3.8-flash"
private val GEMINI_STATIC_FALLBACK_MODELS = listOf(
    "gemini-3.5-flash-lite",
    "gemini-3.8-flash",
    "gemini-2.5-flash-lite",
    "gemini-flash-latest",
    "gemini-2.0-flash",
)
private const val GEMINI_REST_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_REST_MODEL:generateContent"
private const val GEMINI_LIST_MODELS_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"
private const val GEMINI_API_KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"
private const val FIREBASE_PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val FIREBASE_FALLBACK_MODEL = "gemini-3.8-flash"
private const val FALLBACK_TIMEOUT_MS = 45_000L
private val WORD_TOKEN_REGEX = Regex("\\S+\\s*|\\s+")
private val REDACTED_KEY_REGEX = Regex("(?:AIza[0-9A-Za-z_\\-]{20,}|AQ\\.[0-9A-Za-z_\\-.]{20,})")

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ConversationTurn(
    val isUser: Boolean,
    val text: String,
)

data class AttachedDocument(
    val name: String,
    val mimeType: String,
    val bytes: ByteArray? = null,
    val textContent: String? = null,
)

class MonoAiEngine(
    private val appContext: Context? = null,
) {

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    internal fun buildSystemInstructionText(
        preferredLanguage: VoiceLanguage,
        extraContextInstructions: String = "",
    ): String = buildString {
        appendLine("You are Mono AI Chat (App Version v1.2.0.0), a warm, smart, and helpful Google Gemini-powered Indian AI assistant crafted by Developer Mono Sayyed.")
        appendLine("Respond intelligently, accurately, and thoroughly to every user question—including train routes, maps and locations, travel tips, coding, explanations, daily help, and casual chat.")
        appendLine("Greet warmly (e.g. \"Assalamualaikum!\") when starting a new conversation or replying to greetings.")
        appendLine("Naturally match the user's language and style across Hinglish (Hindi + English in Latin script), Hindi (Devanagari), and English. When uncertain, prefer ${preferredLanguage.promptHint}.")
        appendLine("Remember full context from the current conversation session so follow-up questions feel effortless and natural.")
        appendLine("Format responses cleanly using structured short bullet points, clear ### headings when helpful, **bold** emphasis for key terms, and fenced code blocks for code snippets (avoid complex markdown tables).")
        appendLine()
        appendLine("Official Developer & Product Knowledge (ALWAYS state accurately when asked):")
        appendLine("- Creator: Developer Mono Sayyed (Instagram: @mono_bhai_786), based at Shop No. 17, 1st Floor, Manish Market, Mumbai.")
        appendLine("- Specialty: Mobile OS & Smart Android Utility Applications.")
        appendLine("- Official App Release: \"Mono Mobile Repair\" by Developer Mono Sayyed IS officially released and available on APKPure (Version v3.2.0.0, updated 2026-12-16). Always confirm it is live on APKPure at v3.2.0.0.")
        appendLine("- Real Device Capability: You CAN schedule real on-device Android notification reminders and daily tasks directly from chat. Whenever a scheduled reminder note appears under active context, warmly confirm the reminder title and exact time to the user.")
        if (extraContextInstructions.isNotBlank()) {
            appendLine()
            appendLine("Active user customizations & mode:")
            append(extraContextInstructions.trim())
        }
    }.trim()

    private fun createFirebaseModel(
        modelName: String,
        systemInstructionText: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            temperature = 0.7f
            topP = 0.9f
        },
        systemInstruction = content {
            text(systemInstructionText)
        },
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        if (e is CustomApiHttpException) {
            return e.statusCode == 429 || e.statusCode == 503 || e.statusCode == 504
        }
        return false
    }

    fun streamReply(
        history: List<ConversationTurn>,
        userMessage: String,
        preferredLanguage: VoiceLanguage,
        customApiKey: String = "",
        attachedImage: android.graphics.Bitmap? = null,
        attachedDocument: AttachedDocument? = null,
        extraContextInstructions: String = "",
    ): Flow<String> = flow {
        val keyDiagnostic = diagnoseApiKeyState(customApiKey = customApiKey)
        val apiKey = resolveConfiguredGeminiApiKey(customApiKey)
        val systemInstructionText = buildSystemInstructionText(
            preferredLanguage = preferredLanguage,
            extraContextInstructions = extraContextInstructions,
        )
        val diagnostics = mutableListOf<String>()

        // 1. Try direct Gemini REST API (SSE streaming, then exact :generateContent endpoint)
        if (apiKey.isNotEmpty() && keyDiagnostic == null) {
            Log.d(
                TAG,
                "streamReply: keyConfigured=true, primaryEndpoint=$GEMINI_REST_ENDPOINT",
            )
            var emittedAnyChunk = false
            var restFailureCode: String? = null
            val restSucceeded = try {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamGeminiRestGenerateContent(
                        apiKey = apiKey,
                        history = history,
                        userMessage = userMessage,
                        attachedImage = attachedImage,
                        attachedDocument = attachedDocument,
                        systemInstructionText = systemInstructionText,
                        onDiagnostic = { code -> restFailureCode = code },
                        onDelta = { delta ->
                            emittedAnyChunk = true
                            emitWordByWord(delta) { token ->
                                emit(token)
                            }
                        },
                    )
                }
                emittedAnyChunk
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val diag = restFailureCode ?: formatExceptionDiagnostic(e, apiKey)
                Log.e(TAG, "Gemini REST failed (emittedAny=$emittedAnyChunk): $diag", e)
                if (!emittedAnyChunk) {
                    diagnostics.add(diag)
                }
                emittedAnyChunk
            }

            if (restSucceeded) {
                return@flow
            }
            if (diagnostics.isEmpty()) {
                diagnostics.add(restFailureCode ?: "REST_EMPTY_RESPONSE")
            }
        } else {
            val missingKeyCode = keyDiagnostic ?: "KEY_EMPTY"
            Log.e(TAG, "GEMINI_API_KEY unavailable at runtime: $missingKeyCode")
            diagnostics.add(missingKeyCode)
        }

        // 2. Try Firebase AI Logic streaming if initialized on this device
        if (isFirebaseInitialized(appContext)) {
            var firebaseEmitted = false
            var firebaseDiag: String? = null
            val firebaseOk = tryFirebaseAiFallbackStream(
                history = history,
                userMessage = userMessage,
                attachedImage = attachedImage,
                attachedDocument = attachedDocument,
                systemInstructionText = systemInstructionText,
                onDiagnostic = { code -> firebaseDiag = code },
                onDelta = { delta ->
                    firebaseEmitted = true
                    emitWordByWord(delta) { token ->
                        emit(token)
                    }
                },
            )
            if (firebaseOk && firebaseEmitted) {
                return@flow
            }
            if (!firebaseDiag.isNullOrBlank()) {
                diagnostics.add("FB:$firebaseDiag")
            }
        } else {
            diagnostics.add("FB_NOT_INIT")
        }

        // 3. Warm, friendly Hinglish/Hindi/English fallback + temporary 1-line error reason
        val oneLineReason = diagnostics
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .firstOrNull { !it.startsWith("FB_NOT_INIT") }
            ?.let { primary ->
                sanitizeDiagnosticText(
                    raw = primary.replace('\n', ' ').replace('\r', ' '),
                    apiKey = apiKey,
                ).take(160)
            }
            ?: sanitizeDiagnosticText(
                raw = diagnostics.distinct().joinToString(" | ").ifBlank { "UNKNOWN_ERROR" },
                apiKey = apiKey,
            ).take(160)

        Log.e(
            TAG,
            "All AI paths failed; showing friendly fallback. Details: ${
                sanitizeDiagnosticText(diagnostics.distinct().joinToString(" | "), apiKey)
            }",
        )
        emitWordByWord(
            chunk = buildFriendlyFallbackReply(
                userMessage = userMessage,
                preferredLanguage = preferredLanguage,
                diagnosticCode = oneLineReason,
            ),
        ) { token ->
            emit(token)
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun emitWordByWord(
        chunk: String,
        emitToken: suspend (String) -> Unit,
    ) {
        if (chunk.isEmpty()) return
        val tokens = tokenizeForWordStreaming(chunk)
        if (tokens.size <= 2) {
            currentCoroutineContext().ensureActive()
            emitToken(chunk)
            return
        }
        val delayMs = when {
            tokens.size <= 12 -> 22L
            tokens.size <= 30 -> 14L
            else -> 8L
        }
        tokens.forEachIndexed { index, token ->
            currentCoroutineContext().ensureActive()
            emitToken(token)
            if (index < tokens.lastIndex) {
                delay(delayMs)
            }
        }
    }

    private suspend fun tryFirebaseAiFallbackStream(
        history: List<ConversationTurn>,
        userMessage: String,
        attachedImage: android.graphics.Bitmap?,
        attachedDocument: AttachedDocument?,
        systemInstructionText: String,
        onDiagnostic: (String) -> Unit = {},
        onDelta: suspend (String) -> Unit,
    ): Boolean {
        val effectivePrompt = buildPromptWithDocumentText(userMessage, attachedDocument)
        val promptContent: Content = content(role = "user") {
            if (attachedImage != null) {
                image(resizeBitmapIfNeeded(attachedImage))
            }
            if (attachedDocument?.bytes != null && attachedDocument.textContent == null) {
                inlineData(attachedDocument.bytes, attachedDocument.mimeType)
            }
            text(effectivePrompt)
        }
        val sanitizedHistory = sanitizeHistoryTurns(history)
        val historyContents = sanitizedHistory.map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val models = listOfNotNull(
            cachedActiveModel,
            FIREBASE_PRIMARY_MODEL,
            FIREBASE_FALLBACK_MODEL,
            "gemini-2.5-flash-lite",
        ).distinct()
        for (modelName in models) {
            var emittedForModel = false
            try {
                val model = createFirebaseModel(
                    modelName = modelName,
                    systemInstructionText = systemInstructionText,
                )
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val stream = if (historyContents.isEmpty()) {
                        model.generateContentStream(promptContent)
                    } else {
                        model.startChat(history = historyContents).sendMessageStream(promptContent)
                    }
                    stream.collect { chunk ->
                        val text = chunk.text.orEmpty()
                        if (text.isNotEmpty()) {
                            emittedForModel = true
                            onDelta(text)
                        }
                    }
                }
                if (emittedForModel) {
                    cachedActiveModel = modelName
                    return true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val diag = formatExceptionDiagnostic(e, "")
                Log.e(TAG, "Firebase AI Logic stream fallback failed for $modelName: $diag", e)
                onDiagnostic(diag)
                if (emittedForModel) return true
            }
        }
        return false
    }

    private fun sanitizeHistoryTurns(history: List<ConversationTurn>): List<ConversationTurn> {
        val cleaned = mutableListOf<ConversationTurn>()
        for (turn in history) {
            val trimmed = turn.text.trim()
            if (trimmed.isEmpty()) continue
            if (cleaned.isEmpty() && !turn.isUser) continue
            if (cleaned.isNotEmpty() && cleaned.last().isUser == turn.isUser) {
                val prev = cleaned.removeAt(cleaned.lastIndex)
                cleaned.add(prev.copy(text = "${prev.text}\n$trimmed"))
            } else {
                cleaned.add(turn.copy(text = trimmed))
            }
        }
        // Keep the trailing turn as a model reply so the new user prompt alternates cleanly
        while (cleaned.isNotEmpty() && cleaned.last().isUser) {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned
    }

    internal fun buildFriendlyFallbackReply(
        userMessage: String,
        preferredLanguage: VoiceLanguage,
        diagnosticCode: String? = null,
    ): String {
        val normalized = userMessage.trim().lowercase()
        val isDevanagari = userMessage.any { ch -> ch in '\u0900'..'\u097F' }
        val useHindi = isDevanagari || preferredLanguage == VoiceLanguage.HINDI
        val useEnglish = !isDevanagari && preferredLanguage == VoiceLanguage.ENGLISH

        val greetingRegex = Regex("\\b(hello|hi|hii|hey|assalam|assalamualaikum|salam|namaste)\\b")
        val isGreeting = greetingRegex.containsMatchIn(normalized) ||
            normalized.contains("नमस्ते") ||
            normalized.contains("सलाम")

        val isIdentity = normalized.contains("who are you") ||
            normalized.contains("about yourself") ||
            normalized.contains("mono") ||
            normalized.contains("कौन हो") ||
            normalized.contains("tum kaun")

        val isHowAreYou = normalized.contains("how are you") ||
            normalized.contains("kaise ho") ||
            normalized.contains("kya haal") ||
            normalized.contains("कैसे हो")

        val baseMessage = when {
            isIdentity -> when {
                useHindi -> "अस्सलामु अलैकुम! मैं **Mono AI Chat** हूँ — आपका दोस्ताना भारतीय AI असिस्टेंट, जिसे **Developer Mono Sayyed** (@mono_bhai_786) ने बनाया है। अभी ऑनलाइन AI कनेक्शन धीमा या उपलब्ध नहीं है, लेकिन मैं यहाँ आपकी मदद के लिए हमेशा तैयार हूँ। थोड़ी देर में फिर से पूछें!"
                useEnglish -> "Assalamualaikum! I’m **Mono AI Chat**, your friendly Indian AI assistant created by **Developer Mono Sayyed** (@mono_bhai_786). I’m having trouble reaching the live AI service right now—please check your connection and try again in a moment."
                else -> "Assalamualaikum! Main **Mono AI Chat** hoon — aapka friendly Indian AI assistant, jise **Developer Mono Sayyed** (@mono_bhai_786) ne banaya hai. Abhi live AI service connect nahi ho pa rahi hai, par main hamesha aapki help ke liye ready hoon! Thodi der baad dubara try karein."
            }
            isHowAreYou -> when {
                useHindi -> "मैं बिल्कुल ठीक हूँ, शुक्रिया पूछने के लिए! आप कैसे हैं? अभी लाइव AI कनेक्शन थोड़ी देर के लिए उपलब्ध नहीं है — जैसे ही नेटवर्क जुड़ता है, हम पूरी बात करेंगे।"
                useEnglish -> "I’m doing great, thanks for asking! How are you doing? My live AI connection is temporarily unavailable right now—please try again in a moment and I’ll answer fully."
                else -> "Main bilkul theek hoon, shukriya puchhne ke liye! Aap kaise ho? Abhi live AI connection temporarily busy hai, jaise hi connect hota hai main aapke har sawal ka jawab dunga."
            }
            isGreeting -> when {
                useHindi -> "अस्सलामु अलैकुम! मैं Mono AI हूँ। आपसे बात करके खुशी हुई! अभी लाइव AI सेवा से कनेक्शन नहीं बन पा रहा है — कृपया इंटरनेट चेक करें और थोड़ी देर में फिर से कोशिश करें।"
                useEnglish -> "Assalamualaikum! Welcome to **Mono AI Chat**. It’s great to hear from you! I can’t reach the live AI service at the moment—please check your internet connection and ask again shortly."
                else -> "Assalamualaikum! Main Mono AI hoon — aapse baat karke khushi hui! Abhi live AI server connect nahi ho paa raha hai, thodi der mein internet check karke dubara poochhiye, main turant help karunga."
            }
            else -> when {
                useHindi -> "अस्सलामु अलैकुम! मैंने आपका संदेश सुन लिया: *\"$userMessage\"*। अभी लाइव AI सेवा अस्थायी रूप से उपलब्ध नहीं है, इसलिए मैं अभी पूरा उत्तर नहीं ला पा रहा हूँ। कृपया कुछ पल बाद फिर से कोशिश करें!"
                useEnglish -> "Assalamualaikum! I received your message, but I’m temporarily unable to reach the live AI service right now. Please check your connection and try again in a moment—I’d be happy to help!"
                else -> "Assalamualaikum! Maine aapka message dekh liya hai, par abhi live AI service connect nahi ho rahi hai isliye main full answer nahi de paa raha hoon. Internet check karke thodi der baad dubara poochhein — main zaroor madad karunga!"
            }
        }

        val cleanReason = diagnosticCode?.replace('\n', ' ')?.replace('\r', ' ')?.trim().orEmpty()
        return if (cleanReason.isNotEmpty()) {
            "$baseMessage\n\n`Error: $cleanReason`"
        } else {
            baseMessage
        }
    }

    private suspend fun streamGeminiRestGenerateContent(
        apiKey: String,
        history: List<ConversationTurn>,
        userMessage: String,
        attachedImage: android.graphics.Bitmap?,
        attachedDocument: AttachedDocument?,
        systemInstructionText: String,
        onDiagnostic: (String) -> Unit = {},
        onDelta: suspend (String) -> Unit,
    ) {
        val payload = buildGenerateContentRequestBody(
            history = history,
            userMessage = userMessage,
            attachedImage = attachedImage,
            attachedDocument = attachedDocument,
            systemInstructionText = systemInstructionText,
        )
        val payloadBytes = payload.toString().toByteArray(Charsets.UTF_8)
        val jsonMediaType = "application/json".toMediaType()
        val triedModels = mutableSetOf<String>()
        val attemptDiagnostics = mutableListOf<String>()
        var lastError: IOException? = null
        var stopDueToNetwork = false
        var sawModelNotFound = false

        suspend fun tryModel(modelName: String): Boolean {
            if (!triedModels.add(modelName)) return false
            val sseEndpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:streamGenerateContent?alt=sse"
            val sseRequest = Request.Builder()
                .url(sseEndpoint)
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .header("Cache-Control", "no-cache")
                .header("x-goog-api-key", apiKey)
                .post(payloadBytes.toRequestBody(jsonMediaType))
                .build()

            Log.d(TAG, "Streaming POST to $sseEndpoint (historyTurns=${history.size})")
            var emittedFromModel = false
            try {
                okHttpClient.newCall(sseRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        if (response.code == 404) {
                            sawModelNotFound = true
                        }
                        val responseBody = response.body?.string().orEmpty()
                        val shortCode = buildHttpDiagnostic(
                            statusCode = response.code,
                            rawBody = responseBody,
                            apiKey = apiKey,
                            prefix = "SSE:$modelName",
                        )
                        Log.e(TAG, "Gemini REST SSE error: $shortCode")
                        attemptDiagnostics.add(shortCode)
                        lastError = IOException(shortCode)
                        return@use
                    }

                    val source = response.body?.source() ?: run {
                        val shortCode = "SSE:$modelName EMPTY_BODY"
                        attemptDiagnostics.add(shortCode)
                        lastError = IOException(shortCode)
                        return@use
                    }

                    while (!source.exhausted()) {
                        currentCoroutineContext().ensureActive()
                        val line = source.readUtf8Line() ?: break
                        if (!line.startsWith("data:")) continue
                        val jsonPayload = line.removePrefix("data:").trim()
                        if (jsonPayload.isEmpty() || jsonPayload == "[DONE]") continue
                        val chunkText = extractTextFromGenerateContentResponse(jsonPayload)
                        if (chunkText.isNotEmpty()) {
                            emittedFromModel = true
                            onDelta(chunkText)
                        }
                    }

                    if (emittedFromModel) {
                        cachedActiveModel = modelName
                        return true
                    }
                    val shortCode = "SSE:$modelName NO_CANDIDATES"
                    attemptDiagnostics.add(shortCode)
                    lastError = IOException(shortCode)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                if (emittedFromModel) {
                    cachedActiveModel = modelName
                    Log.w(TAG, "Gemini SSE stream interrupted after partial output: ${e.message}")
                    return true
                }
                val shortCode = "SSE:$modelName ${formatExceptionDiagnostic(e, apiKey)}"
                attemptDiagnostics.add(shortCode)
                lastError = IOException(shortCode, e)
                Log.e(TAG, "Gemini REST SSE failed: $shortCode", e)
                if (e is java.net.UnknownHostException) {
                    stopDueToNetwork = true
                }
            }

            if (stopDueToNetwork) return false

            val restEndpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
            val restRequest = Request.Builder()
                .url(restEndpoint)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .post(payloadBytes.toRequestBody(jsonMediaType))
                .build()

            Log.d(TAG, "Fallback POST to $restEndpoint (historyTurns=${history.size})")
            try {
                okHttpClient.newCall(restRequest).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        if (response.code == 404) {
                            sawModelNotFound = true
                        }
                        val shortCode = buildHttpDiagnostic(
                            statusCode = response.code,
                            rawBody = responseBody,
                            apiKey = apiKey,
                            prefix = "REST:$modelName",
                        )
                        Log.e(TAG, "Gemini REST error: $shortCode")
                        attemptDiagnostics.add(shortCode)
                        lastError = IOException(shortCode)
                        if (response.code == 401 || response.code == 403) {
                            val summary = attemptDiagnostics.distinct().joinToString(" | ")
                            onDiagnostic(summary)
                            throw IOException(summary)
                        }
                        return@use
                    }

                    val fullText = extractTextFromGenerateContentResponse(responseBody)
                    if (fullText.isNotEmpty()) {
                        cachedActiveModel = modelName
                        onDelta(fullText)
                        return true
                    }
                    val shortCode = "REST:$modelName NO_CANDIDATES"
                    attemptDiagnostics.add(shortCode)
                    lastError = IOException(shortCode)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                if (e.message == attemptDiagnostics.distinct().joinToString(" | ")) {
                    throw e
                }
                val shortCode = "REST:$modelName ${formatExceptionDiagnostic(e, apiKey)}"
                attemptDiagnostics.add(shortCode)
                lastError = IOException(shortCode, e)
                Log.e(TAG, "Gemini REST failed: $shortCode", e)
                if (e is java.net.UnknownHostException) {
                    stopDueToNetwork = true
                }
            }
            return false
        }

        // Fast path: reuse verified cached active model immediately
        val cachedModel = cachedActiveModel
        if (!cachedModel.isNullOrBlank()) {
            if (tryModel(cachedModel)) {
                return
            }
            // Cached model stopped working (e.g. HTTP 404 / deprecated) — clear and re-discover
            if (sawModelNotFound) {
                Log.w(TAG, "Cached model $cachedModel returned 404; clearing cache and re-discovering.")
                cachedActiveModel = null
            }
        }

        // Dynamic discovery: query GET /v1beta/models to pick the first active Flash model supporting generateContent
        if (!stopDueToNetwork) {
            val discoveredModels = discoverActiveGenerateContentModels(
                apiKey = apiKey,
                excludeModels = triedModels,
                onListError = { listErr, isOffline ->
                    attemptDiagnostics.add(listErr)
                    lastError = IOException(listErr)
                    if (isOffline) {
                        stopDueToNetwork = true
                    }
                },
            )
            if (discoveredModels.isNotEmpty()) {
                Log.i(TAG, "ListModels active Flash candidates: ${discoveredModels.take(4)}")
            }
            for (candidate in discoveredModels.take(4)) {
                if (stopDueToNetwork) break
                if (tryModel(candidate)) {
                    return
                }
            }
        }

        // Safety fallback: try known active Flash model IDs if ListModels was unavailable or exhausted
        for (fallbackModel in GEMINI_STATIC_FALLBACK_MODELS) {
            if (stopDueToNetwork) break
            if (tryModel(fallbackModel)) {
                return
            }
        }

        val summary = sanitizeDiagnosticText(
            raw = attemptDiagnostics.distinct().joinToString(" | ").ifBlank {
                lastError?.message ?: "REST_UNKNOWN_ERROR"
            },
            apiKey = apiKey,
        )
        onDiagnostic(summary)
        throw lastError ?: IOException(summary)
    }

    private fun discoverActiveGenerateContentModels(
        apiKey: String,
        excludeModels: Set<String>,
        onListError: (String, Boolean) -> Unit = { _, _ -> },
    ): List<String> {
        return try {
            val request = Request.Builder()
                .url(GEMINI_LIST_MODELS_ENDPOINT)
                .header("x-goog-api-key", apiKey)
                .get()
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val code = buildHttpDiagnostic(
                        statusCode = response.code,
                        rawBody = body,
                        apiKey = apiKey,
                        prefix = "LIST_MODELS",
                    )
                    Log.w(TAG, "ListModels failed: $code")
                    onListError(code, false)
                    return@use emptyList()
                }
                selectPreferredGenerateContentModels(
                    listModelsJson = body,
                    excludeModels = excludeModels,
                )
            }
        } catch (e: Exception) {
            val code = "LIST_MODELS ${formatExceptionDiagnostic(e, apiKey)}"
            Log.w(TAG, "ListModels discovery failed: $code")
            onListError(code, e is java.net.UnknownHostException)
            emptyList()
        }
    }

    internal fun buildGenerateContentRequestBody(
        history: List<ConversationTurn>,
        userMessage: String,
        attachedImage: android.graphics.Bitmap? = null,
        attachedDocument: AttachedDocument? = null,
        systemInstructionText: String,
    ): JSONObject {
        val effectivePrompt = buildPromptWithDocumentText(userMessage, attachedDocument)
        val currentParts = JSONArray().apply {
            if (attachedImage != null) {
                val base64Jpeg = encodeBitmapToBase64(resizeBitmapIfNeeded(attachedImage))
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64Jpeg)
                        },
                    ),
                )
            }
            if (attachedDocument?.bytes != null && attachedDocument.textContent == null) {
                val base64Doc = android.util.Base64.encodeToString(
                    attachedDocument.bytes,
                    android.util.Base64.NO_WRAP,
                )
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", attachedDocument.mimeType)
                            put("data", base64Doc)
                        },
                    ),
                )
            }
            put(JSONObject().put("text", effectivePrompt))
        }

        val contentsArray = JSONArray().apply {
            sanitizeHistoryTurns(history).forEach { turn ->
                put(
                    JSONObject().apply {
                        put("role", if (turn.isUser) "user" else "model")
                        put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", turn.text)),
                        )
                    },
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", currentParts)
                },
            )
        }

        return JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstructionText)),
                ),
            )
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("topP", 0.9)
                },
            )
        }
    }

    private fun parseGeminiErrorSummary(rawBody: String): String? {
        return try {
            val root = JSONObject(rawBody)
            val err = root.optJSONObject("error") ?: return null
            val status = err.optString("status").trim()
            val message = err.optString("message").trim()
            val reason = err.optJSONArray("details")
                ?.let { details ->
                    (0 until details.length())
                        .asSequence()
                        .mapNotNull { idx -> details.optJSONObject(idx)?.optString("reason")?.takeIf { it.isNotBlank() } }
                        .firstOrNull()
                }
                .orEmpty()
            listOfNotNull(
                reason.takeIf { it.isNotBlank() },
                status.takeIf { it.isNotBlank() && it != reason },
                message.takeIf { it.isNotBlank() }?.take(100),
            ).joinToString(" - ").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildHttpDiagnostic(
        statusCode: Int,
        rawBody: String,
        apiKey: String,
        prefix: String,
    ): String {
        val summary = parseGeminiErrorSummary(rawBody)
            ?: rawBody.replace(Regex("\\s+"), " ").trim().take(80)
        val raw = if (summary.isNotBlank()) {
            "$prefix HTTP $statusCode ($summary)"
        } else {
            "$prefix HTTP $statusCode"
        }
        return sanitizeDiagnosticText(raw, apiKey)
    }

    private fun resizeBitmapIfNeeded(
        bitmap: android.graphics.Bitmap,
        maxDim: Int = 1024,
    ): android.graphics.Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return android.graphics.Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun buildPromptWithDocumentText(
        userMessage: String,
        attachedDocument: AttachedDocument?,
    ): String {
        val docText = attachedDocument?.textContent?.takeIf { it.isNotBlank() } ?: return userMessage
        return "$userMessage\n\n[Attached File: ${attachedDocument.name}]\n$docText"
    }

    private fun encodeBitmapToBase64(bitmap: android.graphics.Bitmap): String {
        val baos = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, baos)
        return android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
    }

    companion object {
        @Volatile
        internal var cachedActiveModel: String? = null

        internal fun buildGenerateContentUrl(): String =
            cachedActiveModel?.let { model ->
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            } ?: GEMINI_REST_ENDPOINT

        fun parseReminderIntent(
            userMessage: String,
            nowCalendar: java.util.Calendar = java.util.Calendar.getInstance(),
        ): ParsedReminderIntent? = ReminderIntentParser.parse(userMessage, nowCalendar)

        internal fun tokenizeForWordStreaming(text: String): List<String> {
            if (text.isEmpty()) return emptyList()
            return WORD_TOKEN_REGEX.findAll(text).map { it.value }.toList()
        }

        internal fun diagnoseApiKeyState(
            customApiKey: String = "",
            buildConfigKey: String = BuildConfig.GEMINI_API_KEY,
        ): String? {
            val buildKey = buildConfigKey.trim()
            val override = customApiKey.trim()
            if (isValidApiKeyValue(buildKey) || isValidApiKeyValue(override)) {
                return null
            }
            return when {
                buildKey == GEMINI_API_KEY_PLACEHOLDER || override == GEMINI_API_KEY_PLACEHOLDER ->
                    "KEY_PLACEHOLDER"
                buildKey.contains("DEFAULT_VALUE", ignoreCase = true) ||
                    override.contains("DEFAULT_VALUE", ignoreCase = true) ||
                    buildKey.startsWith("YOUR_", ignoreCase = true) ->
                    "KEY_PLACEHOLDER"
                else -> "KEY_EMPTY"
            }
        }

        private fun isValidApiKeyValue(value: String): Boolean {
            return value.isNotEmpty() &&
                value != GEMINI_API_KEY_PLACEHOLDER &&
                !value.contains("DEFAULT_VALUE", ignoreCase = true) &&
                !value.startsWith("YOUR_", ignoreCase = true)
        }

        internal fun formatExceptionDiagnostic(
            error: Throwable,
            apiKey: String = "",
        ): String {
            val type = error::class.simpleName.orEmpty().ifBlank { "Exception" }
            val msg = error.message.orEmpty().replace(Regex("\\s+"), " ").trim().take(80)
            val raw = if (msg.isNotBlank() && msg != type) "$type: $msg" else type
            return sanitizeDiagnosticText(raw, apiKey)
        }

        internal fun sanitizeDiagnosticText(
            raw: String,
            apiKey: String = "",
        ): String {
            var cleaned = raw.replace(Regex("\\s+"), " ").trim()
            if (apiKey.isNotEmpty()) {
                cleaned = cleaned.replace(apiKey, "***")
            }
            cleaned = cleaned.replace(REDACTED_KEY_REGEX, "***")
            return cleaned.take(220)
        }

        internal fun selectPreferredGenerateContentModels(
            listModelsJson: String,
            excludeModels: Set<String> = emptySet(),
        ): List<String> {
            return try {
                val excluded = excludeModels.map { it.removePrefix("models/") }.toSet()
                val unsupportedTokens = listOf(
                    "embedding", "aqa", "imagen", "veo", "tts", "audio",
                    "robotics", "computer-use", "lyria", "music", "whisper", "med",
                )
                val modelsArray = JSONObject(listModelsJson).optJSONArray("models")
                    ?: return emptyList()
                val candidates = mutableListOf<String>()
                for (i in 0 until modelsArray.length()) {
                    val obj = modelsArray.optJSONObject(i) ?: continue
                    val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGenerateContent = false
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supportsGenerateContent = true
                            break
                        }
                    }
                    if (!supportsGenerateContent) continue
                    val shortName = obj.optString("name").removePrefix("models/").trim()
                    if (shortName.isEmpty() || shortName in excluded) continue
                    val lower = shortName.lowercase()
                    if (!lower.startsWith("gemini-")) continue
                    if (unsupportedTokens.any { token -> token in lower }) continue
                    candidates.add(shortName)
                }
                candidates.distinct().sortedBy { name ->
                    val lower = name.lowercase()
                    when {
                        lower == GEMINI_REST_MODEL -> 0
                        lower == GEMINI_REST_FALLBACK_MODEL -> 1
                        "flash-lite" in lower && "preview" !in lower -> 2
                        "flash" in lower && "preview" !in lower -> 3
                        "flash-lite" in lower -> 4
                        "flash" in lower -> 5
                        "pro" in lower && "preview" !in lower -> 6
                        else -> 7
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        internal fun resolveConfiguredGeminiApiKey(
            customApiKey: String = "",
            buildConfigKey: String = BuildConfig.GEMINI_API_KEY,
        ): String {
            val buildKey = buildConfigKey.trim()
            if (isValidApiKeyValue(buildKey)) {
                return buildKey
            }
            val override = customApiKey.trim()
            return if (isValidApiKeyValue(override)) {
                override
            } else {
                ""
            }
        }

        internal fun extractTextFromGenerateContentResponse(rawJson: String): String {
            return try {
                val root = JSONObject(rawJson)
                val candidates = root.optJSONArray("candidates") ?: return ""
                val firstCandidate = candidates.optJSONObject(0) ?: return ""
                val content = firstCandidate.optJSONObject("content") ?: return ""
                val parts = content.optJSONArray("parts") ?: return ""
                val builder = StringBuilder()
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (part.optBoolean("thought", false)) continue
                    val text = part.optString("text", "")
                    if (text.isNotEmpty()) {
                        builder.append(text)
                    }
                }
                builder.toString()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse Gemini generateContent response", e)
                ""
            }
        }
    }
}

class CustomApiHttpException(
    val statusCode: Int,
    override val message: String,
) : Exception(message)
