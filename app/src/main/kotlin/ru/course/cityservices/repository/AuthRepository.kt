package ru.course.cityservices.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.Outcome
import ru.course.cityservices.domain.Problem
import ru.course.cityservices.domain.attempt
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.SessionData
import ru.course.cityservices.storage.SessionStore

class AuthRepository(
    private val api: CityApi,
    private val store: SessionStore,
    private val analytics: AnalyticsTracker
) {
    private val current = MutableStateFlow<SessionData?>(null)
    val session = current.asStateFlow()

    suspend fun restore() = attempt(Problem.Storage) {
        current.value = store.load()
    }

    suspend fun login(username: String, password: String): Outcome<Unit> {
        val response = when (val reply = attempt { api.login(username.trim(), password) }) {
            is Outcome.Success -> reply.value
            is Outcome.Failure -> return reply
        }
        if (!response.success) {
            analytics.track("login_failed")
            return Outcome.Failure(Problem.Credentials)
        }
        return attempt(Problem.Storage) {
            val user = SessionData(username.trim(), response.userId, response.displayName)
            store.save(user.username, user.userId, user.displayName)
            current.value = user
            analytics.track("login_success")
        }
    }

    suspend fun logout() = attempt(Problem.Storage) {
        store.clear()
        current.value = null
        analytics.track("logout")
    }
}
