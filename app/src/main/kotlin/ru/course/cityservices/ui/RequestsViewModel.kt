package ru.course.cityservices.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.course.cityservices.domain.Outcome
import ru.course.cityservices.domain.Problem
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.repository.RequestsRepository

class RequestsViewModel(
    userId: Long,
    private val repository: RequestsRepository,
    private val saved: SavedStateHandle
) : ViewModel() {
    val history = repository.history(userId, viewModelScope)
    val filter = saved.getStateFlow<RequestStatus?>("filter", null)
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<Problem?>(null)
        private set
    var sending by mutableStateOf(false)
        private set
    var submitted by mutableStateOf(false)
        private set
    var formError by mutableStateOf<Problem?>(null)
        private set

    fun select(status: RequestStatus?) {
        saved["filter"] = status
    }

    fun commentError(value: String) = RequestValidator.validateComment(value.trim())

    fun addressError(value: String) = RequestValidator.validateAddress(value.trim())

    fun clearForm() {
        submitted = false
        formError = null
    }

    fun submit(serviceId: Long, comment: String, address: String) {
        if (sending || submitted) return
        sending = true
        formError = null
        viewModelScope.launch {
            try {
                when (val result = repository.submit(serviceId, comment, address)) {
                    is Outcome.Success -> submitted = true
                    is Outcome.Failure -> formError = result.problem
                }
            } finally {
                sending = false
            }
        }
    }

    fun refresh(retryId: String? = null) {
        if (loading) return
        loading = true
        error = null
        viewModelScope.launch {
            try {
                if (retryId != null) {
                    val result = repository.retry(retryId)
                    if (result is Outcome.Failure) {
                        error = result.problem
                        return@launch
                    }
                }
                error = (repository.sync() as? Outcome.Failure)?.problem
            } finally {
                loading = false
            }
        }
    }

    fun read(id: String) {
        viewModelScope.launch {
            error = (repository.markRead(id) as? Outcome.Failure)?.problem
        }
    }
}
