package ru.course.cityservices.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.course.cityservices.domain.Outcome
import ru.course.cityservices.domain.Problem
import ru.course.cityservices.repository.AuthRepository
import ru.course.cityservices.repository.CatalogRepository

fun Problem.message(): String = when (this) {
    Problem.Credentials -> "Неверное имя пользователя или пароль"
    Problem.Offline -> "Нет ответа от сервера. Повторите попытку позже."
    Problem.Storage -> "Не удалось прочитать или сохранить данные на устройстве"
    Problem.SignedOut -> "Войдите в приложение снова"
    is Problem.Invalid -> messages.joinToString("\n")
}

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    val session = auth.session
    var restoring by mutableStateOf(true)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<Problem?>(null)
        private set

    init {
        viewModelScope.launch {
            error = (auth.restore() as? Outcome.Failure)?.problem
            restoring = false
        }
    }

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            error = Problem.Invalid(listOf("Заполните имя пользователя и пароль"))
            return
        }
        execute { auth.login(username, password) }
    }

    fun logout() = execute { auth.logout() }

    private fun execute(action: suspend () -> Outcome<Unit>) {
        if (loading) return
        error = null
        loading = true
        viewModelScope.launch {
            try {
                error = (action() as? Outcome.Failure)?.problem
            } finally {
                loading = false
            }
        }
    }
}

class ServicesViewModel(private val catalog: CatalogRepository) : ViewModel() {
    val services = catalog.services
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<Problem?>(null)
        private set

    fun load() {
        if (loading) return
        loading = true
        error = null
        viewModelScope.launch {
            try {
                error = (catalog.load() as? Outcome.Failure)?.problem
            } finally {
                loading = false
            }
        }
    }

    fun opened(id: Long) = catalog.opened(id)
}
