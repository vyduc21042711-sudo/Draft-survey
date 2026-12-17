package com.example.domain

import com.example.model.CargoHoldSpec
import com.example.model.HoldTableEffect
import com.example.model.HoldTrimSpec
import com.example.model.HydrostaticRow
import com.example.model.LongitudinalSignMode
import com.example.model.TrimHydroRow
import com.example.model.TrimTableDraftRow
import com.example.model.TrimmingHoldCountMode
import com.example.model.TrimmingMethod
import com.example.model.TrimmingProject
import com.example.model.Vessel
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

data class HoldTrimRowResult(
  val hold: HoldTrimSpec,
  val lcgAftPositiveMeters: Double,
  val effectiveFwdPer100MtCm: Double,
  val effectiveAftPer100MtCm: Double,
  val deltaFwdCm: Double,
  val deltaAftCm: Double,
  val deltaTrimCm: Double,
  val trimmingMomentMtM: Double,
)

data class EffectiveDraftParameters(
  val activeDraftMeters: Double,
  val endsMeanMeters: Double,
  val dfMeanMeters: Double,
  val dmMeanMeters: Double,
  val daMeanMeters: Double,
  val initialTrimMeters: Double,
  val tpcActual: Double,
  val mtcActual: Double,
  val lcfInput: Double,
  val lcfAftPositiveMeters: Double,
  val densityScale: Double,
)

data class TrimmingSummary(
  val project: TrimmingProject,
  val effectiveParams: EffectiveDraftParameters,
  val lcfAftPositiveMeters: Double,
  val totalPlannedCargoMt: Double,
  val initialMeanDraftMeters: Double,
  val initialTrimMeters: Double,
  val totalDeltaFwdMeters: Double,
  val totalDeltaAftMeters: Double,
  val newFwdDraftMeters: Double,
  val newAftDraftMeters: Double,
  val newMeanDraftMeters: Double,
  val newTrimMeters: Double,
  val trimChangeMeters: Double,
  val trimAngleDeg: Double,
  val targetTrimDiffMeters: Double,
  val holdResults: List<HoldTrimRowResult>,
  val generatedTableByLcf: List<Pair<Int, Pair<Double, Double>>>,
)

data class TrimHoldAllocation(
  val holdNo: Int,
  val holdName: String,
  val weightMt: Double,
  val deltaFwdCm: Double,
  val deltaAftCm: Double,
  val effFwdPer100MtCm: Double,
  val effAftPer100MtCm: Double,
)

data class HoldModeSolution(
  val method: TrimmingMethod,
  val holdCountMode: TrimmingHoldCountMode,
  val allocations: List<TrimHoldAllocation>,
  val totalCargoMt: Double,
  val initialFwdMeters: Double,
  val initialAftMeters: Double,
  val initialTrimMeters: Double,
  val newFwdDraftMeters: Double,
  val newAftDraftMeters: Double,
  val newMeanDraftMeters: Double,
  val newTrimMeters: Double,
  val targetTrimMeters: Double,
  val trimErrorMeters: Double,
  val isExactWithinBounds: Boolean,
  val statusOk: Boolean,
  val minAchievableTrimMeters: Double,
  val maxAchievableTrimMeters: Double,
  val messageCode: String,
)

data class HoldMethodComparison(
  val holdNo: Int,
  val holdName: String,
  val tableMt: Double,
  val lcfMt: Double,
  val diffMt: Double, // LCF - Table
)

data class TrimComparisonResult(
  val tableSolution: HoldModeSolution,
  val lcfSolution: HoldModeSolution,
  val holdComparisons: List<HoldMethodComparison>,
  val maxHoldDiffMt: Double,
  val trimDiffCm: Double, // LCF - Table
  val dfDiffCm: Double,   // LCF - Table
  val daDiffCm: Double,   // LCF - Table
)

data class TwoHoldTrimSolution(
  val holdANo: Int,
  val holdBNo: Int,
  val totalPairCargoMt: Double,
  val solvedHoldAMt: Double,
  val solvedHoldBMt: Double,
  val achievedTrimMeters: Double,
  val isExactWithinBounds: Boolean,
  val minAchievableTrimMeters: Double,
  val maxAchievableTrimMeters: Double,
  val messageCode: String = "",
)

data class CargoShiftSolution(
  val fromHoldNo: Int,
  val toHoldNo: Int,
  val shiftAmountMt: Double,
  val achievedTrimMeters: Double,
)

data class VesselHydroSnapshot(
  val tpc: Double,
  val lcfAftPosMeters: Double,
  val mtc: Double,
)

object TrimmingCalculator {

  /**
   * Converts a longitudinal coordinate from [signMode] into internal unified coordinate
   * where `0` = Midship, `+` = Aft of Midship, `-` = Forward of Midship.
   */
  fun toAftPositiveFromMidship(
    inputValue: Double,
    lbp: Double,
    signMode: LongitudinalSignMode
  ): Double = when (signMode) {
    LongitudinalSignMode.MIDSHIP_PLUS_AFT -> inputValue
    LongitudinalSignMode.MIDSHIP_PLUS_FWD -> -inputValue
    LongitudinalSignMode.FROM_AP -> (lbp.coerceAtLeast(1.0) / 2.0) - inputValue
  }

  /**
   * Converts internal Aft-positive Midship coordinate back to user's selected [signMode].
   */
  fun fromAftPositiveToInput(
    aftPositiveMeters: Double,
    lbp: Double,
    signMode: LongitudinalSignMode
  ): Double = when (signMode) {
    LongitudinalSignMode.MIDSHIP_PLUS_AFT -> aftPositiveMeters
    LongitudinalSignMode.MIDSHIP_PLUS_FWD -> -aftPositiveMeters
    LongitudinalSignMode.FROM_AP -> (lbp.coerceAtLeast(1.0) / 2.0) - aftPositiveMeters
  }

