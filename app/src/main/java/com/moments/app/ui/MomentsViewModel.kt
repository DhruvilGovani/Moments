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
    val hideSystemNavBar: Boolean = false,
    val hideAllMomentTitles: Boolean = false
) {
    val activeAlbum: AlbumWithMoments?
        get() = albums.firstOrNull { it.album.id == activeAlbumId } ?: albums.firstOrNull()
}

class MomentsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("moments_prefs", Context.MODE_PRIVATE)
    private val dao = MomentsDatabase.getInstance(application).momentDao()

    private val activeAlbumId = MutableStateFlow(prefs.getString(KEY_ACTIVE_ALBUM, "") ?: "")
    private val isNightGarden = MutableStateFlow(prefs.getBoolean(KEY_NIGHT_GARDEN, false))
    private val showHiddenBoxes = MutableStateFlow(prefs.getBoolean(KEY_SHOW_HIDDEN, false))
    private val hideSystemNavBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_NAV_BAR, false))
    private val hideAllMomentTitles = MutableStateFlow(prefs.getBoolean(KEY_HIDE_MOMENT_TITLES, false))

    val uiState: StateFlow<MomentsUiState> = combine(
        dao.observeAllAlbums(),
        activeAlbumId,
        isNightGarden,
        showHiddenBoxes,
        hideSystemNavBar,
        hideAllMomentTitles
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val albums = values[0] as List<AlbumWithMoments>
        val selectedId = values[1] as String
        val dark = values[2] as Boolean
        val showHidden = values[3] as Boolean
        val hideNav = values[4] as Boolean
        val hideTitles = values[5] as Boolean

        val sorted = albums.map { item ->
            item.copy(moments = item.moments.sortedBy { it.sortOrder })
        }
        MomentsUiState(
            isLoading = false,
            albums = sorted,
            activeAlbumId = selectedId,
            isNightGarden = dark,
            showHiddenBoxes = showHidden,
            hideSystemNavBar = hideNav,
            hideAllMomentTitles = hideTitles
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MomentsUiState(
            isLoading = true,
            activeAlbumId = activeAlbumId.value,
            isNightGarden = isNightGarden.value,
            showHiddenBoxes = showHiddenBoxes.value,
            hideSystemNavBar = hideSystemNavBar.value,
            hideAllMomentTitles = hideAllMomentTitles.value
        )
    )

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
        private const val KEY_HIDE_NAV_BAR = "hide_system_nav_bar"
        private const val KEY_HIDE_MOMENT_TITLES = "hide_all_moment_titles"
    }
}
