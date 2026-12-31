package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class TingTongRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun handleStreamError(error: Throwable, operation: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operation, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Ting Tong Creator")
                    .take(60)
                val baseHandle = safeName.lowercase()
                    .replace(Regex("[^a-z0-9]"), "")
                    .take(20)
                    .ifBlank { "creator" }
                val handle = "@${baseHandle}_${uid.take(4).lowercase()}".take(40)
                val photo = user.photoUrl?.toString()?.take(500).takeUnless { it.isNullOrBlank() }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to handle,
                    "bio" to "Creating short vibes on Ting Tong",
                    "photoUrl" to photo,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        handle: String,
        bio: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val rawHandle = handle.trim().removePrefix("@").replace(Regex("\\s+"), "")
            val cleanHandle = "@${rawHandle.ifBlank { "creator" }}".take(40)
            val cleanBio = bio.trim().take(160)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Public reels feed — query MUST include visibility filter matching firestore.rules. */
    fun observePublicReels(): Flow<List<Reel>> = flow {
        val uid = requireUserId()
        val path = "reels"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", ReelVisibility.PUBLIC.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Reel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    /** Current user's uploaded reels (both public & private). */
    fun observeMyReels(userId: String): Flow<List<Reel>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "reels"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Reel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLikedReelIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$userId/liked_reels"
        emitAll(
            db.collection("users").document(userId).collection("liked_reels")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSavedReelIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$userId/saved_reels"
        emitAll(
            db.collection("users").document(userId).collection("saved_reels")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePublicCreatorProfile(creatorId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("users").document(creatorId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeFollowingIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$userId/following"
        emitAll(
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLikedCreatorIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$userId/liked_creators"
        emitAll(
            db.collection("users").document(userId).collection("liked_creators")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeComments(reelId: String): Flow<List<ReelComment>> = flow {
        val uid = requireUserId()
        val path = "reels/$reelId/comments"
        emitAll(
            db.collection("reels").document(reelId).collection("comments")
                .whereEqualTo("reelVisibility", ReelVisibility.PUBLIC.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun newSafeReelId(): String = "reel_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun createReel(
        reelId: String,
        authorName: String,
        authorHandle: String,
        authorPhotoUrl: String,
        caption: String,
        musicTrack: String,
        category: ReelCategory,
        videoSource: String,
        sourceType: String,
        thumbnailLocalPath: String,
        durationSec: Long,
        visibility: ReelVisibility,
        contentFormat: ContentFormat = ContentFormat.SHORT,
    ): Result<Unit> {
        var path = "reels/$reelId"
        return try {
            val uid = requireUserId()
            require(reelId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid reel ID." }
            require(videoSource.isNotBlank() && videoSource.length <= 1000) { "Please pick a video or enter a valid HTTPS URL." }
            require(sourceType == "device" || videoSource.startsWith("https://")) {
                "Remote video URLs must start with https://"
            }
            val cleanCaption = caption.trim().take(300)
            val cleanMusic = musicTrack.trim().ifBlank { "Original Sound · $authorName" }.take(80)
            val tags = extractHashtags(cleanCaption)
            val docRef = db.collection("reels").document(reelId)
            path = docRef.path

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Creator" }.take(60),
                "authorHandle" to authorHandle.trim().ifBlank { "@creator" }.take(40),
                "authorPhotoUrl" to authorPhotoUrl.take(500).takeUnless { it.isBlank() },
                "caption" to cleanCaption,
                "hashtags" to tags,
                "musicTrack" to cleanMusic,
                "category" to category.wireValue,
                "videoSource" to videoSource.trim(),
                "sourceType" to sourceType,
                "thumbnailResKey" to "thumb_${(1..3).random()}",
                "thumbnailLocalPath" to thumbnailLocalPath.take(500).takeUnless { it.isBlank() },
                "durationSec" to durationSec.coerceIn(0L, 600L),
                "visibility" to visibility.wireValue,
                "contentFormat" to contentFormat.wireValue,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(
        reelId: String,
        isCurrentlyLiked: Boolean,
        sampleFlag: Boolean,
        isPublic: Boolean,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/liked_reels/$reelId"
        return try {
            val uid = requireUserId()
            val markRef = db.collection("users").document(uid).collection("liked_reels").document(reelId)
            path = markRef.path
            if (isCurrentlyLiked) {
                markRef.delete().await()
                if (!sampleFlag && isPublic) {
                    db.collection("reels").document(reelId).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                markRef.set(
                    mapOf(
                        "userId" to uid,
                        "reelId" to reelId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                if (!sampleFlag && isPublic) {
                    db.collection("reels").document(reelId).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(reelId: String, isCurrentlySaved: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_reels/$reelId"
        return try {
            val uid = requireUserId()
            val markRef = db.collection("users").document(uid).collection("saved_reels").document(reelId)
            path = markRef.path
            if (isCurrentlySaved) {
                markRef.delete().await()
            } else {
                markRef.set(
                    mapOf(
                        "userId" to uid,
                        "reelId" to reelId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        creatorId: String,
        isCurrentlyFollowing: Boolean,
        isSampleCreator: Boolean,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/following/$creatorId"
        return try {
            val uid = requireUserId()
            check(uid != creatorId) { "You cannot follow yourself." }
            val followRef = db.collection("users").document(uid).collection("following").document(creatorId)
            path = followRef.path
            val delta = if (isCurrentlyFollowing) -1L else 1L
            if (isCurrentlyFollowing) {
                followRef.delete().await()
            } else {
                followRef.set(
                    mapOf(
                        "userId" to uid,
                        "creatorId" to creatorId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            // Keep own followingCount accurate (ignore gracefully if doc missing)
            try {
                db.collection("users").document(uid).update(
                    mapOf(
                        "followingCount" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } catch (_: Exception) {
            }
            // Update real creator's followersCount (sample creators have no Firestore user doc)
            if (!isSampleCreator) {
                try {
                    db.collection("users").document(creatorId).update(
                        mapOf(
                            "followersCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeCreator(
        creatorId: String,
        isCurrentlyLiked: Boolean,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/liked_creators/$creatorId"
        return try {
            val uid = requireUserId()
            val markRef = db.collection("users").document(uid).collection("liked_creators").document(creatorId)
            path = markRef.path
            if (isCurrentlyLiked) {
                markRef.delete().await()
            } else {
                markRef.set(
                    mapOf(
                        "userId" to uid,
                        "creatorId" to creatorId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        reelId: String,
        reelVisibility: ReelVisibility,
        authorName: String,
        authorHandle: String,
        text: String,
    ): Result<Unit> {
        val commentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "reels/$reelId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(280)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val commentRef = db.collection("reels").document(reelId).collection("comments").document(commentId)
            commentRef.set(
                mapOf(
                    "reelId" to reelId,
                    "reelVisibility" to reelVisibility.wireValue,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Creator" }.take(60),
                    "authorHandle" to authorHandle.trim().ifBlank { "@creator" }.take(40),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (reelVisibility == ReelVisibility.PUBLIC) {
                db.collection("reels").document(reelId).update(
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementShare(reelId: String, sampleFlag: Boolean, isPublic: Boolean): Result<Unit> {
        if (sampleFlag || !isPublic) return Result.success(Unit)
        val path = "reels/$reelId"
        return try {
            requireUserId()
            db.collection("reels").document(reelId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReel(reel: FeedReel): Result<Unit> {
        val path = "reels/${reel.id}"
        return try {
            val uid = requireUserId()
            check(reel.authorId == uid) { "You can only delete your own reels." }
            db.collection("reels").document(reel.id).delete().await()
            if (reel.sourceType == "device") {
                LocalVideoStorage.deleteLocalFiles(reel.videoSource, reel.thumbnailLocalPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
