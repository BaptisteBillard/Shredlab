package com.shredlab.core.rules

import java.time.LocalDate
import kotlin.math.abs

/** Tells whether the weight has stopped moving, ignoring unusual weigh-ins. */
interface StableWeightRule {
    /** Rate of change over the stability window that ends on a given day, that day included. */
    fun slope(days: List<DayData>, on: LocalDate): Estimate<WeightSlope>
}

/** [kgPerWeek] is negative when losing. */
data class WeightSlope(val kgPerWeek: Double, val stable: Boolean)

/**
 * Fits a straight line through the weigh-ins of the window. A weigh-in is judged against the line
 * of the other ones, so that it cannot pull the line towards itself. The furthest one is removed
 * while it is too far and enough weigh-ins remain.
 */
class DefaultStableWeightRule(private val parameters: RuleParameters) : StableWeightRule {
    override fun slope(days: List<DayData>, on: LocalDate): Estimate<WeightSlope> {
        val from = on.minusDays(parameters.stabilityWindowDays - 1L)
        var points = days
            .filter { it.date in from..on }
            .mapNotNull { day -> day.weightKg?.let { day.date.toEpochDay().toDouble() to it } }
        // A line needs two points, whatever the settings say.
        val required = maxOf(parameters.stabilityMinWeighIns, 2)
        if (points.size < required) {
            return Estimate.Missing(listOf(MissingData.WeighIns(from, on, points.size, required)))
        }
        while (points.size > required) {
            val worst = points.maxBy { distanceToOthers(it, points) }
            if (distanceToOthers(worst, points) <= parameters.weighInOutlierKg) break
            points = points - worst
        }
        val kgPerWeek = fit(points).slope * DAYS_PER_WEEK
        val stable = abs(kgPerWeek) < parameters.stableWeightMaxKgPerWeek
        return Estimate.Available(WeightSlope(kgPerWeek, stable))
    }

    private fun distanceToOthers(point: Pair<Double, Double>, points: List<Pair<Double, Double>>) =
        abs(fit(points - point).residual(point))

    private class Line(val meanX: Double, val meanY: Double, val slope: Double) {
        fun residual(point: Pair<Double, Double>) =
            point.second - meanY - slope * (point.first - meanX)
    }

    private fun fit(points: List<Pair<Double, Double>>): Line {
        val meanX = points.sumOf { it.first } / points.size
        val meanY = points.sumOf { it.second } / points.size
        val slope = points.sumOf { (x, y) -> (x - meanX) * (y - meanY) } /
            points.sumOf { (x, _) -> (x - meanX) * (x - meanX) }
        return Line(meanX, meanY, slope)
    }
}
