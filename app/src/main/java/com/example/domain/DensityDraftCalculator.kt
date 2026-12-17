package com.example.domain

import com.example.model.DraftStageData
import com.example.model.HydrostaticRow
import com.example.model.MeanDraftMode
import com.example.model.Vessel
import kotlin.math.abs
import kotlin.math.atan2

data class SixDraftsInput(
  val fwdPort: Double = 0.0,
  val fwdStbd: Double = 0.0,
  val midPort: Double = 0.0,
  val midStbd: Double = 0.0,
  val aftPort: Double = 0.0,
  val aftStbd: Double = 0.0,
) {
  val fwdMean: Double get() = (fwdPort + fwdStbd) / 2.0
  val midMean: Double get() = (midPort + midStbd) / 2.0
  val aftMean: Double get() = (aftPort + aftStbd) / 2.0
  val quarterMean: Double get() = (fwdMean + aftMean + 6.0 * midMean) / 8.0
  val simpleMean: Double get() = (fwdMean + aftMean + 2.0 * midMean) / 4.0
  val observedTrim: Double get() = aftMean - fwdMean
  val endsMean: Double get() = (fwdMean + aftMean) / 2.0
  val hullDeflectionMeters: Double get() = midMean - endsMean // + = Sagging, - = Hogging
  val hullDeflectionCm: Double get() = hullDeflectionMeters * 100.0
  val isSagging: Boolean get() = hullDeflectionMeters > 0.005
  val isHogging: Boolean get() = hullDeflectionMeters < -0.005
  val fwdHeelMeters: Double get() = fwdStbd - fwdPort
  val midHeelMeters: Double get() = midStbd - midPort
  val aftHeelMeters: Double get() = aftStbd - aftPort
  val listMeters: Double
    get() = when {
      midPort > 0.0 || midStbd > 0.0 -> midStbd - midPort
      else -> ((fwdStbd - fwdPort) + (aftStbd - aftPort)) / 2.0
    }
  val averageListMeters: Double get() = ((fwdStbd - fwdPort) + (midStbd - midPort) + (aftStbd - aftPort)) / 3.0

  fun trimAngleDeg(lbp: Double = 180.0): Double =
    Math.toDegrees(atan2(observedTrim, lbp.coerceAtLeast(1.0)))

  fun listAngleDeg(breadth: Double = 32.2): Double =
    Math.toDegrees(atan2(listMeters, breadth.coerceAtLeast(1.0)))

  fun meanDraft(mode: MeanDraftMode): Double = when (mode) {
    MeanDraftMode.QUARTER_MEAN -> quarterMean
    MeanDraftMode.SIMPLE_MEAN -> simpleMean
  }

  fun shiftedBy(deltaMeters: Double): SixDraftsInput = SixDraftsInput(
    fwdPort = (fwdPort + deltaMeters).coerceAtLeast(0.0),
    fwdStbd = (fwdStbd + deltaMeters).coerceAtLeast(0.0),
    midPort = (midPort + deltaMeters).coerceAtLeast(0.0),
    midStbd = (midStbd + deltaMeters).coerceAtLeast(0.0),
    aftPort = (aftPort + deltaMeters).coerceAtLeast(0.0),
    aftStbd = (aftStbd + deltaMeters).coerceAtLeast(0.0),
  )

  fun applyToStage(stage: DraftStageData, newDensity: Double): DraftStageData = stage.copy(
    fwdPort = fwdPort,
    fwdStbd = fwdStbd,
    midPort = midPort,
    midStbd = midStbd,
    aftPort = aftPort,
    aftStbd = aftStbd,
    waterDensity = newDensity,
  )

  companion object {
    fun fromStage(stage: DraftStageData): SixDraftsInput = SixDraftsInput(
      fwdPort = stage.fwdPort,
      fwdStbd = stage.fwdStbd,
      midPort = stage.midPort,
      midStbd = stage.midStbd,
      aftPort = stage.aftPort,
      aftStbd = stage.aftStbd,
    )

    fun fromThreeMeans(fwdMean: Double, midMean: Double, aftMean: Double): SixDraftsInput = SixDraftsInput(
      fwdPort = fwdMean.coerceAtLeast(0.0),
      fwdStbd = fwdMean.coerceAtLeast(0.0),
      midPort = midMean.coerceAtLeast(0.0),
      midStbd = midMean.coerceAtLeast(0.0),
      aftPort = aftMean.coerceAtLeast(0.0),
      aftStbd = aftMean.coerceAtLeast(0.0),
    )
  }
}

