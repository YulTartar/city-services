package ru.course.cityservices.network

import org.junit.Assert.*
import org.junit.Test

class ChatProtocolTest {
    @Test
    fun messagesAndConfirmationsAreDistinct() {
        val fields = """"userId":1,"requestId":42,"messageId":"abc""""
        val ack = ChatProtocol.parse("""{"type":"ack",$fields}""")
        val incoming = ChatProtocol.parse("""{"type":"message",$fields,"text":"Жду","createdAt":10}""")
        assertEquals(ChatEvent(1, 42, "abc", null, null), ack)
        assertEquals(ChatEvent(1, 42, "abc", "Жду", 10), incoming)
    }

    @Test
    fun invalidEventsAreIgnored() {
        for (frame in listOf("bad", "[]", "{}", """{"type":"ack"}""", ChatProtocol.outgoing(1, "a", "Тест"))) {
            assertNull(ChatProtocol.parse(frame))
        }
    }
}