  /**
   * Exact naval architecture formula for +100 MT loaded at [lcgAftPos] relative to Midship:
   *  - sinkage (cm) = 100 / TPC
   *  - dTrim (cm, Aft - Fwd) = 100 * (LCG - LCF) / MTC
   *  - dAft (cm) = sinkage + dTrim * ((LBP/2 - LCF) / LBP)
   *  - dFwd (cm) = sinkage - dTrim * ((LBP/2 + LCF) / LBP)
   *
   * Returns Pair(fwdEffectCm, aftEffectCm) per +100 MT.
   */
  fun computeEffectPer100MtCm(
    lbp: Double,
    tpc: Double,
    lcfAftPos: Double,
    mtc: Double,
    lcgAftPos: Double
  ): Pair<Double, Double> {
    val safeLbp = lbp.coerceAtLeast(10.0)
    val sinkageCm = if (tpc > 1e-6) 100.0 / tpc else 0.0
    val deltaTrimCm = if (mtc > 1e-6) (100.0 * (lcgAftPos - lcfAftPos)) / mtc else 0.0
    val aftRatio = ((safeLbp / 2.0) - lcfAftPos) / safeLbp
    val fwdRatio = ((safeLbp / 2.0) + lcfAftPos) / safeLbp
    val aftCm = sinkageCm + deltaTrimCm * aftRatio
    val fwdCm = sinkageCm - deltaTrimCm * fwdRatio
    return fwdCm to aftCm
  }

  fun interpolateTrimHydroRows(
    rows: List<TrimHydroRow>,
    draftMeters: Double
  ): TrimHydroRow? {
    val sorted = rows.sortedBy { it.draftMeters }
    if (sorted.isEmpty()) return null
    if (sorted.size == 1) return sorted.first()
    val (r1, r2) = when {
      draftMeters <= sorted.first().draftMeters -> sorted[0] to sorted[1]
      draftMeters >= sorted.last().draftMeters -> sorted[sorted.lastIndex - 1] to sorted[sorted.lastIndex]
      else -> {
        var pair = sorted[sorted.lastIndex - 1] to sorted[sorted.lastIndex]
        for (i in 0 until sorted.lastIndex) {
          if (draftMeters >= sorted[i].draftMeters && draftMeters <= sorted[i + 1].draftMeters) {
            pair = sorted[i] to sorted[i + 1]
            break
          }
        }
        pair
      }
    }
    val span = r2.draftMeters - r1.draftMeters
    val t = if (abs(span) < 1e-9) 0.0 else (draftMeters - r1.draftMeters) / span
    return TrimHydroRow(
      draftMeters = draftMeters,
      tpc = (r1.tpc + (r2.tpc - r1.tpc) * t).coerceAtLeast(1.0),
      mtc = (r1.mtc + (r2.mtc - r1.mtc) * t).coerceAtLeast(1.0),
      lcfInput = r1.lcfInput + (r2.lcfInput - r1.lcfInput) * t
    )
  }

  fun interpolateTrimTableEffects(
    rows: List<TrimTableDraftRow>,
    holdNo: Int,
    draftMeters: Double,
    fallback: HoldTableEffect
  ): HoldTableEffect {
    val validRows = rows.filter { it.holdEffects.containsKey(holdNo) }.sortedBy { it.draftMeters }
    if (validRows.isEmpty()) return fallback
    if (validRows.size == 1) return validRows.first().holdEffects[holdNo] ?: fallback

    val (r1, r2) = when {
      draftMeters <= validRows.first().draftMeters -> validRows[0] to validRows[1]
      draftMeters >= validRows.last().draftMeters -> validRows[validRows.lastIndex - 1] to validRows[validRows.lastIndex]
      else -> {
        var pair = validRows[validRows.lastIndex - 1] to validRows[validRows.lastIndex]
        for (i in 0 until validRows.lastIndex) {
          if (draftMeters >= validRows[i].draftMeters && draftMeters <= validRows[i + 1].draftMeters) {
            pair = validRows[i] to validRows[i + 1]
            break
          }
        }
        pair
      }
    }
    val e1 = r1.holdEffects[holdNo] ?: fallback
    val e2 = r2.holdEffects[holdNo] ?: fallback
    val span = r2.draftMeters - r1.draftMeters
    val t = if (abs(span) < 1e-9) 0.0 else (draftMeters - r1.draftMeters) / span
    // Clamp extrapolation gently so extreme drafts remain stable
    val clampedT = t.coerceIn(-0.5, 1.5)
    return HoldTableEffect(
      fwdCmPer100Mt = e1.fwdCmPer100Mt + (e2.fwdCmPer100Mt - e1.fwdCmPer100Mt) * clampedT,
      aftCmPer100Mt = e1.aftCmPer100Mt + (e2.aftCmPer100Mt - e1.aftCmPer100Mt) * clampedT
    )
  }

  fun resolveEffectiveParameters(project: TrimmingProject): EffectiveDraftParameters {
    val safeLbp = project.lbp.coerceAtLeast(10.0)
    val dfMean = project.effectiveDfMean
    val dmMean = project.effectiveDmMean
    val daMean = project.effectiveDaMean
    val endsMean = (dfMean + daMean) / 2.0
    val qMean = project.effectiveQuarterMean
    val initTrim = daMean - dfMean

    val stdRho = project.stdDensity.takeIf { it > 0.5 } ?: 1.025
    val rho = project.waterDensity.takeIf { it > 0.5 } ?: stdRho
    val densityFactor = rho / stdRho // TPC/MTC scale linearly with density; cm per 100MT scales inversely

    val hydroAtDraft = interpolateTrimHydroRows(project.hydroRows, qMean)
    val rawTpc = hydroAtDraft?.tpc ?: project.tpc
    val rawMtc = hydroAtDraft?.mtc ?: project.mtc
    val lcfInput = hydroAtDraft?.lcfInput ?: project.lcfInput

    val tpcActual = rawTpc * densityFactor
    val mtcActual = rawMtc * densityFactor
    val lcfAftPos = toAftPositiveFromMidship(lcfInput, safeLbp, project.lcfSignModeEnum)

    return EffectiveDraftParameters(
      activeDraftMeters = qMean,
      endsMeanMeters = endsMean,
      dfMeanMeters = dfMean,
      dmMeanMeters = dmMean,
      daMeanMeters = daMean,
      initialTrimMeters = initTrim,
      tpcActual = tpcActual,
      mtcActual = mtcActual,
      lcfInput = lcfInput,
      lcfAftPositiveMeters = lcfAftPos,
      densityScale = stdRho / rho
    )
  }

