package ru.course.cityservices.storage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import ru.course.cityservices.domain.MessageState

@Entity(tableName = "messages", primaryKeys = ["userId", "requestKey", "messageId"])
data class ChatMessage(
    val userId: Long,
    val requestKey: String,
    val messageId: String,
    val body: String,
    val createdAt: Instant,
    val state: MessageState,
    val unread: Boolean
)

data class UnreadCount(val requestKey: String, val total: Int)

@Dao
interface ChatDao {
    @Query("SELECT * FROM messages WHERE userId = :user AND requestKey = :key ORDER BY createdAt, rowid")
    fun messages(user: Long, key: String): Flow<List<ChatMessage>>

    @Query("SELECT requestKey, COUNT(*) AS total FROM messages WHERE userId = :user AND unread = 1 GROUP BY requestKey")
    fun unread(user: Long): Flow<List<UnreadCount>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: ChatMessage): Long

    @Query("UPDATE messages SET unread = 0 WHERE userId = :user AND requestKey = :key AND unread = 1")
    suspend fun read(user: Long, key: String)

    @Query("""
        UPDATE messages SET state = 'CONFIRMED'
        WHERE userId = :user AND requestKey = :key AND messageId = :id AND state = 'UNCONFIRMED'
    """)
    suspend fun confirm(user: Long, key: String, id: String)
}

object ChatMigration : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE messages (
                userId INTEGER NOT NULL, requestKey TEXT NOT NULL, messageId TEXT NOT NULL,
                body TEXT NOT NULL, createdAt INTEGER NOT NULL, state TEXT NOT NULL,
                unread INTEGER NOT NULL, PRIMARY KEY(userId, requestKey, messageId)
            )
            """.trimIndent()
        )
    }
}
