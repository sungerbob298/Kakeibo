package com.kakeibo.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kakeibo.app.data.CURRENCIES
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.Profile
import com.kakeibo.app.data.symbolOf
import com.kakeibo.app.ui.theme.K
import java.time.format.DateTimeFormatter

/** Profil fotoğrafı ya da emoji. */
@Composable
fun ProfileAvatar(profile: Profile, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val photo = rememberGoalImage(profile.photoPath)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(K.GoldBg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, contentDescription = "Profil", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(profile.emoji.ifBlank { "🙂" }, fontSize = (size.value * 0.5f).sp)
        }
    }
}

@Composable
fun ProfileScreen(state: UiState, ledger: Ledger, vm: KakeiboViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val canBio = remember { biometricAvailable(context) }
    val p = state.data.profile

    var editProfile by remember { mutableStateOf(false) }
    var changePass by remember { mutableStateOf(false) }
    var pickCurrency by remember { mutableStateOf(false) }
    var showRates by remember { mutableStateOf(false) }
    var deleteAsk by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setProfilePhoto(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(K.Cream)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = K.Ink)
            }
            Text("Profil ve ayarlar", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        // ----- Profil kartı -----
        WhiteCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ProfileAvatar(p, 96.dp) {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                Text("Fotoğrafı değiştirmek için dokun", fontSize = 12.sp, color = K.Muted, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(8.dp))
                Text(p.name.ifBlank { "İsimsiz" }, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                if (p.email.isNotBlank()) Text(p.email, color = K.Muted)
                p.createdAt?.let {
                    Text(
                        it.format(DateTimeFormatter.ofPattern("d MMMM yyyy", TR)) + " tarihinden beri",
                        fontSize = 13.sp,
                        color = K.Muted,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    ProfileStat("İşlem", state.data.transactions.size.toString())
                    ProfileStat("Hesap", state.data.accounts.size.toString())
                    ProfileStat("Hedef", state.data.goals.size.toString())
                    ProfileStat("Net varlık", money(ledger.netWorth, state.data.currency, 0))
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { editProfile = true }, modifier = Modifier.weight(1f)) {
                        Text("Profili düzenle", color = K.Ink)
                    }
                    OutlinedButton(onClick = { changePass = true }, modifier = Modifier.weight(1f)) {
                        Text("Şifre değiştir", color = K.Ink)
                    }
                }
                if (p.photoPath != null) {
                    TextButton(onClick = { vm.removeProfilePhoto() }) { Text("Fotoğrafı kaldır", color = K.Muted) }
                }
            }
        }

        // ----- Ayarlar -----
        Text("Ayarlar", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        WhiteCard {
            Text("Görünüm", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Segmented(listOf("Sistem", "☀️ Açık", "🌙 Koyu"), state.themeMode, { vm.setThemeMode(it) }, Modifier.fillMaxWidth())

            SettingDivider()
            SettingRow(
                title = "Ana para birimi",
                subtitle = "Toplamlar bu birimde gösterilir",
                trailing = "${symbolOf(state.data.currency)}  ${state.data.currency}",
            ) { pickCurrency = true }

            SettingDivider()
            SettingRow(
                title = "Döviz kurları",
                subtitle = if (state.data.ratesUpdated.isNotBlank()) "Son güncelleme: ${state.data.ratesUpdated}" else "Kartlardaki dövizlerin karşılığı",
                trailing = "›",
            ) { showRates = true }

            SettingDivider()
            SwitchRow(
                title = "Parmak izi / yüz ile giriş",
                subtitle = if (canBio) "Şifre yerine biyometrik doğrulama" else "Bu telefonda kayıtlı biyometrik bulunamadı",
                checked = state.biometric && canBio,
                enabled = canBio,
            ) { vm.setBiometric(it) }

            SettingDivider()
            SwitchRow(
                title = "Otomatik kilit",
                subtitle = "Uygulamadan 30 saniyeden uzun çıkınca kilitle",
                checked = state.autoLock,
            ) { vm.setAutoLock(it) }
        }

        // ----- Hesap -----
        WhiteCard {
            SettingRow(title = "🔒  Kilitle", subtitle = "Uygulamayı şimdi kilitle", trailing = "") { vm.lock() }
            SettingDivider()
            SettingRow(
                title = "Hesabı sil",
                subtitle = "Tüm veriler bu telefondan kalıcı olarak silinir",
                trailing = "",
                titleColor = K.Red,
            ) { deleteAsk = true }
        }
        Text(
            "Kakeibo · Veriler sadece bu telefonda saklanır.",
            fontSize = 12.sp,
            color = K.Muted,
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        )
    }

    if (editProfile) EditProfileDialog(p, onDismiss = { editProfile = false }) { n, e, emo ->
        vm.updateProfile(n, e, emo)
        editProfile = false
    }
    if (changePass) ChangePasswordDialog(vm) { changePass = false }
    if (pickCurrency) MainCurrencyDialog(state.data.currency, onDismiss = { pickCurrency = false }) {
        vm.setMainCurrency(it)
        pickCurrency = false
    }
    if (showRates) RatesDialog(state, ledger, vm) { showRates = false }
    if (deleteAsk) {
        AlertDialog(
            onDismissRequest = { deleteAsk = false },
            containerColor = K.Surface,
            title = { Text("Hesap silinsin mi?") },
            text = { Text("Tüm işlemler, kartlar, hedefler ve fotoğraflar kalıcı olarak silinecek. Bu geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = { deleteAsk = false; vm.deleteAccount() }) { Text("Evet, sil", color = K.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteAsk = false }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun RowScope.ProfileStat(label: String, value: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
        Text(label, color = K.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SettingDivider() = HorizontalDivider(color = K.Track, modifier = Modifier.padding(vertical = 10.dp))

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    trailing: String,
    titleColor: Color = K.Ink,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = titleColor)
            Text(subtitle, fontSize = 13.sp, color = K.Muted)
        }
        if (trailing.isNotEmpty()) Text(trailing, color = K.Gold, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 13.sp, color = K.Muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = K.Gold),
        )
    }
}

// ================= Diyaloglar =================

private val profileEmojis = listOf("🙂", "😎", "🦊", "🐼", "🐱", "🌸", "🌙", "⭐", "🍀", "🎧", "📚", "🚀")

@Composable
private fun EditProfileDialog(p: Profile, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf(p.name) }
    var email by remember { mutableStateOf(p.email) }
    var emoji by remember { mutableStateOf(p.emoji) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.Surface,
        title = { Text("Profili düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                profileEmojis.chunked(6).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { e ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(if (e == emoji) K.Gold.copy(alpha = 0.25f) else K.Chip)
                                    .clickable { emoji = e },
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = 20.sp) }
                        }
                    }
                }
                AuthField("Ad", name, { name = it })
                AuthField("E-posta", email, { email = it })
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, email, emoji) }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
    )
}

