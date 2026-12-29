package vn.lich.giadinhviet

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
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
import java.util.concurrent.TimeUnit

private const val WALLPAPER_PREFS = "wallpaper_settings_v1"
private const val AUTO_UPDATE_KEY = "auto_update_enabled"
private const val PERIODIC_REFRESH = "calendar_wallpaper_periodic_refresh"
private const val IMMEDIATE_REFRESH = "calendar_wallpaper_immediate_refresh"

/**
 * Opt-in background refresh. WorkManager persists scheduled work across process death
 * and restores it after reboot. Date/time broadcasts request an additional one-time run.
 */
class CalendarWallpaperWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val enabled = applicationContext
            .getSharedPreferences(WALLPAPER_PREFS, Context.MODE_PRIVATE)
            .getBoolean(AUTO_UPDATE_KEY, false)
        if (!enabled) return Result.success()

        return try {
            val events = EventStore(applicationContext).readAll()
            val bitmap = WallpaperRenderer.render(applicationContext, LocalDate.now(), events)
            WallpaperManager.getInstance(applicationContext)
                .setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
            Result.success()
        } catch (_: SecurityException) {
            // Permission / OEM policy may prevent a background wallpaper update.
            Result.failure()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object CalendarRefreshScheduler {
    fun enable(context: Context) {
        val workManager = WorkManager.getInstance(context)
        val periodic = PeriodicWorkRequestBuilder<CalendarWallpaperWorker>(
            24, TimeUnit.HOURS,
            2, TimeUnit.HOURS
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()
        ).build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_REFRESH,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
        requestNow(context)
    }

    fun requestNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<CalendarWallpaperWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_REFRESH,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_REFRESH)
        WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_REFRESH)
    }
}

class CalendarRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val enabled = context
            .getSharedPreferences(WALLPAPER_PREFS, Context.MODE_PRIVATE)
            .getBoolean(AUTO_UPDATE_KEY, false)
        if (!enabled) return

        // WorkManager itself is reboot-persistent; rescheduling here also covers
        // date/time/time-zone changes that happen while the device is running.
        CalendarRefreshScheduler.enable(context)
    }
}
