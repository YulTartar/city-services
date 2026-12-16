package ru.course.cityservices.domain

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class OutcomeTest {
    @Test
    fun ioFailureIsTyped() = runTest {
        assertEquals(Outcome.Failure(Problem.Offline), attempt<Unit> { throw IOException() })
    }

    @Test(expected = CancellationException::class)
    fun cancellationEscapes() = runTest {
        attempt<Unit> { throw CancellationException() }
    }
}
