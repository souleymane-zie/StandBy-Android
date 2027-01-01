package com.standby.ios.data.stocks

import com.standby.ios.data.model.StockQuote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

object YahooFinanceParser {
    fun parseChartJson(
        symbol: String,
        jsonBody: String,
        nowMillis: Long
    ): StockQuote? = runCatching {
        val root = JSONObject(jsonBody)
        val chart = root.optJSONObject("chart") ?: return@runCatching null
        if (!chart.isNull("error")) return@runCatching null
        val results = chart.optJSONArray("result") ?: return@runCatching null
        if (results.length() == 0) return@runCatching null
        val result = results.getJSONObject(0)
        val meta = result.getJSONObject("meta")

        val price = meta.optDouble("regularMarketPrice", Double.NaN)
        if (price.isNaN()) return@runCatching null

        val prevClose = meta.optDouble("chartPreviousClose", Double.NaN)
            .takeIf { !it.isNaN() && it > 0.0 }
            ?: meta.optDouble("previousClose", price)

        val changePct = if (meta.has("regularMarketChangePercent") && !meta.isNull("regularMarketChangePercent")) {
            meta.optDouble("regularMarketChangePercent", 0.0)
        } else if (prevClose > 0.0) {
            ((price - prevClose) / prevClose) * 100.0
        } else {
            0.0
        }

        val name = meta.optString("shortName")
            .ifBlank { meta.optString("longName") }
            .ifBlank { symbol }
        val currency = meta.optString("currency", "USD")

        val rawCloses = mutableListOf<Double>()
        val quoteArr = result.optJSONObject("indicators")
            ?.optJSONArray("quote")
            ?.optJSONObject(0)
            ?.optJSONArray("close")
        if (quoteArr != null) {
            for (i in 0 until quoteArr.length()) {
                if (!quoteArr.isNull(i)) {
                    val v = quoteArr.optDouble(i, Double.NaN)
                    if (!v.isNaN()) rawCloses.add(v)
                }
            }
        }
        val sparkline = normalizeSparkline(rawCloses)
        val formattedPrice = formatPrice(price)
        val formattedChange = String.format(
            Locale.US,
            "%s%.2f%%",
            if (changePct >= 0.0) "+" else "-",
            abs(changePct)
        )

        StockQuote(
            symbol = meta.optString("symbol", symbol).uppercase(Locale.US),
            name = name,
            price = formattedPrice,
            changePercent = formattedChange,
            changePercentValue = changePct,
            isPositive = changePct >= 0.0,
            sparkline = sparkline,
            currency = currency,
            lastUpdatedMillis = nowMillis
        )
    }.getOrNull()

    private fun formatPrice(price: Double): String = when {
        price >= 1000.0 -> String.format(Locale.US, "%.0f", price)
        price >= 10.0 -> String.format(Locale.US, "%.2f", price)
        else -> String.format(Locale.US, "%.4f", price)
    }

    internal fun normalizeSparkline(values: List<Double>, maxPoints: Int = 16): List<Float> {
        if (values.isEmpty()) return emptyList()
        if (values.size == 1) return listOf(0.5f, 0.5f)
        val sampled = if (values.size <= maxPoints) {
            values
        } else {
            val step = (values.size - 1).toDouble() / (maxPoints - 1)
            List(maxPoints) { i -> values[(i * step).toInt().coerceIn(0, values.lastIndex)] }
        }
        val minV = sampled.minOrNull() ?: 0.0
        val maxV = sampled.maxOrNull() ?: 1.0
        val range = (maxV - minV).takeIf { it > 1e-9 } ?: return List(sampled.size) { 0.5f }
        return sampled.map { ((it - minV) / range).toFloat().coerceIn(0.05f, 0.95f) }
    }
}

class StocksRepository {
    suspend fun fetchQuotes(symbols: List<String>): Result<List<StockQuote>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanSymbols = symbols.map { it.trim().uppercase(Locale.US) }.filter { it.isNotBlank() }.distinct()
            if (cleanSymbols.isEmpty()) return@runCatching emptyList()

            val now = System.currentTimeMillis()
            val quotes = coroutineScope {
                cleanSymbols.map { sym ->
                    async {
                        runCatching {
                            val encoded = URLEncoder.encode(sym, "UTF-8")
                            val url = "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?range=1d&interval=30m"
                            val body = httpGet(url)
                            YahooFinanceParser.parseChartJson(sym, body, now)
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }
            if (quotes.isEmpty()) error("No live quotes retrieved")
            quotes
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            stream.bufferedReader().use { it.readText() }.also {
                if (conn.responseCode !in 200..299) {
                    error("HTTP ${conn.responseCode}")
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}
