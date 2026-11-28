package com.kakeibo.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.Account
import com.kakeibo.app.data.Category
import com.kakeibo.app.data.Goal
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.Subscription
import com.kakeibo.app.data.TxType
import com.kakeibo.app.data.AccountKind
import com.kakeibo.app.data.CURRENCIES
import com.kakeibo.app.data.symbolOf
import kotlin.math.abs
import com.kakeibo.app.ui.theme.K
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun AppDialogs(
    dialog: DialogState?,
    state: UiState,
    ledger: Ledger,
    vm: KakeiboViewModel,
    open: (DialogState?) -> Unit,
) {
    val cur = state.data.currency
    val close = { open(null) }
    var pickFor by remember { mutableStateOf<Long?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = pickFor
        if (uri != null && id != null) vm.setGoalImage(id, uri)
        pickFor = null
    }

    when (dialog) {
        null -> Unit

        is DialogState.AddTx -> TxDialog(dialog.type, cur, state.data.accounts, close) { type, amount, cat, note, date, acc, c ->
            vm.addTransaction(type, amount, cat, note, date, acc, c)
            close()
        }

        is DialogState.TxDetail -> {
            val tx = dialog.tx
            val income = tx.type == TxType.INCOME
            val save = tx.type == TxType.SAVE
            KDialog(
                title = when {
                    save -> "Hedef aktarımı: ${tx.note}"
                    income -> tx.note.ifBlank { "Gelir" }
                    else -> tx.note.ifBlank { tx.category.title }
                },
                onDismiss = close,
                confirm = { TextButton(onClick = close) { Text("Kapat") } },
                dismiss = {
                    TextButton(onClick = { vm.deleteTransaction(tx.id); close() }) { Text("Sil", color = K.Red) }
                },
            ) {
                Text(
                    (if (income || (save && tx.amount < 0)) "+ " else "− ") + money(abs(tx.amount), tx.currency.ifBlank { cur }),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (income) K.Green else if (save) K.Gold else K.Red,
                )
                Text(dayLabel(tx.date), color = K.Muted)
                tx.accountId?.let { id -> state.data.accounts.find { it.id == id } }?.let { Text("💳 ${it.name}", color = K.Muted) }
                if (save) Text("Silersen para karta geri döner, hedeften düşülür.", color = K.Muted, fontSize = 13.sp)
                if (tx.type == TxType.EXPENSE) Text("${tx.category.emoji} ${tx.category.title} · ${tx.category.pillar.title}", color = K.Muted)
            }
        }

        DialogState.Transfer -> TransferDialog(state.data.goals, state.data.accounts, ledger, cur, close) { id, amount, c, acc ->
            vm.moveToGoal(id, amount, c, acc)
            close()
        }

        is DialogState.EditSub -> SubDialog(
            sub = dialog.sub,
            month = state.month,
            cur = cur,
            accounts = state.data.accounts,
            onDismiss = close,
            onSave = { vm.saveSubscription(it); close() },
            onDelete = { vm.deleteSubscription(it); close() },
        )

        is DialogState.Limit -> LimitDialog(dialog.category, state.data.limits[dialog.category], cur, close) {
            vm.setLimit(dialog.category, it)
            close()
        }

        is DialogState.EditGoal -> GoalEditDialog(dialog.goal, cur, close) {
            vm.saveGoal(it)
            close()
        }

        is DialogState.GoalActions -> {
            val g = state.data.goals.find { it.id == dialog.goalId }
            if (g != null) {
                GoalActionsDialog(
                    g = g,
                    accounts = state.data.accounts,
                    ledger = ledger,
                    cur = cur,
                    onDismiss = close,
                    onMove = { delta, c, acc -> vm.moveToGoal(g.id, delta, c, acc); close() },
                    onEdit = { open(DialogState.EditGoal(g)) },
                    onPickPhoto = {
                        pickFor = g.id
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        close()
                    },
                    onRemovePhoto = { vm.removeGoalImage(g.id); close() },
                    onDelete = { vm.deleteGoal(g.id); close() },
                )
            }
        }

        is DialogState.EditAccount -> AccountDialog(
            account = dialog.account,
            cur = cur,
            onDismiss = close,
            onSave = { vm.saveAccount(it); close() },
            onDelete = { vm.deleteAccount(it); close() },
        )
    }
}

