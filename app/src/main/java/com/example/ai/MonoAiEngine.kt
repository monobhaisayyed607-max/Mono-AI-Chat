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
private const val GEMINI_REST_MODEL = "gemini-3.5-flash-lite"
private const val GEMINI_REST_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_REST_MODEL:generateContent"
private const val GEMINI_API_KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"
private const val FIREBASE_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FIREBASE_FALLBACK_MODEL = "gemini-3.5-flash-lite"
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
        thinkingLevel: ThinkingLevel,
        systemInstructionText: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            temperature = 0.7f
            topP = 0.9f
            thinkingConfig = thinkingConfig {
                this.thinkingLevel = thinkingLevel
            }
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
        Log.d(
            TAG,
            "streamReply: hasGeminiApiKey=${apiKey.isNotEmpty()}, firebaseInitialized=${isFirebaseInitialized(appContext)}, endpoint=$GEMINI_REST_ENDPOINT",
        )
        val systemInstructionText = buildSystemInstructionText(
            preferredLanguage = preferredLanguage,
            extraContextInstructions = extraContextInstructions,
        )

        if (apiKey.isNotEmpty()) {
            val replyText = try {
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
                Log.e(
                    TAG,
                    "Gemini REST call failed (${e.javaClass.simpleName}): ${e.message}",
                    e,
                )
                throw e
            }
            if (replyText.isNotBlank()) {
                emit(replyText)
            } else {
                Log.e(TAG, "Gemini REST returned blank text despite HTTP 2xx response.")
                throw IOException("Gemini returned an empty response. Please try again.")
            }
        } else if (isFirebaseInitialized(appContext)) {
            Log.d(TAG, "Using Firebase AI Logic fallback because BuildConfig.GEMINI_API_KEY is empty.")
            streamWithFirebaseFailover(
                history = history,
                userMessage = userMessage,
                attachedImage = attachedImage,
                attachedDocument = attachedDocument,
                systemInstructionText = systemInstructionText,
                onDelta = { delta -> emit(delta) },
            )
        } else {
            Log.e(
                TAG,
                "Gemini API key is empty in BuildConfig.GEMINI_API_KEY and FirebaseApp is not initialized.",
            )
            throw IOException(
                "Unable to connect to Gemini AI right now. Please check your internet connection or build configuration.",
            )
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun streamWithFirebaseFailover(
        history: List<ConversationTurn>,
        userMessage: String,
        attachedImage: android.graphics.Bitmap?,
        attachedDocument: AttachedDocument?,
        systemInstructionText: String,
        onDelta: suspend (String) -> Unit,
    ) {
        val primaryModel by lazy {
            createFirebaseModel(
                modelName = FIREBASE_PRIMARY_MODEL,
                thinkingLevel = ThinkingLevel.LOW,
                systemInstructionText = systemInstructionText,
            )
        }
        val fallbackModel by lazy {
            createFirebaseModel(
                modelName = FIREBASE_FALLBACK_MODEL,
                thinkingLevel = ThinkingLevel.MINIMAL,
                systemInstructionText = systemInstructionText,
            )
        }

        val firebaseHistory: List<Content> = history.map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val effectivePrompt = buildPromptWithDocumentText(userMessage, attachedDocument)
        val promptContent = content {
            if (attachedImage != null) {
                image(resizeBitmapIfNeeded(attachedImage))
            }
            if (attachedDocument?.bytes != null && attachedDocument.textContent == null) {
                inlineData(attachedDocument.bytes, attachedDocument.mimeType)
            }
            text(effectivePrompt)
        }

        var emittedAnyFromPrimary = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryModel.startChat(history = firebaseHistory)
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAnyFromPrimary = true
                        onDelta(delta)
                    }
                }
            }
            return
        } catch (e: TimeoutCancellationException) {
            if (emittedAnyFromPrimary) throw e
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Firebase model timed out; falling back to $FIREBASE_FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAnyFromPrimary || !isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Firebase model hit transient failure; falling back to $FIREBASE_FALLBACK_MODEL", e)
        }

        withTimeout(FALLBACK_TIMEOUT_MS) {
            val chat = fallbackModel.startChat(history = firebaseHistory)
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    onDelta(delta)
                }
            }
        }
    }

    private fun callGeminiRestGenerateContent(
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

        val request = Request.Builder()
            .url(GEMINI_REST_ENDPOINT)
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json; charset=utf-8")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        Log.d(TAG, "Sending POST to $GEMINI_REST_ENDPOINT (historyTurns=${history.size})")
        okHttpClient.newCall(request).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            Log.d(TAG, "Gemini REST HTTP status=${response.code}, bodyLength=${responseBody.length}")
            if (!response.isSuccessful) {
                val parsedMessage = parseGeminiErrorMessage(responseBody)
                    ?: "Gemini API request failed (HTTP ${response.code})."
                Log.e(
                    TAG,
                    "Gemini REST HTTP ${response.code} error: $parsedMessage | rawBody=${responseBody.take(500)}",
                )
                throw CustomApiHttpException(response.code, parsedMessage)
            }
            if (responseBody.isBlank()) {
                Log.e(TAG, "Gemini REST HTTP ${response.code} returned an empty response body.")
                throw IOException("Empty response body from Gemini API.")
            }
            return extractTextFromGenerateContentResponse(responseBody)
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
            history.forEach { turn ->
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