  fun effectiveEffectsForHold(
    project: TrimmingProject,
    hold: HoldTrimSpec,
    method: TrimmingMethod,
    params: EffectiveDraftParameters = resolveEffectiveParameters(project)
  ): Pair<Double, Double> {
    val safeLbp = project.lbp.coerceAtLeast(10.0)
    return when (method) {
      TrimmingMethod.TRIMMING_TABLE -> {
        val raw = interpolateTrimTableEffects(
          rows = project.trimTableRows,
          holdNo = hold.holdNo,
          draftMeters = params.activeDraftMeters,
          fallback = HoldTableEffect(hold.fwdEffectPer100MtCm, hold.aftEffectPer100MtCm)
        )
        (raw.fwdCmPer100Mt * params.densityScale) to (raw.aftCmPer100Mt * params.densityScale)
      }
      TrimmingMethod.LCF_HYDROSTATIC -> {
        val lcgAftPos = toAftPositiveFromMidship(hold.lcgInput, safeLbp, project.lcgSignModeEnum)
        computeEffectPer100MtCm(
          lbp = safeLbp,
          tpc = params.tpcActual,
          lcfAftPos = params.lcfAftPositiveMeters,
          mtc = params.mtcActual,
          lcgAftPos = lcgAftPos
        )
      }
    }
  }

  fun calculate(project: TrimmingProject): TrimmingSummary {
    val safeLbp = project.lbp.coerceAtLeast(10.0)
    val params = resolveEffectiveParameters(project)
    val method = project.methodEnum

    val holdResults = project.holds.sortedBy { it.holdNo }.map { hold ->
      val lcgAftPos = toAftPositiveFromMidship(hold.lcgInput, safeLbp, project.lcgSignModeEnum)
      val (effFwd100, effAft100) = effectiveEffectsForHold(project, hold, method, params)

      val factor = hold.plannedCargoMt / 100.0
      val dFwdCm = factor * effFwd100
      val dAftCm = factor * effAft100
      val dTrimCm = dAftCm - dFwdCm
      val moment = hold.plannedCargoMt * (lcgAftPos - params.lcfAftPositiveMeters)

      HoldTrimRowResult(
        hold = hold,
        lcgAftPositiveMeters = lcgAftPos,
        effectiveFwdPer100MtCm = effFwd100,
        effectiveAftPer100MtCm = effAft100,
        deltaFwdCm = dFwdCm,
        deltaAftCm = dAftCm,
        deltaTrimCm = dTrimCm,
        trimmingMomentMtM = moment
      )
    }

    val generatedTable = project.holds.sortedBy { it.holdNo }.map { hold ->
      val lcgAftPos = toAftPositiveFromMidship(hold.lcgInput, safeLbp, project.lcgSignModeEnum)
      hold.holdNo to computeEffectPer100MtCm(safeLbp, params.tpcActual, params.lcfAftPositiveMeters, params.mtcActual, lcgAftPos)
    }

    val totalCargo = holdResults.sumOf { it.hold.plannedCargoMt }
    val totalDeltaFwdMeters = holdResults.sumOf { it.deltaFwdCm } / 100.0
    val totalDeltaAftMeters = holdResults.sumOf { it.deltaAftCm } / 100.0

    val initMean = params.endsMeanMeters
    val initTrim = params.initialTrimMeters

    val newFwd = params.dfMeanMeters + totalDeltaFwdMeters
    val newAft = params.daMeanMeters + totalDeltaAftMeters
    val newMean = (newFwd + newAft) / 2.0
    val newTrim = newAft - newFwd

    return TrimmingSummary(
      project = project,
      effectiveParams = params,
      lcfAftPositiveMeters = params.lcfAftPositiveMeters,
      totalPlannedCargoMt = totalCargo,
      initialMeanDraftMeters = initMean,
      initialTrimMeters = initTrim,
      totalDeltaFwdMeters = totalDeltaFwdMeters,
      totalDeltaAftMeters = totalDeltaAftMeters,
      newFwdDraftMeters = newFwd,
      newAftDraftMeters = newAft,
      newMeanDraftMeters = newMean,
      newTrimMeters = newTrim,
      trimChangeMeters = newTrim - initTrim,
      trimAngleDeg = Math.toDegrees(atan2(newTrim, safeLbp)),
      targetTrimDiffMeters = newTrim - project.targetTrimMeters,
      holdResults = holdResults,
      generatedTableByLcf = generatedTable
    )
  }

  /**
   * Resolves the active 1, 2, or 3 hold numbers according to [project.holdCountModeEnum]
   * and [project.selectedHoldNos], filling in sensible outer/middle defaults if needed.
   */
  fun resolveSelectedHoldNos(project: TrimmingProject): List<Int> {
    val available = project.holds.map { it.holdNo }.sorted()
    if (available.isEmpty()) return emptyList()
    val count = project.holdCountModeEnum.count.coerceAtMost(available.size)
    val validChosen = project.selectedHoldNos.filter { it in available }.distinct()
    val result = validChosen.take(count).toMutableList()
    if (result.size < count) {
      val defaults = when (count) {
        1 -> listOf(available.first())
        2 -> listOf(available.first(), available.last())
        else -> listOf(available.first(), available[available.size / 2], available.last())
      }
      for (cand in defaults + available) {
        if (cand !in result) result += cand
        if (result.size == count) break
      }
    }
    return result.sorted()
  }

