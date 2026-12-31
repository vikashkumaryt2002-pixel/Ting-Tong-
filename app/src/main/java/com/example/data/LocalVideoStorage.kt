package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedVideo(
    val localVideoUri: String,
    val localThumbPath: String,
    val durationSec: Long,
)

/**
 * Copies user-picked Photo Picker videos into app-internal storage so uploaded reels
 * remain playable across restarts without requesting broad storage permissions.
 */
object LocalVideoStorage {
    private const val REELS_DIR = "tingtong_reels"
    private const val MAX_BYTES = 150L * 1024L * 1024L // 150 MB cap for HD/4K shorts

    suspend fun importPickedVideo(
        context: Context,
        sourceUri: Uri,
        reelId: String,
    ): Result<ImportedVideo> = withContext(Dispatchers.IO) {
        try {
            val safeDir = File(context.filesDir, REELS_DIR).apply { mkdirs() }
            val destFile = File(safeDir, "$reelId.mp4")

            var totalBytes = 0L
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_BYTES) {
                            destFile.delete()
                            return@withContext Result.failure(
                                IllegalArgumentException("Video must be 150 MB or smaller.")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(
                IllegalStateException("Could not read selected video.")
            )

            var durationSec = 0L
            var thumbPath = ""
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(destFile.absolutePath)
                val durationMs = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
                durationSec = (durationMs / 1000L).coerceIn(0L, 600L)

                val frame = retriever.getFrameAtTime(
                    500_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                )
                if (frame != null) {
                    val thumbFile = File(safeDir, "${reelId}_thumb.jpg")
                    FileOutputStream(thumbFile).use { out ->
                        frame.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    }
                    frame.recycle()
                    thumbPath = thumbFile.absolutePath
                }
            } catch (_: Exception) {
                // Keep video even if metadata frame extraction fails on an unusual codec.
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            Result.success(
                ImportedVideo(
                    localVideoUri = Uri.fromFile(destFile).toString(),
                    localThumbPath = thumbPath,
                    durationSec = durationSec,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteLocalFiles(videoSource: String, thumbPath: String) {
        try {
            if (videoSource.startsWith("file://")) {
                Uri.parse(videoSource).path?.let { File(it).delete() }
            }
            if (thumbPath.isNotBlank()) {
                File(thumbPath).delete()
            }
        } catch (_: Exception) {
        }
    }
}
