package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ContentFormat
import com.example.data.CreatorSummary
import com.example.data.FeedReel
import com.example.data.LocalVideoStorage
import com.example.data.Reel
import com.example.data.ReelCategory
import com.example.data.ReelComment
import com.example.data.ReelVisibility
import com.example.data.SampleReels
import com.example.data.TingTongRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class TingTongViewModel(
    private val repository: TingTongRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser,
) : ViewModel() {

    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _randomSeed = MutableStateFlow(Random.nextInt())
    val randomSeed: StateFlow<Int> = _randomSeed.asStateFlow()

    private val _sampleComments = MutableStateFlow(SampleReels.defaultCommentsByReel)
    val sampleComments: StateFlow<Map<String, List<ReelComment>>> = _sampleComments.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private fun <T> Flow<T>.asUiState(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("profile")

    val publicFirestoreReels: StateFlow<UiState<List<Reel>>> =
        repository.observePublicReels().asUiState("public reels")

    val myFirestoreReels: StateFlow<UiState<List<Reel>>> =
        repository.observeMyReels(currentUserId).asUiState("my reels")

    val likedIds: StateFlow<Set<String>> =
        repository.observeLikedReelIds(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val savedIds: StateFlow<Set<String>> =
        repository.observeSavedReelIds(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val likedCreatorIds: StateFlow<Set<String>> =
        repository.observeLikedCreatorIds(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    /** Combined For You feed: latest user reels + curated streaming reels. */
    val forYouFeed: StateFlow<List<FeedReel>> =
        combine(publicFirestoreReels, myFirestoreReels) { publicState, myState ->
            val cloudPublic = (publicState as? UiState.Success)?.data.orEmpty().map { it.toFeedReel() }
            val myLocalOnly = (myState as? UiState.Success)?.data.orEmpty()
                .filter { it.visibility == ReelVisibility.PRIVATE.wireValue }
                .map { it.toFeedReel() }
            (cloudPublic + SampleReels.curated).distinctBy { it.id }
                .ifEmpty { SampleReels.curated + myLocalOnly }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SampleReels.curated)

    /** Shuffled Random videos feed — re-shuffles cleanly on every shuffle tap. */
    val randomFeed: StateFlow<List<FeedReel>> =
        combine(forYouFeed, _randomSeed) { feed, seed ->
            feed.shuffled(Random(seed))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SampleReels.curated)

    val myFeedReels: StateFlow<List<FeedReel>> =
        myFirestoreReels.map { state ->
            (state as? UiState.Success)?.data.orEmpty().map { it.toFeedReel() }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val savedFeedReels: StateFlow<List<FeedReel>> =
        combine(forYouFeed, myFeedReels, savedIds) { publicList, myList, saved ->
            val all = (myList + publicList).distinctBy { it.id }
            all.filter { it.id in saved }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(firebaseUser).onFailure { err ->
                Log.w(TAG, "Profile ensure warning: ${err.message}")
            }
        }
    }

    fun clearSnack() {
        _snackMessage.value = null
    }

    fun showSnack(msg: String) {
        _snackMessage.value = msg
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun shuffleRandomFeed() {
        _randomSeed.value = Random.nextInt()
        _snackMessage.value = "Shuffled random reels!"
    }

    fun currentDisplayName(): String {
        val prof = (profileState.value as? UiState.Success)?.data
        return prof?.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
            ?: "Ting Tong Creator"
    }

    fun currentHandle(): String {
        val prof = (profileState.value as? UiState.Success)?.data
        return prof?.handle?.takeIf { it.isNotBlank() }
            ?: "@creator_${currentUserId.take(4).lowercase()}"
    }

    fun currentPhotoUrl(): String {
        val prof = (profileState.value as? UiState.Success)?.data
        return prof?.photoUrl?.takeIf { it.isNotBlank() }
            ?: firebaseUser.photoUrl?.toString().orEmpty()
    }

    fun toggleLike(reel: FeedReel) {
        val isLiked = reel.id in likedIds.value
        viewModelScope.launch {
            repository.toggleLike(
                reelId = reel.id,
                isCurrentlyLiked = isLiked,
                sampleFlag = reel.sampleFlag,
                isPublic = reel.visibility == ReelVisibility.PUBLIC,
            ).onFailure {
                _snackMessage.value = it.message ?: "Could not update like."
            }
        }
    }

    fun toggleSave(reel: FeedReel) {
        val isSaved = reel.id in savedIds.value
        viewModelScope.launch {
            repository.toggleSave(reel.id, isSaved)
                .onSuccess {
                    _snackMessage.value = if (isSaved) "Removed from Saved" else "Saved to your collection"
                }
                .onFailure {
                    _snackMessage.value = it.message ?: "Could not update bookmark."
                }
        }
    }

    fun observeCreatorProfile(creator: CreatorSummary): Flow<UserProfile?> =
        if (creator.sampleFlag) flowOf(null)
        else repository.observePublicCreatorProfile(creator.id).catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(null)
        }

    fun toggleFollow(creator: CreatorSummary) {
        if (creator.id == currentUserId) return
        val isFollowing = creator.id in followingIds.value
        viewModelScope.launch {
            repository.toggleFollow(
                creatorId = creator.id,
                isCurrentlyFollowing = isFollowing,
                isSampleCreator = creator.sampleFlag,
            ).onSuccess {
                _snackMessage.value = if (isFollowing) {
                    "Unfollowed ${creator.handle}"
                } else {
                    "Following ${creator.handle}!"
                }
            }.onFailure {
                _snackMessage.value = it.message ?: "Could not update follow status."
            }
        }
    }

    fun toggleLikeCreator(creator: CreatorSummary) {
        if (creator.id == currentUserId) return
        val isLiked = creator.id in likedCreatorIds.value
        viewModelScope.launch {
            repository.toggleLikeCreator(
                creatorId = creator.id,
                isCurrentlyLiked = isLiked,
            ).onSuccess {
                _snackMessage.value = if (isLiked) {
                    "Removed like from ${creator.handle}"
                } else {
                    "You liked ${creator.displayName}!"
                }
            }.onFailure {
                _snackMessage.value = it.message ?: "Could not update like."
            }
        }
    }

    fun recordShare(reel: FeedReel) {
        viewModelScope.launch {
            repository.incrementShare(
                reelId = reel.id,
                sampleFlag = reel.sampleFlag,
                isPublic = reel.visibility == ReelVisibility.PUBLIC,
            )
        }
    }

    fun observeComments(reel: FeedReel): Flow<List<ReelComment>> =
        if (reel.sampleFlag) {
            _sampleComments.map { it[reel.id].orEmpty() }
        } else if (reel.visibility == ReelVisibility.PUBLIC) {
            repository.observeComments(reel.id).catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
        } else {
            flowOf(emptyList())
        }

    fun postComment(reel: FeedReel, text: String, onDone: () -> Unit) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (reel.sampleFlag) {
            val newComment = ReelComment(
                id = "local_${UUID.randomUUID().toString().take(8)}",
                reelId = reel.id,
                reelVisibility = ReelVisibility.PUBLIC.wireValue,
                authorId = currentUserId,
                authorName = currentDisplayName(),
                authorHandle = currentHandle(),
                text = clean.take(280),
                createdAt = Timestamp.now(),
            )
            val currentMap = _sampleComments.value.toMutableMap()
            val list = currentMap[reel.id].orEmpty()
            currentMap[reel.id] = listOf(newComment) + list
            _sampleComments.value = currentMap
            onDone()
            return
        }
        viewModelScope.launch {
            repository.addComment(
                reelId = reel.id,
                reelVisibility = reel.visibility,
                authorName = currentDisplayName(),
                authorHandle = currentHandle(),
                text = clean,
            ).onSuccess {
                onDone()
            }.onFailure {
                _snackMessage.value = it.message ?: "Failed to post comment."
            }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateUserProfile(displayName, handle, bio)
                .onSuccess {
                    _snackMessage.value = "Profile updated!"
                    onSuccess()
                }
                .onFailure {
                    _snackMessage.value = it.message ?: "Could not update profile."
                }
        }
    }

    fun publishReel(
        context: Context,
        pickedVideoUri: Uri?,
        remoteHttpsUrl: String,
        caption: String,
        musicTrack: String,
        category: ReelCategory,
        visibility: ReelVisibility,
        contentFormat: ContentFormat = ContentFormat.SHORT,
        onPublished: () -> Unit,
    ) {
        if (_isPublishing.value) return
        val useRemote = pickedVideoUri == null && remoteHttpsUrl.trim().isNotBlank()
        if (!useRemote && pickedVideoUri == null) {
            _snackMessage.value = "Pick a video or paste a valid HTTPS MP4 URL."
            return
        }
        if (useRemote && !remoteHttpsUrl.trim().startsWith("https://")) {
            _snackMessage.value = "Video URL must start with https://"
            return
        }

        _isPublishing.value = true
        viewModelScope.launch {
            val reelId = repository.newSafeReelId()
            val result = try {
                val (videoSource, sourceType, thumbPath, duration) = if (pickedVideoUri != null) {
                    val imported = LocalVideoStorage.importPickedVideo(
                        context = context.applicationContext,
                        sourceUri = pickedVideoUri,
                        reelId = reelId,
                    ).getOrElse { err ->
                        _snackMessage.value = err.message ?: "Failed to import video."
                        _isPublishing.value = false
                        return@launch
                    }
                    Quad(imported.localVideoUri, "device", imported.localThumbPath, imported.durationSec)
                } else {
                    Quad(remoteHttpsUrl.trim(), "remote", "", 0L)
                }

                repository.createReel(
                    reelId = reelId,
                    authorName = currentDisplayName(),
                    authorHandle = currentHandle(),
                    authorPhotoUrl = currentPhotoUrl(),
                    caption = caption,
                    musicTrack = musicTrack,
                    category = category,
                    videoSource = videoSource,
                    sourceType = sourceType,
                    thumbnailLocalPath = thumbPath,
                    durationSec = duration,
                    visibility = visibility,
                    contentFormat = contentFormat,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            _isPublishing.value = false
            result.onSuccess {
                val label = if (contentFormat == ContentFormat.VIDEO) "Video" else "Short"
                _snackMessage.value = "$label published to Ting Tong!"
                onPublished()
            }.onFailure { err ->
                _snackMessage.value = err.message ?: "Upload failed. Please try again."
            }
        }
    }

    fun deleteReel(reel: FeedReel) {
        if (reel.sampleFlag || reel.authorId != currentUserId) return
        viewModelScope.launch {
            repository.deleteReel(reel)
                .onSuccess { _snackMessage.value = "Reel deleted." }
                .onFailure { _snackMessage.value = it.message ?: "Could not delete reel." }
        }
    }

    private fun Reel.toFeedReel(): FeedReel = FeedReel(
        id = id,
        authorId = authorId,
        authorName = authorName,
        authorHandle = authorHandle,
        authorPhotoUrl = authorPhotoUrl,
        caption = caption,
        hashtags = hashtags,
        musicTrack = musicTrack,
        category = ReelCategory.fromWire(category),
        videoSource = videoSource,
        sourceType = sourceType,
        fallbackThumbRes = SampleReels.resolveThumbRes(thumbnailResKey),
        thumbnailLocalPath = thumbnailLocalPath,
        durationSec = durationSec,
        visibility = ReelVisibility.fromWire(visibility),
        contentFormat = ContentFormat.fromWire(contentFormat),
        likesCount = likesCount,
        commentsCount = commentsCount,
        sharesCount = sharesCount,
        createdAt = createdAt,
        sampleFlag = false,
    )

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private companion object {
        const val TAG = "TingTongVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
