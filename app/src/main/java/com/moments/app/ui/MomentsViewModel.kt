package com.moments.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.data.MomentsDatabase
import com.moments.app.data.PhotoMetadataReader
import com.moments.app.data.SharedSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MomentsUiState(
    val albums: List<AlbumWithMoments> = emptyList(),
    val activeAlbumId: String = "",
    val isNightGarden: Boolean = false,
    val showHiddenBoxes: Boolean = false,
    val hideSystemNavBar: Boolean = false,
    val hideAllMomentTitles: Boolean = false,
    val cloudinaryCloudName: String = "",
    val cloudinaryUploadPreset: String = "",
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null
) {
    val activeAlbum: AlbumWithMoments?
        get() = albums.firstOrNull { it.album.id == activeAlbumId } ?: albums.firstOrNull()
}

class MomentsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("moments_prefs", Context.MODE_PRIVATE)
    private val dao = MomentsDatabase.getInstance(application).momentDao()
    private val syncManager = SharedSyncManager(application, dao, viewModelScope)

    private val activeAlbumId = MutableStateFlow(prefs.getString(KEY_ACTIVE_ALBUM, "") ?: "")
    private val isNightGarden = MutableStateFlow(prefs.getBoolean(KEY_NIGHT_GARDEN, false))
    private val showHiddenBoxes = MutableStateFlow(prefs.getBoolean(KEY_SHOW_HIDDEN, false))
    private val hideSystemNavBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_NAV_BAR, false))
    private val hideAllMomentTitles = MutableStateFlow(prefs.getBoolean(KEY_HIDE_MOMENT_TITLES, false))
    private val cloudinaryCloudName = MutableStateFlow(prefs.getString(KEY_CLOUD_NAME, "") ?: "")
    private val cloudinaryUploadPreset = MutableStateFlow(prefs.getString(KEY_UPLOAD_PRESET, "") ?: "")
    private val isSyncing = MutableStateFlow(false)
    private val syncStatusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MomentsUiState> = combine(
        dao.observeAllAlbums(),
        activeAlbumId,
        isNightGarden,
        showHiddenBoxes,
        hideSystemNavBar,
        hideAllMomentTitles,
        cloudinaryCloudName,
        cloudinaryUploadPreset,
        isSyncing,
        syncStatusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val albums = values[0] as List<AlbumWithMoments>
        val sorted = albums.map { item ->
            item.copy(moments = item.moments.sortedBy { it.sortOrder })
        }
        MomentsUiState(
            albums = sorted,
            activeAlbumId = values[1] as String,
            isNightGarden = values[2] as Boolean,
            showHiddenBoxes = values[3] as Boolean,
            hideSystemNavBar = values[4] as Boolean,
            hideAllMomentTitles = values[5] as Boolean,
            cloudinaryCloudName = values[6] as String,
            cloudinaryUploadPreset = values[7] as String,
            isSyncing = values[8] as Boolean,
            syncStatusMessage = values[9] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MomentsUiState(
            activeAlbumId = activeAlbumId.value,
            isNightGarden = isNightGarden.value,
            showHiddenBoxes = showHiddenBoxes.value,
            hideSystemNavBar = hideSystemNavBar.value,
            hideAllMomentTitles = hideAllMomentTitles.value,
            cloudinaryCloudName = cloudinaryCloudName.value,
            cloudinaryUploadPreset = cloudinaryUploadPreset.value
        )
    )

    init {
        syncManager.startListeningAllSharedAlbums()
    }

    override fun onCleared() {
        syncManager.stopAllListeners()
        super.onCleared()
    }

    fun selectAlbum(id: String) {
        activeAlbumId.value = id
        prefs.edit().putString(KEY_ACTIVE_ALBUM, id).apply()
    }

    fun toggleNightGarden() {
        val next = !isNightGarden.value
        isNightGarden.value = next
        prefs.edit().putBoolean(KEY_NIGHT_GARDEN, next).apply()
    }

    fun toggleShowHiddenBoxes() {
        val next = !showHiddenBoxes.value
        showHiddenBoxes.value = next
        prefs.edit().putBoolean(KEY_SHOW_HIDDEN, next).apply()
    }

    fun toggleHideSystemNavBar() {
        val next = !hideSystemNavBar.value
        hideSystemNavBar.value = next
        prefs.edit().putBoolean(KEY_HIDE_NAV_BAR, next).apply()
    }

    fun toggleHideAllMomentTitles() {
        val next = !hideAllMomentTitles.value
        hideAllMomentTitles.value = next
        prefs.edit().putBoolean(KEY_HIDE_MOMENT_TITLES, next).apply()
    }

    fun updateCloudinaryConfig(cloudName: String, uploadPreset: String) {
        val cleanName = cloudName.trim()
        val cleanPreset = uploadPreset.trim()
        cloudinaryCloudName.value = cleanName
        cloudinaryUploadPreset.value = cleanPreset
        prefs.edit()
            .putString(KEY_CLOUD_NAME, cleanName)
            .putString(KEY_UPLOAD_PRESET, cleanPreset)
            .apply()
    }

    fun clearSyncStatus() {
        syncStatusMessage.value = null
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

        viewModelScope.launch {
            val baseOrder = (current.moments.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val cleanTitle = title.trim()
            val now = System.currentTimeMillis()

            val newMoments = withContext(Dispatchers.IO) {
                photoUris.mapIndexed { idx, uri ->
                    persistUriPermission(uri)
                    val meta = PhotoMetadataReader.read(getApplication(), uri)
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
                        imageUri = uri.toString(),
                        sortOrder = baseOrder + idx,
                        remoteId = if (current.album.isShared) "m-$now-$idx" else null
                    )
                }
            }
            dao.insertMoments(newMoments)

            if (current.album.isShared) {
                isSyncing.value = true
                runCatching {
                    syncManager.pushNewMoments(
                        album = current.album,
                        moments = newMoments,
                        cloudName = cloudinaryCloudName.value,
                        uploadPreset = cloudinaryUploadPreset.value
                    )
                }.onFailure { err ->
                    syncStatusMessage.value = err.message ?: "Cloud upload failed."
                }
                isSyncing.value = false
            }
        }
    }

    fun createAlbum(title: String, location: String, season: String, photoUris: List<Uri>) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val now = System.currentTimeMillis()
        val albumId = "album-$now"
        val cleanLoc = location.trim().ifEmpty { "Personal Journal" }
        val cleanSeason = season.trim().ifEmpty { "2026" }

        viewModelScope.launch {
            dao.insertAlbum(
                AlbumEntity(
                    id = albumId,
                    title = cleanTitle,
                    location = cleanLoc,
                    season = cleanSeason,
                    subtitle = "A custom botanical creeper album woven from personal moments."
                )
            )

            val moments = withContext(Dispatchers.IO) {
                photoUris.mapIndexed { idx, uri ->
                    persistUriPermission(uri)
                    val meta = PhotoMetadataReader.read(getApplication(), uri)
                    MomentEntity(
                        id = "custom-$now-$idx",
                        albumId = albumId,
                        title = "Moment ${idx + 1}",
                        dateLabel = meta.dateLabel,
                        timeLabel = meta.timeLabel,
                        aspectRatio = meta.aspectRatio,
                        story = "",
                        imageUri = uri.toString(),
                        sortOrder = idx
                    )
                }
            }

            if (moments.isNotEmpty()) {
                dao.insertMoments(moments)
            }
            selectAlbum(albumId)
        }
    }

    fun shareAlbum(albumWithMoments: AlbumWithMoments) {
        viewModelScope.launch {
            isSyncing.value = true
            runCatching {
                syncManager.sharePersonalAlbum(
                    albumWithMoments = albumWithMoments,
                    cloudName = cloudinaryCloudName.value,
                    uploadPreset = cloudinaryUploadPreset.value
                )
            }.onSuccess { code ->
                syncStatusMessage.value = "Shared! Invite code: $code"
            }.onFailure { err ->
                syncStatusMessage.value = err.message ?: "Could not share album."
            }
            isSyncing.value = false
        }
    }

    fun joinSharedAlbum(code: String) {
        viewModelScope.launch {
            isSyncing.value = true
            runCatching {
                syncManager.joinByCode(code)
            }.onSuccess { localId ->
                selectAlbum(localId)
                syncStatusMessage.value = "Joined shared album ${code.trim().uppercase()}"
            }.onFailure { err ->
                syncStatusMessage.value = err.message ?: "Could not join album."
            }
            isSyncing.value = false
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
                story = newStory.trim()
            )
            dao.updateMoment(updated)

            val parentAlbum = uiState.value.albums.firstOrNull { it.album.id == moment.albumId }?.album
            if (parentAlbum != null && parentAlbum.isShared) {
                runCatching { syncManager.pushMomentUpdate(parentAlbum, updated) }
            }
        }
    }

    fun updateAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            dao.updateAlbum(album)
            if (album.isShared) {
                runCatching {
                    syncManager.pushAlbumUpdate(album, cloudinaryCloudName.value, cloudinaryUploadPreset.value)
                }.onFailure { err ->
                    syncStatusMessage.value = err.message ?: "Could not sync album changes."
                }
            }
        }
    }

    fun deleteAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            if (album.isShared) {
                syncManager.leaveOrDeleteSharedAlbum(album)
            } else {
                dao.deleteAlbum(album)
            }
            if (activeAlbumId.value == album.id) {
                selectAlbum("")
            }
        }
    }

    fun setAlbumCoverFromDevice(album: AlbumEntity, uri: Uri) {
        persistUriPermission(uri)
        updateAlbum(album.copy(coverUri = uri.toString(), coverBiasX = 0f, coverBiasY = 0f, coverScale = 1f))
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
            val updated = moment.copy(showTitle = !moment.showTitle)
            dao.updateMoment(updated)
            val parentAlbum = uiState.value.albums.firstOrNull { it.album.id == moment.albumId }?.album
            if (parentAlbum != null && parentAlbum.isShared) {
                runCatching { syncManager.pushMomentUpdate(parentAlbum, updated) }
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
        private const val KEY_HIDE_NAV_BAR = "hide_system_nav_bar"
        private const val KEY_HIDE_MOMENT_TITLES = "hide_all_moment_titles"
        private const val KEY_CLOUD_NAME = "cloudinary_cloud_name"
        private const val KEY_UPLOAD_PRESET = "cloudinary_upload_preset"
    }
}
