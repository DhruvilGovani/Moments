package com.moments.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

data class DriveAccountInfo(
    val displayName: String,
    val email: String,
    val photoUrl: String?
)

data class DriveMember(
    val permissionId: String,
    val displayName: String,
    val email: String,
    val photoLink: String?,
    val isGardener: Boolean
)

data class EnableShareResult(
    val ok: Boolean,
    val album: AlbumEntity? = null,
    val moments: List<MomentEntity> = emptyList(),
    val error: String? = null
)

data class JoinAlbumResult(
    val ok: Boolean,
    val noAccess: Boolean = false,
    val album: AlbumEntity? = null,
    val moments: List<MomentEntity> = emptyList(),
    val error: String? = null
)

data class SyncAlbumResult(
    val ok: Boolean,
    val album: AlbumEntity? = null,
    val toUpsert: List<MomentEntity> = emptyList(),
    val toDelete: List<MomentEntity> = emptyList(),
    val addedCount: Int = 0,
    val updatedCount: Int = 0,
    val removedCount: Int = 0,
    val uploadedCount: Int = 0,
    val error: String? = null
)

/**
 * Pure Google Drive REST v3 engine for BYO-15GB collaborative albums (zero Firebase/servers).
 *
 * Storage model on personal Google Drive (My Drive):
 * - Files uploaded into a shared folder belong to the UPLOADER and count against
 *   their own 15 GB Drive quota, not the album creator's.
 * - Each moment has its own JSON file under _moments/ so simultaneous edits never collide.
 * - Folder permissions act as the live Members list; the creator (owner) is the Gardener
 *   and can add emails or kick members directly via Drive Permissions API.
 */
object DriveSyncManager {
    const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive"
    private const val DRIVE_API = "https://www.googleapis.com/drive/v3"
    private const val DRIVE_UPLOAD_API = "https://www.googleapis.com/upload/drive/v3"
    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    private const val ALBUM_META_NAME = "album.json"
    private const val MOMENTS_META_FOLDER = "_moments"
    private const val REGULAR_MEDIA_DIR = "regular_media"
    private const val DRIVE_TEMP_DIR = "drive_sync_tmp"
    private const val BUFFER_BYTES = 64 * 1024

    fun buildSignInIntent(context: Context): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestScopes(Scope(DRIVE_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, gso).signInIntent
    }

    fun getAccountInfo(context: Context): DriveAccountInfo? {
        val acct = GoogleSignIn.getLastSignedInAccount(context) ?: return null
        val email = acct.email ?: return null
        if (!GoogleSignIn.hasPermissions(acct, Scope(DRIVE_SCOPE))) return null
        return DriveAccountInfo(
            displayName = acct.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@'),
            email = email,
            photoUrl = acct.photoUrl?.toString()
        )
    }

