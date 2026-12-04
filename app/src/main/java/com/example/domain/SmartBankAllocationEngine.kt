package com.example.domain

import com.example.data.BankAccountEntity
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.data.PocketType
import kotlin.math.roundToLong

data class BankPocketSlice(
    val pocketId: String,
    val pocketName: String,
    val pocketColorHex: Long,
    val amount: Long,
    val shareOfPocketPct: Int,
    val budgetPercentage: Int,
    val isFixedBill: Boolean,
    val isCustomRule: Boolean = false
)

data class EffectivePocketBankRule(
    val pocketId: String,
    val primaryBankId: String,
    val primarySharePct: Int,
    val secondaryBankId: String?,
    val isCustom: Boolean
) {
    val secondarySharePct: Int
        get() = if (secondaryBankId != null && secondaryBankId != primaryBankId) {
            (100 - primarySharePct).coerceIn(0, 100)
        } else 0
}

data class BankAllocationCardPlan(
    val bank: BankAccountEntity,
    val allocatedAmount: Long,
    val portfolioSharePct: Double,
    val pocketSlices: List<BankPocketSlice>,
    val estimatedAnnualInterest: Long,
    val estimatedMonthlyInterest: Long,
    val yieldRank: Int, // 1 = Highest interest rate
    val isTopSavingsBank: Boolean,
    val strategySummary: String,
    val productTip: String
)

data class BankWalletPlan(
    val cards: List<BankAllocationCardPlan> = emptyList(),
    val effectiveRules: Map<String, EffectivePocketBankRule> = emptyMap(),
    val hasCustomRules: Boolean = false,
    val totalAllocated: Long = 0L,
    val highestYieldBank: BankAccountEntity? = null,
    val weightedAverageRatePct: Double = 0.0,
    val totalAnnualInterestIdr: Long = 0L,
    val totalMonthlyInterestIdr: Long = 0L,
    val baselineBriAnnualInterestIdr: Long = 0L,
    val extraAnnualGainVsBriIdr: Long = 0L,
    val headlineRecommendation: String = ""
)

data class IncomeBankRoutingItem(
    val bank: BankAccountEntity,
    val transferAmount: Long,
    val pocketSummary: String,
    val isTopSavingsBank: Boolean
)

/**
 * Smart Multi-Bank Yield & Budgeting Allocation Engine.
 *
 * Supports both:
 * 1. Automatic Smart Yield Routing (default):
 *    - Tabungan / Investasi -> 100% to #1 highest-yield active bank (Superbank 5.0% / 7.5% deposito)
 *    - Dana Darurat -> 60% to #2 liquid daily-interest bank (SeaBank 3.5%) + 40% to #1 highest-yield bank
 *    - Tagihan Wajib (Stage 1 Fixed Bills) -> 100% to Bank Jago (separated pockets + auto-pay)
 *    - Kebutuhan Harian -> 70% to Bank Jago + 30% to BRI (ATM/cash & local merchants)
 *    - Self-Reward & Custom Pockets -> 100% to blu by BCA Digital (bluSaving 3.25%)
 * 2. User-Customized Pocket-to-Bank Rules persisted in Room SQLite (`pocket_bank_rules`):
 *    - Any pocket can be freely reassigned to 1 bank (100%) or split across 2 banks (X% / 100-X%).
 *
 * Exact Rupiah conservation: sum(cards.allocatedAmount) == sum(pockets.balance.coerceAtLeast(0L)).
 */
object SmartBankAllocationEngine {

    const val BANK_SUPERBANK = "superbank"
    const val BANK_SEABANK = "seabank"
    const val BANK_JAGO = "jago"
    const val BANK_BLU = "blu"
    const val BANK_BRI = "bri"

