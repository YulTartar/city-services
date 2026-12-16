package ru.course.cityservices.model

import kotlin.time.Instant
import ru.course.cityservices.domain.MessageState

data class MessageItem(
    val messageId: String,
    val body: String,
    val createdAt: Instant,
    val state: MessageState,
    val unread: Boolean
)
