package com.kakeibo.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Uygulamanın renk paleti. `dark` değişince tüm ekranlar kendiliğinden
 * yeniden çizilir (Compose state olduğu için).
 */
object K {
    var dark by mutableStateOf(false)

    private fun pick(light: Long, darkC: Long) = Color(if (dark) darkC else light)

    val Cream get() = pick(0xFFF7F2EA, 0xFF141311)
    val Surface get() = pick(0xFFFFFFFF, 0xFF221F1C)
    val NavBar get() = pick(0xFFFBF8F3, 0xFF1A1816)
    val Ink get() = pick(0xFF2A2622, 0xFFEDE7DF)
    val Muted get() = pick(0xFF8C847A, 0xFFA39B90)
    val Gold get() = pick(0xFFAE8A34, 0xFFD2AF5C)
    val Yellow get() = Color(0xFFF2C94C)
    val Green get() = pick(0xFF2F6B4F, 0xFF62B088)
    val GreenMid get() = pick(0xFF5C9A6E, 0xFF7FBF92)
    val GreenLight get() = pick(0xFFA9CFAF, 0xFF2E5240)
    val Red get() = pick(0xFFC4504A, 0xFFE8766B)
    val PinkBg get() = pick(0xFFF5E1DD, 0xFF3A2523)
    val PinkStripe get() = pick(0xFFE2B1AA, 0xFF6A3A36)
    val GreenBg get() = pick(0xFFE2EFE4, 0xFF1C3226)
    val GoldBg get() = pick(0xFFF5EBD8, 0xFF372E1E)
    val Track get() = pick(0xFFEDE7DD, 0xFF35312D)
    val Chip get() = pick(0xFFEFE8DC, 0xFF2B2824)
}

@Composable
fun KakeiboTheme(dark: Boolean, content: @Composable () -> Unit) {
    if (K.dark != dark) K.dark = dark

    val scheme = if (dark) {
        darkColorScheme(
            primary = K.Gold,
            onPrimary = Color(0xFF2A1F05),
            primaryContainer = Color(0xFF4A3B17),
            onPrimaryContainer = Color(0xFFF3E7CC),
            secondary = K.Green,
            onSecondary = Color(0xFF0B2418),
            secondaryContainer = Color(0xFF244A37),
            onSecondaryContainer = Color(0xFFDCEBDF),
            background = K.Cream,
            onBackground = K.Ink,
            surface = K.Cream,
            onSurface = K.Ink,
            surfaceVariant = Color(0xFF34302B),
            onSurfaceVariant = K.Muted,
            error = K.Red,
            outline = Color(0xFF5A544D),
            surfaceContainerLowest = Color(0xFF0F0E0D),
            surfaceContainerLow = Color(0xFF1A1816),
            surfaceContainer = K.Cream,
            surfaceContainerHigh = Color(0xFF1E1C1A),
            surfaceContainerHighest = Color(0xFF2B2824),
        )
    } else {
        lightColorScheme(
            primary = K.Gold,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF3E7CC),
            onPrimaryContainer = Color(0xFF3B2C08),
            secondary = K.Green,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFDCEBDF),
            onSecondaryContainer = Color(0xFF0F2C1E),
            background = K.Cream,
            onBackground = K.Ink,
            surface = K.Cream,
            onSurface = K.Ink,
            surfaceVariant = Color(0xFFEDE6DA),
            onSurfaceVariant = K.Muted,
            error = K.Red,
            outline = Color(0xFFCFC6B8),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFBF8F3),
            surfaceContainer = K.Cream,
            surfaceContainerHigh = K.Cream,
            surfaceContainerHighest = Color(0xFFEFE8DC),
        )
    }

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalContentColor provides K.Ink, content = content)
    }
}
