package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.HoneyDatabase
import com.example.data.local.ReminderEntity
import com.example.data.local.RepeatInterval
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_REMINDERS = "honey_reminders"
    const val CHANNEL_SUMMARIES = "honey_summaries"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableVibration(true)
            }
            val summaryChannel = NotificationChannel(
                CHANNEL_SUMMARIES,
                context.getString(R.string.notification_channel_summaries),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_summaries_desc)
            }
            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(summaryChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = buildPendingIntent(context, reminder)

        if (!reminder.isEnabled || reminder.isCompleted) {
            alarmManager.cancel(pending)
            return
        }

        val triggerAt = reminder.snoozedUntil ?: reminder.scheduledAt
        if (triggerAt <= System.currentTimeMillis()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Uses battery-safe inexact idle-allowed alarm respecting Android 12+ restrictions
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            // Gracefully ignore if device OEM blocks alarm scheduling
        }
    }

    fun cancelReminder(context: Context, reminder: ReminderEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, reminder))
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        channelId: String = CHANNEL_REMINDERS,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (!soundEnabled) builder.setSound(null)
        if (!vibrationEnabled) builder.setVibrate(longArrayOf(0L))

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notificationId, builder.build())
    }

    fun nextRepeatTime(currentMillis: Long, repeatInterval: String): Long? {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        return when (repeatInterval) {
            RepeatInterval.DAILY -> { cal.add(Calendar.DAY_OF_YEAR, 1); cal.timeInMillis }
            RepeatInterval.WEEKLY -> { cal.add(Calendar.DAY_OF_YEAR, 7); cal.timeInMillis }
            RepeatInterval.MONTHLY -> { cal.add(Calendar.MONTH, 1); cal.timeInMillis }
            else -> null
        }
    }

    private fun buildPendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_MESSAGE, reminder.message)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_ID) ?: return
        val fallbackTitle = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Honey Manager Reminder"
        val fallbackMsg = intent.getStringExtra(NotificationHelper.EXTRA_MESSAGE) ?: "Check your scheduled payment."

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = HoneyDatabase.getInstance(context)
                val settings = db.userSettingsDao().get()
                if (settings?.notificationsEnabled == false) return@launch

                val reminder = db.reminderDao().getById(reminderId)
                NotificationHelper.showNotification(
                    context = context,
                    notificationId = reminderId.hashCode(),
                    title = reminder?.title ?: fallbackTitle,
                    message = reminder?.message?.ifBlank { fallbackMsg } ?: fallbackMsg,
                    soundEnabled = settings?.soundEnabled ?: true,
                    vibrationEnabled = settings?.vibrationEnabled ?: true
                )

                if (reminder != null && reminder.isEnabled && !reminder.isCompleted) {
                    val nextTime = NotificationHelper.nextRepeatTime(reminder.scheduledAt, reminder.repeatInterval)
                    if (nextTime != null) {
                        val updated = reminder.copy(scheduledAt = nextTime, snoozedUntil = null)
                        db.reminderDao().upsert(updated)
                        NotificationHelper.scheduleReminder(context, updated)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = HoneyDatabase.getInstance(context)
                val settings = db.userSettingsDao().get()
                if (settings?.notificationsEnabled == false) return@launch
                db.reminderDao().getAll()
                    .filter { it.isEnabled && !it.isCompleted }
                    .forEach { NotificationHelper.scheduleReminder(context, it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
