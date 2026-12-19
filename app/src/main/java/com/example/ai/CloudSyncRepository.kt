package com.example.ai

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.example.R
import com.example.data.ChatSession
import kotlinx.coroutines.tasks.await

data class GoogleUserAccount(
    val name: String,
    val email: String,
    val photoUrl: String?,
)

class CloudSyncRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseId = try {
        appContext.getString(R.string.firestore_database_id)
    } catch (_: Exception) {
        "(default)"
    }
    private val firestoreOrNull: FirebaseFirestore? by lazy {
        if (!isFirebaseInitialized(appContext)) return@lazy null
        runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
    }

    private fun requireFirestore(): FirebaseFirestore {
        return firestoreOrNull ?: throw IllegalStateException("Cloud sync is unavailable right now.")
    }

    fun getCurrentUserId(): String? {
        if (!isFirebaseInitialized(appContext)) return null
        return runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
    }

    fun getCurrentUserAccount(): GoogleUserAccount? {
        if (!isFirebaseInitialized(appContext)) return null
        val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return null
        return GoogleUserAccount(
            name = user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore('@') ?: "Google User",
            email = user.email.orEmpty(),
            photoUrl = user.photoUrl?.toString(),
        )
    }

    suspend fun signInWithGoogle(context: Context): Result<String> = runCatching {
        val activity = context.findActivity() ?: throw IllegalStateException("Activity context required for Google Sign-In")
        val credentialManager = CredentialManager.create(context)
        
        val webClientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            "default_web_client_id"
        }

        val googleIdOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is androidx.credentials.CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            authResult.user?.uid ?: throw IllegalStateException("Firebase authentication failed")
        } else {
            throw IllegalStateException("Unexpected credential type")
        }
    }

    suspend fun backupSessions(sessions: List<ChatSession>): Result<Int> = runCatching {
        val uid = getCurrentUserId() ?: throw IllegalStateException("Please sign in with Google first to back up chats.")
        val firestore = requireFirestore()
        val batch = firestore.batch()
        val sessionsRef = firestore.collection("users").document(uid).collection("sessions")

        for (session in sessions) {
            val docRef = sessionsRef.document(session.id)
            val data = mapOf(
                "id" to session.id,
                "title" to session.title,
                "preview" to session.preview,
                "updatedAtMillis" to session.updatedAtMillis,
                "isPinned" to session.isPinned,
                "isCustomTitle" to session.isCustomTitle,
                "syncedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(docRef, data)
        }
        batch.commit().await()
        sessions.size
    }

    suspend fun restoreSessions(): Result<List<ChatSession>> = runCatching {
        val uid = getCurrentUserId() ?: throw IllegalStateException("Please sign in with Google first to restore chats.")
        val firestore = requireFirestore()
        val snapshot = firestore.collection("users").document(uid).collection("sessions")
            .get()
            .await()

        val sessions = mutableListOf<ChatSession>()
        for (doc in snapshot.documents) {
            val id = doc.getString("id") ?: doc.id
            val title = doc.getString("title") ?: "Chat Session"
            val preview = doc.getString("preview") ?: ""
            val updatedAtMillis = doc.getLong("updatedAtMillis") ?: System.currentTimeMillis()
            val isPinned = doc.getBoolean("isPinned") ?: false
            val isCustomTitle = doc.getBoolean("isCustomTitle") ?: false

            sessions.add(
                ChatSession(
                    id = id,
                    title = title,
                    preview = preview,
                    messages = emptyList(),
                    isPinned = isPinned,
                    isCustomTitle = isCustomTitle,
                    updatedAtMillis = updatedAtMillis,
                )
            )
        }
        sessions.sortedByDescending { it.updatedAtMillis }
    }

    fun signOut() {
        if (!isFirebaseInitialized(appContext)) return
        try {
            Firebase.auth.signOut()
        } catch (_: Throwable) {
        }
    }

    private fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }
}
