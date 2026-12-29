package vn.lich.giadinhviet

import android.content.Context
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * New screen "Ảnh minh họa của ngày", opened from the "Đổi ảnh" button of the
 * tờ lịch in the Today tab. Lets the user pick a bundled illustration or a
 * picture from the device for one day, with "Dùng ảnh này" and
 * "Trả về ảnh mặc định" at the bottom.
 */
@Composable
internal fun DayArtworkScreen(
    date: LocalDate,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { ArtworkOverrideStore(context) }
    val bundled = remember { availableArtwork(context).sorted() }
    val defaultArtwork = remember(bundled) { CalendarArtworkSelector.select(date, bundled) }

    var selectedBundled by remember { mutableStateOf(store.bundledFor(date) ?: defaultArtwork) }
    var selectedCustom by remember { mutableStateOf(store.customFor(date)) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            // Decoding and re-encoding the picked picture can take a moment; keep it off the UI thread.
            val imported = withContext(Dispatchers.IO) { store.importFromUri(date, uri) }
            importing = false
            if (imported == null) {
                error = "Không đọc được ảnh đã chọn. Hãy thử ảnh khác."
                notice = null
            } else {
                selectedCustom = imported
                selectedBundled = null
                notice = "Đã lấy ảnh từ máy. Chạm \"Dùng ảnh này\" để áp dụng cho ngày này."
                error = null
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Text("Hôm Nay", Modifier.padding(start = 4.dp), fontSize = 13.sp, color = Ink)
                    }
                }
                Text(
                    "Ảnh minh họa ngày " + date.dayOfMonth + "/" + date.monthValue + "/" + date.year,
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    if (selectedCustom != null) "Đang chọn: ảnh từ máy."
                    else "Đang chọn: ảnh có sẵn trong ứng dụng.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        }

        items(bundled) { fileName ->
            ArtworkOptionCell(
                fileName = fileName,
                selected = selectedCustom == null && selectedBundled == fileName,
                onClick = {
                    selectedBundled = fileName
                    selectedCustom = null
                    notice = null
                    error = null
                }
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardPaper)
                        .clickable { if (!importing) pickImage.launch("image/*") }
                        .padding(15.dp)
                ) {
                    Text("Chọn ảnh trong máy", color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        if (importing) "Đang đọc ảnh đã chọn…"
                        else "Ảnh được lưu riêng cho ngày này và giữ nguyên tỷ lệ khi hiển thị.",
                        color = Muted, fontSize = 12.sp
                    )
                }

                notice?.let { Text(it, color = Ink, fontSize = 13.sp) }
                error?.let { Text(it, color = Red, fontSize = 13.sp) }

                OutlinedButton(
                    onClick = {
                        if (importing) return@OutlinedButton
                        val custom = selectedCustom
                        val bundledChoice = selectedBundled
                        when {
                            custom != null -> store.applyCustom(date, custom)
                            bundledChoice != null -> store.applyBundled(date, bundledChoice)
                            else -> { error = "Chưa chọn ảnh nào."; return@OutlinedButton }
                        }
                        onChanged()
                        Toast.makeText(context, "Đã dùng ảnh này cho ngày đang xem.", Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Dùng ảnh này", fontSize = 14.sp)
                }

                OutlinedButton(
                    onClick = {
                        store.clear(date)
                        onChanged()
                        Toast.makeText(context, "Đã trả về ảnh mặc định.", Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Trả về ảnh mặc định", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun ArtworkOptionCell(fileName: String, selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap = rememberArtworkThumbnail(context, fileName)
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier.aspectRatio(1f)
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, Red, shape) else Modifier)
            .background(Paper)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = fileName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text("…", color = Muted)
        }
    }
}

@Composable
private fun rememberArtworkThumbnail(context: Context, fileName: String): ImageBitmap? {
    val state = remember(context, fileName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(context, fileName) {
        state.value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open("art/$fileName").use { BitmapFactory.decodeStream(it, null, bounds) }
                val sample = ArtworkOverrideRules.sampleSizeFor(bounds.outWidth, bounds.outHeight, 320)
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                context.assets.open("art/$fileName").use { BitmapFactory.decodeStream(it, null, options) }
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    return state.value
}
