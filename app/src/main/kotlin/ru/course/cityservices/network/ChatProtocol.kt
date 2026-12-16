package ru.course.cityservices.network

import kotlinx.serialization.json.*

data class ChatEvent(
    val userId: Long,
    val requestId: Long,
    val messageId: String,
    val text: String?,
    val timestamp: Long?
)

object ChatProtocol {
    fun outgoing(requestId: Long, messageId: String, text: String): String = buildJsonObject {
        put("type", "send")
        put("requestId", requestId)
        put("messageId", messageId)
        put("text", text)
    }.toString()

    fun parse(payload: String): ChatEvent? {
        val event = try {
            Json.parseToJsonElement(payload) as? JsonObject
        } catch (_: IllegalArgumentException) {
            null
        } ?: return null
        fun number(key: String) = (event[key] as? JsonPrimitive)?.longOrNull
        fun string(key: String) = (event[key] as? JsonPrimitive)
            ?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
        val user = number("userId") ?: return null
        val request = number("requestId") ?: return null
        val id = string("messageId") ?: return null
        return when (string("type")) {
            "ack" -> ChatEvent(user, request, id, null, null)
            "message" -> ChatEvent(user, request, id, string("text") ?: return null,
                number("createdAt") ?: return null)
            else -> null
        }
    }
}
