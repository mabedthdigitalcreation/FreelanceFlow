package com.example.data

import android.util.Log
import com.example.domain.AssetCategory
import com.example.domain.MarketAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.sin

private const val TAG = "InvestmentMarketRepo"
private const val TROY_OZ_TO_GRAM = 31.1034768
private const val DEFAULT_USD_IDR = 15_950.0

data class MarketSnapshot(
    val usdIdrRate: Double,
    val assets: List<MarketAsset>,
    val ihsgBenchmarkPrices: List<Double>,
    val isAnyLive: Boolean,
    val fetchedAtMillis: Long
)

private data class SymbolSpec(
    val symbol: String,
    val displayName: String,
    val shortCode: String,
    val category: AssetCategory,
    val sector: String,
    val unitLabel: String,
    val accentColorHex: Long,
    val fallbackBaseIdr: Double,
    val fallbackDrift: Double,
    val fallbackVol: Double,
    val fallbackPhase: Double
)

class InvestmentMarketRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val specs = listOf(
        SymbolSpec(
            symbol = "GC=F",
            displayName = "Emas Dunia (Spot)",
            shortCode = "XAU",
            category = AssetCategory.GOLD,
            sector = "Logam Mulia Global",
            unitLabel = "/gram",
            accentColorHex = 0xFFD97706L,
            fallbackBaseIdr = 1_465_000.0,
            fallbackDrift = 0.0014,
            fallbackVol = 0.0072,
            fallbackPhase = 0.3
        ),
        SymbolSpec(
            symbol = "ANTAM",
            displayName = "Emas Antam LM (Est.)",
            shortCode = "ANTAM",
            category = AssetCategory.GOLD,
            sector = "Logam Mulia Fisik ID",
            unitLabel = "/gram",
            accentColorHex = 0xFFF59E0BL,
            fallbackBaseIdr = 1_548_000.0,
            fallbackDrift = 0.0014,
            fallbackVol = 0.0068,
            fallbackPhase = 0.5
        ),
        SymbolSpec(
            symbol = "BBCA.JK",
            displayName = "Bank Central Asia",
            shortCode = "BBCA",
            category = AssetCategory.STOCK,
            sector = "Perbankan Blue-Chip",
            unitLabel = "/lbr",
            accentColorHex = 0xFF2563EBL,
            fallbackBaseIdr = 9_950.0,
            fallbackDrift = 0.0009,
            fallbackVol = 0.0118,
            fallbackPhase = 1.1
        ),
        SymbolSpec(
            symbol = "BBRI.JK",
            displayName = "Bank Rakyat Indonesia",
            shortCode = "BBRI",
            category = AssetCategory.STOCK,
            sector = "Perbankan Mikro & UMKM",
            unitLabel = "/lbr",
            accentColorHex = 0xFF0EA5E9L,
            fallbackBaseIdr = 4_480.0,
            fallbackDrift = -0.0003,
            fallbackVol = 0.0175,
            fallbackPhase = 2.0
        ),
        SymbolSpec(
            symbol = "TLKM.JK",
            displayName = "Telkom Indonesia",
            shortCode = "TLKM",
            category = AssetCategory.STOCK,
            sector = "Telekomunikasi & Digital",
            unitLabel = "/lbr",
            accentColorHex = 0xFFE11D48L,
            fallbackBaseIdr = 2_840.0,
            fallbackDrift = 0.0002,
            fallbackVol = 0.0155,
            fallbackPhase = 2.8
        ),
        SymbolSpec(
            symbol = "ANTM.JK",
            displayName = "Aneka Tambang",
            shortCode = "ANTM",
            category = AssetCategory.STOCK,
            sector = "Tambang Emas & Nikel",
            unitLabel = "/lbr",
            accentColorHex = 0xFF10B981L,
            fallbackBaseIdr = 1_585.0,
            fallbackDrift = 0.0012,
            fallbackVol = 0.0235,
            fallbackPhase = 3.6
        ),
        SymbolSpec(
            symbol = "ASII.JK",
            displayName = "Astra International",
            shortCode = "ASII",
            category = AssetCategory.STOCK,
            sector = "Otomotif & Konglomerasi",
            unitLabel = "/lbr",
            accentColorHex = 0xFF7C3AEDL,
            fallbackBaseIdr = 5_125.0,
            fallbackDrift = 0.0005,
            fallbackVol = 0.0142,
            fallbackPhase = 4.2
        )
    )

    suspend fun fetchMarketSnapshot(): MarketSnapshot = withContext(Dispatchers.IO) {
        val usdIdrSeries = fetchYahooCloses("IDR=X")
        val usdIdr = usdIdrSeries?.lastOrNull()?.takeIf { it in 10_000.0..25_000.0 } ?: DEFAULT_USD_IDR

        val ihsgLive = fetchYahooCloses("^JKSE")
        val ihsgPrices = ihsgLive ?: buildDeterministicSeries(7_240.0, 0.0005, 0.0095, 0.9, 60)

        val goldLiveUsd = fetchYahooCloses("GC=F")
        val goldIdrPerGramSeries = goldLiveUsd?.map { usdPerOz -> (usdPerOz * usdIdr) / TROY_OZ_TO_GRAM }

        val stockSymbols = specs.filter { it.category == AssetCategory.STOCK }
        val stockLiveMap: Map<String, List<Double>?> = coroutineScope {
            stockSymbols.map { spec ->
                async { spec.symbol to fetchYahooCloses(spec.symbol) }
            }.awaitAll().toMap()
        }

        var anyLive = goldIdrPerGramSeries != null || ihsgLive != null || stockLiveMap.values.any { it != null }

        val assets = specs.map { spec ->
            when (spec.symbol) {
                "GC=F" -> {
                    val live = goldIdrPerGramSeries != null && goldIdrPerGramSeries.size >= 15
                    val series = if (live) goldIdrPerGramSeries!! else buildDeterministicSeries(
                        spec.fallbackBaseIdr, spec.fallbackDrift, spec.fallbackVol, spec.fallbackPhase, 60
                    )
                    toMarketAsset(spec, series, live, if (live) "Live Yahoo Finance" else "Referensi Offline")
                }
                "ANTAM" -> {
                    // Antam physical gold closely tracks spot gold IDR/gram + ~5.5% domestic retail/minting spread
                    val live = goldIdrPerGramSeries != null && goldIdrPerGramSeries.size >= 15
                    val series = if (live) {
                        goldIdrPerGramSeries!!.map { it * 1.055 }
                    } else {
                        buildDeterministicSeries(
                            spec.fallbackBaseIdr, spec.fallbackDrift, spec.fallbackVol, spec.fallbackPhase, 60
                        )
                    }
                    toMarketAsset(spec, series, live, if (live) "Estimasi Spot Live" else "Referensi Offline")
                }
                else -> {
                    val raw = stockLiveMap[spec.symbol]
                    val live = raw != null && raw.size >= 15
                    if (live) anyLive = true
                    val series = if (live) raw!! else buildDeterministicSeries(
                        spec.fallbackBaseIdr, spec.fallbackDrift, spec.fallbackVol, spec.fallbackPhase, 60
                    )
                    toMarketAsset(spec, series, live, if (live) "Live IDX (Yahoo)" else "Referensi Offline")
                }
            }
        }

        MarketSnapshot(
            usdIdrRate = usdIdr,
            assets = assets,
            ihsgBenchmarkPrices = ihsgPrices,
            isAnyLive = anyLive,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun toMarketAsset(
        spec: SymbolSpec,
        series: List<Double>,
        isLive: Boolean,
        sourceLabel: String
    ): MarketAsset {
        val current = series.lastOrNull() ?: spec.fallbackBaseIdr
        val previous = series.getOrNull(series.lastIndex - 1) ?: current
        val changePct = if (previous > 0.0) ((current - previous) / previous) * 100.0 else 0.0
        return MarketAsset(
            symbol = spec.symbol,
            displayName = spec.displayName,
            shortCode = spec.shortCode,
            category = spec.category,
            sector = spec.sector,
            unitLabel = spec.unitLabel,
            currentPriceIdr = current,
            change24hPercent = changePct,
            historicalPricesIdr = series,
            isLiveData = isLive,
            sourceLabel = sourceLabel,
            accentColorHex = spec.accentColorHex
        )
    }

    private fun fetchYahooCloses(symbol: String): List<Double>? {
        return try {
            val encoded = symbol.replace("^", "%5E").replace("=", "%3D")
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?range=3mo&interval=1d"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) FreelanceFlow/1.0")
                .header("Accept", "application/json")
                .build()

            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val root = JSONObject(body)
                val chart = root.optJSONObject("chart") ?: return null
                val results = chart.optJSONArray("result") ?: return null
                if (results.length() == 0) return null
                val first = results.getJSONObject(0)
                val quoteArr = first.optJSONObject("indicators")?.optJSONArray("quote") ?: return null
                if (quoteArr.length() == 0) return null
                val closeArr = quoteArr.getJSONObject(0).optJSONArray("close") ?: return null

                val closes = ArrayList<Double>(closeArr.length())
                for (i in 0 until closeArr.length()) {
                    if (!closeArr.isNull(i)) {
                        val v = closeArr.optDouble(i, Double.NaN)
                        if (!v.isNaN() && v > 0.0) closes.add(v)
                    }
                }
                closes.takeIf { it.size >= 10 }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to fetch live Yahoo data for $symbol: ${e.message}")
            null
        }
    }

    /**
     * Generates a clean, reproducible 60-day reference price trajectory when offline
     * so all economic formulas (Volatility, Sharpe, CAPM Beta, VaR 95%, MDD, RSI) stay meaningful.
     */
    private fun buildDeterministicSeries(
        endTarget: Double,
        dailyDrift: Double,
        dailyVol: Double,
        phase: Double,
        days: Int
    ): List<Double> {
        val raw = DoubleArray(days)
        var level = 1.0
        for (i in 0 until days) {
            val wave1 = sin(i * 0.27 + phase) * dailyVol * 0.85
            val wave2 = sin(i * 0.71 + phase * 1.7) * dailyVol * 0.55
            val shock = if (i % 13 == 5) -dailyVol * 1.15 else if (i % 11 == 3) dailyVol * 0.95 else 0.0
            val r = dailyDrift + wave1 + wave2 + shock
            level *= (1.0 + r).coerceIn(0.92, 1.08)
            raw[i] = level
        }
        val scale = endTarget / raw.last().coerceAtLeast(0.01)
        return raw.map { it * scale }
    }
}
