package com.patel.letmeknow.presentation.reminderlist.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.domain.model.ReminderStatus
import com.patel.letmeknow.presentation.theme.StatusActive
import com.patel.letmeknow.presentation.theme.StatusExpired
import com.patel.letmeknow.presentation.theme.StatusPending
import com.patel.letmeknow.presentation.theme.StatusTriggered
import com.patel.letmeknow.util.DateTimeUtil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderCard(
    reminder: Reminder,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isNeverActivatedExpiry = reminder.status == ReminderStatus.EXPIRED
        && reminder.activatedAt == null
        && reminder.scheduledDateTime != null
    val statusLabel = if (isNeverActivatedExpiry) "PENDING" else reminder.status.name
    val statusColor = if (isNeverActivatedExpiry) {
        StatusPending
    } else {
        when (reminder.status) {
            ReminderStatus.PENDING -> StatusPending
            ReminderStatus.ACTIVE -> StatusActive
            ReminderStatus.TRIGGERED -> StatusTriggered
            ReminderStatus.EXPIRED -> StatusExpired
        }
    }

    Card(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Status chip + Language
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(statusLabel, style = MaterialTheme.typography.labelSmall) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = statusColor.copy(alpha = 0.2f),
                        labelColor = statusColor
                    )
                )
                AssistChip(
                    onClick = {},
                    label = { Text(reminder.language.displayName, style = MaterialTheme.typography.labelSmall) }
                )
                AssistChip(
                    onClick = {},
                    label = { Text("${reminder.radiusMeters.toInt()}m", style = MaterialTheme.typography.labelSmall) }
                )
                reminder.lastError?.let { error ->
                    AssistChip(
                        onClick = {},
                        label = { Text(error, style = MaterialTheme.typography.labelSmall) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = StatusExpired.copy(alpha = 0.2f),
                            labelColor = StatusExpired
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Message
            Text(
                text = reminder.message,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Location + Schedule info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${String.format("%.4f", reminder.latitude)}, ${String.format("%.4f", reminder.longitude)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                reminder.scheduledDateTime?.let {
                    Text(
                        text = DateTimeUtil.formatDateTime(it),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Remove button for non-scheduled reminders
            if (reminder.scheduledDateTime == null && onRemove != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Remove")
                    }
                }
            }
        }
    }
}