// ---------- Ortak diyalog kabuğu ----------

@Composable
private fun KDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: @Composable () -> Unit,
    dismiss: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.Cream,
        shape = RoundedCornerShape(28.dp),
        title = {
            if (titleContent != null) titleContent() else Text(title, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        },
        confirmButton = confirm,
        dismissButton = dismiss,
    )
}

// ---------- Gider / gelir ekle ----------

@Composable
private fun TxDialog(
    initialType: TxType,
    cur: String,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (TxType, Double, Category, String, LocalDate, Long?, String) -> Unit,
) {
    var account by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var currency by remember { mutableStateOf(accountCurrencies(accounts.firstOrNull(), cur).first()) }
    var type by remember { mutableStateOf(initialType) }
    var amount by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(Category.GROCERIES) }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    val value = amount.toAmount()?.takeIf { it > 0 }

    KDialog(
        title = "",
        titleContent = {
            Segmented(listOf("Gider", "Gelir"), type.ordinal, { type = TxType.entries[it] }, Modifier.fillMaxWidth())
        },
        onDismiss = onDismiss,
        confirm = {
            TextButton(enabled = value != null, onClick = { value?.let { onSave(type, it, cat, note.trim(), date, account, currency) } }) {
                Text("Kaydet", fontWeight = FontWeight.Bold)
            }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text("İptal") } },
    ) {
        AmountField("Tutar (${symbolOf(currency)})", amount, { amount = it })
        AccountPicker(accounts, account, { id ->
            account = id
            currency = accountCurrencies(accounts.find { it.id == id }, cur).first()
        })
        CurrencyChips(accountCurrencies(accounts.find { it.id == account }, cur), currency) { currency = it }
        if (type == TxType.EXPENSE) {
            CategoryPicker(cat) { cat = it }
            Text("${cat.title} → ${cat.pillar.title}", fontSize = 12.sp, color = K.Muted)
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(if (type == TxType.EXPENSE) "Açıklama (ör. Lidl)" else "Açıklama (ör. Burs, maaş)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        )
        DateStepper(date) { date = it }
    }
}

// ---------- Hedefe aktar ----------

@Composable
private fun TransferDialog(
    goals: List<Goal>,
    accounts: List<Account>,
    ledger: Ledger,
    cur: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, Double, String, Long?) -> Unit,
) {
    var account by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var currency by remember { mutableStateOf(accountCurrencies(accounts.firstOrNull(), cur).first()) }
    var selected by remember { mutableStateOf(goals.firstOrNull()?.id) }
    var amount by remember { mutableStateOf("") }
    val value = amount.toAmount()?.takeIf { it > 0 }

    KDialog(
        title = "Hedefe aktar",
        onDismiss = onDismiss,
        confirm = {
            TextButton(
                enabled = value != null && selected != null,
                onClick = { val id = selected; if (value != null && id != null) onConfirm(id, value, currency, account) },
            ) { Text("Aktar", fontWeight = FontWeight.Bold) }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text("İptal") } },
    ) {
        if (goals.isEmpty()) {
            Text("Önce Hedefler sekmesinden bir hedef oluştur.", color = K.Muted)
        } else {
            goals.forEach { g ->
                val sel = g.id == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) K.Gold.copy(alpha = 0.15f) else K.Surface)
                        .clickable { selected = g.id }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(g.emoji, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.name, fontWeight = FontWeight.SemiBold)
                        Text("${money(g.saved, cur, 0)} / ${money(g.target, cur, 0)}", fontSize = 12.sp, color = K.Muted)
                    }
                    RadioButton(selected = sel, onClick = { selected = g.id })
                }
            }
            AccountPicker(accounts, account, { id ->
                account = id
                currency = accountCurrencies(accounts.find { it.id == id }, cur).first()
            })
            CurrencyChips(accountCurrencies(accounts.find { it.id == account }, cur), currency) { currency = it }
            Text(sourceLabel(accounts, account, ledger, cur), color = K.Muted, fontSize = 13.sp)
            AmountField("Tutar (${symbolOf(currency)})", amount, { amount = it })
        }
    }
}

