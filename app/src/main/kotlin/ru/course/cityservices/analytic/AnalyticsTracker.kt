package ru.course.cityservices.analytic

interface AnalyticsTracker {
    fun track(event: String, params: Map<String, String> = emptyMap())
}
