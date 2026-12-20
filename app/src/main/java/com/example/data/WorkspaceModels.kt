package com.example.data

import android.graphics.Bitmap
import com.example.ui.ChatMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ChatMode {
    CHAT,
    TASK,
}

data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val preview: String,
    val messages: List<ChatMessage>,
    val isPinned: Boolean = false,
    val isCustomTitle: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class LibraryDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val snippet: String,
    val timestampLabel: String,
    val fullPromptText: String,
)

data class BrandStyle(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val promptDirective: String,
    val isActive: Boolean = false,
)

data class LibraryMediaItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val bitmap: Bitmap,
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class ScheduledTaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val scheduleLabel: String,
    val promptTemplate: String,
    val isEnabled: Boolean = true,
    val hour: Int = 8,
    val minute: Int = 0,
    val repeatDaily: Boolean = true,
    val isCustom: Boolean = false,
    val triggerAtMillis: Long? = null,
)

enum class ToolsHubTab(val label: String) {
    DISCOVER("Discover"),
    CONNECTORS("Connectors"),
    SKILLS("Skills"),
}

data class HubToolItem(
    val id: String,
    val tab: ToolsHubTab,
    val category: String,
    val title: String,
    val subtitle: String,
    val promptInstruction: String,
    val accentIndex: Int,
    val isEnabled: Boolean = false,
)

data class VideoTemplateItem(
    val id: String,
    val title: String,
    val tagline: String,
    val promptPrefix: String,
    val accentIndex: Int,
)

enum class ConversationExportFormat {
    MARKDOWN,
    PLAIN_TEXT,
}

object ConversationExporter {

    private val timeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun formatConversation(
        messages: List<ChatMessage>,
        format: ConversationExportFormat,
    ): String {
        val validMessages = messages.filter { it.text.isNotBlank() && !it.isStreaming }
        if (validMessages.isEmpty()) return ""

        val exportedAt = timeFormat.format(Date())
        return when (format) {
            ConversationExportFormat.MARKDOWN -> buildString {
                appendLine("# Mono AI Conversation")
                appendLine("_Exported on ${exportedAt}_")
                appendLine()
                validMessages.forEach { msg ->
                    val speaker = if (msg.isUser) "**You**" else "**Mono AI**"
                    appendLine("### $speaker")
                    if (!msg.attachedDocumentName.isNullOrBlank()) {
                        appendLine("> Attachment: `${msg.attachedDocumentName}`")
                    }
                    if (msg.attachedImage != null) {
                        appendLine("> [Attached Photo]")
                    }
                    appendLine(msg.text.trim())
                    appendLine()
                }
            }.trim()

            ConversationExportFormat.PLAIN_TEXT -> buildString {
                appendLine("Mono AI Conversation ($exportedAt)")
                appendLine("----------------------------------------")
                appendLine()
                validMessages.forEach { msg ->
                    val speaker = if (msg.isUser) "You" else "Mono AI"
                    appendLine("$speaker:")
                    if (!msg.attachedDocumentName.isNullOrBlank()) {
                        appendLine("[Attachment: ${msg.attachedDocumentName}]")
                    }
                    if (msg.attachedImage != null) {
                        appendLine("[Attached Photo]")
                    }
                    appendLine(msg.text.trim())
                    appendLine()
                }
            }.trim()
        }
    }
}

object DefaultWorkspaceCatalog {

    fun initialBrandStyles(): List<BrandStyle> = listOf(
        BrandStyle(
            id = "style_warm_hinglish",
            name = "Warm Hinglish Buddy",
            promptDirective = "Use a warm, friendly Indian Hinglish tone with clear bullet takeaways.",
            isActive = false,
        ),
        BrandStyle(
            id = "style_exec_crisp",
            name = "Crisp Executive Brief",
            promptDirective = "Respond like a sharp executive advisor: concise, structured, action-first.",
            isActive = false,
        ),
    )

    fun initialScheduledTasks(): List<ScheduledTaskItem> = listOf(
        ScheduledTaskItem(
            id = "task_daily_summary",
            title = "Morning Daily Summary",
            description = "Quick sunrise briefing with focus priorities and positive mindset.",
            scheduleLabel = "Daily • 8:00 AM",
            promptTemplate = "Give me a crisp morning briefing: 3 top focus habits for today and 1 motivating thought in Hinglish.",
            isEnabled = true,
            hour = 8,
            minute = 0,
            repeatDaily = true,
        ),
        ScheduledTaskItem(
            id = "task_smart_reminders",
            title = "Smart Hydration & Break Reminders",
            description = "Gentle mid-day nudges to stretch, hydrate, and reset focus.",
            scheduleLabel = "Daily • 2:00 PM",
            promptTemplate = "Create a quick 5-minute afternoon recharge routine and 2 reminder cues to stay sharp.",
            isEnabled = true,
            hour = 14,
            minute = 0,
            repeatDaily = true,
        ),
        ScheduledTaskItem(
            id = "task_email_drafts",
            title = "Email Draft Ideas",
            description = "Polite follow-up and client update templates ready in seconds.",
            scheduleLabel = "Daily • 10:00 AM",
            promptTemplate = "Draft 2 concise, polite professional email templates for project status follow-ups.",
            isEnabled = false,
            hour = 10,
            minute = 0,
            repeatDaily = true,
        ),
        ScheduledTaskItem(
            id = "task_evening_checkin",
            title = "Evening Productivity Check-in",
            description = "Reflect on wins, clear open loops, and plan tomorrow smoothly.",
            scheduleLabel = "Daily • 8:30 PM",
            promptTemplate = "Guide me through a 3-question evening productivity check-in so I can wrap up today cleanly.",
            isEnabled = true,
            hour = 20,
            minute = 30,
            repeatDaily = true,
        ),
    )