    fun computeWalletPlan(
        pockets: List<PocketEntity>,
        banks: List<BankAccountEntity>,
        customRules: List<PocketBankRuleEntity> = emptyList()
    ): BankWalletPlan {
        if (banks.isEmpty()) return BankWalletPlan()

        val activeBanks = banks.filter { it.isActive }.ifEmpty { banks }
        val activeBankIds = activeBanks.map { it.id }.toSet()
        val rankedByYield = activeBanks.sortedWith(
            compareByDescending<BankAccountEntity> { it.savingsRatePct }
                .thenByDescending { it.depositRatePct }
                .thenBy { it.sortOrder }
        )

        val yieldRankMap = rankedByYield
            .mapIndexed { idx, bank -> bank.id to (idx + 1) }
            .toMap()

        val topSavingsBank = rankedByYield.first()
        val runnerUpYieldBank = rankedByYield.getOrNull(1) ?: topSavingsBank

        val jagoBank = activeBanks.firstOrNull { it.id == BANK_JAGO }
        val bluBank = activeBanks.firstOrNull { it.id == BANK_BLU }
        val briBank = activeBanks.firstOrNull { it.id == BANK_BRI }
        val seabank = activeBanks.firstOrNull { it.id == BANK_SEABANK }

        val emergencyLiquidBank = when {
            seabank != null && seabank.id != topSavingsBank.id -> seabank
            else -> runnerUpYieldBank
        }
        val billsAndDailyPrimaryBank = jagoBank ?: bluBank ?: emergencyLiquidBank
        val dailyCashBank = briBank ?: billsAndDailyPrimaryBank
        val rewardBank = bluBank ?: jagoBank ?: runnerUpYieldBank

        val customRuleMap = customRules.associateBy { it.pocketId }
        val effectiveRules = linkedMapOf<String, EffectivePocketBankRule>()
        val slicesByBank = linkedMapOf<String, MutableList<BankPocketSlice>>()
        banks.forEach { slicesByBank[it.id] = mutableListOf() }

        fun addSlice(
            bankId: String,
            pocket: PocketEntity,
            amount: Long,
            sharePct: Int,
            isCustom: Boolean
        ) {
            if (amount < 0L) return
            slicesByBank.getOrPut(bankId) { mutableListOf() }.add(
                BankPocketSlice(
                    pocketId = pocket.id,
                    pocketName = pocket.name,
                    pocketColorHex = pocket.colorHex,
                    amount = amount,
                    shareOfPocketPct = sharePct,
                    budgetPercentage = pocket.percentage,
                    isFixedBill = pocket.pocketType() == PocketType.FIXED_BILL,
                    isCustomRule = isCustom
                )
            )
        }

        fun defaultRuleFor(pocket: PocketEntity): EffectivePocketBankRule {
            return when {
                pocket.id == BudgetingEngine.POCKET_SAVINGS -> EffectivePocketBankRule(
                    pocketId = pocket.id,
                    primaryBankId = topSavingsBank.id,
                    primarySharePct = 100,
                    secondaryBankId = null,
                    isCustom = false
                )

                pocket.id == BudgetingEngine.POCKET_EMERGENCY -> {
                    if (emergencyLiquidBank.id != topSavingsBank.id) {
                        EffectivePocketBankRule(
                            pocketId = pocket.id,
                            primaryBankId = emergencyLiquidBank.id,
                            primarySharePct = 60,
                            secondaryBankId = topSavingsBank.id,
                            isCustom = false
                        )
                    } else {
                        EffectivePocketBankRule(
                            pocketId = pocket.id,
                            primaryBankId = topSavingsBank.id,
                            primarySharePct = 100,
                            secondaryBankId = null,
                            isCustom = false
                        )
                    }
                }

                pocket.pocketType() == PocketType.FIXED_BILL -> EffectivePocketBankRule(
                    pocketId = pocket.id,
                    primaryBankId = billsAndDailyPrimaryBank.id,
                    primarySharePct = 100,
                    secondaryBankId = null,
                    isCustom = false
                )

                pocket.id == BudgetingEngine.POCKET_DAILY -> {
                    if (dailyCashBank.id != billsAndDailyPrimaryBank.id) {
                        EffectivePocketBankRule(
                            pocketId = pocket.id,
                            primaryBankId = billsAndDailyPrimaryBank.id,
                            primarySharePct = 70,
                            secondaryBankId = dailyCashBank.id,
                            isCustom = false
                        )
                    } else {
                        EffectivePocketBankRule(
                            pocketId = pocket.id,
                            primaryBankId = billsAndDailyPrimaryBank.id,
                            primarySharePct = 100,
                            secondaryBankId = null,
                            isCustom = false
                        )
                    }
                }

                pocket.id == BudgetingEngine.POCKET_REWARD || pocket.pocketType() == PocketType.AUTO_REMAINDER ->
                    EffectivePocketBankRule(
                        pocketId = pocket.id,
                        primaryBankId = rewardBank.id,
                        primarySharePct = 100,
                        secondaryBankId = null,
                        isCustom = false
                    )

                else -> {
                    val target = if (pocket.name.contains("tabung", ignoreCase = true) ||
                        pocket.name.contains("invest", ignoreCase = true) ||
                        pocket.name.contains("pajak", ignoreCase = true)
                    ) topSavingsBank else rewardBank
                    EffectivePocketBankRule(
                        pocketId = pocket.id,
                        primaryBankId = target.id,
                        primarySharePct = 100,
                        secondaryBankId = null,
                        isCustom = false
                    )
                }
            }
        }

        for (pocket in pockets) {
            val balance = pocket.balance.coerceAtLeast(0L)
            val custom = customRuleMap[pocket.id]
            val rule = if (custom != null && custom.primaryBankId in activeBankIds) {
                val validSecondary = custom.secondaryBankId?.takeIf {
                    it in activeBankIds && it != custom.primaryBankId
                }
                val cleanPrimaryPct = if (validSecondary != null) {
                    custom.primarySharePct.coerceIn(5, 95)
                } else {
                    100
                }
                EffectivePocketBankRule(
                    pocketId = pocket.id,
                    primaryBankId = custom.primaryBankId,
                    primarySharePct = cleanPrimaryPct,
                    secondaryBankId = validSecondary,
                    isCustom = true
                )
            } else {
                defaultRuleFor(pocket)
            }

            effectiveRules[pocket.id] = rule

            val secId = rule.secondaryBankId
            if (secId != null && rule.primarySharePct in 1..99) {
                val primaryAmount = (balance * rule.primarySharePct.toLong()) / 100L
                val secondaryAmount = balance - primaryAmount
                addSlice(rule.primaryBankId, pocket, primaryAmount, rule.primarySharePct, rule.isCustom)
                addSlice(secId, pocket, secondaryAmount, 100 - rule.primarySharePct, rule.isCustom)
            } else {
                addSlice(rule.primaryBankId, pocket, balance, 100, rule.isCustom)
            }
        }

        val totalAllocated = pockets.sumOf { it.balance.coerceAtLeast(0L) }
        val hasCustom = effectiveRules.values.any { it.isCustom }

        val cards = banks
            .sortedWith(
                compareByDescending<BankAccountEntity> { it.isActive }
                    .thenBy { yieldRankMap[it.id] ?: (100 + it.sortOrder) }
            )
            .map { bank ->
                val slices = slicesByBank[bank.id].orEmpty()
                val amount = slices.sumOf { it.amount }
                val sharePct = if (totalAllocated > 0L) (amount * 100.0) / totalAllocated else 0.0
                val annualInterest = (amount * (bank.savingsRatePct / 100.0)).roundToLong()
                val monthlyInterest = (annualInterest / 12.0).roundToLong()
                val rank = yieldRankMap[bank.id] ?: (activeBanks.size + 1)
                val isTop = bank.id == topSavingsBank.id && bank.isActive

                BankAllocationCardPlan(
                    bank = bank,
                    allocatedAmount = amount,
                    portfolioSharePct = sharePct,
                    pocketSlices = slices,
                    estimatedAnnualInterest = annualInterest,
                    estimatedMonthlyInterest = monthlyInterest,
                    yieldRank = rank,
                    isTopSavingsBank = isTop,
                    strategySummary = buildStrategySummary(bank, isTop, emergencyLiquidBank.id, slices),
                    productTip = buildProductTip(bank, isTop)
                )
            }

        val totalAnnualInterest = cards.sumOf { it.estimatedAnnualInterest }
        val totalMonthlyInterest = (totalAnnualInterest / 12.0).roundToLong()
        val weightedRate = if (totalAllocated > 0L) {
            cards.sumOf { it.allocatedAmount.toDouble() * it.bank.savingsRatePct } / totalAllocated.toDouble()
        } else {
            topSavingsBank.savingsRatePct
        }

        val briRate = banks.firstOrNull { it.id == BANK_BRI }?.savingsRatePct ?: 0.70
        val baselineBriAnnual = (totalAllocated * (briRate / 100.0)).roundToLong()
        val extraGain = (totalAnnualInterest - baselineBriAnnual).coerceAtLeast(0L)

        val headline = if (hasCustom) {
            "Menggunakan aturan alokasi bank kustom Anda (${effectiveRules.values.count { it.isCustom }} kantong disesuaikan). " +
                "Bank bunga tertinggi saat ini: ${topSavingsBank.bankName} (${formatRateShort(topSavingsBank.savingsRatePct)}% p.a.)."
        } else {
            "Tabungan 100% diarahkan ke ${topSavingsBank.bankName} " +
                "(${formatRateShort(topSavingsBank.savingsRatePct)}% tabungan / ${formatRateShort(topSavingsBank.depositRatePct)}% deposito) " +
                "sebagai bank berbunga tertinggi, sementara pos harian & tagihan dipisah agar budget konsisten."
        }

        return BankWalletPlan(
            cards = cards,
            effectiveRules = effectiveRules,
            hasCustomRules = hasCustom,
            totalAllocated = totalAllocated,
            highestYieldBank = topSavingsBank,
            weightedAverageRatePct = weightedRate,
            totalAnnualInterestIdr = totalAnnualInterest,
            totalMonthlyInterestIdr = totalMonthlyInterest,
            baselineBriAnnualInterestIdr = baselineBriAnnual,
            extraAnnualGainVsBriIdr = extraGain,
            headlineRecommendation = headline
        )
    }

