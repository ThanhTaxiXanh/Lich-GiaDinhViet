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
    val remindDaysBefore: Int = 0,
    val note: String = ""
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

    /** The first occurrence on or after [from], or null when there is none. */
    fun nextOccurrence(event: FamilyEvent, from: LocalDate): LocalDate? {
        val anchor = event.solarDate ?: return null
        if (!event.repeatYearly) return if (!anchor.isBefore(from)) anchor else null

        val lunarDayMonth = lunarDayMonth(event)
        if (lunarDayMonth != null) {
            val (lunarDay, lunarMonth) = lunarDayMonth
            val startLunarYear = VietnameseLunarCalendar.fromSolar(from).year
            for (lunarYear in startLunarYear..startLunarYear + 2) {
                val candidate = VietnameseLunarCalendar.toSolar(lunarDay, lunarMonth, lunarYear)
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
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            return !lunar.isLeapMonth &&
                lunar.day == lunarDayMonth.first &&
                lunar.month == lunarDayMonth.second
        }
        return solarOccurrence(date.year, anchor.monthValue, anchor.dayOfMonth) == date
    }

    /** Whole days from [from] until the next occurrence, or null when there is none. */
    fun daysUntil(event: FamilyEvent, from: LocalDate): Long? =
        nextOccurrence(event, from)?.let { ChronoUnit.DAYS.between(from, it) }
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
                        remindDaysBefore = item.optInt("remindDaysBefore", 0).coerceIn(0, 30),
                        note = item.optString("note")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun encode(events: List<FamilyEvent>): String {
        val array = JSONArray()
        events.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("date", it.date)
                    .put("type", it.type.name)
                    .put("isLunar", it.isLunar)
                    .put("repeatYearly", it.repeatYearly)
                    .put("remindDaysBefore", it.remindDaysBefore)
                    .put("note", it.note)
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