  /**
   * Solves cargo allocation across the active 1, 2, or 3 selected holds for [project.remainingCargoMt]
   * and [project.targetTrimMeters] under [method] (TRIMMING_TABLE or LCF_HYDROSTATIC).
   */
  fun solveForMethod(
    project: TrimmingProject,
    method: TrimmingMethod,
    fixedMiddleHoldMt: Double? = null
  ): HoldModeSolution {
    val params = resolveEffectiveParameters(project)
    val totalCargo = project.remainingCargoMt.coerceAtLeast(0.0)
    val chosenNos = resolveSelectedHoldNos(project)
    val holdsMap = project.holds.associateBy { it.holdNo }
    val selectedHolds = chosenNos.mapNotNull { holdsMap[it] }
    val countMode = when (selectedHolds.size) {
      0, 1 -> TrimmingHoldCountMode.ONE_HOLD
      2 -> TrimmingHoldCountMode.TWO_HOLDS
      else -> TrimmingHoldCountMode.THREE_HOLDS
    }

    if (selectedHolds.isEmpty()) {
      return HoldModeSolution(
        method = method,
        holdCountMode = countMode,
        allocations = emptyList(),
        totalCargoMt = totalCargo,
        initialFwdMeters = params.dfMeanMeters,
        initialAftMeters = params.daMeanMeters,
        initialTrimMeters = params.initialTrimMeters,
        newFwdDraftMeters = params.dfMeanMeters,
        newAftDraftMeters = params.daMeanMeters,
        newMeanDraftMeters = params.endsMeanMeters,
        newTrimMeters = params.initialTrimMeters,
        targetTrimMeters = project.targetTrimMeters,
        trimErrorMeters = params.initialTrimMeters - project.targetTrimMeters,
        isExactWithinBounds = false,
        statusOk = false,
        minAchievableTrimMeters = params.initialTrimMeters,
        maxAchievableTrimMeters = params.initialTrimMeters,
        messageCode = "NO_HOLDS"
      )
    }

    val effects = selectedHolds.map { h -> effectiveEffectsForHold(project, h, method, params) }
    val trimPerMt = effects.map { (fwd100, aft100) -> (aft100 - fwd100) / 10000.0 }
    val trimExtremes = trimPerMt.map { params.initialTrimMeters + totalCargo * it }
    val minTrim = trimExtremes.minOrNull() ?: params.initialTrimMeters
    val maxTrim = trimExtremes.maxOrNull() ?: params.initialTrimMeters
    val neededDeltaTrim = project.targetTrimMeters - params.initialTrimMeters

    val weights: List<Double>
    val isExact: Boolean
    val msgCode: String

    when (selectedHolds.size) {
      1 -> {
        weights = listOf(totalCargo)
        val err = abs((params.initialTrimMeters + totalCargo * trimPerMt[0]) - project.targetTrimMeters)
        isExact = err < 0.05
        msgCode = if (isExact) "OK" else "SINGLE_HOLD"
      }

      2 -> {
        val tA = trimPerMt[0]
        val tB = trimPerMt[1]
        val slope = tA - tB
        if (abs(slope) < 1e-9) {
          val half = totalCargo / 2.0
          weights = listOf(half, totalCargo - half)
          isExact = abs((params.initialTrimMeters + totalCargo * tA) - project.targetTrimMeters) < 0.01
          msgCode = "SAME_LCG"
        } else {
          val rawA = (neededDeltaTrim - totalCargo * tB) / slope
          val rawB = totalCargo - rawA
          val inBounds = rawA >= -1e-4 && rawB >= -1e-4
          val finalA = rawA.coerceIn(0.0, totalCargo)
          val finalB = (totalCargo - finalA).coerceAtLeast(0.0)
          weights = listOf(finalA, finalB)
          isExact = inBounds
          msgCode = if (inBounds) "OK" else "OUT_OF_RANGE"
        }
      }

      else -> {
        // 3 Holds: indices 0, 1, 2
        // Pick outer pair (idxA, idxC) with maximum slope difference so linear system is well-conditioned
        val pairs = listOf(Triple(0, 2, 1), Triple(0, 1, 2), Triple(1, 2, 0))
        val bestTriple = pairs.maxByOrNull { (iA, iC, _) -> abs(trimPerMt[iA] - trimPerMt[iC]) }!!
        val idxA = bestTriple.first
        val idxC = bestTriple.second
        val idxB = bestTriple.third

        val tA = trimPerMt[idxA]
        val tC = trimPerMt[idxC]
        val tB = trimPerMt[idxB]
        val slopeAC = tA - tC

        if (abs(slopeAC) < 1e-9) {
          val each = totalCargo / 3.0
          weights = listOf(each, each, totalCargo - 2.0 * each)
          isExact = abs((params.initialTrimMeters + totalCargo * tA) - project.targetTrimMeters) < 0.01
          msgCode = "SAME_LCG"
        } else {
          val a0 = (neededDeltaTrim - totalCargo * tC) / slopeAC
          val a1 = (tC - tB) / slopeAC
          val c0 = totalCargo - a0
          val c1 = -1.0 - a1

          var lo = 0.0
          var hi = totalCargo

          fun applyLinearLowerBound(k0: Double, k1: Double) {
            // k0 + k1 * wB >= -1e-6
            if (abs(k1) < 1e-12) {
              if (k0 < -1e-6) {
                lo = 1.0; hi = -1.0
              }
            } else if (k1 > 0) {
              lo = max(lo, (-k0 - 1e-6) / k1)
            } else {
              hi = min(hi, (-k0 - 1e-6) / k1)
            }
          }

          applyLinearLowerBound(a0, a1)
          applyLinearLowerBound(c0, c1)

          if (lo <= hi + 1e-5) {
            val safeLo = lo.coerceIn(0.0, totalCargo)
            val safeHi = max(safeLo, hi.coerceAtMost(totalCargo))
            val denom = a1 * a1 + 1.0 + c1 * c1
            val balancedB = if (denom > 1e-12) -(a0 * a1 + c0 * c1) / denom else totalCargo / 3.0
            val chosenB = (fixedMiddleHoldMt ?: balancedB).coerceIn(safeLo, safeHi)
            val chosenA = (a0 + a1 * chosenB).coerceIn(0.0, totalCargo - chosenB)
            val chosenC = (totalCargo - chosenB - chosenA).coerceAtLeast(0.0)
            val tmp = DoubleArray(3)
            tmp[idxA] = chosenA
            tmp[idxB] = chosenB
            tmp[idxC] = chosenC
            weights = tmp.toList()
            isExact = true
            msgCode = "OK"
          } else {
            // Target trim out of achievable 3-hold bounds: clamp onto closest extreme hold
            val bestIdx = (0..2).minByOrNull { k ->
              abs((params.initialTrimMeters + totalCargo * trimPerMt[k]) - project.targetTrimMeters)
            } ?: 0
            weights = (0..2).map { if (it == bestIdx) totalCargo else 0.0 }
            isExact = false
            msgCode = "OUT_OF_RANGE"
          }
        }
      }
    }

    val allocations = selectedHolds.mapIndexed { idx, h ->
      val w = weights[idx]
      val (fwd100, aft100) = effects[idx]
      TrimHoldAllocation(
        holdNo = h.holdNo,
        holdName = h.name,
        weightMt = w,
        deltaFwdCm = (w / 100.0) * fwd100,
        deltaAftCm = (w / 100.0) * aft100,
        effFwdPer100MtCm = fwd100,
        effAftPer100MtCm = aft100
      )
    }

    val totalDFwdM = allocations.sumOf { it.deltaFwdCm } / 100.0
    val totalDAftM = allocations.sumOf { it.deltaAftCm } / 100.0
    val newFwd = params.dfMeanMeters + totalDFwdM
    val newAft = params.daMeanMeters + totalDAftM
    val newTrim = newAft - newFwd
    val err = newTrim - project.targetTrimMeters

    return HoldModeSolution(
      method = method,
      holdCountMode = countMode,
      allocations = allocations,
      totalCargoMt = totalCargo,
      initialFwdMeters = params.dfMeanMeters,
      initialAftMeters = params.daMeanMeters,
      initialTrimMeters = params.initialTrimMeters,
      newFwdDraftMeters = newFwd,
      newAftDraftMeters = newAft,
      newMeanDraftMeters = (newFwd + newAft) / 2.0,
      newTrimMeters = newTrim,
      targetTrimMeters = project.targetTrimMeters,
      trimErrorMeters = err,
      isExactWithinBounds = isExact,
      statusOk = isExact && abs(err) < 0.05,
      minAchievableTrimMeters = minTrim,
      maxAchievableTrimMeters = maxTrim,
      messageCode = msgCode
    )
  }

