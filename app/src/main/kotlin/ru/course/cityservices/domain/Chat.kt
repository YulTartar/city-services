package ru.course.cityservices.domain

enum class ChatAccess { CLOSED, READ_ONLY, OPEN }

fun RequestStatus.chatAccess(): ChatAccess = when (this) {
    RequestStatus.CREATED -> ChatAccess.CLOSED
    RequestStatus.ACCEPTED, RequestStatus.IN_PROGRESS -> ChatAccess.OPEN
    RequestStatus.DONE -> ChatAccess.READ_ONLY
}

enum class ChatConnection { UNCONFIGURED, OFFLINE, CONNECTING, CONNECTED }

enum class MessageState { UNCONFIRMED, CONFIRMED, INCOMING }

fun canSend(access: ChatAccess, connection: ChatConnection, text: String) =
    access == ChatAccess.OPEN && connection == ChatConnection.CONNECTED && text.isNotBlank()