private fun sourceLabel(accounts: List<Account>, account: Long?, ledger: Ledger, cur: String): String {
    val a = accounts.find { it.id == account }
    return if (a != null) {
        "${a.name} bakiyesi: " + ledger.balances(a).entries.joinToString(" · ") { money(it.value, it.key) }
    } else {
        "Toplam bakiye: ${money(ledger.cash, cur)}"
    }
}

/** Bir hesabın dövizleri (hesap yoksa ana para birimi). */
fun accountCurrencies(a: Account?, main: String): List<String> =
    a?.opening?.keys?.toList()?.takeIf { it.isNotEmpty() } ?: listOf(main)

// ---------- Abonelik / sabit gider ----------

private val subEmojis = listOf("🏠", "📺", "🎵", "☁️", "💪", "📱", "🌐", "🚗", "🎮", "📰", "💡")

@Composable
private fun SubDialog(
    sub: Subscription?,
    month: YearMonth,
    cur: String,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (Subscription) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var name by remember { mutableStateOf(sub?.name ?: "") }
    // "" = adın baş harfi (logo gibi)
    var emoji by remember { mutableStateOf(sub?.emoji ?: "") }
    var color by remember { mutableStateOf(sub?.color ?: accentColors.first()) }
    var amount by remember { mutableStateOf(sub?.amount?.asInput() ?: "") }
    // İlk ödeme tarihi: gün = her ayın ödeme günü, ay = başlangıç ayı
    var firstDate by remember {
        mutableStateOf(
            sub?.let { it.since.atDay(it.dayIn(it.since)) }
                ?: month.atDay(LocalDate.now().dayOfMonth.coerceAtMost(month.lengthOfMonth())),
        )
    }
    var showCalendar by remember { mutableStateOf(false) }
    var cat by remember { mutableStateOf(sub?.category ?: Category.FUN) }
    var account by remember { mutableStateOf(sub?.accountId ?: accounts.firstOrNull()?.id) }
    var currency by remember {
        mutableStateOf(sub?.currency?.ifBlank { cur } ?: accountCurrencies(accounts.find { it.id == account }, cur).first())
    }
    val value = amount.toAmount()?.takeIf { it > 0 }
    val valid = value != null && name.isNotBlank()
    val previewLabel = emoji.ifBlank { name.trim().take(1).uppercase().ifBlank { "?" } }

    KDialog(
        title = if (sub == null) "Yeni sabit gider" else "Sabit gideri düzenle",
        onDismiss = onDismiss,
        confirm = {
            TextButton(enabled = valid, onClick = {
                if (value != null) {
                    onSave(
                        Subscription(
                            id = sub?.id ?: 0L,
                            name = name.trim(),
                            emoji = emoji,
                            amount = value,
                            day = firstDate.dayOfMonth,
                            category = cat,
                            since = YearMonth.from(firstDate),
                            color = color,
                            accountId = account,
                            currency = currency,
                        ),
                    )
                }
            }) { Text("Kaydet", fontWeight = FontWeight.Bold) }
        },
        dismiss = {
            Row {
                if (sub != null) TextButton(onClick = { onDelete(sub.id) }) { Text("Sil", color = K.Red) }
                TextButton(onClick = onDismiss) { Text("İptal") }
            }
        },
    ) {
        // Önizleme
        Row(verticalAlignment = Alignment.CenterVertically) {
            SubIcon(previewLabel, Color(color), 52.dp, emoji.isBlank())
            Spacer(Modifier.width(12.dp))
            Column {
                Text(name.ifBlank { "Ad" }, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("−${money(value ?: 0.0, currency)}/ay", color = K.Muted, fontSize = 13.sp)
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Ad (ör. Netflix, Spotify, kira)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        )
        Text("Renk", fontWeight = FontWeight.SemiBold)
        ColorRow(accentColors.map { Color(it) }, accentColors.indexOf(color)) { color = accentColors[it] }
        Text("Simge", fontWeight = FontWeight.SemiBold)
        EmojiRow(listOf("") + subEmojis, emoji, letter = name.trim().take(1).uppercase().ifBlank { "A" }) { emoji = it }
        AmountField("Aylık tutar (${symbolOf(currency)})", amount, { amount = it })
        AccountPicker(accounts, account, { id ->
            account = id
            currency = accountCurrencies(accounts.find { it.id == id }, cur).first()
        })
        CurrencyChips(accountCurrencies(accounts.find { it.id == account }, cur), currency) { currency = it }

        // Ödeme tarihi: dokununca küçük takvim açılır
        Text("İlk ödeme tarihi", fontWeight = FontWeight.SemiBold)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(K.Surface)
                .clickable { showCalendar = true }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("📅", fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    firstDate.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", TR)),
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Her ayın ${firstDate.dayOfMonth}. günü tekrarlanır", fontSize = 12.sp, color = K.Muted)
            }
            Text("Değiştir", color = K.Gold, fontWeight = FontWeight.SemiBold)
        }
        Text("Kategori", fontWeight = FontWeight.SemiBold)
        CategoryPicker(cat) { cat = it }
    }

    if (showCalendar) {
        MiniCalendarDialog(firstDate, onDismiss = { showCalendar = false }) {
            firstDate = it
            showCalendar = false
        }
    }
}

// ---------- Kart / nakit ekle, düzenle ----------

private val networks = listOf("", "VISA", "Mastercard", "Maestro", "Troy", "Amex")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDialog(
    account: Account?,
    cur: String,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var kind by remember { mutableStateOf(account?.kind ?: AccountKind.CARD) }
    var name by remember { mutableStateOf(account?.name ?: "") }
    var palette by remember { mutableIntStateOf(account?.palette ?: 0) }
    var network by remember { mutableStateOf(account?.network ?: "VISA") }
    // Döviz → bakiye metni. Sıra korunur.
    val rows = remember {
        mutableStateListOf<Pair<String, String>>().apply {
            val opening = account?.opening.orEmpty()
            if (opening.isEmpty()) add(cur to "") else opening.forEach { (c, v) -> add(c to v.asInput()) }
        }
    }
    var addMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsed = rows.map { (c, t) -> c to t.toAmount() }
    val valid = parsed.all { it.second != null } && (kind == AccountKind.CASH || name.isNotBlank())
    val finalName = name.trim().ifBlank { if (kind == AccountKind.CASH) "Nakit" else "" }
    val isCash = kind == AccountKind.CASH

    KDialog(
        title = if (account == null) "Yeni hesap" else "Hesabı düzenle",
        onDismiss = onDismiss,
        confirm = {
            TextButton(enabled = valid, onClick = {
                val opening = LinkedHashMap<String, Double>()
                parsed.forEach { (c, v) -> opening[c] = v ?: 0.0 }
                onSave(
                    Account(
                        id = account?.id ?: 0L,
                        name = finalName,
                        kind = kind,
                        palette = palette,
                        network = if (isCash) "" else network,
                        opening = opening,
                    ),
                )
            }) { Text("Kaydet", fontWeight = FontWeight.Bold) }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text("İptal") } },
    ) {
        Segmented(
            listOf("💳  Kart", "💵  Nakit"),
            if (isCash) 1 else 0,
            {
                kind = if (it == 1) AccountKind.CASH else AccountKind.CARD
                if (it == 1 && account == null && palette == 0) palette = 3
            },
            Modifier.fillMaxWidth(),
        )

        BankCard(
            name = finalName.ifBlank { "Kart adı" },
            palette = palette,
            network = network,
            balances = parsed.map { (c, v) -> money(v ?: 0.0, c) },
            modifier = Modifier.fillMaxWidth(0.8f).align(Alignment.CenterHorizontally),
            cash = isCash,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(20) },
            label = { Text(if (isCash) "Ad (ör. Cüzdan, Kumbara)" else "Kart / banka adı") },
            placeholder = { if (isCash) Text("Nakit") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        )

        Text("Renk", fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cardPalettes.forEachIndexed { i, (c1, c2) ->
                Box(
                    Modifier
                        .size(width = 48.dp, height = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(c1, c2)))
                        .then(if (i == palette) Modifier.border(3.dp, K.Ink, RoundedCornerShape(8.dp)) else Modifier)
                        .clickable { palette = i },
                )
            }
        }

        if (!isCash) {
            Text("Kart türü", fontWeight = FontWeight.SemiBold)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                networks.forEach { n ->
                    FilterChip(
                        selected = network == n,
                        onClick = { network = n },
                        label = { Text(n.ifBlank { "Yok" }) },
                    )
                }
            }
        }

        Text(if (account == null) "Şu anki bakiye" else "Başlangıç bakiyesi", fontWeight = FontWeight.SemiBold)
        rows.forEachIndexed { i, (code, text) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                AmountField(
                    "${symbolOf(code)}  $code",
                    text,
                    { rows[i] = code to it },
                    Modifier.weight(1f),
                )
                if (rows.size > 1) {
                    TextButton(onClick = { rows.removeAt(i) }) { Text("✕", color = K.Muted) }
                }
            }
        }
        val unused = CURRENCIES.filter { c -> rows.none { it.first == c.code } }
        if (unused.isNotEmpty()) {
            Box {
                TextButton(onClick = { addMenu = true }) { Text("+ Döviz ekle", color = K.Gold, fontWeight = FontWeight.Bold) }
                DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                    unused.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${c.symbol}  ${c.code} · ${c.title}") },
                            onClick = {
                                rows.add(c.code to "")
                                addMenu = false
                            },
                        )
                    }
                }
            }
        }
        Text(
            "Bu hesaptan yaptığın harcama ve gelirler bakiyeye otomatik yansır. " +
                "Dövizlerin toplam karşılığı Profil → Döviz kurları'ndan ayarlanır.",
            fontSize = 12.sp,
            color = K.Muted,
        )

        if (account != null) {
            if (!confirmDelete) {
                TextButton(onClick = { confirmDelete = true }) { Text("🗑️  Hesabı sil", color = K.Red) }
            } else {
                Text("Hesap silinir, geçmiş işlemler kalır.", color = K.Red, fontSize = 13.sp)
                Row {
                    TextButton(onClick = { onDelete(account.id) }) { Text("Evet, sil", color = K.Red, fontWeight = FontWeight.Bold) }
                    TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
                }
            }
        }
    }
}