    /**
     * Converts a single income allocation preview into exact bank-by-bank transfer instructions,
     * honoring any user-customized pocket-to-bank allocation rules saved in SQL.
     */
    fun computeIncomeBankRouting(
        preview: AllocationPreviewResult,
        banks: List<BankAccountEntity>,
        customRules: List<PocketBankRuleEntity> = emptyList()
    ): List<IncomeBankRoutingItem> {
        if (preview.totalAllocatedFinal <= 0L || banks.isEmpty()) return emptyList()
        val syntheticPockets = preview.allItems
            .filter { it.finalAmount > 0L }
            .map { item -> item.pocket.copy(balance = item.finalAmount) }

        val plan = computeWalletPlan(syntheticPockets, banks, customRules)
        return plan.cards
            .filter { it.allocatedAmount > 0L }
            .map { card ->
                val summary = card.pocketSlices
                    .filter { it.amount > 0L }
                    .joinToString(" + ") { slice ->
                        if (slice.shareOfPocketPct < 100) {
                            "${slice.pocketName} (${slice.shareOfPocketPct}%)"
                        } else {
                            slice.pocketName
                        }
                    }
                IncomeBankRoutingItem(
                    bank = card.bank,
                    transferAmount = card.allocatedAmount,
                    pocketSummary = summary,
                    isTopSavingsBank = card.isTopSavingsBank
                )
            }
    }

