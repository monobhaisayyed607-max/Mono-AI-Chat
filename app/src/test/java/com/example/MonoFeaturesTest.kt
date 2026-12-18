package com.example

import android.content.Context
import android.speech.RecognizerIntent
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ConversationTurn
import com.example.ai.MonoAiEngine
import com.example.ai.configureAppCheck
import com.example.ai.isFirebaseInitialized
import com.example.data.ChatHistoryRepository
import com.example.data.ChatSession
import com.example.data.VoiceLanguage
import com.example.ui.ChatMessage
import com.example.ui.components.shouldShowMonoMobileRepairCard
import com.example.ui.screens.formatStorageSize
import com.example.voice.VoiceController
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonoFeaturesTest {

    @Test
    fun `gemini rest endpoint uses 3_5 flash lite and ignores placeholder key`() = runBlocking {
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent",
            MonoAiEngine.buildGenerateContentUrl(),
        )
        assertEquals(
            "",
            MonoAiEngine.resolveConfiguredGeminiApiKey(
                customApiKey = "",
                buildConfigKey = "GEMINI_API_KEY_DEFAULT_VALUE",
            ),
        )
        assertEquals(
            "test-real-key-123",
            MonoAiEngine.resolveConfiguredGeminiApiKey(
                customApiKey = "",
                buildConfigKey = "test-real-key-123",
            ),
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = MonoAiEngine(context)
        val systemText = engine.buildSystemInstructionText(VoiceLanguage.HINGLISH)
        assertTrue(systemText.contains("Hinglish"))
        assertTrue(systemText.contains("Hindi"))
        assertTrue(systemText.contains("English"))

        val payload = engine.buildGenerateContentRequestBody(
            history = listOf(ConversationTurn(isUser = true, text = "hii")),
            userMessage = "Mumbai to Pune train routes?",
            systemInstructionText = systemText,
        )
        assertEquals(2, payload.getJSONArray("contents").length())
        assertTrue(payload.has("systemInstruction"))

        val sampleResponse = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "Assalamualaikum! Mumbai se Pune ke liye Deccan Queen aur Shatabdi Express best options hain." }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val parsed = MonoAiEngine.extractTextFromGenerateContentResponse(sampleResponse)
        assertTrue(parsed.contains("Deccan Queen"))

        FirebaseApp.clearInstancesForTest()
        assertFalse(isFirebaseInitialized(context))
        configureAppCheck(context, null)
    }

    @Test
    fun `chat history repository saves loads and deletes sessions`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ChatHistoryRepository(context)
        repo.deleteAll()

        val sessions = listOf(
            ChatSession(
                id = "sess-1",
                title = "Renamed Chat",
                preview = "Assalamualaikum!",
                isPinned = true,
                isCustomTitle = true,
                messages = listOf(
                    ChatMessage(id = "m1", isUser = true, text = "Hello"),
                    ChatMessage(id = "m2", isUser = false, text = "Assalamualaikum!"),
                ),
            ),
        )
        repo.save(sessions, "sess-1")

        val loaded = repo.load()
        assertEquals(1, loaded.sessions.size)
        assertEquals("Renamed Chat", loaded.sessions[0].title)
        assertTrue(loaded.sessions[0].isPinned)
        assertTrue(loaded.sessions[0].isCustomTitle)
        assertEquals(2, loaded.sessions[0].messages.size)

        repo.deleteAll()
        val afterDelete = repo.load()
        assertTrue(afterDelete.sessions.isEmpty())
    }

    @Test
    fun `mono mobile repair detection matches relevant mentions only`() {
        assertTrue(shouldShowMonoMobileRepairCard("Mono Mobile Repair v3.2.0.0 is available on APKPure."))
        assertTrue(shouldShowMonoMobileRepairCard("You can download Mono's app on APKPure now."))
        assertFalse(shouldShowMonoMobileRepairCard("Here is a quick Kotlin Coroutines example."))
    }

    @Test
    fun `storage size formatting handles bytes kb and mb`() {
        assertEquals("0.00 B", formatStorageSize(0L))
        assertEquals("512.00 B", formatStorageSize(512L))
        assertEquals("2.00 KB", formatStorageSize(2048L))
        assertEquals("1.50 MB", formatStorageSize(1572864L))
    }

    @Test
    fun `voice recognizer intent configures partial results and silence timeouts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = VoiceController(context)
        val intent = controller.buildSpeechRecognizerIntent(VoiceLanguage.HINDI)

        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
        assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
        assertEquals("hi-IN", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertEquals(
            3000L,
            intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 0L),
        )
        assertEquals(
            2000L,
            intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 0L),
        )
        controller.release()
    }

    @Test
    fun `tts text cleaner strips markdown and emojis`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = VoiceController(context)
        val raw = "# **Assalamualaikum!** ✨🚀 Check `code` and [Mono](https://example.com) 😊🔥"
        val cleaned = controller.cleanTextForSpeech(raw)

        assertEquals("Assalamualaikum! Check code and Mono", cleaned)
        assertFalse(cleaned.contains("*"))
        assertFalse(cleaned.contains("#"))
        assertFalse(cleaned.contains("`"))
        assertFalse(cleaned.contains("✨"))
        assertFalse(cleaned.contains("🚀"))
        assertFalse(cleaned.contains("😊"))
        assertFalse(cleaned.contains("🔥"))
        controller.release()
    }
}
