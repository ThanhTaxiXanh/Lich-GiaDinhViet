package vn.lich.giadinhviet

import java.time.LocalDate

/**
 * Selects a stable illustration from the files actually bundled in assets/art.
 * The selector never assumes a particular artwork exists.
 */
object CalendarArtworkSelector {
    private val seasonalPrefixes = mapOf(
        1 to listOf("tet_", "spring_", "folk_", "winter_"),
        2 to listOf("tet_", "spring_", "folk_", "winter_"),
        3 to listOf("spring_", "folk_", "vn_"),
        4 to listOf("spring_", "festival_", "vn_"),
        5 to listOf("spring_", "summer_", "festival_", "vn_"),
        6 to listOf("summer_", "festival_", "plant_"),
        7 to listOf("summer_", "festival_", "plant_"),
        8 to listOf("summer_", "festival_", "plant_"),
        9 to listOf("autumn_", "festival_", "vn_", "folk_"),
        10 to listOf("autumn_", "festival_", "vn_", "folk_"),
        11 to listOf("autumn_", "vn_", "folk_", "worship_"),
        12 to listOf("winter_", "tet_", "worship_", "folk_")
    )

    fun select(date: LocalDate, availableFiles: List<String>): String? {
        val files = availableFiles
            .filter { it.endsWith(".jpg", ignoreCase = true) || it.endsWith(".jpeg", ignoreCase = true) ||
                it.endsWith(".png", ignoreCase = true) || it.endsWith(".webp", ignoreCase = true) }
            .distinct()
            .sorted()
        if (files.isEmpty()) return null

        val prefixes = seasonalPrefixes[date.monthValue].orEmpty()
        val seasonal = prefixes.flatMap { prefix -> files.filter { it.startsWith(prefix, ignoreCase = true) } }
            .distinct()
        val candidates = seasonal.ifEmpty { files }
        val index = Math.floorMod(date.toEpochDay().toInt() * 31 + date.dayOfYear, candidates.size)
        return candidates[index]
    }
}
