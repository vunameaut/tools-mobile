package com.vunameaut.powertimer.currency

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class CurrencyInfo(
    val code: String,
    val nameVi: String,
    val flag: String,
    val symbol: String,
    val defaultDecimals: Int
)

data class CurrencyRatesSnapshot(
    val baseCode: String,
    val rates: Map<String, Double>,
    val updatedAtMillis: Long,
    val sourceLabel: String,
    val isFromCache: Boolean = false
)

object CurrencyManager {

    private const val PREF_NAME = "tools_hub_currency_prefs"
    private const val KEY_CACHED_RATES = "cached_rates_json"
    private const val KEY_FROM_CODE = "saved_from_code"
    private const val KEY_TO_CODE = "saved_to_code"

    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private const val OPEN_ER_API_URL = "https://open.er-api.com/v6/latest/USD"
    private const val FAWAZ_API_URL =
        "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json"

    val SUPPORTED_CURRENCIES: List<CurrencyInfo> = listOf(
        CurrencyInfo("VND", "Đồng Việt Nam", "🇻🇳", "₫", 0),
        CurrencyInfo("USD", "Đô la Mỹ", "🇺🇸", "$", 2),
        CurrencyInfo("EUR", "Euro", "🇪🇺", "€", 2),
        CurrencyInfo("CNY", "Nhân dân tệ (Trung Quốc)", "🇨🇳", "¥", 2),
        CurrencyInfo("JPY", "Yên Nhật", "🇯🇵", "¥", 0),
        CurrencyInfo("KRW", "Won Hàn Quốc", "🇰🇷", "₩", 0),
        CurrencyInfo("GBP", "Bảng Anh", "🇬🇧", "£", 2),
        CurrencyInfo("AUD", "Đô la Úc", "🇦🇺", "A$", 2),
        CurrencyInfo("CAD", "Đô la Canada", "🇨🇦", "C$", 2),
        CurrencyInfo("SGD", "Đô la Singapore", "🇸🇬", "S$", 2),
        CurrencyInfo("THB", "Baht Thái Lan", "🇹🇭", "฿", 2),
        CurrencyInfo("TWD", "Đài tệ (Đài Loan)", "🇹🇼", "NT$", 2),
        CurrencyInfo("HKD", "Đô la Hồng Kông", "🇭🇰", "HK$", 2),
        CurrencyInfo("CHF", "Franc Thụy Sĩ", "🇨🇭", "CHF", 2),
        CurrencyInfo("MYR", "Ringgit Malaysia", "🇲🇾", "RM", 2),
        CurrencyInfo("IDR", "Rupiah Indonesia", "🇮🇩", "Rp", 0),
        CurrencyInfo("PHP", "Peso Philippines", "🇵🇭", "₱", 2),
        CurrencyInfo("RUB", "Rúp Nga", "🇷🇺", "₽", 2),
        CurrencyInfo("INR", "Rupee Ấn Độ", "🇮🇳", "₹", 2),
        CurrencyInfo("NZD", "Đô la New Zealand", "🇳🇿", "NZ$", 2),
        CurrencyInfo("LAK", "Kíp Lào", "🇱🇦", "₭", 0),
        CurrencyInfo("KHR", "Riel Campuchia", "🇰🇭", "៛", 0)
    )

    val QUICK_COMPARE_CODES: List<String> = listOf(
        "VND", "USD", "CNY", "EUR", "JPY", "KRW", "THB", "SGD", "GBP", "AUD"
    )

    private val currencyMap: Map<String, CurrencyInfo> =
        SUPPORTED_CURRENCIES.associateBy { it.code }

    fun findCurrency(code: String): CurrencyInfo {
        val upper = code.uppercase(Locale.ROOT)
        return currencyMap[upper] ?: CurrencyInfo(upper, upper, "💱", upper, 2)
    }

    fun convert(
        amount: Double,
        fromCode: String,
        toCode: String,
        snapshot: CurrencyRatesSnapshot
    ): Double? {
        if (!amount.isFinite()) return null
        val from = fromCode.uppercase(Locale.ROOT)
        val to = toCode.uppercase(Locale.ROOT)
        if (from == to) return amount

        val base = snapshot.baseCode.uppercase(Locale.ROOT)
        val fromRate = if (from == base) 1.0 else snapshot.rates[from]
        val toRate = if (to == base) 1.0 else snapshot.rates[to]
        if (fromRate == null || toRate == null || fromRate <= 0.0 || toRate <= 0.0) {
            return null
        }
        return amount * (toRate / fromRate)
    }

    fun formatAmount(amount: Double, code: String): String {
        if (!amount.isFinite()) return "0"
        val info = findCurrency(code)
        val symbols = DecimalFormatSymbols(Locale.US)
        val absVal = abs(amount)
        val pattern = when {
            info.defaultDecimals == 0 && absVal >= 1.0 -> "#,##0"
            info.defaultDecimals == 0 && absVal == 0.0 -> "#,##0"
            absVal in 0.000001..0.009999 -> "#,##0.######"
            info.defaultDecimals == 0 -> "#,##0.####"
            else -> "#,##0.##"
        }
        return DecimalFormat(pattern, symbols).format(amount)
    }

