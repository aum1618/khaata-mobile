package com.example.khaata.data

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

sealed interface SplitResult {
    data class Success(val shares: Map<String, Double>, val inputs: Map<String, Double>) : SplitResult
    data class Failure(val message: String) : SplitResult
}

/** Pure split maths so it can be shared by the editor preview and the save action. */
object SplitCalculator {

    fun calculate(
        type: SplitType,
        total: Double,
        participants: List<String>,
        rawInputs: Map<String, String>,
        currency: Currency,
    ): SplitResult {
        if (participants.isEmpty()) return SplitResult.Failure("Pick at least one person to split with")
        if (type == SplitType.EQUAL) {
            return SplitResult.Success(allocate(total, participants, participants.map { 1.0 }), emptyMap())
        }

        val parsed = participants.associateWith { id ->
            val text = rawInputs[id].orEmpty().trim()
            when {
                text.isEmpty() -> if (type == SplitType.SHARES) 1.0 else 0.0
                else -> text.toDoubleOrNull()
            }
        }
        if (parsed.values.any { it == null || it < 0 }) {
            return SplitResult.Failure("Give everyone a value")
        }
        val values = parsed.mapValues { it.value!! }
        val sum = values.values.sum()

        return when (type) {
            SplitType.UNEQUAL ->
                if (abs(sum - total) > 0.005) {
                    SplitResult.Failure("Unequal amounts must match the total")
                } else SplitResult.Success(values.mapValues { round2(it.value) }, values)

            SplitType.SHARES ->
                if (values.values.any { it <= 0 }) SplitResult.Failure("Give everyone a value")
                else SplitResult.Success(allocate(total, participants, participants.map { values.getValue(it) }), values)

            SplitType.PERCENTAGE ->
                if (abs(sum - 100.0) > 0.005) {
                    SplitResult.Failure("Percentages must total 100")
                } else SplitResult.Success(allocate(total, participants, participants.map { values.getValue(it) }), values)

            SplitType.EQUAL -> error("handled above")
        }
    }

    /** Splits [total] proportionally to [weights] to the cent using largest remainders. */
    private fun allocate(total: Double, ids: List<String>, weights: List<Double>): Map<String, Double> {
        val cents = (total * 100).roundToLong()
        val weightSum = weights.sum()
        val raw = weights.map { cents * it / weightSum }
        val floors = raw.map { floor(it).toLong() }.toMutableList()
        var remainder = cents - floors.sum()
        raw.indices.sortedByDescending { raw[it] - floors[it] }.forEach {
            if (remainder > 0) {
                floors[it] += 1
                remainder--
            }
        }
        return ids.indices.associate { ids[it] to floors[it] / 100.0 }
    }

    private fun trim(value: Double): String =
        if (value == floor(value)) value.toLong().toString() else "%.2f".format(value)
}
