package ru.course.cityservices.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.course.cityservices.domain.Problem
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.ui.RequestsViewModel
import ru.course.cityservices.ui.message

@Composable
fun ServiceDetailScreen(
    service: ServiceResponse,
    viewModel: RequestsViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    var comment by rememberSaveable(service.id) { mutableStateOf("") }
    var address by rememberSaveable(service.id) { mutableStateOf("") }
    val sending = viewModel.sending
    val invalid = viewModel.formError is Problem.Invalid
    val commentError = if (invalid) viewModel.commentError(comment) else null
    val addressError = if (invalid) viewModel.addressError(address) else null
    val error = viewModel.formError?.takeUnless { invalid }?.message()
    LaunchedEffect(viewModel.submitted) {
        if (viewModel.submitted) {
            viewModel.clearForm()
            onCreated()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(all = 20.dp)
    ) {
        Text(
            text = service.title,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = service.category,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(text = service.description)
        Spacer(modifier = Modifier.height(height = 20.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = comment,
            enabled = !sending,
            isError = commentError != null,
            supportingText = commentError?.let { message -> { Text(message) } },
            onValueChange = { value -> comment = value },
            label = {
                Text(text = "Комментарий")
            },
            minLines = 3
        )
        Spacer(modifier = Modifier.height(height = 12.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = address,
            enabled = !sending,
            isError = addressError != null,
            supportingText = addressError?.let { message -> { Text(message) } },
            onValueChange = { value -> address = value },
            label = {
                Text(text = "Адрес (улица, дом)")
            },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 12.dp))

        error?.let { text ->
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(height = 12.dp))
        }

        Row {
            OutlinedButton(
                onClick = onBack,
                enabled = !sending
            ) {
                Text(text = "Назад")
            }
            Spacer(modifier = Modifier.width(width = 8.dp))
            Button(
                onClick = { viewModel.submit(service.id, comment, address) },
                enabled = !sending
            ) {
                Text(text = if (sending) "Отправка…" else "Создать заявку")
            }
        }
    }
}
