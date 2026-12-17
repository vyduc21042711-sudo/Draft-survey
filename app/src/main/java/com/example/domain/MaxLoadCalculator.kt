package com.example.domain

import com.example.model.CargoHoldSpec
import com.example.model.HoldAllocationMode
import com.example.model.HoldCompareBasis
import com.example.model.HydrostaticRow
import com.example.model.LoadLineSeason
import com.example.model.MaxLoadCalculation
import com.example.model.MaxLoadDraftMode
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.Vessel
import kotlin.math.abs

data class HoldAllocationResult(
  val hold: CargoHoldSpec,
  val isIncluded: Boolean,
  val holdCapacityM3: Double,
  val volumeRatioPct: Double,
  val allocatedCargoMt: Double,
  val requiredVolumeM3: Double,
  val volumeFillPct: Double,
  val volumeMarginM3: Double,
  val isVolumeSufficient: Boolean,
  val appliedTanktopMtPerM2: Double,
  val permissibleTanktopWeightMt: Double,
  val tanktopUtilizationPct: Double,
  val tanktopMarginMt: Double,
  val isTanktopSafe: Boolean,
)

data class HoldDistributionSummary(
  val allocationMode: HoldAllocationMode,
  val targetCargoMt: Double,
  val totalAllocatedCargoMt: Double,
  val allocationDifferenceMt: Double,
  val hasHoldsConfigured: Boolean,
  val activeHoldCount: Int,
  val totalActiveHoldVolumeM3: Double,
  val totalRequiredCargoVolumeM3: Double,
  val overallVolumeFillPct: Double,
  val overallVolumeMarginM3: Double,
  val isAllVolumeSufficient: Boolean,
  val totalPermissibleTanktopWeightMt: Double,
  val maxTanktopUtilizationPct: Double,
  val isAllTanktopSafe: Boolean,
  val overloadedHoldNos: List<Int>,
  val overflowVolumeHoldNos: List<Int>,
  val holdResults: List<HoldAllocationResult>,
)

data class ZoneLimitEvaluation(
  val zoneLabel: String,
  val parsedSeason: LoadLineSeason?,
  val zoneDraftLimitMeters: Double?,
  val zoneMaxLoadableMt: Double?,
  val excessDraftMeters: Double,
  val excessCargoMt: Double,
  val isOverLimit: Boolean,
  val hierarchyConflictOnly: Boolean,
  val needsDraftInputForZone: Boolean,
)

data class MaxLoadSummary(
  val calc: MaxLoadCalculation,
  val vessel: Vessel,
  val resolvedLimitDraft: Double,
  val effectiveSeasonalDrafts: SeasonalLoadLineDrafts,
  val effectiveSaltWaterDraft: Double,
  val displacementAtStdDensity: Double,
  val tpcAtDraft: Double,
  val densityCorrection: Double,
  val displacementAtLoadingPort: Double,
  val totalDeadweight: Double,
  val totalNcw: Double,
  val loadableCargoBeforeConsumption: Double,
  val maxLoadableCargo: Double,
  val declaredDifference: Double,
  val molooMoreDelta: Double,
  val molooMoreTotal: Double,
  val molooLessDelta: Double,
  val molooLessTotal: Double,
  val actualDiffVsNomination: Double,
  val actualPctVsNomination: Double,
  val adjustedDiffVsNomination: Double,
  val adjustedPctVsNomination: Double,
  val isWithinMoloo: Boolean,
  val requiredCargoVolumeM3: Double,
  val isDraftOutOfTableRange: Boolean,
  val exceedsLimitingPoint: Boolean,
  val loadPortZoneCheck: ZoneLimitEvaluation,
  val disportZoneCheck: ZoneLimitEvaluation,
  val hasAnyZoneOverloadWarning: Boolean,
  val holdDistribution: HoldDistributionSummary,
)

object MaxLoadCalculator {

