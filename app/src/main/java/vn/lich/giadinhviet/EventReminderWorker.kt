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
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * Opt-in local reminders. A daily WorkManager task checks family events whose
 * reminder milestones fall on today and, when enabled, the lunar days Rằm and
 * mùng Một. Each event occurrence, milestone or lunar day has its own key, so
 * reopening or restarting the app never posts the same reminder twice.
 *
 * Reminders are only posted once the chosen time of day (07:00 by default) has
 * passed; a run that wakes up earlier defers itself to that time, and the app
 * checks again whenever it is opened so a missed morning is caught up.
 */
object EventReminderScheduler {
    const val CHANNEL_ID = "family_event_reminders"
    private const val PERIODIC_WORK = "family_event_reminder_periodic"
    private const val IMMEDIATE_WORK = "family_event_reminder_now"
    private const val DUE_WORK = "family_event_reminder_due"
    private const val PREFS = "reminder_settings_v1"
    private const val KEY_ENABLED = "reminders_enabled"
    private const val KEY_LUNAR_ENABLED = "lunar_reminders_enabled"

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun isLunarDaysEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LUNAR_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        syncWork(context)
    }

    fun setLunarDaysEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LUNAR_ENABLED, enabled).apply()
        syncWork(context)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Checks reminders right now, for example when the app comes back to the foreground. */
    fun checkNow(context: Context) {
        if (!isEnabled(context) && !isLunarDaysEnabled(context)) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<EventReminderWorker>().build()
        )
    }

    /** Re-applies the schedule after the chosen time of day changed. */
    fun reschedule(context: Context) {
        if (!isEnabled(context) && !isLunarDaysEnabled(context)) return
        WorkManager.getInstance(context).cancelUniqueWork(DUE_WORK)
        checkNow(context)
    }

    /** Comes back once today's chosen reminder time has passed. */
    internal fun deferUntilDue(context: Context, delayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<EventReminderWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DUE_WORK, ExistingWorkPolicy.REPLACE, request
        )
    }

    /** The daily worker runs while either kind of reminder is switched on. */
    private fun syncWork(context: Context) {
        val workManager = WorkManager.getInstance(context)
        if (isEnabled(context) || isLunarDaysEnabled(context)) {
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
            workManager.cancelUniqueWork(DUE_WORK)
        }
    }
}

private const val LUNAR_REMINDER_NOTIFICATION_ID = 7411
private const val LUNAR_REMINDER_REQUEST_CODE = 7412

class EventReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val context = applicationContext
        val eventsEnabled = EventReminderScheduler.isEnabled(context)
        val lunarEnabled = EventReminderScheduler.isLunarDaysEnabled(context)
        if (!eventsEnabled && !lunarEnabled) return Result.success()

        val now = LocalDateTime.now()
        val timeStore = ReminderTimeStore(context)
        val hour = timeStore.hour()
        val minute = timeStore.minute()
        if (!ReminderTimeRules.isDue(now, hour, minute)) {
            // Too early for today's reminders: come back once the chosen time has passed.
            EventReminderScheduler.deferUntilDue(
                context, ReminderTimeRules.millisUntilDue(now, hour, minute)
            )
            return Result.success()
        }

        ensureChannel(context)

        val today = now.toLocalDate()
        val state = context.getSharedPreferences("reminder_state_v1", Context.MODE_PRIVATE)
        val editor = state.edit()
        val notifiedKeys = state.all.keys

        if (eventsEnabled) {
            val events = EventStore(context).readAll()
            val pending = ReminderPlanner.pendingTriggers(today, events, notifiedKeys)
            pending.forEach { trigger ->
                if (notify(context, trigger.event, trigger.occurrence, trigger.daysBefore.toLong())) {
                    editor.putString(trigger.key, trigger.occurrence.toString())
                }
            }
        }

        if (lunarEnabled) {
            val lunarTrigger = LunarDayReminder.triggerFor(today, notifiedKeys)
            if (lunarTrigger != null && notifyLunarDay(context, lunarTrigger)) {
                editor.putString(lunarTrigger.key, lunarTrigger.date.toString())
            }
        }

        // Drop reminders of days that are already in the past.
        val todayText = today.toString()
        state.all.forEach { (key, value) ->
            if (value is String && value < todayText) editor.remove(key)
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
            ).apply { description = "Nhắc sinh nhật, ngày giỗ, ngày kỷ niệm và ngày Rằm, mùng Một." }
        )
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openApp(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notify(context: Context, event: FamilyEvent, occurrence: LocalDate, days: Long): Boolean {
        if (!canNotify(context)) return false
        val manager = NotificationManagerCompat.from(context)

        val title = when (days) {
            0L -> "Hôm nay: " + event.title
            1L -> "Ngày mai: " + event.title
            else -> "Còn " + days + " ngày: " + event.title
        }
        val detail = event.type.label + " · " + occurrence.dayOfMonth + "/" +
            occurrence.monthValue + "/" + occurrence.year
        val notification = NotificationCompat.Builder(context, EventReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, event.id.hashCode()))
            .build()
        return try {
            manager.notify(event.id.hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun notifyLunarDay(context: Context, trigger: LunarDayReminderTrigger): Boolean {
        if (!canNotify(context)) return false
        val notification = NotificationCompat.Builder(context, EventReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Hôm nay là " + trigger.label)
            .setContentText(
                "Âm lịch " + trigger.lunar.day + "/" + trigger.lunar.month + " · Tiết " + trigger.solarTerm
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, LUNAR_REMINDER_REQUEST_CODE))
            .build()
        return try {
            NotificationManagerCompat.from(context)
                .notify(LUNAR_REMINDER_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
