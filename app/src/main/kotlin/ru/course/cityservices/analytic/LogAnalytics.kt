package ru.course.cityservices.analytic

import android.util.Log

class LogAnalytics : AnalyticsTracker {
    override fun track(event: String, params: Map<String, String>) {
        Log.d("CityAnalytics", "$event $params")
    }
}
