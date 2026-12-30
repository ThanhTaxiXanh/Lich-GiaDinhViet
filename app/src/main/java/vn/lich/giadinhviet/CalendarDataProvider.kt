package vn.lich.giadinhviet

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Two-line folk verse shown on the calendar card and the lock-screen image. */
data class CalendarQuote(val line1: String, val line2: String, val source: String)

/** A single upcoming family event and how far away it is. */
data class UpcomingEvent(val event: FamilyEvent, val date: LocalDate, val daysRemaining: Long)

/** Where the illustration of a day comes from. */
enum class ArtworkSource { BUNDLED, USER_FILE }

/** Everything both renderers (in-app calendar card and lock-screen image) display. */
data class CalendarDateData(
    val solar: LocalDate,
    val weekday: String,
    val weekdayShort: String,
    val lunar: LunarDate,
    val isHoangDao: Boolean,
    val solarTerm: String,
    val goodHours: List<String>,
    val daysToTet: Long,
    val quote: CalendarQuote,
    val eventsToday: List<FamilyEvent>,
    val upcomingEvents: List<UpcomingEvent>,
    val artwork: String?,
    val artworkSource: ArtworkSource = ArtworkSource.BUNDLED,
    val dayNote: String? = null
)

/**
 * Single source of truth for every calendar surface of the app.
 *
 * Artwork precedence: a picture chosen from the device for that day, then a
 * bundled artwork chosen for that day, then the deterministic default of
 * [CalendarArtworkSelector].
 */
object CalendarDataProvider {
    fun build(
        date: LocalDate,
        events: List<FamilyEvent>,
        availableArtwork: List<String> = emptyList(),
        customArtwork: String? = null,
        bundledArtworkOverride: String? = null,
        dayNote: String? = null
    ): CalendarDateData {
        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val eventsToday = events.filter { EventRecurrence.occursOn(it, date) }
        val upcoming = events
            .mapNotNull { event ->
                val occurrence = EventRecurrence.nextOccurrence(event, date) ?: return@mapNotNull null
                UpcomingEvent(event, occurrence, ChronoUnit.DAYS.between(date, occurrence))
            }
            .sortedWith(compareBy({ it.daysRemaining }, { it.event.title }))
            .take(3)
        val artwork: String?
        val artworkSource: ArtworkSource
        when {
            customArtwork != null -> {
                artwork = customArtwork
                artworkSource = ArtworkSource.USER_FILE
            }
            bundledArtworkOverride != null -> {
                artwork = bundledArtworkOverride
                artworkSource = ArtworkSource.BUNDLED
            }
            else -> {
                artwork = CalendarArtworkSelector.select(date, availableArtwork)
                artworkSource = ArtworkSource.BUNDLED
            }
        }
        return CalendarDateData(
            solar = date,
            weekday = VietnameseWeekdays.full(date),
            weekdayShort = VietnameseWeekdays.short(date),
            lunar = lunar,
            isHoangDao = VietnameseAlmanac.isHoangDaoDay(lunar.month, date),
            solarTerm = VietnameseAlmanac.solarTerm(date),
            goodHours = VietnameseAlmanac.goodHours(date),
            daysToTet = VietnameseAlmanac.daysToTet(date),
            quote = CalendarQuotes.forDate(date),
            eventsToday = eventsToday,
            upcomingEvents = upcoming,
            artwork = artwork,
            artworkSource = artworkSource,
            dayNote = dayNote
        )
    }
}

/** Vietnamese weekday names, independent of the device locale. */
object VietnameseWeekdays {
    private val full = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")
    private val short = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

    fun full(date: LocalDate): String = full[date.dayOfWeek.value - 1]
    fun short(date: LocalDate): String = short[date.dayOfWeek.value - 1]
}

/**
 * Public-domain Vietnamese folk verses (ca dao, tục ngữ), chosen
 * deterministically per month and day so the card stays stable during a day.
 */
