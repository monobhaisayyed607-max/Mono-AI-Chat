package com.example

import com.example.data.ConversationExportFormat
import com.example.data.ConversationExporter
import com.example.ui.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceExporterTest {

    @Test
    fun `empty messages export returns blank string`() {
        val result = ConversationExporter.formatConversation(
            messages = emptyList(),
            format = ConversationExportFormat.MARKDOWN,
        )
        assertEquals("", result)
    }

    @Test
    fun `markdown export formats user and assistant turns cleanly`() {
        val messages = listOf(
            ChatMessage(isUser = true, text = "Namaste Mono!"),
            ChatMessage(isUser = false, text = "Namaste! How can I help today?"),
        )
        val md = ConversationExporter.formatConversation(
            messages = messages,
            format = ConversationExportFormat.MARKDOWN,
        )
        assertTrue(md.contains("# Mono AI Conversation"))
        assertTrue(md.contains("### **You**"))
        assertTrue(md.contains("Namaste Mono!"))
        assertTrue(md.contains("### **Mono AI**"))
        assertTrue(md.contains("Namaste! How can I help today?"))
    }

    @Test
    fun `plain text export omits markdown headers and includes turns`() {
        val messages = listOf(
            ChatMessage(isUser = true, text = "Plan my day"),
            ChatMessage(isUser = false, text = "Here is a crisp 3-step plan."),
        )
        val plain = ConversationExporter.formatConversation(
            messages = messages,
            format = ConversationExportFormat.PLAIN_TEXT,
        )
        assertTrue(plain.contains("Mono AI Conversation"))
        assertTrue(plain.contains("You:\nPlan my day"))
        assertTrue(plain.contains("Mono AI:\nHere is a crisp 3-step plan."))
    }
}
