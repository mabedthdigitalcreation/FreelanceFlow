package com.example

import com.example.domain.InvestmentRiskEngine
import com.example.domain.RiskTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln

class InvestmentRiskEngineTest {

    @Test
    fun calculateLogReturns_computesExpectedNaturalLogDifferences() {
        val prices = listOf(100.0, 110.0, 99.0)
        val returns = InvestmentRiskEngine.calculateLogReturns(prices)
        assertEquals(2, returns.size)
        assertEquals(ln(110.0 / 100.0), returns[0], 1e-9)
        assertEquals(ln(99.0 / 110.0), returns[1], 1e-9)
    }

    @Test
    fun calculateMaxDrawdown_detectsLargestPeakToTroughDrop() {
        val prices = listOf(100.0, 120.0, 90.0, 115.0, 130.0, 104.0)
        // Peak 120 -> 90 is 25%; Peak 130 -> 104 is 20%
        val mdd = InvestmentRiskEngine.calculateMaxDrawdown(prices)
        assertEquals(0.25, mdd, 1e-9)
    }

    @Test
    fun calculateRsi_handlesMonotonicUpAndDownSeries() {
        val upPrices = (1..20).map { 1000.0 + it * 15.0 }
        val downPrices = (1..20).map { 2000.0 - it * 15.0 }

        assertEquals(100.0, InvestmentRiskEngine.calculateRsi(upPrices, 14), 1e-6)
        assertEquals(0.0, InvestmentRiskEngine.calculateRsi(downPrices, 14), 1e-6)
    }

    @Test
    fun calculateSma_averagesTrailingWindow() {
        val prices = listOf(10.0, 20.0, 30.0, 40.0, 50.0)
        assertEquals(40.0, InvestmentRiskEngine.calculateSma(prices, 3), 1e-9)
        assertEquals(30.0, InvestmentRiskEngine.calculateSma(prices, 10), 1e-9)
    }

    @Test
    fun analyzeAsset_steadyUptrendLowVolProducesPositiveSharpeAndLowModerateRisk() {
        // Gentle steady uptrend with small realistic oscillations
        val assetPrices = (0..35).map { day ->
            val trend = 1_500_000.0 * Math.pow(1.0012, day.toDouble())
            val wave = if (day % 2 == 0) 1.0015 else 0.9990
            trend * wave
        }
        val benchPrices = (0..35).map { day ->
            val trend = 7200.0 * Math.pow(1.0004, day.toDouble())
            val wave = if (day % 3 == 0) 1.004 else 0.998
            trend * wave
        }

        val metrics = InvestmentRiskEngine.analyzeAsset(assetPrices, benchPrices)
        assertTrue("Expected positive annualized return", metrics.annualizedReturnPct > 10.0)
        assertTrue("Expected positive Sharpe ratio", metrics.sharpeRatio > 0.5)
        assertTrue("Expected low/moderate risk score, got ${metrics.riskScore}", metrics.riskScore < 55)
        assertTrue(metrics.riskTier == RiskTier.LOW || metrics.riskTier == RiskTier.MODERATE)
        assertTrue("SMA7 should be above SMA20 in uptrend", metrics.sma7Idr > metrics.sma20Idr)
    }

    @Test
    fun analyzeAsset_highVolatilityCrashProducesHighRiskScoreAndElevatedVaR() {
        val volatilePrices = listOf(
            1000.0, 1080.0, 950.0, 1060.0, 890.0, 1020.0, 840.0, 980.0,
            790.0, 920.0, 740.0, 880.0, 710.0, 830.0, 680.0, 790.0,
            650.0, 760.0, 620.0, 730.0, 600.0
        )
        val benchPrices = (0..20).map { day ->
            val swing = if (day % 2 == 0) 1.015 else 0.985
            7000.0 * swing
        }

        val metrics = InvestmentRiskEngine.analyzeAsset(volatilePrices, benchPrices)
        assertTrue("Expected high annualized volatility", metrics.annualizedVolatilityPct > 50.0)
        assertTrue("Expected severe max drawdown", metrics.maxDrawdownPct > 35.0)
        assertTrue("Expected elevated 1D VaR", metrics.var95DailyPct > 5.0)
        assertTrue("Expected high/very high risk score, got ${metrics.riskScore}", metrics.riskScore >= 70)
    }

    @Test
    fun analyzeAsset_capmBetaTracksBenchmarkSensitivity() {
        // Construct benchmark daily log-returns alternating +/- 1% and asset = 1.5x benchmark returns
        val benchPrices = mutableListOf(7000.0)
        val assetPrices = mutableListOf(5000.0)
        val pattern = listOf(0.01, -0.008, 0.012, -0.011, 0.009, -0.007, 0.014, -0.009, 0.011, -0.01)
        for (r in pattern) {
            benchPrices.add(benchPrices.last() * kotlin.math.exp(r))
            assetPrices.add(assetPrices.last() * kotlin.math.exp(1.5 * r))
        }

        val metrics = InvestmentRiskEngine.analyzeAsset(assetPrices, benchPrices)
        assertEquals(1.5, metrics.betaCapm, 0.05)
        assertTrue(
            "CAPM expected return should exceed Rf when Beta > 0",
            metrics.capmExpectedReturnPct > InvestmentRiskEngine.RISK_FREE_RATE_ID * 100.0
        )
    }

    @Test
    fun analyzeAsset_shortSeriesReturnsSafeDefaults() {
        val metrics = InvestmentRiskEngine.analyzeAsset(listOf(1000.0, 1020.0), emptyList())
        assertEquals(1020.0, metrics.sma7Idr, 1e-6)
        assertEquals(50.0, metrics.rsi14, 1e-6)
        assertEquals(RiskTier.MODERATE, metrics.riskTier)
        assertEquals("NETRAL", metrics.quantitativeSignal)
    }
}
