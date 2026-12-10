package pl.olekstomek.pert.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Three-point (PERT) estimate of a single task.
 *
 * The values must satisfy `optimistic <= mostLikely <= pessimistic`, use [PertInput.parse] to build one from user input.
 */
data class PertEstimate(
    val optimistic: Double,
    val mostLikely: Double,
    val pessimistic: Double,
) {
    init {
        require(optimistic >= 0.0) { "optimistic must not be negative" }
        require(optimistic <= mostLikely && mostLikely <= pessimistic) {
            "expected optimistic <= mostLikely <= pessimistic, got [$optimistic, $mostLikely, $pessimistic]"
        }
    }

    /** Expected duration (mean of the beta distribution): (O + 4M + P) / 6. */
    val expectedTime: Double get() = (optimistic + 4 * mostLikely + pessimistic) / 6

    /** Standard deviation: (P - O) / 6. */
    val standardDeviation: Double get() = (pessimistic - optimistic) / 6

    val variance: Double get() = standardDeviation * standardDeviation

    /**
     * Range that holds the real duration with ~95% probability. It never goes beyond [optimistic]..[pessimistic]:
     * those are the bounds of the estimate, so e.g. 1 / 10 / 10 gives 5.5..10, not 5.5..11.5.
     */
    val range95: ClosedFloatingPointRange<Double>
        get() = range95(expectedTime, standardDeviation, optimistic, pessimistic)
}

/** Combined estimate of a sequence of independent tasks. */
data class PertSummary(
    val taskCount: Int,
    val expectedTime: Double,
    val standardDeviation: Double,
    /** Sum of the optimistic estimates: the sequence can't take less. */
    val optimistic: Double = 0.0,
    /** Sum of the pessimistic estimates: the sequence can't take more. */
    val pessimistic: Double = 0.0,
) {
    /** Range that holds the real duration of the whole sequence with ~95% probability. */
    val range95: ClosedFloatingPointRange<Double>
        get() = range95(expectedTime, standardDeviation, optimistic, pessimistic)

    companion object {
        /**
         * Expected times add up, standard deviations do not: for independent tasks the variances add up,
         * so the combined standard deviation is sqrt(sum of variances).
         */
        fun of(estimates: List<PertEstimate>) = PertSummary(
            taskCount = estimates.size,
            expectedTime = estimates.sumOf { it.expectedTime },
            standardDeviation = sqrt(estimates.sumOf { it.variance }),
            optimistic = estimates.sumOf { it.optimistic },
            pessimistic = estimates.sumOf { it.pessimistic },
        )
    }
}

/**
 * Expected value ± 2σ, which covers ~95% of a normal distribution. The sum of several tasks is close to normal
 * (central limit theorem), so this is the classic PERT confidence range. It is clamped to [lowest]..[highest],
 * the optimistic and pessimistic bounds, because the duration can't fall outside them (nor below zero).
 */
private fun range95(expected: Double, standardDeviation: Double, lowest: Double, highest: Double) =
    max(lowest, expected - 2 * standardDeviation)..min(highest, expected + 2 * standardDeviation)
