package com.example.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.tan

enum class ListSide {
  PORT,
  STARBOARD,
  EVEN
}

enum class KnownSideMode {
  PORT,
  STARBOARD
}

enum class OppositeDraftListUnit {
  DEGREES,
  CENTIMETERS,
  METERS
}

data class ListAngleResult(
  val portMidDraft: Double,
  val stbdMidDraft: Double,
  val breadth: Double,
  val signedDiffMeters: Double,
  val absDiffMeters: Double,
  val absDiffCm: Double,
  val degrees: Double,
  val listSide: ListSide
)

data class ListHeightResult(
  val heelDegrees: Double,
  val breadth: Double,
  val listSide: ListSide,
  val absDiffMeters: Double,
  val absDiffCm: Double,
  val halfBreadthDeltaMeters: Double,
  val halfBreadthDeltaCm: Double
)

data class StationOppositeDraftResult(
  val breadthMeters: Double,
  val absDiffMeters: Double,
  val absDiffCm: Double,
  val knownSide: KnownSideMode,
  val hasKnownDraft: Boolean,
  val portDraft: Double,
  val stbdDraft: Double,
  val meanDraft: Double,
  val hasNegativeCalculatedDraft: Boolean
)

data class SixDraftsFromListResult(
  val fwd: StationOppositeDraftResult,
  val mid: StationOppositeDraftResult,
  val aft: StationOppositeDraftResult,
  val drafts: SixDraftsInput,
  val listDegrees: Double,
  val listSide: ListSide,
  val quarterMean: Double?,
  val simpleMean: Double?,
  val observedTrim: Double?,
  val hasNegativeCalculatedDraft: Boolean
)

object CheckListDraftCalculator {

  private const val EPS = 1e-6

  /**
   * Calculates vessel list angle (degrees) from Port & Starboard midship drafts and moulded breadth.
   * Positive signedDiff = Stbd - Port -> Starboard list.
   */
  fun calculateListAngle(
    portMidDraft: Double,
    stbdMidDraft: Double,
    breadth: Double
  ): ListAngleResult {
    val safeBreadth = breadth.coerceAtLeast(0.0)
    val signedDiff = stbdMidDraft - portMidDraft
    val absDiffMeters = abs(signedDiff)
    val absDiffCm = absDiffMeters * 100.0
    val degrees = if (safeBreadth > EPS) {
      Math.toDegrees(atan2(absDiffMeters, safeBreadth))
    } else {
      0.0
    }
    val listSide = when {
      signedDiff > EPS -> ListSide.STARBOARD
      signedDiff < -EPS -> ListSide.PORT
      else -> ListSide.EVEN
    }
    return ListAngleResult(
      portMidDraft = portMidDraft,
      stbdMidDraft = stbdMidDraft,
      breadth = safeBreadth,
      signedDiffMeters = signedDiff,
      absDiffMeters = absDiffMeters,
      absDiffCm = absDiffCm,
      degrees = degrees,
      listSide = listSide
    )
  }

  /**
   * Calculates total side-to-side draft difference (m and cm) from list angle (degrees) and breadth (m).
   * Formula: deltaD = B * tan(theta)
   */
  fun calculateListHeight(
    heelDegrees: Double,
    breadth: Double,
    listSide: ListSide
  ): ListHeightResult {
    val safeBreadth = breadth.coerceAtLeast(0.0)
    val safeDeg = abs(heelDegrees).coerceIn(0.0, 45.0)
    val absDiffMeters = if (safeBreadth > EPS && safeDeg > EPS) {
      safeBreadth * tan(Math.toRadians(safeDeg))
    } else {
      0.0
    }
    val absDiffCm = absDiffMeters * 100.0
    val effectiveSide = if (absDiffMeters <= EPS) ListSide.EVEN else listSide
    return ListHeightResult(
      heelDegrees = safeDeg,
      breadth = safeBreadth,
      listSide = effectiveSide,
      absDiffMeters = absDiffMeters,
      absDiffCm = absDiffCm,
      halfBreadthDeltaMeters = absDiffMeters / 2.0,
      halfBreadthDeltaCm = absDiffCm / 2.0
    )
  }