  fun calculate(vessel: Vessel, calc: MaxLoadCalculation): MaxLoadSummary {
    val rows = vessel.sortedRows()
    val effectiveSeasonalDrafts = if (calc.seasonalDrafts.hasAnyConfigured) {
      calc.seasonalDrafts
    } else {
      vessel.seasonalDrafts
    }
    val chosenSeason = calc.selectedSeasonEnum
    val resolvedLimitDraft = when {
      calc.draftModeEnum == MaxLoadDraftMode.SEASONAL -> {
        val seasonDraft = effectiveSeasonalDrafts.draftFor(chosenSeason)
        if (seasonDraft > 0.0) seasonDraft else calc.maxLimitDraft
      }
      else -> calc.maxLimitDraft
    }

    val stdDensity = if (vessel.stdDensity > 0.5) vessel.stdDensity else 1.025
    val totalNcw = calc.ballast +
      calc.freshWater +
      calc.fuelOil +
      calc.dieselOil +
      calc.constant +
      calc.hoggingSaggingMt +
      calc.otherOrConsumption

    val effectiveDraft = (resolvedLimitDraft - calc.sagAllowance).coerceAtLeast(0.0)
    val (dispStd, tpc, outOfRange) = interpolateDispAndTpc(rows, effectiveDraft)

    val densityCorrection = ((calc.waterDensity - stdDensity) * dispStd) / stdDensity
    val dispLoadingPort = dispStd + densityCorrection
    val totalDeadweight = dispLoadingPort - calc.lightShip

    val loadableBeforeConsumption = totalDeadweight - totalNcw
    val maxLoadableCargo = loadableBeforeConsumption - calc.postConsumption
    val declaredDiff = calc.cargoDeclaredToLoad - maxLoadableCargo

    val molooFraction = calc.molooPercent / 100.0
    val nom = calc.chartererNomination
    val moreDelta = nom * molooFraction
    val moreTotal = nom + moreDelta
    val lessDelta = -nom * molooFraction
    val lessTotal = nom + lessDelta

    val actualDiff = maxLoadableCargo - nom
    val actualPct = if (nom > 0.0) (actualDiff / nom) * 100.0 else 0.0

    val adjustedCargo = if (calc.cargoDeclaredToLoad > 0.0) calc.cargoDeclaredToLoad else maxLoadableCargo
    val adjustedDiff = adjustedCargo - nom
    val adjustedPct = if (nom > 0.0) (adjustedDiff / nom) * 100.0 else 0.0

    val withinMoloo = if (nom > 0.0) maxLoadableCargo in lessTotal..moreTotal else true
    val requiredVol = (maxLoadableCargo.coerceAtLeast(0.0)) * calc.stowageFactor.coerceAtLeast(0.0)
    val exceedsLimiting = calc.limitingPoint > 0.0 && effectiveDraft > calc.limitingPoint

    val loadPortZoneCheck = evaluateZoneLimit(
      zoneLabel = calc.loadPortZone,
      rows = rows,
      stdDensity = stdDensity,
      waterDensity = calc.waterDensity,
      sagAllowance = calc.sagAllowance,
      lightShip = calc.lightShip,
      totalNcw = totalNcw,
      postConsumption = calc.postConsumption,
      actualLimitDraft = resolvedLimitDraft,
      actualMaxLoadable = maxLoadableCargo,
      draftMode = calc.draftModeEnum,
      selectedSeason = chosenSeason,
      seasonalDrafts = effectiveSeasonalDrafts
    )
    val disportZoneCheck = evaluateZoneLimit(
      zoneLabel = calc.disportZone,
      rows = rows,
      stdDensity = stdDensity,
      waterDensity = calc.waterDensity,
      sagAllowance = calc.sagAllowance,
      lightShip = calc.lightShip,
      totalNcw = totalNcw,
      postConsumption = calc.postConsumption,
      actualLimitDraft = resolvedLimitDraft,
      actualMaxLoadable = maxLoadableCargo,
      draftMode = calc.draftModeEnum,
      selectedSeason = chosenSeason,
      seasonalDrafts = effectiveSeasonalDrafts
    )

    val holdDistribution = calculateHoldDistribution(
      vessel = vessel,
      calc = calc,
      maxLoadableCargo = maxLoadableCargo
    )

    return MaxLoadSummary(
      calc = calc,
      vessel = vessel,
      resolvedLimitDraft = resolvedLimitDraft,
      effectiveSeasonalDrafts = effectiveSeasonalDrafts,
      effectiveSaltWaterDraft = effectiveDraft,
      displacementAtStdDensity = dispStd,
      tpcAtDraft = tpc,
      densityCorrection = densityCorrection,
      displacementAtLoadingPort = dispLoadingPort,
      totalDeadweight = totalDeadweight,
      totalNcw = totalNcw,
      loadableCargoBeforeConsumption = loadableBeforeConsumption,
      maxLoadableCargo = maxLoadableCargo,
      declaredDifference = declaredDiff,
      molooMoreDelta = moreDelta,
      molooMoreTotal = moreTotal,
      molooLessDelta = lessDelta,
      molooLessTotal = lessTotal,
      actualDiffVsNomination = actualDiff,
      actualPctVsNomination = actualPct,
      adjustedDiffVsNomination = adjustedDiff,
      adjustedPctVsNomination = adjustedPct,
      isWithinMoloo = withinMoloo,
      requiredCargoVolumeM3 = requiredVol,
      isDraftOutOfTableRange = outOfRange,
      exceedsLimitingPoint = exceedsLimiting,
      loadPortZoneCheck = loadPortZoneCheck,
      disportZoneCheck = disportZoneCheck,
      hasAnyZoneOverloadWarning = loadPortZoneCheck.isOverLimit || disportZoneCheck.isOverLimit,
      holdDistribution = holdDistribution,
    )
  }

