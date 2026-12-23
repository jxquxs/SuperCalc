package com.supercalc.app.data.network

import com.supercalc.app.data.local.MarketCacheDao
import com.supercalc.app.data.local.MarketCacheEntity
import com.supercalc.app.security.VaultCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class MarketRefreshResult(
    val fxOk: Boolean,
    val cryptoOk: Boolean,
    val metalsStatus: String, // "OK", "KEY_REQUIRED", "ERROR"
    val errorNote: String? = null,
)

class MarketRepository(
    private val cacheDao: MarketCacheDao,
    private val cryptoManager: VaultCryptoManager,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var lastFxFetchMs = 0L
    private var lastCryptoFetchMs = 0L

    fun observeAll(): Flow<List<MarketCacheEntity>> = cacheDao.observeAll()
    fun observeCategory(cat: String): Flow<List<MarketCacheEntity>> = cacheDao.observeByCategory(cat)

    suspend fun clearCache() = cacheDao.clearAll()

    suspend fun refreshAll(force: Boolean = false): MarketRefreshResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var fxOk = false
        var cryptoOk = false
        val notes = mutableListOf<String>()

        if (force || now - lastFxFetchMs > 60_000L) {
            runCatching { fetchFrankfurterFx() }
                .onSuccess {
                    cacheDao.upsertAll(it)
                    lastFxFetchMs = now
                    fxOk = true
                }
                .onFailure { notes.add("FX: ${it.message ?: "unavailable"}") }
        } else {
            fxOk = true
        }

        if (force || now - lastCryptoFetchMs > 90_000L) {
            val cg = runCatching { fetchCoinGeckoCrypto() }
            if (cg.isSuccess && cg.getOrNull()?.isNotEmpty() == true) {
                cacheDao.upsertAll(cg.getOrThrow())
                lastCryptoFetchMs = now
                cryptoOk = true
            } else {
                val cb = runCatching { fetchCoinbaseFallback() }
                if (cb.isSuccess && cb.getOrNull()?.isNotEmpty() == true) {
                    cacheDao.upsertAll(cb.getOrThrow())
                    lastCryptoFetchMs = now
                    cryptoOk = true
                } else {
                    notes.add("Crypto: ${cg.exceptionOrNull()?.message ?: "rate limited/offline"}")
                }
            }
        } else {
            cryptoOk = true
        }

        val metalsKey = cryptoManager.getMetalsApiKey()
        val metalsStatus = if (metalsKey.isNullOrBlank()) {
            "KEY_REQUIRED"
        } else {
            runCatching { fetchMetalsDev(metalsKey) }
                .onSuccess { if (it.isNotEmpty()) cacheDao.upsertAll(it) }
                .fold(
                    onSuccess = { if (it.isNotEmpty()) "OK" else "ERROR" },
                    onFailure = {
                        notes.add("Metals: ${it.message ?: "error"}")
                        "ERROR"
                    },
                )
        }

        MarketRefreshResult(fxOk, cryptoOk, metalsStatus, notes.joinToString(" · ").takeIf { it.isNotBlank() })
    }

    suspend fun fetchFxHistory(base: String, target: String): List<Pair<String, Double>> = withContext(Dispatchers.IO) {
        if (base == target) return@withContext emptyList()
        if ((base == "USD" && target == "PAB") || (base == "PAB" && target == "USD")) return@withContext emptyList()
        val realBase = if (base == "PAB") "USD" else base
        val realTarget = if (target == "PAB") "USD" else target
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val end = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -30)
        val start = fmt.format(cal.time)
        val url = "https://api.frankfurter.dev/v1/$start..$end?base=$realBase&symbols=$realTarget"
        val body = httpGet(url) ?: return@withContext emptyList()
        val ratesObj = JSONObject(body).optJSONObject("rates") ?: return@withContext emptyList()
        val dates = ratesObj.keys().asSequence().toList().sorted()
        dates.mapNotNull { d ->
            val v = ratesObj.optJSONObject(d)?.optDouble(realTarget, Double.NaN) ?: Double.NaN
            if (v.isFinite()) d to v else null
        }
    }

    private fun fetchFrankfurterFx(): List<MarketCacheEntity> {
        val symbols = "EUR,GBP,JPY,CHF,CAD,AUD,CNY,MXN,BRL,SEK,NOK,INR,KRW,SGD,NZD,ZAR"
        val url = "https://api.frankfurter.dev/v1/latest?base=USD&symbols=$symbols"
        val body = httpGet(url) ?: error("No response")
        val json = JSONObject(body)
        val rates = json.getJSONObject("rates")
        val now = System.currentTimeMillis()
        val tz = TimeZone.getDefault().id
        val out = mutableListOf(
            MarketCacheEntity(
                assetKey = "fx_USD",
                category = "fx",
                displayName = "US Dollar",
                symbol = "USD",
                price = 1.0,
                source = "Base Reference",
                status = "INDICATIVE",
                fetchedAtEpochMs = now,
                timeZoneId = tz,
            ),
            MarketCacheEntity(
                assetKey = "fx_PAB",
                category = "fx",
                displayName = "Panamanian Balboa",
                symbol = "PAB",
                price = 1.0,
                source = "Official 1:1 USD Peg",
                status = "PEGGED",
                fetchedAtEpochMs = now,
                timeZoneId = tz,
            ),
        )
        rates.keys().forEach { code ->
            val rate = rates.optDouble(code, Double.NaN)
            if (rate.isFinite()) {
                out.add(
                    MarketCacheEntity(
                        assetKey = "fx_$code",
                        category = "fx",
                        displayName = currencyName(code),
                        symbol = code,
                        price = rate,
                        source = "Frankfurter (ECB Reference)",
                        status = "INDICATIVE",
                        fetchedAtEpochMs = now,
                        timeZoneId = "CET",
                    )
                )
            }
        }
        return out
    }

    private fun fetchCoinGeckoCrypto(): List<MarketCacheEntity> {
        val url = "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=bitcoin,ethereum,solana,ripple,litecoin&order=market_cap_desc&sparkline=true&price_change_percentage=24h"
        val body = httpGet(url) ?: error("No response")
        val arr = JSONArray(body)
        val now = System.currentTimeMillis()
        val tz = TimeZone.getDefault().id
        val out = mutableListOf<MarketCacheEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val sym = o.optString("symbol").uppercase()
            val spark = o.optJSONObject("sparkline_in_7d")?.optJSONArray("price")
            val hist = buildList {
                if (spark != null) {
                    val step = maxOf(1, spark.length() / 24)
                    var idx = 0
                    while (idx < spark.length()) {
                        add("%.4f".format(Locale.US, spark.optDouble(idx, 0.0)))
                        idx += step
                    }
                }
            }.joinToString(",")
            out.add(
                MarketCacheEntity(
                    assetKey = "crypto_$sym",
                    category = "crypto",
                    displayName = o.optString("name", sym),
                    symbol = sym,
                    price = o.optDouble("current_price", 0.0),
                    change24hPct = o.optDouble("price_change_percentage_24h", 0.0),
                    high24h = o.optDouble("high_24h", Double.NaN).takeIf { it.isFinite() },
                    low24h = o.optDouble("low_24h", Double.NaN).takeIf { it.isFinite() },
                    marketCap = o.optDouble("market_cap", Double.NaN).takeIf { it.isFinite() },
                    volume24h = o.optDouble("total_volume", Double.NaN).takeIf { it.isFinite() },
                    source = "CoinGecko Public API",
                    status = "LIVE_PUBLIC",
                    fetchedAtEpochMs = now,
                    timeZoneId = tz,
                    historyCsv = hist,
                )
            )
        }
        return out
    }

    private fun fetchCoinbaseFallback(): List<MarketCacheEntity> {
        val pairs = listOf("BTC" to "Bitcoin", "ETH" to "Ethereum", "SOL" to "Solana", "XRP" to "XRP", "LTC" to "Litecoin")
        val now = System.currentTimeMillis()
        val tz = TimeZone.getDefault().id
        return pairs.mapNotNull { (sym, name) ->
            val body = httpGet("https://api.exchange.coinbase.com/products/$sym-USD/ticker") ?: return@mapNotNull null
            val o = JSONObject(body)
            val price = o.optString("price").toDoubleOrNull() ?: return@mapNotNull null
            MarketCacheEntity(
                assetKey = "crypto_$sym",
                category = "crypto",
                displayName = name,
                symbol = sym,
                price = price,
                volume24h = o.optString("volume").toDoubleOrNull(),
                source = "Coinbase Exchange Public",
                status = "LIVE_PUBLIC",
                fetchedAtEpochMs = now,
                timeZoneId = tz,
            )
        }
    }

    private fun fetchMetalsDev(apiKey: String): List<MarketCacheEntity> {
        val url = "https://api.metals.dev/v1/latest?api_key=$apiKey&currency=USD&unit=toz"
        val body = httpGet(url) ?: error("No response")
        val json = JSONObject(body)
        if (json.optString("status") != "success") error("Provider rejected key")
        val metals = json.optJSONObject("metals") ?: return emptyList()
        val now = System.currentTimeMillis()
        val tz = TimeZone.getDefault().id
        val map = listOf(
            "gold" to ("XAU" to "Gold"),
            "silver" to ("XAG" to "Silver"),
            "platinum" to ("XPT" to "Platinum"),
            "palladium" to ("XPD" to "Palladium"),
        )
        return map.mapNotNull { (k, pair) ->
            val p = metals.optDouble(k, Double.NaN)
            if (!p.isFinite()) return@mapNotNull null
            MarketCacheEntity(
                assetKey = "metal_${pair.first}",
                category = "metal",
                displayName = pair.second,
                symbol = pair.first,
                price = p,
                source = "Metals.dev (User Key)",
                status = "LIVE_PUBLIC",
                fetchedAtEpochMs = now,
                timeZoneId = tz,
            )
        }
    }

    private fun httpGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "SuperCalc/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun currencyName(code: String): String = when (code) {
        "EUR" -> "Euro"
        "GBP" -> "British Pound"
        "JPY" -> "Japanese Yen"
        "CHF" -> "Swiss Franc"
        "CAD" -> "Canadian Dollar"
        "AUD" -> "Australian Dollar"
        "CNY" -> "Chinese Yuan"
        "MXN" -> "Mexican Peso"
        "BRL" -> "Brazilian Real"
        "SEK" -> "Swedish Krona"
        "NOK" -> "Norwegian Krone"
        "INR" -> "Indian Rupee"
        "KRW" -> "South Korean Won"
        "SGD" -> "Singapore Dollar"
        "NZD" -> "New Zealand Dollar"
        "ZAR" -> "South African Rand"
        else -> code
    }
}