data class SixDraftDensityResult(
  val originalDrafts: SixDraftsInput,
  val meanMode: MeanDraftMode,
  val densityResult: DensityDraftResult,
  val fwaAdjustedDrafts: SixDraftsInput,
  val hydrostaticAdjustedDrafts: SixDraftsInput?,
) {
  val preferredAdjustedDrafts: SixDraftsInput
    get() = hydrostaticAdjustedDrafts ?: fwaAdjustedDrafts
}

data class DensityDraftResult(
  val currentDraftMeters: Double,
  val fromDensity: Double,
  val toDensity: Double,
  val displacementTabMt: Double,
  val actualDisplacementMt: Double,
  val tpcUsedMtPerCm: Double,
  val lcfUsedMeters: Double? = null,
  val mtcUsedMtMPerCm: Double? = null,
  val stdDensityUsed: Double,
  val fwaCm: Double,
  val fwaMm: Double,
  val draftChangeCm: Double,
  val draftChangeMm: Double,
  val draftChangeMeters: Double,
  val newDraftMeters: Double,
  val hydrostaticNewDraftMeters: Double?,
  val hydrostaticChangeCm: Double?,
  val hydrostaticChangeMm: Double?,
  val hydrostaticTargetDispTabMt: Double?,
  val isDraftOutOfTableRange: Boolean,
  val isValid: Boolean,
) {
  val isSinkingDeeper: Boolean get() = draftChangeCm > 1e-6
  val isRisingLighter: Boolean get() = draftChangeCm < -1e-6
}

/**
 * Calculates draft change caused by water density transitions (e.g. Salt Water 1.025 <-> Fresh/Brackish Water).
 *
 * Standard FWA / DWA relationships:
 * - FWA (mm) = Displacement / (4 * TPC)
 * - FWA (cm) = Displacement / (40 * TPC)
 * - DWA / Draft Change (cm) = FWA (cm) * ((rho_1 - rho_2) / 0.025) = (Displacement * (rho_1 - rho_2)) / TPC
 *
 * When a Vessel with a Hydrostatic Table is selected, this also calculates the exact
 * hydrostatic curve shift by conserving underwater mass (Delta_tab_target = Delta_tab_1 * rho_1 / rho_2).
 */
object DensityDraftCalculator {

  fun calculateManual(
    currentDraftMeters: Double,
    fromDensity: Double,
    toDensity: Double,
    displacementMt: Double,
    tpcMtPerCm: Double,
    stdDensity: Double = 1.025,
  ): DensityDraftResult {
    val cleanDraft = currentDraftMeters.coerceAtLeast(0.0)
    val cleanStd = if (stdDensity > 0.5) stdDensity else 1.025
    if (fromDensity <= 0.0 || toDensity <= 0.0 || displacementMt <= 0.0 || tpcMtPerCm <= 0.0) {
      return invalidResult(
        currentDraftMeters = cleanDraft,
        fromDensity = fromDensity,
        toDensity = toDensity,
        displacementTabMt = displacementMt.coerceAtLeast(0.0),
        actualDisplacementMt = displacementMt.coerceAtLeast(0.0),
        tpcUsedMtPerCm = tpcMtPerCm.coerceAtLeast(0.0),
        stdDensityUsed = cleanStd,
      )
    }

    val fwaMm = displacementMt / (4.0 * tpcMtPerCm)
    val fwaCm = fwaMm / 10.0
    val draftChangeCm = fwaCm * ((fromDensity - toDensity) / 0.025)
    val draftChangeMm = draftChangeCm * 10.0
    val draftChangeMeters = draftChangeCm / 100.0
    val newDraftMeters = (cleanDraft + draftChangeMeters).coerceAtLeast(0.0)

    return DensityDraftResult(
      currentDraftMeters = cleanDraft,
      fromDensity = fromDensity,
      toDensity = toDensity,
      displacementTabMt = displacementMt,
      actualDisplacementMt = displacementMt,
      tpcUsedMtPerCm = tpcMtPerCm,
      stdDensityUsed = cleanStd,
      fwaCm = fwaCm,
      fwaMm = fwaMm,
      draftChangeCm = draftChangeCm,
      draftChangeMm = draftChangeMm,
      draftChangeMeters = draftChangeMeters,
      newDraftMeters = newDraftMeters,
      hydrostaticNewDraftMeters = null,
      hydrostaticChangeCm = null,
      hydrostaticChangeMm = null,
      hydrostaticTargetDispTabMt = null,
      isDraftOutOfTableRange = false,
      isValid = true,
    )
  }

