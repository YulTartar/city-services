package ru.course.cityservices.model

import kotlin.time.Instant

data class ServiceResponse(
    val id: Long,
    val title: String,
    val description: String,
    val category: String
)

data class RequestResponse(
    val id: Long,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
)
