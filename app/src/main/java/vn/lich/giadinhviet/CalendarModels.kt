package vn.lich.giadinhviet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class EventType(val label: String) {
    BIRTHDAY("Sinh nhật"),
    DEATH_ANNIVERSARY("Ngày giỗ"),
    WEDDING("Ngày cưới"),
    ANNIVERSARY("Ngày kỷ niệm"),
    FAMILY_DAY("Ngày lễ gia đình"),
    CUSTOM("Sự kiện khác");

    companion object {
        fun fromStored(value: String?): EventType =
            entries.firstOrNull { it.name == value } ?: CUSTOM

        fun fromLabel(label: String): EventType =
            entries.firstOrNull { it.label == label } ?: CUSTOM
    }
}

data class FamilyEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: String,
    val type: EventType = EventType.CUSTOM,
    val isLunar: Boolean = false,
    val repeatYearly: Boolean = true,
    /** Days before the occurrence at which a reminder is sent; 0 means on the day itself. */
    val remindDays: List<Int> = emptyList(),
    val note: String = "",
    /** Names of the pictures attached to the event, stored by [EventPhotoStore]. */
    val photos: List<String> = emptyList()
) {
    val solarDate: LocalDate? get() = runCatching { LocalDate.parse(date) }.getOrNull()
}

/**
 * Resolves when a family event occurs. Solar events recur on the same solar
 * day each year (29 February falls back to 28 February in other years).
 * Lunar events recur on the same lunar day and month of each lunar year, the
 * lunar date being recomputed for every year instead of being treated as a
 * fixed solar date.
 */
object EventRecurrence {

    /** Lunar day and month of a lunar-repeating event, taken from its anchor date. */
    fun lunarDayMonth(event: FamilyEvent): Pair<Int, Int>? {
        if (!event.isLunar) return null
        val anchor = event.solarDate ?: return null
        val lunar = VietnameseLunarCalendar.fromSolar(anchor)
        return lunar.day to lunar.month
    }

    private fun solarOccurrence(year: Int, month: Int, day: Int): LocalDate? = try {
        LocalDate.of(year, month, day)
    } catch (_: Exception) {
        if (month == 2 && day == 29) LocalDate.of(year, 2, 28) else null
    }

    /**
     * Solar date of a lunar day in a lunar year. A month of 29 days has no
     * 30th day, so a day-30 observance (typically a giỗ) falls on the month's
     * last day that year, as is customary when a lunar month is "thiếu".
     */
    private fun lunarOccurrence(lunarDay: Int, lunarMonth: Int, lunarYear: Int): LocalDate? {
        val exact = VietnameseLunarCalendar.toSolar(lunarDay, lunarMonth, lunarYear)
        if (exact != null) return exact
        if (lunarDay == 30) return VietnameseLunarCalendar.toSolar(29, lunarMonth, lunarYear)
        return null
    }

    /** The first occurrence on or after [from], or null when there is none. */
    fun nextOccurrence(event: FamilyEvent, from: LocalDate): LocalDate? {
        val anchor = event.solarDate ?: return null
        if (!event.repeatYearly) return if (!anchor.isBefore(from)) anchor else null

        val lunarDayMonth = lunarDayMonth(event)
        if (lunarDayMonth != null) {
            val (lunarDay, lunarMonth) = lunarDayMonth
            val startLunarYear = VietnameseLunarCalendar.fromSolar(from).year
            for (lunarYear in startLunarYear..startLunarYear + 2) {
                val candidate = lunarOccurrence(lunarDay, lunarMonth, lunarYear)
                    ?: continue
                if (!candidate.isBefore(from)) return candidate
            }
            return null
        }

        for (year in from.year..from.year + 2) {
            val candidate = solarOccurrence(year, anchor.monthValue, anchor.dayOfMonth) ?: continue
            if (!candidate.isBefore(from)) return candidate
        }
        return null
    }

    fun occursOn(event: FamilyEvent, date: LocalDate): Boolean {
        val anchor = event.solarDate ?: return false
        if (!event.repeatYearly) return anchor == date
        val lunarDayMonth = lunarDayMonth(event)
        if (lunarDayMonth != null) {
            val (lunarDay, lunarMonth) = lunarDayMonth
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            if (lunar.isLeapMonth || lunar.month != lunarMonth) return false
            if (lunar.day == lunarDay) return true
            // Day 30 of a short month is kept on its last day (the 29th).
            return lunarDay == 30 && lunar.day == 29 &&
                VietnameseLunarCalendar.toSolar(30, lunarMonth, lunar.year) == null
        }
        return solarOccurrence(date.year, anchor.monthValue, anchor.dayOfMonth) == date
    }

    /** Whole days from [from] until the next occurrence, or null when there is none. */
    fun daysUntil(event: FamilyEvent, from: LocalDate): Long? =
        nextOccurrence(event, from)?.let { ChronoUnit.DAYS.between(from, it) }
}