@Composable
private fun EmojiRow(
    options: List<String>,
    selected: String,
    letter: String = "",
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { e ->
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (e == selected) K.Gold.copy(alpha = 0.22f) else K.Surface)
                            .clickable { onSelect(e) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (e.isEmpty()) {
                            Text(letter, fontSize = 20.sp, fontWeight = FontWeight.Black, color = K.Ink)
                        } else {
                            Text(e, fontSize = 20.sp)
                        }
                    }
                }
                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------- Kategori limiti ----------

@Composable
private fun LimitDialog(
    category: Category,
    current: Double?,
    cur: String,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit,
) {
    var amount by remember { mutableStateOf(current?.asInput() ?: "") }
    val value = amount.toAmount()

    KDialog(
        title = "${category.emoji}  ${category.title} limiti",
        onDismiss = onDismiss,
        confirm = {
            TextButton(enabled = value != null, onClick = { onSave(value?.takeIf { it > 0 }) }) {
                Text("Kaydet", fontWeight = FontWeight.Bold)
            }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text("İptal") } },
    ) {
        Text("Bu kategoride ayda en fazla ne kadar harcamak istiyorsun? Boş bırakırsan limit kaldırılır.", color = K.Muted)
        AmountField("Aylık limit ($cur)", amount, { amount = it })
    }
}

