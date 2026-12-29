package vn.lich.giadinhviet

/** A single prayer text together with its occasion and source notes. */
data class PrayerText(
    val id: String,
    val categoryId: String,
    val title: String,
    val summary: String,
    val occasion: String,
    val body: String,
    val sourceNote: String,
    val variantNote: String
)

data class PrayerCategory(
    val id: String,
    val title: String,
    val description: String
)

/**
 * Library of traditional Vietnamese prayers (văn khấn cổ truyền).
 *
 * The texts follow the wording handed down in folk practice and commonly
 * printed in almanac books. Nothing here is presented as an officially
 * sanctioned version: every entry carries a source note and a note about the
 * regional variants a family may want to follow instead.
 */
object PrayerLibrary {

    const val DISCLAIMER =
        "Văn khấn cổ truyền được lưu truyền trong dân gian; câu chữ khác nhau ít nhiều " +
            "theo vùng miền và dòng họ. Nội dung dưới đây đã biên tập theo các bản phổ biến, " +
            "bạn nên sửa tên, vai vế và địa chỉ cho đúng với gia đình mình."

    private const val SOURCE_COMMON =
        "Biên tập theo các bản văn khấn lưu truyền trong dân gian và sách văn khấn cổ truyền " +
            "phổ thông (Văn khấn cổ truyền Việt Nam – NXB Văn hóa Thông tin). " +
            "Không phải bản chính thức của cơ quan, tổ chức nào; phần câu chữ đã được rút gọn cho dễ đọc."

    val categories: List<PrayerCategory> = listOf(
        PrayerCategory("gia_tien", "Văn khấn gia tiên", "Cúng gia tiên hằng ngày hoặc mâm cơm dâng lên tổ tiên."),
        PrayerCategory("ram", "Văn khấn ngày rằm", "Lễ ngày rằm, tức 15 âm lịch hằng tháng."),
        PrayerCategory("mung_mot", "Văn khấn mùng Một", "Lễ ngày mùng Một âm lịch, mở đầu tháng mới."),
        PrayerCategory("ngay_gio", "Văn khấn ngày giỗ", "Lễ kỵ nhật, ngày giỗ của người thân trong gia tộc."),
        PrayerCategory("tet", "Văn khấn Tết", "Cúng tổ tiên trong dịp Tết Nguyên Đán."),
        PrayerCategory("giao_thua", "Văn khấn giao thừa", "Lễ trừ tịch đêm Giao thừa, khấn chư vị Tôn thần và gia tiên."),
        PrayerCategory("khai_truong", "Văn khấn khai trương", "Lễ mở cửa hàng, công ty, cơ sở làm ăn."),
        PrayerCategory("nhap_trach", "Văn khấn nhập trạch", "Lễ dọn về nhà mới, xin Thổ Địa và tổ tiên chứng giám.")
    )

