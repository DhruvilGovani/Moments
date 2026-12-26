package com.moments.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MomentDao {
    @Transaction
    @Query("SELECT * FROM albums ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllAlbums(): Flow<List<AlbumWithMoments>>

    @Query("SELECT COUNT(*) FROM albums")
    suspend fun getAlbumCount(): Int

    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    suspend fun getAlbumById(albumId: String): AlbumEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity)

    @Update
    suspend fun updateAlbum(album: AlbumEntity)

    @Delete
    suspend fun deleteAlbum(album: AlbumEntity)

    @Query("UPDATE albums SET sortOrder = :sortOrder WHERE id = :albumId")
    suspend fun updateAlbumSortOrder(albumId: String, sortOrder: Int)

    @Transaction
    suspend fun reorderAlbums(orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, id ->
            updateAlbumSortOrder(id, index)
        }
    }

    @Query("DELETE FROM albums WHERE isPrivate = 1")
    suspend fun deleteAllPrivateAlbums()

    @Query("SELECT * FROM moments WHERE albumId = :albumId")
    suspend fun getMomentsForAlbum(albumId: String): List<MomentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoments(moments: List<MomentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoment(moment: MomentEntity)

    @Update
    suspend fun updateMoment(moment: MomentEntity)

    @Delete
    suspend fun deleteMoment(moment: MomentEntity)
}
