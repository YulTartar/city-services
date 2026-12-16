package ru.course.cityservices

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.createSavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import ru.course.cityservices.network.ChatCredentials
import ru.course.cityservices.network.ChatSocket
import ru.course.cityservices.repository.ChatRepository
import ru.course.cityservices.ui.ChatViewModel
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
    private lateinit var chat: ChatRepository
    private lateinit var sessions: SessionStore
    private lateinit var auth: AuthRepository
    private val credentials = MutableStateFlow<ChatCredentials?>(null)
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
        sessions = SessionStore(this)
        auth = AuthRepository(api, sessions, analytics)
        val socket = ChatSocket()
        chat = ChatRepository(auth.session, database.history(), database.chat(), socket)
        val foreground = MutableStateFlow(false)
        val online = MutableStateFlow(false)
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) { foreground.value = true }
            override fun onStop(owner: LifecycleOwner) { foreground.value = false }
        })

        scope.launch {
            combine(foreground, online, auth.session, credentials) { visible, connected, user, access ->
                access?.takeIf { it.userId == user?.userId } to (visible && connected)
            }.collectLatest { (access, connected) ->
                socket.listen(access, connected) { frame ->
                    val user = auth.session.value
                    if (user != null && access?.userId == user.userId) chat.receive(frame, user.userId)
                }
            }
        }
        val catalog = CatalogRepository(api, analytics)
        requests = RequestsRepository(auth.session, CitySync(api), database.history(), analytics) {
            network.getNetworkCapabilities(network.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }

        factory = viewModelFactory {
            initializer { LoginViewModel(auth) }
            initializer { ServicesViewModel(catalog) }
            initializer { ChatViewModel(requireNotNull(auth.session.value).userId, chat) }
            initializer {
                RequestsViewModel(requireNotNull(auth.session.value).userId, requests, createSavedStateHandle())
            }
        }

        scope.launch {
            auth.session.collectLatest { user ->
                if (user == null || credentials.value?.userId != user.userId) credentials.value = null
                if (user != null) requests.sync()
            }
        }
        network.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) { online.value = false }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                online.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onAvailable(network: Network) {
                scope.launch {
                    if (auth.session.value != null) requests.sync()
                }
            }
        })
    }

    fun configureChat(endpoint: String, token: String) {
        val userId = requireNotNull(auth.session.value).userId
        credentials.value = ChatCredentials(userId, endpoint, token)
    }

    suspend fun onChatPush(payload: String) {
        val user = sessions.load() ?: return
        chat.receive(payload, user.userId)
    }

    suspend fun onPush(request: RequestDto) = requests.onPush(request)
}