  fun calculateWithVessel(
    vessel: Vessel,
    currentDraftMeters: Double,
    fromDensity: Double,
    toDensity: Double,
  ): DensityDraftResult {
    val rows = vessel.sortedRows()
    val stdDensity = if (vessel.stdDensity > 0.5) vessel.stdDensity else 1.025
    val cleanDraft = currentDraftMeters.coerceAtLeast(0.0)

    if (rows.isEmpty() || fromDensity <= 0.0 || toDensity <= 0.0) {
      return invalidResult(
        currentDraftMeters = cleanDraft,
        fromDensity = fromDensity,
        toDensity = toDensity,
        displacementTabMt = 0.0,
        actualDisplacementMt = 0.0,
        tpcUsedMtPerCm = 0.0,
        stdDensityUsed = stdDensity,
        outOfRange = rows.isEmpty(),
      )
    }

    val interp = interpolateHydrostatic(rows, cleanDraft)
    val dispTab = interp.displacement
    val tpcTab = interp.tpc
    val draftOutOfRange = interp.outOfRange
    if (dispTab <= 0.0 || tpcTab <= 0.0) {
      return invalidResult(
        currentDraftMeters = cleanDraft,
        fromDensity = fromDensity,
        toDensity = toDensity,
        displacementTabMt = dispTab.coerceAtLeast(0.0),
        actualDisplacementMt = 0.0,
        tpcUsedMtPerCm = tpcTab.coerceAtLeast(0.0),
        stdDensityUsed = stdDensity,
        outOfRange = draftOutOfRange,
      )
    }

    val actualDisp = dispTab * (fromDensity / stdDensity)
    val fwaMm = dispTab / (4.0 * tpcTab)
    val fwaCm = fwaMm / 10.0
    val draftChangeCm = fwaCm * ((fromDensity - toDensity) / 0.025)
    val draftChangeMm = draftChangeCm * 10.0
    val draftChangeMeters = draftChangeCm / 100.0
    val newDraftMeters = (cleanDraft + draftChangeMeters).coerceAtLeast(0.0)

    // Exact hydrostatic table lookup preserving actual ship mass across densities:
    // Actual mass at rho1 = dispTab(d1) * (rho1 / stdDensity)
    // Required table displacement at rho2 = Actual mass * (stdDensity / rho2) = dispTab(d1) * (rho1 / rho2)
    val targetDispTab = dispTab * (fromDensity / toDensity)
    val (hydroNewDraft, targetOutOfRange) = interpolateDraftFromDisplacement(rows, targetDispTab)
    val hydroChangeMeters = hydroNewDraft - cleanDraft
    val hydroChangeCm = hydroChangeMeters * 100.0
    val hydroChangeMm = hydroChangeMeters * 1000.0

    return DensityDraftResult(
      currentDraftMeters = cleanDraft,
      fromDensity = fromDensity,
      toDensity = toDensity,
      displacementTabMt = dispTab,
      actualDisplacementMt = actualDisp,
      tpcUsedMtPerCm = tpcTab,
      lcfUsedMeters = interp.lcf,
      mtcUsedMtMPerCm = interp.mtc,
      stdDensityUsed = stdDensity,
      fwaCm = fwaCm,
      fwaMm = fwaMm,
      draftChangeCm = draftChangeCm,
      draftChangeMm = draftChangeMm,
      draftChangeMeters = draftChangeMeters,
      newDraftMeters = newDraftMeters,
      hydrostaticNewDraftMeters = hydroNewDraft,
      hydrostaticChangeCm = hydroChangeCm,
      hydrostaticChangeMm = hydroChangeMm,
      hydrostaticTargetDispTabMt = targetDispTab,
      isDraftOutOfTableRange = draftOutOfRange || targetOutOfRange,
      isValid = true,
    )
  }

