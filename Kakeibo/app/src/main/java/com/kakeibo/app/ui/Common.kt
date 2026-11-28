package com.kakeibo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Category
import com.kakeibo.app.data.symbolOf
import com.kakeibo.app.ui.theme.K
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Biçimlendirme ----------

val TR: Locale = Locale.forLanguageTag("tr-TR")

fun money(v: Double, cur: String, decimals: Int = 2): String =
    String.format(TR, "%,.${decimals}f", v) + " " + symbolOf(cur)

fun monthLong(m: YearMonth): String =
    m.month.getDisplayName(java.time.format.TextStyle.FULL, TR) + " " + m.year

fun monthShort(m: YearMonth): String =
    m.month.getDisplayName(java.time.format.TextStyle.SHORT, TR) + " " + m.year

fun dayLabel(d: LocalDate): String {
    val t = LocalDate.now()
    return when (d) {
        t -> "Bugün"
        t.minusDays(1) -> "Dün"
        t.plusDays(1) -> "Yarın"
        else -> d.format(DateTimeFormatter.ofPattern(if (d.year == t.year) "d MMMM EEEE" else "d MMMM yyyy", TR))
    }
}

/** "1250,5" veya "1250.5" kabul eder; boş = 0; geçersiz = null. */
fun String.toAmount(): Double? {
    val s = trim().replace(" ", "").replace(',', '.')
    if (s.isEmpty()) return 0.0
    return s.toDoubleOrNull()?.takeIf { it >= 0 }
}

fun Double.asInput(): String = when {
    this == 0.0 -> ""
    this % 1.0 == 0.0 -> toLong().toString()
    else -> toString()
}

// ---------- Ortak bileşenler ----------

@Composable
fun Bubble(emoji: String, color: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (size.value * 0.46f).sp)
    }
}

@Composable
fun WhiteCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(RoundedCornerShape(24.dp))
            .background(K.Surface)
            .padding(padding),
        content = content,
    )
}

/** Hap şeklinde sekme seçici (Takvim / Bütçe gibi). */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (onDark) Color.White.copy(alpha = 0.16f) else K.Chip)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) (if (onDark) Color.White else K.Surface) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    color = when {
                        sel && onDark -> K.Green
                        sel -> K.Gold
                        onDark -> Color.White
                        else -> K.Muted
                    },
                )
            }
        }
    }
}

@Composable
fun LinearBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    track: Color = K.Track,
) {
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}

/**
 * Renkli başlık + üstüne binen kartlar düzeni.
 * Başlık arka planı durum çubuğunun arkasına kadar uzanır.
 */
@Composable
fun HeaderLayout(
    brush: Brush,
    headerHeight: Dp,
    header: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(brush)
                .statusBarsPadding()
                .height(headerHeight),
        )
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = header,
            )
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Açık zeminde ay değiştirici: ‹ Kasım 2026 › */
@Composable
fun MonthBar(month: YearMonth, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki ay", tint = K.Muted)
        }
        Text(
            monthLong(month),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = K.Ink,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki ay", tint = K.Muted)
        }
    }
}

@Composable
fun AmountField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = value.toAmount() == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
    )
}

@Composable
fun CategoryPicker(selected: Category, onSelect: (Category) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Category.entries.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { c ->
                    val sel = c == selected
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Color(c.color).copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelect(c) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Bubble(c.emoji, Color(c.color), 36.dp)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            c.title,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (sel) K.Ink else K.Muted,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

/** Tarih satırı: oklarla gün değiştir ya da tarihe dokunup takvimden seç. */
@Composable
fun DateStepper(date: LocalDate, label: String = "Tarih", onChange: (LocalDate) -> Unit) {
    var showCalendar by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = K.Ink)
        IconButton(onClick = { onChange(date.minusDays(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki gün")
        }
        Text(
            "📅 " + dayLabel(date),
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(K.Chip)
                .clickable { showCalendar = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
        IconButton(onClick = { onChange(date.plusDays(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki gün")
        }
    }
    if (showCalendar) {
        MiniCalendarDialog(date, onDismiss = { showCalendar = false }) {
            onChange(it)
            showCalendar = false
        }
    }
}

/** Küçük açılır takvim. */
@Composable
fun MiniCalendarDialog(selected: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    var shown by remember { mutableStateOf(YearMonth.from(selected)) }
    val today = LocalDate.now()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.Surface,
        shape = RoundedCornerShape(28.dp),
        confirmButton = {
            TextButton(onClick = { onPick(today) }) { Text("Bugün", color = K.Gold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { shown = shown.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki ay")
                    }
                    Text(
                        monthLong(shown),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = K.Ink,
                    )
                    IconButton(onClick = { shown = shown.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki ay")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz").forEach {
                        Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = K.Muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
                val offset = shown.atDay(1).dayOfWeek.value - 1
                val days = shown.lengthOfMonth()
                val rows = (offset + days + 6) / 7
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val day = r * 7 + c - offset + 1
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (day in 1..days) {
                                    val date = shown.atDay(day)
                                    val isSel = date == selected
                                    val isToday = date == today
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(if (isSel) K.Gold else Color.Transparent)
                                            .then(
                                                if (isToday && !isSel) Modifier.border(1.5.dp, K.Gold, CircleShape) else Modifier,
                                            )
                                            .clickable { onPick(date) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "$day",
                                            color = if (isSel) Color.White else K.Ink,
                                            fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

/** Döviz seçimi için küçük çipler. */
@Composable
fun CurrencyChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    if (options.size <= 1) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Döviz", fontWeight = FontWeight.SemiBold, color = K.Ink, modifier = Modifier.padding(end = 4.dp))
        options.forEach { c ->
            val sel = c == selected
            Text(
                symbolOf(c),
                color = if (sel) Color.White else K.Ink,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) K.Gold else K.Chip)
                    .clickable { onSelect(c) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}
