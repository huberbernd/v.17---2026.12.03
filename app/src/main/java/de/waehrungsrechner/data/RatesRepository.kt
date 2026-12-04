package de.waehrungsrechner.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

enum class RateSource { MARKET, NBRB }

/**
 * Kurse immer als "Einheiten der Währung pro 1 EUR".
 */
data class RateSnapshot(
    val rates: Map<String, Double>,
    val fetchedAt: Long,
    val dataDate: String,
    val sourceLabel: String,
)

class RatesRepository(context: Context) {

    private val prefs = context.getSharedPreferences("rates_cache", Context.MODE_PRIVATE)

    // ---------- Cache ----------

    fun loadCached(): RateSnapshot? {
        val json = prefs.getString("snapshot", null) ?: return null
        return try {
            val o = JSONObject(json)
            val r = o.getJSONObject("rates")
            val map = HashMap<String, Double>()
            val keys = r.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = r.getDouble(k)
            }
            RateSnapshot(map, o.getLong("fetchedAt"), o.optString("dataDate"), o.optString("sourceLabel"))
        } catch (e: Exception) {
            null
        }
    }

    private fun save(s: RateSnapshot) {
        val r = JSONObject()
        for ((k, v) in s.rates) r.put(k, v)
        val o = JSONObject()
            .put("rates", r)
            .put("fetchedAt", s.fetchedAt)
            .put("dataDate", s.dataDate)
            .put("sourceLabel", s.sourceLabel)
        prefs.edit().putString("snapshot", o.toString()).apply()
    }

    // ---------- Aktuelle Kurse ----------

    suspend fun fetch(source: RateSource): RateSnapshot = withContext(Dispatchers.IO) {
        val market = runCatching { fetchMarket() }.getOrNull()
        val snap = when (source) {
            RateSource.MARKET -> market ?: throw IOException("Kursserver nicht erreichbar")
            RateSource.NBRB -> {
                val nb = runCatching { fetchNbrb() }.getOrNull()
                when {
                    // Offizielle NBRB-Kurse haben Vorrang, fehlende Währungen kommen vom Markt
                    nb != null && market != null -> nb.copy(
                        rates = market.rates + nb.rates,
                        sourceLabel = nb.sourceLabel + " + " + market.sourceLabel
                    )
                    nb != null -> nb
                    market != null -> market.copy(sourceLabel = market.sourceLabel + " (NBRB offline)")
                    else -> throw IOException("Kursserver nicht erreichbar")
                }
            }
        }
        save(snap)
        snap
    }

    private fun fetchMarket(): RateSnapshot {
        val urls = listOf(
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/eur.json",
            "https://latest.currency-api.pages.dev/v1/currencies/eur.json",
        )
        for (u in urls) {
            try {
                val o = JSONObject(httpGet(u))
                val inner = o.getJSONObject("eur")
                val map = HashMap<String, Double>()
                val keys = inner.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val code = k.uppercase(Locale.ROOT)
                    val v = inner.optDouble(k, Double.NaN)
                    if (code in Currencies.codes && v.isFinite() && v > 0) map[code] = v
                }
                map["EUR"] = 1.0
                if (map.size > 20) {
                    return RateSnapshot(
                        map, System.currentTimeMillis(), o.optString("date"),
                        "fawazahmed0 currency-api"
                    )
                }
            } catch (_: Exception) {
            }
        }
        // Fallback
        val o = JSONObject(httpGet("https://open.er-api.com/v6/latest/EUR"))
        if (o.optString("result") != "success") throw IOException("open.er-api Fehler")
        val r = o.getJSONObject("rates")
        val map = HashMap<String, Double>()
        val keys = r.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = r.optDouble(k, Double.NaN)
            if (k in Currencies.codes && v.isFinite() && v > 0) map[k] = v
        }
        map["EUR"] = 1.0
        val unix = o.optLong("time_last_update_unix", 0L)
        val date = if (unix > 0) SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(unix * 1000)) else ""
        return RateSnapshot(map, System.currentTimeMillis(), date, "open.er-api.com")
    }

    private fun fetchNbrb(): RateSnapshot {
        val arr = JSONArray(httpGet("https://api.nbrb.by/exrates/rates?periodicity=0"))
        val bynPer = HashMap<String, Double>()
        var date = ""
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val code = obj.optString("Cur_Abbreviation")
            val scale = obj.optInt("Cur_Scale", 0)
            val rate = obj.optDouble("Cur_OfficialRate", Double.NaN)
            if (code.length == 3 && scale > 0 && rate.isFinite() && rate > 0) bynPer[code] = rate / scale
            if (date.isEmpty()) date = obj.optString("Date").take(10)
        }
        val eurInByn = bynPer["EUR"] ?: throw IOException("NBRB: EUR fehlt")
        val rates = HashMap<String, Double>()
        for ((c, v) in bynPer) rates[c] = eurInByn / v
        rates["BYN"] = eurInByn
        rates["EUR"] = 1.0
        return RateSnapshot(rates, System.currentTimeMillis(), date, "NBRB (nbrb.by)")
    }

    // ---------- Verlauf ----------

    private val historyCache: MutableMap<String, List<Pair<LocalDate, Double>>> =
        java.util.Collections.synchronizedMap(HashMap())

    /**
     * Kursverlauf 1 [base] in [target].
     * [days] = Zeitraum in Tagen, 0 = maximal verfügbar (ab 2000).
     * Quellen je Datum: fawazahmed0 (ab 03/2024) → EZB/Frankfurter (Hauptwährungen) → Nationalbank Belarus.
     */
    suspend fun history(base: String, target: String, days: Int): List<Pair<LocalDate, Double>> =
        withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val key = "$base-$target-$days-$today"
            historyCache[key]?.let { return@withContext it }

            val wanted = if (days <= 0) MAX_START else today.minusDays(days.toLong())
            val start = if (wanted.isBefore(MAX_START)) MAX_START else wanted
            val span = ChronoUnit.DAYS.between(start, today)
            val points = when {
                span <= 8 -> 8
                span <= 31 -> 16
                span <= 92 -> 19
                span <= 366 -> 25
                span <= 1100 -> 37
                span <= 1830 -> 41
                else -> 49
            }
            val dates = (0 until points)
                .map { i -> start.plusDays(span * i / (points - 1)) }
                .distinct()
            val limit = Semaphore(8)
            val result = coroutineScope {
                dates.map { d ->
                    async { limit.withPermit { runCatching { d to historyPoint(d, base, target) }.getOrNull() } }
                }.awaitAll().filterNotNull().sortedBy { it.first }
            }
            if (result.size >= 2) historyCache[key] = result
            result
        }

    private fun historyPoint(date: LocalDate, base: String, target: String): Double {
        if (base == target) return 1.0
        if (!date.isBefore(FAWAZ_START)) {
            runCatching { return fawazPoint(date, base, target) }
        }
        if (base in ECB_CODES && target in ECB_CODES) {
            runCatching { return frankfurterPoint(date, base, target) }
        }
        // Nationalbank Belarus: Kurse gegen BYN, daraus Kreuzkurs
        val b = nbrbBynPer(base, date)
        val t = nbrbBynPer(target, date)
        return b / t
    }

    private fun fawazPoint(date: LocalDate, base: String, target: String): Double {
        val b = base.lowercase(Locale.ROOT)
        val t = target.lowercase(Locale.ROOT)
        val urls = listOf(
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@$date/v1/currencies/$b.json",
            "https://$date.currency-api.pages.dev/v1/currencies/$b.json",
        )
        var last: Exception? = null
        for (u in urls) {
            try {
                val v = JSONObject(httpGet(u)).getJSONObject(b).getDouble(t)
                if (v > 0) return v
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Kein Wert")
    }

    private fun frankfurterPoint(date: LocalDate, base: String, target: String): Double {
        val urls = listOf(
            "https://api.frankfurter.dev/v1/$date?base=$base&symbols=$target",
            "https://api.frankfurter.app/$date?from=$base&to=$target",
        )
        var last: Exception? = null
        for (u in urls) {
            try {
                val v = JSONObject(httpGet(u)).getJSONObject("rates").getDouble(target)
                if (v > 0) return v
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Kein Wert")
    }

    /** BYN pro 1 Einheit [code] am [date]; Werte vor der Denominierung 07/2016 auf neue BYN umgerechnet. */
    private fun nbrbBynPer(code: String, date: LocalDate): Double {
        if (code == "BYN") return 1.0
        val o = JSONObject(httpGet("https://api.nbrb.by/exrates/rates/$code?parammode=2&ondate=$date"))
        val scale = o.getInt("Cur_Scale")
        val rate = o.getDouble("Cur_OfficialRate")
        if (scale <= 0 || rate <= 0) throw IOException("NBRB: ungültig")
        val v = rate / scale
        return if (date.isBefore(BYN_REDENOMINATION)) v / 10000.0 else v
    }

    companion object {
        private val MAX_START: LocalDate = LocalDate.of(2000, 1, 3)
        private val FAWAZ_START: LocalDate = LocalDate.of(2024, 3, 3)
        private val BYN_REDENOMINATION: LocalDate = LocalDate.of(2016, 7, 1)

        /** Von der EZB (Frankfurter) geführte Währungen */
        private val ECB_CODES = setOf(
            "EUR", "USD", "JPY", "BGN", "CZK", "DKK", "GBP", "HUF", "PLN", "RON", "SEK", "CHF",
            "ISK", "NOK", "TRY", "AUD", "BRL", "CAD", "CNY", "HKD", "IDR", "ILS", "INR", "KRW",
            "MXN", "MYR", "NZD", "PHP", "SGD", "THB", "ZAR"
        )
    }

    // ---------- HTTP ----------

    private fun httpGet(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 10000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "Waehrungsrechner-Android/1.0")
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
