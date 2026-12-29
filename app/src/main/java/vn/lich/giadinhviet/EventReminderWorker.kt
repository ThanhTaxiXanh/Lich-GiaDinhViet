package vn.lich.giadinhviet

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * Opt-in family-event reminders. A daily WorkManager task checks the events
 * whose reminder window contains today and posts at most one notification per
 * event occurrence, so reopening or restarting the app never duplicates one.
 */
object EventReminderScheduler {
    const val CHANNEL_ID = "family_event_reminders"
    private const val PERIODIC_WORK = "family_event_reminder_periodic"
    private const val IMMEDIATE_WORK = "family_event_reminder_now"
    private const val PREFS = "reminder_settings_v1"
    private const val KEY_ENABLED = "reminders_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        val workManager = WorkManager.getInstance(context)
        if (enabled) {
            val periodic = PeriodicWorkRequestBuilder<EventReminderWorker>(24, TimeUnit.HOURS, 3, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build()
                )
                .build()
            workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
            workManager.enqueueUniqueWork(
                IMMEDIATE_WORK, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<EventReminderWorker>().build()
            )
        } else {
            workManager.cancelUniqueWork(PERIODIC_WORK)
            workManager.cancelUniqueWork(IMMEDIATE_WORK)
        }
    }
}

class EventReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val context = applicationContext
        if (!EventReminderScheduler.isEnabled(context)) return Result.success()
        ensureChannel(context)

        val today = LocalDate.now()
        val events = EventStore(context).readAll()
        val state = context.getSharedPreferences("reminder_state_v1", Context.MODE_PRIVATE)
        val editor = state.edit()

        events.forEach { event ->
            val occurrence = EventRecurrence.nextOccurrence(event, today) ?: return@forEach
            val days = ChronoUnit.DAYS.between(today, occurrence)
            val window = event.remindDaysBefore.coerceAtLeast(0).toLong()
            if (days < 0 || days > window) return@forEach
            val key = "notified_" + event.id
            if (state.getString(key, null) == occurrence.toString()) return@forEach
            if (notify(context, event, occurrence, days)) {
                editor.putString(key, occurrence.toString())
            }
        }
        editor.apply()
        return Result.success()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(EventReminderScheduler.CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                EventReminderScheduler.CHANNEL_ID,
                "Nhắc sự kiện gia đình",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Nhắc sinh nhật, ngày giỗ, ngày kỷ niệm trong gia đình." }
        )
    }

    private fun notify(context: Context, event: FamilyEvent, occurrence: LocalDate, days: Long): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false

        val title = when (days) {
            0L -> "Hôm nay: " + event.title
            1L -> "Ngày mai: " + event.title
            else -> "Còn " + days + " ngày: " + event.title
        }
        val detail = event.type.label + " · " + occurrence.dayOfMonth + "/" +
            occurrence.monthValue + "/" + occurrence.year
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, event.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, EventReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        return try {
            manager.notify(event.id.hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
