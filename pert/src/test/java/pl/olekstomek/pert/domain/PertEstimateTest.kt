package pl.olekstomek.pert.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PertEstimateTest {

    private val delta = 1e-9

    @Test
    fun `expected time is weighted mean of the three points`() {
        assertEquals(4.166666666666667, PertEstimate(1.0, 3.0, 12.0).expectedTime, delta)
        assertEquals(3.5, PertEstimate(1.0, 1.5, 14.0).expectedTime, delta)
        assertEquals(6.5, PertEstimate(3.0, 6.25, 11.0).expectedTime, delta)
    }

    @Test
    fun `standard deviation is one sixth of the range`() {
        assertEquals(1.8333333333333333, PertEstimate(1.0, 3.0, 12.0).standardDeviation, delta)
        assertEquals(2.1666666666666665, PertEstimate(1.0, 1.5, 14.0).standardDeviation, delta)
        assertEquals(1.3333333333333333, PertEstimate(3.0, 6.25, 11.0).standardDeviation, delta)
    }

    @Test
    fun `certain task has zero deviation`() {
        val estimate = PertEstimate(2.0, 2.0, 2.0)
        assertEquals(2.0, estimate.expectedTime, delta)
        assertEquals(0.0, estimate.standardDeviation, delta)
    }

    @Test
    fun `rejects values in wrong order`() {
        assertThrows(IllegalArgumentException::class.java) { PertEstimate(5.0, 3.0, 12.0) }
    }

    @Test
    fun `summary adds expected times and variances, not deviations`() {
        // Two tasks with sigma = 1 and sigma = 2: combined sigma = sqrt(1 + 4), not 3.
        val tasks = listOf(PertEstimate(0.0, 3.0, 6.0), PertEstimate(0.0, 6.0, 12.0))

        val summary = PertSummary.of(tasks)

        assertEquals(2, summary.taskCount)
        assertEquals(3.0 + 6.0, summary.expectedTime, delta)
        assertEquals(kotlin.math.sqrt(5.0), summary.standardDeviation, delta)
    }

    @Test
    fun `summary of no tasks is zero`() {
        assertEquals(PertSummary(0, 0.0, 0.0), PertSummary.of(emptyList()))
    }

    @Test
    fun `95 percent range is expected time plus minus two sigma, never below zero`() {
        val range = PertEstimate(1.0, 3.0, 12.0).range95
        assertEquals(4.166666666666667 - 2 * 1.8333333333333333, range.start, delta)
        assertEquals(4.166666666666667 + 2 * 1.8333333333333333, range.endInclusive, delta)

        assertEquals(0.0, PertEstimate(0.0, 0.5, 12.0).range95.start, delta)
    }
}
