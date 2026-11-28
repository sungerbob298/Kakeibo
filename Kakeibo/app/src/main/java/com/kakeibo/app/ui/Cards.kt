package com.kakeibo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Account
import com.kakeibo.app.data.Subscription
import com.kakeibo.app.ui.theme.K

/** Kart renkleri (gradyan başlangıç → bitiş). */
val cardPalettes: List<Pair<Color, Color>> = listOf(
    Color(0xFF1C1C1E) to Color(0xFF55555C), // Siyah
    Color(0xFF0B3D91) to Color(0xFF3A7BE8), // Lacivert
    Color(0xFFB3122E) to Color(0xFFF0642B), // Kırmızı
    Color(0xFF0E7C66) to Color(0xFF34C38F), // Yeşil
    Color(0xFF5B2A86) to Color(0xFFA066E6), // Mor
    Color(0xFF9C7412) to Color(0xFFE8C155), // Altın
    Color(0xFF3B8FD6) to Color(0xFF9FD4F7), // Açık mavi
    Color(0xFFD94A72) to Color(0xFFF6A5C0), // Pembe
    Color(0xFF2D3A4A) to Color(0xFF718AA6), // Gri
    Color(0xFFE85D04) to Color(0xFFFFB347), // Turuncu
)

/** Abonelik simgeleri için tek renkler. */
val accentColors: List<Long> = listOf(
    0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5,
    0xFF00ACC1, 0xFF1DB954, 0xFF43A047, 0xFFFDD835, 0xFFFB8C00, 0xFF6D4C41,
    0xFF212121, 0xFF90A4AE,
)

fun paletteOf(i: Int): Pair<Color, Color> = cardPalettes[i.coerceIn(0, cardPalettes.lastIndex)]

private fun onColor(c: Color): Color = if (c.luminance() > 0.6f) Color(0xFF2A2622) else Color.White

/**
 * Kullanıcının kendi kartı ya da nakit cüzdanı.
 * [balances]: ilk satır büyük, diğer dövizler altında küçük gösterilir.
 */
@Composable
fun BankCard(
    name: String,
    palette: Int,
    network: String,
    balances: List<String>,
    modifier: Modifier = Modifier,
    cash: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val (c1, c2) = paletteOf(palette)
    val text = onColor(c2)
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .aspectRatio(1.6f)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(c1, c2)))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (cash) {
                // Banknot görünümü: iç çerçeve ve ortada daire
                drawRoundRect(
                    Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(w * 0.05f, h * 0.08f),
                    size = Size(w * 0.9f, h * 0.84f),
                    cornerRadius = CornerRadius(h * 0.06f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                )
                drawCircle(Color.White.copy(alpha = 0.14f), radius = h * 0.26f, center = Offset(w * 0.72f, h * 0.5f))
            } else {
                val swoosh = Path().apply {
                    moveTo(w * 0.45f, h)
                    cubicTo(w * 0.6f, h * 0.55f, w * 0.85f, h * 0.35f, w, h * 0.15f)
                    lineTo(w, h)
                    close()
                }
                drawPath(swoosh, Color.White.copy(alpha = 0.10f))
                drawCircle(Color.White.copy(alpha = 0.08f), radius = h * 0.55f, center = Offset(w * 0.95f, h * 0.05f))
                drawRoundRect(
                    Color(0xFFE6E0D2),
                    topLeft = Offset(w * 0.08f, h * 0.34f),
                    size = Size(w * 0.13f, h * 0.18f),
                    cornerRadius = CornerRadius(h * 0.04f),
                )
            }
        }
        Text(
            (if (cash) "💵 " else "") + name,
            color = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 10.dp, end = 12.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 9.dp, end = 60.dp)) {
            balances.drop(1).take(2).forEach {
                Text(it, color = text.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Text(
                balances.firstOrNull() ?: "",
                color = text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        if (network.isNotBlank() && !cash) {
            Text(
                network,
                color = text.copy(alpha = 0.95f),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 11.dp),
            )
        }
        if (balances.size > 3) {
            Text(
                "+${balances.size - 3}",
                color = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 12.dp),
            )
        }
    }
}

/** Abonelik simgesi: renkli daire içinde emoji ya da baş harf. */
@Composable
fun SubIcon(sub: Subscription, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    SubIcon(sub.label, Color(sub.color), size, sub.emoji.isBlank(), modifier)
}

@Composable
fun SubIcon(label: String, color: Color, size: Dp, isLetter: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(
            label,
            color = onColor(color),
            fontSize = (size.value * if (isLetter) 0.5f else 0.46f).sp,
            fontWeight = FontWeight.Black,
        )
    }
}

/** Renk seçici satırı. */
@Composable
fun ColorRow(colors: List<Color>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        colors.forEachIndexed { i, c ->
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(c)
                    .then(if (i == selected) Modifier.border(3.dp, K.Ink, CircleShape) else Modifier)
                    .clickable { onSelect(i) },
            )
        }
    }
}

/** Hangi karttan ödendiğini seçmek için yatay liste. */
@Composable
fun AccountPicker(accounts: List<Account>, selected: Long?, onSelect: (Long?) -> Unit, allowNone: Boolean = false) {
    if (accounts.isEmpty()) return
    Text("Hesap", fontWeight = FontWeight.SemiBold, color = K.Ink)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (allowNone) {
            PickerChip("Belirtilmemiş", Color(0xFF9E9E9E), selected == null) { onSelect(null) }
        }
        accounts.forEach { a ->
            PickerChip((if (a.kind == com.kakeibo.app.data.AccountKind.CASH) "💵 " else "💳 ") + a.name, paletteOf(a.palette).first, selected == a.id) { onSelect(a.id) }
        }
    }
}

@Composable
private fun PickerChip(label: String, dot: Color, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) K.Gold.copy(alpha = 0.18f) else K.Surface)
            .then(if (selected) Modifier.border(1.5.dp, K.Gold, RoundedCornerShape(50)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 14.sp, maxLines = 1, color = K.Ink)
    }
}
