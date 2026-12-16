package ru.course.cityservices.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import ru.course.cityservices.analytic.FakeAnalytics
import ru.course.cityservices.domain.*
import java.io.IOException
import ru.course.cityservices.network.*
import ru.course.cityservices.storage.*

private class Replies(var failOnce: Boolean = false) : SyncProtocol {
    override suspend fun changes(userId: Long) = emptyList<RequestDto>()
    override suspend fun send(row: RequestDto): RequestDto {
        if (failOnce) {
            failOnce = false
            throw IOException()
        }
        return row.copy(serverId = 42L)
    }
}

internal class MemoryDao : HistoryDao() {
    val rows = MutableStateFlow<List<RequestEntity>>(emptyList())
    val messages = MutableStateFlow<List<NoticeEntity>>(emptyList())
    override fun forUser(userId: Long) = rows
    override fun notices(userId: Long) = messages
    override suspend fun find(userId: Long, id: String) =
        rows.value.find { it.userId == userId && it.clientRequestId == id }

    override suspend fun byServerId(userId: Long, serverId: Long) =
        rows.value.find { it.userId == userId && it.serverId == serverId }

    override suspend fun pending(userId: Long) =
        rows.value.filter { it.userId == userId && it.syncState == SyncState.PENDING }

    override suspend fun save(row: RequestEntity) {
        rows.value = rows.value - listOfNotNull(find(row.userId, row.clientRequestId)).toSet() + row
    }

    override suspend fun addNotice(notice: NoticeEntity) {
        messages.value += notice
    }

    override suspend fun markRead(userId: Long, id: String) {
        messages.value = messages.value.map {
            if (it.userId == userId && it.id == id) it.copy(isRead = true) else it
        }
    }
}

class RequestsRepositoryTest {
    private val user = MutableStateFlow<SessionData?>(SessionData("RUT", 1, "RUT MIIT"))
    private val dao = MemoryDao()
    private val tracker = FakeAnalytics()

    @Test
    fun lostResponseRequiresExplicitRetry() = runTest {
        val repo = RequestsRepository(user, Replies(true), dao, tracker)
        val invalid = repo.submit(1, "", "") as Outcome.Failure
        assertEquals(2, (invalid.problem as Problem.Invalid).messages.size)
        assertTrue(dao.rows.value.isEmpty())
        repo.submit(1, "Лампа погасла", "Мира, 4")
        val key = dao.rows.value.single().clientRequestId
        assertEquals(Outcome.Failure(Problem.Offline), repo.sync())
        assertEquals(SyncState.UNCONFIRMED, dao.rows.value.single().syncState)
        repo.sync()
        assertEquals(SyncState.UNCONFIRMED, dao.rows.value.single().syncState)
        repo.retry(key)
        repo.sync()
        assertEquals(key, dao.rows.value.single().clientRequestId)
        assertEquals(SyncState.SYNCED, dao.rows.value.single().syncState)
    }

    @Test
    fun onlyValidChangesNotifyOnce() = runTest {
        val repo = RequestsRepository(user, Replies(), dao, tracker)
        repo.submit(1, "Лампа погасла", "Мира, 4")
        repo.sync()
        val first = dao.rows.value.single().toDto()
        repo.onPush(first.copy(userId = 2))
        repo.onPush(first.copy(status = RequestStatus.DONE))
        assertEquals(RequestStatus.CREATED, dao.rows.value.single().status)
        assertTrue(dao.messages.value.isEmpty())
        repeat(2) { repo.onPush(first.copy(status = RequestStatus.ACCEPTED)) }
        val message = dao.messages.value.single()
        repo.markRead(message.id)
        assertTrue(dao.messages.value.single().isRead)
        user.value = null
        assertEquals(Outcome.Failure(Problem.SignedOut), repo.sync())
        assertEquals(History(), repo.history(1, backgroundScope).first())
    }

    @Test
    fun offlineQueueAndRemoteConfirmationShareOneRow() = runTest {
        var online = false
        val repo = RequestsRepository(user, Replies(), dao, tracker) { online }
        repo.submit(1, "Не горит фонарь", "Мира, 4")
        assertEquals(Outcome.Failure(Problem.Offline), repo.sync())
        val first = dao.rows.value.single()
        assertEquals(SyncState.PENDING, first.syncState)
        online = true
        repo.sync()
        val confirmed = dao.rows.value.single()
        assertEquals(42L, confirmed.serverId)
        val update = confirmed.toDto().copy(clientRequestId = "42", status = RequestStatus.ACCEPTED)
        repo.onPush(update)
        repo.onPush(update)
        assertEquals(first.clientRequestId, dao.rows.value.single().clientRequestId)
        assertEquals(RequestStatus.ACCEPTED, dao.rows.value.single().status)
        assertEquals(1, dao.messages.value.size)
    }

    @Test
    fun anotherUserCannotRetryUnconfirmedRequest() = runTest {
        val repo = RequestsRepository(user, Replies(true), dao, tracker)
        repo.submit(1, "Не горит фонарь", "Мира, 4")
        repo.sync()
        val first = dao.rows.value.single()
        user.value = SessionData("Other", 2, "Other")
        repo.retry(first.clientRequestId)
        repo.sync()
        assertEquals(SyncState.UNCONFIRMED, dao.rows.value.single().syncState)
    }
}
