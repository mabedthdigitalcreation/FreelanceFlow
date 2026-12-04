package com.example

import com.example.data.BankAccountEntity
import com.example.data.PocketBankRuleEntity
import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.domain.BudgetingEngine
import com.example.domain.SmartBankAllocationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartBankAllocationEngineTest {

    private fun sampleBanks(): List<BankAccountEntity> = listOf(
        BankAccountEntity("superbank", "Superbank", "SUPER", 5.00, 7.50, "", "", "•••• 5010", 0xFF0A3D2E, 0xFF157A4B, 0xFFC6FF2E, true, 1),
        BankAccountEntity("seabank", "SeaBank", "SEA", 3.50, 6.00, "", "", "•••• 3508", 0xFFC2410C, 0xFFF97316, 0xFFFDE047, true, 2),
        BankAccountEntity("jago", "Bank Jago", "JAGO", 3.25, 5.75, "", "", "•••• 4092", 0xFF2B1B0E, 0xFFB45309, 0xFFFBBF24, true, 3),
        BankAccountEntity("blu", "blu by BCA Digital", "BLU", 3.25, 5.50, "", "", "•••• 7731", 0xFF064E63, 0xFF0EA5E9, 0xFF67E8F9, true, 4),
        BankAccountEntity("bri", "BRI (BritAma)", "BRI", 0.70, 2.50, "", "", "•••• 1945", 0xFF002B5C, 0xFF005AA7, 0xFFFB923C, true, 5)
    )

    private fun samplePockets(): List<PocketEntity> = listOf(
        PocketEntity(BudgetingEngine.POCKET_BPJS, "BPJS", PocketType.FIXED_BILL.name, 150_000L, 150_000L, 0, "health", 0xFFEF4444, 1, true),
        PocketEntity(BudgetingEngine.POCKET_INTERNET, "Internet", PocketType.FIXED_BILL.name, 350_000L, 350_000L, 0, "wifi", 0xFF2563EB, 2, true),
        PocketEntity(BudgetingEngine.POCKET_DAILY, "Kebutuhan Harian", PocketType.PERCENTAGE.name, 4_500_000L, 3_000_000L, 45, "wallet", 0xFF10B981, 3, true),
        PocketEntity(BudgetingEngine.POCKET_EMERGENCY, "Dana Darurat", PocketType.PERCENTAGE.name, 10_000_000L, 18_000_000L, 20, "shield", 0xFF14B8A6, 4, true),
        PocketEntity(BudgetingEngine.POCKET_SAVINGS, "Tabungan / Investasi", PocketType.PERCENTAGE.name, 8_000_000L, 25_000_000L, 20, "trending", 0xFF7C3AED, 5, true),
        PocketEntity(BudgetingEngine.POCKET_REWARD, "Self-Reward", PocketType.AUTO_REMAINDER.name, 1_500_000L, 2_000_000L, 15, "gift", 0xFFF59E0B, 6, true)
    )

    @Test
    fun computeWalletPlan_routesSavingsToHighestYieldSuperbankAndConservesExactRupiah() {
        val pockets = samplePockets()
        val plan = SmartBankAllocationEngine.computeWalletPlan(pockets, sampleBanks())

        val expectedTotal = pockets.sumOf { it.balance }
        assertEquals(expectedTotal, plan.totalAllocated)
        assertEquals(expectedTotal, plan.cards.sumOf { it.allocatedAmount })
        assertEquals("superbank", plan.highestYieldBank?.id)

        val superbankCard = plan.cards.first { it.bank.id == "superbank" }
        assertTrue(superbankCard.isTopSavingsBank)
        // Superbank receives 100% Savings (8M) + 40% Emergency (4M) = 12M
        assertEquals(12_000_000L, superbankCard.allocatedAmount)

        val seabankCard = plan.cards.first { it.bank.id == "seabank" }
        // SeaBank receives 60% Emergency (6M)
        assertEquals(6_000_000L, seabankCard.allocatedAmount)

        val jagoCard = plan.cards.first { it.bank.id == "jago" }
        // Bank Jago receives Fixed Bills (500k) + 70% Daily (3.15M) = 3.65M
        assertEquals(3_650_000L, jagoCard.allocatedAmount)

        val bluCard = plan.cards.first { it.bank.id == "blu" }
        // blu receives 100% Self-Reward (1.5M)
        assertEquals(1_500_000L, bluCard.allocatedAmount)

        val briCard = plan.cards.first { it.bank.id == "bri" }
        // BRI receives 30% Daily (1.35M)
        assertEquals(1_350_000L, briCard.allocatedAmount)

        assertTrue("Extra gain vs BRI should be strongly positive", plan.extraAnnualGainVsBriIdr > 500_000L)
    }

    @Test
    fun computeWalletPlan_dynamicallySwitchesSavingsWinnerWhenRateChanges() {
        val updatedBanks = sampleBanks().map {
            if (it.id == "seabank") it.copy(savingsRatePct = 6.25) else it
        }
        val plan = SmartBankAllocationEngine.computeWalletPlan(samplePockets(), updatedBanks)

        assertEquals("seabank", plan.highestYieldBank?.id)
        val seabankCard = plan.cards.first { it.bank.id == "seabank" }
        assertTrue(seabankCard.isTopSavingsBank)
        assertTrue(seabankCard.pocketSlices.any { it.pocketId == BudgetingEngine.POCKET_SAVINGS && it.shareOfPocketPct == 100 })
    }

    @Test
    fun computeWalletPlan_honorsUserCustomSingleAndSplitBankRulesWithExactConservation() {
        val pockets = samplePockets()
        val customRules = listOf(
            // User wants Tabungan split 75% Superbank + 25% blu
            PocketBankRuleEntity(BudgetingEngine.POCKET_SAVINGS, "superbank", 75, "blu"),
            // User wants 100% Daily in BRI
            PocketBankRuleEntity(BudgetingEngine.POCKET_DAILY, "bri", 100, null)
        )
        val plan = SmartBankAllocationEngine.computeWalletPlan(pockets, sampleBanks(), customRules)

        assertTrue(plan.hasCustomRules)
        assertEquals(pockets.sumOf { it.balance }, plan.cards.sumOf { it.allocatedAmount })

        // Superbank: 75% of 8M (6M) + 40% default Emergency (4M) = 10M
        assertEquals(10_000_000L, plan.cards.first { it.bank.id == "superbank" }.allocatedAmount)
        // blu: 25% of 8M (2M) + 100% Self-Reward (1.5M) = 3.5M
        assertEquals(3_500_000L, plan.cards.first { it.bank.id == "blu" }.allocatedAmount)
        // BRI: 100% Daily (4.5M)
        assertEquals(4_500_000L, plan.cards.first { it.bank.id == "bri" }.allocatedAmount)
    }

    @Test
    fun computeIncomeBankRouting_conservesExactIncomeNominal() {
        val pockets = samplePockets()
        val preview = BudgetingEngine.calculateSmartAllocation(
            incomeAmount = 10_000_000L,
            pockets = pockets,
            paidFixedBillsThisMonth = emptyMap(),
            manualOverrides = emptyMap(),
            autoRemainderForReward = true
        )
        val routing = SmartBankAllocationEngine.computeIncomeBankRouting(preview, sampleBanks())
        assertEquals(10_000_000L, routing.sumOf { it.transferAmount })
        assertTrue(routing.any { it.bank.id == "superbank" && it.isTopSavingsBank })
    }
}
