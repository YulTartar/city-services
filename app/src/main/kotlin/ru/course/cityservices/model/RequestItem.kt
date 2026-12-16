package ru.course.cityservices.model

import kotlin.time.Instant
import ru.course.cityservices.domain.RequestStatus

data class RequestItem(
    val id: String,
    val serviceId: Long,
    val comment: String,
    val address: String,
    val createdAt: Instant,
    val status: RequestStatus,
    val pending: Boolean,
    val unconfirmed: Boolean,
    val number: String
)

data class Notice(val id: String, val text: String, val createdAt: Instant, val isRead: Boolean)
