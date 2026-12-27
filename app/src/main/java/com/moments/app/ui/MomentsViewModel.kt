package com.moments.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moments.app.data.AlbumArchiveManager
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.DriveAccountInfo
import com.moments.app.data.DriveMember
import com.moments.app.data.DriveSyncManager
import com.moments.app.data.MomentEntity
import com.moments.app.data.MomentsDatabase
import com.moments.app.data.PhotoMetadataReader
import com.moments.app.data.PrivateVaultManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MomentsUiState(
    val isLoading: Boolean = true,
    val albums: List<AlbumWithMoments> = emptyList(),
    val privateAlbums: List<AlbumWithMoments> = emptyList(),
    val activeAlbumId: String = "",
    val activePrivateAlbumId: String = "",
    val isPrivateMode: Boolean = false,
    val isVaultUnlocked: Boolean = false,
    val isPinConfigured: Boolean = false,
    val isVaultBusy: Boolean = false,
    val isArchiveBusy: Boolean = false,
    val driveAccount: DriveAccountInfo? = null,
    val isDriveSyncing: Boolean = false,
    val driveMembers: List<DriveMember> = emptyList(),
    val isLoadingMembers: Boolean = false,
    val isNightGarden: Boolean = false,
    val showHiddenBoxes: Boolean = false,
    val reverseVineOrder: Boolean = false,
    val hideSystemNavBar: Boolean = false,
    val hideAllMomentTitles: Boolean = false,
    val disableNavPill: Boolean = false,
    val disableAtmosphere: Boolean = false,
    val previewVideosMuted: Boolean = false,
    val autoPlayVideos: Boolean = true,
    val alwaysExpandMedia: Boolean = false,
    val enablePrivateAlbums: Boolean = false
) {
    val activeAlbum: AlbumWithMoments?
        get() = if (isPrivateMode && isVaultUnlocked) {
            privateAlbums.firstOrNull { it.album.id == activePrivateAlbumId } ?: privateAlbums.firstOrNull()
        } else {
            albums.firstOrNull { it.album.id == activeAlbumId } ?: albums.firstOrNull()
        }

    val displayedHerbariumAlbums: List<AlbumWithMoments>
        get() = if (isPrivateMode && isVaultUnlocked) privateAlbums else albums
}

private data class PreferenceSnapshot(
    val activeAlbumId: String,
    val activePrivateAlbumId: String,
    val isPrivateMode: Boolean,
    val isVaultUnlocked: Boolean,
    val isPinConfigured: Boolean,
    val isVaultBusy: Boolean,
    val isArchiveBusy: Boolean,
    val driveAccount: DriveAccountInfo?,
    val isDriveSyncing: Boolean,
    val driveMembers: List<DriveMember>,
    val isLoadingMembers: Boolean,
    val isNightGarden: Boolean,
    val showHiddenBoxes: Boolean,
    val reverseVineOrder: Boolean,
    val hideSystemNavBar: Boolean,
    val hideAllMomentTitles: Boolean,
    val disableNavPill: Boolean,
    val disableAtmosphere: Boolean,
    val previewVideosMuted: Boolean,
    val autoPlayVideos: Boolean,
    val alwaysExpandMedia: Boolean,
    val enablePrivateAlbums: Boolean
)

class MomentsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("moments_prefs", Context.MODE_PRIVATE)
    private val dao = MomentsDatabase.getInstance(application).momentDao()

    @Volatile
    private var suppressNextAutoLock: Boolean = false

    private val prefState = MutableStateFlow(
        PreferenceSnapshot(
            activeAlbumId = prefs.getString(KEY_ACTIVE_ALBUM, "") ?: "",
            activePrivateAlbumId = "",
            isPrivateMode = false,
            isVaultUnlocked = false,
            isPinConfigured = PrivateVaultManager.isPinConfigured(application),
            isVaultBusy = false,
            isArchiveBusy = false,
            driveAccount = DriveSyncManager.getAccountInfo(application),
            isDriveSyncing = false,
            driveMembers = emptyList(),
            isLoadingMembers = false,
            isNightGarden = prefs.getBoolean(KEY_NIGHT_GARDEN, false),
            showHiddenBoxes = prefs.getBoolean(KEY_SHOW_HIDDEN, false),
            reverseVineOrder = prefs.getBoolean(KEY_REVERSE_VINE, false),
            hideSystemNavBar = prefs.getBoolean(KEY_HIDE_NAV_BAR, false),
            hideAllMomentTitles = prefs.getBoolean(KEY_HIDE_MOMENT_TITLES, false),
            disableNavPill = prefs.getBoolean(KEY_DISABLE_NAV_PILL, false),
            disableAtmosphere = prefs.getBoolean(KEY_DISABLE_ATMOSPHERE, false),
            previewVideosMuted = prefs.getBoolean(KEY_PREVIEW_VIDEOS_MUTED, false),
            autoPlayVideos = prefs.getBoolean(KEY_AUTO_PLAY_VIDEOS, true),
            alwaysExpandMedia = prefs.getBoolean(KEY_ALWAYS_EXPAND_MEDIA, false),
            enablePrivateAlbums = prefs.getBoolean(KEY_ENABLE_PRIVATE_ALBUMS, false)
        )
    )

    val uiState: StateFlow<MomentsUiState> = combine(
        dao.observeAllAlbums(),
        prefState
    ) { allAlbums, p ->
        val sorted = allAlbums.map { item ->
            item.copy(moments = item.moments.sortedBy { it.sortOrder })
        }
        val publicList = sorted.filter { !it.album.isPrivate }
        val privateList = if (p.isVaultUnlocked) sorted.filter { it.album.isPrivate } else emptyList()

        MomentsUiState(
            isLoading = false,
            albums = publicList,
            privateAlbums = privateList,
            activeAlbumId = p.activeAlbumId,
            activePrivateAlbumId = p.activePrivateAlbumId,
            isPrivateMode = p.isPrivateMode && p.isVaultUnlocked,
            isVaultUnlocked = p.isVaultUnlocked,
            isPinConfigured = p.isPinConfigured,
            isVaultBusy = p.isVaultBusy,
            isArchiveBusy = p.isArchiveBusy,
            driveAccount = p.driveAccount,
            isDriveSyncing = p.isDriveSyncing,
            driveMembers = p.driveMembers,
            isLoadingMembers = p.isLoadingMembers,
            isNightGarden = p.isNightGarden,
            showHiddenBoxes = p.showHiddenBoxes,
            reverseVineOrder = p.reverseVineOrder,
            hideSystemNavBar = p.hideSystemNavBar,
            hideAllMomentTitles = p.hideAllMomentTitles,
            disableNavPill = p.disableNavPill,
            disableAtmosphere = p.disableAtmosphere,
            previewVideosMuted = p.previewVideosMuted,
            autoPlayVideos = p.autoPlayVideos,
            alwaysExpandMedia = p.alwaysExpandMedia,
            enablePrivateAlbums = p.enablePrivateAlbums
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = prefState.value.let { p ->
            MomentsUiState(
                isLoading = true,
                activeAlbumId = p.activeAlbumId,
                isPinConfigured = p.isPinConfigured,
                isNightGarden = p.isNightGarden,
                showHiddenBoxes = p.showHiddenBoxes,
                reverseVineOrder = p.reverseVineOrder,
                hideSystemNavBar = p.hideSystemNavBar,
                hideAllMomentTitles = p.hideAllMomentTitles,
                disableNavPill = p.disableNavPill,
                disableAtmosphere = p.disableAtmosphere,
                previewVideosMuted = p.previewVideosMuted,
                autoPlayVideos = p.autoPlayVideos,
                alwaysExpandMedia = p.alwaysExpandMedia,
                enablePrivateAlbums = p.enablePrivateAlbums
            )
        }
    )

    fun selectAlbum(id: String) {
        if (prefState.value.isPrivateMode && prefState.value.isVaultUnlocked) {
            prefState.value = prefState.value.copy(activePrivateAlbumId = id)
        } else {
            prefState.value = prefState.value.copy(activeAlbumId = id)
            prefs.edit().putString(KEY_ACTIVE_ALBUM, id).apply()
        }
    }

    fun toggleNightGarden() {
        val next = !prefState.value.isNightGarden
        prefState.value = prefState.value.copy(isNightGarden = next)
        prefs.edit().putBoolean(KEY_NIGHT_GARDEN, next).apply()
    }

    fun toggleShowHiddenBoxes() {
        val next = !prefState.value.showHiddenBoxes
        prefState.value = prefState.value.copy(showHiddenBoxes = next)
        prefs.edit().putBoolean(KEY_SHOW_HIDDEN, next).apply()
    }

    fun toggleReverseVineOrder() {
        val next = !prefState.value.reverseVineOrder
        prefState.value = prefState.value.copy(reverseVineOrder = next)
        prefs.edit().putBoolean(KEY_REVERSE_VINE, next).apply()
    }

    fun toggleHideSystemNavBar() {
        val next = !prefState.value.hideSystemNavBar
        prefState.value = prefState.value.copy(hideSystemNavBar = next)
        prefs.edit().putBoolean(KEY_HIDE_NAV_BAR, next).apply()
    }

    fun toggleHideAllMomentTitles() {
        val next = !prefState.value.hideAllMomentTitles
        prefState.value = prefState.value.copy(hideAllMomentTitles = next)
        prefs.edit().putBoolean(KEY_HIDE_MOMENT_TITLES, next).apply()
    }

    fun toggleDisableNavPill() {
        val next = !prefState.value.disableNavPill
        prefState.value = prefState.value.copy(disableNavPill = next)
        prefs.edit().putBoolean(KEY_DISABLE_NAV_PILL, next).apply()
    }

    fun toggleDisableAtmosphere() {
        val next = !prefState.value.disableAtmosphere
        prefState.value = prefState.value.copy(disableAtmosphere = next)
        prefs.edit().putBoolean(KEY_DISABLE_ATMOSPHERE, next).apply()
    }

    fun togglePreviewVideosMuted() {
        val next = !prefState.value.previewVideosMuted
        prefState.value = prefState.value.copy(previewVideosMuted = next)
        prefs.edit().putBoolean(KEY_PREVIEW_VIDEOS_MUTED, next).apply()
    }

    fun toggleAutoPlayVideos() {
        val next = !prefState.value.autoPlayVideos
        prefState.value = prefState.value.copy(autoPlayVideos = next)
        prefs.edit().putBoolean(KEY_AUTO_PLAY_VIDEOS, next).apply()
    }

    fun toggleAlwaysExpandMedia() {
        val next = !prefState.value.alwaysExpandMedia
        prefState.value = prefState.value.copy(alwaysExpandMedia = next)
        prefs.edit().putBoolean(KEY_ALWAYS_EXPAND_MEDIA, next).apply()
    }

    fun toggleEnablePrivateAlbums() {
        val next = !prefState.value.enablePrivateAlbums
        prefState.value = prefState.value.copy(enablePrivateAlbums = next)
        prefs.edit().putBoolean(KEY_ENABLE_PRIVATE_ALBUMS, next).apply()
        if (!next && prefState.value.isPrivateMode) {
            lockPrivateVault()
        }
    }

    /** Prevents the next ON_STOP from auto-locking when launching the Android Photo Picker. */
    fun suppressAutoLockForPicker() {
        suppressNextAutoLock = true
    }

    fun onAppBackgrounded() {
        if (suppressNextAutoLock) return
        if (prefState.value.isVaultUnlocked || prefState.value.isPrivateMode) {
            lockPrivateVault()
        }
    }

    fun onAppResumed() {
        suppressNextAutoLock = false
    }

    fun setupPrivatePin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isVaultBusy = true)
            val ok = withContext(Dispatchers.Default) {
                PrivateVaultManager.setupPin(getApplication(), pin)
            }
            prefState.value = prefState.value.copy(
                isVaultBusy = false,
                isPinConfigured = ok || prefState.value.isPinConfigured,
                isVaultUnlocked = ok,
                isPrivateMode = ok
            )
            onResult(ok)
        }
    }

    fun unlockPrivateVault(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isVaultBusy = true)
            val ok = withContext(Dispatchers.Default) {
                PrivateVaultManager.unlock(getApplication(), pin)
            }
            prefState.value = prefState.value.copy(
                isVaultBusy = false,
                isVaultUnlocked = ok,
                isPrivateMode = ok
            )
            onResult(ok)
        }
    }

    fun changePrivatePin(oldPin: String, newPin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isVaultBusy = true)
            val ok = withContext(Dispatchers.Default) {
                PrivateVaultManager.changePin(getApplication(), oldPin, newPin)
            }
            prefState.value = prefState.value.copy(isVaultBusy = false)
            onResult(ok)
        }
    }

    fun lockPrivateVault() {
        PrivateVaultManager.clearMasterKeyInMemory()
        prefState.value = prefState.value.copy(
            isPrivateMode = false,
            isVaultUnlocked = false,
            activePrivateAlbumId = ""
        )
        viewModelScope.launch(Dispatchers.IO) {
            PrivateVaultManager.wipePlaybackCache(getApplication())
        }
    }

    fun resetPrivateVault(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isVaultBusy = true)
            withContext(Dispatchers.IO) {
                dao.deleteAllPrivateAlbums()
                PrivateVaultManager.resetVault(getApplication())
            }
            prefState.value = prefState.value.copy(
                isVaultBusy = false,
                isPinConfigured = false,
                isVaultUnlocked = false,
                isPrivateMode = false,
                activePrivateAlbumId = ""
            )
            onDone()
        }
    }

    fun addMoments(
        title: String,
        dateOverride: String,
        timeOverride: String,
        story: String,
        photoUris: List<Uri>
    ) {
        val current = uiState.value.activeAlbum ?: return
        if (photoUris.isEmpty()) return
        val isTargetPrivate = current.album.isPrivate

        viewModelScope.launch {
            val baseOrder = (current.moments.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val cleanTitle = title.trim()
            val now = System.currentTimeMillis()
            if (isTargetPrivate) prefState.value = prefState.value.copy(isVaultBusy = true)

            val newMoments = withContext(Dispatchers.IO) {
                photoUris.mapIndexedNotNull { idx, uri ->
                    if (!isTargetPrivate) persistUriPermission(uri)
                    val meta = PhotoMetadataReader.read(getApplication(), uri)
                    val storedUri = if (isTargetPrivate) {
                        PrivateVaultManager.encryptIntoVault(getApplication(), uri, meta.isVideo) ?: return@mapIndexedNotNull null
                    } else {
                        uri.toString()
                    }
                    val resolvedTitle = when {
                        cleanTitle.isEmpty() -> "Moment ${baseOrder + idx + 1}"
                        photoUris.size == 1 -> cleanTitle
                        else -> "$cleanTitle ${idx + 1}"
                    }
                    MomentEntity(
                        id = "m-$now-$idx",
                        albumId = current.album.id,
                        title = resolvedTitle,
                        dateLabel = dateOverride.trim().ifEmpty { meta.dateLabel },
                        timeLabel = timeOverride.trim().ifEmpty { meta.timeLabel },
                        aspectRatio = meta.aspectRatio,
                        story = story.trim(),
                        imageUri = storedUri,
                        sortOrder = baseOrder + idx,
                        isVideo = meta.isVideo,
                        durationMs = meta.durationMs
                    )
                }
            }
            if (newMoments.isNotEmpty()) {
                dao.insertMoments(newMoments)
                val targetAlbum = dao.getAlbumById(current.album.id)
                if (targetAlbum?.isSharedAlbum == true && prefState.value.driveAccount != null) {
                    val refreshedMoments = withContext(Dispatchers.IO) { dao.getMomentsForAlbum(current.album.id) }
                    syncSharedAlbum(AlbumWithMoments(targetAlbum, refreshedMoments))
                }
            }
            if (isTargetPrivate) prefState.value = prefState.value.copy(isVaultBusy = false)
        }
    }

    fun createAlbum(title: String, location: String, season: String, photoUris: List<Uri>) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val isTargetPrivate = prefState.value.isPrivateMode && prefState.value.isVaultUnlocked
        val now = System.currentTimeMillis()
        val albumId = "album-$now"
        val cleanLoc = location.trim().ifEmpty { "Personal Journal" }
        val cleanSeason = season.trim().ifEmpty { "2026" }

        viewModelScope.launch {
            if (isTargetPrivate) prefState.value = prefState.value.copy(isVaultBusy = true)
            val listForOrder = if (isTargetPrivate) uiState.value.privateAlbums else uiState.value.albums
            val nextSortOrder = (listForOrder.maxOfOrNull { it.album.sortOrder } ?: -1) + 1
            dao.insertAlbum(
                AlbumEntity(
                    id = albumId,
                    title = cleanTitle,
                    location = cleanLoc,
                    season = cleanSeason,
                    subtitle = "A custom botanical creeper album woven from personal moments.",
                    sortOrder = nextSortOrder,
                    isPrivate = isTargetPrivate
                )
            )

            val moments = withContext(Dispatchers.IO) {
                photoUris.mapIndexedNotNull { idx, uri ->
                    if (!isTargetPrivate) persistUriPermission(uri)
                    val meta = PhotoMetadataReader.read(getApplication(), uri)
                    val storedUri = if (isTargetPrivate) {
                        PrivateVaultManager.encryptIntoVault(getApplication(), uri, meta.isVideo) ?: return@mapIndexedNotNull null
                    } else {
                        uri.toString()
                    }
                    MomentEntity(
                        id = "custom-$now-$idx",
                        albumId = albumId,
                        title = "Moment ${idx + 1}",
                        dateLabel = meta.dateLabel,
                        timeLabel = meta.timeLabel,
                        aspectRatio = meta.aspectRatio,
                        story = "",
                        imageUri = storedUri,
                        sortOrder = idx,
                        isVideo = meta.isVideo,
                        durationMs = meta.durationMs
                    )
                }
            }

            if (moments.isNotEmpty()) {
                dao.insertMoments(moments)
            }
            if (isTargetPrivate) prefState.value = prefState.value.copy(isVaultBusy = false)
            selectAlbum(albumId)
        }
    }

    fun updateMoment(
        moment: MomentEntity,
        newTitle: String,
        newDate: String,
        newTime: String,
        newStory: String
    ) {
        viewModelScope.launch {
            val updated = moment.copy(
                title = newTitle.trim().ifEmpty { moment.title },
                dateLabel = newDate.trim().ifEmpty { moment.dateLabel },
                timeLabel = newTime.trim().ifEmpty { moment.timeLabel },
                story = newStory.trim(),
                updatedAt = System.currentTimeMillis()
            )
            dao.updateMoment(updated)
            if (updated.driveMetaFileId != null) {
                DriveSyncManager.pushMomentEdit(getApplication(), updated)
            }
        }
    }

    fun updateAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            dao.updateAlbum(album)
        }
    }

    fun deleteAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            val momentsToDelete = withContext(Dispatchers.IO) {
                dao.getMomentsForAlbum(album.id)
            }
            dao.deleteAlbum(album)
            withContext(Dispatchers.IO) {
                PrivateVaultManager.deleteStoredMedia(getApplication(), album.coverUri)
                momentsToDelete.forEach { m ->
                    PrivateVaultManager.deleteStoredMedia(getApplication(), m.imageUri)
                }
            }
            if (album.isPrivate && prefState.value.activePrivateAlbumId == album.id) {
                prefState.value = prefState.value.copy(activePrivateAlbumId = "")
            } else if (!album.isPrivate && prefState.value.activeAlbumId == album.id) {
                prefState.value = prefState.value.copy(activeAlbumId = "")
                prefs.edit().putString(KEY_ACTIVE_ALBUM, "").apply()
            }
        }
    }

    /** Moves an album between Regular and Private, encrypting/decrypting all stored media cleanly. */
    fun toggleAlbumPrivacy(album: AlbumEntity, onRequirePinSetup: () -> Unit) {
        val targetPrivate = !album.isPrivate
        if (!PrivateVaultManager.isUnlocked()) {
            onRequirePinSetup()
            return
        }

        viewModelScope.launch {
            prefState.value = prefState.value.copy(isVaultBusy = true)
            withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val existingMoments = dao.getMomentsForAlbum(album.id)
                val uriMap = mutableMapOf<String, String>()

                val updatedMoments = existingMoments.map { moment ->
                    val newUri = if (targetPrivate) {
                        if (PrivateVaultManager.isVaultUri(moment.imageUri)) {
                            moment.imageUri
                        } else {
                            val enc = PrivateVaultManager.encryptIntoVault(app, Uri.parse(moment.imageUri), moment.isVideo)
                            if (enc != null) {
                                // Only remove old copy from regular_media once encryption succeeds
                                PrivateVaultManager.deleteStoredMedia(app, moment.imageUri)
                                enc
                            } else {
                                moment.imageUri
                            }
                        }
                    } else {
                        if (PrivateVaultManager.isVaultUri(moment.imageUri)) {
                            PrivateVaultManager.exportToRegularStorage(app, moment.imageUri) ?: moment.imageUri
                        } else {
                            moment.imageUri
                        }
                    }
                    uriMap[moment.imageUri] = newUri
                    moment.copy(imageUri = newUri)
                }

                val oldCover = album.coverUri
                val newCover = when {
                    oldCover == null -> null
                    uriMap.containsKey(oldCover) -> uriMap[oldCover]
                    targetPrivate && !PrivateVaultManager.isVaultUri(oldCover) -> {
                        val enc = PrivateVaultManager.encryptIntoVault(app, Uri.parse(oldCover), false)
                        if (enc != null) {
                            PrivateVaultManager.deleteStoredMedia(app, oldCover)
                            enc
                        } else {
                            oldCover
                        }
                    }
                    !targetPrivate && PrivateVaultManager.isVaultUri(oldCover) -> {
                        PrivateVaultManager.exportToRegularStorage(app, oldCover) ?: oldCover
                    }
                    else -> oldCover
                }

                updatedMoments.forEach { dao.updateMoment(it) }
                dao.updateAlbum(album.copy(isPrivate = targetPrivate, coverUri = newCover))
            }

            if (targetPrivate && prefState.value.activeAlbumId == album.id) {
                prefState.value = prefState.value.copy(activeAlbumId = "")
                prefs.edit().putString(KEY_ACTIVE_ALBUM, "").apply()
            } else if (!targetPrivate && prefState.value.activePrivateAlbumId == album.id) {
                prefState.value = prefState.value.copy(activePrivateAlbumId = "")
            }
            prefState.value = prefState.value.copy(isVaultBusy = false)
        }
    }

    fun reorderAlbums(orderedIds: List<String>) {
        viewModelScope.launch {
            dao.reorderAlbums(orderedIds)
        }
    }

    fun setAlbumCoverFromDevice(album: AlbumEntity, uri: Uri) {
        viewModelScope.launch {
            val storedCover = if (album.isPrivate) {
                prefState.value = prefState.value.copy(isVaultBusy = true)
                val enc = withContext(Dispatchers.IO) {
                    PrivateVaultManager.encryptIntoVault(getApplication(), uri, false)
                }
                prefState.value = prefState.value.copy(isVaultBusy = false)
                enc ?: return@launch
            } else {
                persistUriPermission(uri)
                uri.toString()
            }
            val latestAlbum = dao.getAlbumById(album.id) ?: album
            dao.updateAlbum(
                latestAlbum.copy(
                    coverUri = storedCover,
                    coverBiasX = 0f,
                    coverBiasY = 0f,
                    coverScale = 1f
                )
            )
        }
    }

    fun updateAlbumCoverCrop(album: AlbumEntity, biasX: Float, biasY: Float, scale: Float) {
        updateAlbum(
            album.copy(
                coverBiasX = biasX.coerceIn(-1f, 1f),
                coverBiasY = biasY.coerceIn(-1f, 1f),
                coverScale = scale.coerceIn(1f, 2.8f)
            )
        )
    }

    fun toggleMomentTitleVisibility(moment: MomentEntity) {
        viewModelScope.launch {
            dao.updateMoment(moment.copy(showTitle = !moment.showTitle))
        }
    }

    fun deleteMoment(moment: MomentEntity) {
        viewModelScope.launch {
            val album = dao.getAlbumById(moment.albumId)
            dao.deleteMoment(moment)
            if (moment.driveMetaFileId != null || moment.driveFileId != null) {
                DriveSyncManager.deleteRemoteMoment(getApplication(), moment)
            }
            if (album?.coverUri != moment.imageUri) {
                withContext(Dispatchers.IO) {
                    PrivateVaultManager.deleteStoredMedia(getApplication(), moment.imageUri)
                }
            }
        }
    }

    fun refreshDriveAccount() {
        prefState.value = prefState.value.copy(
            driveAccount = DriveSyncManager.getAccountInfo(getApplication())
        )
    }

    fun signOutDrive() {
        DriveSyncManager.signOut(getApplication()) {
            prefState.value = prefState.value.copy(
                driveAccount = null,
                driveMembers = emptyList()
            )
        }
    }

    fun enableLiveSharing(
        albumWithMoments: AlbumWithMoments,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isDriveSyncing = true)
            val result = DriveSyncManager.enableLiveSharing(getApplication(), albumWithMoments)
            if (result.ok && result.album != null) {
                withContext(Dispatchers.IO) {
                    dao.updateAlbum(result.album)
                    result.moments.forEach { dao.updateMoment(it) }
                }
                prefState.value = prefState.value.copy(isDriveSyncing = false)
                onResult(true, null)
            } else {
                prefState.value = prefState.value.copy(isDriveSyncing = false)
                onResult(false, result.error)
            }
        }
    }

    fun syncSharedAlbum(
        albumWithMoments: AlbumWithMoments,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (prefState.value.isDriveSyncing) return
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isDriveSyncing = true)
            val result = DriveSyncManager.syncAlbum(getApplication(), albumWithMoments)
            if (result.ok && result.album != null) {
                withContext(Dispatchers.IO) {
                    if (result.toUpsert.isNotEmpty()) {
                        dao.insertMoments(result.toUpsert)
                    }
                    result.toDelete.forEach { dead ->
                        dao.deleteMoment(dead)
                        if (result.album.coverUri != dead.imageUri) {
                            PrivateVaultManager.deleteStoredMedia(getApplication(), dead.imageUri)
                        }
                    }
                    dao.updateAlbum(result.album)
                }
                prefState.value = prefState.value.copy(isDriveSyncing = false)
                val summary = buildString {
                    val parts = mutableListOf<String>()
                    if (result.addedCount > 0) parts.add("+${result.addedCount} new")
                    if (result.uploadedCount > 0) parts.add("${result.uploadedCount} uploaded")
                    if (result.updatedCount > 0) parts.add("${result.updatedCount} updated")
                    if (result.removedCount > 0) parts.add("${result.removedCount} removed")
                    if (parts.isEmpty()) append("Up to date") else append(parts.joinToString(", "))
                }
                onResult(true, summary)
            } else {
                prefState.value = prefState.value.copy(isDriveSyncing = false)
                onResult(false, result.error)
            }
        }
    }

    fun loadDriveMembers(folderId: String) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isLoadingMembers = true)
            val res = DriveSyncManager.listMembers(getApplication(), folderId)
            prefState.value = prefState.value.copy(
                isLoadingMembers = false,
                driveMembers = res.getOrDefault(emptyList())
            )
        }
    }

    fun addDriveMember(
        folderId: String,
        email: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = DriveSyncManager.addMember(getApplication(), folderId, email)
            if (res.isSuccess) {
                loadDriveMembers(folderId)
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.message)
            }
        }
    }

    fun kickDriveMember(
        folderId: String,
        member: DriveMember,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = DriveSyncManager.removeMember(getApplication(), folderId, member.permissionId)
            if (res.isSuccess) {
                loadDriveMembers(folderId)
                onResult(true, null)
            } else {
                onResult(false, res.exceptionOrNull()?.message)
            }
        }
    }

    fun joinSharedAlbum(
        folderId: String,
        importAsPrivate: Boolean,
        onResult: (Boolean, Boolean, String?, String?) -> Unit
    ) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isDriveSyncing = true)
            val result = DriveSyncManager.joinSharedAlbum(getApplication(), folderId, importAsPrivate)
            if (result.ok && result.album != null) {
                withContext(Dispatchers.IO) {
                    dao.insertAlbum(result.album)
                    if (result.moments.isNotEmpty()) {
                        dao.insertMoments(result.moments)
                    }
                }
                if (importAsPrivate) {
                    prefState.value = prefState.value.copy(
                        isDriveSyncing = false,
                        isPrivateMode = true,
                        activePrivateAlbumId = result.album.id
                    )
                } else {
                    prefState.value = prefState.value.copy(
                        isDriveSyncing = false,
                        isPrivateMode = false,
                        activeAlbumId = result.album.id
                    )
                    prefs.edit().putString(KEY_ACTIVE_ALBUM, result.album.id).apply()
                }
                onResult(true, false, result.album.title, null)
            } else {
                prefState.value = prefState.value.copy(isDriveSyncing = false)
                onResult(false, result.noAccess, null, result.error)
            }
        }
    }

    fun exportAlbumToShareFile(
        albumWithMoments: AlbumWithMoments,
        onResult: (File?) -> Unit
    ) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isArchiveBusy = true)
            val file = AlbumArchiveManager.exportToShareFile(getApplication(), albumWithMoments)
            prefState.value = prefState.value.copy(isArchiveBusy = false)
            onResult(file)
        }
    }

    fun exportAlbumToUri(
        albumWithMoments: AlbumWithMoments,
        targetUri: Uri,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isArchiveBusy = true)
            val ok = AlbumArchiveManager.exportToUri(getApplication(), albumWithMoments, targetUri)
            prefState.value = prefState.value.copy(isArchiveBusy = false)
            onResult(ok)
        }
    }

    fun importAlbumFromArchive(
        archiveUri: Uri,
        importAsPrivate: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            prefState.value = prefState.value.copy(isArchiveBusy = true)
            val imported = AlbumArchiveManager.importArchive(getApplication(), archiveUri, importAsPrivate)
            if (imported != null) {
                withContext(Dispatchers.IO) {
                    dao.insertAlbum(imported.album)
                    if (imported.moments.isNotEmpty()) {
                        dao.insertMoments(imported.moments)
                    }
                }
                if (importAsPrivate) {
                    prefState.value = prefState.value.copy(
                        isArchiveBusy = false,
                        isPrivateMode = true,
                        activePrivateAlbumId = imported.album.id
                    )
                } else {
                    prefState.value = prefState.value.copy(
                        isArchiveBusy = false,
                        isPrivateMode = false,
                        activeAlbumId = imported.album.id
                    )
                    prefs.edit().putString(KEY_ACTIVE_ALBUM, imported.album.id).apply()
                }
                onResult(true, imported.album.title)
            } else {
                prefState.value = prefState.value.copy(isArchiveBusy = false)
                onResult(false, null)
            }
        }
    }

    private fun persistUriPermission(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Photo Picker URIs may already be granted transiently
        }
    }

    companion object {
        private const val KEY_ACTIVE_ALBUM = "active_album_id"
        private const val KEY_NIGHT_GARDEN = "night_garden"
        private const val KEY_SHOW_HIDDEN = "show_hidden_boxes"
        private const val KEY_REVERSE_VINE = "reverse_vine_order"
        private const val KEY_HIDE_NAV_BAR = "hide_system_nav_bar"
        private const val KEY_HIDE_MOMENT_TITLES = "hide_all_moment_titles"
        private const val KEY_DISABLE_NAV_PILL = "disable_nav_pill"
        private const val KEY_DISABLE_ATMOSPHERE = "disable_atmosphere"
        private const val KEY_PREVIEW_VIDEOS_MUTED = "preview_videos_muted"
        private const val KEY_AUTO_PLAY_VIDEOS = "auto_play_videos"
        private const val KEY_ALWAYS_EXPAND_MEDIA = "always_expand_media"
        private const val KEY_ENABLE_PRIVATE_ALBUMS = "enable_private_albums"
    }
}
