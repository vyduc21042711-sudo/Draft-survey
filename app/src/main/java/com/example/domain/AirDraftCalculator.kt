package com.example.domain

import com.example.model.AirDraftCalculationResult
import com.example.model.AirDraftHatchInput
import com.example.model.AirDraftHatchResult
import com.example.model.CargoHoldSpec
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.Vessel

enum class AirDraftSurveyStage {
  INITIAL,
  INTERIM,
  FINAL
}

object AirDraftCalculator {

  /**
   * Vessel LCG convention in Draft Survey:
   * LCG ref MID -F (negative = Forward of midship, positive = Aft of midship).
   * Distance from Forward Perpendicular (FP):
   *   fromFP = (LBP / 2) + LCG
   */
  fun fromFpMeters(lbp: Double, lcgMidMinusFwd: Double): Double {
    if (lbp <= 0.0) return 0.0
    return (lbp / 2.0) + lcgMidMinusFwd
  }

  /**
   * Computes waterline draft and Air Draft at each hatch cover:
   *   Trim = Aft(AP) - Fwd(FP)
   *   Draft_at_hatch = Fwd(FP) + Trim * (fromFP / LBP)
   *   AirDraft = Height_Keel_To_HatchCover - Draft_at_hatch
   */
  fun calculate(
    vesselName: String,
    lbp: Double,
    fwdDraftM: Double?,
    aftDraftM: Double?,
    hatches: List<AirDraftHatchInput>,
  ): AirDraftCalculationResult {
    val safeLbp = lbp.takeIf { it > 0.0 } ?: 0.0
    val trim = if (fwdDraftM != null && aftDraftM != null) aftDraftM - fwdDraftM else null

    val preliminary = hatches
      .sortedBy { it.holdNo }
      .map { hatch ->
        val fromFp = fromFpMeters(safeLbp, hatch.lcgMeters)
        val draftAtHatch = if (fwdDraftM != null && aftDraftM != null && safeLbp > 0.0) {
          fwdDraftM + (aftDraftM - fwdDraftM) * (fromFp / safeLbp)
        } else {
          null
        }
        val cleanHeight = hatch.keelToHatchHeightM?.takeIf { it > 0.0 && it.isFinite() }
        val airDraft = if (draftAtHatch != null && cleanHeight != null) {
          cleanHeight - draftAtHatch
        } else {
          null
        }
        AirDraftHatchResult(
          holdNo = hatch.holdNo,
          name = hatch.name,
          lcgMeters = hatch.lcgMeters,
          fromFpMeters = fromFp,
          draftAtHatchM = draftAtHatch,
          keelToHatchHeightM = cleanHeight,
          airDraftM = airDraft,
          isHighestPoint = false
        )
      }

    val highest = preliminary
      .filter { it.airDraftM != null }
      .maxByOrNull { it.airDraftM!! }

    val marked = preliminary.map { item ->
      if (highest != null && item.holdNo == highest.holdNo) {
        item.copy(isHighestPoint = true)
      } else {
        item
      }
    }

    return AirDraftCalculationResult(
      vesselName = vesselName,
      lbp = safeLbp,
      fwdDraftM = fwdDraftM,
      aftDraftM = aftDraftM,
      trimMeters = trim,
      hatches = marked,
      highestHatch = marked.firstOrNull { it.isHighestPoint }
    )
  }

  fun stageDataForSurvey(survey: DraftSurvey, stage: AirDraftSurveyStage): DraftStageData? = when (stage) {
    AirDraftSurveyStage.INITIAL -> survey.initialStage.takeIf { hasAnyDraftInput(it) }
    AirDraftSurveyStage.INTERIM -> if (survey.hasIntermediateStage) {
      survey.intermediateStage.takeIf { hasAnyDraftInput(it) }
    } else null
    AirDraftSurveyStage.FINAL -> if (survey.hasFinalStage) {
      survey.finalStage.takeIf { hasAnyDraftInput(it) }
    } else null
  }

  fun extractPerpendicularDrafts(
    vessel: Vessel,
    survey: DraftSurvey,
    stage: AirDraftSurveyStage
  ): Pair<Double, Double>? {
    val stageData = stageDataForSurvey(survey, stage) ?: return null
    val calc = DraftSurveyCalculator.calculateStage(
      vessel = vessel,
      stage = stageData,
      meanMode = survey.meanModeEnum
    )
    return calc.fwdCorrected to calc.aftCorrected
  }

  fun defaultFallbackHolds(lbp: Double): List<CargoHoldSpec> {
    val safeLbp = lbp.takeIf { it > 10.0 } ?: 160.0
    val fractions = listOf(-0.35, -0.18, 0.0, 0.18, 0.35)
    return fractions.mapIndexed { idx, frac ->
      CargoHoldSpec(
        holdNo = idx + 1,
        name = "Hatch ${idx + 1}",
        lcgMeters = (safeLbp * frac)
      )
    }
  }

  private fun hasAnyDraftInput(stage: DraftStageData): Boolean =
    stage.fwdPort > 0.0 || stage.fwdStbd > 0.0 ||
      stage.midPort > 0.0 || stage.midStbd > 0.0 ||
      stage.aftPort > 0.0 || stage.aftStbd > 0.0
}
