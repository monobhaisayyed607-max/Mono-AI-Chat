package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AttachedDocument
import com.example.ai.CloudSyncRepository
import com.example.ai.ConversationTurn
import com.example.ai.GoogleUserAccount
import com.example.ai.MonoAiEngine
import com.example.data.BrandStyle
import com.example.data.ChatHistoryRepository
import com.example.data.ChatMode
import com.example.data.ChatSession
import com.example.data.DefaultWorkspaceCatalog
import com.example.data.HubToolItem
import com.example.data.LibraryDocument
import com.example.data.LibraryMediaItem
import com.example.data.MonoSettings
import com.example.data.ScheduledTaskItem
import com.example.data.SettingsRepository
import com.example.data.VideoTemplateItem
import com.example.data.VoiceLanguage
import com.example.data.GlowIntensityMode
import com.example.data.QuickChipItem
import com.example.data.ScheduledTasksRepository
import com.example.data.formatScheduleLabel
import com.example.tasks.TaskReminderScheduler
import com.example.voice.VoiceController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "MonoViewModel"

enum class AssistantStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    THINKING,
    SPEAKING,
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val attachedImage: Bitmap? = null,
    val attachedDocumentName: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class WorkspaceData(
    val chatMode: ChatMode = ChatMode.CHAT,
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: String? = null,
    val libraryDocuments: List<LibraryDocument> = emptyList(),
    val brandStyles: List<BrandStyle> = DefaultWorkspaceCatalog.initialBrandStyles(),
    val libraryMedia: List<LibraryMediaItem> = emptyList(),
    val isLibraryLoading: Boolean = false,
    val scheduledTasks: List<ScheduledTaskItem> = DefaultWorkspaceCatalog.initialScheduledTasks(),
    val hubTools: List<HubToolItem> = DefaultWorkspaceCatalog.initialHubTools(),
    val videoTemplates: List<VideoTemplateItem> = DefaultWorkspaceCatalog.initialVideoTemplates(),
    val selectedVideoTemplate: VideoTemplateItem? = null,
)

data class MonoUiState(
    val messages: List<ChatMessage> = emptyList(),
    val assistantStatus: AssistantStatus = AssistantStatus.IDLE,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val audioEnergy: Float = 0f,
    val settings: MonoSettings = MonoSettings(),
    val bannerMessage: String? = null,
    val pendingPhoto: Bitmap? = null,
    val workspace: WorkspaceData = WorkspaceData(),
    val googleUser: GoogleUserAccount? = null,
    val isAuthLoading: Boolean = false,
)

class MonoViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val chatHistoryRepository = ChatHistoryRepository(application)
    private val scheduledTasksRepository = ScheduledTasksRepository(application)
    private val aiEngine = MonoAiEngine(application)
    private val voiceController = VoiceController(application)
    private val cloudSyncRepository = CloudSyncRepository(application)

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _isThinking = MutableStateFlow(false)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _pendingPhoto = MutableStateFlow<Bitmap?>(null)
    private val _googleUser = MutableStateFlow(cloudSyncRepository.getCurrentUserAccount())
    private val _isAuthLoading = MutableStateFlow(false)
    private val _workspace = MutableStateFlow(
        WorkspaceData(
            selectedVideoTemplate = DefaultWorkspaceCatalog.initialVideoTemplates().firstOrNull(),
        ),
    )

    private val settingsFlow = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MonoSettings(),
    )

    private var activeGenerationJob: Job? = null
    private var libraryLoadJob: Job? = null
    private var suppressSpeechForCurrentTurn = false
    private val docDateFormatter = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault())

    private var isLiveVoiceConversation = false

    init {
        voiceController.setOnTtsFinishedListener {
            if (isLiveVoiceConversation) {
                viewModelScope.launch {
                    delay(450L)
                    if (isLiveVoiceConversation && uiState.value.assistantStatus == AssistantStatus.IDLE) {
                        startVoiceInput()
                    }
                }
            }
        }
        viewModelScope.launch {
            val loaded = chatHistoryRepository.load()
            if (loaded.sessions.isNotEmpty() && _workspace.value.sessions.isEmpty()) {
                _workspace.update { state ->
                    state.copy(sessions = loaded.sessions)
                }
            }
        }
        viewModelScope.launch {
            val loadedTasks = scheduledTasksRepository.loadOrDefault()
            _workspace.update { state ->
                state.copy(scheduledTasks = loadedTasks)
            }
            TaskReminderScheduler.syncAll(getApplication(), loadedTasks)
        }
    }

    val uiState: StateFlow<MonoUiState> = combine(
        _messages,
        _isThinking,
        voiceController.isListening,
        voiceController.isProcessingSpeech,
        voiceController.isSpeaking,
        voiceController.partialTranscript,
        voiceController.rmsLevel,
        voiceController.speechEnergy,
        settingsFlow,
        _bannerMessage,
        _pendingPhoto,
        _workspace,
        _googleUser,
        _isAuthLoading,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val messages = values[0] as List<ChatMessage>
        val isThinking = values[1] as Boolean
        val isListening = values[2] as Boolean
        val isProcessingSpeech = values[3] as Boolean
        val isSpeaking = values[4] as Boolean
        val partial = values[5] as String
        val rms = values[6] as Float
        val speechEnergy = values[7] as Float
        val settings = values[8] as MonoSettings
        val banner = values[9] as String?
        val pendingPhoto = values[10] as Bitmap?
        val workspace = values[11] as WorkspaceData
        val googleUser = values[12] as GoogleUserAccount?
        val isAuthLoading = values[13] as Boolean

        val status = when {
            isListening -> AssistantStatus.LISTENING
            isProcessingSpeech -> AssistantStatus.PROCESSING
            isThinking -> AssistantStatus.THINKING
            isSpeaking -> AssistantStatus.SPEAKING
            else -> AssistantStatus.IDLE
        }

        val audioEnergy = when (status) {
            AssistantStatus.LISTENING -> rms.coerceIn(0f, 1f)
            AssistantStatus.PROCESSING -> 0.42f
            AssistantStatus.SPEAKING -> speechEnergy.coerceIn(0f, 1f)
            AssistantStatus.THINKING -> 0.35f
            AssistantStatus.IDLE -> 0f
        }

        MonoUiState(
            messages = messages,
            assistantStatus = status,
            partialTranscript = partial,
            rmsLevel = rms,
            audioEnergy = audioEnergy,
            settings = settings,
            bannerMessage = banner,
            pendingPhoto = pendingPhoto,
            workspace = workspace,
            googleUser = googleUser,
            isAuthLoading = isAuthLoading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MonoUiState(),
    )

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _bannerMessage.value = null
            val result = cloudSyncRepository.signInWithGoogle(context)
            _isAuthLoading.value = false
            if (result.isSuccess) {
                _googleUser.value = cloudSyncRepository.getCurrentUserAccount()
                _bannerMessage.value = "Successfully signed in with Google!"
            } else {
                _bannerMessage.value = "Sign-In failed: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            cloudSyncRepository.signOut()
            _googleUser.value = null
            _bannerMessage.value = "Signed out successfully."
        }
    }

    fun setPendingPhoto(bitmap: Bitmap?) {
        _pendingPhoto.value = bitmap
    }

    fun setChatMode(mode: ChatMode) {
        _workspace.update { it.copy(chatMode = mode) }
    }

    fun sendMessage(
        rawText: String,
        attachedImage: Bitmap? = null,
        attachedDocument: AttachedDocument? = null,
    ) {
        val text = rawText.trim().ifEmpty {
            when {
                attachedImage != null && attachedDocument != null ->
                    "Analyze this photo and attached file (${attachedDocument.name})."
                attachedImage != null -> "Analyze this image and describe what you see."
                attachedDocument != null -> "Analyze the attached file (${attachedDocument.name}) and summarize it."
                else -> ""
            }
        }
        if (text.isEmpty()) return

        _bannerMessage.value = null
        voiceController.stopListening()
        voiceController.stopSpeaking()
        activeGenerationJob?.cancel()
        suppressSpeechForCurrentTurn = false

        recordAttachedAssetsInLibrary(attachedImage, attachedDocument)

        val historySnapshot = _messages.value
            .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
            .map { ConversationTurn(isUser = it.isUser, text = it.text) }

        val userMessage = ChatMessage(
            isUser = true,
            text = text,
            attachedImage = attachedImage,
            attachedDocumentName = attachedDocument?.name,
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAiMessage = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true,
        )

        val parsedReminder = MonoAiEngine.parseReminderIntent(text)
        val reminderContextNote = if (parsedReminder != null) {
            val autoTask = ScheduledTaskItem(
                title = parsedReminder.title,
                description = parsedReminder.description,
                scheduleLabel = parsedReminder.humanScheduleLabel,
                promptTemplate = parsedReminder.title,
                isEnabled = true,
                hour = parsedReminder.hour,
                minute = parsedReminder.minute,
                repeatDaily = parsedReminder.repeatDaily,
                isCustom = true,
                triggerAtMillis = parsedReminder.triggerAtMillis,
            )
            _workspace.update {
                it.copy(scheduledTasks = listOf(autoTask) + it.scheduledTasks)
            }
            TaskReminderScheduler.scheduleTask(getApplication(), autoTask)
            persistScheduledTasks()
            _bannerMessage.value = "Reminder set: ${autoTask.title} (${autoTask.scheduleLabel})"
            "- Reminder Auto-Scheduled ON DEVICE: \"${autoTask.title}\" at ${autoTask.scheduleLabel} (${if (autoTask.repeatDaily) "repeating daily" else "one-time notification"}). Warmly confirm to the user that this Android notification reminder is now saved and active in Scheduled Tasks."
        } else {
            ""
        }

        _messages.update { it + userMessage + placeholderAiMessage }
        syncActiveSessionWithCurrentMessages()
        streamIntoAssistantMessage(
            assistantMsgId = assistantMsgId,
            historySnapshot = historySnapshot,
            promptText = text,
            attachedImage = attachedImage,
            attachedDocument = attachedDocument,
            extraContextNote = reminderContextNote,
        )
    }

    fun regenerateAssistantMessage(messageId: String) {
        val currentList = _messages.value
        val aiIndex = currentList.indexOfFirst { it.id == messageId && !it.isUser }
        if (aiIndex <= 0) return

        val precedingUserIndex = (aiIndex - 1 downTo 0).firstOrNull { currentList[it].isUser } ?: return
        val userMsg = currentList[precedingUserIndex]

        voiceController.stopListening()
        voiceController.stopSpeaking()
        activeGenerationJob?.cancel()
        suppressSpeechForCurrentTurn = false
        _bannerMessage.value = null

        val historySnapshot = currentList.take(precedingUserIndex)
            .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
            .map { ConversationTurn(isUser = it.isUser, text = it.text) }

        val newAssistantMsgId = UUID.randomUUID().toString()
        val placeholderAiMessage = ChatMessage(
            id = newAssistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true,
        )

        _messages.value = currentList.take(precedingUserIndex + 1) + placeholderAiMessage
        syncActiveSessionWithCurrentMessages()
        streamIntoAssistantMessage(
            assistantMsgId = newAssistantMsgId,
            historySnapshot = historySnapshot,
            promptText = userMsg.text,
            attachedImage = userMsg.attachedImage,
            attachedDocument = null,
        )
    }

    fun editAndResendUserMessage(messageId: String, newRawText: String) {
        val cleanText = newRawText.trim()
        if (cleanText.isEmpty()) return

        val currentList = _messages.value
        val userIndex = currentList.indexOfFirst { it.id == messageId && it.isUser }
        if (userIndex == -1) return

        val originalUserMsg = currentList[userIndex]

        voiceController.stopListening()
        voiceController.stopSpeaking()
        activeGenerationJob?.cancel()
        suppressSpeechForCurrentTurn = false
        _bannerMessage.value = null

        val historySnapshot = currentList.take(userIndex)
            .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
            .map { ConversationTurn(isUser = it.isUser, text = it.text) }

        val updatedUserMsg = originalUserMsg.copy(
            text = cleanText,
            timestampMillis = System.currentTimeMillis(),
        )
        val newAssistantMsgId = UUID.randomUUID().toString()
        val placeholderAiMessage = ChatMessage(
            id = newAssistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true,
        )

        _messages.value = currentList.take(userIndex) + updatedUserMsg + placeholderAiMessage
        syncActiveSessionWithCurrentMessages()
        streamIntoAssistantMessage(
            assistantMsgId = newAssistantMsgId,
            historySnapshot = historySnapshot,
            promptText = cleanText,
            attachedImage = originalUserMsg.attachedImage,
            attachedDocument = null,
        )
    }

    private fun streamIntoAssistantMessage(
        assistantMsgId: String,
        historySnapshot: List<ConversationTurn>,
        promptText: String,
        attachedImage: Bitmap?,
        attachedDocument: AttachedDocument?,
        extraContextNote: String = "",
    ) {
        _isThinking.value = true
        val currentSettings = settingsFlow.value
        val baseInstructions = buildActiveContextInstructions()
        val extraInstructions = listOf(baseInstructions, extraContextNote)
            .filter { it.isNotBlank() }
            .joinToString("\n")

        activeGenerationJob = viewModelScope.launch {
            val fullTextBuilder = StringBuilder()
            val speechSentenceBuffer = StringBuilder()

            try {
                aiEngine.streamReply(
                    history = historySnapshot,
                    userMessage = promptText,
                    preferredLanguage = currentSettings.voiceLanguage,
                    customApiKey = currentSettings.customApiKey,
                    attachedImage = attachedImage,
                    attachedDocument = attachedDocument,
                    extraContextInstructions = extraInstructions,
                ).collect { delta ->
                    if (_isThinking.value) {
                        _isThinking.value = false
                    }
                    fullTextBuilder.append(delta)
                    val currentText = fullTextBuilder.toString()

                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = currentText, isStreaming = true)
                            } else {
                                msg
                            }
                        }
                    }

                    val latestSettings = settingsFlow.value
                    if (latestSettings.autoSpeak && !latestSettings.isMuted && !suppressSpeechForCurrentTurn) {
                        speechSentenceBuffer.append(delta)
                        flushCompletedSentences(
                            buffer = speechSentenceBuffer,
                            language = latestSettings.voiceLanguage,
                        )
                    }
                }

                _isThinking.value = false
                val finalText = fullTextBuilder.toString().trim()
                if (finalText.isBlank()) {
                    markMessageAsError(
                        assistantMsgId,
                        "Mono AI returned an empty response. Please try again.",
                    )
                } else {
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = finalText, isStreaming = false)
                            } else {
                                msg
                            }
                        }
                    }
                    syncActiveSessionWithCurrentMessages()

                    val latestSettings = settingsFlow.value
                    val remainder = speechSentenceBuffer.toString().trim()
                    if (remainder.isNotEmpty() &&
                        latestSettings.autoSpeak &&
                        !latestSettings.isMuted &&
                        !suppressSpeechForCurrentTurn
                    ) {
                        voiceController.enqueueSpeechChunk(remainder, latestSettings.voiceLanguage)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _isThinking.value = false
                Log.e(TAG, "Gemini generation timed out after failover", e)
                markMessageAsError(
                    assistantMsgId,
                    "Response timed out. Please check your connection and try again.",
                )
            } catch (e: CancellationException) {
                _isThinking.value = false
                throw e
            } catch (e: Exception) {
                _isThinking.value = false
                Log.e(TAG, "Gemini generation failed", e)
                val rawMessage = e.localizedMessage.orEmpty()
                markMessageAsError(
                    assistantMsgId,
                    rawMessage.ifBlank { "Something went wrong while generating a response." },
                )
            }
        }
    }

    private fun buildActiveContextInstructions(): String {
        val state = _workspace.value
        val currentSettings = settingsFlow.value
        return buildString {
            if (state.chatMode == ChatMode.TASK) {
                appendLine("- Mode: TASK EXECUTION. Break down the request into concise, actionable steps with priorities and time estimates.")
            }
            if (currentSettings.translateMessagesEnabled) {
                appendLine("- Auto-Translate ON: Automatically translate and present your response clearly in ${currentSettings.voiceLanguage.promptHint}.")
            }
            if (currentSettings.restrictedChatEnabled) {
                appendLine("- Restricted Chat Privacy ON: Keep replies concise, privacy-conscious, and avoid repeating sensitive personal information.")
            }
            val activeStyles = state.brandStyles.filter { it.isActive }
            activeStyles.forEach { style ->
                appendLine("- Brand Style (${style.name}): ${style.promptDirective}")
            }
            val enabledTools = state.hubTools.filter { it.isEnabled }
            enabledTools.forEach { tool ->
                appendLine("- Enabled Tool (${tool.title}): ${tool.promptInstruction}")
            }
        }.trim()
    }

    private fun recordAttachedAssetsInLibrary(
        image: Bitmap?,
        document: AttachedDocument?,
    ) {
        val nowLabel = docDateFormatter.format(Date())
        if (image != null) {
            val media = LibraryMediaItem(
                label = "Photo • $nowLabel",
                bitmap = image,
            )
            _workspace.update {
                it.copy(libraryMedia = listOf(media) + it.libraryMedia)
            }
        }
        if (document != null) {
            val snippet = document.textContent
                ?.lineSequence()
                ?.take(3)
                ?.joinToString(" ")
                ?.take(140)
                ?.ifBlank { "PDF Document" }
                ?: "Attached document (${document.mimeType})"
            val doc = LibraryDocument(
                title = document.name,
                snippet = snippet,
                timestampLabel = nowLabel,
                fullPromptText = "Summarize and explain key insights from: ${document.name}\n$snippet",
            )
            _workspace.update {
                it.copy(libraryDocuments = listOf(doc) + it.libraryDocuments)
            }
        }
    }

    private fun persistSessions() {
        val snapshot = _workspace.value
        viewModelScope.launch {
            chatHistoryRepository.save(
                sessions = snapshot.sessions,
                activeSessionId = snapshot.activeSessionId,
            )
        }
    }

    private fun syncActiveSessionWithCurrentMessages() {
        val currentMsgs = _messages.value
        if (currentMsgs.isEmpty()) return

        val firstUserText = currentMsgs.firstOrNull { it.isUser }?.text?.trim().orEmpty()
        val lastText = currentMsgs.lastOrNull { it.text.isNotBlank() }?.text?.trim().orEmpty()
        val computedTitle = firstUserText.take(42).ifBlank { "Mono AI Chat" }
        val preview = lastText.replace('\n', ' ').take(72).ifBlank { "Conversation" }

        _workspace.update { state ->
            val currentId = state.activeSessionId ?: UUID.randomUUID().toString()
            val existing = state.sessions.firstOrNull { it.id == currentId }
            val resolvedTitle = if (existing?.isCustomTitle == true && existing.title.isNotBlank()) {
                existing.title
            } else {
                computedTitle
            }
            val updatedSession = ChatSession(
                id = currentId,
                title = resolvedTitle,
                preview = preview,
                messages = currentMsgs,
                isPinned = existing?.isPinned ?: false,
                isCustomTitle = existing?.isCustomTitle ?: false,
                updatedAtMillis = System.currentTimeMillis(),
            )
            val remaining = state.sessions.filterNot { it.id == currentId }
            state.copy(
                activeSessionId = currentId,
                sessions = listOf(updatedSession) + remaining,
            )
        }
        persistSessions()
    }

    fun selectSession(sessionId: String) {
        val target = _workspace.value.sessions.firstOrNull { it.id == sessionId } ?: return
        activeGenerationJob?.cancel()
        _isThinking.value = false
        voiceController.stopListening()
        voiceController.stopSpeaking()
        _messages.value = target.messages
        _workspace.update { it.copy(activeSessionId = target.id) }
        _bannerMessage.value = null
    }

    fun togglePinSession(sessionId: String) {
        _workspace.update { state ->
            state.copy(
                sessions = state.sessions.map { session ->
                    if (session.id == sessionId) {
                        session.copy(isPinned = !session.isPinned)
                    } else {
                        session
                    }
                },
            )
        }
        persistSessions()
    }

    fun renameSession(sessionId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _workspace.update { state ->
            state.copy(
                sessions = state.sessions.map { session ->
                    if (session.id == sessionId) {
                        session.copy(
                            title = clean.take(60),
                            isCustomTitle = true,
                        )
                    } else {
                        session
                    }
                },
            )
        }
        persistSessions()
    }

    fun deleteSession(sessionId: String) {
        val wasActive = _workspace.value.activeSessionId == sessionId
        if (wasActive) {
            activeGenerationJob?.cancel()
            _isThinking.value = false
            voiceController.stopListening()
            voiceController.stopSpeaking()
            _messages.value = emptyList()
            _pendingPhoto.value = null
        }
        _workspace.update { state ->
            state.copy(
                activeSessionId = if (wasActive) null else state.activeSessionId,
                sessions = state.sessions.filterNot { it.id == sessionId },
            )
        }
        persistSessions()
    }

    // Library actions
    fun triggerLibraryShimmer() {
        libraryLoadJob?.cancel()
        libraryLoadJob = viewModelScope.launch {
            _workspace.update { it.copy(isLibraryLoading = true) }
            delay(650L)
            _workspace.update { it.copy(isLibraryLoading = false) }
        }
    }

    fun addLibraryDocument(title: String, content: String) {
        val cleanTitle = title.trim().ifBlank { "Quick Note" }
        val cleanContent = content.trim()
        if (cleanContent.isEmpty()) return
        val doc = LibraryDocument(
            title = cleanTitle,
            snippet = cleanContent.replace('\n', ' ').take(120),
            timestampLabel = docDateFormatter.format(Date()),
            fullPromptText = "$cleanTitle:\n$cleanContent",
        )
        _workspace.update {
            it.copy(libraryDocuments = listOf(doc) + it.libraryDocuments)
        }
    }

    fun saveReplyToLibrary(replyText: String) {
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return
        val title = trimmed.lineSequence().firstOrNull()?.take(36)?.ifBlank { "Saved AI Note" }
            ?: "Saved AI Note"
        addLibraryDocument(title = title, content = trimmed)
    }

    fun addBrandStyle(name: String, directive: String) {
        val cleanName = name.trim()
        val cleanDirective = directive.trim()
        if (cleanName.isEmpty() || cleanDirective.isEmpty()) return
        val style = BrandStyle(
            name = cleanName,
            promptDirective = cleanDirective,
            isActive = true,
        )
        _workspace.update {
            it.copy(brandStyles = listOf(style) + it.brandStyles)
        }
    }

    fun toggleBrandStyleActive(styleId: String) {
        _workspace.update { state ->
            state.copy(
                brandStyles = state.brandStyles.map { style ->
                    if (style.id == styleId) style.copy(isActive = !style.isActive) else style
                },
            )
        }
    }

    fun addMediaToLibrary(bitmap: Bitmap, label: String = "Saved Photo") {
        val media = LibraryMediaItem(
            label = "$label • ${docDateFormatter.format(Date())}",
            bitmap = bitmap,
        )
        _workspace.update {
            it.copy(libraryMedia = listOf(media) + it.libraryMedia)
        }
    }

    // Scheduled Tasks actions
    fun toggleScheduledTask(taskId: String) {
        var updatedTask: ScheduledTaskItem? = null
        _workspace.update { state ->
            state.copy(
                scheduledTasks = state.scheduledTasks.map { task ->
                    if (task.id == taskId) {
                        task.copy(isEnabled = !task.isEnabled).also { updatedTask = it }
                    } else {
                        task
                    }
                },
            )
        }
        updatedTask?.let { task ->
            if (task.isEnabled) {
                TaskReminderScheduler.scheduleTask(getApplication(), task)
            } else {
                TaskReminderScheduler.cancelTask(getApplication(), task.id)
            }
        }
        persistScheduledTasks()
    }

    fun createScheduledTask(
        rawPrompt: String,
        hour: Int = 9,
        minute: Int = 0,
        repeatDaily: Boolean = true,
    ) {
        val clean = rawPrompt.trim()
        if (clean.isEmpty()) return
        val title = clean.take(38).replaceFirstChar { it.uppercaseChar() }
        val newTask = ScheduledTaskItem(
            title = title,
            description = clean,
            scheduleLabel = formatScheduleLabel(hour, minute, repeatDaily),
            promptTemplate = clean,
            isEnabled = true,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            repeatDaily = repeatDaily,
            isCustom = true,
        )
        _workspace.update {
            it.copy(scheduledTasks = listOf(newTask) + it.scheduledTasks)
        }
        TaskReminderScheduler.scheduleTask(getApplication(), newTask)
        persistScheduledTasks()
    }

    fun updateScheduledTaskTime(taskId: String, hour: Int, minute: Int) {
        var updatedTask: ScheduledTaskItem? = null
        _workspace.update { state ->
            state.copy(
                scheduledTasks = state.scheduledTasks.map { task ->
                    if (task.id == taskId) {
                        task.copy(
                            hour = hour.coerceIn(0, 23),
                            minute = minute.coerceIn(0, 59),
                            scheduleLabel = formatScheduleLabel(hour, minute, task.repeatDaily),
                        ).also { updatedTask = it }
                    } else {
                        task
                    }
                },
            )
        }
        updatedTask?.let { task ->
            if (task.isEnabled) {
                TaskReminderScheduler.scheduleTask(getApplication(), task)
            }
        }
        persistScheduledTasks()
    }

    fun deleteScheduledTask(taskId: String) {
        TaskReminderScheduler.cancelTask(getApplication(), taskId)
        _workspace.update { state ->
            state.copy(
                scheduledTasks = state.scheduledTasks.filterNot { it.id == taskId },
            )
        }
        persistScheduledTasks()
    }

    fun sendTestTaskNotification(task: ScheduledTaskItem): Boolean {
        return TaskReminderScheduler.showReminderNotification(
            context = getApplication(),
            taskId = "test_${task.id}",
            title = task.title,
            description = task.description,
            prompt = task.promptTemplate,
        )
    }

    private fun persistScheduledTasks() {
        val tasksSnapshot = _workspace.value.scheduledTasks
        viewModelScope.launch {
            scheduledTasksRepository.save(tasksSnapshot)
        }
    }

    // Tools & Skills Hub actions
    fun toggleHubTool(toolId: String) {
        _workspace.update { state ->
            state.copy(
                hubTools = state.hubTools.map { tool ->
                    if (tool.id == toolId) tool.copy(isEnabled = !tool.isEnabled) else tool
                },
            )
        }
    }

    // Video Templates actions
    fun selectVideoTemplate(template: VideoTemplateItem?) {
        _workspace.update { it.copy(selectedVideoTemplate = template) }
    }

    private fun markMessageAsError(
        messageId: String,
        errorText: String,
    ) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == messageId) {
                    val combined = if (msg.text.isNotBlank()) {
                        "${msg.text}\n\n[Error: $errorText]"
                    } else {
                        errorText
                    }
                    msg.copy(
                        text = combined,
                        isStreaming = false,
                        isError = true,
                    )
                } else {
                    msg
                }
            }
        }
        syncActiveSessionWithCurrentMessages()
    }

    private fun flushCompletedSentences(buffer: StringBuilder, language: VoiceLanguage) {
        while (true) {
            val content = buffer.toString()
            val boundaryIndex = findSentenceBoundary(content)
            if (boundaryIndex == -1) break

            val sentence = content.substring(0, boundaryIndex + 1).trim()
            buffer.delete(0, boundaryIndex + 1)
            if (sentence.isNotBlank()) {
                voiceController.enqueueSpeechChunk(sentence, language)
            }
        }
    }

    private fun findSentenceBoundary(text: String): Int {
        for (i in text.indices) {
            val ch = text[i]
            if (ch == '।' || ch == '\n') return i
            if ((ch == '.' || ch == '?' || ch == '!') &&
                (i == text.lastIndex || text[i + 1].isWhitespace())
            ) {
                if (i >= 12) return i
            }
        }
        return -1
    }

    fun startVoiceInput() {
        isLiveVoiceConversation = true
        _bannerMessage.value = null
        val language = settingsFlow.value.voiceLanguage
        voiceController.startListening(
            preferredLanguage = language,
            onResult = { transcript ->
                sendMessage(transcript)
            },
            onError = { errorMsg ->
                _bannerMessage.value = errorMsg
            },
        )
    }

    fun startVoiceDictation(onResult: (String) -> Unit) {
        _bannerMessage.value = null
        val language = settingsFlow.value.voiceLanguage
        voiceController.startListening(
            preferredLanguage = language,
            onResult = onResult,
            onError = { errorMsg ->
                _bannerMessage.value = errorMsg
            },
        )
    }

    fun enableHandsFreeVoiceMode() {
        isLiveVoiceConversation = true
        viewModelScope.launch {
            if (settingsFlow.value.isMuted) {
                settingsRepository.updateMuted(false)
            }
            if (!settingsFlow.value.autoSpeak) {
                settingsRepository.updateAutoSpeak(true)
            }
        }
        startVoiceInput()
    }

    fun stopVoiceInput() {
        isLiveVoiceConversation = false
        voiceController.stopListening()
    }

    fun stopSpeaking() {
        isLiveVoiceConversation = false
        suppressSpeechForCurrentTurn = true
        voiceController.stopSpeaking()
    }

    fun speakMessage(text: String) {
        if (settingsFlow.value.isMuted) {
            viewModelScope.launch {
                settingsRepository.updateMuted(false)
            }
        }
        voiceController.speakImmediate(text, settingsFlow.value.voiceLanguage)
    }

    fun toggleMute() {
        val nextMuted = !settingsFlow.value.isMuted
        if (nextMuted) {
            suppressSpeechForCurrentTurn = true
            voiceController.stopSpeaking()
        }
        viewModelScope.launch {
            settingsRepository.updateMuted(nextMuted)
        }
    }

    fun updateCustomApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsRepository.updateCustomApiKey(apiKey)
        }
    }

    fun updateVoiceLanguage(language: VoiceLanguage) {
        voiceController.setVoiceLanguage(language)
        viewModelScope.launch {
            settingsRepository.updateVoiceLanguage(language)
        }
    }

    fun updateAutoSpeak(enabled: Boolean) {
        if (!enabled) {
            suppressSpeechForCurrentTurn = true
            voiceController.stopSpeaking()
        }
        viewModelScope.launch {
            settingsRepository.updateAutoSpeak(enabled)
        }
    }

    fun updateDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateDarkTheme(isDark)
        }
    }

    fun updateChatLock(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateChatLock(enabled)
        }
    }

    fun updateRestrictedChat(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateRestrictedChat(enabled)
        }
    }

    fun updateTranslateMessages(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateTranslateMessages(enabled)
        }
    }

    fun updateFavoriteChat(favorite: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateFavoriteChat(favorite)
        }
    }

    fun updateGlowOnTouch(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateGlowOnTouch(enabled)
        }
    }

    fun updateGlowIntensityMode(mode: GlowIntensityMode) {
        viewModelScope.launch {
            settingsRepository.updateGlowIntensityMode(mode)
        }
    }

    fun updateCustomQuickChips(chips: List<QuickChipItem>) {
        viewModelScope.launch {
            settingsRepository.updateCustomQuickChips(chips)
        }
    }

    fun resetQuickChipsToDefault() {
        viewModelScope.launch {
            settingsRepository.resetQuickChipsToDefault()
        }
    }

    fun clearChat() {
        activeGenerationJob?.cancel()
        _isThinking.value = false
        voiceController.stopListening()
        voiceController.stopSpeaking()
        _messages.value = emptyList()
        _pendingPhoto.value = null
        _workspace.update { it.copy(activeSessionId = null) }
        _bannerMessage.value = null
    }

    fun clearAllAppData(onComplete: () -> Unit = {}) {
        activeGenerationJob?.cancel()
        _isThinking.value = false
        voiceController.stopListening()
        voiceController.stopSpeaking()
        _messages.value = emptyList()
        _pendingPhoto.value = null
        _bannerMessage.value = null
        val previousTasks = _workspace.value.scheduledTasks
        previousTasks.forEach { TaskReminderScheduler.cancelTask(getApplication(), it.id) }
        _workspace.value = WorkspaceData(
            selectedVideoTemplate = DefaultWorkspaceCatalog.initialVideoTemplates().firstOrNull(),
        )
        viewModelScope.launch {
            chatHistoryRepository.deleteAll()
            scheduledTasksRepository.deleteAll()
            settingsRepository.clearAll()
            withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                app.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                app.codeCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                app.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                app.filesDir?.listFiles()?.forEach { child ->
                    if (child.name != "datastore") {
                        child.deleteRecursively()
                    }
                }
            }
            onComplete()
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
