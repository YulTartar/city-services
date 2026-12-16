package ru.course.cityservices

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ru.course.cityservices.analytic.LogAnalytics
import ru.course.cityservices.network.CitySync
import ru.course.cityservices.network.FakeApi
import ru.course.cityservices.network.RequestDto
import ru.course.cityservices.repository.AuthRepository
import ru.course.cityservices.repository.CatalogRepository
import ru.course.cityservices.repository.RequestsRepository
import ru.course.cityservices.storage.CityDatabase
import ru.course.cityservices.storage.ChatMigration
import ru.course.cityservices.storage.HistoryMigration
import ru.course.cityservices.storage.SessionStore
import ru.course.cityservices.ui.LoginViewModel
import ru.course.cityservices.ui.RequestsViewModel
import ru.course.cityservices.ui.ServicesViewModel

class CityApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var requests: RequestsRepository
    lateinit var factory: androidx.lifecycle.ViewModelProvider.Factory
        private set

    override fun onCreate() {
        super.onCreate()
        val api = FakeApi()
        val analytics = LogAnalytics()
        val database = Room.databaseBuilder(this, CityDatabase::class.java, "city-services.db")
            .addMigrations(HistoryMigration, ChatMigration)
            .build()
        val network = getSystemService(ConnectivityManager::class.java)
        val auth = AuthRepository(api, SessionStore(this), analytics)
        val catalog = CatalogRepository(api, analytics)
        requests = RequestsRepository(auth.session, CitySync(api), database.history(), analytics) {
            network.getNetworkCapabilities(network.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }

        factory = viewModelFactory {
            initializer { LoginViewModel(auth) }
            initializer { ServicesViewModel(catalog) }
            initializer {
                RequestsViewModel(requireNotNull(auth.session.value).userId, requests, createSavedStateHandle())
            }
        }

        scope.launch {
            auth.session.collectLatest { user ->
                if (user != null) requests.sync()
            }
        }
        network.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    if (auth.session.value != null) requests.sync()
                }
            }
        })
    }

    suspend fun onPush(request: RequestDto) = requests.onPush(request)
}
