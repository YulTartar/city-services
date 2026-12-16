package ru.course.cityservices.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import java.net.URI
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ru.course.cityservices.domain.ChatConnection

interface ChatTransport {
    val connection: StateFlow<ChatConnection>
    suspend fun send(userId: Long, payload: String): Boolean
}

class ChatCredentials(val userId: Long, val endpoint: String, val token: String) {
    init {
        val uri = URI(endpoint)
        require(uri.scheme == "wss" && uri.host != null && uri.userInfo == null)
        require(token.isNotBlank())
    }
}

class ChatSocket : ChatTransport {
    private val client by lazy {
        HttpClient(CIO) {
            followRedirects = false
            install(WebSockets) { pingIntervalMillis = 20_000 }
        }
    }
    private val state = MutableStateFlow(ChatConnection.UNCONFIGURED)
    override val connection = state.asStateFlow()
    private var active: Pair<Long, WebSocketSession>? = null

    suspend fun listen(
        credentials: ChatCredentials?,
        online: Boolean,
        receive: suspend (String) -> Unit
    ) {
        if (credentials == null || !online) {
            state.value = if (online) ChatConnection.UNCONFIGURED else ChatConnection.OFFLINE
            return
        }
        var pause = 1000L
        while (currentCoroutineContext().isActive) {
            state.value = ChatConnection.CONNECTING
            try {
                client.webSocket(
                    urlString = credentials.endpoint,
                    request = { bearerAuth(credentials.token) }
                ) {
                    pause = 1000L
                    active = credentials.userId to this
                    state.value = ChatConnection.CONNECTED
                    for (frame in incoming) {
                        if (frame is Frame.Text) receive(frame.readText())
                    }
                }
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
            } finally {
                active = null
                state.value = ChatConnection.OFFLINE
            }
            delay(pause)
            pause = (pause * 2).coerceAtMost(30_000L)
        }
    }

    override suspend fun send(userId: Long, payload: String): Boolean {
        val socket = active?.takeIf { it.first == userId }?.second ?: return false
        return try {
            socket.send(Frame.Text(payload))
            true
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            false
        }
    }
}
