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
    @Query("SELECT * FROM albums ORDER BY createdAt ASC")
    fun observeAllAlbums(): Flow<List<AlbumWithMoments>>

    @Transaction
    @Query("SELECT * FROM albums WHERE isShared = 1")
    suspend fun getSharedAlbumsOnce(): List<AlbumWithMoments>

    @Transaction
    @Query("SELECT * FROM albums WHERE shareCode = :code LIMIT 1")
    suspend fun getAlbumByShareCode(code: String): AlbumWithMoments?

    @Query("SELECT * FROM moments WHERE albumId = :albumId")
    suspend fun getMomentsForAlbumOnce(albumId: String): List<MomentEntity>

    @Query("SELECT * FROM moments WHERE albumId = :albumId AND remoteId = :remoteId LIMIT 1")
    suspend fun getMomentByRemoteId(albumId: String, remoteId: String): MomentEntity?

    @Query("SELECT COUNT(*) FROM albums")
    suspend fun getAlbumCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity)

    @Update
    suspend fun updateAlbum(album: AlbumEntity)

    @Delete
    suspend fun deleteAlbum(album: AlbumEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoments(moments: List<MomentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoment(moment: MomentEntity)

    @Update
    suspend fun updateMoment(moment: MomentEntity)

    @Query("DELETE FROM moments WHERE albumId = :albumId")
    suspend fun deleteMomentsForAlbum(albumId: String)
}
