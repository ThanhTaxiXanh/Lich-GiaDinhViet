package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EventBackupTest {

    private val sampleEvents = listOf(
        FamilyEvent(
            id = "id-1",
            title = "Giỗ ông",
            date = "2026-12-28",
            type = EventType.DEATH_ANNIVERSARY,
            isLunar = true,
            repeatYearly = true,
            remindDays = listOf(7, 1, 0),
            note = "Cúng tại nhà thờ họ"
        ),
        FamilyEvent(
            id = "id-2",
            title = "Sinh nhật An",
            date = "2027-03-01",
            type = EventType.BIRTHDAY,
            repeatYearly = false
        )
    )

    @Test fun exportThenParseKeepsEveryEvent() {
        val json = EventBackup.exportJson(sampleEvents, LocalDate.of(2026, 12, 29))
        val parsed = EventBackup.parse(json)
        assertTrue(parsed is BackupParseResult.Success)
        assertEquals(sampleEvents, (parsed as BackupParseResult.Success).events)
    }

    @Test fun exportContainsFormatAndVersion() {
        val json = EventBackup.exportJson(sampleEvents, LocalDate.of(2026, 12, 29))
        assertTrue(json.contains("\"format\""))
        assertTrue(json.contains(EventBackup.FORMAT))
        assertTrue(json.contains("\"version\""))
        assertTrue(json.contains("2026-12-29"))
    }

    @Test fun emptyBookRoundTrips() {
        val json = EventBackup.exportJson(emptyList(), LocalDate.of(2026, 12, 29))
        val parsed = EventBackup.parse(json)
        assertTrue(parsed is BackupParseResult.Success)
        assertTrue((parsed as BackupParseResult.Success).events.isEmpty())
    }

    @Test fun invalidJsonIsRejectedWithAMessage() {
        val parsed = EventBackup.parse("đây không phải json")
        assertTrue(parsed is BackupParseResult.Failure)
        assertTrue((parsed as BackupParseResult.Failure).message.isNotBlank())
    }

    @Test fun foreignJsonFileIsRejected() {
        val parsed = EventBackup.parse("{\"format\":\"something/else\",\"version\":1,\"events\":[]}")
        assertTrue(parsed is BackupParseResult.Failure)
        assertTrue((parsed as BackupParseResult.Failure).message.contains("không phải bản sao lưu"))
    }

    @Test fun unsupportedVersionIsRejected() {
        val json = "{\"format\":\"${EventBackup.FORMAT}\",\"version\":99,\"events\":[]}"
        val parsed = EventBackup.parse(json)
        assertTrue(parsed is BackupParseResult.Failure)
    }

    @Test fun missingEventsSectionIsRejected() {
        val parsed = EventBackup.parse("{\"format\":\"${EventBackup.FORMAT}\",\"version\":1}")
        assertTrue(parsed is BackupParseResult.Failure)
    }

    @Test fun eventWithoutTitleMakesTheFileInvalid() {
        val json = "{\"format\":\"${EventBackup.FORMAT}\",\"version\":1,\"events\":[{\"id\":\"x\",\"date\":\"2026-01-01\"}]}"
        val parsed = EventBackup.parse(json)
        assertTrue(parsed is BackupParseResult.Failure)
        assertTrue((parsed as BackupParseResult.Failure).message.contains("thiếu tên hoặc ngày"))
    }

    @Test fun suggestedFileNameCarriesTheExportDate() {
        assertEquals(
            "lich-gia-dinh-viet-su-kien-2026-12-29.json",
            EventBackup.suggestedFileName(LocalDate.of(2026, 12, 29))
        )
    }
}
