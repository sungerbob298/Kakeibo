package com.kakeibo.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.YearMonth

/** Tüm veriyi telefonda tek bir JSON dosyasında saklar. */
class KakeiboRepository(private val context: Context) {

    private val file = File(context.filesDir, "kakeibo.json")

    fun load(): AppData = try {
        if (file.exists()) fromJson(JSONObject(file.readText())) else AppData()
    } catch (e: Exception) {
        AppData()
    }

    fun save(data: AppData) {
        val tmp = File(file.parentFile, "kakeibo.json.tmp")
        tmp.writeText(toJson(data).toString())
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    /** Hesap silinince: veri dosyası ve tüm fotoğraflar. */
    fun wipe() {
        context.filesDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("kakeibo") || f.name.startsWith("goal_") || f.name.startsWith("profile_")) f.delete()
        }
    }

    /**
     * Güncel kurları internetten çeker (open.er-api.com, ücretsiz).
     * Dönüş: döviz kodu → 1 birimin ana para birimindeki değeri.
     */
    fun fetchRates(base: String, codes: List<String>): Map<String, Double>? = try {
        val conn = URL("https://open.er-api.com/v6/latest/$base").openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val rates = JSONObject(body).getJSONObject("rates")
        val out = mutableMapOf<String, Double>()
        codes.forEach { c ->
            val perBase = rates.optDouble(c, Double.NaN)
            if (!perBase.isNaN() && perBase > 0) out[c] = 1.0 / perBase
        }
        out
    } catch (e: Exception) {
        null
    }

    // ---------------- JSON ----------------

    private fun toJson(d: AppData): JSONObject = JSONObject().apply {
        put("version", 3)
        put("currency", d.currency)
        put("ratesUpdated", d.ratesUpdated)
        put("rates", JSONObject().apply { d.rates.forEach { (c, v) -> put(c, v) } })
        put("profile", JSONObject().apply {
            put("name", d.profile.name)
            put("email", d.profile.email)
            put("emoji", d.profile.emoji)
            put("photoPath", d.profile.photoPath ?: "")
            put("createdAt", d.profile.createdAt?.toString() ?: "")
        })
        put("accounts", JSONArray().apply {
            d.accounts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("kind", a.kind.name)
                    put("palette", a.palette)
                    put("network", a.network)
                    put("opening", JSONArray().apply {
                        a.opening.forEach { (c, v) ->
                            put(JSONObject().apply { put("code", c); put("amount", v) })
                        }
                    })
                })
            }
        })
        put("transactions", JSONArray().apply {
            d.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type.name)
                    put("amount", t.amount)
                    put("category", t.category.name)
                    put("note", t.note)
                    put("date", t.date.toString())
                    put("accountId", t.accountId ?: -1L)
                    put("goalId", t.goalId ?: -1L)
                    put("currency", t.currency)
                    put("goalAmount", t.goalAmount)
                })
            }
        })
        put("subscriptions", JSONArray().apply {
            d.subscriptions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("emoji", s.emoji)
                    put("amount", s.amount)
                    put("day", s.day)
                    put("category", s.category.name)
                    put("since", s.since.toString())
                    put("color", s.color)
                    put("accountId", s.accountId ?: -1L)
                    put("currency", s.currency)
                })
            }
        })
        put("goals", JSONArray().apply {
            d.goals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("emoji", g.emoji)
                    put("target", g.target)
                    put("saved", g.saved)
                    put("deadline", g.deadline?.toString() ?: "")
                    put("theme", g.theme)
                    put("imagePath", g.imagePath ?: "")
                })
            }
        })
        put("limits", JSONObject().apply { d.limits.forEach { (c, v) -> put(c.name, v) } })
        put("plans", JSONObject().apply {
            d.plans.forEach { (key, p) ->
                put(key, JSONObject().apply {
                    put("savingsGoal", p.savingsGoal)
                    put("improve", p.improve)
                    put("nextGoal", p.nextGoal)
                })
            }
        })
    }

    private fun category(name: String): Category =
        runCatching { Category.valueOf(name) }.getOrDefault(Category.OTHER)

    private fun JSONArray?.forEachObject(block: (JSONObject) -> Unit) {
        if (this == null) return
        for (i in 0 until length()) runCatching { block(getJSONObject(i)) }
    }

    private fun idOrNull(o: JSONObject, key: String): Long? = o.optLong(key, -1L).takeIf { it >= 0 }

    private fun fromJson(o: JSONObject): AppData {
        val version = o.optInt("version", 1)
        // Eski sürümler para birimini sembol olarak tutuyordu.
        val currency = when (val c = o.optString("currency", "BAM")) {
            "KM" -> "BAM"
            "₺" -> "TRY"
            "€" -> "EUR"
            "$" -> "USD"
            else -> c
        }
        if (version < 2) return AppData(currency = currency)

        val rates = mutableMapOf<String, Double>()
        o.optJSONObject("rates")?.let { ro -> ro.keys().forEach { k -> rates[k] = ro.getDouble(k) } }

        val profile = o.optJSONObject("profile")?.let { p ->
            Profile(
                name = p.optString("name", ""),
                email = p.optString("email", ""),
                emoji = p.optString("emoji", "🙂"),
                photoPath = p.optString("photoPath", "").takeIf { it.isNotBlank() },
                createdAt = p.optString("createdAt", "").takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
            )
        } ?: Profile()

        val accounts = mutableListOf<Account>()
        o.optJSONArray("accounts").forEachObject { a ->
            val opening = LinkedHashMap<String, Double>()
            val arr = a.optJSONArray("opening")
            if (arr != null) {
                arr.forEachObject { e -> opening[e.getString("code")] = e.getDouble("amount") }
            } else {
                // v2: tek bakiye
                opening[currency] = a.optDouble("opening", 0.0)
            }
            accounts += Account(
                id = a.getLong("id"),
                name = a.optString("name", "Kart"),
                kind = runCatching { AccountKind.valueOf(a.getString("kind")) }.getOrDefault(AccountKind.CARD),
                palette = a.optInt("palette", 0),
                network = a.optString("network", ""),
                opening = opening,
            )
        }

        val transactions = mutableListOf<Transaction>()
        o.optJSONArray("transactions").forEachObject { t ->
            val type = runCatching { TxType.valueOf(t.getString("type")) }.getOrDefault(TxType.EXPENSE)
            val amount = t.getDouble("amount")
            transactions += Transaction(
                id = t.getLong("id"),
                type = type,
                amount = amount,
                category = category(t.optString("category")),
                note = t.optString("note", ""),
                date = LocalDate.parse(t.getString("date")),
                accountId = idOrNull(t, "accountId"),
                goalId = idOrNull(t, "goalId"),
                currency = t.optString("currency", ""),
                goalAmount = t.optDouble("goalAmount", if (type == TxType.SAVE) amount else 0.0),
            )
        }

        val subs = mutableListOf<Subscription>()
        o.optJSONArray("subscriptions").forEachObject { s ->
            subs += Subscription(
                id = s.getLong("id"),
                name = s.optString("name", ""),
                emoji = s.optString("emoji", ""),
                amount = s.getDouble("amount"),
                day = s.optInt("day", 1),
                category = category(s.optString("category")),
                since = YearMonth.parse(s.getString("since")),
                color = s.optLong("color", 0xFFE53935),
                accountId = idOrNull(s, "accountId"),
                currency = s.optString("currency", ""),
            )
        }

        val goals = mutableListOf<Goal>()
        o.optJSONArray("goals").forEachObject { g ->
            goals += Goal(
                id = g.getLong("id"),
                name = g.optString("name", ""),
                emoji = g.optString("emoji", "🎯"),
                target = g.optDouble("target", 0.0),
                saved = g.optDouble("saved", 0.0),
                deadline = g.optString("deadline", "").takeIf { it.isNotBlank() }?.let { YearMonth.parse(it) },
                theme = g.optInt("theme", 0),
                imagePath = g.optString("imagePath", "").takeIf { it.isNotBlank() },
            )
        }

        val limits = mutableMapOf<Category, Double>()
        o.optJSONObject("limits")?.let { lo ->
            lo.keys().forEach { k ->
                runCatching { Category.valueOf(k) }.getOrNull()?.let { limits[it] = lo.getDouble(k) }
            }
        }

        val plans = mutableMapOf<String, MonthPlan>()
        o.optJSONObject("plans")?.let { po ->
            po.keys().forEach { k ->
                val p = po.getJSONObject(k)
                plans[k] = MonthPlan(
                    savingsGoal = p.optDouble("savingsGoal", 0.0),
                    improve = p.optString("improve", ""),
                    nextGoal = p.optString("nextGoal", ""),
                )
            }
        }

        return AppData(
            currency = currency,
            rates = rates,
            ratesUpdated = o.optString("ratesUpdated", ""),
            profile = profile,
            accounts = accounts,
            transactions = transactions,
            subscriptions = subs,
            goals = goals,
            limits = limits,
            plans = plans,
        )
    }
}
