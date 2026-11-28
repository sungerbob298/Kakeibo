package com.kakeibo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Account
import com.kakeibo.app.data.AccountKind
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.Transaction
import com.kakeibo.app.data.TxType
import com.kakeibo.app.ui.theme.K
import kotlin.math.abs

@Composable
fun ActivityScreen(
    state: UiState,
    ledger: Ledger,
    onAdd: (TxType) -> Unit,
    onTransfer: () -> Unit,
    onTxClick: (Transaction) -> Unit,
    onProfile: () -> Unit,
    onAccount: (Account?) -> Unit,
) {
    val cur = state.data.currency
    val accounts = state.data.accounts
    val accountNames = accounts.associate { it.id to it.name }
    val txs = state.data.transactions.sortedWith(
        compareByDescending<Transaction> { it.date }.thenByDescending { it.id },
    )
    val groups = txs.groupBy { it.date }
    val white = Modifier.fillMaxWidth().background(K.Surface).padding(horizontal = 16.dp)

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().statusBarsPadding()) {
                ProfileAvatar(
                    state.data.profile,
                    46.dp,
                    Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 8.dp),
                    onClick = onProfile,
                )
                Column(
                    Modifier.fillMaxWidth().padding(top = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Bakiye", color = K.Ink, fontSize = 17.sp)
                    Text(
                        money(ledger.cash, cur, 0),
                        fontSize = 50.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (ledger.cash < 0) K.Red else K.Ink,
                    )
                    if (ledger.goalsSaved > 0) {
                        Text("Hedeflerde: ${money(ledger.goalsSaved, cur, 0)}", color = K.Muted, fontSize = 14.sp)
                    }
                }
            }
        }

        item {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val tiles: List<Account?> = accounts + listOf<Account?>(null)
                tiles.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { a ->
                            if (a != null) {
                                BankCard(
                                    name = a.name,
                                    palette = a.palette,
                                    network = a.network,
                                    balances = ledger.balances(a).map { (c, v) -> money(v, c) },
                                    modifier = Modifier.weight(1f),
                                    cash = a.kind == AccountKind.CASH,
                                    onClick = { onAccount(a) },
                                )
                            } else {
                                AddCardTile(Modifier.weight(1f)) { onAccount(null) }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 26.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ActionButton("↗", "Gider", K.Red, K.PinkBg) { onAdd(TxType.EXPENSE) }
                ActionButton("↘", "Gelir", K.Green, K.GreenBg) { onAdd(TxType.INCOME) }
                ActionButton("⇄", "Hedefe aktar", K.Gold, K.GoldBg, onTransfer)
            }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(K.Surface)
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 6.dp),
            ) {
                Text("İşlemler", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = K.Ink)
            }
        }

        if (groups.isEmpty()) {
            item {
                Box(white.padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "Henüz işlem yok.\nYukarıdan gider ya da gelir ekleyebilirsin.",
                        color = K.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        groups.forEach { (date, list) ->
            item(key = "h$date") {
                val net = list.sumOf {
                    val v = ledger.conv(it.amount, it.currency)
                    if (it.type == TxType.INCOME) v else -v
                }
                Row(white.padding(top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dayLabel(date), color = K.Muted, fontSize = 15.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        (if (net >= 0) "+" else "−") + money(abs(net), cur, 0),
                        color = if (net >= 0) K.Green else K.Red,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (net >= 0) K.GreenBg else K.PinkBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            items(list, key = { it.id }) { tx ->
                Box(white.padding(vertical = 4.dp)) {
                    TxRow(tx, cur, tx.accountId?.let { accountNames[it] }) { onTxClick(tx) }
                }
            }
        }

        item {
            Box(Modifier.fillParentMaxHeight(0.35f).fillMaxWidth().background(K.Surface))
        }
    }
}

@Composable
private fun ActionButton(symbol: String, label: String, color: Color, bg: Color, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(68.dp).shadow(8.dp, CircleShape, ambientColor = color, spotColor = color).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Text(symbol, color = color, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = K.Ink, fontSize = 15.sp)
    }
}

@Composable
private fun AddCardTile(modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .aspectRatio(1.6f)
            .clip(shape)
            .border(2.dp, K.Gold.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("+  Kart / nakit ekle", color = K.Gold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun TxRow(tx: Transaction, cur: String, accountName: String?, onClick: () -> Unit) {
    val (bg, emoji, color) = when (tx.type) {
        TxType.INCOME -> Triple(K.GreenBg, "💵", K.Green)
        TxType.EXPENSE -> Triple(K.PinkBg, tx.category.emoji, K.Red)
        TxType.SAVE -> Triple(K.GoldBg, "🎯", K.Gold)
    }
    val title = when (tx.type) {
        TxType.INCOME -> tx.note.ifBlank { "Gelir" }
        TxType.EXPENSE -> tx.note.ifBlank { tx.category.title }
        TxType.SAVE -> if (tx.amount >= 0) "Hedefe: ${tx.note}" else "Hedeften: ${tx.note}"
    }
    val subtitle = listOfNotNull(
        when (tx.type) {
            TxType.INCOME -> "Gelir"
            TxType.EXPENSE -> tx.category.title
            TxType.SAVE -> "Birikim"
        },
        accountName,
    ).joinToString(" · ")
    val minus = when (tx.type) {
        TxType.INCOME -> false
        TxType.EXPENSE -> true
        TxType.SAVE -> tx.amount >= 0
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Bubble(emoji, K.Surface, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = K.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, fontSize = 13.sp, color = K.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            (if (minus) "− " else "+ ") + money(abs(tx.amount), tx.currency.ifBlank { cur }),
            color = color,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(K.Surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
