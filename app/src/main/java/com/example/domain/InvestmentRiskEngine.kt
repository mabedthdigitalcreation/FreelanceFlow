package com.example.domain

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class AssetCategory(val label: String) {
    GOLD("Emas"),
    STOCK("Saham IDX")
}

data class MarketAsset(
    val symbol: String,
    val displayName: String,
    val shortCode: String,
    val category: AssetCategory,
    val sector: String,
    val unitLabel: String,
    val currentPriceIdr: Double,
    val change24hPercent: Double,
    val historicalPricesIdr: List<Double>,
    val isLiveData: Boolean,
    val sourceLabel: String,
    val accentColorHex: Long
)

enum class RiskTier(val label: String) {
    LOW("Risiko Rendah"),
    MODERATE("Risiko Moderat"),
    HIGH("Risiko Tinggi"),
    VERY_HIGH("Risiko Sangat Tinggi")
}

data class EconomicRiskMetrics(
    val dailyMeanReturnPct: Double,
    val annualizedReturnPct: Double,
    val annualizedVolatilityPct: Double,
    val sharpeRatio: Double,
    val sortinoRatio: Double,
    val betaCapm: Double,
    val capmExpectedReturnPct: Double,
    val var95DailyPct: Double,
    val var95MonthlyPct: Double,
    val maxDrawdownPct: Double,
    val rsi14: Double,
    val sma7Idr: Double,
    val sma20Idr: Double,
    val riskScore: Int,
    val riskTier: RiskTier,
    val quantitativeSignal: String
)

/**
 * Pure quantitative finance & economic risk analysis engine.
 *
 * Formulas implemented:
 * 1. Daily Log Return: r_t = ln(P_t / P_{t-1})
 * 2. Annualized Expected Return (mu): mean(r_t) * 252
 * 3. Annualized Volatility (sigma): stddev(r_t) * sqrt(252)
 * 4. Sharpe Ratio: (mu - Rf) / sigma   [Rf = 6.25% BI-Rate / SBN 10Y Indonesia]
 * 5. Sortino Ratio: (mu - Rf) / downside_sigma
 * 6. CAPM Beta: Cov(r_asset, r_market) / Var(r_market) vs IHSG (^JKSE)
 * 7. CAPM Expected Return: E(R_i) = Rf + Beta * (E(R_m) - Rf)
 * 8. Parametric Value at Risk (VaR 95%): 1.645 * sigma_daily (and * sqrt(21) for 1 month)
 * 9. Maximum Drawdown (MDD): max((Peak_t - P_t) / Peak_t)
 * 10. RSI-14 & SMA-7 / SMA-20 trend momentum
 */
object InvestmentRiskEngine {

    const val TRADING_DAYS_PER_YEAR = 252.0
    const val TRADING_DAYS_PER_MONTH = 21.0
    const val RISK_FREE_RATE_ID = 0.0625 // 6.25% benchmark BI-Rate / SBN 10Y
    const val Z_SCORE_95 = 1.64485

    fun calculateLogReturns(prices: List<Double>): List<Double> {
        if (prices.size < 2) return emptyList()
        val result = ArrayList<Double>(prices.size - 1)
        for (i in 1 until prices.size) {
            val prev = prices[i - 1]
            val curr = prices[i]
            if (prev > 0.0 && curr > 0.0) {
                result.add(ln(curr / prev))
            }
        }
        return result
    }

    fun calculateMaxDrawdown(prices: List<Double>): Double {
        if (prices.size < 2) return 0.0
        var peak = prices.first()
        var maxDd = 0.0
        for (p in prices) {
            if (p > peak) peak = p
            if (peak > 0.0) {
                val dd = (peak - p) / peak
                if (dd > maxDd) maxDd = dd
            }
        }
        return maxDd.coerceIn(0.0, 1.0)
    }

    fun calculateRsi(prices: List<Double>, period: Int = 14): Double {
        if (prices.size <= period) return 50.0
        var gains = 0.0
        var losses = 0.0
        val start = prices.size - period
        for (i in start until prices.size) {
            val diff = prices[i] - prices[i - 1]
            if (diff >= 0) gains += diff else losses += -diff
        }
        val avgGain = gains / period
        val avgLoss = losses / period
        if (avgLoss == 0.0) return if (avgGain > 0.0) 100.0 else 50.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
    }

    fun calculateSma(prices: List<Double>, period: Int): Double {
        if (prices.isEmpty()) return 0.0
        val slice = prices.takeLast(min(period, prices.size))
        return slice.average()
    }

