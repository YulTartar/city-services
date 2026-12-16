package ru.course.cityservices.ui.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.ChatAccess
import ru.course.cityservices.domain.chatAccess
import ru.course.cityservices.model.RequestItem
import ru.course.cityservices.ui.RequestsViewModel
import ru.course.cityservices.ui.message
import ru.course.cityservices.ui.component.StatusBadge
import ru.course.cityservices.util.TimeFormat

@Composable
fun RequestsScreen(
    viewModel: RequestsViewModel,
    unread: Map<String, Int>,
    onChat: (String) -> Unit,
    onBack: () -> Unit
) {
    val history by viewModel.history.collectAsState()
    val filter by viewModel.filter.collectAsState()
    var repeatId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    repeatId?.let { key ->
        AlertDialog(
            onDismissRequest = { repeatId = null },
            title = { Text("Повторить отправку?") },
            text = { Text("Сервер мог принять заявку. Проверьте историю, чтобы не отправить её дважды.") },
            confirmButton = {
                TextButton(onClick = { repeatId = null; viewModel.refresh(key) }, enabled = !viewModel.loading) {
                    Text("Отправить ещё раз")
                }
            },
            dismissButton = { TextButton(onClick = { repeatId = null }) { Text("Отмена") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(weight = 1f),
                text = "Мои заявки",
                style = MaterialTheme.typography.headlineSmall,
            )
            TextButton(onClick = { viewModel.refresh() }, enabled = !viewModel.loading) {
                Text("Обновить")
            }
            TextButton(onClick = onBack) {
                Text(text = "Назад")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        StatusFilterChips(
            options = listOf("Все") + RequestStatus.entries.map { entry -> entry.title },
            selected = filter?.title ?: "Все",
            onSelect = { newFilter -> viewModel.select(RequestStatus.fromTitle(newFilter)) }
        )
        Spacer(modifier = Modifier.height(height = 8.dp))

        val visible = remember(history.requests, filter) {
            history.requests.filter { filter == null || it.status == filter }
        }
        (history.error ?: viewModel.error)?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
        if (viewModel.loading && visible.isNotEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())

        when {
            viewModel.loading && visible.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            visible.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Заявок пока нет")
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.weight(weight = 1f)) {
                    items(items = visible, key = { it.id }) { request ->
                        RequestCard(
                            request, !viewModel.loading, { repeatId = request.id },
                            unread[request.id] ?: 0, { onChat(request.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(
    request: RequestItem,
    enabled: Boolean,
    onRetry: () -> Unit,
    unread: Int,
    onChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier.weight(weight = 1f),
                    text = "Заявка №${request.number}",
                    style = MaterialTheme.typography.titleSmall,
                )
                StatusBadge(request.status)
            }
            if (request.pending) Text("Ожидает отправки")
            if (request.unconfirmed) {
                Text("Отправка не подтверждена", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry, enabled = enabled) { Text("Повторить отправку") }
            }
            Spacer(modifier = Modifier.height(height = 4.dp))
            Text(
                text = request.comment,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Адрес: ${request.address}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = TimeFormat.relative(instant = request.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val access = request.status.chatAccess()
            if (access != ChatAccess.CLOSED && !request.pending && !request.unconfirmed) {
                val title = if (access == ChatAccess.READ_ONLY) "История переписки" else "Чат с исполнителем"
                TextButton(onClick = onChat) {
                    Text(if (unread > 0) "$title ($unread)" else title)
                }
            }
        }
    }
}

@Composable
private fun StatusFilterChips(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(state = rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = {
                    Text(text = option)
                }
            )
        }
    }
}
