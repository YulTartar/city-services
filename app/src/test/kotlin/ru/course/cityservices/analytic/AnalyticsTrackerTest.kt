package ru.course.cityservices.analytic

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeAnalytics : AnalyticsTracker {
    val events = mutableListOf<Pair<String, Map<String, String>>>()

    override fun track(event: String, params: Map<String, String>) {
        events += event to params
    }
}

class AnalyticsTrackerTest {
    @Test
    fun recordsEventWithParameters() {
        val tracker = FakeAnalytics()
        tracker.track("service_opened", mapOf("id" to "4"))
        assertEquals("service_opened" to mapOf("id" to "4"), tracker.events.single())
    }
}
