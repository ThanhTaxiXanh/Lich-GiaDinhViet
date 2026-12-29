package vn.lich.giadinhviet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
internal fun PrayersScreen() {
    val groups = listOf(
        "Văn khấn gia tiên",
        "Ngày mùng Một và ngày Rằm",
        "Lễ, Tết truyền thống",
        "Cưới hỏi và việc hiếu",
        "Lễ tại đền, chùa"
    )
    var query by rememberSaveable { mutableStateOf("") }
    Page {
        Heading("Thư viện Văn Khấn")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Tìm kiếm danh mục") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )
        Text("Nội dung sẽ được biên tập theo nguồn, dị bản và phong tục vùng miền trước khi phát hành.", color = Muted)
        groups.filter { it.contains(query, ignoreCase = true) }.forEach {
            SettingCard(it, "Danh mục đang được chuẩn hóa nội dung.", {})
        }
    }
}