  fun compareMethods(
    project: TrimmingProject,
    fixedMiddleHoldMt: Double? = null
  ): TrimComparisonResult {
    val tableSol = solveForMethod(project, TrimmingMethod.TRIMMING_TABLE, fixedMiddleHoldMt)
    val lcfSol = solveForMethod(project, TrimmingMethod.LCF_HYDROSTATIC, fixedMiddleHoldMt)

    val lcfByHold = lcfSol.allocations.associateBy { it.holdNo }
    val comparisons = tableSol.allocations.map { tAlloc ->
      val lAlloc = lcfByHold[tAlloc.holdNo]
      val lMt = lAlloc?.weightMt ?: 0.0
      HoldMethodComparison(
        holdNo = tAlloc.holdNo,
        holdName = tAlloc.holdName,
        tableMt = tAlloc.weightMt,
        lcfMt = lMt,
        diffMt = lMt - tAlloc.weightMt
      )
    }

    return TrimComparisonResult(
      tableSolution = tableSol,
      lcfSolution = lcfSol,
      holdComparisons = comparisons,
      maxHoldDiffMt = comparisons.maxOfOrNull { abs(it.diffMt) } ?: 0.0,
      trimDiffCm = (lcfSol.newTrimMeters - tableSol.newTrimMeters) * 100.0,
      dfDiffCm = (lcfSol.newFwdDraftMeters - tableSol.newFwdDraftMeters) * 100.0,
      daDiffCm = (lcfSol.newAftDraftMeters - tableSol.newAftDraftMeters) * 100.0
    )
  }

  /**
   * Generates a full multi-draft Trimming Table across every hydrostatic draft row in [project.hydroRows]
   * (or the active draft if [hydroRows] is empty) and also updates per-hold fallback coefficients.
   */
  fun populateTableFromHydrostatics(project: TrimmingProject): TrimmingProject {
    val safeLbp = project.lbp.coerceAtLeast(10.0)
    val params = resolveEffectiveParameters(project)
    val stdRho = project.stdDensity.takeIf { it > 0.5 } ?: 1.025

    val sourceHydroRows = if (project.hydroRows.isNotEmpty()) {
      project.hydroRows.sortedBy { it.draftMeters }
    } else {
      listOf(
        TrimHydroRow(
          draftMeters = (Math.round(params.activeDraftMeters * 100.0) / 100.0),
          tpc = project.tpc,
          mtc = project.mtc,
          lcfInput = project.lcfInput
        )
      )
    }

    val generatedDraftRows = sourceHydroRows.map { hRow ->
      val lcfAftPos = toAftPositiveFromMidship(hRow.lcfInput, safeLbp, project.lcfSignModeEnum)
      val effectsMap = project.holds.sortedBy { it.holdNo }.associate { hold ->
        val lcgAftPos = toAftPositiveFromMidship(hold.lcgInput, safeLbp, project.lcgSignModeEnum)
        val (fwd100, aft100) = computeEffectPer100MtCm(
          lbp = safeLbp,
          tpc = hRow.tpc,
          lcfAftPos = lcfAftPos,
          mtc = hRow.mtc,
          lcgAftPos = lcgAftPos
        )
        hold.holdNo to HoldTableEffect(
          fwdCmPer100Mt = Math.round(fwd100 * 100.0) / 100.0,
          aftCmPer100Mt = Math.round(aft100 * 100.0) / 100.0
        )
      }
      TrimTableDraftRow(draftMeters = hRow.draftMeters, holdEffects = effectsMap)
    }

    // Also update single-point hold coefficients at active draft (at std density)
    val stdLcfAftPos = params.lcfAftPositiveMeters
    val stdTpc = (params.tpcActual / (project.waterDensity.takeIf { it > 0.5 } ?: stdRho) * stdRho)
    val stdMtc = (params.mtcActual / (project.waterDensity.takeIf { it > 0.5 } ?: stdRho) * stdRho)
    val updatedHolds = project.holds.map { hold ->
      val lcgAftPos = toAftPositiveFromMidship(hold.lcgInput, safeLbp, project.lcgSignModeEnum)
      val (fwd100, aft100) = computeEffectPer100MtCm(safeLbp, stdTpc, stdLcfAftPos, stdMtc, lcgAftPos)
      hold.copy(
        fwdEffectPer100MtCm = Math.round(fwd100 * 100.0) / 100.0,
        aftEffectPer100MtCm = Math.round(aft100 * 100.0) / 100.0
      )
    }

    return project.copy(
      holds = updatedHolds,
      trimTableRows = generatedDraftRows
    )
  }