@Composable
private fun ChangePasswordDialog(vm: KakeiboViewModel, onDismiss: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    val valid = old.isNotEmpty() && new1.length >= 4 && new1 == new2
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.Surface,
        title = { Text("Şifre değiştir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuthField("Mevcut şifre", old, { old = it; msg = null }, password = true)
                AuthField("Yeni şifre (en az 4)", new1, { new1 = it }, password = true)
                AuthField("Yeni şifre (tekrar)", new2, { new2 = it }, password = true)
                msg?.let { Text(it, color = K.Red, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                if (vm.changePassword(old, new1)) onDismiss() else msg = "Mevcut şifre yanlış."
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
    )
}

@Composable
private fun MainCurrencyDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.Surface,
        title = { Text("Ana para birimi") },
        text = {
            Column {
                CURRENCIES.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(c.code) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(c.symbol, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.code, fontWeight = FontWeight.SemiBold)
                            Text(c.title, fontSize = 12.sp, color = K.Muted)
                        }
                        RadioButton(selected = c.code == current, onClick = { onPick(c.code) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}

@Composable
private fun RatesDialog(state: UiState, ledger: Ledger, vm: KakeiboViewModel, onDismiss: () -> Unit) {
    val main = state.data.currency
    val codes = state.data.foreignCurrencies()
    val inputs = remember { mutableStateMapOf<String, String>() }
    var msg by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    // Kurlar internetten güncellenince alanları da güncelle
    LaunchedEffect(state.data.rates) {
        codes.forEach { c -> inputs[c] = state.data.rates[c]?.let { "%.4f".format(java.util.Locale.US, it) } ?: "" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.Surface,
        title = { Text("Döviz kurları") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (codes.isEmpty()) {
                    Text(
                        "Henüz başka döviz kullanmıyorsun. Bir karta ya da nakite döviz ekleyince burada görünür.",
                        color = K.Muted,
                    )
                } else {
                    Text("1 birim döviz kaç ${symbolOf(main)} ediyor?", color = K.Muted, fontSize = 13.sp)
                    codes.forEach { c ->
                        AmountField(
                            "1 ${symbolOf(c)} ($c) = ? ${symbolOf(main)}" + if (!ledger.hasRate(c)) "  ⚠ girilmedi" else "",
                            inputs[c] ?: "",
                            { inputs[c] = it },
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            loading = true
                            msg = null
                            vm.refreshRates { m -> msg = m; loading = false }
                        },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (loading) "Güncelleniyor…" else "🌐  İnternetten güncelle", color = K.Ink) }
                    msg?.let { Text(it, fontSize = 13.sp, color = K.Muted) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                codes.forEach { c -> vm.setRate(c, inputs[c]?.toAmount()?.takeIf { it > 0 }) }
                onDismiss()
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
    )
}
