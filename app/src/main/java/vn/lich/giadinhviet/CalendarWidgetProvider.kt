package vn.lich.giadinhviet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate

private const val WIDGET_PREFS = "widget_settings_v1"
private const val WIDGET_ENABLED_KEY = "widget_enabled"

/** On/off switch of the home-screen widget, kept in Settings. */
object CalendarWidgetSettings {
    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .getBoolean(WIDGET_ENABLED_KEY, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(WIDGET_ENABLED_KEY, enabled).apply()
        CalendarWidgetRenderer.updateAll(context)
    }
}

/** Lines shown by the widget, derived from the shared calendar engine. */
data class WidgetContent(
    val enabled: Boolean,
    val solarLine: String,
    val dayNumber: String,
    val lunarLine: String,
    val canChiLine: String,
    val eventLine: String
)

object CalendarWidgetTexts {
    fun build(date: LocalDate, events: List<FamilyEvent>, enabled: Boolean): WidgetContent {
        val solarLine = VietnameseWeekdays.full(date) + " · " +
            date.dayOfMonth + "/" + date.monthValue + "/" + date.year
        if (!enabled) {
            return WidgetContent(
                enabled = false,
                solarLine = solarLine,
                dayNumber = date.dayOfMonth.toString(),
                lunarLine = "Widget đang tắt",
                canChiLine = "Bật lại trong Cài đặt",
                eventLine = "Lịch - Gia Đình Việt"
            )
        }

        val data = CalendarDataProvider.build(date, events)
        val next = data.upcomingEvents.firstOrNull()
        val eventLine = when {
            next == null -> "Chưa có sự kiện gia đình."
            next.daysRemaining == 0L -> "Hôm nay: " + next.event.title
            else -> "Còn " + next.daysRemaining + " ngày: " + next.event.title
        }
        return WidgetContent(
            enabled = true,
            solarLine = solarLine,
            dayNumber = date.dayOfMonth.toString(),
            lunarLine = "Âm lịch " + data.lunar.day + "/" + data.lunar.month + " · " + data.lunar.canChiYear,
            canChiLine = "Ngày " + data.lunar.canChiDay,
            eventLine = eventLine
        )
    }
}

object CalendarWidgetRenderer {

    fun buildViews(context: Context): RemoteViews {
        val content = CalendarWidgetTexts.build(
            LocalDate.now(),
            EventStore(context).readAll(),
            CalendarWidgetSettings.isEnabled(context)
        )
        val views = RemoteViews(context.packageName, R.layout.widget_calendar)
        views.setTextViewText(R.id.widget_solar, content.solarLine)
        views.setTextViewText(R.id.widget_lunar, content.lunarLine)
        views.setTextViewText(R.id.widget_can_chi, content.canChiLine)
        views.setTextViewText(R.id.widget_day, content.dayNumber)
        views.setTextViewText(R.id.widget_event, content.eventLine)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp)
        return views
    }

    /** Redraws every placed widget with today's data. */
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, CalendarWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        val views = buildViews(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}

/**
 * Home-screen widget showing today's solar date, lunar date, Can Chi and the
 * nearest family event. Android refreshes it periodically through
 * `updatePeriodMillis`, and [CalendarWidgetRefreshReceiver] refreshes it on
 * date, time, time-zone and boot changes.
 */
class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = CalendarWidgetRenderer.buildViews(context)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }
}

/** Brings every widget to the new day without waiting for the periodic refresh. */
class CalendarWidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CalendarWidgetRenderer.updateAll(context)
    }
}