  private fun evaluateZoneLimit(
    zoneLabel: String,
    rows: List<HydrostaticRow>,
    stdDensity: Double,
    waterDensity: Double,
    sagAllowance: Double,
    lightShip: Double,
    totalNcw: Double,
    postConsumption: Double,
    actualLimitDraft: Double,
    actualMaxLoadable: Double,
    draftMode: MaxLoadDraftMode,
    selectedSeason: LoadLineSeason,
    seasonalDrafts: SeasonalLoadLineDrafts
  ): ZoneLimitEvaluation {
    val cleanLabel = zoneLabel.trim()
    val parsedSeason = LoadLineSeason.fromRaw(cleanLabel)
    if (parsedSeason == null) {
      return ZoneLimitEvaluation(
        zoneLabel = cleanLabel,
        parsedSeason = null,
        zoneDraftLimitMeters = null,
        zoneMaxLoadableMt = null,
        excessDraftMeters = 0.0,
        excessCargoMt = 0.0,
        isOverLimit = false,
        hierarchyConflictOnly = false,
        needsDraftInputForZone = false
      )
    }

    val zoneDraft = seasonalDrafts.draftFor(parsedSeason)
    if (zoneDraft > 0.0) {
      val zoneEffectiveDraft = (zoneDraft - sagAllowance).coerceAtLeast(0.0)
      val (zoneDispStd, _, _) = interpolateDispAndTpc(rows, zoneEffectiveDraft)
      val zoneDensityCorr = ((waterDensity - stdDensity) * zoneDispStd) / stdDensity
      val zoneDispLoading = zoneDispStd + zoneDensityCorr
      val zoneDwt = zoneDispLoading - lightShip
      val zoneMaxLoadable = (zoneDwt - totalNcw) - postConsumption

      val excessDraft = actualLimitDraft - zoneDraft
      val excessCargo = actualMaxLoadable - zoneMaxLoadable
      val isOver = excessCargo > 0.01 || excessDraft > 0.0005

      return ZoneLimitEvaluation(
        zoneLabel = cleanLabel.ifBlank { parsedSeason.zoneMatchName },
        parsedSeason = parsedSeason,
        zoneDraftLimitMeters = zoneDraft,
        zoneMaxLoadableMt = zoneMaxLoadable,
        excessDraftMeters = excessDraft.coerceAtLeast(0.0),
        excessCargoMt = excessCargo.coerceAtLeast(0.0),
        isOverLimit = isOver,
        hierarchyConflictOnly = false,
        needsDraftInputForZone = false
      )
    }

    // Fallback check when seasonal numeric draft isn't configured yet:
    // detect strict Load Line hierarchy violations in SEASONAL mode (e.g., Tropical draft inside Winter/Summer zone).
    val strictRankConflict = draftMode == MaxLoadDraftMode.SEASONAL && isStrictlyDeeperSeason(selectedSeason, parsedSeason)
    return ZoneLimitEvaluation(
      zoneLabel = cleanLabel.ifBlank { parsedSeason.zoneMatchName },
      parsedSeason = parsedSeason,
      zoneDraftLimitMeters = null,
      zoneMaxLoadableMt = null,
      excessDraftMeters = 0.0,
      excessCargoMt = 0.0,
      isOverLimit = strictRankConflict,
      hierarchyConflictOnly = strictRankConflict,
      needsDraftInputForZone = !strictRankConflict
    )
  }

