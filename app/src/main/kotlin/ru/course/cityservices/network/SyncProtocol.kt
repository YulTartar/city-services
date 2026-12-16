package ru.course.cityservices.network

import kotlin.time.Instant
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.model.RequestResponse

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

interface SyncProtocol {
    suspend fun send(row: RequestDto): RequestDto
    suspend fun changes(userId: Long): List<RequestDto>
}

class CitySync(private val api: CityApi) : SyncProtocol {
    override suspend fun send(row: RequestDto): RequestDto {
        val response = api.createRequest(row.userId, row.serviceId, row.comment, row.address)
        return response.toDto(row.clientRequestId)
            ?: throw java.io.IOException("Неизвестный статус заявки")
    }

    override suspend fun changes(userId: Long) = api.getRequests(userId)
        .filter { it.userId == userId }
        .mapNotNull { it.toDto(it.id.toString()) }

    private fun RequestResponse.toDto(key: String): RequestDto? {
        val parsed = RequestStatus.fromTitle(status) ?: return null
        return RequestDto(key, userId, serviceId, comment, address, createdAt, parsed, id)
    }
}
