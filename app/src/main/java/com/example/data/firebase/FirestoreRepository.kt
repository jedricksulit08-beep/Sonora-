package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.FirestoreCatalogTrack
import com.example.data.model.FirestoreLikedTrack
import com.example.data.model.FirestoreOwnerUpdate
import com.example.data.model.FirestorePlaylist
import com.example.data.model.FirestorePlaylistEntry
import com.example.data.model.FirestoreSearchHistory
import com.example.data.model.SonoraTrack
import com.example.data.model.buildPlaylistCreatePayload
import com.example.data.model.toFirestoreTrackPayload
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

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun safeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { UUID.randomUUID().toString().replace("-", "_") }
    }

    private fun <T> Flow<T>.logAndRethrowFirestoreError(
        operationType: OperationType,
        path: String,
        expectedUid: String? = null
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw firestoreError ?: error
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val displayName = (user.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Sonora Listener").take(80)
            val photoUrl = user.photoUrl?.toString()?.take(600)

            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePlaylists(userId: String): Flow<List<FirestorePlaylist>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestorePlaylist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path, userId)
        )
    }

    fun observePlaylistEntries(userId: String, playlistId: String): Flow<List<FirestorePlaylistEntry>> = flow {
        require(userId.isNotBlank() && playlistId.isNotBlank())
        val path = "users/$userId/playlists/$playlistId/entries"
        emitAll(
            db.collection("users").document(userId)
                .collection("playlists").document(playlistId)
                .collection("entries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestorePlaylistEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path, userId)
        )
    }

    suspend fun createPlaylist(
        userId: String,
        name: String,
        description: String,
        coverKey: String
    ): Result<String> {
        var docPath = "users/$userId/playlists"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val trimmedName = name.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 60) {
                "Playlist name must be 1 to 60 characters."
            }
            val newId = "pl_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("users").document(uid).collection("playlists").document(newId)
            docPath = docRef.path
            docRef.set(buildPlaylistCreatePayload(uid, trimmedName, description, coverKey)).await()
            Result.success(newId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistDetails(
        userId: String,
        playlistId: String,
        name: String,
        description: String
    ): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val trimmedName = name.trim()
            require(playlistId.isNotBlank() && trimmedName.isNotEmpty() && trimmedName.length <= 60)
            val updates = mapOf<String, Any>(
                "name" to trimmedName,
                "description" to description.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(docPath).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(userId: String, playlistId: String): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val entriesSnap = db.document(docPath).collection("entries").get().await()
            val batch = db.batch()
            entriesSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.document(docPath))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTrackToPlaylist(userId: String, playlistId: String, track: SonoraTrack): Result<Unit> {
        val safeTrackId = safeDocId(track.id)
        val entryPath = "users/$userId/playlists/$playlistId/entries/$safeTrackId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val playlistRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            val entryRef = playlistRef.collection("entries").document(safeTrackId)
            val existingEntry = entryRef.get().await()
            if (!existingEntry.exists()) {
                val payload = track.toFirestoreTrackPayload(
                    userId = uid,
                    extraFields = mapOf(
                        "playlistId" to playlistId,
                        "addedAt" to FieldValue.serverTimestamp()
                    )
                )
                val batch = db.batch()
                batch.set(entryRef, payload)
                batch.update(
                    playlistRef,
                    mapOf(
                        "trackCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, entryPath)
            Result.failure(e)
        }
    }

    suspend fun removeTrackFromPlaylist(userId: String, playlistId: String, trackId: String): Result<Unit> {
        val safeTrackId = safeDocId(trackId)
        val entryPath = "users/$userId/playlists/$playlistId/entries/$safeTrackId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val playlistRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            val entryRef = playlistRef.collection("entries").document(safeTrackId)
            val snap = entryRef.get().await()
            if (snap.exists()) {
                val count = (playlistRef.get().await().getLong("trackCount") ?: 1L).coerceAtLeast(1L)
                val batch = db.batch()
                batch.delete(entryRef)
                batch.update(
                    playlistRef,
                    mapOf(
                        "trackCount" to (count - 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, entryPath)
            Result.failure(e)
        }
    }

    fun observeLikedTracks(userId: String): Flow<List<FirestoreLikedTrack>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/liked_tracks"
        emitAll(
            db.collection("users").document(userId).collection("liked_tracks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreLikedTrack::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path, userId)
        )
    }

    suspend fun toggleLikeTrack(userId: String, track: SonoraTrack, currentlyLiked: Boolean): Result<Unit> {
        val safeTrackId = safeDocId(track.id)
        val docPath = "users/$userId/liked_tracks/$safeTrackId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.document(docPath)
            if (currentlyLiked) {
                docRef.delete().await()
            } else {
                val payload = track.toFirestoreTrackPayload(
                    userId = uid,
                    extraFields = mapOf("likedAt" to FieldValue.serverTimestamp())
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeSearchHistory(userId: String): Flow<List<FirestoreSearchHistory>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/search_history"
        emitAll(
            db.collection("users").document(userId).collection("search_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreSearchHistory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveSearchHistory(userId: String, query: String): Result<Unit> {
        val trimmed = query.trim().take(100)
        if (trimmed.isBlank()) return Result.success(Unit)
        val historyId = "q_${safeDocId(trimmed.lowercase())}".take(120)
        val docPath = "users/$userId/search_history/$historyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "query" to trimmed,
                "searchedAt" to FieldValue.serverTimestamp()
            )
            db.document(docPath).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistory(userId: String, historyId: String): Result<Unit> {
        val docPath = "users/$userId/search_history/$historyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearSearchHistory(userId: String): Result<Unit> {
        val path = "users/$userId/search_history"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("users").document(uid).collection("search_history").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePublicCatalogTracks(): Flow<List<FirestoreCatalogTrack>> = flow {
        requireUserId()
        val path = "catalog_tracks"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCatalogTrack::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path)
        )
    }

    fun observeAllCatalogTracksForAdmin(): Flow<List<FirestoreCatalogTrack>> = flow {
        requireUserId()
        val path = "catalog_tracks"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCatalogTrack::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path)
        )
    }

    suspend fun saveCatalogTrack(
        trackId: String?,
        title: String,
        artist: String,
        album: String,
        genre: String,
        durationMs: Long,
        artworkUrl: String?,
        audioUrl: String,
        lyrics: String?,
        featured: Boolean,
        visibility: String
    ): Result<Unit> {
        val id = trackId?.takeIf { it.isNotBlank() }?.let { safeDocId(it) }
            ?: "cat_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "catalog_tracks/$id"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanArtist = artist.trim().take(100)
            val cleanAudio = audioUrl.trim().take(800)
            require(cleanTitle.isNotEmpty() && cleanArtist.isNotEmpty() && cleanAudio.isNotEmpty()) {
                "Title, artist, and audio URL are required."
            }
            val safeVis = if (visibility == "hidden") "hidden" else "public"
            val docRef = db.collection("catalog_tracks").document(id)

            if (trackId.isNullOrBlank()) {
                val payload = mapOf<String, Any?>(
                    "title" to cleanTitle,
                    "artist" to cleanArtist,
                    "album" to album.trim().take(120),
                    "genre" to genre.trim().take(60).ifBlank { "Ambient" },
                    "durationMs" to durationMs.coerceIn(0L, 7_200_000L),
                    "artworkUrl" to artworkUrl?.trim()?.take(600)?.takeIf { it.isNotEmpty() },
                    "audioUrl" to cleanAudio,
                    "lyrics" to lyrics?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                    "featured" to featured,
                    "visibility" to safeVis,
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "artist" to cleanArtist,
                    "album" to album.trim().take(120),
                    "genre" to genre.trim().take(60).ifBlank { "Ambient" },
                    "durationMs" to durationMs.coerceIn(0L, 7_200_000L),
                    "audioUrl" to cleanAudio,
                    "featured" to featured,
                    "visibility" to safeVis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                artworkUrl?.trim()?.take(600)?.takeIf { it.isNotEmpty() }?.let { updates["artworkUrl"] = it }
                lyrics?.trim()?.take(4000)?.takeIf { it.isNotEmpty() }?.let { updates["lyrics"] = it }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCatalogTrack(trackId: String): Result<Unit> {
        val docPath = "catalog_tracks/$trackId"
        return try {
            requireUserId()
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observePublicOwnerUpdates(): Flow<List<FirestoreOwnerUpdate>> = flow {
        requireUserId()
        val path = "owner_updates"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreOwnerUpdate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path)
        )
    }

    fun observeAllOwnerUpdatesForAdmin(): Flow<List<FirestoreOwnerUpdate>> = flow {
        requireUserId()
        val path = "owner_updates"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreOwnerUpdate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrowFirestoreError(OperationType.LIST, path)
        )
    }

    suspend fun saveOwnerUpdate(
        updateId: String?,
        title: String,
        message: String,
        versionTag: String,
        category: String,
        pinned: Boolean,
        visibility: String
    ): Result<Unit> {
        val id = updateId?.takeIf { it.isNotBlank() }?.let { safeDocId(it) }
            ?: "upd_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "owner_updates/$id"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanMsg = message.trim().take(600)
            val cleanVersion = versionTag.trim().take(24).ifBlank { "v1.0" }
            require(cleanTitle.isNotEmpty() && cleanMsg.isNotEmpty()) {
                "Title and message are required."
            }
            val safeCat = if (category in setOf("release", "drop", "maintenance", "notice")) category else "release"
            val safeVis = if (visibility == "draft") "draft" else "public"
            val docRef = db.collection("owner_updates").document(id)

            if (updateId.isNullOrBlank()) {
                val payload = mapOf<String, Any>(
                    "title" to cleanTitle,
                    "message" to cleanMsg,
                    "versionTag" to cleanVersion,
                    "category" to safeCat,
                    "pinned" to pinned,
                    "visibility" to safeVis,
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf<String, Any>(
                    "title" to cleanTitle,
                    "message" to cleanMsg,
                    "versionTag" to cleanVersion,
                    "category" to safeCat,
                    "pinned" to pinned,
                    "visibility" to safeVis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnerUpdate(updateId: String): Result<Unit> {
        val docPath = "owner_updates/$updateId"
        return try {
            requireUserId()
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
