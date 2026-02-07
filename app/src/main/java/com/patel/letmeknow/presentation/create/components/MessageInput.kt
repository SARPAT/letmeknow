package com.patel.letmeknow.presentation.create.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patel.letmeknow.util.Constants

@Composable
fun MessageInput(
    message: String,
    onMessageChange: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = message,
            onValueChange = onMessageChange,
            label = { Text("Reminder Message") },
            placeholder = { Text("What should I remind you?") },
            isError = error != null,
            supportingText = {
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "${message.length} / ${Constants.MAX_MESSAGE_LENGTH}",
            style = MaterialTheme.typography.labelSmall,
            color = if (message.length > Constants.MAX_MESSAGE_LENGTH * 0.9)
                MaterialTheme.colorScheme.error
            else
                MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 4.dp)
        )
    }
}
