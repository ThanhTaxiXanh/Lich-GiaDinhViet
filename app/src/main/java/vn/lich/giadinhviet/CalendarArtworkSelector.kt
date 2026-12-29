package vn.lich.giadinhviet

import java.time.LocalDate

/**
 * Selects artwork using the naming convention of the supplied design pack:
 * ngay_<month>_<day>.jpg for day-specific art and thang_<month>_<index>.jpg
 * for month-level fallback. All choices are deterministic.
 */
object CalendarArtworkSelector {
    fun select(date: LocalDate, availableFiles: List<String>): String? {
        val files = availableFiles
            .filter { it.endsWith(".jpg", true) || it.endsWith(".jpeg", true) ||
                it.endsWith(".png", true) || it.endsWith(".webp", true) }
            .distinct()
            .sorted()

        if (files.isEmpty()) return null

        val exactDayNames = listOf(
            "ngay_${date.monthValue}_${date.dayOfMonth}.jpg",
            "ngay_${date.monthValue}_${date.dayOfMonth}.jpeg",
            "ngay_${date.monthValue}_${date.dayOfMonth}.png",
            "ngay_${date.monthValue}_${date.dayOfMonth}.webp"
        )
        exactDayNames.firstNotNullOfOrNull { wanted ->
            files.firstOrNull { it.equals(wanted, ignoreCase = true) }
        }?.let { return it }

        val monthPrefix = "thang_${date.monthValue}_"
        val monthFiles = files.filter { it.startsWith(monthPrefix, ignoreCase = true) }
        if (monthFiles.isNotEmpty()) {
            return monthFiles[Math.floorMod(date.dayOfMonth - 1, monthFiles.size)]
        }

        val index = Math.floorMod(date.toEpochDay().toInt() * 31 + date.dayOfYear, files.size)
        return files[index]
    }
}