  /**
   * Solves the exact cargo tonnage split (wA + wB = totalPairCargoMt) between two selected holds
   * while keeping all other holds fixed, to reach [project.targetTrimMeters].
   */
  fun solveTwoHoldDistribution(
    project: TrimmingProject,
    holdANo: Int,
    holdBNo: Int,
    totalPairCargoMt: Double
  ): TwoHoldTrimSolution? {
    if (holdANo == holdBNo) return null
    val summary = calculate(project)
    val rowA = summary.holdResults.firstOrNull { it.hold.holdNo == holdANo } ?: return null
    val rowB = summary.holdResults.firstOrNull { it.hold.holdNo == holdBNo } ?: return null

    // Trim effect in meters per 1 MT loaded in hold i
    val trimPerMtA = (rowA.effectiveAftPer100MtCm - rowA.effectiveFwdPer100MtCm) / 10000.0
    val trimPerMtB = (rowB.effectiveAftPer100MtCm - rowB.effectiveFwdPer100MtCm) / 10000.0

    val otherHoldsTrimMeters = summary.holdResults
      .filter { it.hold.holdNo != holdANo && it.hold.holdNo != holdBNo }
      .sumOf { it.deltaTrimCm / 100.0 }
    val baseTrimWithoutPair = summary.initialTrimMeters + otherHoldsTrimMeters

    val trimAllInA = baseTrimWithoutPair + totalPairCargoMt * trimPerMtA
    val trimAllInB = baseTrimWithoutPair + totalPairCargoMt * trimPerMtB
    val minTrim = min(trimAllInA, trimAllInB)
    val maxTrim = max(trimAllInA, trimAllInB)

    val slope = trimPerMtA - trimPerMtB
    if (abs(slope) < 1e-9) {
      val half = totalPairCargoMt / 2.0
      return TwoHoldTrimSolution(
        holdANo = holdANo,
        holdBNo = holdBNo,
        totalPairCargoMt = totalPairCargoMt,
        solvedHoldAMt = half,
        solvedHoldBMt = half,
        achievedTrimMeters = trimAllInA,
        isExactWithinBounds = false,
        minAchievableTrimMeters = minTrim,
        maxAchievableTrimMeters = maxTrim,
        messageCode = "SAME_LCG"
      )
    }

    val rawWeightA = (project.targetTrimMeters - baseTrimWithoutPair - totalPairCargoMt * trimPerMtB) / slope
    val rawWeightB = totalPairCargoMt - rawWeightA
    val withinBounds = rawWeightA >= -1e-4 && rawWeightB >= -1e-4

    val finalA = rawWeightA.coerceIn(0.0, totalPairCargoMt.coerceAtLeast(0.0))
    val finalB = (totalPairCargoMt - finalA).coerceAtLeast(0.0)
    val achievedTrim = baseTrimWithoutPair + finalA * trimPerMtA + finalB * trimPerMtB

    return TwoHoldTrimSolution(
      holdANo = holdANo,
      holdBNo = holdBNo,
      totalPairCargoMt = totalPairCargoMt,
      solvedHoldAMt = finalA,
      solvedHoldBMt = finalB,
      achievedTrimMeters = achievedTrim,
      isExactWithinBounds = withinBounds,
      minAchievableTrimMeters = minTrim,
      maxAchievableTrimMeters = maxTrim,
      messageCode = if (withinBounds) "OK" else "OUT_OF_RANGE"
    )
  }

  /**
   * Computes how many MT to shift from [fromHoldNo] to [toHoldNo] (without changing total cargo)
   * to bring current new trim to [project.targetTrimMeters].
   */
  fun solveCargoShift(
    project: TrimmingProject,
    fromHoldNo: Int,
    toHoldNo: Int
  ): CargoShiftSolution? {
    if (fromHoldNo == toHoldNo) return null
    val summary = calculate(project)
    val fromRow = summary.holdResults.firstOrNull { it.hold.holdNo == fromHoldNo } ?: return null
    val toRow = summary.holdResults.firstOrNull { it.hold.holdNo == toHoldNo } ?: return null

    val trimPerMtFrom = (fromRow.effectiveAftPer100MtCm - fromRow.effectiveFwdPer100MtCm) / 10000.0
    val trimPerMtTo = (toRow.effectiveAftPer100MtCm - toRow.effectiveFwdPer100MtCm) / 10000.0
    val diffPerMt = trimPerMtTo - trimPerMtFrom
    if (abs(diffPerMt) < 1e-9) return null

    val neededTrimDelta = project.targetTrimMeters - summary.newTrimMeters
    val shiftAmt = neededTrimDelta / diffPerMt

    val actualFrom = if (shiftAmt >= 0.0) fromHoldNo else toHoldNo
    val actualTo = if (shiftAmt >= 0.0) toHoldNo else fromHoldNo

    return CargoShiftSolution(
      fromHoldNo = actualFrom,
      toHoldNo = actualTo,
      shiftAmountMt = abs(shiftAmt),
      achievedTrimMeters = project.targetTrimMeters
    )
  }

  fun interpolateVesselHydrostatics(vessel: Vessel, meanDraft: Double): VesselHydroSnapshot {
    val rows = vessel.sortedRows()
    if (rows.isEmpty()) return VesselHydroSnapshot(tpc = 50.0, lcfAftPosMeters = 0.0, mtc = 650.0)
    if (rows.size == 1) {
      val r = rows.first()
      return VesselHydroSnapshot(r.tpc, r.lcf, r.mtc)
    }
    val (r1, r2) = when {
      meanDraft <= rows.first().draft -> rows[0] to rows[1]
      meanDraft >= rows.last().draft -> rows[rows.lastIndex - 1] to rows[rows.lastIndex]
      else -> {
        var pair = rows[rows.lastIndex - 1] to rows[rows.lastIndex]
        for (i in 0 until rows.lastIndex) {
          if (meanDraft >= rows[i].draft && meanDraft <= rows[i + 1].draft) {
            pair = rows[i] to rows[i + 1]
            break
          }
        }
        pair
      }
    }
    val span = r2.draft - r1.draft
    val t = if (abs(span) < 1e-9) 0.0 else (meanDraft - r1.draft) / span
    return VesselHydroSnapshot(
      tpc = r1.tpc + (r2.tpc - r1.tpc) * t,
      lcfAftPosMeters = r1.lcf + (r2.lcf - r1.lcf) * t,
      mtc = r1.mtc + (r2.mtc - r1.mtc) * t
    )
  }

