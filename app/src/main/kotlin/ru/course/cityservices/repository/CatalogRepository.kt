package ru.course.cityservices.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.attempt
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.network.CityApi

class CatalogRepository(
    private val api: CityApi,
    private val analytics: AnalyticsTracker
) {
    private val cache = MutableStateFlow<List<ServiceResponse>>(emptyList())
    val services = cache.asStateFlow()
    private val loading = Mutex()

    suspend fun load() = loading.withLock {
        attempt {
            if (cache.value.isEmpty()) {
                cache.value = api.getServices()
                analytics.track("catalog_loaded", mapOf("count" to cache.value.size.toString()))
            }
        }
    }

    fun opened(id: Long) = analytics.track("service_opened", mapOf("id" to id.toString()))
}
