package ru.course.cityservices.domain

import org.junit.Assert.*
import org.junit.Test

class ChatTest {
    @Test
    fun chatOpenOnlyDuringExecution() {
        assertEquals(ChatAccess.CLOSED, RequestStatus.CREATED.chatAccess())
        assertEquals(ChatAccess.OPEN, RequestStatus.ACCEPTED.chatAccess())
        assertEquals(ChatAccess.OPEN, RequestStatus.IN_PROGRESS.chatAccess())
        assertEquals(ChatAccess.READ_ONLY, RequestStatus.DONE.chatAccess())
    }

    @Test
    fun onlyConnectedResidentsCanSendNonEmptyText() {
        for (access in ChatAccess.entries) {
            for (network in ChatConnection.entries) {
                assertFalse(canSend(access, network, "  "))
                assertEquals(
                    access == ChatAccess.OPEN && network == ChatConnection.CONNECTED,
                    canSend(access, network, "Подъезд 3")
                )
            }
        }
    }
}