  fun calculateSixDraftsManual(
    drafts: SixDraftsInput,
    meanMode: MeanDraftMode = MeanDraftMode.QUARTER_MEAN,
    fromDensity: Double,
    toDensity: Double,
    displacementMt: Double,
    tpcMtPerCm: Double,
    stdDensity: Double = 1.025,
  ): SixDraftDensityResult {
    val mean = drafts.meanDraft(meanMode)
    val densityRes = calculateManual(
      currentDraftMeters = mean,
      fromDensity = fromDensity,
      toDensity = toDensity,
      displacementMt = displacementMt,
      tpcMtPerCm = tpcMtPerCm,
      stdDensity = stdDensity,
    )
    val adjusted = if (densityRes.isValid) drafts.shiftedBy(densityRes.draftChangeMeters) else drafts
    return SixDraftDensityResult(
      originalDrafts = drafts,
      meanMode = meanMode,
      densityResult = densityRes,
      fwaAdjustedDrafts = adjusted,
      hydrostaticAdjustedDrafts = null,
    )
  }

  fun calculateSixDraftsWithVessel(
    vessel: Vessel,
    drafts: SixDraftsInput,
    meanMode: MeanDraftMode = MeanDraftMode.QUARTER_MEAN,
    fromDensity: Double,
    toDensity: Double,
  ): SixDraftDensityResult {
    val mean = drafts.meanDraft(meanMode)
    val densityRes = calculateWithVessel(
      vessel = vessel,
      currentDraftMeters = mean,
      fromDensity = fromDensity,
      toDensity = toDensity,
    )
    val fwaAdjusted = if (densityRes.isValid) drafts.shiftedBy(densityRes.draftChangeMeters) else drafts
    val hydroAdjusted = if (densityRes.isValid && densityRes.hydrostaticChangeCm != null) {
      drafts.shiftedBy(densityRes.hydrostaticChangeCm / 100.0)
    } else {
      null
    }
    return SixDraftDensityResult(
      originalDrafts = drafts,
      meanMode = meanMode,
      densityResult = densityRes,
      fwaAdjustedDrafts = fwaAdjusted,
      hydrostaticAdjustedDrafts = hydroAdjusted,
    )
  }

  private fun invalidResult(
    currentDraftMeters: Double,
    fromDensity: Double,
    toDensity: Double,
    displacementTabMt: Double,
    actualDisplacementMt: Double,
    tpcUsedMtPerCm: Double,
    stdDensityUsed: Double,
    outOfRange: Boolean = false,
  ) = DensityDraftResult(
    currentDraftMeters = currentDraftMeters,
    fromDensity = fromDensity,
    toDensity = toDensity,
    displacementTabMt = displacementTabMt,
    actualDisplacementMt = actualDisplacementMt,
    tpcUsedMtPerCm = tpcUsedMtPerCm,
    stdDensityUsed = stdDensityUsed,
    fwaCm = 0.0,
    fwaMm = 0.0,
    draftChangeCm = 0.0,
    draftChangeMm = 0.0,
    draftChangeMeters = 0.0,
    newDraftMeters = currentDraftMeters,
    hydrostaticNewDraftMeters = null,
    hydrostaticChangeCm = null,
    hydrostaticChangeMm = null,
    hydrostaticTargetDispTabMt = null,
    isDraftOutOfTableRange = outOfRange,
    isValid = false,
  )

