package com.moments.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.data.MomentsDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MomentsUiState(
    val albums: List<AlbumWithMoments> = emptyList(),
    val activeAlbumId: String = "",
    val isNightGarden: Boolean = false
) {
    val activeAlbum: AlbumWithMoments?
        get() = albums.firstOrNull { it.album.id == activeAlbumId } ?: albums.firstOrNull()
}

class MomentsViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = MomentsDatabase.getInstance(application).momentDao()

    private val activeAlbumId = MutableStateFlow("")
    private val isNightGarden = MutableStateFlow(false)

    val uiState: StateFlow<MomentsUiState> = combine(
        dao.observeAllAlbums(),
        activeAlbumId,
        isNightGarden
    ) { albums, selectedId, dark ->
        val sorted = albums.map { item ->
            item.copy(moments = item.moments.sortedBy { it.sortOrder })
        }
        MomentsUiState(
            albums = sorted,
            activeAlbumId = selectedId,
            isNightGarden = dark
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MomentsUiState()
    )

    fun selectAlbum(id: String) {
        activeAlbumId.value = id
    }

    fun toggleNightGarden() {
        isNightGarden.value = !isNightGarden.value
    }

    fun addMoment(title: String, meta: String, story: String, photoUri: Uri?) {
        val current = uiState.value.activeAlbum ?: return
        val uri = photoUri ?: return
        persistUriPermission(uri)

        viewModelScope.launch {
            val nextOrder = (current.moments.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.insertMoment(
                MomentEntity(
                    id = "m-${System.currentTimeMillis()}",
                    albumId = current.album.id,
                    title = title.trim(),
                    meta = meta.trim().ifEmpty { "Today" },
                    story = story.trim(),
                    imageUri = uri.toString(),
                    sortOrder = nextOrder
                )
            )
        }
    }

    fun createAlbum(title: String, location: String, season: String, photoUris: List<Uri>) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val albumId = "album-${System.currentTimeMillis()}"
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

            val moments = photoUris.mapIndexed { idx, uri ->
                persistUriPermission(uri)
                MomentEntity(
                    id = "custom-${System.currentTimeMillis()}-$idx",
                    albumId = albumId,
                    title = "Moment ${idx + 1}",
                    meta = "Branch ${String.format("%02d", idx + 1)} • $cleanSeason",
                    story = "Tap Edit Story in the lightbox to add a reflection.",
                    imageUri = uri.toString(),
                    sortOrder = idx
                )
            }

            if (moments.isNotEmpty()) {
                dao.insertMoments(moments)
            }
            activeAlbumId.value = albumId
        }
    }

    fun updateMoment(moment: MomentEntity, newTitle: String, newStory: String) {
        viewModelScope.launch {
            dao.updateMoment(
                moment.copy(
                    title = newTitle.trim().ifEmpty { moment.title },
                    story = newStory.trim()
                )
            )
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
}
