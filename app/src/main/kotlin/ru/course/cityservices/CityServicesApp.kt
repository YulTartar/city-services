package ru.course.cityservices

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.ui.*
import ru.course.cityservices.ui.screen.*

@Composable
fun CityServicesApp(factory: ViewModelProvider.Factory) {
    val login: LoginViewModel = viewModel(factory = factory)
    val router: RouterViewModel = viewModel()
    val session by login.session.collectAsState()
    Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.Center) {
            val user = session
            when {
                login.restoring -> CircularProgressIndicator()
                user == null -> {
                    LaunchedEffect(Unit) {
                        if (login.session.value == null) router.reset()
                    }
                    LoginScreen(login)
                }
                else -> key(user.userId) {
                    val catalog: ServicesViewModel = viewModel(factory = factory)
                    val requests: RequestsViewModel = viewModel(key = "requests-${user.userId}", factory = factory)
                    val chat: ChatViewModel = viewModel(key = "chat-${user.userId}", factory = factory)
                    val routes by router.stack.collectAsState()
                    val services by catalog.services.collectAsState()
                    LaunchedEffect(Unit) { catalog.load() }
                    BackHandler(enabled = routes.size > 1) {
                        if (!requests.sending) router.back()
                    }
                    when (val screen = routes.last()) {
                        Screen.Catalog -> {
                            val history by requests.history.collectAsState()
                            ServicesScreen(
                                services, user.displayName, history.notices.count { !it.isRead },
                                catalog.loading, (login.error ?: catalog.error ?: history.error)?.message(),
                                catalog::load,
                                onOpen = {
                                    requests.clearForm()
                                    catalog.opened(it.id)
                                    router.open(Screen.Detail(it.id))
                                },
                                onRequests = { router.open(Screen.Requests) },
                                onNotifications = { router.open(Screen.Notifications) },
                                onLogout = {
                                    requests.select(null)
                                    requests.clearForm()
                                    login.logout()
                                }
                            )
                        }
                        is Screen.Detail -> {
                            val service = services.find { it.id == screen.serviceId }
                            when {
                                service != null -> ServiceDetailScreen(service, requests, router::back) {
                                    requests.select(null)
                                    router.open(Screen.Requests)
                                }
                                catalog.loading -> CircularProgressIndicator()
                                else -> Column {
                                    Text(catalog.error?.message() ?: "Услуга недоступна")
                                    Button(onClick = catalog::load) { Text("Повторить") }
                                    TextButton(onClick = router::back) { Text("Назад") }
                                }
                            }
                        }
                        Screen.Requests -> {
                            val unread by chat.unread.collectAsState()
                            RequestsScreen(requests, unread, { router.open(Screen.Chat(it)) }, router::back)
                        }
                        is Screen.Chat -> {
                            val history by requests.history.collectAsState()
                            val request = history.requests.find { it.id == screen.requestKey }
                            if (request != null) {
                                ChatScreen(request, chat, router::back)
                            } else {
                                TextButton(onClick = router::back) { Text("Вернуться к заявкам") }
                            }
                        }
                        Screen.Notifications -> {
                            val history by requests.history.collectAsState()
                            NotificationsScreen(history.notices, requests::read, router::back)
                        }
                    }
                }
            }
        }
    }
}
