package ru.course.cityservices.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [RequestEntity::class, NoticeEntity::class, ChatMessage::class], version = 3, exportSchema = false)
@TypeConverters(InstantConverter::class)
abstract class CityDatabase : RoomDatabase() {
    abstract fun chat(): ChatDao
    abstract fun history(): HistoryDao
}
