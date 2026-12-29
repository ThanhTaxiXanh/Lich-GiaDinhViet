package vn.lich.giadinhviet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val PRAYER_PREFS = "prayer_settings_v1"
private const val FAVORITE_IDS = "favorite_ids"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrayersScreen() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(PRAYER_PREFS, Context.MODE_PRIVATE)
    }
    val favorites = remember {
        mutableStateListOf<String>().also { list ->
            list.addAll(preferences.getStringSet(FAVORITE_IDS, emptySet()).orEmpty())
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var openCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var openPrayerId by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggleFavorite(id: String) {
        if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
        preferences.edit().putStringSet(FAVORITE_IDS, favorites.toSet()).apply()
    }

    val openedPrayer = openPrayerId?.let { PrayerLibrary.prayer(it) }
    val openedCategory = openCategoryId?.let { PrayerLibrary.category(it) }

    when {
        openedPrayer != null -> PrayerDetailScreen(
            prayer = openedPrayer,
            isFavorite = favorites.contains(openedPrayer.id),
            onToggleFavorite = { toggleFavorite(openedPrayer.id) },
            onBack = { openPrayerId = null }
        )

        openedCategory != null -> PrayerCategoryScreen(
            category = openedCategory,
            favoriteIds = favorites.toSet(),
            onToggleFavorite = { toggleFavorite(it) },
            onOpenPrayer = { openPrayerId = it },
            onBack = { openCategoryId = null }
        )

        else -> {
            val showCategories = query.isBlank() && !favoritesOnly
            val matches = PrayerLibrary.filter(query, favorites.toSet(), favoritesOnly)
            Page {
                Heading("Thư viện Văn Khấn")
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tìm theo tên hoặc nội dung") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !favoritesOnly,
                        onClick = { favoritesOnly = false },
                        label = { Text("Tất cả", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = true },
                        label = { Text("Yêu thích", fontSize = 12.sp) }
                    )
                }
                Text(PrayerLibrary.DISCLAIMER, color = Muted, fontSize = 12.sp)
                if (showCategories) {
                    PrayerLibrary.categories.forEach { category ->
                        val count = PrayerLibrary.prayersIn(category.id).size
                        PrayerCategoryCard(category, count) { openCategoryId = category.id }
                    }
                } else if (matches.isEmpty()) {
                    Text(
                        if (favoritesOnly && query.isBlank()) "Chưa có văn khấn nào được đánh dấu yêu thích."
                        else "Không tìm thấy văn khấn phù hợp.",
                        color = Muted
                    )
                } else {
                    matches.forEach { prayer ->
                        PrayerRow(
                            prayer = prayer,
                            isFavorite = favorites.contains(prayer.id),
                            onToggleFavorite = { toggleFavorite(prayer.id) },
                            onOpen = { openPrayerId = prayer.id }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerCategoryCard(category: PrayerCategory, count: Int, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = CardPaper)
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(category.title, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("$count bài", color = Red, fontSize = 12.sp)
            }
            Text(category.description, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PrayerRow(prayer: PrayerText, isFavorite: Boolean, onToggleFavorite: () -> Unit, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = CardPaper)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 15.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(prayer.title, color = Ink, fontWeight = FontWeight.Bold)
                Text(
                    PrayerLibrary.category(prayer.categoryId)?.title ?: "",
                    color = Red, fontSize = 11.sp
                )
                Text(prayer.summary, color = Muted, fontSize = 12.sp)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite) "Bỏ đánh dấu yêu thích" else "Đánh dấu yêu thích",
                    tint = if (isFavorite) Red else Muted
                )
            }
        }
    }
}

@Composable
private fun PrayerCategoryScreen(
    category: PrayerCategory,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenPrayer: (String) -> Unit,
    onBack: () -> Unit
) {
    val items = PrayerLibrary.prayersIn(category.id)
    Page {
        BackRow(label = "Danh mục", onBack = onBack)
        Heading(category.title)
        Text(category.description, color = Muted)
        if (items.isEmpty()) {
            Text("Danh mục này chưa có nội dung.", color = Muted)
        }
        items.forEach { prayer ->
            PrayerRow(
                prayer = prayer,
                isFavorite = favoriteIds.contains(prayer.id),
                onToggleFavorite = { onToggleFavorite(prayer.id) },
                onOpen = { onOpenPrayer(prayer.id) }
            )
        }
    }
}

@Composable
private fun PrayerDetailScreen(
    prayer: PrayerText,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var fontSize by rememberSaveable(prayer.id) { mutableStateOf(17f) }

    fun copyPrayer() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = prayer.title + "\n\n" + prayer.body
        if (clipboard != null) {
            runCatching { clipboard.setPrimaryClip(ClipData.newPlainText("Văn khấn", text)) }
                .onSuccess {
                    Toast.makeText(context, "Đã sao chép nội dung văn khấn.", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    Toast.makeText(context, "Không sao chép được nội dung.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    fun sharePrayer() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, prayer.title)
            putExtra(Intent.EXTRA_TEXT, prayer.title + "\n\n" + prayer.body)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Chia sẻ văn khấn")) }
            .onFailure {
                Toast.makeText(context, "Không mở được khay chia sẻ.", Toast.LENGTH_SHORT).show()
            }
    }

    Page {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text("Danh mục", Modifier.padding(start = 4.dp), fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Bỏ đánh dấu yêu thích" else "Đánh dấu yêu thích",
                        tint = if (isFavorite) Red else Muted
                    )
                }
                TextButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(13f) }) {
                    Text("A−", fontSize = 13.sp, color = Ink)
                }
                TextButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(30f) }) {
                    Text("A+", fontSize = 13.sp, color = Ink)
                }
            }
        }

        Heading(prayer.title)
        Text("Dịp dùng: " + prayer.occasion, color = Muted, fontSize = 12.sp)

        Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    prayer.body,
                    color = Ink,
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize * 1.5f).sp,
                    fontFamily = FontFamily.Serif
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { copyPrayer() }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null)
                Text("Sao chép", Modifier.padding(start = 6.dp), fontSize = 13.sp)
            }
            OutlinedButton(onClick = { sharePrayer() }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Share, contentDescription = null)
                Text("Chia sẻ", Modifier.padding(start = 6.dp), fontSize = 13.sp)
            }
        }

        PrayerNoteCard("Nguồn tham khảo", prayer.sourceNote)
        PrayerNoteCard("Dị bản vùng miền", prayer.variantNote)
        Text(
            "Cỡ chữ hiện tại: " + fontSize.toInt() + ". Dùng A− và A+ để đổi.",
            color = Muted, fontSize = 11.sp
        )
    }
}

@Composable
private fun PrayerNoteCard(title: String, content: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Paper)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(content, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun BackRow(label: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Text(label, Modifier.padding(start = 4.dp), fontSize = 13.sp)
        }
    }
}
