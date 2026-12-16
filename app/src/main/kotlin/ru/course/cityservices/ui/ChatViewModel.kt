package ru.course.cityservices.ui

import android.database.sqlite.SQLiteException
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.course.cityservices.repository.ChatRepository
import ru.course.cityservices.model.MessageItem

class ChatViewModel(
    private val userId: Long,
    private val repository: ChatRepository
) : ViewModel() {
    val connection = repository.connection
    val unread = repository.unread(userId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000, 0), emptyMap()
    )
    var sending by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun messages(key: String): Flow<List<MessageItem>> = repository.history(userId, key)

    fun read(key: String) {
        viewModelScope.launch { repository.read(userId, key) }
    }

    fun send(key: String, text: String, onSaved: () -> Unit) {
        if (sending) return
        sending = true
        error = null
        viewModelScope.launch {
            try {
                if (repository.send(userId, key, text)) onSaved()
                else error = "Сообщение не отправлено. Проверьте соединение и статус заявки."
            } catch (_: SQLiteException) {
                error = "Не удалось сохранить сообщение"
            } finally {
                sending = false
            }
        }
    }
}
