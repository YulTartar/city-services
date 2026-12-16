package ru.course.cityservices.domain

import java.io.IOException
import kotlinx.coroutines.CancellationException

sealed interface Problem {
    data object Credentials : Problem
    data object Offline : Problem
    data object Storage : Problem
    data object SignedOut : Problem
    data class Invalid(val messages: List<String>) : Problem
}

sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val problem: Problem) : Outcome<Nothing>
}

internal suspend fun <T> attempt(
    ioError: Problem = Problem.Offline,
    block: suspend () -> T
): Outcome<T> = try {
    Outcome.Success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: IOException) {
    Outcome.Failure(ioError)
} catch (_: StorageException) {
    Outcome.Failure(Problem.Storage)
}

class StorageException(cause: Throwable) : Exception(cause)
