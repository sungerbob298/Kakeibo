package com.kakeibo.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.SystemClock
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kakeibo.app.data.Account
import com.kakeibo.app.data.AppData
import com.kakeibo.app.data.AuthStore
import com.kakeibo.app.data.Category
import com.kakeibo.app.data.Goal
import com.kakeibo.app.data.KakeiboRepository
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.MonthPlan
import com.kakeibo.app.data.Profile
import com.kakeibo.app.data.Subscription
import com.kakeibo.app.data.Transaction
import com.kakeibo.app.data.TxType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

enum class AuthState { LOADING, NO_ACCOUNT, LOCKED, UNLOCKED }

data class UiState(
    val data: AppData = AppData(),
    val month: YearMonth = YearMonth.now(),
    val loaded: Boolean = false,
    val auth: AuthState = AuthState.LOADING,
    val themeMode: Int = 0,
    val biometric: Boolean = false,
    val autoLock: Boolean = true,
) {
    val plan: MonthPlan get() = data.plans[month.toString()] ?: MonthPlan()
}

class KakeiboViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = KakeiboRepository(app)
    private val auth = AuthStore(app)
    private val saveLock = Mutex()
    private var backgroundAt = 0L

    private val _state = MutableStateFlow(
        UiState(themeMode = auth.themeMode, biometric = auth.biometric, autoLock = auth.autoLock),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) { repo.load() }
            _state.update {
                it.copy(
                    data = data,
                    loaded = true,
                    auth = if (auth.hasAccount) AuthState.LOCKED else AuthState.NO_ACCOUNT,
                )
            }
        }
    }

    // ================= Hesap ve giriş =================

    fun createAccount(name: String, email: String, emoji: String, password: String, currency: String, biometric: Boolean) {
        auth.create(password)
        auth.biometric = biometric
        _state.update { it.copy(auth = AuthState.UNLOCKED, biometric = biometric) }
        mutate { d ->
            d.copy(
                currency = currency,
                profile = d.profile.copy(
                    name = name.trim(),
                    email = email.trim(),
                    emoji = emoji,
                    createdAt = d.profile.createdAt ?: LocalDate.now(),
                ),
            )
        }
    }

    /** Şifre doğruysa kilidi açar. */
    fun unlock(password: String): Boolean {
        val ok = auth.verify(password)
        if (ok) _state.update { it.copy(auth = AuthState.UNLOCKED) }
        return ok
    }

    fun unlockWithBiometric() = _state.update { it.copy(auth = AuthState.UNLOCKED) }

    fun lock() = _state.update { if (it.auth == AuthState.UNLOCKED) it.copy(auth = AuthState.LOCKED) else it }

    fun onBackground() {
        backgroundAt = SystemClock.elapsedRealtime()
    }

    /** 30 saniyeden uzun arka planda kaldıysa kilitle (fotoğraf seçerken kilitlenmesin). */
    fun onForeground() {
        val away = SystemClock.elapsedRealtime() - backgroundAt
        if (backgroundAt > 0 && _state.value.autoLock && away > 30_000) lock()
        backgroundAt = 0
    }

    fun changePassword(old: String, new: String): Boolean = auth.change(old, new)

    fun deleteAccount() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                saveLock.withLock { repo.wipe() }
            }
            auth.wipe()
            _state.value = UiState(data = AppData(), loaded = true, auth = AuthState.NO_ACCOUNT)
        }
    }

    fun updateProfile(name: String, email: String, emoji: String) = mutate { d ->
        d.copy(profile = d.profile.copy(name = name.trim(), email = email.trim(), emoji = emoji))
    }

    fun setProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { copyImage(uri, "profile") } ?: return@launch
            val old = _state.value.data.profile.photoPath
            mutate { d -> d.copy(profile = d.profile.copy(photoPath = path)) }
            old?.let { withContext(Dispatchers.IO) { File(it).delete() } }
        }
    }

    fun removeProfilePhoto() {
        _state.value.data.profile.photoPath?.let { File(it).delete() }
        mutate { d -> d.copy(profile = d.profile.copy(photoPath = null)) }
    }

    // ================= Ayarlar =================

    fun setThemeMode(mode: Int) {
        auth.themeMode = mode
        _state.update { it.copy(themeMode = mode) }
    }

    fun setBiometric(on: Boolean) {
        auth.biometric = on
        _state.update { it.copy(biometric = on) }
    }

    fun setAutoLock(on: Boolean) {
        auth.autoLock = on
        _state.update { it.copy(autoLock = on) }
    }

    /** Ana para birimi değişince kurlar yeni birime göre yeniden hesaplanır. */
    fun setMainCurrency(code: String) = mutate { d ->
        if (code == d.currency) return@mutate d
        val ledger = Ledger(d)
        val newMainInOld = ledger.rate(code) // 1 yeni = x eski
        val rebased = mutableMapOf<String, Double>()
        (d.rates.keys + d.currency).forEach { c ->
            if (c != code) rebased[c] = ledger.rate(c) / newMainInOld
        }
        d.copy(currency = code, rates = rebased)
    }

    fun setRate(code: String, value: Double?) = mutate { d ->
        d.copy(rates = if (value == null || value <= 0) d.rates - code else d.rates + (code to value))
    }

    /** Kurları internetten günceller. Sonuç mesajını döndürür. */
    fun refreshRates(onDone: (String) -> Unit) {
        val d = _state.value.data
        val codes = d.foreignCurrencies()
        if (codes.isEmpty()) {
            onDone("Güncellenecek döviz yok. Önce bir karta döviz ekle.")
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repo.fetchRates(d.currency, codes) }
            if (result.isNullOrEmpty()) {
                onDone("Kurlar alınamadı. İnternet bağlantını kontrol et.")
            } else {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("d.MM.yyyy HH:mm"))
                mutate { it.copy(rates = it.rates + result, ratesUpdated = stamp) }
                onDone("Kurlar güncellendi.")
            }
        }
    }

    // ================= Ay gezinme =================
    fun previousMonth() = _state.update { it.copy(month = it.month.minusMonths(1)) }
    fun nextMonth() = _state.update { it.copy(month = it.month.plusMonths(1)) }

    // ================= İşlemler =================
    fun addTransaction(
        type: TxType,
        amount: Double,
        category: Category,
        note: String,
        date: LocalDate,
        accountId: Long?,
        currency: String,
    ) = mutate { d ->
        val cur = if (currency == d.currency) "" else currency
        d.copy(
            transactions = d.transactions +
                Transaction(d.nextId(), type, amount, category, note, date, accountId, currency = cur),
        )
    }

    fun deleteTransaction(id: Long) = mutate { d ->
        val tx = d.transactions.find { it.id == id }
        val goals = if (tx != null && tx.type == TxType.SAVE && tx.goalId != null) {
            d.goals.map { if (it.id == tx.goalId) it.copy(saved = (it.saved - tx.goalAmount).coerceAtLeast(0.0)) else it }
        } else {
            d.goals
        }
        d.copy(transactions = d.transactions.filterNot { it.id == id }, goals = goals)
    }

    // ================= Kartlar / nakit =================
    fun saveAccount(a: Account) = mutate { d ->
        if (d.accounts.any { it.id == a.id }) {
            d.copy(accounts = d.accounts.map { if (it.id == a.id) a else it })
        } else {
            d.copy(accounts = d.accounts + a.copy(id = d.nextId()))
        }
    }

    fun deleteAccount(id: Long) = mutate { d ->
        d.copy(
            accounts = d.accounts.filterNot { it.id == id },
            transactions = d.transactions.map { if (it.accountId == id) it.copy(accountId = null) else it },
            subscriptions = d.subscriptions.map { if (it.accountId == id) it.copy(accountId = null) else it },
        )
    }

    // ================= Abonelikler =================
    fun saveSubscription(s: Subscription) = mutate { d ->
        val fixed = if (s.currency == d.currency) s.copy(currency = "") else s
        if (d.subscriptions.any { it.id == fixed.id }) {
            d.copy(subscriptions = d.subscriptions.map { if (it.id == fixed.id) fixed else it })
        } else {
            d.copy(subscriptions = d.subscriptions + fixed.copy(id = d.nextId()))
        }
    }

    fun deleteSubscription(id: Long) = mutate { d ->
        d.copy(subscriptions = d.subscriptions.filterNot { it.id == id })
    }

    fun setLimit(c: Category, limit: Double?) = mutate { d ->
        d.copy(limits = if (limit == null || limit <= 0.0) d.limits - c else d.limits + (c to limit))
    }

    // ================= Hedefler =================
    fun saveGoal(g: Goal) = mutate { d ->
        if (d.goals.any { it.id == g.id }) {
            d.copy(goals = d.goals.map { if (it.id == g.id) g else it })
        } else {
            d.copy(goals = d.goals + g.copy(id = d.nextId()))
        }
    }

    fun deleteGoal(id: Long) {
        _state.value.data.goals.find { it.id == id }?.imagePath?.let { File(it).delete() }
        mutate { d ->
            d.copy(
                goals = d.goals.filterNot { it.id == id },
                transactions = d.transactions.filterNot { it.type == TxType.SAVE && it.goalId == id },
            )
        }
    }

    /** Pozitif: hesaptan hedefe aktar. Negatif: hedeften hesaba geri al. Tutar seçilen dövizde. */
    fun moveToGoal(id: Long, amount: Double, currency: String, accountId: Long?) = mutate { d ->
        val goal = d.goals.find { it.id == id } ?: return@mutate d
        val ledger = Ledger(d)
        val r = ledger.rate(currency)
        val newSaved = (goal.saved + amount * r).coerceAtLeast(0.0)
        val realMain = newSaved - goal.saved
        if (realMain == 0.0) return@mutate d
        val tx = Transaction(
            id = d.nextId(),
            type = TxType.SAVE,
            amount = realMain / r,
            category = Category.OTHER,
            note = goal.name,
            date = LocalDate.now(),
            accountId = accountId,
            goalId = id,
            currency = if (currency == d.currency) "" else currency,
            goalAmount = realMain,
        )
        d.copy(
            goals = d.goals.map { if (it.id == id) it.copy(saved = newSaved) else it },
            transactions = d.transactions + tx,
        )
    }

    fun setGoalImage(id: Long, uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { copyImage(uri, "goal_$id") } ?: return@launch
            val old = _state.value.data.goals.find { it.id == id }?.imagePath
            mutate { d -> d.copy(goals = d.goals.map { if (it.id == id) it.copy(imagePath = path) else it }) }
            old?.let { withContext(Dispatchers.IO) { File(it).delete() } }
        }
    }

    fun removeGoalImage(id: Long) {
        _state.value.data.goals.find { it.id == id }?.imagePath?.let { File(it).delete() }
        mutate { d -> d.copy(goals = d.goals.map { if (it.id == id) it.copy(imagePath = null) else it }) }
    }

    fun saveKakeibo(savingsGoal: Double, improve: String, nextGoal: String) = mutate { d ->
        val key = _state.value.month.toString()
        d.copy(plans = d.plans + (key to MonthPlan(savingsGoal, improve, nextGoal)))
    }

    // ================= Yardımcılar =================
    private fun mutate(change: (AppData) -> AppData) {
        if (!_state.value.loaded) return
        _state.update { it.copy(data = change(it.data)) }
        viewModelScope.launch(Dispatchers.IO) {
            saveLock.withLock { repo.save(_state.value.data) }
        }
    }

    /** Seçilen fotoğrafı küçültüp uygulamanın kendi klasörüne kopyalar. */
    private fun copyImage(uri: Uri, prefix: String): String? {
        return try {
            val app = getApplication<Application>()
            val cr = app.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 1080 && bounds.outHeight / (sample * 2) >= 1080) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
            val rotation = cr.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
            }
            val file = File(app.filesDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
