package cz.mommywarfarin.app

import cz.mommywarfarin.app.data.local.WarfarinLog
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.domain.VitKStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StabilityCalculatorTest {

    @Test
    fun evaluateDailyVitK_classifiesBandsCorrectly() {
        val low = StabilityCalculator.evaluateDailyVitK(25.0, 60, 120)
        assertEquals(VitKStatus.LOW, low.status)

        val stableLowEdge = StabilityCalculator.evaluateDailyVitK(60.0, 60, 120)
        assertEquals(VitKStatus.STABLE, stableLowEdge.status)

        val stableMid = StabilityCalculator.evaluateDailyVitK(90.0, 60, 120)
        assertEquals(VitKStatus.STABLE, stableMid.status)

        val elevated = StabilityCalculator.evaluateDailyVitK(140.0, 60, 120)
        assertEquals(VitKStatus.ELEVATED, elevated.status)

        val high = StabilityCalculator.evaluateDailyVitK(220.0, 60, 120)
        assertEquals(VitKStatus.HIGH, high.status)
    }

    @Test
    fun formatTabletHelper_handlesPink5MgAndBlue3MgTablets() {
        assertEquals("1 růžová tableta", StabilityCalculator.formatTabletHelper(5.0, 5.0))
        assertEquals("½ růžové tablety", StabilityCalculator.formatTabletHelper(2.5, 5.0))
        assertEquals("1½ růžové tablety", StabilityCalculator.formatTabletHelper(7.5, 5.0))
        assertEquals("1 modrá tableta", StabilityCalculator.formatTabletHelper(3.0, 3.0))
        assertEquals("1½ modré tablety", StabilityCalculator.formatTabletHelper(4.5, 3.0))
        assertEquals("½ modré tablety", StabilityCalculator.formatTabletHelper(1.5, 3.0))
        assertEquals("Bez dávky (0 mg)", StabilityCalculator.formatTabletHelper(0.0, 5.0))
    }

    @Test
    fun calculatePeriodStats_computesHighScoreForStableIntake() {
        val dailyTotals = (1L..7L).map { it to 90.0 }
        val warfarinLogs = (1L..7L).map {
            WarfarinLog(dateEpochDay = it, prescribedMg = 5.0, takenMg = 5.0, taken = true)
        }
        val stats = StabilityCalculator.calculatePeriodStats(
            dailyTotals = dailyTotals,
            warfarinLogs = warfarinLogs,
            expectedDays = 7,
            targetMin = 60,
            targetMax = 120
        )
        assertEquals(100, stats.stabilityScore)
        assertEquals(7, stats.daysInBand)
        assertEquals(100, stats.warfarinAdherencePct)
        assertTrue(stats.averageMcg in 89.9..90.1)
    }

    @Test
    fun calculatePeriodStats_handlesEmptyDataGracefully() {
        val stats = StabilityCalculator.calculatePeriodStats(
            dailyTotals = emptyList(),
            warfarinLogs = emptyList(),
            expectedDays = 7,
            targetMin = 60,
            targetMax = 120
        )
        assertEquals(0, stats.stabilityScore)
        assertEquals(0, stats.trackedDays)
        assertEquals(0, stats.warfarinAdherencePct)
    }
}
