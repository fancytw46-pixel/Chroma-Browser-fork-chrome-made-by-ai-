package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.BookmarkEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.security.MessageDigest

class ProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user profile read." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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
                }
        )
    }

    fun observeSyncedBookmarks(userId: String): Flow<List<CloudBookmark>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user bookmark read." }
        val path = "users/$uid/synced_bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("synced_bookmarks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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
                }
        )
    }

    suspend fun ensureProfileSyncedFromGoogleUser(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid) { "Signed-in user changed; refusing cross-user profile write." }
            require(VALID_ID_REGEX.matches(uid)) { "Invalid user ID format." }

            val rawEmail = user.email?.trim().orEmpty()
                .ifBlank { "${uid}@gmail.com" }
                .take(254)
            val fallbackName = rawEmail.substringBefore('@').ifBlank { "Google User" }
            val safeName = user.displayName?.trim().orEmpty()
                .ifBlank { fallbackName }
                .take(120)
            val safePhoto = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
            val safeProvider = user.providerData
                .firstOrNull { it.providerId == "google.com" }?.providerId
                ?: user.providerId.ifBlank { "google.com" }.take(64)

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to rawEmail,
                    "photoUrl" to safePhoto,
                    "emailVerified" to user.isEmailVerified,
                    "providerId" to safeProvider,
                    "syncEnabled" to true,
                    "statusMessage" to "Google Account active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to rawEmail,
                    "emailVerified" to user.isEmailVerified,
                    "providerId" to safeProvider,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) {
                    updatePayload["photoUrl"] = safePhoto
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSyncSettings(
        userId: String,
        syncEnabled: Boolean,
        statusMessage: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user profile update." }
            val payload = mutableMapOf<String, Any>(
                "syncEnabled" to syncEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (statusMessage != null) {
                payload["statusMessage"] = statusMessage.trim().ifBlank { "Google Account active" }.take(140)
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncBookmarks(userId: String, bookmarks: List<BookmarkEntity>): Result<Int> {
        val basePath = "users/$userId/synced_bookmarks"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user bookmark sync." }
            var syncedCount = 0
            for (bookmark in bookmarks.take(40)) {
                val safeUrl = bookmark.url.trim().take(2000)
                if (safeUrl.isBlank()) continue
                val safeTitle = bookmark.title.trim().ifBlank { safeUrl }.take(200)
                val safeFolder = bookmark.folder.trim().ifBlank { "Mobile bookmarks" }.take(80)
                val docId = bookmarkDocId(safeUrl)
                val docRef = db.collection("users").document(uid)
                    .collection("synced_bookmarks").document(docId)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    docRef.set(
                        mapOf(
                            "title" to safeTitle,
                            "url" to safeUrl,
                            "folder" to safeFolder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.update(
                        mapOf(
                            "title" to safeTitle,
                            "url" to safeUrl,
                            "folder" to safeFolder,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncedCount++
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun deleteSyncedBookmark(userId: String, bookmarkId: String): Result<Unit> {
        val path = "users/$userId/synced_bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user bookmark delete." }
            require(VALID_ID_REGEX.matches(bookmarkId)) { "Invalid bookmark ID" }
            db.collection("users").document(uid)
                .collection("synced_bookmarks").document(bookmarkId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun bookmarkDocId(url: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
            val hex = digest.joinToString("") { "%02x".format(it) }
            return "bm_${hex.take(28)}"
        }
    }
}
