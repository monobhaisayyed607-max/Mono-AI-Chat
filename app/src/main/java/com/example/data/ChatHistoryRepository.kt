package com.example.data

import android.content.Context
import android.util.Log
import com.example.ui.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "ChatHistoryRepository"
private const val HISTORY_FILE_NAME = "mono_chat_sessions.json"

data class PersistedChatHistory(
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: String? = null,
)

class ChatHistoryRepository(context: Context) {

    private val historyFile = File(context.applicationContext.filesDir, HISTORY_FILE_NAME)
    private val mutex = Mutex()

    suspend fun load(): PersistedChatHistory = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!historyFile.exists()) return@withLock PersistedChatHistory()
            runCatching {
                val raw = historyFile.readText()
                if (raw.isBlank()) return@withLock PersistedChatHistory()
                decodeHistory(raw)
            }.getOrElse { error ->
                Log.w(TAG, "Failed to read persisted chat history", error)
                PersistedChatHistory()
            }
        }
    }

    suspend fun save(
        sessions: List<ChatSession>,
        activeSessionId: String?,
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                historyFile.parentFile?.mkdirs()
                val encoded = encodeHistory(sessions, activeSessionId)
                val tempFile = File(historyFile.parentFile, "$HISTORY_FILE_NAME.tmp")
                tempFile.writeText(encoded)
                if (!tempFile.renameTo(historyFile)) {
                    historyFile.writeText(encoded)
                    tempFile.delete()
                }
            }.onFailure { error ->
                Log.w(TAG, "Failed to save chat history", error)
            }
        }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                if (historyFile.exists()) historyFile.delete()
                File(historyFile.parentFile, "$HISTORY_FILE_NAME.tmp").delete()
            }
        }
    }

    companion object {
        internal fun encodeHistory(
            sessions: List<ChatSession>,
            activeSessionId: String?,
        ): String {
            val root = JSONObject()
            if (activeSessionId != null) {
                root.put("activeSessionId", activeSessionId)
            }
            val sessionsArray = JSONArray()
            sessions.forEach { session ->
                val sessionObj = JSONObject().apply {
                    put("id", session.id)
                    put("title", session.title)
                    put("preview", session.preview)
                    put("isPinned", session.isPinned)
                    put("isCustomTitle", session.isCustomTitle)
                    put("updatedAtMillis", session.updatedAtMillis)
                    val msgsArray = JSONArray()
                    session.messages
                        .filter { !it.isStreaming && (it.text.isNotBlank() || !it.attachedDocumentName.isNullOrBlank()) }
                        .forEach { msg ->
                            msgsArray.put(
                                JSONObject().apply {
                                    put("id", msg.id)
                                    put("isUser", msg.isUser)
                                    put("text", msg.text)
                                    if (!msg.attachedDocumentName.isNullOrBlank()) {
                                        put("attachedDocumentName", msg.attachedDocumentName)
                                    }
                                    put("isError", msg.isError)
                                    if (msg.requiresApiKeySetup) {
                                        put("requiresApiKeySetup", true)
                                    }
                                    put("timestampMillis", msg.timestampMillis)
                                },
                            )
                        }
                    put("messages", msgsArray)
                }
                sessionsArray.put(sessionObj)
            }
            root.put("sessions", sessionsArray)
            return root.toString()
        }

        internal fun decodeHistory(raw: String): PersistedChatHistory {
            val root = JSONObject(raw)
            val activeSessionId = root.optString("activeSessionId", "").ifBlank { null }
            val sessionsArray = root.optJSONArray("sessions") ?: JSONArray()
            val sessions = buildList {
                for (i in 0 until sessionsArray.length()) {
                    val obj = sessionsArray.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").ifBlank { continue }
                    val title = obj.optString("title", "Mono AI Chat")
                    val preview = obj.optString("preview", "Conversation")
                    val isPinned = obj.optBoolean("isPinned", false)
                    val isCustomTitle = obj.optBoolean("isCustomTitle", false)
                    val updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    val msgsArray = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = buildList {
                        for (j in 0 until msgsArray.length()) {
                            val mObj = msgsArray.optJSONObject(j) ?: continue
                            val msgId = mObj.optString("id", "").ifBlank { continue }
                            val docName = mObj.optString("attachedDocumentName", "").ifBlank { null }
                            add(
                                ChatMessage(
                                    id = msgId,
                                    isUser = mObj.optBoolean("isUser", false),
                                    text = mObj.optString("text", ""),
                                    attachedImage = null,
                                    attachedDocumentName = docName,
                                    isStreaming = false,
                                    isError = mObj.optBoolean("isError", false),
                                    requiresApiKeySetup = mObj.optBoolean("requiresApiKeySetup", false),
                                    timestampMillis = mObj.optLong("timestampMillis", System.currentTimeMillis()),
                                ),
                            )
                        }
                    }
                    add(
                        ChatSession(
                            id = id,
                            title = title,
                            preview = preview,
                            messages = messages,
                            isPinned = isPinned,
                            isCustomTitle = isCustomTitle,
                            updatedAtMillis = updatedAtMillis,
                        ),
                    )
                }
            }
            return PersistedChatHistory(
                sessions = sessions,
                activeSessionId = activeSessionId,
            )
        }
    }
}
