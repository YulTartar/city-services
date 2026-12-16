package ru.course.cityservices.network

import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class FakeApiTest {
    @Test
    fun fifthCreationTimesOutAfterFourSuccesses() = runTest {
        val api = FakeApi()
        repeat(4) {
            assertEquals("Создана", api.createRequest(1, 1, "Заявка номер $it", "Ленина, 12").status)
        }
        val before = FakeApi().getRequests(1).size
        try {
            api.createRequest(1, 1, "Пятая заявка", "Ленина, 12")
            fail("Ожидался тайм-аут")
        } catch (_: IOException) {
            assertEquals(before + 5, api.getRequests(1).size)
        }
    }

    @Test
    fun catalogAndLogin() = runTest {
        val api = FakeApi()
        assertEquals(8, api.getServices().size)
        assertTrue(api.login("RUT", "RUT").success)
        assertFalse(api.login("RUT", "invalid").success)
    }
}
