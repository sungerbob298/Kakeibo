package com.kakeibo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Category
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.Subscription
import com.kakeibo.app.data.TxType
import com.kakeibo.app.ui.theme.K
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BudgetScreen(
    state: UiState,
    ledger: Ledger,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCategory: (Category) -> Unit,
    onAddSub: () -> Unit,
    onSub: (Subscription) -> Unit,
) {
    var mode by rememberSaveable { mutableIntStateOf(1) }
    val m = state.month

    HeaderLayout(
        brush = Brush.verticalGradient(listOf(Color(0xFF2B6249), Color(0xFF3A7A5B))),
        headerHeight = 190.dp,
        header = {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    monthShort(m.minusMonths(1)),
                    modifier = Modifier.weight(1f).clickable(onClick = onPrev),
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(monthLong(m), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    monthShort(m.plusMonths(1)),
                    modifier = Modifier.weight(1f).clickable(onClick = onNext),
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(16.dp))
            Segmented(listOf("📅  Takvim", "💳  Bütçe"), mode, { mode = it }, Modifier.fillMaxWidth(), onDark = true)
            Spacer(Modifier.height(18.dp))
        },
    ) {
        if (mode == 1) {
            BudgetView(state, ledger, m, onCategory)
        } else {
            CalendarView(state, ledger, m, onAddSub, onSub)
        }
    }
}

// ================= Bütçe =================

private data class Slice(val value: Double, val color: Color, val emoji: String)