  /**
   * Builds Hold specs & multi-draft hydrostatics/trimming table from a saved [Vessel].
   * Note: Vessel hydrostatic rows store LCF in MIDSHIP_PLUS_AFT convention; when [targetSignMode]
   * is provided (e.g., MIDSHIP_PLUS_FWD), all LCF & LCG values are converted cleanly.
   */
  fun buildProjectFromVessel(
    vessel: Vessel,
    meanDraft: Double = 7.5,
    includeAllHolds: Boolean = false,
    targetSignMode: LongitudinalSignMode = LongitudinalSignMode.MIDSHIP_PLUS_AFT,
  ): TrimmingProject {
    val hydro = interpolateVesselHydrostatics(vessel, meanDraft)
    val safeLbp = vessel.lbp.coerceAtLeast(10.0)
    val vesselHolds = vessel.sortedHolds()
    val rawHoldList = if (vesselHolds.isNotEmpty()) {
      if (includeAllHolds) vesselHolds else vesselHolds.take(3)
    } else {
      emptyList()
    }
    val holdCount = if (rawHoldList.isEmpty()) 3 else rawHoldList.size

    val specs = if (rawHoldList.isEmpty()) {
      (1..3).map { idx ->
        val lcgAftPos = defaultLcgForIndex(idx - 1, 3, safeLbp)
        val (fwd100, aft100) = computeEffectPer100MtCm(safeLbp, hydro.tpc, hydro.lcfAftPosMeters, hydro.mtc, lcgAftPos)
        HoldTrimSpec(
          holdNo = idx,
          name = "CH $idx",
          lcgInput = Math.round(fromAftPositiveToInput(lcgAftPos, safeLbp, targetSignMode) * 100.0) / 100.0,
          fwdEffectPer100MtCm = Math.round(fwd100 * 100.0) / 100.0,
          aftEffectPer100MtCm = Math.round(aft100 * 100.0) / 100.0,
          plannedCargoMt = 0.0,
          maxCapacityMt = 0.0
        )
      }
    } else {
      val hasConfiguredHoldLcg = rawHoldList.any { abs(it.lcgMeters) > 1e-4 }
      rawHoldList.mapIndexed { idx, spec ->
        val lcgAftPos = if (hasConfiguredHoldLcg) spec.lcgMeters else defaultLcgForIndex(idx, holdCount, safeLbp)
        val (fwd100, aft100) = computeEffectPer100MtCm(safeLbp, hydro.tpc, hydro.lcfAftPosMeters, hydro.mtc, lcgAftPos)
        HoldTrimSpec(
          holdNo = spec.holdNo,
          name = "CH ${spec.holdNo}",
          lcgInput = Math.round(fromAftPositiveToInput(lcgAftPos, safeLbp, targetSignMode) * 100.0) / 100.0,
          fwdEffectPer100MtCm = Math.round(fwd100 * 100.0) / 100.0,
          aftEffectPer100MtCm = Math.round(aft100 * 100.0) / 100.0,
          plannedCargoMt = 0.0,
          maxCapacityMt = spec.maxTanktopWeightMt
        )
      }
    }

    val trimHydroRows = vessel.sortedRows().map { r ->
      TrimHydroRow(
        draftMeters = r.draft,
        tpc = r.tpc,
        mtc = r.mtc,
        lcfInput = Math.round(fromAftPositiveToInput(r.lcf, safeLbp, targetSignMode) * 1000.0) / 1000.0
      )
    }

    val base = TrimmingProject(
      projectName = vessel.name.ifBlank { "Vessel" },
      vesselId = vessel.id,
      vesselName = vessel.name,
      method = TrimmingMethod.TRIMMING_TABLE.code,
      holdCountMode = TrimmingHoldCountMode.TWO_HOLDS.code,
      selectedHoldNos = listOf(specs.first().holdNo, specs.last().holdNo).distinct(),
      lcfSignMode = targetSignMode.code,
      lcgSignMode = targetSignMode.code,
      lbp = safeLbp,
      initialFwdDraft = meanDraft,
      initialAftDraft = meanDraft,
      stdDensity = vessel.stdDensity.takeIf { it > 0.5 } ?: 1.025,
      waterDensity = vessel.stdDensity.takeIf { it > 0.5 } ?: 1.025,
      tpc = Math.round(hydro.tpc * 100.0) / 100.0,
      lcfInput = Math.round(fromAftPositiveToInput(hydro.lcfAftPosMeters, safeLbp, targetSignMode) * 1000.0) / 1000.0,
      mtc = Math.round(hydro.mtc * 100.0) / 100.0,
      targetTrimMeters = 0.0,
      holds = specs,
      hydroRows = trimHydroRows
    )
    return if (trimHydroRows.isNotEmpty()) populateTableFromHydrostatics(base) else base
  }

  /**
   * Refreshes an active [TrimmingProject] from the authoritative [Vessel] Ship Data
   * (Hydrostatic table, LBP, standard density, and Hold LCG / Tanktop limits) while
   * preserving current survey draft readings, remaining cargo, and target trim.
   */
  fun syncProjectWithVessel(
    project: TrimmingProject,
    vessel: Vessel,
    rebuildTrimTable: Boolean = false,
  ): TrimmingProject {
    val safeLbp = vessel.lbp.coerceAtLeast(10.0)
    val lcfMode = project.lcfSignModeEnum
    val lcgMode = project.lcgSignModeEnum
    val meanDraft = project.effectiveQuarterMean.takeIf { it > 0.5 }
      ?: vessel.sortedRows().let { if (it.isNotEmpty()) (it.first().draft + it.last().draft) / 2.0 else 7.5 }
    val hydro = interpolateVesselHydrostatics(vessel, meanDraft)

    val syncedHydroRows = vessel.sortedRows().map { r ->
      TrimHydroRow(
        draftMeters = r.draft,
        tpc = r.tpc,
        mtc = r.mtc,
        lcfInput = Math.round(fromAftPositiveToInput(r.lcf, safeLbp, lcfMode) * 1000.0) / 1000.0
      )
    }

    val existingByHold = project.holds.associateBy { it.holdNo }
    val vesselHolds = vessel.sortedHolds()
    val syncedHolds = if (vesselHolds.isNotEmpty()) {
      val hasAnyShipHoldLcg = vesselHolds.any { abs(it.lcgMeters) > 1e-4 }
      vesselHolds.mapIndexed { idx, spec ->
        val prev = existingByHold[spec.holdNo]
        val lcgAftPos = when {
          hasAnyShipHoldLcg -> spec.lcgMeters
          prev != null -> toAftPositiveFromMidship(prev.lcgInput, project.lbp.coerceAtLeast(10.0), lcgMode)
          else -> defaultLcgForIndex(idx, vesselHolds.size, safeLbp)
        }
        val (fwd100, aft100) = computeEffectPer100MtCm(safeLbp, hydro.tpc, hydro.lcfAftPosMeters, hydro.mtc, lcgAftPos)
        HoldTrimSpec(
          holdNo = spec.holdNo,
          name = prev?.name?.ifBlank { "CH ${spec.holdNo}" } ?: "CH ${spec.holdNo}",
          lcgInput = Math.round(fromAftPositiveToInput(lcgAftPos, safeLbp, lcgMode) * 100.0) / 100.0,
          fwdEffectPer100MtCm = Math.round(fwd100 * 100.0) / 100.0,
          aftEffectPer100MtCm = Math.round(aft100 * 100.0) / 100.0,
          plannedCargoMt = prev?.plannedCargoMt ?: 0.0,
          maxCapacityMt = spec.maxTanktopWeightMt
        )
      }
    } else {
      project.holds
    }

    val availNos = syncedHolds.map { it.holdNo }.toSet()
    val validSel = project.selectedHoldNos.filter { it in availNos }.ifEmpty {
      if (syncedHolds.size >= 2) listOf(syncedHolds.first().holdNo, syncedHolds.last().holdNo)
      else syncedHolds.map { it.holdNo }
    }

    val updated = project.copy(
      vesselId = vessel.id,
      vesselName = vessel.name,
      lbp = safeLbp,
      stdDensity = vessel.stdDensity.takeIf { it > 0.5 } ?: project.stdDensity,
      tpc = Math.round(hydro.tpc * 100.0) / 100.0,
      mtc = Math.round(hydro.mtc * 100.0) / 100.0,
      lcfInput = Math.round(fromAftPositiveToInput(hydro.lcfAftPosMeters, safeLbp, lcfMode) * 1000.0) / 1000.0,
      holds = syncedHolds,
      selectedHoldNos = validSel,
      hydroRows = if (syncedHydroRows.isNotEmpty()) syncedHydroRows else project.hydroRows
    )

    return if ((rebuildTrimTable || updated.trimTableRows.isEmpty()) && updated.hydroRows.isNotEmpty()) {
      populateTableFromHydrostatics(updated)
    } else {
      updated
    }
  }

