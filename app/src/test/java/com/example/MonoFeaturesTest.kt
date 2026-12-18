package com.example

import android.content.Context
import android.speech.RecognizerIntent
import androidx.test.core.app.ApplicationProvider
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
import kotlinx.coroutines.flow.collect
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
    fun `uninitialized firebase uses warm built-in assistant without asking for api key`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FirebaseApp.clearInstancesForTest()

        assertFalse(isFirebaseInitialized(context))

        val engine = MonoAiEngine(context)
        val greetingBuffer = StringBuilder()
        engine.streamReply(
            history = emptyList(),
            userMessage = "hii",
            preferredLanguage = VoiceLanguage.HINGLISH,
            customApiKey = "",
        ).collect { delta ->
            greetingBuffer.append(delta)
        }
        val greetingReply = greetingBuffer.toString()
        assertTrue("Expected warm Salam greeting for hii, got: $greetingReply", greetingReply.contains("Assalam", ignoreCase = true))
        assertTrue("Expected Kaise ho in greeting, got: $greetingReply", greetingReply.contains("Kaise ho", ignoreCase = true))
        assertFalse("Must never ask for API key: $greetingReply", greetingReply.contains("API key", ignoreCase = true))

        val monoBhaiBuffer = StringBuilder()
        engine.streamReply(
            history = emptyList(),
            userMessage = "mono Bhai",
            preferredLanguage = VoiceLanguage.HINGLISH,
            customApiKey = "",
        ).collect { delta ->
            monoBhaiBuffer.append(delta)
        }
        val monoBhaiReply = monoBhaiBuffer.toString()
        assertTrue("Expected warm reply for mono Bhai, got: $monoBhaiReply", monoBhaiReply.contains("Assalam", ignoreCase = true) && monoBhaiReply.contains("bhai", ignoreCase = true))
        assertFalse("Must never ask for API key: $monoBhaiReply", monoBhaiReply.contains("API key", ignoreCase = true))

        val hindiBuffer = StringBuilder()
        engine.streamReply(
            history = emptyList(),
            userMessage = "नमस्ते, आप कौन हैं?",
            preferredLanguage = VoiceLanguage.HINDI,
            customApiKey = "",
        ).collect { delta ->
            hindiBuffer.append(delta)
        }
        val hindiReply = hindiBuffer.toString()
        assertTrue("Expected Mono Sayyed / Mono AI identity in Hindi: $hindiReply", hindiReply.contains("Mono", ignoreCase = true))

        val repairBuffer = StringBuilder()
        engine.streamReply(
            history = emptyList(),
            userMessage = "Tell me about Mono Mobile Repair app",
            preferredLanguage = VoiceLanguage.ENGLISH,
            customApiKey = "",
        ).collect { delta ->
            repairBuffer.append(delta)
        }
        val repairReply = repairBuffer.toString()
        assertTrue(repairReply.contains("v3.2.0.0") && repairReply.contains("APKPure"))

        // Calling configureAppCheck must never throw regardless of google-services.json presence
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
