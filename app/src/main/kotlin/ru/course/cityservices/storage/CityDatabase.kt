package ru.course.cityservices.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [RequestEntity::class, NoticeEntity::class], version = 2, exportSchema = false)
@TypeConverters(InstantConverter::class)
abstract class CityDatabase : RoomDatabase() {
    abstract fun history(): HistoryDao
}
