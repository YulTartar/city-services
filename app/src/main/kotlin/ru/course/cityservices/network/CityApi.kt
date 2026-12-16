package ru.course.cityservices.network

import ru.course.cityservices.model.RequestResponse
import ru.course.cityservices.model.ServiceResponse

interface CityApi : SyncProtocol {

    suspend fun login(username: String, password: String): AuthResponse

    suspend fun getServices(): List<ServiceResponse>

    suspend fun getRequests(userId: Long): List<RequestResponse>

    suspend fun createRequest(
        userId: Long,
        serviceId: Long,
        comment: String,
        address: String
    ): RequestResponse
}

data class AuthResponse(
    val success: Boolean,
    val userId: Long,
    val displayName: String,
    val error: String? = null
)
