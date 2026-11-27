package com.example.data.offline

import android.content.Context
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.SonoraDao
import com.example.data.model.SonoraTrack
import com.example.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    context: Context,
    private val dao: SonoraDao
) {
    private val appContext = context.applicationContext
    private val offlineDir = File(appContext.filesDir, "offline_tracks").apply { mkdirs() }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadTrack(track: SonoraTrack): Result<SonoraTrack> = withContext(Dispatchers.IO) {
        if (track.sourceType == TrackSource.BUNDLED) {
            return@withContext Result.success(track.copy(offlineReady = true))
        }
        val audioUrl = track.audioUrl
        if (!audioUrl.startsWith("http://") && !audioUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Track does not have a downloadable URL"))
        }

        val safeName = track.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(90)
        val destFile = File(offlineDir, "$safeName.mp3")
        val tempFile = File(offlineDir, "$safeName.tmp")

        return@withContext try {
            val request = Request.Builder().url(audioUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed with HTTP ${response.code}")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty audio response")
                )
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            val entity = DownloadedTrackEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                genre = track.genre,
                durationMs = track.durationMs,
                artworkUrl = track.artworkUrl,
                remoteAudioUrl = track.audioUrl,
                localFilePath = destFile.absolutePath,
                sourceType = track.sourceType.wireValue,
                lyrics = track.lyrics,
                downloadedAt = System.currentTimeMillis()
            )
            dao.upsertDownloadedTrack(entity)
            Result.success(entity.toDomain())
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Result.failure(e)
        }
    }

    suspend fun removeDownloadedTrack(trackId: String): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val existing = dao.getDownloadedTrack(trackId)
            if (existing != null) {
                val file = File(existing.localFilePath)
                if (file.exists()) file.delete()
                dao.deleteDownloadedTrack(trackId)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun totalOfflineStorageBytes(): Long = withContext(Dispatchers.IO) {
        offlineDir.listFiles()?.sumOf { it.length() } ?: 0L
    }
}
