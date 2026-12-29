package vn.lich.giadinhviet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class FamilyEvent(val id: String = UUID.randomUUID().toString(), val title: String, val date: String)

class EventStore(context: Context) {
    private val preferences = context.getSharedPreferences("family_events_v1", Context.MODE_PRIVATE)
    fun readAll(): List<FamilyEvent> = runCatching {
        val array = JSONArray(preferences.getString("events", "[]") ?: "[]")
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(FamilyEvent(item.getString("id"), item.getString("title"), item.getString("date")))
            }
        }
    }.getOrDefault(emptyList())

    fun add(event: FamilyEvent) {
        val array = JSONArray()
        (readAll() + event).forEach {
            array.put(JSONObject().put("id", it.id).put("title", it.title).put("date", it.date))
        }
        preferences.edit().putString("events", array.toString()).apply()
    }
}