  private fun isStrictlyDeeperSeason(selected: LoadLineSeason, zoneLimit: LoadLineSeason): Boolean {
    if (selected == zoneLimit) return false
    // Same rank T vs F depends on FWA, so compare only strictly monotonic relationships.
    if (selected == LoadLineSeason.TROPICAL && zoneLimit == LoadLineSeason.FRESH) return false
    if (selected == LoadLineSeason.FRESH && zoneLimit == LoadLineSeason.TROPICAL) return false
    return selected.severityRank > zoneLimit.severityRank
  }

  fun calculateHoldDistribution(
    vessel: Vessel,
    calc: MaxLoadCalculation,
    maxLoadableCargo: Double
  ): HoldDistributionSummary {
    val holds = vessel.sortedHolds()
    val allocMode = calc.allocationModeEnum
    val targetCargoMt = when (calc.compareBasisEnum) {
      HoldCompareBasis.DECLARED -> if (calc.cargoDeclaredToLoad > 0.0) calc.cargoDeclaredToLoad else maxLoadableCargo
      HoldCompareBasis.MAX_LOADABLE -> maxLoadableCargo
      HoldCompareBasis.NOMINATION -> if (calc.chartererNomination > 0.0) calc.chartererNomination else maxLoadableCargo
    }.coerceAtLeast(0.0)

    val sf = calc.stowageFactor.coerceAtLeast(0.0)
    val defaultReqVol = targetCargoMt * sf

    if (holds.isEmpty()) {
      return HoldDistributionSummary(
        allocationMode = allocMode,
        targetCargoMt = targetCargoMt,
        totalAllocatedCargoMt = 0.0,
        allocationDifferenceMt = -targetCargoMt,
        hasHoldsConfigured = false,
        activeHoldCount = 0,
        totalActiveHoldVolumeM3 = 0.0,
        totalRequiredCargoVolumeM3 = defaultReqVol,
        overallVolumeFillPct = 0.0,
        overallVolumeMarginM3 = -defaultReqVol,
        isAllVolumeSufficient = false,
        totalPermissibleTanktopWeightMt = 0.0,
        maxTanktopUtilizationPct = 0.0,
        isAllTanktopSafe = false,
        overloadedHoldNos = emptyList(),
        overflowVolumeHoldNos = emptyList(),
        holdResults = emptyList()
      )
    }

    val excludedSet = calc.excludedHoldNos.toSet()
    val activeHolds = holds.filter { it.holdNo !in excludedSet }
    val totalActiveVol = activeHolds.sumOf { it.effectiveVolumeM3(calc.useBaleVolume).coerceAtLeast(0.0) }
    val manualTotal = if (allocMode == HoldAllocationMode.MANUAL) {
      activeHolds.sumOf { (calc.manualHoldWeights[it.holdNo] ?: 0.0).coerceAtLeast(0.0) }
    } else 0.0

    val results = holds.map { hold ->
      val included = hold.holdNo !in excludedSet
      val capVol = hold.effectiveVolumeM3(calc.useBaleVolume).coerceAtLeast(0.0)
      val allocatedMt = when {
        !included -> 0.0
        allocMode == HoldAllocationMode.MANUAL -> (calc.manualHoldWeights[hold.holdNo] ?: 0.0).coerceAtLeast(0.0)
        totalActiveVol > 1e-6 -> targetCargoMt * (capVol / totalActiveVol)
        else -> 0.0
      }
      val sharePct = when {
        !included -> 0.0
        allocMode == HoldAllocationMode.MANUAL -> when {
          targetCargoMt > 1e-6 -> (allocatedMt / targetCargoMt) * 100.0
          manualTotal > 1e-6 -> (allocatedMt / manualTotal) * 100.0
          else -> 0.0
        }
        totalActiveVol > 1e-6 -> (capVol / totalActiveVol) * 100.0
        else -> 0.0
      }

      val reqVol = allocatedMt * sf
      val fillPct = if (capVol > 1e-6) (reqVol / capVol) * 100.0 else if (reqVol > 0.0) 999.9 else 0.0
      val volMargin = capVol - reqVol
      val volSufficient = !included || reqVol <= capVol + 1e-4

      val area = hold.tanktopAreaM2.coerceAtLeast(0.0)
      val limitStrength = hold.maxTanktopStrengthMtPerM2.coerceAtLeast(0.0)
      val maxWeightByTanktop = area * limitStrength
      val appliedStrength = if (area > 1e-6) allocatedMt / area else 0.0
      val tanktopUtilPct = if (limitStrength > 1e-6 && area > 1e-6) {
        (appliedStrength / limitStrength) * 100.0
      } else if (allocatedMt > 0.0) 999.9 else 0.0
      val tanktopMargin = maxWeightByTanktop - allocatedMt
      val tanktopSafe = if (!included || allocatedMt <= 1e-6) {
        true
      } else if (area <= 1e-6 || limitStrength <= 1e-6) {
        false
      } else {
        appliedStrength <= limitStrength + 1e-4
      }

      HoldAllocationResult(
        hold = hold,
        isIncluded = included,
        holdCapacityM3 = capVol,
        volumeRatioPct = sharePct,
        allocatedCargoMt = allocatedMt,
        requiredVolumeM3 = reqVol,
        volumeFillPct = fillPct,
        volumeMarginM3 = volMargin,
        isVolumeSufficient = volSufficient,
        appliedTanktopMtPerM2 = appliedStrength,
        permissibleTanktopWeightMt = maxWeightByTanktop,
        tanktopUtilizationPct = tanktopUtilPct,
        tanktopMarginMt = tanktopMargin,
        isTanktopSafe = tanktopSafe,
      )
    }

    val activeResults = results.filter { it.isIncluded }
    val totalAllocated = activeResults.sumOf { it.allocatedCargoMt }
    val totalReqVol = if (allocMode == HoldAllocationMode.MANUAL) {
      activeResults.sumOf { it.requiredVolumeM3 }
    } else {
      defaultReqVol
    }
    val overallFill = if (totalActiveVol > 1e-6) (totalReqVol / totalActiveVol) * 100.0 else 0.0
    val totalPermissibleTanktop = activeResults.sumOf { it.permissibleTanktopWeightMt }
    val maxTanktopUtil = activeResults.maxOfOrNull { it.tanktopUtilizationPct } ?: 0.0
    val overloadedHolds = activeResults.filter { !it.isTanktopSafe }.map { it.hold.holdNo }
    val overflowHolds = activeResults.filter { !it.isVolumeSufficient }.map { it.hold.holdNo }

    return HoldDistributionSummary(
      allocationMode = allocMode,
      targetCargoMt = targetCargoMt,
      totalAllocatedCargoMt = totalAllocated,
      allocationDifferenceMt = totalAllocated - targetCargoMt,
      hasHoldsConfigured = true,
      activeHoldCount = activeResults.size,
      totalActiveHoldVolumeM3 = totalActiveVol,
      totalRequiredCargoVolumeM3 = totalReqVol,
      overallVolumeFillPct = overallFill,
      overallVolumeMarginM3 = totalActiveVol - totalReqVol,
      isAllVolumeSufficient = activeResults.isNotEmpty() && overflowHolds.isEmpty() && totalReqVol <= totalActiveVol + 1e-4,
      totalPermissibleTanktopWeightMt = totalPermissibleTanktop,
      maxTanktopUtilizationPct = maxTanktopUtil,
      isAllTanktopSafe = activeResults.isNotEmpty() && overloadedHolds.isEmpty(),
      overloadedHoldNos = overloadedHolds,
      overflowVolumeHoldNos = overflowHolds,
      holdResults = results,
    )
  }

  private fun interpolateDispAndTpc(rows: List<HydrostaticRow>, draft: Double): Triple<Double, Double, Boolean> {
    if (rows.isEmpty()) return Triple(0.0, 0.0, true)
    if (rows.size == 1) {
      val r = rows.first()
      return Triple(r.displacement, r.tpc, abs(draft - r.draft) > 1e-6)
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
    val disp = r1.displacement + (r2.displacement - r1.displacement) * t
    val tpc = r1.tpc + (r2.tpc - r1.tpc) * t
    return Triple(disp, tpc, outOfRange)
  }
}
