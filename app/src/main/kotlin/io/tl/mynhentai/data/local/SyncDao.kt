package io.tl.mynhentai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity)

    @Query("SELECT * FROM pending_sync WHERE kind = :kind ORDER BY id ASC")
    suspend fun getByKind(kind: String): List<PendingSyncEntity>

    @Query("SELECT * FROM pending_sync WHERE kind IN (:kinds) ORDER BY id ASC")
    suspend fun getByKinds(kinds: List<String>): List<PendingSyncEntity>

    @Query("SELECT * FROM pending_sync WHERE id = :id")
    suspend fun getById(id: Long): PendingSyncEntity?

    @Query("SELECT * FROM pending_sync WHERE kind IN (:kinds) AND targetId = :targetId ORDER BY id ASC")
    suspend fun getForTarget(kinds: List<String>, targetId: Long): List<PendingSyncEntity>

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM pending_sync WHERE kind = :kind AND targetId = :targetId")
    suspend fun deleteByTarget(kind: String, targetId: Long)

    @Query("DELETE FROM pending_sync")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM pending_sync")
    fun observeCount(): Flow<Int>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM pending_sync " +
            "WHERE targetId = :targetId AND kind IN ('favorite_add', 'favorite_remove'))"
    )
    suspend fun hasPendingFavorite(targetId: Long): Boolean
}
