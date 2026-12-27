package com.moments.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val location: String,
    val season: String,
    val subtitle: String,
    val coverUri: String? = null,
    val coverBiasX: Float = 0f,
    val coverBiasY: Float = 0f,
    val coverScale: Float = 1f,
    val showLocationPin: Boolean = true,
    val showLocation: Boolean = true,
    val showSeason: Boolean = true,
    val showSubtitle: Boolean = true,
    val sortOrder: Int = 0,
    val isPrivate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val driveFolderId: String? = null,
    val isSharedAlbum: Boolean = false,
    val isGardener: Boolean = false,
    val lastSyncedAt: Long = 0L
)

@Entity(
    tableName = "moments",
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["albumId"])]
)
data class MomentEntity(
    @PrimaryKey val id: String,
    val albumId: String,
    val title: String,
    val dateLabel: String,
    val timeLabel: String,
    val aspectRatio: Float,
    val story: String,
    val imageUri: String,
    val sortOrder: Int,
    val showTitle: Boolean = true,
    val isVideo: Boolean = false,
    val durationMs: Long = 0L,
    val driveFileId: String? = null,
    val driveMetaFileId: String? = null,
    val ownerEmail: String? = null,
    val updatedAt: Long = 0L
)

data class AlbumWithMoments(
    @Embedded val album: AlbumEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "albumId"
    )
    val moments: List<MomentEntity>
)
