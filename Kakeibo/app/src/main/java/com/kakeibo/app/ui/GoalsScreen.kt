package com.kakeibo.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Goal
import com.kakeibo.app.ui.theme.K
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Fotoğraf seçilmemiş hedefler için hazır arka planlar. */
val goalThemes: List<List<Color>> = listOf(
    listOf(Color(0xFF4FA3E0), Color(0xFF7FD3E6), Color(0xFF3CC2C9), Color(0xFFE9D8B4)), // Okyanus
    listOf(Color(0xFF2B1B5A), Color(0xFFB24A7E), Color(0xFFF28C4B), Color(0xFFF6C66B)), // Gün batımı
    listOf(Color(0xFF1E4D3A), Color(0xFF3D7A55), Color(0xFF8DB86B)), // Orman
    listOf(Color(0xFF0F1C3F), Color(0xFF283E7A), Color(0xFF6C5BA8)), // Gece
    listOf(Color(0xFFE8A7B8), Color(0xFFC79BD8), Color(0xFF8FA8E8)), // Lavanta
)

private val textShadow = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 10f))

@Composable
fun GoalsScreen(state: UiState, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val cur = state.data.currency
    val goals = state.data.goals

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Hedefler", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                if (goals.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Toplam ${money(goals.sumOf { it.saved }, cur, 0)} / ${money(goals.sumOf { it.target }, cur, 0)}",
                        color = K.Muted,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                WhiteCard {
                    Text("Henüz hedefin yok", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tatil, yeni bir telefon ya da acil durum fonu… Bir hedef ekle, " +
                            "biriktirdikçe ilerlemesini gör.",
                        color = K.Muted,
                    )
                }
            }
        }

        items(goals, key = { it.id }) { g ->
            GoalCard(g, cur) { onOpen(g.id) }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, K.Gold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                Text("+  Yeni hedef", color = K.Gold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun GoalCard(g: Goal, cur: String, onClick: () -> Unit) {
    val image = rememberGoalImage(g.imagePath)
    val shape = RoundedCornerShape(26.dp)

    Box(
        Modifier
            .fillMaxWidth()
            .height(460.dp)
            .shadow(10.dp, shape)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        if (image != null) {
            Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            GoalThemeBackground(g.theme, g.emoji)
        }
        // Yazıların okunması için hafif karartma
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent, Color.Black.copy(alpha = 0.32f)),
                ),
            ),
        )

        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            Text(g.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, style = textShadow, textAlign = TextAlign.Center)
            Text(money(g.target, cur, 0), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, style = textShadow)
            g.deadline?.let { dl ->
                Spacer(Modifier.height(6.dp))
                Text("Hedef tarihi", color = Color.White.copy(alpha = 0.9f), fontSize = 16.sp, style = textShadow)
                Text(monthLong(dl), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, style = textShadow)
            }

            Spacer(Modifier.weight(1f))

            Text(
                "%${(g.progress * 100).roundToInt()}",
                color = K.Yellow,
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                style = textShadow,
            )
            Spacer(Modifier.height(8.dp))
            LinearBar(g.progress, K.Yellow, height = 22.dp, track = Color.White.copy(alpha = 0.35f))

            val perMonth = monthlyNeed(g)
            if (perMonth != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Ayda ${money(perMonth, cur, 0)} biriktirirsen yetişir",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    style = textShadow,
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.30f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassStat("BİRİKEN", money(g.saved, cur, 0), Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(44.dp).background(Color.White.copy(alpha = 0.35f)))
                GlassStat("KALAN", money(g.left, cur, 0), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GlassStat(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

private fun monthlyNeed(g: Goal): Double? {
    val dl = g.deadline ?: return null
    if (g.left <= 0) return null
    val months = ChronoUnit.MONTHS.between(YearMonth.now(), dl) + 1
    if (months <= 0) return null
    return g.left / months
}

@Composable
fun GoalThemeBackground(theme: Int, emoji: String) {
    val colors = goalThemes[theme.coerceIn(0, goalThemes.lastIndex)]
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(colors)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.22f), radius = size.width * 0.16f, center = Offset(size.width * 0.78f, size.height * 0.16f))
            drawCircle(Color.White.copy(alpha = 0.08f), radius = size.width * 0.55f, center = Offset(size.width * 0.1f, size.height * 1.05f))
        }
        Text(emoji, fontSize = 150.sp, modifier = Modifier.alpha(0.35f))
    }
}

@Composable
fun rememberGoalImage(path: String?): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = if (path == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    return bitmap
}
