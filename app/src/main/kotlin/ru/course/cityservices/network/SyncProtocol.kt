package ru.course.cityservices.network

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import ru.course.cityservices.domain.RequestStatus

data class RequestDto(
    val clientRequestId: String,
    val userId: Long,
    val serviceId: Long,
    val comment: String,
    val address: String,
    val createdAt: Instant,
    val status: RequestStatus,
    val serverId: Long? = null
)

data class SyncResponse(val changes: List<RequestDto>, val cursor: Instant)

interface SyncProtocol {
    val events: Flow<RequestDto>
    suspend fun sync(userId: Long, pendingCreates: List<RequestDto>, since: Instant): SyncResponse
}
