package ru.course.cityservices.ui

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Test

class RouterTest {
    @Test
    fun restoresServiceAndReturnsToCatalog() {
        val state = SavedStateHandle()
        RouterViewModel(state).open(Screen.Detail(8))
        val restored = RouterViewModel(state)
        assertEquals(Screen.Detail(8), restored.stack.value.last())
        restored.open(Screen.Requests)
        restored.back()
        restored.back()
        assertEquals(listOf(Screen.Catalog), restored.stack.value)
    }

    @Test
    fun chatReturnsToRequestHistory() {
        val saved = SavedStateHandle()
        RouterViewModel(saved).open(Screen.Chat("local-key"))
        val router = RouterViewModel(saved)
        assertEquals(Screen.Chat("local-key"), router.stack.value.last())
        router.back()
        assertEquals(Screen.Requests, router.stack.value.last())
    }
}
