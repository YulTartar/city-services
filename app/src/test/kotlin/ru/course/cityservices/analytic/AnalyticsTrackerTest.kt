package ru.course.cityservices.analytic

import org.junit.Test

class AnalyticsTrackerTest {

    @Test
    fun `событие успешно записывается`() {
        val tracker = AnalyticsTracker()

        tracker.track(event = "test_event")
    }
}