  private data class InterpolatedHydroValues(
    val displacement: Double,
    val tpc: Double,
    val lcf: Double,
    val mtc: Double,
    val outOfRange: Boolean,
  )

  private fun interpolateHydrostatic(rows: List<HydrostaticRow>, draft: Double): InterpolatedHydroValues {
    if (rows.isEmpty()) return InterpolatedHydroValues(0.0, 0.0, 0.0, 0.0, true)
    if (rows.size == 1) {
      val r = rows.first()
      return InterpolatedHydroValues(r.displacement, r.tpc, r.lcf, r.mtc, abs(draft - r.draft) > 1e-6)
    }
    val outOfRange = draft < rows.first().draft || draft > rows.last().draft
    val (r1, r2) = when {
      draft <= rows.first().draft -> rows[0] to rows[1]
      draft >= rows.last().draft -> rows[rows.lastIndex - 1] to rows[rows.lastIndex]
      else -> {
        var pair = rows[0] to rows[1]
        for (i in 0 until rows.lastIndex) {
          if (draft >= rows[i].draft && draft <= rows[i + 1].draft) {
            pair = rows[i] to rows[i + 1]
            break
          }
        }
        pair
      }
    }
    val span = r2.draft - r1.draft
    val t = if (abs(span) < 1e-9) 0.0 else (draft - r1.draft) / span
    val disp = (r1.displacement + (r2.displacement - r1.displacement) * t).coerceAtLeast(0.0)
    val rawTpc = (r1.tpc + (r2.tpc - r1.tpc) * t).coerceAtLeast(0.0)
    val tpc = if (rawTpc > 0.0) {
      rawTpc
    } else if (abs(span) > 1e-6) {
      ((r2.displacement - r1.displacement) / (span * 100.0)).coerceAtLeast(0.0)
    } else {
      0.0
    }
    val lcf = r1.lcf + (r2.lcf - r1.lcf) * t
    val mtc = (r1.mtc + (r2.mtc - r1.mtc) * t).coerceAtLeast(0.0)
    return InterpolatedHydroValues(disp, tpc, lcf, mtc, outOfRange)
  }

  private fun interpolateDraftFromDisplacement(rows: List<HydrostaticRow>, targetDisp: Double): Pair<Double, Boolean> {
    val sortedByDisp = rows.sortedBy { it.displacement }
    if (sortedByDisp.isEmpty()) return 0.0 to true
    if (sortedByDisp.size == 1) {
      val r = sortedByDisp.first()
      return r.draft to (abs(targetDisp - r.displacement) > 1e-6)
    }
    val outOfRange = targetDisp < sortedByDisp.first().displacement || targetDisp > sortedByDisp.last().displacement
    val (r1, r2) = when {
      targetDisp <= sortedByDisp.first().displacement -> sortedByDisp[0] to sortedByDisp[1]
      targetDisp >= sortedByDisp.last().displacement -> sortedByDisp[sortedByDisp.lastIndex - 1] to sortedByDisp[sortedByDisp.lastIndex]
      else -> {
        var pair = sortedByDisp[0] to sortedByDisp[1]
        for (i in 0 until sortedByDisp.lastIndex) {
          if (targetDisp >= sortedByDisp[i].displacement && targetDisp <= sortedByDisp[i + 1].displacement) {
            pair = sortedByDisp[i] to sortedByDisp[i + 1]
            break
          }
        }
        pair
      }
    }
    val span = r2.displacement - r1.displacement
    val t = if (abs(span) < 1e-9) 0.0 else (targetDisp - r1.displacement) / span
    val draft = (r1.draft + (r2.draft - r1.draft) * t).coerceAtLeast(0.0)
    return draft to outOfRange
  }
}
