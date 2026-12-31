package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ReelCategory(val wireValue: String, val label: String) {
    TRENDING("trending", "Trending"),
    DANCE("dance", "Dance"),
    COMEDY("comedy", "Comedy"),
    TRAVEL("travel", "Travel"),
    FOOD("food", "Food"),
    MUSIC("music", "Music"),
    OTHER("other", "More");

    companion object {
        fun fromWire(raw: String?): ReelCategory =
            entries.firstOrNull { it.wireValue == raw } ?: OTHER
    }
}

enum class ReelVisibility(val wireValue: String, val label: String) {
    PUBLIC("public", "Public"),
    PRIVATE("private", "Only Me");

    companion object {
        fun fromWire(raw: String?): ReelVisibility =
            entries.firstOrNull { it.wireValue == raw } ?: PUBLIC
    }
}

enum class ContentFormat(val wireValue: String, val label: String) {
    SHORT("short", "Short"),
    VIDEO("video", "Video");

    companion object {
        fun fromWire(raw: String?): ContentFormat =
            entries.firstOrNull { it.wireValue == raw } ?: SHORT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserReelMark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reelId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Reel(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val musicTrack: String = "",
    val category: String = "trending",
    val videoSource: String = "",
    val sourceType: String = "remote",
    val thumbnailResKey: String = "",
    val thumbnailLocalPath: String = "",
    val durationSec: Long = 0L,
    val visibility: String = "public",
    val contentFormat: String = "short",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReelComment(
    @DocumentId val id: String = "",
    val reelId: String = "",
    val reelVisibility: String = "public",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * UI-ready reel item uniting user-uploaded Firestore reels with curated random streaming videos.
 */
data class FeedReel(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val authorPhotoUrl: String,
    val caption: String,
    val hashtags: List<String>,
    val musicTrack: String,
    val category: ReelCategory,
    val videoSource: String,
    val sourceType: String,
    @DrawableRes val fallbackThumbRes: Int,
    val thumbnailLocalPath: String,
    val durationSec: Long,
    val visibility: ReelVisibility,
    val contentFormat: ContentFormat = ContentFormat.SHORT,
    val likesCount: Long,
    val commentsCount: Long,
    val sharesCount: Long,
    val createdAt: Timestamp?,
    val sampleFlag: Boolean,
)

/** Public identity passed when opening a creator's profile screen from a reel or card. */
data class CreatorSummary(
    val id: String,
    val displayName: String,
    val handle: String,
    val photoUrl: String = "",
    val sampleFlag: Boolean = false,
)

fun FeedReel.toCreatorSummary(): CreatorSummary = CreatorSummary(
    id = authorId,
    displayName = authorName,
    handle = authorHandle,
    photoUrl = authorPhotoUrl,
    sampleFlag = sampleFlag,
)

fun formatCompactCount(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> {
            val valM = safe / 100_000L / 10.0
            if (valM % 1.0 == 0.0) "${valM.toInt()}M" else "${valM}M"
        }
        safe >= 1_000L -> {
            val valK = safe / 100L / 10.0
            if (valK % 1.0 == 0.0) "${valK.toInt()}K" else "${valK}K"
        }
        else -> safe.toString()
    }
}

fun extractHashtags(caption: String): List<String> {
    val regex = Regex("#([A-Za-z0-9_]+)")
    return regex.findAll(caption)
        .map { "#${it.groupValues[1].take(39)}" }
        .distinct()
        .take(8)
        .toList()
}