/** One reminder to send: an event occurrence and the milestone it reached today. */
data class ReminderTrigger(
    val event: FamilyEvent,
    val occurrence: LocalDate,
    val daysBefore: Int,
    val key: String
)

/**
 * Decides which reminder milestones fall on a given day. Every milestone of
 * every occurrence has its own key, so each (event, occurrence, milestone) is
 * notified once and never twice, while next year's occurrence reminds again.
 */
object ReminderPlanner {

    fun key(eventId: String, occurrence: LocalDate, daysBefore: Int): String =
        "notified_" + eventId + "_" + occurrence + "_" + daysBefore

    fun triggersFor(date: LocalDate, events: List<FamilyEvent>): List<ReminderTrigger> {
        val triggers = mutableListOf<ReminderTrigger>()
        events.forEach { event ->
            val milestones = event.remindDays.filter { it in 0..30 }.distinct()
            if (milestones.isEmpty()) return@forEach
            val occurrence = EventRecurrence.nextOccurrence(event, date) ?: return@forEach
            val daysLeft = ChronoUnit.DAYS.between(date, occurrence)
            milestones.forEach { offset ->
                if (daysLeft == offset.toLong()) {
                    triggers.add(ReminderTrigger(event, occurrence, offset, key(event.id, occurrence, offset)))
                }
            }
        }
        return triggers.sortedWith(compareBy({ it.occurrence }, { -it.daysBefore }, { it.event.title }))
    }

    fun pendingTriggers(
        date: LocalDate,
        events: List<FamilyEvent>,
        alreadyNotified: Set<String>
    ): List<ReminderTrigger> = triggersFor(date, events).filter { it.key !in alreadyNotified }
}

/** JSON serialisation of family events, tolerant of fields added after v0.1. */
object EventCodec {
    fun decode(json: String): List<FamilyEvent> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").ifBlank { UUID.randomUUID().toString() }
                val title = item.optString("title")
                val date = item.optString("date")
                if (title.isBlank() || date.isBlank()) continue
                add(
                    FamilyEvent(
                        id = id,
                        title = title,
                        date = date,
                        type = EventType.fromStored(item.optString("type")),
                        isLunar = item.optBoolean("isLunar", false),
                        repeatYearly = item.optBoolean("repeatYearly", true),
                        remindDays = parseRemindDays(item),
                        note = item.optString("note"),
                        photos = parsePhotos(item)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    /**
     * Reads the reminder milestones. Files written before v0.3 store a single
     * "remindDaysBefore" number; those events keep reminding on that day.
     */
    private fun parseRemindDays(item: JSONObject): List<Int> {
        val array = item.optJSONArray("remindDays")
        if (array != null) {
            val days = mutableListOf<Int>()
            for (index in 0 until array.length()) {
                val value = array.optInt(index, -1)
                if (value in 0..30 && value !in days) days.add(value)
            }
            return days.sortedDescending()
        }
        val legacy = item.optInt("remindDaysBefore", 0).coerceIn(0, 30)
        return listOf(legacy)
    }

    private fun parsePhotos(item: JSONObject): List<String> {
        val array = item.optJSONArray("photos") ?: return emptyList()
        val names = mutableListOf<String>()
        for (index in 0 until array.length()) {
            val name = array.optString(index, "")
            if (EventPhotoRules.isValidName(name) && name !in names) names.add(name)
        }
        return names
    }

    fun encode(events: List<FamilyEvent>): String {
        val array = JSONArray()
        events.forEach {
            val remindArray = JSONArray()
            it.remindDays.forEach { day -> remindArray.put(day) }
            val photoArray = JSONArray()
            it.photos.forEach { name -> photoArray.put(name) }
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("date", it.date)
                    .put("type", it.type.name)
                    .put("isLunar", it.isLunar)
                    .put("repeatYearly", it.repeatYearly)
                    .put("remindDays", remindArray)
                    .put("note", it.note)
                    .put("photos", photoArray)
            )
        }
        return array.toString()
    }
}

/** Local-only storage of family events; nothing leaves the device. */
class EventStore(context: Context) {
    private val preferences = context.getSharedPreferences("family_events_v1", Context.MODE_PRIVATE)

    fun readAll(): List<FamilyEvent> = EventCodec.decode(preferences.getString("events", "[]") ?: "[]")

    fun saveAll(events: List<FamilyEvent>) {
        preferences.edit().putString("events", EventCodec.encode(events)).apply()
    }

    fun add(event: FamilyEvent) = saveAll(readAll() + event)

    fun update(event: FamilyEvent) = saveAll(readAll().map { if (it.id == event.id) event else it })

    fun delete(id: String) = saveAll(readAll().filterNot { it.id == id })
}