    private fun buildStrategySummary(
        bank: BankAccountEntity,
        isTopSavingsBank: Boolean,
        emergencyLiquidId: String,
        slices: List<BankPocketSlice>
    ): String {
        if (!bank.isActive) return "Akun nonaktif — dana dialihkan ke bank aktif lain."
        if (slices.any { it.isCustomRule }) {
            val names = slices.joinToString(", ") {
                if (it.shareOfPocketPct < 100) "${it.pocketName} ${it.shareOfPocketPct}%" else it.pocketName
            }
            return "Aturan alokasi kustom aktif: menampung $names."
        }
        return when {
            isTopSavingsBank -> "Prioritas #1 Tabungan & 40% Dana Darurat karena bunga paling tinggi."
            bank.id == emergencyLiquidId -> "60% Dana Darurat likuid — bunga cair harian & cepat ditarik saat genting."
            bank.id == BANK_JAGO -> "Pos Tagihan Wajib & 70% Kebutuhan Harian lewat fitur Kantong terpisah."
            bank.id == BANK_BLU -> "Pos Self-Reward & kantong kustom agar terpisah dari uang pokok."
            bank.id == BANK_BRI -> "30% Operasional tunai & hub penerimaan klien (jangan endapkan tabungan)."
            else -> "Rekening pendukung diversifikasi kas freelancer."
        }
    }

    private fun buildProductTip(bank: BankAccountEntity, isTopSavingsBank: Boolean): String = when (bank.id) {
        BANK_SUPERBANK -> "Simpan di Saku (5%) untuk fleksibel atau Deposito 1–3 bln (7,5%) / Celengan (10%)."
        BANK_SEABANK -> "Bunga 3,5% cair tiap hari tanpa lock-in; manfaatkan gratis transfer 100x/bln."
        BANK_JAGO -> "Aktifkan Kantong Bayar khusus BPJS & Internet agar bebas lupa bayar."
        BANK_BLU -> "Gunakan bluSaving (3,25%) atau bluDeposit (5,5%) yang bebas penalti cair awal."
        BANK_BRI -> "Terima transfer klien di sini lalu segera split ke bank bunga tinggi tiap income masuk."
        else -> if (isTopSavingsBank) "Maksimalkan produk tabungan berbunga tertinggi." else bank.specialRateNote
    }

    fun formatRateShort(rate: Double): String {
        val text = String.format(java.util.Locale("id", "ID"), "%.2f", rate)
        return text.trimEnd('0').trimEnd(',')
    }
}