// ---------- Hedef oluştur / düzenle ----------

private val goalEmojis = listOf("🏝️", "✈️", "🏠", "🚗", "💻", "📱", "🎓", "💍", "🎸", "🐶", "🏔️", "💰")

@Composable
private fun GoalEditDialog(goal: Goal?, cur: String, onDismiss: () -> Unit, onSave: (Goal) -> Unit) {
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var emoji by remember { mutableStateOf(goal?.emoji ?: "🏝️") }
    var target by remember { mutableStateOf(goal?.target?.asInput() ?: "") }
    var hasDeadline by remember { mutableStateOf(goal?.deadline != null) }
    var deadline by remember { mutableStateOf(goal?.deadline ?: YearMonth.now().plusMonths(6)) }
    var theme by remember { mutableIntStateOf(goal?.theme ?: 0) }
    val value = target.toAmount()?.takeIf { it > 0 }
    val valid = value != null && name.isNotBlank()

    KDialog(
        title = if (goal == null) "Yeni hedef" else "Hedefi düzenle",
        onDismiss = onDismiss,
        confirm = {
            TextButton(enabled = valid, onClick = {
                if (value != null) {
                    val base = goal ?: Goal(id = 0L, name = "", emoji = emoji, target = 0.0)
                    onSave(
                        base.copy(
                            name = name.trim(),
                            emoji = emoji,
                            target = value,
                            deadline = if (hasDeadline) deadline else null,
                            theme = theme,
                        ),
                    )
                }
            }) { Text("Kaydet", fontWeight = FontWeight.Bold) }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text("İptal") } },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Hedef adı (ör. Tatil)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        )
        EmojiRow(goalEmojis, emoji) { emoji = it }
        AmountField("Hedef tutar ($cur)", target, { target = it })

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hedef tarihi", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(
                checked = hasDeadline,
                onCheckedChange = { hasDeadline = it },
                colors = SwitchDefaults.colors(checkedTrackColor = K.Gold),
            )
        }
        if (hasDeadline) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (deadline.isAfter(YearMonth.now())) deadline = deadline.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki ay")
                }
                Text(monthLong(deadline), modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                IconButton(onClick = { deadline = deadline.plusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki ay")
                }
            }
        }

        Text("Arka plan", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            goalThemes.forEachIndexed { i, colors ->
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(colors))
                        .then(if (i == theme) Modifier.border(3.dp, K.Ink, CircleShape) else Modifier)
                        .clickable { theme = i },
                )
            }
        }
        Text("Kendi fotoğrafını hedef kartına dokunarak ekleyebilirsin.", fontSize = 12.sp, color = K.Muted)
    }
}

