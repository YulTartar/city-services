package ru.course.cityservices.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface Screen : Serializable {
    data object Catalog : Screen
    data class Detail(val serviceId: Long) : Screen
    data object Requests : Screen
    data class Chat(val requestKey: String) : Screen
    data object Notifications : Screen
}

class RouterViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val routes = MutableStateFlow<List<Screen>>(
        saved.get<ArrayList<Screen>>("stack")?.takeIf { it.firstOrNull() == Screen.Catalog }
            ?: listOf(Screen.Catalog)
    )
    val stack = routes.asStateFlow()

    fun open(screen: Screen) = replace(
        when (screen) {
            is Screen.Chat -> listOf(Screen.Catalog, Screen.Requests, screen)
            Screen.Catalog -> listOf(Screen.Catalog)
            else -> listOf(Screen.Catalog, screen)
        }
    )

    fun back() {
        if (routes.value.size > 1) replace(routes.value.dropLast(1))
    }

    fun reset() = replace(listOf(Screen.Catalog))

    private fun replace(next: List<Screen>) {
        saved["stack"] = ArrayList(next)
        routes.value = next
    }
}