  /**
   * Generates opposite-side drafts individually for Forward, Midships, and Aft stations,
   * accounting for different transverse mark-to-mark breadths (B_fwd, B_mid, B_aft) under a uniform listing angle.
   *
   * When [listValueUnit] is CENTIMETERS or METERS, it represents the midship difference deltaD_mid at [midBreadth],
   * from which theta = atan(deltaD_mid / midBreadth) is derived and applied to Fwd/Mid/Aft breadths.
   */
  fun calculateSixDraftsFromList(
    fwdBreadth: Double,
    midBreadth: Double,
    aftBreadth: Double,
    listValue: Double,
    listValueUnit: OppositeDraftListUnit,
    listSide: ListSide,
    fwdKnownDraft: Double?,
    fwdKnownSide: KnownSideMode,
    midKnownDraft: Double?,
    midKnownSide: KnownSideMode,
    aftKnownDraft: Double?,
    aftKnownSide: KnownSideMode
  ): SixDraftsFromListResult {
    val safeFwdB = fwdBreadth.coerceAtLeast(0.0)
    val safeMidB = midBreadth.coerceAtLeast(0.0)
    val safeAftB = aftBreadth.coerceAtLeast(0.0)
    val absInput = abs(listValue)

    val listDegrees = when (listValueUnit) {
      OppositeDraftListUnit.DEGREES -> absInput.coerceIn(0.0, 45.0)
      OppositeDraftListUnit.CENTIMETERS -> {
        val midDiffM = absInput / 100.0
        if (safeMidB > EPS) Math.toDegrees(atan2(midDiffM, safeMidB)) else 0.0
      }
      OppositeDraftListUnit.METERS -> {
        if (safeMidB > EPS) Math.toDegrees(atan2(absInput, safeMidB)) else 0.0
      }
    }

    val tanTheta = tan(Math.toRadians(listDegrees))
    val hasEffectiveList = tanTheta > EPS && listSide != ListSide.EVEN
    val effectiveSide = if (!hasEffectiveList) ListSide.EVEN else listSide

    fun solveStation(
      stationBreadth: Double,
      knownDraft: Double?,
      knownSide: KnownSideMode
    ): StationOppositeDraftResult {
      val diffM = if (hasEffectiveList && stationBreadth > EPS) stationBreadth * tanTheta else 0.0
      val diffCm = diffM * 100.0
      val signedStbdMinusPort = when (effectiveSide) {
        ListSide.STARBOARD -> diffM
        ListSide.PORT -> -diffM
        ListSide.EVEN -> 0.0
      }

      if (knownDraft == null) {
        return StationOppositeDraftResult(
          breadthMeters = stationBreadth,
          absDiffMeters = diffM,
          absDiffCm = diffCm,
          knownSide = knownSide,
          hasKnownDraft = false,
          portDraft = 0.0,
          stbdDraft = 0.0,
          meanDraft = 0.0,
          hasNegativeCalculatedDraft = false
        )
      }

      val safeKnown = knownDraft.coerceAtLeast(0.0)
      val (portVal, stbdVal, isNeg) = when (knownSide) {
        KnownSideMode.PORT -> {
          val rawStbd = safeKnown + signedStbdMinusPort
          Triple(safeKnown, rawStbd.coerceAtLeast(0.0), rawStbd < -EPS)
        }
        KnownSideMode.STARBOARD -> {
          val rawPort = safeKnown - signedStbdMinusPort
          Triple(rawPort.coerceAtLeast(0.0), safeKnown, rawPort < -EPS)
        }
      }

      return StationOppositeDraftResult(
        breadthMeters = stationBreadth,
        absDiffMeters = diffM,
        absDiffCm = diffCm,
        knownSide = knownSide,
        hasKnownDraft = true,
        portDraft = portVal,
        stbdDraft = stbdVal,
        meanDraft = (portVal + stbdVal) / 2.0,
        hasNegativeCalculatedDraft = isNeg
      )
    }

    val fwdRes = solveStation(safeFwdB, fwdKnownDraft, fwdKnownSide)
    val midRes = solveStation(safeMidB, midKnownDraft, midKnownSide)
    val aftRes = solveStation(safeAftB, aftKnownDraft, aftKnownSide)

    val drafts = SixDraftsInput(
      fwdPort = fwdRes.portDraft,
      fwdStbd = fwdRes.stbdDraft,
      midPort = midRes.portDraft,
      midStbd = midRes.stbdDraft,
      aftPort = aftRes.portDraft,
      aftStbd = aftRes.stbdDraft
    )

    val allThreePresent = fwdRes.hasKnownDraft && midRes.hasKnownDraft && aftRes.hasKnownDraft
    val quarterMean = if (allThreePresent) drafts.quarterMean else null
    val simpleMean = if (allThreePresent) drafts.simpleMean else null
    val observedTrim = if (fwdRes.hasKnownDraft && aftRes.hasKnownDraft) {
      aftRes.meanDraft - fwdRes.meanDraft
    } else null

    return SixDraftsFromListResult(
      fwd = fwdRes,
      mid = midRes,
      aft = aftRes,
      drafts = drafts,
      listDegrees = listDegrees,
      listSide = effectiveSide,
      quarterMean = quarterMean,
      simpleMean = simpleMean,
      observedTrim = observedTrim,
      hasNegativeCalculatedDraft =
        fwdRes.hasNegativeCalculatedDraft || midRes.hasNegativeCalculatedDraft || aftRes.hasNegativeCalculatedDraft
    )
  }

  /**
   * Convenience overload using uniform breadth across Fwd, Mid, and Aft.
   */
  fun calculateSixDraftsFromList(
    breadth: Double,
    listValue: Double,
    listValueUnit: OppositeDraftListUnit,
    listSide: ListSide,
    fwdKnownDraft: Double,
    fwdKnownSide: KnownSideMode,
    midKnownDraft: Double,
    midKnownSide: KnownSideMode,
    aftKnownDraft: Double,
    aftKnownSide: KnownSideMode
  ): SixDraftsFromListResult = calculateSixDraftsFromList(
    fwdBreadth = breadth,
    midBreadth = breadth,
    aftBreadth = breadth,
    listValue = listValue,
    listValueUnit = listValueUnit,
    listSide = listSide,
    fwdKnownDraft = fwdKnownDraft,
    fwdKnownSide = fwdKnownSide,
    midKnownDraft = midKnownDraft,
    midKnownSide = midKnownSide,
    aftKnownDraft = aftKnownDraft,
    aftKnownSide = aftKnownSide
  )
}
