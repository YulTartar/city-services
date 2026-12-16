package ru.course.cityservices.storage

import androidx.room.Entity
import kotlin.time.Instant
import ru.course.cityservices.domain.RequestStatus

enum class SyncState { PENDING, UNCONFIRMED, SYNCED }

@Entity(tableName = "requests", primaryKeys = ["userId", "clientRequestId"])
data class RequestEntity(
    val clientRequestId: String,
    val userId: Long,
    val serviceId: Long,
    val comment: String,
    val address: String,
    val createdAt: Instant,
    val status: RequestStatus,
    val syncState: SyncState,
    val serverId: Long? = null
)

@Entity(tableName = "notifications", primaryKeys = ["userId", "id"])
data class NoticeEntity(
    val id: String,
    val userId: Long,
    val text: String,
    val createdAt: Instant,
    val isRead: Boolean = false
)
