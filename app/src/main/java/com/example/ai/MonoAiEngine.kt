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
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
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
private const val GEMINI_REST_MODEL = "gemini-2.5-flash"
private const val GEMINI_REST_FALLBACK_MODEL = "gemini-2.0-flash"
private const val GEMINI_REST_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_REST_MODEL:generateContent"
private const val GEMINI_API_KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"
private const val FIREBASE_PRIMARY_MODEL = "gemini-2.5-flash"
private const val FIREBASE_FALLBACK_MODEL = "gemini-2.0-flash"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    internal fun buildSystemInstructionText(
        preferredLanguage: VoiceLanguage,
        extraContextInstructions: String = "",
    ): String = buildString {
        appendLine("You are Mono AI Chat (App Version v1.0.0.0), a warm, smart, and helpful Google Gemini-powered Indian AI assistant crafted by Developer Mono Sayyed.")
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
        val apiKey = resolveConfiguredGeminiApiKey(customApiKey)
        val systemInstructionText = buildSystemInstructionText(
            preferredLanguage = preferredLanguage,
            extraContextInstructions = extraContextInstructions,
        )

        // 1. Try direct Gemini REST API when a valid API key is configured
        if (apiKey.isNotEmpty() && apiKey != GEMINI_API_KEY_PLACEHOLDER) {
            Log.d(
                TAG,
                "streamReply: hasGeminiApiKey=true, endpoint=$GEMINI_REST_ENDPOINT",
            )
            val restReply = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    callGeminiRestGenerateContent(
                        apiKey = apiKey,
                        history = history,
                        userMessage = userMessage,
                        attachedImage = attachedImage,
                        attachedDocument = attachedDocument,
                        systemInstructionText = systemInstructionText,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini REST call failed; trying fallback", e)
                null
            }

            if (!restReply.isNullOrBlank()) {
                emit(restReply)
                return@flow
            }
        } else {
            Log.w(TAG, "GEMINI_API_KEY not configured in BuildConfig; trying Firebase AI Logic / conversational fallback.")
        }

        // 2. Try Firebase AI Logic if initialized on this device
        if (isFirebaseInitialized(appContext)) {
            val firebaseReply = tryFirebaseAiFallback(
                history = history,
                userMessage = userMessage,
                attachedImage = attachedImage,
                attachedDocument = attachedDocument,
                systemInstructionText = systemInstructionText,
            )
            if (!firebaseReply.isNullOrBlank()) {
                emit(firebaseReply)
                return@flow
            }
        }

        // 3. Warm, friendly Hinglish/Hindi/English fallback so chat never shows a raw key error
        emit(
            buildFriendlyFallbackReply(
                userMessage = userMessage,
                preferredLanguage = preferredLanguage,
            ),
        )
    }.flowOn(Dispatchers.IO)

    private suspend fun tryFirebaseAiFallback(
        history: List<ConversationTurn>,
        userMessage: String,
        attachedImage: android.graphics.Bitmap?,
        attachedDocument: AttachedDocument?,
        systemInstructionText: String,
    ): String? {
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
        val models = listOf(
            FIREBASE_PRIMARY_MODEL,
            FIREBASE_FALLBACK_MODEL,
        )
        for (modelName in models) {
            try {
                val model = createFirebaseModel(
                    modelName = modelName,
                    systemInstructionText = systemInstructionText,
                )
                val response = withTimeout(FALLBACK_TIMEOUT_MS) {
                    if (historyContents.isEmpty()) {
                        model.generateContent(promptContent)
                    } else {
                        model.startChat(history = historyContents).sendMessage(promptContent)
                    }
                }
                val text = response.text?.trim().orEmpty()
                if (text.isNotEmpty()) return text
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Firebase AI Logic fallback failed for $modelName", e)
            }
        }
        return null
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

        return when {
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
    }

    private suspend fun callGeminiRestGenerateContent(
        apiKey: String,
        history: List<ConversationTurn>,
        userMessage: String,
        attachedImage: android.graphics.Bitmap?,
        attachedDocument: AttachedDocument?,
        systemInstructionText: String,
    ): String {
        val payload = buildGenerateContentRequestBody(
            history = history,
            userMessage = userMessage,
            attachedImage = attachedImage,
            attachedDocument = attachedDocument,
            systemInstructionText = systemInstructionText,
        )
        val bodyBytes = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val models = listOf(GEMINI_REST_MODEL, GEMINI_REST_FALLBACK_MODEL)
        var lastError: IOException? = null
        var stopRetrying = false

        for (modelName in models) {
            if (stopRetrying) break
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
            val request = Request.Builder()
                .url(endpoint)
                .header("Content-Type", "application/json; charset=utf-8")
                .header("x-goog-api-key", apiKey)
                .post(bodyBytes)
                .build()

            Log.d(TAG, "Sending POST to $endpoint (historyTurns=${history.size})")
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    Log.d(TAG, "Gemini REST [$modelName] HTTP status=${response.code}, bodyLength=${responseBody.length}")
                    if (!response.isSuccessful) {
                        val parsedMessage = parseGeminiErrorMessage(responseBody)
                            ?: responseBody.take(300).ifBlank { "Gemini API request failed (HTTP ${response.code})." }
                        val detailedError = "HTTP ${response.code} ($modelName): $parsedMessage"
                        Log.e(TAG, "Gemini REST error: $detailedError")
                        lastError = IOException(detailedError)
                        if (response.code == 401 || response.code == 403) {
                            // Invalid/restricted key won't succeed on another model
                            stopRetrying = true
                        }
                        return@use
                    }
                    if (responseBody.isBlank()) {
                        lastError = IOException("HTTP ${response.code}: Empty response body from Gemini API ($modelName).")
                        return@use
                    }
                    val extracted = extractTextFromGenerateContentResponse(responseBody)
                    if (extracted.isNotBlank()) {
                        return extracted
                    }
                    lastError = IOException("Gemini API returned empty text candidate ($modelName).")
                }
            } catch (e: IOException) {
                lastError = e
                Log.w(TAG, "Gemini REST [$modelName] failed: ${e.message}")
            }
        }
        throw lastError ?: IOException("Gemini REST request failed for all configured models.")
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

    private fun parseGeminiErrorMessage(rawBody: String): String? {
        return try {
            val root = JSONObject(rawBody)
            root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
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
        internal fun buildGenerateContentUrl(): String = GEMINI_REST_ENDPOINT

        internal fun resolveConfiguredGeminiApiKey(
            customApiKey: String = "",
            buildConfigKey: String = BuildConfig.GEMINI_API_KEY,
        ): String {
            val buildKey = buildConfigKey.trim()
            if (buildKey.isNotEmpty() && buildKey != GEMINI_API_KEY_PLACEHOLDER) {
                return buildKey
            }
            val override = customApiKey.trim()
            return if (override.isNotEmpty() && override != GEMINI_API_KEY_PLACEHOLDER) {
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
