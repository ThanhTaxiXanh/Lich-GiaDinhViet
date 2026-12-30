package vn.lich.giadinhviet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val Paper = Color(0xFFF4E8CD)
internal val CardPaper = Color(0xFFFFF8E8)
internal val Ink = Color(0xFF173B4A)
internal val Red = Color(0xFF9F3329)
internal val Muted = Color(0xFF705F4B)
internal val NotePaper = Color(0xFFF0DFAE)
internal val Gold = Color(0xFFC2A56E)

/**
 * Material colour roles mapped onto the parchment palette so every Material
 * component (switches, dialogs, text fields, chips, navigation) shares the
 * same paper, ink and seal-red colours as the tờ lịch card.
 */
private val CalendarColors = lightColorScheme(
    primary = Ink,
    onPrimary = CardPaper,
    primaryContainer = NotePaper,
    onPrimaryContainer = Ink,
    inversePrimary = Gold,
    secondary = Color(0xFF8A6B3C),
    onSecondary = CardPaper,
    secondaryContainer = NotePaper,
    onSecondaryContainer = Ink,
    tertiary = Red,
    onTertiary = CardPaper,
    tertiaryContainer = Color(0xFFF4DAD3),
    onTertiaryContainer = Color(0xFF4E1A13),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = CardPaper,
    onSurfaceVariant = Muted,
    surfaceTint = Ink,
    surfaceBright = CardPaper,
    surfaceDim = Color(0xFFE8D6B4),
    surfaceContainerLowest = CardPaper,
    surfaceContainerLow = CardPaper,
    surfaceContainer = CardPaper,
    surfaceContainerHigh = CardPaper,
    surfaceContainerHighest = NotePaper,
    outline = Color(0xFFB79B6E),
    outlineVariant = Color(0xFFDCC6A0),
    error = Red,
    onError = CardPaper,
    errorContainer = Color(0xFFF4DAD3),
    onErrorContainer = Color(0xFF4E1A13),
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    scrim = Color(0xFF000000)
)

/**
 * Wraps the app in the parchment Material theme. [fontScale] is the user's
 * chosen text-size multiplier; it is applied on top of the system font scale
 * so the in-app "Cỡ chữ" setting and the phone's own setting both work.
 */
@Composable
internal fun CalendarTheme(fontScale: Float = 1f, content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    val typography = remember(base) {
        base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Serif),
            displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Serif),
            displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Serif),
            headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Serif),
            headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif),
            headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif),
            titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif)
        )
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * fontScale)
    ) {
        MaterialTheme(colorScheme = CalendarColors, typography = typography, content = content)
    }
}

@Composable
internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
internal fun Heading(text: String) {
    Text(text, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}
