package ru.course.cityservices.storage

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object HistoryMigration : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE requests RENAME TO previous_requests")
        db.execSQL(
            """
            CREATE TABLE requests (
                clientRequestId TEXT NOT NULL, userId INTEGER NOT NULL, serviceId INTEGER NOT NULL,
                comment TEXT NOT NULL, address TEXT NOT NULL, createdAt INTEGER NOT NULL,
                status TEXT NOT NULL, syncState TEXT NOT NULL, serverId INTEGER,
                PRIMARY KEY(userId, clientRequestId)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO requests
            SELECT CAST(id AS TEXT), userId, serviceId, comment, address, createdAt,
                CASE status
                    WHEN 'Принята' THEN 'ACCEPTED'
                    WHEN 'В работе' THEN 'IN_PROGRESS'
                    WHEN 'Выполнена' THEN 'DONE'
                    ELSE 'CREATED'
                END,
                CASE WHEN id >= 1000000000000 AND status = 'Создана'
                     THEN 'UNCONFIRMED' ELSE 'SYNCED' END,
                CASE WHEN id >= 1000000000000 AND status = 'Создана' THEN NULL ELSE id END
            FROM previous_requests
            """.trimIndent()
        )
        db.execSQL("DROP TABLE previous_requests")
        db.execSQL(
            """
            CREATE TABLE notifications (
                id TEXT NOT NULL, userId INTEGER NOT NULL, text TEXT NOT NULL,
                createdAt INTEGER NOT NULL, isRead INTEGER NOT NULL,
                PRIMARY KEY(userId, id)
            )
            """.trimIndent()
        )
    }
}
