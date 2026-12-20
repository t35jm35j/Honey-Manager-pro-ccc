package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderType
import com.example.data.local.RepeatInterval
import com.example.notifications.NotificationHelper
import com.example.ui.HoneyUiState
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils
import java.util.Calendar
import java.util.UUID

@Composable
fun RemindersScreen(
    state: HoneyUiState,
    onBack: () -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onToggleComplete: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity, Int) -> Unit,
    onDelete: (ReminderEntity) -> Unit
) {
    val context = LocalContext.current
    val accent = LocalHoneyAccent.current
    var showCreate by remember { mutableStateOf(false) }
    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("Reminders & Alerts", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = WarningAmber) {
                        Text("Notifications Permission Required", style = MaterialTheme.typography.titleSmall, color = WarningAmber)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Allow local notifications so loan due dates and daily summaries alert you offline.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Enable Notifications")
                        }
                    }
                }
            }

            if (state.reminders.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "No Reminders Scheduled",
                        subtitle = "Add loan due dates, installments, interest alerts, or daily/weekly summaries.",
                        actionText = "Add Reminder",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(items = state.reminders, key = { it.id }) { rem ->
                    val activeColor = if (rem.isCompleted) IncomeEmerald else WarningAmber
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = activeColor) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            GlassIconBadge(
                                if (rem.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                activeColor, size = 40.dp, iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "${rem.type.replace("_", " ")} • ${DateUtils.formatDateTime(rem.snoozedUntil ?: rem.scheduledAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                if (rem.repeatInterval != RepeatInterval.NONE) {
                                    Text("Repeats: ${rem.repeatInterval}", style = MaterialTheme.typography.bodySmall, color = accent.primaryAccent)
                                }
                            }
                            IconButton(onClick = { onToggleComplete(rem) }) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Mark complete", tint = if (rem.isCompleted) IncomeEmerald else TextSecondary)
                            }
                            IconButton(onClick = { onDelete(rem) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = ExpenseCoral)
                            }
                        }
                        if (!rem.isCompleted) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSnooze(rem, 60) }) {
                                    Icon(Icons.Rounded.Snooze, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Snooze 1h")
                                }
                                OutlinedButton(onClick = { onSnooze(rem, 1440) }) {
                                    Text("Tomorrow")
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            containerColor = accent.primaryAccent,
            contentColor = ObsidianVoid,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 28.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add reminder")
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(ReminderType.CUSTOM) }
        var repeat by remember { mutableStateOf(RepeatInterval.NONE) }
        var scheduledAt by remember { mutableLongStateOf(System.currentTimeMillis() + 3_600_000L) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message / Note") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ReminderType.CUSTOM, ReminderType.LOAN_DUE, ReminderType.INSTALLMENT,
                            ReminderType.INTEREST, ReminderType.EXPECTED_INCOME,
                            ReminderType.DAILY_SUMMARY, ReminderType.WEEKLY_SUMMARY
                        ).forEach { rt ->
                            FilterChip(selected = type == rt, onClick = { type = rt }, label = { Text(rt.replace("_", " ")) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(RepeatInterval.NONE, RepeatInterval.DAILY, RepeatInterval.WEEKLY, RepeatInterval.MONTHLY).forEach { ri ->
                            FilterChip(selected = repeat == ri, onClick = { repeat = ri }, label = { Text(ri) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledAt }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d); scheduledAt = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        }, modifier = Modifier.weight(1f)) { Text(DateUtils.formatShortDate(scheduledAt)) }
                        OutlinedButton(onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledAt }
                            TimePickerDialog(context, { _, h, min ->
                                cal.set(Calendar.HOUR_OF_DAY, h); cal.set(Calendar.MINUTE, min); scheduledAt = cal.timeInMillis
                            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                        }, modifier = Modifier.weight(1f)) { Text(DateUtils.formatTime(scheduledAt)) }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid),
                    onClick = {
                        if (title.isBlank()) return@Button
                        onSaveReminder(
                            ReminderEntity(
                                id = "rem_${UUID.randomUUID()}",
                                title = title.trim(),
                                message = message.trim(),
                                type = type,
                                scheduledAt = scheduledAt,
                                repeatInterval = repeat
                            )
                        )
                        showCreate = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}
