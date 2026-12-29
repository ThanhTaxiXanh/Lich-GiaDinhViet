package vn.lich.giadinhviet

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Result of reading a backup file; a failure never touches existing data. */
sealed class BackupParseResult {
    data class Success(val events: List<FamilyEvent>) : BackupParseResult()
    data class Failure(val message: String) : BackupParseResult()
}

/**
 * Reads and writes the family-event backup file. The file is plain JSON so a
 * family can keep it in their own storage; it stays on the device and is never
 * uploaded by the app.
 */
object EventBackup {
    const val MIME_TYPE = "application/json"
    const val FORMAT = "lich-gia-dinh-viet/events"
    const val VERSION = 1

    fun suggestedFileName(today: LocalDate): String =
        "lich-gia-dinh-viet-su-kien-" + today + ".json"

    fun exportJson(events: List<FamilyEvent>, exportedOn: LocalDate): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedOn", exportedOn.toString())
        root.put("events", JSONArray(EventCodec.encode(events)))
        return root.toString(2)
    }

    fun parse(json: String): BackupParseResult {
        val root = runCatching { JSONObject(json) }.getOrNull()
            ?: return BackupParseResult.Failure("Tệp không đọc được: nội dung không phải JSON hợp lệ.")
        if (root.optString("format") != FORMAT) {
            return BackupParseResult.Failure("Tệp không phải bản sao lưu sự kiện của Lịch Gia Đình Việt.")
        }
        val version = root.optInt("version", 0)
        if (version != VERSION) {
            return BackupParseResult.Failure("Phiên bản bản sao lưu ($version) chưa được hỗ trợ.")
        }
        val array = root.optJSONArray("events")
            ?: return BackupParseResult.Failure("Tệp thiếu phần danh sách sự kiện.")
        val events = EventCodec.decode(array.toString())
        if (events.size != array.length()) {
            return BackupParseResult.Failure("Có sự kiện trong tệp thiếu tên hoặc ngày, không đọc được.")
        }
        return BackupParseResult.Success(events)
    }
}
