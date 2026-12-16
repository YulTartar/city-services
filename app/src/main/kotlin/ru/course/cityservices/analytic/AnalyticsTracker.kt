package ru.course.cityservices.analytic

import android.util.Log

class AnalyticsTracker {

    private val buffer = mutableListOf<Pair<String, Long>>()

    fun track(event: String, params: Map<String, String> = emptyMap()) {
        Log.d(TAG, "$event $params")

        buffer += event to System.currentTimeMillis()
    }

    fun recentEvents(): List<Pair<String, Long>> = buffer.toList()

    private companion object {

        const val TAG = "CityAnalytics"
    }
}
