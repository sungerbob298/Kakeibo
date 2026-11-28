package com.kakeibo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.Pillar
import com.kakeibo.app.ui.theme.K

@Composable
fun KakeiboScreen(
    state: UiState,
    ledger: Ledger,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSave: (Double, String, String) -> Unit,
) {
    val cur = state.data.currency
    val m = state.month
    val p = state.plan
    val income = ledger.income(m)
    val expenses = ledger.expenses(m)
    val actual = income - expenses

    var goalText by remember(m, p.savingsGoal) { mutableStateOf(p.savingsGoal.asInput()) }
    var improve by remember(m, p.improve) { mutableStateOf(p.improve) }
    var nextGoal by remember(m, p.nextGoal) { mutableStateOf(p.nextGoal) }
    val goal = goalText.toAmount()
    val isSaved = goal == p.savingsGoal && improve == p.improve && nextGoal == p.nextGoal

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        MonthBar(m, onPrev, onNext)
        Text(
            "Kakeibo her ayı dört soruyla kapatır. Harcamalarını dört sütuna ayırıp nereye gittiğini görürsün.",
            color = K.Muted,
            fontSize = 14.sp,
        )

        WhiteCard {
            Text("Dört sütun", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Pillar.entries.forEach { pl ->
                val v = ledger.spentBy(pl, m)
                val share = if (expenses > 0) (v / expenses).toFloat() else 0f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(pl.color)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pl.title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(pl.hint, fontSize = 12.sp, color = K.Muted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(money(v, cur, 0), fontWeight = FontWeight.SemiBold)
                        Text("%${(share * 100).toInt()}", fontSize = 12.sp, color = K.Muted)
                    }
                }
                LinearBar(share, Color(pl.color), Modifier.padding(top = 6.dp, bottom = 14.dp))
            }
        }

        Question(1, "Ne kadar paran var?") {
            Text(money(income, cur), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Bu ay eklediğin gelirler", fontSize = 13.sp, color = K.Muted)
        }
        Question(2, "Ne kadar biriktirmek istiyorsun?") {
            AmountField("Birikim hedefi ($cur)", goalText, { goalText = it })
        }
        Question(3, "Ne kadar harcıyorsun?") {
            Text(money(expenses, cur), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Sabit giderler dahil", fontSize = 13.sp, color = K.Muted)
        }
        Question(4, "Nasıl daha iyi yapabilirsin?") {
            OutlinedTextField(
                value = improve,
                onValueChange = { improve = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Örn: Dışarıda yemeği haftada bire indir") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp),
            )
        }

        WhiteCard {
            Text("Sonuç", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row { Text("Gerçek birikim", Modifier.weight(1f), color = K.Muted); Text(money(actual, cur), fontWeight = FontWeight.Bold) }
            Row { Text("Hedef", Modifier.weight(1f), color = K.Muted); Text(money(goal ?: 0.0, cur)) }
            Spacer(Modifier.height(8.dp))
            val g = goal ?: 0.0
            val diff = actual - g
            Text(
                when {
                    income <= 0 -> "Bu ay için henüz gelir eklenmedi."
                    g <= 0 -> "Bir birikim hedefi belirle."
                    diff >= 0 -> "Hedefine ulaşıyorsun 🎉  (+${money(diff, cur)})"
                    else -> "Hedefinin ${money(-diff, cur)} gerisindesin."
                },
                color = if (income > 0 && g > 0 && diff < 0) K.Red else K.Green,
                fontWeight = FontWeight.SemiBold,
            )
        }

        OutlinedTextField(
            value = nextGoal,
            onValueChange = { nextGoal = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Gelecek ay için tek bir hedef") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
        )
        Button(
            onClick = { onSave(goal ?: 0.0, improve.trim(), nextGoal.trim()) },
            enabled = !isSaved && goal != null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = K.Gold),
        ) {
            Text(if (isSaved) "Kaydedildi" else "Kaydet", fontSize = 16.sp)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Question(n: Int, q: String, content: @Composable ColumnScope.() -> Unit) {
    WhiteCard {
        Text("$n. $q", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