    fun initialHubTools(): List<HubToolItem> = listOf(
        HubToolItem(
            id = "tool_hinglish_tutor",
            tab = ToolsHubTab.DISCOVER,
            category = "Language & Culture",
            title = "Bilingual Hinglish Coach",
            subtitle = "Blend Hindi & English naturally with grammar polish",
            promptInstruction = "Always explain tricky terms smoothly in natural Hinglish when helpful.",
            accentIndex = 0,
            isEnabled = true,
        ),
        HubToolItem(
            id = "tool_deep_analyst",
            tab = ToolsHubTab.DISCOVER,
            category = "Research & Thinking",
            title = "Deep Research Synthesizer",
            subtitle = "Structured pros, cons, and step-by-step comparisons",
            promptInstruction = "Provide structured analysis with clear headings, key trade-offs, and practical takeaways.",
            accentIndex = 2,
            isEnabled = false,
        ),
        HubToolItem(
            id = "tool_code_mentor",
            tab = ToolsHubTab.DISCOVER,
            category = "Developer Tools",
            title = "Kotlin & Android Mentor",
            subtitle = "Clean Jetpack Compose architecture & debugging tips",
            promptInstruction = "Prioritize idiomatic Kotlin and Jetpack Compose best practices for code answers.",
            accentIndex = 1,
            isEnabled = false,
        ),
        HubToolItem(
            id = "conn_notes_sync",
            tab = ToolsHubTab.CONNECTORS,
            category = "Workspace",
            title = "Mono Library Notes",
            subtitle = "Reference saved documents & brand styles directly in chat",
            promptInstruction = "Reference the user's saved notes and style context cleanly when asked.",
            accentIndex = 0,
            isEnabled = true,
        ),
        HubToolItem(
            id = "conn_voice_handsfree",
            tab = ToolsHubTab.CONNECTORS,
            category = "Audio & Voice",
            title = "Expressive Voice Cadence",
            subtitle = "Short, punchy sentences tuned for Text-to-Speech",
            promptInstruction = "Keep spoken responses crisp and rhythmic with minimal punctuation clutter.",
            accentIndex = 1,
            isEnabled = true,
        ),
        HubToolItem(
            id = "conn_calendar_planner",
            tab = ToolsHubTab.CONNECTORS,
            category = "Productivity",
            title = "Schedule & Routine Formatter",
            subtitle = "Turns rough plans into time-blocked daily schedules",
            promptInstruction = "Format schedule requests into clear time blocks with buffer reminders.",
            accentIndex = 3,
            isEnabled = false,
        ),
        HubToolItem(
            id = "skill_email_pro",
            tab = ToolsHubTab.SKILLS,
            category = "Writing Skills",
            title = "Polite Email & WhatsApp Drafter",
            subtitle = "Formal, friendly, or crisp replies in one tap",
            promptInstruction = "When drafting messages, offer a ready-to-send version with warm Indian etiquette.",
            accentIndex = 3,
            isEnabled = false,
        ),
        HubToolItem(
            id = "skill_storyteller",
            tab = ToolsHubTab.SKILLS,
            category = "Creative Skills",
            title = "Visual Storyboard Director",
            subtitle = "Scene-by-scene shot lists, camera cues, and scripts",
            promptInstruction = "Break video ideas into Hook, Visual Scenes, Voiceover, and Call-to-Action.",
            accentIndex = 2,
            isEnabled = false,
        ),
        HubToolItem(
            id = "skill_study_buddy",
            tab = ToolsHubTab.SKILLS,
            category = "Learning Skills",
            title = "Exam & Concept Simplifier",
            subtitle = "Analogies, quick quizzes, and memory hooks",
            promptInstruction = "Explain complex concepts using everyday analogies and end with 1 quick check question.",
            accentIndex = 0,
            isEnabled = false,
        ),
    )

    fun initialVideoTemplates(): List<VideoTemplateItem> = listOf(
        VideoTemplateItem(
            id = "tpl_anime",
            title = "Anime",
            tagline = "Vibrant sakuga motion & expressive cel-shaded scenes",
            promptPrefix = "Create an Anime-style video script & shot-by-shot visual prompt for: ",
            accentIndex = 3,
        ),
        VideoTemplateItem(
            id = "tpl_cinematic",
            title = "Cinematic",
            tagline = "Anamorphic 24fps film lighting & dramatic pacing",
            promptPrefix = "Write a Cinematic 4K video storyboard with camera angles and lighting cues for: ",
            accentIndex = 0,
        ),
        VideoTemplateItem(
            id = "tpl_product",
            title = "Product Showcase",
            tagline = "Crisp macro studio reveals & sleek commercial hooks",
            promptPrefix = "Design a Product Showcase reel script with macro hero shots and voiceover for: ",
            accentIndex = 1,
        ),
        VideoTemplateItem(
            id = "tpl_pixel",
            title = "Pixel Art",
            tagline = "Retro 16-bit palette, chiptune vibe & nostalgic loops",
            promptPrefix = "Plan a retro Pixel Art animated short with frame ideas and color palette for: ",
            accentIndex = 2,
        ),
        VideoTemplateItem(
            id = "tpl_storyboard",
            title = "Storyboard",
            tagline = "6-panel scene breakdown with dialogue & transitions",
            promptPrefix = "Generate a detailed 6-panel video Storyboard with scene timing and narration for: ",
            accentIndex = 0,
        ),
        VideoTemplateItem(
            id = "tpl_neon_reel",
            title = "Neon Reels",
            tagline = "Fast-cut vertical transitions & bold kinetic captions",
            promptPrefix = "Create a high-retention vertical Neon Reel script with hook, cuts, and captions for: ",
            accentIndex = 3,
        ),
    )
}