// ---------- Hedef işlemleri ----------

@Composable
private fun GoalActionsDialog(
    g: Goal,
    accounts: List<Account>,
    ledger: Ledger,
    cur: String,
    onDismiss: () -> Unit,
    onMove: (Double, String, Long?) -> Unit,
    onEdit: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onDelete: () -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var account by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var currency by remember { mutableStateOf(accountCurrencies(accounts.firstOrNull(), cur).first()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val value = amount.toAmount()?.takeIf { it > 0 }

    KDialog(
        title = "${g.emoji}  ${g.name}",
        onDismiss = onDismiss,
        confirm = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    ) {
        Text("${money(g.saved, cur)} / ${money(g.target, cur)}", fontWeight = FontWeight.SemiBold)
        LinearBar(g.progress, K.Gold, height = 10.dp)
        AccountPicker(accounts, account, { id ->
            account = id
            currency = accountCurrencies(accounts.find { it.id == id }, cur).first()
        })
        CurrencyChips(accountCurrencies(accounts.find { it.id == account }, cur), currency) { currency = it }
        Text(sourceLabel(accounts, account, ledger, cur), fontSize = 13.sp, color = K.Muted)
        AmountField("Tutar (${symbolOf(currency)})", amount, { amount = it })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { value?.let { onMove(it, currency, account) } },
                enabled = value != null,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = K.Green),
            ) { Text("+ Biriktir") }
            OutlinedButton(
                onClick = { value?.let { onMove(-it, currency, account) } },
                enabled = value != null && g.saved > 0,
                modifier = Modifier.weight(1f),
            ) { Text("− Geri al") }
        }
        HorizontalDivider(color = K.Track)
        TextButton(onClick = onPickPhoto) { Text("🖼️  Fotoğraf seç", color = K.Ink) }
        if (g.imagePath != null) TextButton(onClick = onRemovePhoto) { Text("Fotoğrafı kaldır", color = K.Ink) }
        TextButton(onClick = onEdit) { Text("✏️  Hedefi düzenle", color = K.Ink) }
        if (!confirmDelete) {
            TextButton(onClick = { confirmDelete = true }) { Text("🗑️  Hedefi sil", color = K.Red) }
        } else {
            Text("Emin misin? Biriken para kartlara geri döner.", color = K.Red, fontSize = 13.sp)
            Row {
                TextButton(onClick = onDelete) { Text("Evet, sil", color = K.Red, fontWeight = FontWeight.Bold) }
                TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
            }
        }
    }
}
