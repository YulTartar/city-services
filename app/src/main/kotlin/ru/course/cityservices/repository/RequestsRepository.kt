package ru.course.cityservices.repository

import android.database.sqlite.SQLiteException
import java.util.UUID
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.*
import ru.course.cityservices.model.Notice
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.network.RequestDto
import ru.course.cityservices.network.SyncProtocol
import ru.course.cityservices.storage.*

data class History(
    val requests: List<RequestItem> = emptyList(),
    val notices: List<Notice> = emptyList(),
    val error: Problem? = null
)

class RequestsRepository(
    private val session: StateFlow<SessionData?>,
    private val api: SyncProtocol,
    private val dao: HistoryDao,
    private val analytics: AnalyticsTracker,
    private val online: () -> Boolean = { true }
) {
    private val lock = Mutex()

    fun history(userId: Long, scope: CoroutineScope): StateFlow<History> =
        combine(session, dao.forUser(userId), dao.notices(userId)) { user, rows, notices ->
            if (user?.userId != userId) History()
            else History(rows.map { it.toItem() }, notices.map { it.toItem() })
        }.catch { cause ->
            if (cause !is SQLiteException) throw cause
            emit(History(error = Problem.Storage))
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000, 0), History())

    suspend fun submit(serviceId: Long, comment: String, address: String): Outcome<Unit> {
        val user = session.value ?: return Outcome.Failure(Problem.SignedOut)
        val errors = RequestValidator.validate(comment.trim(), address.trim())
        if (errors.isNotEmpty()) return Outcome.Failure(Problem.Invalid(errors))
        val request = RequestEntity(
            UUID.randomUUID().toString(), user.userId, serviceId, comment.trim(), address.trim(),
            Clock.System.now(), RequestStatus.CREATED, SyncState.PENDING
        )
        return operation {
            dao.save(request)
            analytics.track("request_saved_locally")
        }
    }

    suspend fun markRead(id: String): Outcome<Unit> {
        val user = session.value ?: return Outcome.Failure(Problem.SignedOut)
        return operation { dao.markRead(user.userId, id) }
    }

    suspend fun retry(key: String): Outcome<Unit> = lock.withLock {
        val id = session.value?.userId ?: return Outcome.Failure(Problem.SignedOut)
        operation {
            val row = dao.find(id, key) ?: return@operation
            if (row.syncState == SyncState.UNCONFIRMED) {
                dao.save(row.copy(syncState = SyncState.PENDING))
            }
        }
    }

    suspend fun sync(): Outcome<Unit> = lock.withLock {
        val id = session.value?.userId ?: return Outcome.Failure(Problem.SignedOut)
        if (!online()) return Outcome.Failure(Problem.Offline)
        operation {
            for (row in dao.pending(id)) {
                if (session.value?.userId != id || !online()) return@operation
                dao.save(row.copy(syncState = SyncState.UNCONFIRMED))
                val response = api.send(row.toDto())
                if (response.userId == id && row.clientRequestId == response.clientRequestId) {
                    merge(response)
                }
            }
            if (session.value?.userId != id) return@operation
            val changes = api.changes(id)
            if (session.value?.userId == id) {
                changes.filter { it.userId == id }.forEach { merge(it) }
            }
        }
    }

    suspend fun onPush(row: RequestDto) = lock.withLock {
        operation {
            if (row.userId == session.value?.userId) merge(row)
        }
    }

    private suspend fun merge(row: RequestDto) {
        val old = dao.find(row.userId, row.clientRequestId)
            ?: row.serverId?.let { dao.byServerId(row.userId, it) }
        if (old == null) {
            dao.save(row.toEntity())
            return
        }
        if (row.status == old.status) {
            if (old.syncState != SyncState.SYNCED) {
                dao.save(old.copy(syncState = SyncState.SYNCED, serverId = row.serverId))
                analytics.track("request_created")
            }
            return
        }
        if (row.status !in StatusRules.allowedTransitions(old.status)) {
            analytics.track("unexpected_status", mapOf("status" to row.status.name))
            return
        }
        val notice = NoticeEntity(
            "${old.clientRequestId}-${row.status.name}", row.userId,
            "Заявка №${old.serverId ?: old.clientRequestId.take(8)}. ${old.status.title} → ${row.status.title}",
            Clock.System.now()
        )
        dao.applyChange(old.copy(status = row.status, syncState = SyncState.SYNCED, serverId = row.serverId ?: old.serverId), notice)
        analytics.track("request_status_changed")
    }

    private suspend fun operation(block: suspend () -> Unit) = attempt {
        try {
            block()
        } catch (failure: SQLiteException) {
            throw StorageException(failure)
        }
    }
}
