package com.kakeibo.app.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.kakeibo.app.data.CURRENCIES
import com.kakeibo.app.ui.theme.K

// ================= Biyometrik yardımcılar =================

fun Context.findActivity(): FragmentActivity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is FragmentActivity) return c
        c = c.baseContext
    }
    return null
}

fun biometricAvailable(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS

fun showBiometricPrompt(activity: FragmentActivity, onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Kakeibo")
        .setSubtitle("Parmak izi ya da yüz tanıma ile giriş")
        .setNegativeButtonText("Şifre kullan")
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        .build()
    prompt.authenticate(info)
}

private val avatarEmojis = listOf("🙂", "😎", "🦊", "🐼", "🐱", "🌸", "🌙", "⭐", "🍀", "🎧", "📚", "🚀")

// ================= Hesap oluşturma =================

@Composable
fun OnboardingScreen(vm: KakeiboViewModel) {
    val context = LocalContext.current
    val canBio = remember { biometricAvailable(context) }

    var emoji by remember { mutableStateOf("🙂") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("BAM") }
    var bio by remember { mutableStateOf(canBio) }

    val error = when {
        pass.isNotEmpty() && pass.length < 4 -> "Şifre en az 4 karakter olmalı."
        pass2.isNotEmpty() && pass != pass2 -> "Şifreler eşleşmiyor."
        else -> null
    }
    val valid = name.isNotBlank() && pass.length >= 4 && pass == pass2

    Column(
        Modifier
            .fillMaxSize()
            .background(K.Cream)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        Text("Kakeibo", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = K.Gold)
        Text(
            "Hesabını oluştur. Verilerin sadece bu telefonda saklanır ve şifrenle korunur.",
            color = K.Muted,
            fontSize = 15.sp,
        )

        Spacer(Modifier.height(4.dp))
        Text("Profil simgesi", fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            avatarEmojis.take(6).forEach { e -> EmojiDot(e, e == emoji) { emoji = e } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            avatarEmojis.drop(6).forEach { e -> EmojiDot(e, e == emoji) { emoji = e } }
        }

        AuthField("Adın", name, { name = it })
        AuthField("E-posta (isteğe bağlı)", email, { email = it }, keyboard = KeyboardType.Email)
        AuthField("Şifre", pass, { pass = it }, password = true)
        AuthField("Şifre (tekrar)", pass2, { pass2 = it }, password = true)
        if (error != null) Text(error, color = K.Red, fontSize = 13.sp)

        Text("Ana para birimi", fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CURRENCIES.forEach { c ->
                val sel = c.code == currency
                Text(
                    "${c.symbol}  ${c.code}",
                    color = if (sel) Color.White else K.Ink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) K.Gold else K.Chip)
                        .clickable { currency = c.code }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        if (canBio) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Parmak izi / yüz ile giriş", fontWeight = FontWeight.SemiBold)
                    Text("Şifre yerine biyometrik doğrulama kullan", fontSize = 13.sp, color = K.Muted)
                }
                Switch(checked = bio, onCheckedChange = { bio = it }, colors = SwitchDefaults.colors(checkedTrackColor = K.Gold))
            }
        }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { vm.createAccount(name, email, emoji, pass, currency, bio && canBio) },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = K.Gold),
        ) { Text("Hesap oluştur", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RowScope.EmojiDot(e: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(if (selected) K.Gold.copy(alpha = 0.25f) else K.Surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(e, fontSize = 22.sp) }
}

@Composable
fun AuthField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
        shape = RoundedCornerShape(14.dp),
    )
}

// ================= Kilit ekranı =================

@Composable
fun LockScreen(state: UiState, vm: KakeiboViewModel) {
    val context = LocalContext.current
    val activity = remember { context.findActivity() }
    val canBio = remember { biometricAvailable(context) } && state.biometric && activity != null

    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (canBio && activity != null) showBiometricPrompt(activity) { vm.unlockWithBiometric() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(K.Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(80.dp))
        ProfileAvatar(state.data.profile, 96.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Tekrar hoş geldin" + state.data.profile.name.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text("Devam etmek için şifreni gir", color = K.Muted)
        Spacer(Modifier.height(24.dp))
        AuthField("Şifre", pass, { pass = it; error = false }, password = true)
        if (error) {
            Spacer(Modifier.height(6.dp))
            Text("Şifre yanlış.", color = K.Red, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { if (!vm.unlock(pass)) { error = true; pass = "" } },
            enabled = pass.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = K.Gold),
        ) { Text("Giriş", fontSize = 17.sp, fontWeight = FontWeight.Bold) }

        if (canBio && activity != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showBiometricPrompt(activity) { vm.unlockWithBiometric() } },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("👆  Parmak izi / yüz ile aç", color = K.Ink) }
        }

        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { forgot = true }) { Text("Şifremi unuttum", color = K.Muted) }
    }

    if (forgot) {
        var confirm by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { forgot = false },
            containerColor = K.Surface,
            title = { Text("Şifremi unuttum") },
            text = {
                Text(
                    if (!confirm) {
                        "Verilerin sadece bu telefonda saklandığı için şifre sıfırlanamaz. " +
                            "İstersen hesabı silip baştan başlayabilirsin."
                    } else {
                        "Tüm işlemler, kartlar ve hedefler kalıcı olarak silinecek. Emin misin?"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (confirm) { vm.deleteAccount(); forgot = false } else confirm = true
                }) { Text(if (confirm) "Evet, her şeyi sil" else "Hesabı sil", color = K.Red) }
            },
            dismissButton = { TextButton(onClick = { forgot = false }) { Text("Vazgeç") } },
        )
    }
}
