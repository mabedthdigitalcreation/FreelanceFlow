package com.example

import com.example.data.PocketEntity
import com.example.data.PocketType
import com.example.domain.BudgetingEngine
import com.example.domain.RunwayHealth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetingEngineTest {

    private fun samplePockets(): List<PocketEntity> = listOf(
        PocketEntity("bpjs", "BPJS", PocketType.FIXED_BILL.name, 0L, 150_000L, 0, "health", 0xFFF43F5EL, 1, true),
        PocketEntity("internet", "Internet", PocketType.FIXED_BILL.name, 0L, 350_000L, 0, "wifi", 0xFF0EA5E9L, 2, true),
        PocketEntity("daily", "Kebutuhan Harian", PocketType.PERCENTAGE.name, 0L, 3_000_000L, 45, "wallet", 0xFF10B981L, 3, true),
        PocketEntity("emergency", "Dana Darurat", PocketType.PERCENTAGE.name, 12_000_000L, 18_000_000L, 20, "shield", 0xFF14B8A6L, 4, true),
        PocketEntity("savings", "Tabungan", PocketType.PERCENTAGE.name, 0L, 25_000_000L, 20, "trending", 0xFF8B5CF6L, 5, true),
        PocketEntity("reward", "Self-Reward", PocketType.AUTO_REMAINDER.name, 0L, 2_000_000L, 15, "gift", 0xFFF59E0BL, 6, true)
    )

    @Test
    fun stage1_fillsUnpaidBillsFirst_thenStage2SplitsRemainder() {
        val preview = BudgetingEngine.calculateSmartAllocation(
            incomeAmount = 5_500_000L,
            pockets = samplePockets(),
            paidFixedBillsThisMonth = mapOf("bpjs" to 0L, "internet" to 0L)
        )

        val byId = preview.allItems.associateBy { it.pocket.id }
        assertEquals(150_000L, byId["bpjs"]!!.finalAmount)
        assertEquals(350_000L, byId["internet"]!!.finalAmount)
        assertEquals(5_000_000L, preview.remainingAfterStage1)
        assertEquals(2_250_000L, byId["daily"]!!.finalAmount)
        assertEquals(1_000_000L, byId["emergency"]!!.finalAmount)
        assertEquals(1_000_000L, byId["savings"]!!.finalAmount)
        assertEquals(750_000L, byId["reward"]!!.finalAmount)
        assertTrue(preview.isBalanced)
    }

    @Test
    fun stage1_skipsAlreadyPaidBills_andFillsPartialShortfallOnly() {
        val preview = BudgetingEngine.calculateSmartAllocation(
            incomeAmount = 2_150_000L,
            pockets = samplePockets(),
            paidFixedBillsThisMonth = mapOf("bpjs" to 150_000L, "internet" to 200_000L)
        )

        val byId = preview.allItems.associateBy { it.pocket.id }
        assertEquals(0L, byId["bpjs"]!!.finalAmount)
        assertEquals(150_000L, byId["internet"]!!.finalAmount)
        assertEquals(2_000_000L, preview.remainingAfterStage1)
        assertEquals(900_000L, byId["daily"]!!.finalAmount)
        assertEquals(400_000L, byId["emergency"]!!.finalAmount)
        assertEquals(400_000L, byId["savings"]!!.finalAmount)
        assertEquals(300_000L, byId["reward"]!!.finalAmount)
        assertTrue(preview.isBalanced)
    }

    @Test
    fun manualOverride_tracksExactDelta() {
        val preview = BudgetingEngine.calculateSmartAllocation(
            incomeAmount = 1_000_000L,
            pockets = samplePockets(),
            paidFixedBillsThisMonth = mapOf("bpjs" to 150_000L, "internet" to 350_000L),
            manualOverrides = mapOf("daily" to 500_000L)
        )
        // Auto daily was 450_000, overridden to 500_000 -> over-allocated by 50_000
        assertEquals(-50_000L, preview.deltaFromIncome)
    }

    @Test
    fun runwayIndicator_computesMonthsCorrectly() {
        val runway = BudgetingEngine.calculateRunway(samplePockets(), emptyList())
        assertEquals(4.0, runway.months, 0.01)
        assertEquals(RunwayHealth.HEALTHY, runway.health)
    }
}
