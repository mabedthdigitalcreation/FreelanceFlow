package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiInvestmentAnalysis
import com.example.ai.InvestmentAiAgent
import com.example.data.InvestmentMarketRepository
import com.example.domain.EconomicRiskMetrics
import com.example.domain.InvestmentRiskEngine
import com.example.domain.MarketAsset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "InvestmentViewModel"

sealed interface AiAnalysisUiState {
    data object Idle : AiAnalysisUiState
    data object Loading : AiAnalysisUiState
    data class Success(val analysis: AiInvestmentAnalysis) : AiAnalysisUiState
    data class Error(val message: String) : AiAnalysisUiState
}

sealed interface AiQaUiState {
    data object Idle : AiQaUiState
    data object Loading : AiQaUiState
    data class Streaming(val text: String) : AiQaUiState
    data class Success(val text: String) : AiQaUiState
    data class Error(val message: String) : AiQaUiState
}

data class InvestmentUiState(
    val isLoadingMarket: Boolean = true,
    val isAnyLive: Boolean = false,
    val usdIdrRate: Double = 15_950.0,
    val assets: List<MarketAsset> = emptyList(),
    val metricsBySymbol: Map<String, EconomicRiskMetrics> = emptyMap(),
    val selectedSymbol: String = "GC=F",
    val lastUpdatedMillis: Long = 0L,
    val aiAnalysisBySymbol: Map<String, AiInvestmentAnalysis> = emptyMap(),
    val aiAnalysisState: AiAnalysisUiState = AiAnalysisUiState.Idle,
    val aiQaState: AiQaUiState = AiQaUiState.Idle,
    val lastQuestion: String = ""
) {
    val selectedAsset: MarketAsset?
        get() = assets.firstOrNull { it.symbol == selectedSymbol } ?: assets.firstOrNull()

    val selectedMetrics: EconomicRiskMetrics?
        get() = selectedAsset?.let { metricsBySymbol[it.symbol] }
}

class InvestmentViewModel(
    private val marketRepository: InvestmentMarketRepository,
    private val aiAgent: InvestmentAiAgent
) : ViewModel() {

    private val _uiState = MutableStateFlow(InvestmentUiState())
    val uiState: StateFlow<InvestmentUiState> = _uiState.asStateFlow()

    init {
        refreshMarketData()
    }

    fun refreshMarketData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMarket = true) }
            try {
                val snapshot = marketRepository.fetchMarketSnapshot()
                val metricsMap = snapshot.assets.associate { asset ->
                    asset.symbol to InvestmentRiskEngine.analyzeAsset(
                        assetPrices = asset.historicalPricesIdr,
                        benchmarkPrices = snapshot.ihsgBenchmarkPrices
                    )
                }
                _uiState.update { cur ->
                    val validSelected = if (snapshot.assets.any { it.symbol == cur.selectedSymbol }) {
                        cur.selectedSymbol
                    } else {
                        snapshot.assets.firstOrNull()?.symbol ?: "GC=F"
                    }
                    cur.copy(
                        isLoadingMarket = false,
                        isAnyLive = snapshot.isAnyLive,
                        usdIdrRate = snapshot.usdIdrRate,
                        assets = snapshot.assets,
                        metricsBySymbol = metricsMap,
                        selectedSymbol = validSelected,
                        lastUpdatedMillis = snapshot.fetchedAtMillis
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load market snapshot", e)
                _uiState.update { it.copy(isLoadingMarket = false) }
            }
        }
    }

    fun selectAsset(symbol: String) {
        _uiState.update { cur ->
            val cached = cur.aiAnalysisBySymbol[symbol]
            cur.copy(
                selectedSymbol = symbol,
                aiAnalysisState = if (cached != null) AiAnalysisUiState.Success(cached) else AiAnalysisUiState.Idle,
                aiQaState = AiQaUiState.Idle,
                lastQuestion = ""
            )
        }
    }

    fun analyzeSelectedAsset(
        freelancerSavingsBalance: Long,
        runwayMonths: Double
    ) {
        val current = _uiState.value
        val asset = current.selectedAsset ?: return
        val metrics = current.selectedMetrics ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(aiAnalysisState = AiAnalysisUiState.Loading) }
            try {
                val analysis = aiAgent.analyzeAsset(
                    asset = asset,
                    metrics = metrics,
                    freelancerSavingsBalance = freelancerSavingsBalance,
                    runwayMonths = runwayMonths,
                    usdIdrRate = current.usdIdrRate
                )
                _uiState.update { state ->
                    state.copy(
                        aiAnalysisBySymbol = state.aiAnalysisBySymbol + (asset.symbol to analysis),
                        aiAnalysisState = AiAnalysisUiState.Success(analysis)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _uiState.update {
                    it.copy(aiAnalysisState = AiAnalysisUiState.Error("Analisis AI melampaui batas waktu. Ketuk Coba Lagi."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI investment analysis failed", e)
                _uiState.update {
                    it.copy(
                        aiAnalysisState = AiAnalysisUiState.Error(
                            e.localizedMessage ?: "Gagal terhubung ke AI Agent Investasi. Periksa koneksi internet."
                        )
                    )
                }
            }
        }
    }

    fun askSpecialistQuestion(
        question: String,
        freelancerSavingsBalance: Long,
        runwayMonths: Double
    ) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        val current = _uiState.value
        val asset = current.selectedAsset ?: return
        val metrics = current.selectedMetrics ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    lastQuestion = trimmed,
                    aiQaState = AiQaUiState.Loading
                )
            }
            try {
                val reply = aiAgent.askSpecialistStream(
                    question = trimmed,
                    asset = asset,
                    metrics = metrics,
                    freelancerSavingsBalance = freelancerSavingsBalance,
                    runwayMonths = runwayMonths,
                    onPartialText = { partial ->
                        _uiState.update { it.copy(aiQaState = AiQaUiState.Streaming(partial)) }
                    }
                )
                if (reply.isNotBlank()) {
                    _uiState.update { it.copy(aiQaState = AiQaUiState.Success(reply)) }
                } else {
                    _uiState.update { it.copy(aiQaState = AiQaUiState.Error("AI Agent tidak mengembalikan jawaban.")) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Q&A timed out", e)
                _uiState.update {
                    it.copy(aiQaState = AiQaUiState.Error("Waktu respons AI habis. Silakan coba lagi."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Q&A failed", e)
                _uiState.update {
                    it.copy(
                        aiQaState = AiQaUiState.Error(
                            e.localizedMessage ?: "Gagal mendapatkan jawaban dari AI Agent."
                        )
                    )
                }
            }
        }
    }

    class Factory(
        private val marketRepository: InvestmentMarketRepository,
        private val aiAgent: InvestmentAiAgent
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InvestmentViewModel(marketRepository, aiAgent) as T
        }
    }
}