    fun parseOpenErApiJson(jsonText: String): CurrencyRatesSnapshot? {
        return try {
            val root = JSONObject(jsonText)
            if (root.optString("result") != "success") return null
            val baseCode = root.optString("base_code", "USD").uppercase(Locale.ROOT)
            val ratesObj = root.optJSONObject("rates") ?: return null
            val rates = HashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next().uppercase(Locale.ROOT)
                val v = ratesObj.optDouble(k, Double.NaN)
                if (v.isFinite() && v > 0.0) {
                    rates[k] = v
                }
            }
            if (!rates.containsKey(baseCode)) {
                rates[baseCode] = 1.0
            }
            if (rates.isEmpty()) return null
            val updateUnix = root.optLong("time_last_update_unix", 0L)
            val updatedAt = if (updateUnix > 0L) updateUnix * 1000L else System.currentTimeMillis()
            CurrencyRatesSnapshot(
                baseCode = baseCode,
                rates = rates,
                updatedAtMillis = updatedAt,
                sourceLabel = "ExchangeRate-API",
                isFromCache = false
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun parseFawazCurrencyApiJson(
        jsonText: String,
        baseCode: String = "USD"
    ): CurrencyRatesSnapshot? {
        return try {
            val root = JSONObject(jsonText)
            val upperBase = baseCode.uppercase(Locale.ROOT)
            val lowerBase = baseCode.lowercase(Locale.ROOT)
            val ratesObj = root.optJSONObject(lowerBase) ?: return null
            val rates = HashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val rawKey = keys.next()
                val v = ratesObj.optDouble(rawKey, Double.NaN)
                if (v.isFinite() && v > 0.0) {
                    rates[rawKey.uppercase(Locale.ROOT)] = v
                }
            }
            if (!rates.containsKey(upperBase)) {
                rates[upperBase] = 1.0
            }
            if (rates.isEmpty()) return null

            val dateStr = root.optString("date", "")
            val parsedMillis = if (dateStr.isNotBlank()) {
                runCatching {
                    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    fmt.parse(dateStr)?.time
                }.getOrNull()
            } else null

            CurrencyRatesSnapshot(
                baseCode = upperBase,
                rates = rates,
                updatedAtMillis = parsedMillis ?: System.currentTimeMillis(),
                sourceLabel = "Currency-API",
                isFromCache = false
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun getSavedPair(context: Context): Pair<String, String> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val from = prefs.getString(KEY_FROM_CODE, "USD").orEmpty().ifBlank { "USD" }
        val to = prefs.getString(KEY_TO_CODE, "VND").orEmpty().ifBlank { "VND" }
        return from to to
    }

    fun savePair(context: Context, from: String, to: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FROM_CODE, from.uppercase(Locale.ROOT))
            .putString(KEY_TO_CODE, to.uppercase(Locale.ROOT))
            .apply()
    }

    fun getCachedSnapshot(context: Context): CurrencyRatesSnapshot? {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_RATES, null)
            ?.takeIf { it.isNotBlank() } ?: return null
        return try {
            val obj = JSONObject(raw)
            val baseCode = obj.optString("baseCode", "USD").uppercase(Locale.ROOT)
            val updatedAt = obj.optLong("updatedAtMillis", 0L)
            val sourceLabel = obj.optString("sourceLabel", "Lưu tạm")
            val ratesObj = obj.optJSONObject("rates") ?: return null
            val rates = HashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = ratesObj.optDouble(k, Double.NaN)
                if (v.isFinite() && v > 0.0) {
                    rates[k.uppercase(Locale.ROOT)] = v
                }
            }
            if (rates.isEmpty()) return null
            CurrencyRatesSnapshot(
                baseCode = baseCode,
                rates = rates,
                updatedAtMillis = updatedAt,
                sourceLabel = sourceLabel,
                isFromCache = true
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun saveSnapshot(context: Context, snapshot: CurrencyRatesSnapshot) {
        val ratesObj = JSONObject()
        snapshot.rates.forEach { (k, v) -> ratesObj.put(k, v) }
        val root = JSONObject().apply {
            put("baseCode", snapshot.baseCode)
            put("updatedAtMillis", snapshot.updatedAtMillis)
            put("sourceLabel", snapshot.sourceLabel)
            put("rates", ratesObj)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_RATES, root.toString())
            .apply()
    }

    suspend fun fetchLatestRates(
        context: Context,
        forceRefresh: Boolean = false
    ): Result<CurrencyRatesSnapshot> = withContext(Dispatchers.IO) {
        val cached = getCachedSnapshot(context)
        if (!forceRefresh && cached != null) {
            val ageMs = System.currentTimeMillis() - cached.updatedAtMillis
            if (ageMs in 0..CACHE_TTL_MS) {
                return@withContext Result.success(cached.copy(isFromCache = false))
            }
        }

        val liveSnapshot = try {
            val primaryJson = httpGet(OPEN_ER_API_URL)
            val primary = primaryJson?.let { parseOpenErApiJson(it) }
            if (primary != null) {
                primary
            } else {
                val fallbackJson = httpGet(FAWAZ_API_URL)
                fallbackJson?.let { parseFawazCurrencyApiJson(it, "USD") }
            }
        } catch (_: Throwable) {
            null
        }

        if (liveSnapshot != null) {
            val stamped = liveSnapshot.copy(
                updatedAtMillis = maxOf(liveSnapshot.updatedAtMillis, System.currentTimeMillis()),
                isFromCache = false
            )
            saveSnapshot(context, stamped)
            return@withContext Result.success(stamped)
        }

        if (cached != null) {
            return@withContext Result.success(cached.copy(isFromCache = true))
        }

        Result.failure(IllegalStateException("Không thể kết nối máy chủ tỷ giá. Vui lòng kiểm tra mạng!"))
    }

    private fun httpGet(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ToolsHub-Android/1.0")
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
