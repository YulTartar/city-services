package ru.course.cityservices.network

import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.domain.RequestStatus

class DemoServer(
    private val scope: CoroutineScope,
    seeds: List<RequestDto>,
    private val loseResponse: (Int) -> Boolean = { it % 5 == 0 }
) : SyncProtocol {
    private val lock = Mutex()
    private val history = mutableListOf<Pair<Instant, RequestDto>>()
    private val updates = MutableSharedFlow<RequestDto>(extraBufferCapacity = 32)
    override val events = updates.asSharedFlow()
    private var cursor = Instant.DISTANT_PAST
    private var submissions = 0

    init {
        seeds.forEach { append(it) }
        seeds.forEach { schedule(it) }
    }

    private fun append(row: RequestDto) {
        cursor = maxOf(Clock.System.now(), cursor + 1.nanoseconds)
        history += cursor to row
    }

    private fun schedule(initial: RequestDto) {
        scope.launch {
            var row = initial
            while (true) {
                val next = row.status.next() ?: break
                delay(15.seconds)
                row = row.copy(status = next)
                lock.withLock { append(row) }
                updates.emit(row)
            }
        }
    }

    override suspend fun sync(userId: Long, pendingCreates: List<RequestDto>, since: Instant): SyncResponse {
        delay(350)
        return lock.withLock {
            require(pendingCreates.all { it.userId == userId && it.status == RequestStatus.CREATED })
            var lost = false
            val ids = pendingCreates.map { it.clientRequestId }.toSet()
            for (request in pendingCreates) {
                if (history.none { (_, row) -> row.userId == userId && row.clientRequestId == request.clientRequestId }) {
                    append(request)
                    schedule(request)
                    if (loseResponse(++submissions)) lost = true
                }
            }
            if (lost) throw IOException("Потеря ответа")
            val changes = history.filter { (time, row) ->
                row.userId == userId && (time > since || row.clientRequestId in ids)
            }.map { it.second }
            SyncResponse(changes, cursor)
        }
    }
}
