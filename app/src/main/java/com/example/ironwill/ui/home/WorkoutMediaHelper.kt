package com.example.ironwill.ui.home

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object WorkoutMediaHelper {

    data class PendingVideoFile(
        val file: File,
        val fileProviderUri: Uri
    )

    fun createPendingVideoFile(context: Context, exerciseName: String): PendingVideoFile? {
        return try {
            val sanitizedName = exerciseName.replace(Regex("[^A-Za-z0-9_]"), "_").ifBlank { "Exercise" }
            val fileName = "IronWill_${sanitizedName}_${System.currentTimeMillis()}.mp4"
            val moviesDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                "IronWill"
            ).apply { mkdirs() }
            val videoFile = File(moviesDir, fileName)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
            PendingVideoFile(file = videoFile, fileProviderUri = uri)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveVideoToGallery(context: Context, sourceFile: File): Uri? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/IronWill")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val galleryUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            if (galleryUri != null) {
                try {
                    resolver.openOutputStream(galleryUri)?.use { out ->
                        sourceFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                    val updateValues = ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    }
                    resolver.update(galleryUri, updateValues, null, null)
                    sourceFile.delete()
                    return@withContext galleryUri
                } catch (_: Exception) {
                    try {
                        resolver.delete(galleryUri, null, null)
                    } catch (_: Exception) { }
                }
            }
        }

        // Fallback: keep FileProvider URI if MediaStore insert/copy is unavailable
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", sourceFile)
    }

    fun cleanupCancelledFile(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }
}
