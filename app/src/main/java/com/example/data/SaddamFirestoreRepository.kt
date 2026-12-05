package com.example.data

import android.content.Context
import com.example.R
import com.example.core.AppLanguage
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SaddamFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireMatchingUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user Firestore operation." }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireMatchingUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        preferredName: String?,
        preferredLanguage: AppLanguage?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existingSnapshot = docRef.get().await()
            val sanitizedName = preferredName?.trim()?.take(80)?.takeIf { it.isNotBlank() }

            if (!existingSnapshot.exists()) {
                val fallbackName = sanitizedName
                    ?: auth.currentUser?.displayName?.trim()?.take(80)?.takeIf { it.isNotBlank() }
                    ?: "Royal Member"
                val langCode = (preferredLanguage ?: AppLanguage.ENGLISH).code
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to fallbackName,
                    "preferredLanguage" to langCode,
                    "voiceAutoSpeak" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else if (sanitizedName != null || preferredLanguage != null) {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (sanitizedName != null) {
                    updates["displayName"] = sanitizedName
                }
                if (preferredLanguage != null) {
                    updates["preferredLanguage"] = preferredLanguage.code
                }
                // Match strict affectedKeys allowlist in firestore.rules
                if (updates.containsKey("displayName") && updates.containsKey("preferredLanguage")) {
                    val currentAutoSpeak = existingSnapshot.getBoolean("voiceAutoSpeak") ?: true
                    updates["voiceAutoSpeak"] = currentAutoSpeak
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            val trimmed = displayName.trim().take(80)
            require(trimmed.isNotEmpty()) { "Display name cannot be empty." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(userId: String, language: AppLanguage): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to language.code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceAutoSpeak(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "voiceAutoSpeak" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeChats(userId: String): Flow<List<ChatSession>> = flow {
        val uid = requireMatchingUserId(userId)
        val path = "users/$uid/chats"
        emitAll(
            db.collection("users").document(uid).collection("chats")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireMatchingUserId(userId)
        require(chatId.isNotBlank()) { "Chat ID must not be blank." }
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun createChatWithFirstMessage(
        userId: String,
        firstMessageContent: String,
        language: AppLanguage,
        source: String,
    ): Result<String> {
        var path = "users/$userId/chats"
        return try {
            val uid = requireMatchingUserId(userId)
            val cleanContent = firstMessageContent.trim().take(16000)
            require(cleanContent.isNotEmpty()) { "Message content cannot be empty." }
            val safeSource = if (source == "voice") "voice" else "text"

            val chatRef = db.collection("users").document(uid).collection("chats").document()
            val messageRef = chatRef.collection("messages").document()
            path = chatRef.path

            val chatTitle = cleanContent
                .replace('\n', ' ')
                .trim()
                .take(72)
                .ifBlank { if (language == AppLanguage.HINDI) "नई बातचीत" else "New Conversation" }
            val preview = cleanContent.replace('\n', ' ').trim().take(280)

            val chatPayload = mapOf(
                "userId" to uid,
                "title" to chatTitle,
                "lastMessagePreview" to preview,
                "language" to language.code,
                "messageCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val messagePayload = mapOf(
                "userId" to uid,
                "chatId" to chatRef.id,
                "role" to "user",
                "content" to cleanContent,
                "language" to language.code,
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(chatRef, chatPayload)
            batch.set(messageRef, messagePayload)
            batch.commit().await()

            Result.success(chatRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        userId: String,
        chatId: String,
        role: String,
        content: String,
        language: AppLanguage,
        source: String,
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId/messages"
        return try {
            val uid = requireMatchingUserId(userId)
            require(chatId.isNotBlank()) { "Chat ID cannot be blank." }
            val cleanContent = content.trim().take(16000)
            require(cleanContent.isNotEmpty()) { "Message content cannot be empty." }
            val safeRole = if (role == "assistant") "assistant" else "user"
            val safeSource = if (source == "voice") "voice" else "text"

            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val messageRef = chatRef.collection("messages").document()

            val messagePayload = mapOf(
                "userId" to uid,
                "chatId" to chatId,
                "role" to safeRole,
                "content" to cleanContent,
                "language" to language.code,
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            val preview = cleanContent.replace('\n', ' ').trim().take(280)

            val batch = db.batch()
            batch.set(messageRef, messagePayload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessagePreview" to preview,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun renameChat(
        userId: String,
        chatId: String,
        newTitle: String,
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireMatchingUserId(userId)
            require(chatId.isNotBlank()) { "Chat ID cannot be blank." }
            val trimmedTitle = newTitle.replace('\n', ' ').trim().take(120)
            require(trimmedTitle.isNotEmpty()) { "Conversation title cannot be empty." }

            db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .update(
                    mapOf(
                        "title" to trimmedTitle,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChat(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireMatchingUserId(userId)
            require(chatId.isNotBlank()) { "Chat ID cannot be blank." }
            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val messagesSnapshot = chatRef.collection("messages").get().await()
            val docs = messagesSnapshot.documents

            // Delete messages in chunks safely within Firestore's 500-op batch limit.
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            chatRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllChats(userId: String): Result<Int> {
        val path = "users/$userId/chats"
        return try {
            val uid = requireMatchingUserId(userId)
            val chatsCollection = db.collection("users").document(uid).collection("chats")
            val chatDocs = chatsCollection.get().await().documents
            if (chatDocs.isEmpty()) {
                return Result.success(0)
            }

            // Delete all message subcollections first, then the chat documents in chunks <= 400.
            for (chatDoc in chatDocs) {
                val messageDocs = chatDoc.reference.collection("messages").get().await().documents
                messageDocs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            chatDocs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            Result.success(chatDocs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
