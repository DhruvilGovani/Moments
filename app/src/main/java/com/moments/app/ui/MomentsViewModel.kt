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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MomentsUiState(
    val isLoading: Boolean = true,
    val albums: List<AlbumWithMoments> = emptyList(),
    val activeAlbumId: String = "",
    val isNightGarden: Boolean = false,
    val showHiddenBoxes: Boolean = false,
    val reverseVineOrder: Boolean = false,
    val hideSystemNavBar: Boolean = false,
    val hideAllMomentTitles: Boolean = false,
    val disableNavPill: Boolean = false,
    val disableAtmosphere: Boolean = false,
    val previewVideosMuted: Boolean = false,
    val autoPlayVideos: Boolean = true,
    val alwaysExpandMedia: Boolean = false
) {
    val activeAlbum: AlbumWithMoments?
        get() = albums.firstOrNull { it.album.id == activeAlbumId } ?: albums.firstOrNull()
}

private data class PreferenceSnapshot(
    val activeAlbumId: String,
    val isNightGarden: Boolean,
    val showHiddenBoxes: Boolean,
    val reverseVineOrder: Boolean,
    val hideSystemNavBar: Boolean,
    val hideAllMomentTitles: Boolean,
    val disableNavPill: Boolean,
    val disableAtmosphere: Boolean,
    val previewVideosMuted: Boolean,
    val autoPlayVideos: Boolean,
    val alwaysExpandMedia: Boolean
)

class MomentsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("moments_prefs", Context.MODE_PRIVATE)
    private val dao = MomentsDatabase.getInstance(application).momentDao()

    private val prefState = MutableStateFlow(
        PreferenceSnapshot(
            activeAlbumId = prefs.getString(KEY_ACTIVE_ALBUM, "") ?: "",
            isNightGarden = prefs.getBoolean(KEY_NIGHT_GARDEN, false),
            showHiddenBoxes = prefs.getBoolean(KEY_SHOW_HIDDEN, false),
            reverseVineOrder = prefs.getBoolean(KEY_REVERSE_VINE, false),
            hideSystemNavBar = prefs.getBoolean(KEY_HIDE_NAV_BAR, false),
            hideAllMomentTitles = prefs.getBoolean(KEY_HIDE_MOMENT_TITLES, false),
            disableNavPill = prefs.getBoolean(KEY_DISABLE_NAV_PILL, false),
            disableAtmosphere = prefs.getBoolean(KEY_DISABLE_ATMOSPHERE, false),
            previewVideosMuted = prefs.getBoolean(KEY_PREVIEW_VIDEOS_MUTED, false),
            autoPlayVideos = prefs.getBoolean(KEY_AUTO_PLAY_VIDEOS, true),
            alwaysExpandMedia = prefs.getBoolean(KEY_ALWAYS_EXPAND_MEDIA, false)
        )
    )

    val uiState: StateFlow<MomentsUiState> = combine(
        dao.observeAllAlbums(),
        prefState
    ) { albums, p ->
        val sorted = albums.map { item ->
            item.copy(moments = item.moments.sortedBy { it.sortOrder })
        }
        MomentsUiState(
            isLoading = false,
            albums = sorted,
            activeAlbumId = p.activeAlbumId,
            isNightGarden = p.isNightGarden,
            showHiddenBoxes = p.showHiddenBoxes,
            reverseVineOrder = p.reverseVineOrder,
            hideSystemNavBar = p.hideSystemNavBar,
            hideAllMomentTitles = p.hideAllMomentTitles,
            disableNavPill = p.disableNavPill,
            disableAtmosphere = p.disableAtmosphere,
            previewVideosMuted = p.previewVideosMuted,
            autoPlayVideos = p.autoPlayVideos,
            alwaysExpandMedia = p.alwaysExpandMedia
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = prefState.value.let { p ->
            MomentsUiState(
                isLoading = true,
                activeAlbumId = p.activeAlbumId,
                isNightGarden = p.isNightGarden,
                showHiddenBoxes = p.showHiddenBoxes,
                reverseVineOrder = p.reverseVineOrder,
                hideSystemNavBar = p.hideSystemNavBar,
                hideAllMomentTitles = p.hideAllMomentTitles,
                disableNavPill = p.disableNavPill,
                disableAtmosphere = p.disableAtmosphere,
                previewVideosMuted = p.previewVideosMuted,
                autoPlayVideos = p.autoPlayVideos,
                alwaysExpandMedia = p.alwaysExpandMedia
            )
        }
    )

    fun selectAlbum(id: String) {
        prefState.value = prefState.value.copy(activeAlbumId = id)
        prefs.edit().putString(KEY_ACTIVE_ALBUM, id).apply()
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
                        isVideo = meta.isVideo,
                        durationMs = meta.durationMs
                    )
                }
            }
            dao.insertMoments(newMoments)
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
            val nextSortOrder = (uiState.value.albums.maxOfOrNull { it.album.sortOrder } ?: -1) + 1
            dao.insertAlbum(
                AlbumEntity(
                    id = albumId,
                    title = cleanTitle,
                    location = cleanLoc,
                    season = cleanSeason,
                    subtitle = "A custom botanical creeper album woven from personal moments.",
                    sortOrder = nextSortOrder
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
                        sortOrder = idx,
                        isVideo = meta.isVideo,
                        durationMs = meta.durationMs
                    )
                }
            }

            if (moments.isNotEmpty()) {
                dao.insertMoments(moments)
            }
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
            dao.updateMoment(
                moment.copy(
                    title = newTitle.trim().ifEmpty { moment.title },
                    dateLabel = newDate.trim().ifEmpty { moment.dateLabel },
                    timeLabel = newTime.trim().ifEmpty { moment.timeLabel },
                    story = newStory.trim()
                )
            )
        }
    }

    fun updateAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            dao.updateAlbum(album)
        }
    }

    fun deleteAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            dao.deleteAlbum(album)
            if (prefState.value.activeAlbumId == album.id) {
                selectAlbum("")
            }
        }
    }

    fun reorderAlbums(orderedIds: List<String>) {
        viewModelScope.launch {
            dao.reorderAlbums(orderedIds)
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
            dao.updateMoment(moment.copy(showTitle = !moment.showTitle))
        }
    }

    fun deleteMoment(moment: MomentEntity) {
        viewModelScope.launch {
            dao.deleteMoment(moment)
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
    }
}