  /**
   * Mirrors Hydrostatic Table rows and Hold LCGs edited in Trimming back into the linked
   * Ship Data [Vessel] so the user never has to enter or maintain the same table twice.
   */
  fun applyProjectDataToVessel(
    project: TrimmingProject,
    vessel: Vessel,
  ): Vessel {
    val safeLbp = project.lbp.coerceAtLeast(10.0)
    val lcfMode = project.lcfSignModeEnum
    val lcgMode = project.lcgSignModeEnum

    val existingVesselRows = vessel.sortedRows()
    val existingDispByDraft = existingVesselRows.associateBy { Math.round(it.draft * 1000.0) }
    val nextHydroRows = if (project.hydroRows.isNotEmpty()) {
      project.hydroRows.sortedBy { it.draftMeters }.map { r ->
        val key = Math.round(r.draftMeters * 1000.0)
        val matchedDisp = existingDispByDraft[key]?.displacement
          ?: interpolateDisplacement(existingVesselRows, r.draftMeters)
        HydrostaticRow(
          draft = r.draftMeters,
          displacement = matchedDisp,
          tpc = r.tpc,
          lcf = Math.round(toAftPositiveFromMidship(r.lcfInput, safeLbp, lcfMode) * 1000.0) / 1000.0,
          mtc = r.mtc
        )
      }
    } else {
      vessel.hydrostaticRows
    }

    val existingHoldByNo = vessel.cargoHolds.associateBy { it.holdNo }
    val nextHolds = project.holds.sortedBy { it.holdNo }.map { h ->
      val aftLcg = Math.round(toAftPositiveFromMidship(h.lcgInput, safeLbp, lcgMode) * 100.0) / 100.0
      val prev = existingHoldByNo[h.holdNo]
      prev?.copy(lcgMeters = aftLcg) ?: CargoHoldSpec(
        holdNo = h.holdNo,
        name = "Hầm ${h.holdNo} (${h.shortLabel})",
        grainVolumeM3 = 0.0,
        baleVolumeM3 = 0.0,
        tanktopAreaM2 = 0.0,
        maxTanktopStrengthMtPerM2 = 20.0,
        lcgMeters = aftLcg
      )
    }

    return vessel.copy(
      lbp = safeLbp,
      stdDensity = project.stdDensity.takeIf { it > 0.5 } ?: vessel.stdDensity,
      hydrostaticRows = nextHydroRows,
      cargoHolds = nextHolds
    )
  }

  private fun interpolateDisplacement(rows: List<HydrostaticRow>, draft: Double): Double {
    if (rows.isEmpty()) return 0.0
    if (rows.size == 1) return rows.first().displacement
    val (r1, r2) = when {
      draft <= rows.first().draft -> rows[0] to rows[1]
      draft >= rows.last().draft -> rows[rows.lastIndex - 1] to rows[rows.lastIndex]
      else -> {
        var pair = rows[rows.lastIndex - 1] to rows[rows.lastIndex]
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
    return (r1.displacement + (r2.displacement - r1.displacement) * t).coerceAtLeast(0.0)
  }

  fun buildProjectFromMaxLoad(
    vessel: Vessel,
    meanDraft: Double,
    plannedByHold: Map<Int, Double>,
    calcTitle: String
  ): TrimmingProject {
    val base = buildProjectFromVessel(
      vessel = vessel,
      meanDraft = meanDraft.takeIf { it > 0.5 } ?: 7.5,
      includeAllHolds = true,
      targetSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD
    )
    val mergedHolds = base.holds.map { h ->
      val w = plannedByHold[h.holdNo] ?: h.plannedCargoMt
      h.copy(plannedCargoMt = Math.round(w * 10.0) / 10.0)
    }
    val remaining = mergedHolds.sumOf { it.plannedCargoMt }.takeIf { it > 0.0 } ?: base.remainingCargoMt
    return base.copy(
      projectName = "$calcTitle - Trimming",
      remainingCargoMt = remaining,
      holds = mergedHolds
    )
  }

  private fun defaultLcgForIndex(index: Int, totalHolds: Int, lbp: Double): Double {
    if (totalHolds <= 1) return 0.0
    // Typical cargo block extends from approx -0.36*LBP (fwd) to +0.28*LBP (aft, engine room is aft)
    val startFwd = -0.36 * lbp
    val endAft = 0.28 * lbp
    val fraction = index.toDouble() / (totalHolds - 1).toDouble()
    return startFwd + (endAft - startFwd) * fraction
  }
}
