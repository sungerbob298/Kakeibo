package com.kakeibo.app.data

import java.time.LocalDate
import java.time.YearMonth

/** Kakeibo'nun dört sütunu. Her kategori bunlardan birine bağlı. */
enum class Pillar(val title: String, val hint: String, val color: Long) {
    NEEDS("Hayatta kalma", "Ev, market, ulaşım, sağlık", 0xFF2F6B4F),
    WANTS("İsteğe bağlı", "Restoran, alışveriş, eğlence", 0xFFD9694A),
    CULTURE("Kültür", "Kitap, kurs, müze, müzik", 0xFF3E6FB0),
    EXTRA("Beklenmedik", "Hediye, tamir, diğer", 0xFF8E6BC7),
}

enum class Category(val title: String, val emoji: String, val color: Long, val pillar: Pillar) {
    GROCERIES("Market", "🛒", 0xFF2BA58F, Pillar.NEEDS),
    HOUSING("Ev & fatura", "🏠", 0xFFA07E1C, Pillar.NEEDS),
    TRANSPORT("Ulaşım", "🚌", 0xFF1F4FA0, Pillar.NEEDS),
    HEALTH("Sağlık", "💊", 0xFFC0504D, Pillar.NEEDS),
    RESTAURANT("Restoran", "🍽️", 0xFFD9694A, Pillar.WANTS),
    SHOPPING("Alışveriş", "🛍️", 0xFFB565A7, Pillar.WANTS),
    FUN("Eğlence", "🎮", 0xFF8B6CEF, Pillar.WANTS),
    CULTURE("Kültür", "📚", 0xFF3E7CB1, Pillar.CULTURE),
    GIFT("Hediye", "🎁", 0xFFE08E2B, Pillar.EXTRA),
    OTHER("Diğer", "✨", 0xFF7D7D7D, Pillar.EXTRA),
}

/** Desteklenen para birimleri. */
data class CurrencyInfo(val code: String, val symbol: String, val title: String)

val CURRENCIES = listOf(
    CurrencyInfo("BAM", "KM", "Konvertibilna marka"),
    CurrencyInfo("EUR", "€", "Euro"),
    CurrencyInfo("USD", "$", "ABD doları"),
    CurrencyInfo("TRY", "₺", "Türk lirası"),
    CurrencyInfo("GBP", "£", "İngiliz sterlini"),
    CurrencyInfo("CHF", "CHF", "İsviçre frangı"),
    CurrencyInfo("RSD", "din", "Sırp dinarı"),
    CurrencyInfo("HUF", "Ft", "Macar forinti"),
)

fun symbolOf(code: String): String = CURRENCIES.find { it.code == code }?.symbol ?: code

/** SAVE: hesaptan hedefe aktarılan para (eksi tutar = hedeften geri alınan). */
enum class TxType { EXPENSE, INCOME, SAVE }

enum class AccountKind { CARD, CASH }

/** Kullanıcının kendi tanımladığı kart ya da nakit cüzdanı. Birden fazla döviz tutabilir. */
data class Account(
    val id: Long,
    val name: String,
    val kind: AccountKind = AccountKind.CARD,
    val palette: Int = 0,
    val network: String = "",
    /** Döviz kodu → açılış bakiyesi. Sıra korunur; ilk döviz kartta büyük gösterilir. */
    val opening: Map<String, Double> = emptyMap(),
)

data class Transaction(
    val id: Long,
    val type: TxType,
    val amount: Double,
    val category: Category,
    val note: String,
    val date: LocalDate,
    val accountId: Long? = null,
    val goalId: Long? = null,
    /** Boş = ana para birimi. */
    val currency: String = "",
    /** Sadece SAVE için: hedefe ana para biriminde eklenen tutar. */
    val goalAmount: Double = 0.0,
)

/** Her ay tekrarlayan sabit gider (kira, Netflix, spor salonu…). */
data class Subscription(
    val id: Long,
    val name: String,
    val emoji: String,
    val amount: Double,
    val day: Int,
    val category: Category,
    val since: YearMonth,
    val color: Long = 0xFFE53935,
    val accountId: Long? = null,
    val currency: String = "",
) {
    val label: String get() = emoji.ifBlank { name.trim().take(1).uppercase() }
    fun dayIn(m: YearMonth): Int = day.coerceIn(1, m.lengthOfMonth())
}

data class Goal(
    val id: Long,
    val name: String,
    val emoji: String,
    val target: Double,
    val saved: Double = 0.0,
    val deadline: YearMonth? = null,
    val theme: Int = 0,
    val imagePath: String? = null,
) {
    val progress: Float get() = if (target > 0) (saved / target).toFloat().coerceIn(0f, 1f) else 0f
    val left: Double get() = (target - saved).coerceAtLeast(0.0)
}

/** Kakeibo ay sonu değerlendirmesi. */
data class MonthPlan(
    val savingsGoal: Double = 0.0,
    val improve: String = "",
    val nextGoal: String = "",
)

data class Profile(
    val name: String = "",
    val email: String = "",
    val emoji: String = "🙂",
    val photoPath: String? = null,
    val createdAt: LocalDate? = null,
)

data class AppData(
    /** Ana para birimi kodu (BAM, EUR, TRY…). */
    val currency: String = "BAM",
    /** 1 birim döviz = kaç birim ana para. */
    val rates: Map<String, Double> = emptyMap(),
    val ratesUpdated: String = "",
    val profile: Profile = Profile(),
    val accounts: List<Account> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val subscriptions: List<Subscription> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val limits: Map<Category, Double> = emptyMap(),
    val plans: Map<String, MonthPlan> = emptyMap(),
) {
    fun nextId(): Long = maxOf(
        transactions.maxOfOrNull { it.id } ?: 0L,
        subscriptions.maxOfOrNull { it.id } ?: 0L,
        maxOf(goals.maxOfOrNull { it.id } ?: 0L, accounts.maxOfOrNull { it.id } ?: 0L),
    ) + 1

    /** Kullanımda olan tüm dövizler (ana para birimi hariç). */
    fun foreignCurrencies(): List<String> {
        val set = LinkedHashSet<String>()
        accounts.forEach { set.addAll(it.opening.keys) }
        transactions.forEach { if (it.currency.isNotBlank()) set.add(it.currency) }
        subscriptions.forEach { if (it.currency.isNotBlank()) set.add(it.currency) }
        set.addAll(rates.keys)
        set.remove(currency)
        return set.toList()
    }
}