    fun signOut(context: Context, onComplete: () -> Unit = {}) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, gso).signOut().addOnCompleteListener {
            onComplete()
        }
    }

    fun buildDriveFolderUrl(folderId: String): String =
        "https://drive.google.com/drive/folders/$folderId"

    fun buildMomentsJoinLink(folderId: String): String =
        "moments://join?folder=$folderId"

    /** Extracts a Google Drive folder ID from a Moments link, Drive URL, or raw ID. */
    fun parseFolderId(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        val uriParsed = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            null
        }

        val candidate = when {
            uriParsed?.scheme.equals("moments", ignoreCase = true) ->
                uriParsed?.getQueryParameter("folder")
            trimmed.contains("/folders/") ->
                trimmed.substringAfter("/folders/")
                    .substringBefore('?')
                    .substringBefore('/')
                    .substringBefore('#')
            uriParsed?.getQueryParameter("id") != null ->
                uriParsed.getQueryParameter("id")
            else -> trimmed
        }?.trim() ?: return null

        return if (candidate.length >= 10 && candidate.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
            candidate
        } else {
            null
        }
    }

    /** Creates a shared Drive folder for an existing album and uploads all its moments. */
    suspend fun enableLiveSharing(
        context: Context,
        albumWithMoments: AlbumWithMoments
    ): EnableShareResult = withContext(Dispatchers.IO) {
        val account = getSignedInGoogleAccount(context)
            ?: return@withContext EnableShareResult(ok = false, error = "Sign in with Google first")
        val token = fetchToken(context, account)
            ?: return@withContext EnableShareResult(ok = false, error = "Couldn't get Google Drive permission. Try signing in again.")

        val album = albumWithMoments.album
        val folderId = createFolder(context, account, token, "Moments — ${album.title}", null)
            ?: return@withContext EnableShareResult(ok = false, error = "Couldn't create folder on Google Drive")
        val metaFolderId = createFolder(context, account, token, MOMENTS_META_FOLDER, folderId)
            ?: return@withContext EnableShareResult(ok = false, error = "Couldn't set up album metadata folder")

        val now = System.currentTimeMillis()
        val email = account.email ?: ""
        val uriToDriveId = mutableMapOf<String, String>()
        val updatedMoments = mutableListOf<MomentEntity>()

        albumWithMoments.moments.sortedBy { it.sortOrder }.forEachIndexed { idx, moment ->
            val driveFileId = uriToDriveId[moment.imageUri] ?: uploadLocalMedia(
                context = context,
                account = account,
                folderId = folderId,
                localUri = moment.imageUri,
                isVideo = moment.isVideo,
                displayName = buildMediaName(idx, moment.isVideo, moment.imageUri)
            )
            if (driveFileId != null) {
                uriToDriveId[moment.imageUri] = driveFileId
                val updated = moment.copy(
                    sortOrder = idx,
                    driveFileId = driveFileId,
                    ownerEmail = moment.ownerEmail ?: email,
                    updatedAt = now
                )
                val metaId = createJsonFile(
                    context = context,
                    account = account,
                    parentId = metaFolderId,
                    name = momentMetaFileName(updated.id),
                    json = encodeMomentMeta(updated, deleted = false)
                )
                updatedMoments.add(updated.copy(driveMetaFileId = metaId))
            } else {
                updatedMoments.add(moment)
            }
        }

        val coverDriveId = album.coverUri?.let { cover ->
            uriToDriveId[cover] ?: uploadLocalMedia(
                context = context,
                account = account,
                folderId = folderId,
                localUri = cover,
                isVideo = false,
                displayName = "cover_${UUID.randomUUID().toString().take(6)}.jpg"
            )
        }

        val updatedAlbum = album.copy(
            driveFolderId = folderId,
            isSharedAlbum = true,
            isGardener = true,
            lastSyncedAt = now
        )
        createJsonFile(
            context = context,
            account = account,
            parentId = folderId,
            name = ALBUM_META_NAME,
            json = encodeAlbumMeta(updatedAlbum, coverDriveId)
        )

        EnableShareResult(
            ok = true,
            album = updatedAlbum,
            moments = updatedMoments
        )
    }

    /** Lists everyone with access to a shared album folder directly from Google Drive. */
    suspend fun listMembers(
        context: Context,
        folderId: String
    ): Result<List<DriveMember>> = withContext(Dispatchers.IO) {
        val account = getSignedInGoogleAccount(context)
            ?: return@withContext Result.failure(IllegalStateException("Sign in with Google first"))
        val fields = URLEncoder.encode("permissions(id,role,type,emailAddress,displayName,photoLink)", "UTF-8")
        val url = "$DRIVE_API/files/$folderId/permissions?fields=$fields"
        val resp = authedRequest(context, account, "GET", url)
        if (resp.code !in 200..299) {
            return@withContext Result.failure(IllegalStateException("Couldn't load members (HTTP ${resp.code})"))
        }
        val arr = try {
            JSONObject(resp.body).optJSONArray("permissions") ?: JSONArray()
        } catch (_: Exception) {
            JSONArray()
        }
        val members = mutableListOf<DriveMember>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("type") != "user") continue
            val role = obj.optString("role")
            val email = obj.optString("emailAddress", "")
            val name = obj.optString("displayName", "").ifBlank { email.substringBefore('@') }
            members.add(
                DriveMember(
                    permissionId = obj.optString("id"),
                    displayName = name,
                    email = email,
                    photoLink = obj.optString("photoLink", "").ifBlank { null },
                    isGardener = role == "owner"
                )
            )
        }
        members.sortByDescending { it.isGardener }
        Result.success(members)
    }

    /** Grants Editor access to a member's Google account (member-only sharing). */
    suspend fun addMember(
        context: Context,
        folderId: String,
        email: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || !cleanEmail.contains('@')) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid Google email"))
        }
        val account = getSignedInGoogleAccount(context)
            ?: return@withContext Result.failure(IllegalStateException("Sign in with Google first"))

        val body = JSONObject().apply {
            put("role", "writer")
            put("type", "user")
            put("emailAddress", cleanEmail)
        }.toString()
        val url = "$DRIVE_API/files/$folderId/permissions?sendNotificationEmail=true"
        val resp = authedRequest(context, account, "POST", url, body = body, contentType = "application/json; charset=UTF-8")
        if (resp.code in 200..299) {
            Result.success(Unit)
        } else {
            val msg = parseDriveError(resp.body) ?: "Couldn't invite member (HTTP ${resp.code})"
            Result.failure(IllegalStateException(msg))
        }
    }

    /** Gardener kick: revokes a member's access to the shared Drive folder immediately. */
    suspend fun removeMember(
        context: Context,
        folderId: String,
        permissionId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val account = getSignedInGoogleAccount(context)
            ?: return@withContext Result.failure(IllegalStateException("Sign in with Google first"))
        val url = "$DRIVE_API/files/$folderId/permissions/$permissionId"
        val resp = authedRequest(context, account, "DELETE", url)
        if (resp.code in 200..299 || resp.code == 204) {
            Result.success(Unit)
        } else {
            val msg = parseDriveError(resp.body) ?: "Couldn't remove member (HTTP ${resp.code})"
            Result.failure(IllegalStateException(msg))
        }
    }

    /** Joins an existing shared Drive folder and downloads all current moments locally. */
    suspend fun joinSharedAlbum(
        context: Context,
        folderId: String,
        importAsPrivate: Boolean
    ): JoinAlbumResult = withContext(Dispatchers.IO) {
        if (importAsPrivate && !PrivateVaultManager.isUnlocked()) {
            return@withContext JoinAlbumResult(ok = false, error = "Unlock Private Vault first")
        }
        val account = getSignedInGoogleAccount(context)
            ?: return@withContext JoinAlbumResult(ok = false, error = "Sign in with Google first")

        val folderInfo = fetchFolderInfo(context, account, folderId)
            ?: return@withContext JoinAlbumResult(
                ok = false,
                noAccess = true,
                error = "You don't have access to this album yet. Ask the Gardener to add your Gmail, or tap Request Access."
            )

        val children = listChildren(context, account, folderId)
        val albumMetaEntry = children.firstOrNull { it.name == ALBUM_META_NAME }
        val albumJson = albumMetaEntry?.let { downloadJson(context, account, it.id) }
            ?: return@withContext JoinAlbumResult(
                ok = false,
                error = "This Drive folder doesn't look like a Moments shared album yet."
            )

        val newAlbumId = "drive-${UUID.randomUUID()}"
        val driveFileToLocalUri = mutableMapOf<String, String>()
        val importedMoments = mutableListOf<MomentEntity>()

        val metaFolder = children.firstOrNull { it.name == MOMENTS_META_FOLDER && it.mimeType == FOLDER_MIME }
        if (metaFolder != null) {
            val metaFiles = listChildren(context, account, metaFolder.id)
                .filter { it.name.endsWith(".json") }
            for (mf in metaFiles) {
                val mObj = downloadJson(context, account, mf.id) ?: continue
                if (mObj.optBoolean("deleted", false)) continue
                val driveFileId = mObj.optString("driveFileId", "")
                if (driveFileId.isBlank()) continue
                val isVideo = mObj.optBoolean("isVideo", false)
                val fileName = mObj.optString("fileName", if (isVideo) "video.mp4" else "photo.jpg")
                val localUri = driveFileToLocalUri[driveFileId] ?: downloadAndStoreMedia(
                    context = context,
                    account = account,
                    driveFileId = driveFileId,
                    suggestedName = fileName,
                    isVideo = isVideo,
                    importAsPrivate = importAsPrivate
                ) ?: continue
                driveFileToLocalUri[driveFileId] = localUri

                importedMoments.add(
                    MomentEntity(
                        id = mObj.optString("id", UUID.randomUUID().toString()),
                        albumId = newAlbumId,
                        title = mObj.optString("title", "Moment").take(25),
                        dateLabel = mObj.optString("dateLabel", "TODAY").take(16),
                        timeLabel = mObj.optString("timeLabel", "12:00").take(16),
                        aspectRatio = mObj.optDouble("aspectRatio", 1.33).toFloat().coerceIn(0.45f, 2.5f),
                        story = mObj.optString("story", "").take(500),
                        imageUri = localUri,
                        sortOrder = mObj.optInt("sortOrder", importedMoments.size),
                        showTitle = mObj.optBoolean("showTitle", true),
                        isVideo = isVideo,
                        durationMs = mObj.optLong("durationMs", 0L).coerceAtLeast(0L),
                        driveFileId = driveFileId,
                        driveMetaFileId = mf.id,
                        ownerEmail = mObj.optString("ownerEmail", "").ifBlank { null },
                        updatedAt = mObj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        val coverDriveId = if (albumJson.isNull("coverFileId")) null else albumJson.optString("coverFileId", "").ifBlank { null }
        val localCoverUri = coverDriveId?.let { cid ->
            driveFileToLocalUri[cid] ?: downloadAndStoreMedia(
                context = context,
                account = account,
                driveFileId = cid,
                suggestedName = "cover.jpg",
                isVideo = false,
                importAsPrivate = importAsPrivate
            )
        }

        val albumEntity = AlbumEntity(
            id = newAlbumId,
            title = albumJson.optString("title", folderInfo.name.removePrefix("Moments — ")).take(25),
            location = albumJson.optString("location", "Personal Journal").take(25),
            season = albumJson.optString("season", "2026").take(16),
            subtitle = albumJson.optString("subtitle", "").take(90),
            coverUri = localCoverUri,
            coverBiasX = albumJson.optDouble("coverBiasX", 0.0).toFloat().coerceIn(-1f, 1f),
            coverBiasY = albumJson.optDouble("coverBiasY", 0.0).toFloat().coerceIn(-1f, 1f),
            coverScale = albumJson.optDouble("coverScale", 1.0).toFloat().coerceIn(1f, 2.8f),
            showLocationPin = albumJson.optBoolean("showLocationPin", true),
            showLocation = albumJson.optBoolean("showLocation", true),
            showSeason = albumJson.optBoolean("showSeason", true),
            showSubtitle = albumJson.optBoolean("showSubtitle", true),
            sortOrder = 0,
            isPrivate = importAsPrivate,
            createdAt = System.currentTimeMillis(),
            driveFolderId = folderId,
            isSharedAlbum = true,
            isGardener = folderInfo.ownedByMe,
            lastSyncedAt = System.currentTimeMillis()
        )

        JoinAlbumResult(
            ok = true,
            album = albumEntity,
            moments = importedMoments.sortedBy { it.sortOrder }
        )
    }

    /** Two-way live sync: uploads new local moments and pulls new/edited/deleted remote moments. */
    suspend fun syncAlbum(
        context: Context,
        albumWithMoments: AlbumWithMoments
    ): SyncAlbumResult = withContext(Dispatchers.IO) {
        val album = albumWithMoments.album
        val folderId = album.driveFolderId
            ?: return@withContext SyncAlbumResult(ok = false, error = "This album isn't linked to Drive")
        if (album.isPrivate && !PrivateVaultManager.isUnlocked()) {
            return@withContext SyncAlbumResult(ok = false, error = "Unlock Private Vault to sync")
        }
        val account = getSignedInGoogleAccount(context)
            ?: return@withContext SyncAlbumResult(ok = false, error = "Sign in with Google to sync")

        val folderInfo = fetchFolderInfo(context, account, folderId)
            ?: return@withContext SyncAlbumResult(
                ok = false,
                error = "Can't reach this shared album on Drive (check access or internet)."
            )

        val children = listChildren(context, account, folderId)
        val metaFolderId = children.firstOrNull { it.name == MOMENTS_META_FOLDER && it.mimeType == FOLDER_MIME }?.id
            ?: createFolder(context, account, fetchToken(context, account) ?: return@withContext SyncAlbumResult(ok = false, error = "Auth failed"), MOMENTS_META_FOLDER, folderId)
            ?: return@withContext SyncAlbumResult(ok = false, error = "Couldn't open album metadata folder")

        val localById = albumWithMoments.moments.associateBy { it.id }
        val toUpsert = mutableListOf<MomentEntity>()
        val toDelete = mutableListOf<MomentEntity>()
        var added = 0
        var updated = 0
        var removed = 0
        var uploaded = 0

        // 1. Upload any local moments added offline
        val localUnsynced = albumWithMoments.moments.filter { it.driveFileId == null }
        val myEmail = account.email ?: ""
        for (m in localUnsynced) {
            val uploadedId = uploadLocalMedia(
                context = context,
                account = account,
                folderId = folderId,
                localUri = m.imageUri,
                isVideo = m.isVideo,
                displayName = buildMediaName(m.sortOrder, m.isVideo, m.imageUri)
            ) ?: continue
            val now = System.currentTimeMillis()
            val withDrive = m.copy(
                driveFileId = uploadedId,
                ownerEmail = m.ownerEmail ?: myEmail,
                updatedAt = if (m.updatedAt > 0L) m.updatedAt else now
            )
            val metaId = createJsonFile(
                context = context,
                account = account,
                parentId = metaFolderId,
                name = momentMetaFileName(withDrive.id),
                json = encodeMomentMeta(withDrive, deleted = false)
            )
            toUpsert.add(withDrive.copy(driveMetaFileId = metaId))
            uploaded++
        }

        // 2. Pull remote metadata changes
        val remoteMetaFiles = listChildren(context, account, metaFolderId).filter { it.name.endsWith(".json") }
        val seenRemoteIds = mutableSetOf<String>()

        for (mf in remoteMetaFiles) {
            val mObj = downloadJson(context, account, mf.id) ?: continue
            val id = mObj.optString("id", "")
            if (id.isBlank()) continue
            seenRemoteIds.add(id)
            val isDeleted = mObj.optBoolean("deleted", false)
            val local = localById[id]

            if (isDeleted) {
                if (local != null) {
                    toDelete.add(local)
                    removed++
                }
                continue
            }

            val remoteUpdatedAt = mObj.optLong("updatedAt", 0L)
            if (local == null) {
                val driveFileId = mObj.optString("driveFileId", "")
                if (driveFileId.isBlank()) continue
                val isVideo = mObj.optBoolean("isVideo", false)
                val fileName = mObj.optString("fileName", if (isVideo) "video.mp4" else "photo.jpg")
                val localUri = downloadAndStoreMedia(
                    context = context,
                    account = account,
                    driveFileId = driveFileId,
                    suggestedName = fileName,
                    isVideo = isVideo,
                    importAsPrivate = album.isPrivate
                ) ?: continue
                toUpsert.add(
                    MomentEntity(
                        id = id,
                        albumId = album.id,
                        title = mObj.optString("title", "Moment").take(25),
                        dateLabel = mObj.optString("dateLabel", "TODAY").take(16),
                        timeLabel = mObj.optString("timeLabel", "12:00").take(16),
                        aspectRatio = mObj.optDouble("aspectRatio", 1.33).toFloat().coerceIn(0.45f, 2.5f),
                        story = mObj.optString("story", "").take(500),
                        imageUri = localUri,
                        sortOrder = mObj.optInt("sortOrder", albumWithMoments.moments.size + added),
                        showTitle = mObj.optBoolean("showTitle", true),
                        isVideo = isVideo,
                        durationMs = mObj.optLong("durationMs", 0L).coerceAtLeast(0L),
                        driveFileId = driveFileId,
                        driveMetaFileId = mf.id,
                        ownerEmail = mObj.optString("ownerEmail", "").ifBlank { null },
                        updatedAt = remoteUpdatedAt
                    )
                )
                added++
            } else if (remoteUpdatedAt > local.updatedAt) {
                toUpsert.add(
                    local.copy(
                        title = mObj.optString("title", local.title).take(25),
                        dateLabel = mObj.optString("dateLabel", local.dateLabel).take(16),
                        timeLabel = mObj.optString("timeLabel", local.timeLabel).take(16),
                        story = mObj.optString("story", local.story).take(500),
                        sortOrder = mObj.optInt("sortOrder", local.sortOrder),
                        showTitle = mObj.optBoolean("showTitle", local.showTitle),
                        driveMetaFileId = mf.id,
                        updatedAt = remoteUpdatedAt
                    )
                )
                updated++
            } else if (local.updatedAt > remoteUpdatedAt && local.driveMetaFileId != null) {
                // Push newer local edit back up to Drive
                updateJsonFile(context, account, local.driveMetaFileId, encodeMomentMeta(local, deleted = false))
            }
        }

        // 3. Remove local moments whose remote meta file disappeared completely
        albumWithMoments.moments
            .filter { it.driveMetaFileId != null && it.id !in seenRemoteIds }
            .forEach { missing ->
                toDelete.add(missing)
                removed++
            }

        // 4. Refresh album-level metadata
        val albumJsonEntry = children.firstOrNull { it.name == ALBUM_META_NAME }
        val remoteAlbumJson = albumJsonEntry?.let { downloadJson(context, account, it.id) }
        val updatedAlbum = if (remoteAlbumJson != null) {
            album.copy(
                title = remoteAlbumJson.optString("title", album.title).take(25),
                location = remoteAlbumJson.optString("location", album.location).take(25),
                season = remoteAlbumJson.optString("season", album.season).take(16),
                subtitle = remoteAlbumJson.optString("subtitle", album.subtitle).take(90),
                isGardener = folderInfo.ownedByMe,
                lastSyncedAt = System.currentTimeMillis()
            )
        } else {
            album.copy(
                isGardener = folderInfo.ownedByMe,
                lastSyncedAt = System.currentTimeMillis()
            )
        }

        SyncAlbumResult(
            ok = true,
            album = updatedAlbum,
            toUpsert = toUpsert,
            toDelete = toDelete,
            addedCount = added,
            updatedCount = updated,
            removedCount = removed,
            uploadedCount = uploaded
        )
    }

    /** Marks a moment deleted remotely via tombstone JSON so collaborators see deletions cleanly. */
    suspend fun deleteRemoteMoment(
        context: Context,
        moment: MomentEntity
    ): Unit = withContext(Dispatchers.IO) {
        val account = getSignedInGoogleAccount(context) ?: return@withContext
        val metaId = moment.driveMetaFileId
        if (metaId != null) {
            val tombstone = encodeMomentMeta(moment.copy(updatedAt = System.currentTimeMillis()), deleted = true)
            updateJsonFile(context, account, metaId, tombstone)
        }
        val fileId = moment.driveFileId
        if (fileId != null) {
            // Only the owner can hard-delete on personal Drive; harmless 403 ignored for others' files
            authedRequest(context, account, "DELETE", "$DRIVE_API/files/$fileId")
        }
    }

    /** Pushes edited moment text/visibility to Drive for a shared album. */
    suspend fun pushMomentEdit(
        context: Context,
        moment: MomentEntity
    ): Unit = withContext(Dispatchers.IO) {
        val account = getSignedInGoogleAccount(context) ?: return@withContext
        val metaId = moment.driveMetaFileId ?: return@withContext
        updateJsonFile(context, account, metaId, encodeMomentMeta(moment, deleted = false))
    }

    private data class DriveChild(val id: String, val name: String, val mimeType: String)
    private data class DriveFolderInfo(val id: String, val name: String, val ownedByMe: Boolean)
    private data class HttpResp(val code: Int, val body: String, val locationHeader: String?)

    private fun getSignedInGoogleAccount(context: Context): GoogleSignInAccount? {
        val acct = GoogleSignIn.getLastSignedInAccount(context) ?: return null
        if (!GoogleSignIn.hasPermissions(acct, Scope(DRIVE_SCOPE))) return null
        return acct
    }

    private fun fetchToken(context: Context, account: GoogleSignInAccount): String? {
        val rawAcct = account.account ?: return null
        return try {
            GoogleAuthUtil.getToken(context, rawAcct, "oauth2:$DRIVE_SCOPE")
        } catch (_: UserRecoverableAuthException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun authedRequest(
        context: Context,
        account: GoogleSignInAccount,
        method: String,
        urlStr: String,
        body: String? = null,
        contentType: String? = null,
        allowRetry: Boolean = true
    ): HttpResp {
        val token = fetchToken(context, account) ?: return HttpResp(401, "", null)
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            // Use X-HTTP-Method-Override for PATCH compatibility across all Android versions
            if (method == "PATCH") {
                requestMethod = "POST"
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else {
                requestMethod = method
            }
            setRequestProperty("Authorization", "Bearer $token")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
        }
        return try {
            if (body != null) {
                conn.doOutput = true
                val bytes = body.toByteArray(Charsets.UTF_8)
                conn.setFixedLengthStreamingMode(bytes.size)
                conn.outputStream.use { it.write(bytes) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respBody = stream?.use { it.bufferedReader(Charsets.UTF_8).readText() } ?: ""
            val loc = conn.getHeaderField("Location")
            if (code == 401 && allowRetry) {
                try {
                    GoogleAuthUtil.clearToken(context, token)
                } catch (_: Exception) {
                }
                return authedRequest(context, account, method, urlStr, body, contentType, allowRetry = false)
            }
            HttpResp(code, respBody, loc)
        } catch (e: Exception) {
            HttpResp(-1, e.message ?: "", null)
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchFolderInfo(
        context: Context,
        account: GoogleSignInAccount,
        folderId: String
    ): DriveFolderInfo? {
        val url = "$DRIVE_API/files/$folderId?fields=id,name,ownedByMe"
        val resp = authedRequest(context, account, "GET", url)
        if (resp.code !in 200..299) return null
        return try {
            val obj = JSONObject(resp.body)
            DriveFolderInfo(
                id = obj.getString("id"),
                name = obj.optString("name", "Shared Album"),
                ownedByMe = obj.optBoolean("ownedByMe", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun listChildren(
        context: Context,
        account: GoogleSignInAccount,
        parentId: String
    ): List<DriveChild> {
        val results = mutableListOf<DriveChild>()
        var pageToken: String? = null
        val q = URLEncoder.encode("'$parentId' in parents and trashed = false", "UTF-8")
        val fields = URLEncoder.encode("nextPageToken,files(id,name,mimeType)", "UTF-8")

        do {
            val tokenPart = pageToken?.let { "&pageToken=${URLEncoder.encode(it, "UTF-8")}" } ?: ""
            val url = "$DRIVE_API/files?q=$q&fields=$fields&pageSize=200$tokenPart"
            val resp = authedRequest(context, account, "GET", url)
            if (resp.code !in 200..299) break
            val obj = try {
                JSONObject(resp.body)
            } catch (_: Exception) {
                break
            }
            val arr = obj.optJSONArray("files") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                results.add(DriveChild(f.getString("id"), f.optString("name"), f.optString("mimeType")))
            }
            pageToken = obj.optString("nextPageToken", "").ifBlank { null }
        } while (pageToken != null)

        return results
    }

    private fun createFolder(
        context: Context,
        account: GoogleSignInAccount,
        @Suppress("UNUSED_PARAMETER") token: String,
        name: String,
        parentId: String?
    ): String? {
        val body = JSONObject().apply {
            put("name", name)
            put("mimeType", FOLDER_MIME)
            if (parentId != null) put("parents", JSONArray().put(parentId))
        }.toString()
        val resp = authedRequest(
            context,
            account,
            "POST",
            "$DRIVE_API/files?fields=id",
            body = body,
            contentType = "application/json; charset=UTF-8"
        )
        return if (resp.code in 200..299) {
            try { JSONObject(resp.body).optString("id").ifBlank { null } } catch (_: Exception) { null }
        } else {
            null
        }
    }

    private fun createJsonFile(
        context: Context,
        account: GoogleSignInAccount,
        parentId: String,
        name: String,
        json: String
    ): String? {
        val meta = JSONObject().apply {
            put("name", name)
            put("parents", JSONArray().put(parentId))
            put("mimeType", "application/json")
        }.toString()
        val initResp = authedRequest(
            context,
            account,
            "POST",
            "$DRIVE_UPLOAD_API/files?uploadType=resumable&fields=id",
            body = meta,
            contentType = "application/json; charset=UTF-8"
        )
        val uploadUrl = initResp.locationHeader ?: return null
        val bytes = json.toByteArray(Charsets.UTF_8)
        return putBytesToUploadUrl(uploadUrl, bytes, "application/json; charset=UTF-8")
    }

    private fun updateJsonFile(
        context: Context,
        account: GoogleSignInAccount,
        fileId: String,
        json: String
    ): Boolean {
        val resp = authedRequest(
            context,
            account,
            "PATCH",
            "$DRIVE_UPLOAD_API/files/$fileId?uploadType=media",
            body = json,
            contentType = "application/json; charset=UTF-8"
        )
        return resp.code in 200..299
    }

    private fun downloadJson(
        context: Context,
        account: GoogleSignInAccount,
        fileId: String
    ): JSONObject? {
        val resp = authedRequest(context, account, "GET", "$DRIVE_API/files/$fileId?alt=media")
        if (resp.code !in 200..299) return null
        return try {
            JSONObject(resp.body)
        } catch (_: Exception) {
            null
        }
    }

    private fun uploadLocalMedia(
        context: Context,
        account: GoogleSignInAccount,
        folderId: String,
        localUri: String,
        isVideo: Boolean,
        displayName: String
    ): String? {
        val readableUri = if (PrivateVaultManager.isVaultUri(localUri)) {
            PrivateVaultManager.decryptToCache(context, localUri) ?: return null
        } else {
            localUri
        }
        val mime = resolveMimeType(context, readableUri, isVideo)
        val meta = JSONObject().apply {
            put("name", displayName)
            put("parents", JSONArray().put(folderId))
        }.toString()

        val initToken = fetchToken(context, account) ?: return null
        val initConn = (URL("$DRIVE_UPLOAD_API/files?uploadType=resumable&fields=id").openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $initToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Upload-Content-Type", mime)
        }
        val uploadUrl = try {
            val bytes = meta.toByteArray(Charsets.UTF_8)
            initConn.setFixedLengthStreamingMode(bytes.size)
            initConn.outputStream.use { it.write(bytes) }
            if (initConn.responseCode in 200..299) initConn.getHeaderField("Location") else null
        } catch (_: Exception) {
            null
        } finally {
            initConn.disconnect()
        } ?: return null

        val inputStream = openMediaInput(context, readableUri) ?: return null
        return inputStream.use { input ->
            val putConn = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 120_000
                requestMethod = "PUT"
                doOutput = true
                setChunkedStreamingMode(BUFFER_BYTES)
                setRequestProperty("Content-Type", mime)
            }
            try {
                putConn.outputStream.use { out ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
                if (putConn.responseCode in 200..299) {
                    val body = putConn.inputStream.use { it.bufferedReader(Charsets.UTF_8).readText() }
                    JSONObject(body).optString("id").ifBlank { null }
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            } finally {
                putConn.disconnect()
            }
        }
    }

    private fun putBytesToUploadUrl(uploadUrl: String, bytes: ByteArray, contentType: String): String? {
        val conn = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            requestMethod = "PUT"
            doOutput = true
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("Content-Type", contentType)
        }
        return try {
            conn.outputStream.use { it.write(bytes) }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.use { it.bufferedReader(Charsets.UTF_8).readText() }
                JSONObject(body).optString("id").ifBlank { null }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadAndStoreMedia(
        context: Context,
        account: GoogleSignInAccount,
        driveFileId: String,
        suggestedName: String,
        isVideo: Boolean,
        importAsPrivate: Boolean
    ): String? {
        val token = fetchToken(context, account) ?: return null
        val ext = suggestedName.substringAfterLast('.', if (isVideo) "mp4" else "jpg")
            .lowercase(Locale.US)
            .takeIf { it.length in 1..5 && it.all { c -> c.isLetterOrDigit() } }
            ?: if (isVideo) "mp4" else "jpg"

        val tmpDir = File(context.cacheDir, DRIVE_TEMP_DIR).apply { mkdirs() }
        val tmpFile = File(tmpDir, "${UUID.randomUUID()}.$ext")

        val conn = (URL("$DRIVE_API/files/$driveFileId?alt=media").openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 120_000
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $token")
        }

        return try {
            if (conn.responseCode !in 200..299) return null
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(tmpFile).use { out ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
            if (importAsPrivate) {
                PrivateVaultManager.encryptIntoVault(context, Uri.fromFile(tmpFile), isVideo)
            } else {
                val regularDir = File(context.filesDir, REGULAR_MEDIA_DIR).apply { mkdirs() }
                val dstFile = File(regularDir, "${UUID.randomUUID()}.$ext")
                if (tmpFile.renameTo(dstFile)) {
                    Uri.fromFile(dstFile).toString()
                } else {
                    FileInputStream(tmpFile).use { input ->
                        FileOutputStream(dstFile).use { out ->
                            input.copyTo(out, BUFFER_BYTES)
                        }
                    }
                    Uri.fromFile(dstFile).toString()
                }
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
            tmpFile.delete()
        }
    }

    private fun openMediaInput(context: Context, uriStr: String): InputStream? = try {
        if (uriStr.startsWith("file://")) {
            val path = Uri.parse(uriStr).path ?: return null
            FileInputStream(File(path))
        } else {
            context.contentResolver.openInputStream(Uri.parse(uriStr))
        }
    } catch (_: Exception) {
        null
    }

    private fun resolveMimeType(context: Context, uriStr: String, isVideo: Boolean): String {
        val detected = try {
            context.contentResolver.getType(Uri.parse(uriStr))
        } catch (_: Exception) {
            null
        }
        if (!detected.isNullOrBlank()) return detected
        val ext = uriStr.substringAfterLast('.', "").lowercase(Locale.US)
        val fromExt = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!fromExt.isNullOrBlank()) return fromExt
        return if (isVideo) "video/mp4" else "image/jpeg"
    }

    private fun buildMediaName(sortOrder: Int, isVideo: Boolean, uriStr: String): String {
        val clean = uriStr.removeSuffix(".mvault")
        val ext = clean.substringAfterLast('.', if (isVideo) "mp4" else "jpg")
            .lowercase(Locale.US)
            .takeIf { it.length in 1..5 && it.all { c -> c.isLetterOrDigit() } }
            ?: if (isVideo) "mp4" else "jpg"
        return String.format(Locale.US, "%03d_%s.%s", sortOrder, UUID.randomUUID().toString().take(6), ext)
    }

    private fun momentMetaFileName(momentId: String): String = "moment_$momentId.json"

    private fun encodeAlbumMeta(album: AlbumEntity, coverDriveId: String?): String =
        JSONObject().apply {
            put("formatVersion", 1)
            put("title", album.title)
            put("location", album.location)
            put("season", album.season)
            put("subtitle", album.subtitle)
            if (coverDriveId != null) put("coverFileId", coverDriveId) else put("coverFileId", JSONObject.NULL)
            put("coverBiasX", album.coverBiasX.toDouble())
            put("coverBiasY", album.coverBiasY.toDouble())
            put("coverScale", album.coverScale.toDouble())
            put("showLocationPin", album.showLocationPin)
            put("showLocation", album.showLocation)
            put("showSeason", album.showSeason)
            put("showSubtitle", album.showSubtitle)
            put("sourceWasPrivate", album.isPrivate)
            put("updatedAt", System.currentTimeMillis())
        }.toString(2)

    private fun encodeMomentMeta(moment: MomentEntity, deleted: Boolean): String =
        JSONObject().apply {
            put("id", moment.id)
            put("deleted", deleted)
            put("driveFileId", moment.driveFileId ?: "")
            put("fileName", buildMediaName(moment.sortOrder, moment.isVideo, moment.imageUri))
            put("title", moment.title)
            put("dateLabel", moment.dateLabel)
            put("timeLabel", moment.timeLabel)
            put("aspectRatio", moment.aspectRatio.toDouble())
            put("story", moment.story)
            put("sortOrder", moment.sortOrder)
            put("showTitle", moment.showTitle)
            put("isVideo", moment.isVideo)
            put("durationMs", moment.durationMs)
            put("ownerEmail", moment.ownerEmail ?: "")
            put("updatedAt", if (moment.updatedAt > 0L) moment.updatedAt else System.currentTimeMillis())
        }.toString(2)

    private fun parseDriveError(body: String): String? = try {
        JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}
