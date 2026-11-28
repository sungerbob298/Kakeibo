package com.kakeibo.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Tüm hesaplamalar burada. Toplamlar her zaman ana para biriminde
 * (dövizler ayarlardaki kurlarla çevrilir); kart bakiyeleri ise döviz döviz tutulur.
 */
class Ledger(private val d: AppData, val today: LocalDate = LocalDate.now()) {

    val thisMonth: YearMonth = YearMonth.from(today)
    val main: String = d.currency

    fun codeOf(c: String): String = c.ifBlank { main }

    fun rate(code: String): Double {
        val c = codeOf(code)
        return if (c == main) 1.0 else d.rates[c] ?: 1.0
    }

    fun hasRate(code: String): Boolean = codeOf(code) == main || d.rates.containsKey(codeOf(code))

    fun conv(amount: Double, code: String): Double = amount * rate(code)

    private fun Transaction.inMain(): Double = conv(amount, currency)
    private fun Subscription.inMain(): Double = conv(amount, currency)

    fun transactionsIn(m: YearMonth): List<Transaction> =
        d.transactions.filter { YearMonth.from(it.date) == m }

    fun income(m: YearMonth): Double =
        transactionsIn(m).filter { it.type == TxType.INCOME }.sumOf { it.inMain() }

    fun expenseTx(m: YearMonth): Double =
        transactionsIn(m).filter { it.type == TxType.EXPENSE }.sumOf { it.inMain() }

    fun activeSubs(m: YearMonth): List<Subscription> =
        d.subscriptions.filter { !it.since.isAfter(m) }.sortedBy { it.dayIn(m) }

    /** Geçmiş aylarda hepsi ödendi sayılır; bu ay günü gelenler; gelecek aylarda hiçbiri. */
    fun isPaid(s: Subscription, m: YearMonth): Boolean = when {
        m.isBefore(thisMonth) -> true
        m == thisMonth -> s.dayIn(m) <= today.dayOfMonth
        else -> false
    }

    fun subsTotal(m: YearMonth): Double = activeSubs(m).sumOf { it.inMain() }

    fun upcoming(m: YearMonth): Double = activeSubs(m).filterNot { isPaid(it, m) }.sumOf { it.inMain() }

    /** Bütçe görünümü: o ayın işlemleri + o ayın tüm sabit giderleri. */
    fun expenses(m: YearMonth): Double = expenseTx(m) + subsTotal(m)

    fun spentBy(c: Category, m: YearMonth): Double =
        transactionsIn(m).filter { it.type == TxType.EXPENSE && it.category == c }.sumOf { it.inMain() } +
            activeSubs(m).filter { it.category == c }.sumOf { it.inMain() }

    fun spentBy(p: Pillar, m: YearMonth): Double =
        Category.entries.filter { it.pillar == p }.sumOf { spentBy(it, m) }

    /** Ayın gerçekleşen net akışı (ödenmemiş abonelikler hariç). */
    fun netFlow(m: YearMonth): Double =
        income(m) - expenseTx(m) - activeSubs(m).filter { isPaid(it, m) }.sumOf { it.inMain() }

    private val firstMonth: YearMonth = listOfNotNull(
        d.transactions.minOfOrNull { YearMonth.from(it.date) },
        d.subscriptions.minOfOrNull { it.since },
    ).minOrNull() ?: thisMonth

    private val openingTotal: Double =
        d.accounts.sumOf { a -> a.opening.entries.sumOf { conv(it.value, it.key) } }

    /** İlk veriden bu aya kadar, her ay sonundaki kümülatif net varlık. */
    val series: List<Pair<YearMonth, Double>> by lazy {
        val out = mutableListOf<Pair<YearMonth, Double>>()
        var m = minOf(firstMonth, thisMonth)
        var acc = openingTotal
        while (!m.isAfter(thisMonth)) {
            acc += netFlow(m)
            out += m to acc
            m = m.plusMonths(1)
        }
        out
    }

    val goalsSaved: Double get() = d.goals.sumOf { it.saved }
    val netWorth: Double get() = series.last().second
    val cash: Double get() = netWorth - goalsSaved

    private fun paidCount(s: Subscription): Int {
        if (s.since.isAfter(thisMonth)) return 0
        val past = ChronoUnit.MONTHS.between(s.since, thisMonth).toInt()
        return past + if (isPaid(s, thisMonth)) 1 else 0
    }

    /** Hesabın döviz döviz bakiyesi. */
    fun balances(a: Account): Map<String, Double> {
        val out = LinkedHashMap<String, Double>()
        a.opening.forEach { (c, v) -> out[c] = v }
        if (out.isEmpty()) out[main] = 0.0
        d.transactions
            .filter { it.accountId == a.id && !YearMonth.from(it.date).isAfter(thisMonth) }
            .forEach { t ->
                val c = codeOf(t.currency)
                val signed = when (t.type) {
                    TxType.INCOME -> t.amount
                    TxType.EXPENSE -> -t.amount
                    TxType.SAVE -> -t.amount
                }
                out[c] = (out[c] ?: 0.0) + signed
            }
        d.subscriptions.filter { it.accountId == a.id }.forEach { s ->
            val c = codeOf(s.currency)
            out[c] = (out[c] ?: 0.0) - s.amount * paidCount(s)
        }
        return out
    }

    /** Hesabın ana para birimindeki toplamı. */
    fun balanceTotal(a: Account): Double = balances(a).entries.sumOf { conv(it.value, it.key) }
}
