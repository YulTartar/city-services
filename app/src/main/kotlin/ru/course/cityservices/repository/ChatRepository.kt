package ru.course.cityservices.repository

import java.util.UUID
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.*
import ru.course.cityservices.domain.*
import ru.course.cityservices.model.MessageItem
import ru.course.cityservices.network.ChatProtocol
import ru.course.cityservices.network.ChatTransport
import ru.course.cityservices.storage.*

class ChatRepository(
    private val session: StateFlow<SessionData?>,
    private val requests: HistoryDao,
    private val messages: ChatDao,
    private val socket: ChatTransport
) {
    val connection = socket.connection

    fun history(userId: Long, key: String): Flow<List<MessageItem>> =
        messages.messages(userId, key).combine(session) { items, user ->
            if (user?.userId != userId) emptyList()
            else items.map { MessageItem(it.messageId, it.body, it.createdAt, it.state, it.unread) }
        }

    fun unread(userId: Long) = messages.unread(userId).combine(session) { counts, user ->
        if (user?.userId == userId) counts.associate { it.requestKey to it.total } else emptyMap()
    }

    suspend fun read(userId: Long, key: String) {
        if (session.value?.userId == userId) messages.read(userId, key)
    }

    suspend fun send(userId: Long, key: String, text: String): Boolean {
        val request = requests.find(userId, key) ?: return false
        val serverId = request.serverId ?: return false
        if (session.value?.userId != userId || request.syncState != SyncState.SYNCED) return false
        if (!canSend(request.status.chatAccess(), connection.value, text)) return false
        val id = UUID.randomUUID().toString()
        val message = ChatMessage(
            userId, key, id, text.trim(), Clock.System.now(), MessageState.UNCONFIRMED, false
        )
        messages.insert(message)
        if (session.value?.userId == userId && connection.value == ChatConnection.CONNECTED) {
            socket.send(userId, ChatProtocol.outgoing(serverId, id, message.body))
        }
        return true
    }

    suspend fun receive(payload: String, userId: Long) {
        val event = ChatProtocol.parse(payload) ?: return
        if (event.userId != userId) return
        val request = requests.byServerId(userId, event.requestId) ?: return
        if (request.status.chatAccess() == ChatAccess.CLOSED) return
        val key = request.clientRequestId
        if (event.text == null) {
            messages.confirm(userId, key, event.messageId)
        } else {
            messages.insert(
                ChatMessage(
                    userId, key, event.messageId, event.text,
                    Instant.fromEpochMilliseconds(requireNotNull(event.timestamp)),
                    MessageState.INCOMING, true
                )
            )
        }
    }
}
