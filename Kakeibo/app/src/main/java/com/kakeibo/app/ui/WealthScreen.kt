package com.kakeibo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.ui.theme.K
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun WealthScreen(state: UiState, ledger: Ledger) {
    val cur = state.data.currency
    var range by rememberSaveable { mutableIntStateOf(2) }

    val full = ledger.series
    val shown = when (range) {
        0 -> full.takeLast(6)
        1 -> full.takeLast(12)
        else -> full
    }
    val baseIndex = full.size - shown.size - 1
    val base = if (baseIndex >= 0) full[baseIndex].second else 0.0
    val values = listOf(base) + shown.map { it.second }
    val change = values.last() - base
    val pct = if (base > 0.0) change / base * 100 else null

    HeaderLayout(
        brush = Brush.verticalGradient(listOf(Color(0xFFCDA64E), Color(0xFFB38E3A))),
        headerHeight = 250.dp,
        header = {
            Spacer(Modifier.height(18.dp))
            Text(
                "NET VARLIK",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 18.sp,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(money(ledger.netWorth, cur, 0), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Segmented(listOf("6A", "1Y", "Tümü"), range, { range = it }, Modifier.width(230.dp), onDark = true)
            Spacer(Modifier.height(22.dp))
        },
    ) {
        WhiteCard {
            Text("Zaman içinde net varlık", color = K.Muted, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (change >= 0) "+" else "−") + money(abs(change), cur, 0),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = K.Ink,
                )
                if (pct != null) {
                    val c = if (pct >= 0) K.Green else K.Red
                    Spacer(Modifier.width(8.dp))
                    Text(
                        (if (pct >= 0) "+%" else "−%") + abs(pct).roundToInt(),
                        color = c,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text("${monthLong(shown.first().first)} başından beri", color = K.Muted, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            LineChart(values, K.Green, Modifier.fillMaxWidth().height(190.dp))
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(monthShort(shown.first().first), color = K.Muted, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(monthShort(shown.last().first), color = K.Muted, fontSize = 12.sp)
            }
        }

        // Varlık dağılımı: hedeflerdeki birikim + nakit
        val saved = ledger.goalsSaved.coerceAtLeast(0.0)
        val cash = ledger.cash
        val total = (saved + cash.coerceAtLeast(0.0)).takeIf { it > 0 } ?: 1.0
        val w = (saved / total).toFloat().coerceIn(0.32f, 0.68f)
        Row(Modifier.fillMaxWidth().height(200.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(
                Modifier.weight(w),
                listOf(Color(0xFF5E9E72), Color(0xFF3F7D57)),
                money(saved, cur, 0),
                "Hedefler · %${(saved / total * 100).roundToInt()}",
            )
            Tile(
                Modifier.weight(1f - w),
                listOf(Color(0xFF7FA3B5), Color(0xFF4F7488)),
                money(cash, cur, 0),
                "Nakit · %${(cash.coerceAtLeast(0.0) / total * 100).roundToInt()}",
            )
        }

        val m = ledger.thisMonth
        WhiteCard {
            Text("Bu ay · ${monthLong(m)}", fontWeight = FontWeight.SemiBold, color = K.Ink, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Gelir", money(ledger.income(m), cur, 0), K.Green)
                MiniStat("Gider", money(ledger.expenseTx(m) + ledger.subsTotal(m) - ledger.upcoming(m), cur, 0), K.Red)
                MiniStat("Net", money(ledger.netFlow(m), cur, 0), if (ledger.netFlow(m) >= 0) K.Green else K.Red)
            }
        }
    }
}

@Composable
private fun RowScope.MiniStat(label: String, value: String, color: Color) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = K.Muted, fontSize = 13.sp)
        Text(value, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Tile(modifier: Modifier, colors: List<Color>, amount: String, label: String) {
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(colors))
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(amount, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, color = Color.White.copy(alpha = 0.92f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun LineChart(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        fun y(v: Double): Float = (size.height * 0.95 - (v - min) / span * size.height * 0.85).toFloat()

        val line = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            if (i == 0) line.moveTo(x, y(v)) else line.lineTo(x, y(v))
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.02f))))
        drawPath(line, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
