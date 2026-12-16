package ru.course.cityservices.repository

import kotlin.time.Clock
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import ru.course.cityservices.domain.*
import ru.course.cityservices.network.ChatTransport
import ru.course.cityservices.storage.*

private class LocalMessages : ChatDao {
    val data = MutableStateFlow<List<ChatMessage>>(emptyList())
    override fun messages(user: Long, key: String) = data.map { rows ->
        rows.filter { it.userId == user && it.requestKey == key }
    }

    override fun unread(user: Long) = data.map { rows ->
        rows.filter { it.userId == user && it.unread }.groupingBy { it.requestKey }
            .eachCount().map { UnreadCount(it.key, it.value) }
    }

    override suspend fun insert(message: ChatMessage): Long {
        if (messages(message.userId, message.requestKey).first().any { it.messageId == message.messageId }) return -1
        data.value += message
        return data.value.size.toLong()
    }

    override suspend fun confirm(user: Long, key: String, id: String) {
        data.value = data.value.map {
            if (it.userId == user && it.requestKey == key && it.messageId == id && it.state == MessageState.UNCONFIRMED)
                it.copy(state = MessageState.CONFIRMED) else it
        }
    }

    override suspend fun read(user: Long, key: String) {
        data.value = data.value.map {
            if (it.userId == user && it.requestKey == key) it.copy(unread = false) else it
        }
    }
}

class ChatRepositoryTest {
    private val session = MutableStateFlow<SessionData?>(SessionData("RUT", 1, "Житель"))
    private val history = MemoryDao()
    private val messages = LocalMessages()
    private val socket = object : ChatTransport {
        override val connection = MutableStateFlow(ChatConnection.CONNECTED)
        val sent = mutableListOf<String>()
        override suspend fun send(userId: Long, payload: String): Boolean {
            sent += payload
            return true
        }
    }
    private val repo = ChatRepository(session, history, messages, socket)
    private val request = RequestEntity("abc", 1, 1, "Фонарь", "Дом 5", Clock.System.now(),
        RequestStatus.ACCEPTED, SyncState.SYNCED, 42)

    @Test
    fun onlyServerAckConfirmsTheOriginalMessage() = runTest {
        history.save(request)
        assertTrue(repo.send(1, "abc", "Дом 5"))
        val row = messages.data.value.single()
        assertTrue(socket.sent.single().contains(row.messageId))
        assertEquals(MessageState.UNCONFIRMED, row.state)
        val ack = """{"type":"ack","userId":1,"requestId":42,"messageId":"${row.messageId}"}"""
        repo.receive(ack, 2)
        assertEquals(MessageState.UNCONFIRMED, messages.data.value.single().state)
        repeat(2) { repo.receive(ack, 1) }
        assertEquals(MessageState.CONFIRMED, messages.data.value.single().state)
        assertEquals(1, socket.sent.size)
    }

    @Test
    fun pushAndSocketShareOneInbox() = runTest {
        history.save(request)
        val frame = """{"type":"message","userId":1,"requestId":42,"messageId":"m","text":"Принято","createdAt":1}"""
        repo.receive(frame, 2)
        repo.receive(frame.replace("42", "41"), 1)
        assertTrue(messages.data.value.isEmpty())
        repeat(2) { repo.receive(frame, 1) }
        assertEquals(mapOf("abc" to 1), repo.unread(1).first())
        repo.read(1, "abc")
        repo.receive(frame, 1)
        assertTrue(repo.unread(1).first().isEmpty())
        assertEquals(1, repo.history(1, "abc").first().size)
        session.value = null
        assertTrue(repo.history(1, "abc").first().isEmpty())
    }

    @Test
    fun noQueueForOfflineOrClosedChat() = runTest {
        history.save(request)
        socket.connection.value = ChatConnection.OFFLINE
        assertFalse(repo.send(1, "abc", "Текст"))
        socket.connection.value = ChatConnection.CONNECTED
        assertFalse(repo.send(2, "abc", "Текст"))
        history.save(request.copy(status = RequestStatus.DONE))
        assertFalse(repo.send(1, "abc", "Текст"))
        assertTrue(socket.sent.isEmpty())
        assertTrue(messages.data.value.isEmpty())
    }
}
