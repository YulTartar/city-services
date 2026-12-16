package ru.course.cityservices.network

import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import ru.course.cityservices.domain.RequestStatus

class FakeApiTest {
    @Test
    fun fifthCreationTimesOutOnce() = runTest {
        val api = FakeApi(backgroundScope)
        val rows = (1..5).map {
            RequestDto("key-$it", 1, 1, "Заявка номер $it", "Ленина, 12", Clock.System.now(), RequestStatus.CREATED)
        }
        var cursor = Instant.DISTANT_PAST
        for (row in rows.take(4)) {
            val reply = api.sync(1, listOf(row), cursor)
            assertTrue(row in reply.changes)
            cursor = reply.cursor
        }
        try {
            api.sync(1, listOf(rows.last()), cursor)
            fail("Ожидался тайм-аут")
        } catch (_: IOException) {
            assertEquals(listOf(rows.last()), api.sync(1, listOf(rows.last()), cursor).changes)
        }
    }

    @Test
    fun catalogAndLogin() = runTest {
        val api = FakeApi(backgroundScope)
        assertEquals(8, api.getServices().size)
        assertTrue(api.login("RUT", "RUT").success)
        assertFalse(api.login("RUT", "invalid").success)
    }
}
