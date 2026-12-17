package com.moments.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom

/**
 * Serverless Firebase Firestore + Anonymous Auth real-time sync engine for 6-char Shared Albums.
 */
class SharedSyncManager(
    private val context: Context,
    private val dao: MomentDao,
    private val scope: CoroutineScope
) {
    private val listeners = mutableMapOf<String, ListenerRegistration>()
    private val random = SecureRandom()

    fun isFirebaseConfigured(): Boolean {
        return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }

    private suspend fun ensureSignedInUid(): String {
        if (!isFirebaseConfigured()) {
            throw IllegalStateException("Firebase is not configured yet (add app/google-services.json).")
        }
        val auth = FirebaseAuth.getInstance()
        val current = auth.currentUser
        if (current != null) return current.uid
        val result = auth.signInAnonymously().await()
        return result.user?.uid ?: throw IllegalStateException("Anonymous sign-in failed.")
    }

    private fun generateShareCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    fun startListeningAllSharedAlbums() {
        if (!isFirebaseConfigured()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                ensureSignedInUid()
                val shared = dao.getSharedAlbumsOnce()
                shared.forEach { item ->
                    val code = item.album.shareCode
                    if (!code.isNullOrBlank()) {
                        attachAlbumListener(item.album.id, code)
                    }
                }
            }
        }
    }

    fun stopAllListeners() {
        listeners.values.forEach { it.remove() }
        listeners.clear()
    }

    suspend fun sharePersonalAlbum(
        albumWithMoments: AlbumWithMoments,
        cloudName: String,
        uploadPreset: String
    ): String = withContext(Dispatchers.IO) {
        val uid = ensureSignedInUid()
        val db = FirebaseFirestore.getInstance()
        val album = albumWithMoments.album

        val code = album.shareCode ?: run {
            var candidate = generateShareCode()
            var attempts = 0
            while (attempts < 5 && db.collection("shared_albums").document(candidate).get().await().exists()) {
                candidate = generateShareCode()
                attempts++
            }
            candidate
        }

        // Upload any local moments to Cloudinary
        val uploadedMoments = albumWithMoments.moments.map { m ->
            val remoteUrl = CloudinaryUploader.upload(context, m.imageUri, cloudName, uploadPreset, "moments/$code")
            val remoteDocId = m.remoteId ?: m.id
            m.copy(imageUri = remoteUrl, remoteId = remoteDocId)
        }

        val resolvedCoverUrl = when {
            album.coverUri != null -> CloudinaryUploader.upload(context, album.coverUri, cloudName, uploadPreset, "moments/$code")
            uploadedMoments.isNotEmpty() -> uploadedMoments.first().imageUri
            else -> null
        }

        val albumData = hashMapOf(
            "title" to album.title.take(25),
            "location" to album.location.take(25),
            "season" to album.season.take(16),
            "subtitle" to album.subtitle.take(90),
            "coverUrl" to resolvedCoverUrl,
            "coverBiasX" to album.coverBiasX.toDouble(),
            "coverBiasY" to album.coverBiasY.toDouble(),
            "coverScale" to album.coverScale.toDouble(),
            "creatorUid" to uid,
            "memberUids" to listOf(uid),
            "updatedAt" to System.currentTimeMillis()
        )

        val albumRef = db.collection("shared_albums").document(code)
        albumRef.set(albumData).await()

        uploadedMoments.forEach { m ->
            val docId = m.remoteId ?: m.id
            albumRef.collection("moments").document(docId).set(momentToMap(m, uid)).await()
        }

        val updatedAlbum = album.copy(
            isShared = true,
            shareCode = code,
            isCreator = true,
            coverUri = resolvedCoverUrl ?: album.coverUri
        )
        dao.updateAlbum(updatedAlbum)
        if (uploadedMoments.isNotEmpty()) {
            dao.insertMoments(uploadedMoments)
        }
        attachAlbumListener(updatedAlbum.id, code)
        code
    }

    suspend fun joinByCode(rawCode: String): String = withContext(Dispatchers.IO) {
        val code = rawCode.trim().uppercase()
        if (code.length != 6) {
            throw IllegalArgumentException("Enter a valid 6-character code.")
        }

        val existing = dao.getAlbumByShareCode(code)
        if (existing != null) {
            attachAlbumListener(existing.album.id, code)
            return@withContext existing.album.id
        }

        val uid = ensureSignedInUid()
        val db = FirebaseFirestore.getInstance()
        val albumRef = db.collection("shared_albums").document(code)
        val snapshot = albumRef.get().await()
        if (!snapshot.exists()) {
            throw IllegalArgumentException("No shared album found for code $code.")
        }

        // Join as member
        albumRef.update(
            mapOf(
                "memberUids" to FieldValue.arrayUnion(uid),
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()

        val localAlbumId = "shared-$code"
        val isCreator = snapshot.getString("creatorUid") == uid
        val entity = AlbumEntity(
            id = localAlbumId,
            title = (snapshot.getString("title") ?: "Shared Album").take(25),
            location = (snapshot.getString("location") ?: "Shared Vine").take(25),
            season = (snapshot.getString("season") ?: "2026").take(16),
            subtitle = (snapshot.getString("subtitle") ?: "").take(90),
            coverUri = snapshot.getString("coverUrl"),
            coverBiasX = (snapshot.getDouble("coverBiasX") ?: 0.0).toFloat(),
            coverBiasY = (snapshot.getDouble("coverBiasY") ?: 0.0).toFloat(),
            coverScale = (snapshot.getDouble("coverScale") ?: 1.0).toFloat(),
            isShared = true,
            shareCode = code,
            isCreator = isCreator
        )
        dao.insertAlbum(entity)

        val momentsSnap = albumRef.collection("moments").get().await()
        val remoteMoments = momentsSnap.documents.mapNotNull { doc ->
            docToMomentEntity(doc.id, localAlbumId, doc.data)
        }
        if (remoteMoments.isNotEmpty()) {
            dao.insertMoments(remoteMoments)
        }

        attachAlbumListener(localAlbumId, code)
        localAlbumId
    }

    suspend fun pushAlbumUpdate(album: AlbumEntity, cloudName: String, uploadPreset: String) = withContext(Dispatchers.IO) {
        val code = album.shareCode ?: return@withContext
        if (!album.isShared || !isFirebaseConfigured()) return@withContext
        ensureSignedInUid()

        val remoteCoverUrl = album.coverUri?.let { uri ->
            if (uri.startsWith("http")) uri
            else CloudinaryUploader.upload(context, uri, cloudName, uploadPreset, "moments/$code")
        }

        FirebaseFirestore.getInstance()
            .collection("shared_albums")
            .document(code)
            .update(
                mapOf(
                    "title" to album.title.take(25),
                    "location" to album.location.take(25),
                    "season" to album.season.take(16),
                    "subtitle" to album.subtitle.take(90),
                    "coverUrl" to remoteCoverUrl,
                    "coverBiasX" to album.coverBiasX.toDouble(),
                    "coverBiasY" to album.coverBiasY.toDouble(),
                    "coverScale" to album.coverScale.toDouble(),
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    suspend fun pushNewMoments(
        album: AlbumEntity,
        moments: List<MomentEntity>,
        cloudName: String,
        uploadPreset: String
    ) = withContext(Dispatchers.IO) {
        val code = album.shareCode ?: return@withContext
        if (!album.isShared || !isFirebaseConfigured()) return@withContext
        val uid = ensureSignedInUid()
        val albumRef = FirebaseFirestore.getInstance().collection("shared_albums").document(code)

        val uploaded = moments.map { m ->
            val url = CloudinaryUploader.upload(context, m.imageUri, cloudName, uploadPreset, "moments/$code")
            val remoteDocId = m.remoteId ?: m.id
            val updated = m.copy(imageUri = url, remoteId = remoteDocId)
            albumRef.collection("moments").document(remoteDocId).set(momentToMap(updated, uid)).await()
            updated
        }
        dao.insertMoments(uploaded)
    }

    suspend fun pushMomentUpdate(album: AlbumEntity, moment: MomentEntity) = withContext(Dispatchers.IO) {
        val code = album.shareCode ?: return@withContext
        if (!album.isShared || !isFirebaseConfigured()) return@withContext
        ensureSignedInUid()
        val remoteDocId = moment.remoteId ?: moment.id
        FirebaseFirestore.getInstance()
            .collection("shared_albums")
            .document(code)
            .collection("moments")
            .document(remoteDocId)
            .update(
                mapOf(
                    "title" to moment.title.take(25),
                    "dateLabel" to moment.dateLabel.take(16),
                    "timeLabel" to moment.timeLabel.take(16),
                    "story" to moment.story.take(500),
                    "showTitle" to moment.showTitle,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    suspend fun leaveOrDeleteSharedAlbum(album: AlbumEntity) = withContext(Dispatchers.IO) {
        val code = album.shareCode
        if (!code.isNullOrBlank()) {
            listeners.remove(code)?.remove()
            listeners.remove("$code-meta")?.remove()
            if (isFirebaseConfigured()) {
                runCatching {
                    val uid = ensureSignedInUid()
                    val ref = FirebaseFirestore.getInstance().collection("shared_albums").document(code)
                    if (album.isCreator) {
                        val docs = ref.collection("moments").get().await()
                        docs.documents.forEach { it.reference.delete().await() }
                        ref.delete().await()
                    } else {
                        ref.update("memberUids", FieldValue.arrayRemove(uid)).await()
                    }
                }
            }
        }
        dao.deleteAlbum(album)
    }

    private fun attachAlbumListener(localAlbumId: String, shareCode: String) {
        if (listeners.containsKey(shareCode)) return
        val db = FirebaseFirestore.getInstance()
        val albumRef = db.collection("shared_albums").document(shareCode)

        val metaReg = albumRef.addSnapshotListener { snap, err ->
            if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
            scope.launch(Dispatchers.IO) {
                val existing = dao.getAlbumByShareCode(shareCode)?.album ?: return@launch
                dao.updateAlbum(
                    existing.copy(
                        title = (snap.getString("title") ?: existing.title).take(25),
                        location = (snap.getString("location") ?: existing.location).take(25),
                        season = (snap.getString("season") ?: existing.season).take(16),
                        subtitle = (snap.getString("subtitle") ?: existing.subtitle).take(90),
                        coverUri = snap.getString("coverUrl") ?: existing.coverUri,
                        coverBiasX = (snap.getDouble("coverBiasX") ?: existing.coverBiasX.toDouble()).toFloat(),
                        coverBiasY = (snap.getDouble("coverBiasY") ?: existing.coverBiasY.toDouble()).toFloat(),
                        coverScale = (snap.getDouble("coverScale") ?: existing.coverScale.toDouble()).toFloat()
                    )
                )
            }
        }

        val reg = albumRef.collection("moments").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            scope.launch(Dispatchers.IO) {
                val existingByRemote = dao.getMomentsForAlbumOnce(localAlbumId)
                    .associateBy { it.remoteId ?: it.id }

                val merged = snap.documents.mapNotNull { doc ->
                    val existing = existingByRemote[doc.id]
                    val remote = docToMomentEntity(doc.id, localAlbumId, doc.data) ?: return@mapNotNull null
                    if (existing != null) remote.copy(id = existing.id) else remote
                }
                dao.deleteMomentsForAlbum(localAlbumId)
                if (merged.isNotEmpty()) {
                    dao.insertMoments(merged)
                }
            }
        }
        listeners[shareCode] = reg
        listeners["$shareCode-meta"] = metaReg
    }

    private fun momentToMap(m: MomentEntity, uid: String): Map<String, Any> = hashMapOf(
        "title" to m.title.take(25),
        "dateLabel" to m.dateLabel.take(16),
        "timeLabel" to m.timeLabel.take(16),
        "aspectRatio" to m.aspectRatio.toDouble(),
        "story" to m.story.take(500),
        "imageUrl" to m.imageUri,
        "sortOrder" to m.sortOrder,
        "showTitle" to m.showTitle,
        "updatedAt" to System.currentTimeMillis(),
        "authorUid" to uid
    )

    private fun docToMomentEntity(
        remoteId: String,
        localAlbumId: String,
        data: Map<String, Any>?
    ): MomentEntity? {
        data ?: return null
        val imageUrl = data["imageUrl"] as? String ?: return null
        return MomentEntity(
            id = "rem-$localAlbumId-$remoteId",
            albumId = localAlbumId,
            title = (data["title"] as? String ?: "Moment").take(25),
            dateLabel = (data["dateLabel"] as? String ?: "").take(16),
            timeLabel = (data["timeLabel"] as? String ?: "").take(16),
            aspectRatio = ((data["aspectRatio"] as? Number)?.toFloat() ?: 1.33f).coerceIn(0.45f, 2.2f),
            story = data["story"] as? String ?: "",
            imageUri = imageUrl,
            sortOrder = (data["sortOrder"] as? Number)?.toInt() ?: 0,
            showTitle = data["showTitle"] as? Boolean ?: true,
            remoteId = remoteId
        )
    }
}
