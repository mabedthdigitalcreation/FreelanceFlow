package com.example.ai

import android.util.Log
import com.example.domain.EconomicRiskMetrics
import com.example.domain.MarketAsset
import com.example.util.formatRupiah
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "InvestmentAiAgent"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class InvestmentAction(val label: String) {
    BUY("BUY"),
    HOLD("HOLD"),
    SELL("SELL")
}

data class AiInvestmentAnalysis(
    val symbol: String,
    val action: InvestmentAction,
    val confidencePercent: Int,
    val riskLevel: String,
    val headline: String,
    val deepAnalysis: String,
    val economicFormulaSummary: String,
    val freelancerBudgetAdvice: String,
    val targetEntryZone: String,
    val stopLossOrTakeProfit: String,
    val keyCatalysts: List<String>
)

/**
 * Gemini-powered AI Investment Specialist Agent built on Firebase AI Logic (App Check attested).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) and strict structured JSON Schema output.
 */
class InvestmentAiAgent {

    private val specialistSystemInstruction = content {
        text(
            """
            Kamu adalah AI Agent Spesialis Investasi & Ekonom Kuantitatif bersertifikat CFA untuk freelancer Indonesia di aplikasi FreelanceFlow.
            Tugasmu adalah menganalisis pergerakan harga Emas & Saham IDX secara mendalam berdasarkan data historis aktual dan metrik rumus ekonomi kuantitatif (Volatilitas tahunan sigma, Sharpe Ratio, Sortino Ratio, CAPM Beta & Expected Return, Value at Risk 95%, Maximum Drawdown, RSI-14, serta tren SMA-7 vs SMA-20).
            Selalu berikan rekomendasi tegas BUY, HOLD, atau SELL yang objektif, rasional, berbasis data angka yang diberikan, serta sesuaikan saran nominal/porsi investasi dengan profil freelancer (saldo Kantong Tabungan/Investasi dan ketahanan Dana Darurat / Runway).
            Gunakan Bahasa Indonesia yang profesional, jernih, ringkas namun mendalam, tanpa klaim keuntungan pasti.
            """.trimIndent()
        )
    }

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf("BUY", "HOLD", "SELL"),
                description = "Rekomendasi keputusan investasi utama berdasarkan analisis harga dan rumus risiko ekonomi"
            ),
            "confidencePercent" to Schema.integer(
                description = "Tingkat keyakinan analisis antara 50 sampai 95"
            ),
            "riskLevel" to Schema.enumeration(
                values = listOf("RENDAH", "MODERAT", "TINGGI", "SANGAT_TINGGI"),
                description = "Tingkat risiko investasi berdasarkan Volatilitas, VaR 95%, Beta CAPM, dan Max Drawdown"
            ),
            "headline" to Schema.string(
                description = "Ringkasan tesis investasi 1 kalimat padat (maksimal 120 karakter)"
            ),
            "deepAnalysis" to Schema.string(
                description = "Analisis mendalam pergerakan harga, momentum RSI-14, persilangan SMA-7 vs SMA-20, dan prospek aset dalam 3-4 kalimat"
            ),
            "economicFormulaSummary" to Schema.string(
                description = "Penjelasan kuantitatif bagaimana Sharpe Ratio, CAPM Beta, VaR 95%, dan Volatilitas mendukung keputusan BUY/HOLD/SELL"
            ),
            "freelancerBudgetAdvice" to Schema.string(
                description = "Saran porsi alokasi spesifik dari saldo Tabungan/Investasi freelancer dengan mempertimbangkan status Runway dana darurat"
            ),
            "targetEntryZone" to Schema.string(
                description = "Kisaran harga beli/akumulasi atau area pantauan dalam Rupiah"
            ),
            "stopLossOrTakeProfit" to Schema.string(
                description = "Rekomendasi batas risiko (stop loss) dan target profit (take profit) dalam Rupiah atau persen"
            ),
            "keyCatalysts" to Schema.array(
                items = Schema.string(),
                description = "3 faktor pendorong atau risiko utama yang wajib dipantau investor"
            )
        )
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = specialistSystemInstruction
        )
    }

    private val fallbackStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = specialistSystemInstruction
        )
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryQaModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = specialistSystemInstruction
        )
    }

    private val fallbackQaModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = specialistSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeAsset(
        asset: MarketAsset,
        metrics: EconomicRiskMetrics,
        freelancerSavingsBalance: Long,
        runwayMonths: Double,
        usdIdrRate: Double
    ): AiInvestmentAnalysis {
        val recentPrices = asset.historicalPricesIdr.takeLast(12).joinToString(", ") {
            formatRupiah(it.toLong())
        }
        val prompt = buildString {
            appendLine("Lakukan analisis investasi mendalam dan keluarkan rekomendasi BUY / HOLD / SELL untuk aset berikut:")
            appendLine("- Aset: ${asset.displayName} (${asset.shortCode} / ${asset.symbol})")
            appendLine("- Kategori: ${asset.category.label} | Sektor: ${asset.sector}")
            appendLine("- Harga Saat Ini: ${formatRupiah(asset.currentPriceIdr.toLong())}${asset.unitLabel} (Perubahan 24j: ${String.format(Locale.US, "%+.2f", asset.change24hPercent)}%)")
            appendLine("- Kurs USD/IDR: Rp${String.format(Locale.US, "%.0f", usdIdrRate)}")
            appendLine("- 12 Harga Penutupan Terakhir: [$recentPrices]")
            appendLine()
            appendLine("HASIL PERHITUNGAN RUMUS EKONOMI & RISIKO KUANTITATIF (Rf = 6.25% BI-Rate):")
            appendLine("- Expected Return Tahunan (mu): ${String.format(Locale.US, "%.2f", metrics.annualizedReturnPct)}%")
            appendLine("- Volatilitas Tahunan (sigma): ${String.format(Locale.US, "%.2f", metrics.annualizedVolatilityPct)}%")
            appendLine("- Sharpe Ratio: ${String.format(Locale.US, "%.2f", metrics.sharpeRatio)}")
            appendLine("- Sortino Ratio: ${String.format(Locale.US, "%.2f", metrics.sortinoRatio)}")
            appendLine("- CAPM Beta vs IHSG: ${String.format(Locale.US, "%.2f", metrics.betaCapm)} | CAPM E(R): ${String.format(Locale.US, "%.2f", metrics.capmExpectedReturnPct)}%")
            appendLine("- Parametric VaR 95% (1 Hari): -${String.format(Locale.US, "%.2f", metrics.var95DailyPct)}% | VaR 95% (1 Bulan): -${String.format(Locale.US, "%.2f", metrics.var95MonthlyPct)}%")
            appendLine("- Maximum Drawdown (MDD): -${String.format(Locale.US, "%.2f", metrics.maxDrawdownPct)}%")
            appendLine("- Teknikal: RSI-14 = ${String.format(Locale.US, "%.1f", metrics.rsi14)}, SMA-7 = ${formatRupiah(metrics.sma7Idr.toLong())}, SMA-20 = ${formatRupiah(metrics.sma20Idr.toLong())}")
            appendLine("- Skor Risiko Komposit: ${metrics.riskScore}/100 (${metrics.riskTier.label})")
            appendLine()
            appendLine("PROFIL KEUANGAN FREELANCER SAAT INI (DARI SQL FREELANCEFLOW):")
            appendLine("- Saldo Kantong Tabungan/Investasi: ${formatRupiah(freelancerSavingsBalance)}")
            appendLine("- Ketahanan Dana Darurat (Runway): ${String.format(Locale.US, "%.1f", runwayMonths)} bulan")
        }

        val jsonString = runWithFallback(
            primary = primaryStructuredModel,
            fallback = fallbackStructuredModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Agent tidak mengembalikan respons JSON.")
        }

        val obj = JSONObject(jsonString)
        val actionStr = obj.optString("action", "HOLD").uppercase(Locale.US)
        val action = when (actionStr) {
            "BUY" -> InvestmentAction.BUY
            "SELL" -> InvestmentAction.SELL
            else -> InvestmentAction.HOLD
        }
        val catalystsArr = obj.optJSONArray("keyCatalysts")
        val catalysts = buildList {
            if (catalystsArr != null) {
                for (i in 0 until catalystsArr.length()) {
                    val item = catalystsArr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }

        return AiInvestmentAnalysis(
            symbol = asset.symbol,
            action = action,
            confidencePercent = obj.optInt("confidencePercent", 75).coerceIn(50, 99),
            riskLevel = obj.optString("riskLevel", metrics.riskTier.label),
            headline = obj.optString("headline", "Analisis selesai untuk ${asset.shortCode}"),
            deepAnalysis = obj.optString("deepAnalysis", ""),
            economicFormulaSummary = obj.optString("economicFormulaSummary", ""),
            freelancerBudgetAdvice = obj.optString("freelancerBudgetAdvice", ""),
            targetEntryZone = obj.optString("targetEntryZone", formatRupiah(asset.currentPriceIdr.toLong())),
            stopLossOrTakeProfit = obj.optString("stopLossOrTakeProfit", "-"),
            keyCatalysts = catalysts
        )
    }

    suspend fun askSpecialistStream(
        question: String,
        asset: MarketAsset,
        metrics: EconomicRiskMetrics,
        freelancerSavingsBalance: Long,
        runwayMonths: Double,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            Konteks Aset Terpilih: ${asset.displayName} (${asset.shortCode})
            Harga: ${formatRupiah(asset.currentPriceIdr.toLong())}${asset.unitLabel} (${String.format(Locale.US, "%+.2f", asset.change24hPercent)}%)
            Metrik Risiko Ekonomi: Volatilitas=${String.format(Locale.US, "%.2f", metrics.annualizedVolatilityPct)}%, Sharpe=${String.format(Locale.US, "%.2f", metrics.sharpeRatio)}, Beta=${String.format(Locale.US, "%.2f", metrics.betaCapm)}, VaR95%(1H)=-${String.format(Locale.US, "%.2f", metrics.var95DailyPct)}%, MDD=-${String.format(Locale.US, "%.2f", metrics.maxDrawdownPct)}%, RSI-14=${String.format(Locale.US, "%.1f", metrics.rsi14)}
            Profil User Freelancer: Saldo Investasi ${formatRupiah(freelancerSavingsBalance)}, Runway ${String.format(Locale.US, "%.1f", runwayMonths)} bulan.

            Pertanyaan User: $question

            Jawab dengan ringkas, jelas, terstruktur (maksimal 5 kalimat padat), berbasis angka di atas, dalam Bahasa Indonesia.
        """.trimIndent()

        return runWithFallback(
            primary = primaryQaModel,
            fallback = fallbackQaModel
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