    fun analyzeAsset(
        assetPrices: List<Double>,
        benchmarkPrices: List<Double>,
        riskFreeRateAnnual: Double = RISK_FREE_RATE_ID
    ): EconomicRiskMetrics {
        val returns = calculateLogReturns(assetPrices)
        if (returns.size < 3) {
            val latest = assetPrices.lastOrNull() ?: 0.0
            return EconomicRiskMetrics(
                dailyMeanReturnPct = 0.0,
                annualizedReturnPct = 0.0,
                annualizedVolatilityPct = 0.0,
                sharpeRatio = 0.0,
                sortinoRatio = 0.0,
                betaCapm = 1.0,
                capmExpectedReturnPct = riskFreeRateAnnual * 100.0,
                var95DailyPct = 0.0,
                var95MonthlyPct = 0.0,
                maxDrawdownPct = 0.0,
                rsi14 = 50.0,
                sma7Idr = latest,
                sma20Idr = latest,
                riskScore = 50,
                riskTier = RiskTier.MODERATE,
                quantitativeSignal = "NETRAL"
            )
        }

        val meanDaily = returns.average()
        val varianceDaily = returns.sumOf { (it - meanDaily).pow(2) } / (returns.size - 1).coerceAtLeast(1)
        val stdDaily = sqrt(varianceDaily.coerceAtLeast(0.0))

        val annualizedReturn = meanDaily * TRADING_DAYS_PER_YEAR
        val annualizedVol = stdDaily * sqrt(TRADING_DAYS_PER_YEAR)

        // Sharpe Ratio: (mu - Rf) / sigma
        val sharpe = if (annualizedVol > 1e-6) {
            (annualizedReturn - riskFreeRateAnnual) / annualizedVol
        } else 0.0

        // Sortino Ratio: downside deviation below daily Rf
        val dailyRf = riskFreeRateAnnual / TRADING_DAYS_PER_YEAR
        val downsideSqSum = returns.sumOf { r ->
            val diff = min(0.0, r - dailyRf)
            diff * diff
        }
        val downsideDaily = sqrt(downsideSqSum / returns.size)
        val downsideAnnual = downsideDaily * sqrt(TRADING_DAYS_PER_YEAR)
        val sortino = if (downsideAnnual > 1e-6) {
            (annualizedReturn - riskFreeRateAnnual) / downsideAnnual
        } else sharpe

        // CAPM Beta vs Market Benchmark (IHSG)
        val benchReturns = calculateLogReturns(benchmarkPrices)
        val alignedCount = min(returns.size, benchReturns.size)
        val (beta, marketAnnualReturn) = if (alignedCount >= 5) {
            val aSlice = returns.takeLast(alignedCount)
            val mSlice = benchReturns.takeLast(alignedCount)
            val aMean = aSlice.average()
            val mMean = mSlice.average()
            var cov = 0.0
            var varM = 0.0
            for (i in 0 until alignedCount) {
                cov += (aSlice[i] - aMean) * (mSlice[i] - mMean)
                varM += (mSlice[i] - mMean).pow(2)
            }
            val computedBeta = if (varM > 1e-10) (cov / varM).coerceIn(-1.5, 3.0) else 1.0
            val mAnnual = (mMean * TRADING_DAYS_PER_YEAR).coerceIn(-0.15, 0.25)
            computedBeta to mAnnual
        } else {
            1.0 to 0.105 // 10.5% long-term IHSG average benchmark
        }

        // CAPM Expected Return: E(R_i) = Rf + Beta * (E(R_m) - Rf)
        val marketRiskPremium = max(0.04, marketAnnualReturn - riskFreeRateAnnual)
        val capmExpected = riskFreeRateAnnual + beta * marketRiskPremium

        // Parametric Value at Risk (VaR 95%)
        val var95Daily = (Z_SCORE_95 * stdDaily - meanDaily).coerceAtLeast(0.0)
        val var95Monthly = (Z_SCORE_95 * stdDaily * sqrt(TRADING_DAYS_PER_MONTH) - meanDaily * TRADING_DAYS_PER_MONTH)
            .coerceAtLeast(var95Daily)

        val maxDrawdown = calculateMaxDrawdown(assetPrices)
        val rsi14 = calculateRsi(assetPrices, 14)
        val sma7 = calculateSma(assetPrices, 7)
        val sma20 = calculateSma(assetPrices, 20)

        // Composite Economic Risk Score (0-100):
        // Weighted from Annualized Volatility (45%), Max Drawdown (25%), VaR 95% Daily (15%), |Beta| (15%)
        val volComponent = (annualizedVol / 0.45).coerceIn(0.0, 1.0) * 45.0
        val ddComponent = (maxDrawdown / 0.25).coerceIn(0.0, 1.0) * 25.0
        val varComponent = (var95Daily / 0.045).coerceIn(0.0, 1.0) * 15.0
        val betaComponent = (kotlin.math.abs(beta) / 1.8).coerceIn(0.0, 1.0) * 15.0
        val riskScore = (volComponent + ddComponent + varComponent + betaComponent).roundToInt().coerceIn(5, 98)

        val riskTier = when {
            riskScore < 30 -> RiskTier.LOW
            riskScore < 55 -> RiskTier.MODERATE
            riskScore < 75 -> RiskTier.HIGH
            else -> RiskTier.VERY_HIGH
        }

        // Quantitative Baseline Signal (combined with Gemini AI Specialist for deep thesis)
        val quantSignal = when {
            sharpe >= 0.6 && rsi14 in 30.0..66.0 && sma7 >= sma20 * 0.99 -> "AKUMULASI"
            rsi14 >= 74.0 || (sharpe < -0.5 && sma7 < sma20 * 0.985) -> "WASPADA"
            else -> "NETRAL"
        }

        return EconomicRiskMetrics(
            dailyMeanReturnPct = meanDaily * 100.0,
            annualizedReturnPct = annualizedReturn * 100.0,
            annualizedVolatilityPct = annualizedVol * 100.0,
            sharpeRatio = sharpe,
            sortinoRatio = sortino,
            betaCapm = beta,
            capmExpectedReturnPct = capmExpected * 100.0,
            var95DailyPct = var95Daily * 100.0,
            var95MonthlyPct = var95Monthly * 100.0,
            maxDrawdownPct = maxDrawdown * 100.0,
            rsi14 = rsi14,
            sma7Idr = sma7,
            sma20Idr = sma20,
            riskScore = riskScore,
            riskTier = riskTier,
            quantitativeSignal = quantSignal
        )
    }
}