    val prayers: List<PrayerText> = listOf(
        PrayerText(
            id = "gia_tien_ngay_thuong",
            categoryId = "gia_tien",
            title = "Văn khấn gia tiên ngày thường",
            summary = "Dùng cho mâm cơm hằng ngày hoặc ngày giỗ chưa đến, dâng lên tổ tiên và chư vị Tôn thần tại nhà.",
            occasion = "Thắp hương hằng ngày, mâm cơm cúng gia tiên hoặc ngày lễ nhỏ trong gia đình.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các bậc Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ... (họ của gia đình), và hương hồn ... (tên người mới mất, nếu có).

                Hôm nay là ngày ... tháng ... năm ..., con là ... (tên gia chủ), ngụ tại ... (địa chỉ), thành tâm sắm lễ: hương hoa, trà quả, cơm canh ..., thắp nén tâm hương dâng lên trước án.

                Cúi xin chư vị Tôn thần, các bậc Tổ tiên, chư vị Hương linh thương xót con cháu, chứng giám lòng thành, thụ hưởng lễ vật, phù hộ độ trì cho con cháu trong nhà mạnh khỏe, bình an, ngoài tai qua nạn khỏi, trong nhà thuận hòa, làm ăn hanh thông.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Bản này theo lối khấn gia tiên ngày thường ở miền Bắc, đã bỏ phần cúng tế dài dòng.",
            variantNote = "Miền Bắc thường xưng \"con\"; nhiều gia đình miền Trung và miền Nam xưng \"tín chủ con\" hoặc thêm tiếng \"lạy\" trước mỗi câu khấn. Tên húy, vai vế của các cụ cần sửa đúng theo gia tộc."
        ),
        PrayerText(
            id = "ram_15",
            categoryId = "ram",
            title = "Văn khấn ngày rằm",
            summary = "Lễ ngày rằm (15 âm lịch) tại nhà: cúng Phật, chư vị Tôn thần và gia tiên.",
            occasion = "Ngày 15 âm lịch hằng tháng; nếu rằm trùng ngày giỗ thì làm lễ giỗ trước.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các bậc Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ...

                Hôm nay là ngày rằm tháng ... năm ..., tín chủ con là ..., ngụ tại ..., thành tâm sắm lễ: hương hoa, trà quả, đèn nến, cơm canh ..., dâng lên trước án.

                Cúi xin chư Phật, chư vị Tôn thần và các bậc Tổ tiên thương xót, chứng giám lòng thành, thụ hưởng lễ vật, phù hộ độ trì cho gia đạo bình an, con cháu mạnh khỏe, thuận hòa trong nhà, hanh thông ngoài ngõ.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Phần lễ Phật và phần lễ gia tiên được gộp chung cho gia đình có bàn thờ chung.",
            variantNote = "Có nơi chỉ dâng hương hoa quả, có nơi làm cỗ mặn; nhiều nhà miền Nam cúng rằm vào ngày 14 nếu ngày 15 trùng việc khác. Nhà có bàn thờ Phật riêng thì khấn Phật trước, gia tiên sau."
        ),
        PrayerText(
            id = "mung_mot",
            categoryId = "mung_mot",
            title = "Văn khấn mùng Một",
            summary = "Lễ mùng Một âm lịch, mở đầu tháng mới, cầu tháng mới an yên cho cả nhà.",
            occasion = "Ngày mùng Một âm lịch hằng tháng, buổi sáng hoặc buổi tối tùy nếp nhà.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các bậc Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ...

                Hôm nay là ngày mùng Một tháng ... năm ..., tín chủ con là ..., ngụ tại ..., thành tâm sắm lễ: hương hoa, trà quả, đèn nến, cơm canh ..., dâng lên trước án, kính cẩn thắp nén tâm hương.

                Cúi xin chư Phật, chư vị Tôn thần và các bậc Tổ tiên chứng giám lòng thành, thụ hưởng lễ vật, phù hộ độ trì cho tháng mới mọi sự an lành, trong nhà êm ấm, con cháu khỏe mạnh, công việc hanh thông, điều dữ thì tránh, điều lành thì được.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Bản này dùng ở nhà; lễ tại chùa, đền có bài khấn riêng của nơi thờ tự.",
            variantNote = "Nhiều gia đình miền Bắc cúng mùng Một sáng sớm, một số nơi cúng buổi tối ngày cuối tháng trước. Miền Trung, miền Nam thường dùng chung một bản văn cho cả mùng Một và ngày rằm, chỉ đổi ngày khấn."
        ),
        PrayerText(
            id = "gio_ky_nhat",
            categoryId = "ngay_gio",
            title = "Văn khấn ngày giỗ (kỵ nhật)",
            summary = "Lễ giỗ của ông bà, cha mẹ hoặc người thân, mời hương hồn về chứng giám.",
            occasion = "Đúng ngày mất âm lịch của người thân; bàn thờ đặt hương án, mâm cỗ và vàng mã.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các bậc Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ...

                Hôm nay là ngày ... tháng ... năm ..., nhân ngày giỗ (kỵ nhật) của ... (vai vế và tên người được giỗ), chúng con là ..., ngụ tại ..., thành tâm sắm lễ: hương hoa, trà quả, vàng mã, cơm canh ... dâng lên trước án.

                Kính mời hương hồn ... về chứng giám lòng thành, thụ hưởng lễ vật, cùng các bậc Tổ tiên nội ngoại chứng kiến. Cúi xin phù hộ cho con cháu trong nhà mạnh khỏe, bình an, giữ trọn đạo hiếu, làm ăn thuận lợi, anh em hòa thuận.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Câu chữ phần mời hương hồn được giữ theo lối khấn kỵ nhật phổ biến, chỉ thay tên và vai vế.",
            variantNote = "Tùy phong tục, có nơi làm giỗ đầu (sau một năm) và giỗ hết (sau ba năm) long trọng hơn. Miền Trung nhiều nhà đọc cả tên húy và tên tự; miền Nam gọi theo vai vế như \"ông nội\", \"bà ngoại\" và dâng lễ theo nếp riêng của họ tộc."
        ),
        PrayerText(
            id = "tet_nguyen_dan",
            categoryId = "tet",
            title = "Văn khấn Tết Nguyên Đán",
            summary = "Cúng tổ tiên ngày Tết, cầu một năm mới bình an, sum họp.",
            occasion = "Ngày 30 (hoặc 29) Tết, mùng Một, mùng Ba Tết khi thắp hương tổ tiên.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các bậc Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ...

                Hôm nay là ngày ... tháng Giêng năm ..., nhân dịp Tết Nguyên Đán ..., con là ..., ngụ tại ..., thành tâm sắm sửa hương hoa, lễ vật, bánh chưng, bánh giầy, mâm ngũ quả ... thắp nén tâm hương dâng lên trước án.

                Cúi xin các vị Tôn thần, các bậc Tổ tiên, chư vị Hương linh chứng giám lòng thành, thụ hưởng lễ vật, phù hộ cho con cháu một năm mới an khang thịnh vượng, sức khỏe dồi dào, vạn sự hanh thông, gia đạo hưng long, con cháu sum vầy.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Lễ vật nêu trong bài chỉ là gợi ý theo nếp cúng Tết phổ biến.",
            variantNote = "Miền Bắc cúng bánh chưng, miền Trung và miền Nam cúng bánh tét, mâm ngũ quả mỗi miền một khác; nên sửa lại lễ vật cho đúng mâm cúng của gia đình. Nhiều nhà khấn thêm ngày mùng Ba Tết (tiễn ông bà) bằng cùng bài này, chỉ đổi ngày."
        ),
        PrayerText(
            id = "giao_thua",
            categoryId = "giao_thua",
            title = "Văn khấn giao thừa (lễ trừ tịch)",
            summary = "Khấn đêm Giao thừa, tiễn năm cũ đón năm mới, mời chư vị Tôn thần và gia tiên.",
            occasion = "Thời khắc chuyển sang năm mới, trước hương án ngoài trời hoặc bàn thờ gia tiên.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy Đức Đương lai Hạ sinh Di Lặc Tôn Phật.
                Con kính lạy Đức Đông phương Giáo chủ Tiêu tai Diên thọ Dược Sư Lưu ly Quang Vương Phật.
                Con kính lạy Đức Tây phương Cực lạc Thế giới A Di Đà Phật.
                Con kính lạy Đức Chính vị Đương niên Hành khiển Tống thần Thái Tuế chí đức Tôn thần.
                Con kính lạy các ngài Bản cảnh Thành hoàng Chư vị Đại Vương.
                Con kính lạy các ngài Ngũ phương, Ngũ đế, Ngũ hành, Long mạch, Tài thần, Táo quân và chư vị Tôn thần.

                Hôm nay là đêm Giao thừa, ngày ... tháng ... năm ..., con là ..., ngụ tại ..., thành tâm sắm lễ: hương hoa, trà quả, cơm canh, vàng mã ... dâng lên trước án.

                Kính mời chư vị Tôn thần giáng lâm chứng giám, phù hộ độ trì cho gia đạo bình an, người người mạnh khỏe, mưa thuận gió hòa, quốc thái dân an.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Bản này theo lối khấn giao thừa ngoài trời; sau đó nhiều nhà vào khấn tiếp tại bàn thờ gia tiên.",
            variantNote = "Nhiều gia đình miền Bắc lập hương án ngoài trời rồi vào khấn gia tiên ngay sau đó; miền Nam thường khấn trước bàn thờ Phật và gia tiên trong nhà. Có nơi chỉ thắp hương, không đốt vàng mã theo quy định nơi ở."
        ),
        PrayerText(
            id = "khai_truong",
            categoryId = "khai_truong",
            title = "Văn khấn khai trương",
            summary = "Lễ mở cửa hàng, công ty: khấn Thần Tài, Thổ Địa, Tổ tiên, cầu buôn bán thuận hòa.",
            occasion = "Buổi mở cửa hàng, văn phòng, cơ sở sản xuất lần đầu; thường chọn ngày, giờ theo lịch âm.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các ngài Thần Tài, Thổ Địa, Ngũ phương Long mạch Tôn thần.
                Con kính lạy các bậc Tổ tiên nội ngoại họ ...

                Hôm nay là ngày ... tháng ... năm ..., con là ..., chủ ... (cửa hàng, công ty, cơ sở ...), tại địa chỉ ..., thành tâm sắm lễ hương hoa, trà quả, kim ngân ... dâng lên trước án, kính cẩn khai trương.

                Cúi xin chư vị Tôn thần, các bậc Tổ tiên chứng giám lòng thành, phù hộ cho việc buôn bán được thuận buồm xuôi gió, khách hàng tấp nập, tài lộc hanh thông, làm ăn phát đạt, một vốn bốn lời, tránh mọi điều không may.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Bài khấn khai trương phổ biến, phần câu cuối về \"một vốn bốn lời\" là lối nói dân gian, có thể bỏ nếu thấy không hợp.",
            variantNote = "Nhiều nơi chọn giờ hoàng đạo theo ngày âm để khai trương; miền Nam quen gọi là \"lễ mở hàng\" và có thể chỉ cúng hoa quả, không cúng mặn. Nhà làm ăn thờ Thần Tài – Thổ Địa thì khấn tại bàn thờ đó trước."
        ),
        PrayerText(
            id = "nhap_trach",
            categoryId = "nhap_trach",
            title = "Văn khấn nhập trạch",
            summary = "Lễ dọn về nhà mới: khấn Bản cảnh Thành hoàng, Thổ Địa, Long mạch và gia tiên.",
            occasion = "Ngày dọn về ở nhà mới, sau khi đã an vị bàn thờ và chuẩn bị lễ vật.",
            body = """
                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)

                Con kính lạy chín phương trời, mười phương chư Phật, chư Phật mười phương.
                Con kính lạy Hoàng Thiên, Hậu Thổ chư vị Tôn thần.
                Con kính lạy các ngài Bản cảnh Thành hoàng Chư vị Đại Vương.
                Con kính lạy các ngài Thần Tài, Thổ Địa, Ngũ phương Long mạch Tôn thần.
                Con kính lạy Ngài Đông Trù Tư mệnh Táo phủ Thần quân.
                Con kính lạy các bậc Tổ khảo, Tổ tỷ, chư vị Hương linh gia tiên nội ngoại họ ...

                Hôm nay là ngày ... tháng ... năm ..., con là ..., ngụ tại ... (địa chỉ nhà mới), thành tâm sắm lễ hương hoa, trà quả, cơm canh, vàng mã ... dâng lên trước án, kính cẩn làm lễ nhập trạch.

                Cúi xin chư vị Tôn thần, Bản cảnh Thành hoàng, Thổ Địa, Long mạch, các bậc Tổ tiên chứng giám lòng thành, chấp thuận cho con cháu được về ở nơi mới, phù hộ cho cửa nhà êm ấm, mọi sự bình an, sức khỏe hanh thông, tài lộc thịnh vượng, tránh mọi điều xung khắc.

                Chúng con lễ bạc tâm thành, trước án kính lễ, cúi xin được phù hộ độ trì.

                Nam mô A Di Đà Phật! (3 lần, vái 3 lần)
            """.trimIndent(),
            sourceNote = SOURCE_COMMON + " Bản này theo lối khấn nhập trạch tại nhà mới, dùng được cho cả nhà riêng và căn hộ chung cư.",
            variantNote = "Tùy vùng, ngày nhập trạch được chọn theo tuổi gia chủ; có nơi cúng Thổ Địa trước rồi mới dọn đồ vào, có nơi làm lễ sau khi đã an vị bàn thờ. Ở chung cư, nhiều gia đình chỉ thắp hương hoa quả và không đốt vàng mã."
        )
    )

    fun category(id: String): PrayerCategory? = categories.firstOrNull { it.id == id }

    fun prayer(id: String): PrayerText? = prayers.firstOrNull { it.id == id }

    fun prayersIn(categoryId: String): List<PrayerText> = prayers.filter { it.categoryId == categoryId }

    /**
     * Filters the library by a query (title, body or category name) and by
     * favourites. Categories without a matching prayer are dropped.
     */
    fun filter(query: String, favoriteIds: Set<String> = emptySet(), favoritesOnly: Boolean = false): List<PrayerText> {
        val trimmed = query.trim()
        return prayers.filter { prayer ->
            val inCategory = category(prayer.categoryId)
            val matchesFavorite = !favoritesOnly || prayer.id in favoriteIds
            val matchesQuery = trimmed.isEmpty() ||
                prayer.title.contains(trimmed, ignoreCase = true) ||
                prayer.body.contains(trimmed, ignoreCase = true) ||
                prayer.summary.contains(trimmed, ignoreCase = true) ||
                (inCategory?.title?.contains(trimmed, ignoreCase = true) == true)
            matchesFavorite && matchesQuery
        }
    }
}