@Composable
private fun BudgetView(state: UiState, ledger: Ledger, m: YearMonth, onCategory: (Category) -> Unit) {
    val cur = state.data.currency
    val income = ledger.income(m)
    val expenses = ledger.expenses(m)
    val savings = income - expenses
    val savingsPct = if (income > 0) (savings / income * 100).roundToInt() else 0
    val expensePct = if (income > 0) (expenses / income * 100).roundToInt() else 0

    val slices = Category.entries.mapNotNull { c ->
        val v = ledger.spentBy(c, m)
        if (v > 0) Slice(v, Color(c.color), c.emoji) else null
    } + listOfNotNull(if (savings > 0) Slice(savings, K.Green, "🐷") else null)

    WhiteCard {
        Donut(
            slices = slices,
            centerTop = if (income > 0) "%$savingsPct" else "–",
            centerBottom = "birikim",
        )
        if (income <= 0) {
            Text(
                "Bu ay için gelir eklenmedi. İşlemler sekmesinden “Gelir” ekle.",
                color = K.Muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox("Giderler (%$expensePct)", money(expenses, cur, 0), K.Red, Modifier.weight(1f))
            StatBox("Birikim (%$savingsPct)", money(savings, cur, 0), K.Green, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().height(18.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val e = expenses.coerceAtLeast(0.0).toFloat()
            val s = savings.coerceAtLeast(0.0).toFloat()
            if (e + s <= 0f) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(K.Track))
            } else {
                if (e > 0f) Box(Modifier.weight(e).fillMaxHeight().clip(RoundedCornerShape(50)).background(K.Red))
                if (s > 0f) Box(Modifier.weight(s).fillMaxHeight().clip(RoundedCornerShape(50)).background(K.Green))
            }
        }
    }

    WhiteCard {
        Text("Kategoriler", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = K.Ink)
        Text("Aylık limit koymak için kategoriye dokun", fontSize = 13.sp, color = K.Muted)
        Spacer(Modifier.height(6.dp))
        val sorted = Category.entries.sortedByDescending { ledger.spentBy(it, m) }
        sorted.forEachIndexed { i, c ->
            val spent = ledger.spentBy(c, m)
            val limit = state.data.limits[c]
            val over = limit != null && spent > limit
            val progress = when {
                limit != null && limit > 0 -> (spent / limit).toFloat()
                expenses > 0 -> (spent / expenses).toFloat()
                else -> 0f
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onCategory(c) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Bubble(c.emoji, Color(c.color), 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.title, modifier = Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Medium, color = K.Ink)
                        Text(
                            if (limit != null) "${money(limit, cur, 0)}/ay" else "limit yok",
                            fontSize = 15.sp,
                            color = if (limit != null) K.Ink else K.Muted,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearBar(progress, if (over) K.Red else Color(c.color))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${money(spent, cur, 0)} harcandı" + if (over) " · limit aşıldı" else "",
                        fontSize = 13.sp,
                        color = if (over) K.Red else K.Muted,
                    )
                }
            }
            if (i < sorted.lastIndex) HorizontalDivider(color = K.Track, modifier = Modifier.padding(start = 62.dp))
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(K.Cream).padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = K.Muted, fontSize = 13.sp, maxLines = 1)
        Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Donut(slices: List<Slice>, centerTop: String, centerBottom: String) {
    val total = slices.sumOf { it.value }
    val ringRadius = 84.dp
    val stroke = 30.dp
    val bubbleRadius = 118.dp

    Box(Modifier.fillMaxWidth().height(290.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ringRadius * 2 + stroke)) {
            val r = ringRadius.toPx()
            val st = stroke.toPx()
            val topLeft = Offset(center.x - r, center.y - r)
            val arcSize = Size(r * 2, r * 2)
            if (total <= 0) {
                drawCircle(K.Track, radius = r, style = Stroke(st))
            } else {
                var start = -90f
                slices.forEach { s ->
                    val sweep = (s.value / total * 360).toFloat()
                    drawArc(s.color, start, sweep, false, topLeft, arcSize, style = Stroke(st))
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, fontSize = 38.sp, fontWeight = FontWeight.Bold, color = K.Green)
            Text(centerBottom, fontSize = 14.sp, color = K.Muted)
        }
        if (total > 0) {
            var start = -90.0
            slices.forEach { s ->
                val sweep = s.value / total * 360
                if (sweep >= 14) {
                    val mid = Math.toRadians(start + sweep / 2)
                    Bubble(
                        s.emoji,
                        s.color,
                        38.dp,
                        Modifier
                            .offset(x = (bubbleRadius.value * cos(mid)).dp, y = (bubbleRadius.value * sin(mid)).dp)
                            .border(3.dp, K.Surface, CircleShape),
                    )
                }
                start += sweep
            }
        }
    }
}

// ================= Takvim =================

@Composable
private fun CalendarView(
    state: UiState,
    ledger: Ledger,
    m: YearMonth,
    onAddSub: () -> Unit,
    onSub: (Subscription) -> Unit,
) {
    val cur = state.data.currency
    val cash = ledger.cash
    val upcoming = ledger.upcoming(m)
    val income = ledger.income(m)
    val subs = ledger.activeSubs(m)

    WhiteCard {
        Row(Modifier.fillMaxWidth()) {
            TopStat("NAKİT", money(cash, cur, 0), K.Green, Alignment.Start, Modifier.weight(1f))
            TopStat("YAKLAŞAN", money(upcoming, cur, 0), K.Red, Alignment.CenterHorizontally, Modifier.weight(1f))
            TopStat("GELİR", money(income, cur, 0), K.GreenMid, Alignment.End, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        StripedBar(
            a = (cash - upcoming).coerceAtLeast(0.0),
            b = upcoming,
            c = (income - cash.coerceAtLeast(0.0)).coerceAtLeast(0.0),
        )
        Spacer(Modifier.height(16.dp))
        CalendarGrid(state, ledger, m)
    }

    WhiteCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Abonelikler & sabit giderler", modifier = Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onAddSub) { Text("+ Ekle", color = K.Gold, fontWeight = FontWeight.Bold) }
        }
        if (subs.isEmpty()) {
            Text(
                "Kira, Netflix, spor salonu gibi her ay tekrarlanan giderlerini ekle. Takvimde görünür ve bütçene otomatik eklenir.",
                color = K.Muted,
                fontSize = 14.sp,
            )
        }
        subs.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSub(s) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SubIcon(s, 50.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = K.Ink)
                    Text(
                        listOfNotNull(
                            "Ayın ${s.dayIn(m)}. günü",
                            s.accountId?.let { id -> state.data.accounts.find { it.id == id }?.name },
                            if (ledger.isPaid(s, m)) "ödendi" else null,
                        ).joinToString(" · "),
                        fontSize = 13.sp,
                        color = K.Muted,
                    )
                }
                Text("−${money(s.amount, s.currency.ifBlank { cur })}/ay", fontSize = 15.sp, color = K.Ink)
            }
            if (i < subs.lastIndex) HorizontalDivider(color = K.Track, modifier = Modifier.padding(start = 64.dp))
        }
    }
}