object CalendarQuotes {
    private val byMonth: List<List<CalendarQuote>> = listOf(
        listOf(
            CalendarQuote("Mồng một Tết cha, mồng ba Tết thầy", "Cả năm sum họp, quây quần bên nhau.", "Tục ngữ Việt Nam"),
            CalendarQuote("Bánh chưng xanh, câu đối đỏ", "Cả nhà đoàn viên, ấm áp tình thân.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Mưa xuân phơi áo ngoài sân", "Nắng xuân sưởi ấm tấm lòng người xa.", "Ca dao Việt Nam"),
            CalendarQuote("Con người có cố, có ông", "Như cây có cội, như sông có nguồn.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Một cây làm chẳng nên non", "Ba cây chụm lại nên hòn núi cao.", "Ca dao Việt Nam"),
            CalendarQuote("Uống nước nhớ nguồn, ăn quả nhớ kẻ trồng cây.", "Giữ trọn nghĩa tình, ấy là nếp nhà.", "Tục ngữ Việt Nam")
        ),
        listOf(
            CalendarQuote("Mưa tháng ba hoa đất", "Mưa tháng tư hư đất.", "Tục ngữ Việt Nam"),
            CalendarQuote("Bầu ơi thương lấy bí cùng", "Tuy rằng khác giống nhưng chung một giàn.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Đêm tháng năm chưa nằm đã sáng", "Ngày tháng mười chưa cười đã tối.", "Ca dao Việt Nam"),
            CalendarQuote("Anh em như thể tay chân", "Rách lành đùm bọc, dở hay đỡ đần.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Nắng tháng sáu cho mùa lúa chín", "Mưa thuận gió hòa, nhà nhà an yên.", "Tục ngữ Việt Nam"),
            CalendarQuote("Lá lành đùm lá rách", "Tấm lòng thơm thảo gửi trao nhau.", "Tục ngữ Việt Nam")
        ),
        listOf(
            CalendarQuote("Tháng bảy mưa ngâu, thương nhớ người xưa", "Vu lan báo hiếu, nhang thơm kính dâng.", "Ca dao Việt Nam"),
            CalendarQuote("Công cha như núi Thái Sơn", "Nghĩa mẹ như nước trong nguồn chảy ra.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Trăng rằm tháng tám sáng ngời", "Phá cỗ trông trăng, vui tiếng trẻ thơ.", "Ca dao Việt Nam"),
            CalendarQuote("Ai ơi giữ chí cho bền", "Dù ai xoay hướng đổi nền mặc ai.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Mùa thu lành lạnh gió heo may", "Cơm mới đơm đầy, hương cốm thơm bay.", "Ca dao Việt Nam"),
            CalendarQuote("Tốt gỗ hơn tốt nước sơn", "Nét đẹp tình người bền mãi theo năm.", "Tục ngữ Việt Nam")
        ),
        listOf(
            CalendarQuote("Chim có tổ, người có tông", "Nhớ ngày giỗ chạp, nhớ ơn sinh thành.", "Tục ngữ Việt Nam"),
            CalendarQuote("Mùa thu gặt hái đầy sân", "Công sức một năm, hạt vàng trĩu bông.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Giấy rách phải giữ lấy lề", "Dù nghèo vẫn giữ nếp nhà truyền lâu.", "Tục ngữ Việt Nam"),
            CalendarQuote("Lá vàng còn ở trên cây", "Lá xanh rụng xuống, trời hay chăng hay.", "Ca dao Việt Nam")
        ),
        listOf(
            CalendarQuote("Tối lửa tắt đèn có nhau", "Một nhà sum họp, mùa đông ấm nồng.", "Tục ngữ Việt Nam"),
            CalendarQuote("Một miếng khi đói bằng một gói khi no", "Sẻ chia đùm bọc, ấy là tình người.", "Tục ngữ Việt Nam")
        )
    )

    fun forDate(date: LocalDate): CalendarQuote {
        val options = byMonth[(date.monthValue - 1).coerceIn(0, byMonth.size - 1)]
        return options[Math.floorMod(date.dayOfYear, options.size)]
    }
}
