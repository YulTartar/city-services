package ru.course.cityservices.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HistoryDao {
    @Query("SELECT * FROM requests WHERE userId = :userId ORDER BY createdAt DESC")
    abstract fun forUser(userId: Long): Flow<List<RequestEntity>>

    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC, rowid DESC")
    abstract fun notices(userId: Long): Flow<List<NoticeEntity>>

    @Query("SELECT * FROM requests WHERE userId = :userId AND syncState = 'PENDING' ORDER BY createdAt")
    abstract suspend fun pending(userId: Long): List<RequestEntity>

    @Query("SELECT * FROM requests WHERE userId = :userId AND clientRequestId = :id")
    abstract suspend fun find(userId: Long, id: String): RequestEntity?

    @Query("SELECT * FROM requests WHERE userId = :userId AND serverId = :serverId ORDER BY createdAt DESC LIMIT 1")
    abstract suspend fun byServerId(userId: Long, serverId: Long): RequestEntity?

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId AND id = :id")
    abstract suspend fun markRead(userId: Long, id: String)

    @Upsert
    abstract suspend fun save(row: RequestEntity)

    @Insert
    abstract suspend fun addNotice(notice: NoticeEntity)

    @Transaction
    open suspend fun applyChange(row: RequestEntity, notice: NoticeEntity?) {
        save(row)
        if (notice != null) addNotice(notice)
    }
}
