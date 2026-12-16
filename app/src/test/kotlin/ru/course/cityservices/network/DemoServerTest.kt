package ru.course.cityservices.network

import java.io.IOException
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import ru.course.cityservices.domain.RequestStatus

class DemoServerTest {
    private val start = Instant.DISTANT_PAST
    private val row = RequestDto("a", 1, 1, "Не горит фонарь", "Мира, 4", start, RequestStatus.CREATED)

    @Test
    fun lostReplyDoesNotDuplicateRequest() = runTest {
        val api = DemoServer(backgroundScope, emptyList()) { true }
        try {
            api.sync(1, listOf(row), start)
            fail("Ожидалась потеря ответа")
        } catch (_: IOException) {
            assertEquals(listOf(row), api.sync(1, listOf(row), start).changes)
        }
        assertEquals(listOf(row), api.sync(1, emptyList(), start).changes)
        assertEquals(emptyList<RequestDto>(), api.sync(2, emptyList(), start).changes)
    }

    @Test
    fun missedEventsAreReturnedInOrder() = runTest {
        val api = DemoServer(backgroundScope, listOf(row))
        val cursor = api.sync(1, emptyList(), start).cursor
        testScheduler.advanceTimeBy(46000)
        val delta = api.sync(1, emptyList(), cursor)
        assertEquals(RequestStatus.entries.drop(1), delta.changes.map { it.status })
        assertEquals(emptyList<RequestDto>(), api.sync(1, emptyList(), delta.cursor).changes)
    }
}
