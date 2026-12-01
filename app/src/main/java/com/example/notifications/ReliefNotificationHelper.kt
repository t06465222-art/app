package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.DonorPreferences
import com.example.util.ReliefNotificationEngine
import com.example.util.ReliefNotificationPayload

object ReliefNotificationHelper {

    const val EXTRA_TARGET_ROUTE = "quiet_relief_target_route"
    private const val JOB_ID_GENTLE_REMINDER = 4100

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val channels = listOf(
            NotificationChannel(
                ReliefNotificationEngine.CHANNEL_RECURRING_GOALS,
                context.getString(R.string.notif_channel_recurring_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_recurring_desc)
            },
            NotificationChannel(
                ReliefNotificationEngine.CHANNEL_CAMPAIGN_UPDATES,
                context.getString(R.string.notif_channel_campaigns_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_campaigns_desc)
            },
            NotificationChannel(
                ReliefNotificationEngine.CHANNEL_WORLD_DISPATCH,
                context.getString(R.string.notif_channel_world_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_world_desc)
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun postNotification(context: Context, payload: ReliefNotificationPayload): Boolean {
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, payload.targetRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            payload.notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, payload.channelId)
            .setSmallIcon(R.drawable.ic_notification_relief)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(payload.notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun syncPeriodicSchedule(context: Context, preferences: DonorPreferences) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        val anyTopicEnabled = preferences.recurringRemindersEnabled ||
            preferences.supportedCampaignUpdatesEnabled ||
            preferences.worldReliefUpdatesEnabled

        if (!preferences.notificationsEnabled || !anyTopicEnabled) {
            scheduler.cancel(JOB_ID_GENTLE_REMINDER)
            return
        }

        val intervalMs = preferences.reminderCadence.intervalMillis
            .coerceAtLeast(JobInfo.getMinPeriodMillis())

        val existing = scheduler.getPendingJob(JOB_ID_GENTLE_REMINDER)
        if (existing != null && existing.intervalMillis == intervalMs) {
            return
        }

        val component = ComponentName(context, ReliefReminderJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID_GENTLE_REMINDER, component)
            .setPeriodic(intervalMs)
            .setRequiresBatteryNotLow(true)
            .build()

        scheduler.schedule(jobInfo)
    }
}