@Composable
private fun TopStat(label: String, value: String, color: Color, align: Alignment.Horizontal, modifier: Modifier) {
    Column(modifier, horizontalAlignment = align) {
        Text(label, color = color.copy(alpha = 0.85f), fontSize = 13.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun StripedBar(a: Double, b: Double, c: Double) {
    Canvas(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(50))) {
        val total = a + b + c
        val h = size.height
        if (total <= 0) {
            drawRect(K.GreenLight)
            return@Canvas
        }
        val w1 = (a / total * size.width).toFloat()
        val w2 = (b / total * size.width).toFloat()
        drawRect(K.Green, topLeft = Offset(0f, 0f), size = Size(w1, h))
        drawRect(K.PinkBg, topLeft = Offset(w1, 0f), size = Size(w2, h))
        clipRect(w1, 0f, w1 + w2, h) {
            val step = 10.dp.toPx()
            var x = w1 - h
            while (x < w1 + w2) {
                drawLine(K.PinkStripe, Offset(x, h), Offset(x + h, 0f), strokeWidth = 4.dp.toPx())
                x += step
            }
        }
        drawRect(K.GreenLight, topLeft = Offset(w1 + w2, 0f), size = Size(size.width - w1 - w2, h))
    }
}

@Composable
private fun CalendarGrid(state: UiState, ledger: Ledger, m: YearMonth) {
    val today = LocalDate.now()
    val offset = m.atDay(1).dayOfWeek.value - 1 // Pazartesi = 0
    val days = m.lengthOfMonth()
    val rows = (offset + days + 6) / 7
    val subsByDay = ledger.activeSubs(m).groupBy { it.dayIn(m) }
    val tx = ledger.transactionsIn(m)
    val incomeDays = tx.filter { it.type == TxType.INCOME }.map { it.date.dayOfMonth }.toSet()
    val expenseDays = tx.filter { it.type == TxType.EXPENSE }.map { it.date.dayOfMonth }.toSet()

    Row(Modifier.fillMaxWidth()) {
        listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz").forEach {
            Text(it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = K.Muted, fontSize = 13.sp)
        }
    }
    Spacer(Modifier.height(6.dp))
    for (r in 0 until rows) {
        Row(Modifier.fillMaxWidth()) {
            for (col in 0 until 7) {
                val day = r * 7 + col - offset + 1
                Box(Modifier.weight(1f).aspectRatio(0.8f).padding(2.dp)) {
                    if (day in 1..days) {
                        val subsToday = subsByDay[day].orEmpty()
                        val isToday = m.atDay(day) == today
                        val bg = when {
                            subsToday.isNotEmpty() -> K.PinkBg
                            day in incomeDays -> K.GreenBg
                            isToday -> K.GoldBg
                            else -> Color.Transparent
                        }
                        Column(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .then(if (isToday) Modifier.border(2.dp, K.Gold, RoundedCornerShape(10.dp)) else Modifier)
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("$day", fontSize = 13.sp, color = K.Ink, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal)
                            Spacer(Modifier.height(2.dp))
                            when {
                                subsToday.isNotEmpty() -> SubIcon(subsToday.first(), 26.dp)
                                day in incomeDays -> Text("💵", fontSize = 14.sp)
                                day in expenseDays -> Box(Modifier.size(6.dp).clip(CircleShape).background(K.Red.copy(alpha = 0.6f)))
                            }
                        }
                    }
                }
            }
        }
    }
}
