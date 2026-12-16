package ru.course.cityservices.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Clock
import kotlinx.coroutines.delay
import ru.course.cityservices.domain.*
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.model.MessageItem
import ru.course.cityservices.ui.ChatViewModel
import ru.course.cityservices.ui.component.StatusBadge

@Composable
fun ChatScreen(request: RequestItem, chat: ChatViewModel, onBack: () -> Unit) {
    val access = request.status.chatAccess()
    val connection by chat.connection.collectAsState()
    val stream = remember(request.id, chat) { chat.messages(request.id) }
    val rows by stream.collectAsState(emptyList())
    val scroll = rememberLazyListState()
    var draft by rememberSaveable(request.id) { mutableStateOf("") }

    LaunchedEffect(rows) {
        if (rows.any { it.unread }) chat.read(request.id)
    }
    LaunchedEffect(rows.lastOrNull()?.messageId) {
        if (rows.isNotEmpty()) scroll.scrollToItem(rows.lastIndex)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Исполнитель", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onBack) { Text("Назад") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Заявка №${request.number}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            StatusBadge(request.status)
        }
        Spacer(Modifier.height(8.dp))
        Text(request.comment, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        if (rows.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Сообщений пока нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = scroll,
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rows, key = { it.messageId }) { row -> MessageBubble(row, connection) }
            }
        }
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))
        if (access != ChatAccess.OPEN) {
            Text("Заявка выполнена. Переписка доступна только для чтения.")
        } else {
            val hint = when (connection) {
                ChatConnection.UNCONFIGURED -> "Сервер чата не подключён"
                ChatConnection.OFFLINE -> "Нет соединения. История доступна на устройстве."
                ChatConnection.CONNECTING -> "Подключение к чату…"
                ChatConnection.CONNECTED -> chat.error
            }
            hint?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Сообщение") },
                    enabled = !chat.sending,
                    maxLines = 4
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { chat.send(request.id, draft) { draft = "" } },
                    enabled = !chat.sending && canSend(access, connection, draft)
                ) { Text("Отправить") }
            }
        }
    }
}

private val timestamp = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

@Composable
private fun MessageBubble(row: MessageItem, connection: ChatConnection) {
    val mine = row.state != MessageState.INCOMING
    val label = when (row.state) {
        MessageState.CONFIRMED -> "Отправлено"
        MessageState.INCOMING -> "Исполнитель"
        MessageState.UNCONFIRMED -> {
            val waiting by produceState(false, row.messageId, connection) {
                val remaining = 10000L - (Clock.System.now() - row.createdAt).inWholeMilliseconds
                if (remaining in 1..10000 && connection == ChatConnection.CONNECTED) {
                    value = true
                    delay(remaining)
                }
                value = false
            }
            if (waiting) "Ожидание подтверждения" else "Отправка не подтверждена"
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(Modifier.widthIn(max = 290.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(row.body)
                Spacer(Modifier.height(4.dp))
                val time = java.time.Instant.ofEpochMilli(row.createdAt.toEpochMilliseconds())
                Text("$label · ${timestamp.format(time.atZone(ZoneId.systemDefault()))}",
                    style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
