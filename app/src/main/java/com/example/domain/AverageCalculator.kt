package com.example.domain

import com.example.model.AverageRowEntry
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

data class AverageTableSummary(
  val rowAverages: List<Double?>,
  val validRowCount: Int,
  val overallAverage: Double?,
  val overallMax: Double?,
  val overallMin: Double?
)

object AverageCalculator {

  fun computeRowAverage(maxVal: Double?, minVal: Double?): Double? {
    val validMax = maxVal?.takeIf { it.isFinite() }
    val validMin = minVal?.takeIf { it.isFinite() }
    return when {
      validMax != null && validMin != null -> (validMax + validMin) / 2.0
      validMax != null -> validMax
      validMin != null -> validMin
      else -> null
    }
  }

  fun summarize(rows: List<AverageRowEntry>): AverageTableSummary {
    val rowAvgs = rows.map { computeRowAverage(it.maxVal, it.minVal) }
    val validAvgs = rowAvgs.filterNotNull()
    val allInputs = rows.flatMap { listOfNotNull(it.maxVal?.takeIf { v -> v.isFinite() }, it.minVal?.takeIf { v -> v.isFinite() }) }

    val overallAvg = if (validAvgs.isNotEmpty()) {
      validAvgs.sum() / validAvgs.size.toDouble()
    } else {
      null
    }

    return AverageTableSummary(
      rowAverages = rowAvgs,
      validRowCount = validAvgs.size,
      overallAverage = overallAvg,
      overallMax = allInputs.maxOrNull(),
      overallMin = allInputs.minOrNull()
    )
  }

  fun formatCleanNumber(value: Double?): String {
    if (value == null || !value.isFinite()) return "—"
    if (abs(value) < 1e-9) return "0"
    val rounded = BigDecimal.valueOf(value)
      .setScale(4, RoundingMode.HALF_UP)
      .stripTrailingZeros()
    return rounded.toPlainString()
  }
}
