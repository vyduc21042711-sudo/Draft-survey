package com.example.domain

import com.example.data.local.AppLanguage
import com.example.model.DraftMarkStep
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.HydrostaticRow
import com.example.model.MeanDraftMode
import com.example.model.SurveyType
import com.example.model.Vessel
import kotlin.math.abs
import kotlin.math.atan2

enum class InsightSeverity {
  INFO,
  SUCCESS,
  WARNING
}

data class SurveyInsight(
  val title: String,
  val detail: String,
  val severity: InsightSeverity
)

data class StageCalculationResult(
  val stage: DraftStageData,
  val fwdMean: Double,
  val midMean: Double,
  val aftMean: Double,
  val listMeters: Double,
  val observedTrim: Double,
  val effectiveFwdMarkDist: Double,
  val effectiveMidMarkDist: Double,
  val effectiveAftMarkDist: Double,
  val fwdRuleStep: DraftMarkStep? = null,
  val midRuleStep: DraftMarkStep? = null,
  val aftRuleStep: DraftMarkStep? = null,
  val lbm: Double,
  val fwdCorrection: Double,
  val midCorrection: Double,
  val aftCorrection: Double,
  val fwdCorrected: Double,
  val midCorrected: Double,
  val aftCorrected: Double,
  val trueTrim: Double,
  val trimAngleDeg: Double,
  val listAngleDeg: Double,
  val quarterMean: Double,
  val simpleMean: Double,
  val selectedMeanDraft: Double,
  val hullDeflection: Double,
  val isHogging: Boolean,
  val isSagging: Boolean,
  val displacementTab: Double,
  val tpc: Double,
  val lcf: Double,
  val mtcPlus50: Double,
  val mtcMinus50: Double,
  val deltaMtc: Double,
  val isDraftOutOfRange: Boolean,
  val firstTrimCorrection: Double,
  val secondTrimCorrection: Double,
  val trimCorrectedDisplacement: Double,
  val densityCorrection: Double,
  val densityCorrectedDisplacement: Double,
  val totalDeductibles: Double,
  val netDisplacement: Double
)

data class SurveyCalculationSummary(
  val vessel: Vessel,
  val survey: DraftSurvey,
  val initialResult: StageCalculationResult,
  val intermediateResult: StageCalculationResult?,
  val intermediateCargoOnBoard: Double?,
  val intermediateCargoVsInitial: Double?,
  val finalResult: StageCalculationResult?,
  val cargoWeight: Double,
  val shipConstant: Double,
  val blDifference: Double?,
  val blDifferencePercent: Double?,
  val insights: List<SurveyInsight>
)

enum class IntermediateSurveyBasis {
  VS_INITIAL,
  ON_BOARD
}

enum class RemainingCargoAction {
  TO_LOAD,
  TO_DISCHARGE,
  ON_TARGET
}

data class IntermediateCargoBalance(
  val targetCargoToLoad: Double,
  val surveyCargoAmount: Double,
  val basis: IntermediateSurveyBasis,
  val remainingSigned: Double,
  val absoluteRemaining: Double,
  val action: RemainingCargoAction
)

object DraftSurveyCalculator {

  fun calculateStage(
    vessel: Vessel,
    stage: DraftStageData,
    meanMode: MeanDraftMode
  ): StageCalculationResult {
    val fwdMean = (stage.fwdPort + stage.fwdStbd) / 2.0
    val midMean = (stage.midPort + stage.midStbd) / 2.0
    val aftMean = (stage.aftPort + stage.aftStbd) / 2.0

    val listMeters = when {
      stage.midPort > 0.0 || stage.midStbd > 0.0 -> stage.midStbd - stage.midPort
      else -> ((stage.fwdStbd - stage.fwdPort) + (stage.aftStbd - stage.aftPort)) / 2.0
    }
    val observedTrim = aftMean - fwdMean

    val fwdRuleStep = if (stage.useCustomMarkDist) null else vessel.resolveFwdRuleStep(fwdMean)
    val midRuleStep = if (stage.useCustomMarkDist) null else vessel.resolveMidRuleStep(midMean)
    val aftRuleStep = if (stage.useCustomMarkDist || stage.aftAtRudder) null else vessel.resolveAftRuleStep(aftMean)

    val effFwdDist = if (stage.useCustomMarkDist) stage.customFwdMarkDist else (fwdRuleStep?.markDist ?: vessel.fwdMarkDist)
    val effMidDist = if (stage.useCustomMarkDist) stage.customMidMarkDist else (midRuleStep?.markDist ?: vessel.midMarkDist)
    val effAftDist = when {
      stage.aftAtRudder -> 0.0
      stage.useCustomMarkDist -> stage.customAftMarkDist
      else -> aftRuleStep?.markDist ?: vessel.aftMarkDist
    }

    val rawLbm = vessel.lbp - effFwdDist - effAftDist
    val lbm = if (rawLbm > 1.0) rawLbm else vessel.lbp.coerceAtLeast(1.0)

    // Stem, midship, and stern mark corrections to perpendiculars:
    // F: Aft of F.P. (+) | Fwd of F.P. (-) -> -(dF * Trim) / LBM
    // M: Fwd of M.P. (+) | Aft of M.P. (-) -> +(dM * Trim) / LBM
    // A: Fwd of A.P. (+) | Aft of A.P. (-) -> +(dA * Trim) / LBM
    val fwdCorrection = -(effFwdDist * observedTrim) / lbm
    val midCorrection = (effMidDist * observedTrim) / lbm
    val aftCorrection = (effAftDist * observedTrim) / lbm

    val fwdCorrected = fwdMean + fwdCorrection
    val midCorrected = midMean + midCorrection
    val aftCorrected = aftMean + aftCorrection
    val trueTrim = aftCorrected - fwdCorrected

    val quarterMean = (fwdCorrected + aftCorrected + 6.0 * midCorrected) / 8.0
    val simpleMean = (fwdCorrected + aftCorrected + 2.0 * midCorrected) / 4.0
    val selectedMeanDraft = when (meanMode) {
      MeanDraftMode.QUARTER_MEAN -> quarterMean
      MeanDraftMode.SIMPLE_MEAN -> simpleMean
    }

    val endsMean = (fwdCorrected + aftCorrected) / 2.0
    val hullDeflection = midCorrected - endsMean // + is Sagging, - is Hogging
    val isSagging = hullDeflection > 0.005
    val isHogging = hullDeflection < -0.005

    val sortedTable = vessel.sortedRows()
    val interp = interpolateHydrostatics(sortedTable, selectedMeanDraft)
    val mtcPlus50 = interpolateField(sortedTable, selectedMeanDraft + 0.5) { it.mtc }
    val mtcMinus50 = interpolateField(sortedTable, selectedMeanDraft - 0.5) { it.mtc }
    val deltaMtc = mtcPlus50 - mtcMinus50

    val safeLbp = vessel.lbp.coerceAtLeast(1.0)
    val trimAngleDeg = Math.toDegrees(atan2(trueTrim, safeLbp))
    val listAngleDeg = Math.toDegrees(atan2(listMeters, vessel.effectiveBreadth))
    // First Trim Correction: (Trim * TPC * 100 * LCF) / LBP
    val firstTrimCorrection = (trueTrim * interp.tpc * 100.0 * interp.lcf) / safeLbp
    // Second Trim Correction (Nemoto): (50 * Trim^2 * dMTC) / LBP
    val secondTrimCorrection = (50.0 * trueTrim * trueTrim * deltaMtc) / safeLbp

    val trimCorrectedDisplacement = interp.displacement + firstTrimCorrection + secondTrimCorrection

    val stdDensity = if (vessel.stdDensity > 0.5) vessel.stdDensity else 1.025
    val densityCorrectedDisplacement = trimCorrectedDisplacement * (stage.waterDensity / stdDensity)
    val densityCorrection = densityCorrectedDisplacement - trimCorrectedDisplacement

    val totalDeductibles = stage.ballastWater + stage.fuelOil + stage.dieselOil + stage.freshWater + stage.others
    val netDisplacement = densityCorrectedDisplacement - totalDeductibles

    return StageCalculationResult(
      stage = stage,
      fwdMean = fwdMean,
      midMean = midMean,
      aftMean = aftMean,
      listMeters = listMeters,
      observedTrim = observedTrim,
      effectiveFwdMarkDist = effFwdDist,
      effectiveMidMarkDist = effMidDist,
      effectiveAftMarkDist = effAftDist,
      fwdRuleStep = fwdRuleStep,
      midRuleStep = midRuleStep,
      aftRuleStep = aftRuleStep,
      lbm = lbm,
      fwdCorrection = fwdCorrection,
      midCorrection = midCorrection,
      aftCorrection = aftCorrection,
      fwdCorrected = fwdCorrected,
      midCorrected = midCorrected,
      aftCorrected = aftCorrected,
      trueTrim = trueTrim,
      trimAngleDeg = trimAngleDeg,
      listAngleDeg = listAngleDeg,
      quarterMean = quarterMean,
      simpleMean = simpleMean,
      selectedMeanDraft = selectedMeanDraft,
      hullDeflection = hullDeflection,
      isHogging = isHogging,
      isSagging = isSagging,
      displacementTab = interp.displacement,
      tpc = interp.tpc,
      lcf = interp.lcf,
      mtcPlus50 = mtcPlus50,
      mtcMinus50 = mtcMinus50,
      deltaMtc = deltaMtc,
      isDraftOutOfRange = interp.outOfRange,
      firstTrimCorrection = firstTrimCorrection,
      secondTrimCorrection = secondTrimCorrection,
      trimCorrectedDisplacement = trimCorrectedDisplacement,
      densityCorrection = densityCorrection,
      densityCorrectedDisplacement = densityCorrectedDisplacement,
      totalDeductibles = totalDeductibles,
      netDisplacement = netDisplacement
    )
  }

  fun calculateSurvey(
    vessel: Vessel,
    survey: DraftSurvey,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ): SurveyCalculationSummary {
    val meanMode = survey.meanModeEnum
    val initialResult = calculateStage(vessel, survey.initialStage, meanMode)
    val intermediateResult = if (survey.hasIntermediateStage) {
      calculateStage(vessel, survey.intermediateStage, meanMode)
    } else {
      null
    }
    val finalResult = if (survey.hasFinalStage) {
      calculateStage(vessel, survey.finalStage, meanMode)
    } else {
      null
    }

    // Standard Initial / Final calculation (never polluted by Intermediate manual constant)
    val shipConstant = when (survey.surveyTypeEnum) {
      SurveyType.LOADING -> initialResult.netDisplacement - vessel.lightShip
      SurveyType.DISCHARGING -> (finalResult?.netDisplacement ?: initialResult.netDisplacement) - vessel.lightShip
    }

    val cargoWeight = if (finalResult != null) {
      when (survey.surveyTypeEnum) {
        SurveyType.LOADING -> finalResult.netDisplacement - initialResult.netDisplacement
        SurveyType.DISCHARGING -> initialResult.netDisplacement - finalResult.netDisplacement
      }
    } else {
      0.0
    }

    // Intermediate stage calculation: uses manual Constant (not derived from Initial)
    val intermediateCargoOnBoard = intermediateResult?.let { inter ->
      inter.netDisplacement - vessel.lightShip - survey.manualConstant
    }
    val intermediateCargoVsInitial = intermediateResult?.let { inter ->
      when (survey.surveyTypeEnum) {
        SurveyType.LOADING -> inter.netDisplacement - initialResult.netDisplacement
        SurveyType.DISCHARGING -> initialResult.netDisplacement - inter.netDisplacement
      }
    }

    val blDiff = if (survey.blQuantity > 0.0 && finalResult != null) {
      cargoWeight - survey.blQuantity
    } else {
      null
    }
    val blDiffPct = if (blDiff != null && survey.blQuantity > 0.0) {
      (blDiff / survey.blQuantity) * 100.0
    } else {
      null
    }

    val insights = buildAutomatedInsights(
      vessel = vessel,
      survey = survey,
      initial = initialResult,
      finalStage = finalResult,
      cargoWeight = cargoWeight,
      shipConstant = shipConstant,
      blDiff = blDiff,
      blDiffPct = blDiffPct,
      language = language
    )

    return SurveyCalculationSummary(
      vessel = vessel,
      survey = survey,
      initialResult = initialResult,
      intermediateResult = intermediateResult,
      intermediateCargoOnBoard = intermediateCargoOnBoard,
      intermediateCargoVsInitial = intermediateCargoVsInitial,
      finalResult = finalResult,
      cargoWeight = cargoWeight,
      shipConstant = shipConstant,
      blDifference = blDiff,
      blDifferencePercent = blDiffPct,
      insights = insights
    )
  }

  fun calculateIntermediateBalance(
    cargoToLoad: Double,
    surveyType: SurveyType,
    basis: IntermediateSurveyBasis,
    cargoOnBoard: Double,
    cargoVsInitial: Double?
  ): IntermediateCargoBalance {
    val safeTarget = cargoToLoad.coerceAtLeast(0.0)
    val effectiveBasis = if (basis == IntermediateSurveyBasis.VS_INITIAL && cargoVsInitial == null) {
      IntermediateSurveyBasis.ON_BOARD
    } else {
      basis
    }
    val surveyAmount = when (effectiveBasis) {
      IntermediateSurveyBasis.VS_INITIAL -> cargoVsInitial ?: cargoOnBoard
      IntermediateSurveyBasis.ON_BOARD -> cargoOnBoard
    }

    val diff = safeTarget - surveyAmount
    val eps = 0.005
    val action = when {
      surveyType == SurveyType.DISCHARGING && effectiveBasis == IntermediateSurveyBasis.VS_INITIAL -> {
        when {
          diff > eps -> RemainingCargoAction.TO_DISCHARGE
          diff < -eps -> RemainingCargoAction.TO_LOAD
          else -> RemainingCargoAction.ON_TARGET
        }
      }
      else -> {
        when {
          diff > eps -> RemainingCargoAction.TO_LOAD
          diff < -eps -> RemainingCargoAction.TO_DISCHARGE
          else -> RemainingCargoAction.ON_TARGET
        }
      }
    }

    return IntermediateCargoBalance(
      targetCargoToLoad = safeTarget,
      surveyCargoAmount = surveyAmount,
      basis = effectiveBasis,
      remainingSigned = diff,
      absoluteRemaining = kotlin.math.abs(diff),
      action = action
    )
  }

  private fun buildAutomatedInsights(
    vessel: Vessel,
    survey: DraftSurvey,
    initial: StageCalculationResult,
    finalStage: StageCalculationResult?,
    cargoWeight: Double,
    shipConstant: Double,
    blDiff: Double?,
    blDiffPct: Double?,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ): List<SurveyInsight> {
    val isEn = language == AppLanguage.ENGLISH
    val list = mutableListOf<SurveyInsight>()

    if (vessel.hydrostaticRows.size < 2) {
      list += SurveyInsight(
        title = if (isEn) "Incomplete Hydrostatic Table" else "Bảng thủy tĩnh chưa đầy đủ",
        detail = if (isEn) {
          "${vessel.name} currently has fewer than 2 draft entries. Add hydrostatic data for accurate interpolation."
        } else {
          "Tàu ${vessel.name} hiện có ít hơn 2 mốc mớn nước. Hãy bổ sung bảng thủy tĩnh để nội suy chính xác."
        },
        severity = InsightSeverity.WARNING
      )
    } else if (initial.isDraftOutOfRange || finalStage?.isDraftOutOfRange == true) {
      list += SurveyInsight(
        title = if (isEn) "Draft Out of Hydrostatic Range" else "Mớn nước vượt khoảng bảng thủy tĩnh",
        detail = if (isEn) {
          "Mean draft or ±0.50m bracket lies outside table bounds; linear extrapolation is active."
        } else {
          "Mớn nước trung bình hoặc mốc ±0.50m nằm ngoài giới hạn bảng, hệ thống đang ngoại suy tuyến tính."
        },
        severity = InsightSeverity.WARNING
      )
    }

    val stageToCheck = finalStage ?: initial
    val stageLabel = if (finalStage != null) "Final" else "Initial"

    if (abs(stageToCheck.trueTrim) > 2.5) {
      list += SurveyInsight(
        title = if (isEn) "Significant Trim at $stageLabel Stage" else "Độ chúi lớn tại giai đoạn $stageLabel",
        detail = if (isEn) {
          "True Trim = ${"%.3f".format(stageToCheck.trueTrim)} m. Nemoto 1st & 2nd trim corrections (${"%.1f".format(stageToCheck.firstTrimCorrection + stageToCheck.secondTrimCorrection)} MT) are significant."
        } else {
          "True Trim = ${"%.3f".format(stageToCheck.trueTrim)} m. Hiệu chỉnh Nemoto 2 cấp (${"%.1f".format(stageToCheck.firstTrimCorrection + stageToCheck.secondTrimCorrection)} MT) đóng vai trò quan trọng."
        },
        severity = InsightSeverity.INFO
      )
    }

    if (abs(stageToCheck.hullDeflection) >= 0.03) {
      val deflectionCm = abs(stageToCheck.hullDeflection) * 100.0
      val modeText = if (stageToCheck.isSagging) {
        if (isEn) "Sagging" else "Võng xuống (Sagging)"
      } else {
        if (isEn) "Hogging" else "Vồng lên (Hogging)"
      }
      list += SurveyInsight(
        title = if (isEn) "Hull Deflection Detected: $modeText" else "Phát hiện biến dạng thân tàu: $modeText",
        detail = if (isEn) {
          "Deflection = ${"%.1f".format(deflectionCm)} cm. Quarter Mean formula compensates for hull deflection."
        } else {
          "Độ võng thân tàu = ${"%.1f".format(deflectionCm)} cm. Công thức Quarter Mean giúp bù trừ sai số độ võng."
        },
        severity = InsightSeverity.INFO
      )
    }

    if (abs(stageToCheck.listMeters) >= 0.08) {
      val side = if (stageToCheck.listMeters > 0) {
        if (isEn) "Starboard" else "Phải (Stbd)"
      } else {
        if (isEn) "Port" else "Trái (Port)"
      }
      list += SurveyInsight(
        title = if (isEn) "Vessel Listing ($side)" else "Tàu bị nghiêng ngang ($side)",
        detail = if (isEn) {
          "Port/Starboard draft difference is ${"%.3f".format(abs(stageToCheck.listMeters))} m."
        } else {
          "Chênh lệch mớn giữa hai mạn đạt ${"%.3f".format(abs(stageToCheck.listMeters))} m."
        },
        severity = InsightSeverity.WARNING
      )
    }

    if (abs(shipConstant) > 500.0 || shipConstant < -50.0) {
      list += SurveyInsight(
        title = if (isEn) "Abnormal Ship's Constant" else "Hằng số tàu (Constant) bất thường",
        detail = if (isEn) {
          "Constant = ${"%.1f".format(shipConstant)} MT. Verify ballast, unpumpables, or Lightship (${"%.1f".format(vessel.lightShip)} MT)."
        } else {
          "Constant = ${"%.1f".format(shipConstant)} MT. Cần kiểm tra lại lượng nước dằn, cặn két hoặc Lightship (${"%.1f".format(vessel.lightShip)} MT)."
        },
        severity = InsightSeverity.WARNING
      )
    } else {
      list += SurveyInsight(
        title = if (isEn) "Ship's Constant Normal" else "Hằng số tàu ổn định",
        detail = if (isEn) {
          "Ship's Constant = ${"%.2f".format(shipConstant)} MT is within normal operational range."
        } else {
          "Ship's Constant = ${"%.2f".format(shipConstant)} MT nằm trong dải thông thường."
        },
        severity = InsightSeverity.SUCCESS
      )
    }

    if (blDiff != null && blDiffPct != null) {
      val absPct = abs(blDiffPct)
      if (absPct <= 0.5) {
        list += SurveyInsight(
          title = if (isEn) "B/L Difference Within Trade Tolerance" else "Sai số so với B/L đạt chuẩn thương mại",
          detail = if (isEn) {
            "Variance ${if (blDiff >= 0) "+" else ""}${"%.2f".format(blDiff)} MT (${"%.3f".format(blDiffPct)}%), within ±0.50%."
          } else {
            "Chênh lệch ${if (blDiff >= 0) "+" else ""}${"%.2f".format(blDiff)} MT (${"%.3f".format(blDiffPct)}%), nằm trong ngưỡng ±0.50%."
          },
          severity = InsightSeverity.SUCCESS
        )
      } else {
        list += SurveyInsight(
          title = if (isEn) "B/L Variance Exceeds ±0.50%" else "Sai số so với B/L vượt ±0.50%",
          detail = if (isEn) {
            "Variance ${if (blDiff >= 0) "+" else ""}${"%.2f".format(blDiff)} MT (${"%.3f".format(blDiffPct)}%) vs B/L ${"%.2f".format(survey.blQuantity)} MT. Re-check readings."
          } else {
            "Chênh lệch ${if (blDiff >= 0) "+" else ""}${"%.2f".format(blDiff)} MT (${"%.3f".format(blDiffPct)}%) so với B/L ${"%.2f".format(survey.blQuantity)} MT. Đề nghị rà soát lại số đọc."
          },
          severity = InsightSeverity.WARNING
        )
      }
    }

    if (finalStage != null) {
      list += SurveyInsight(
        title = if (isEn) "Determined Cargo Weight" else "Kết luận khối lượng hàng hóa",
        detail = if (isEn) {
          "Total ${if (survey.surveyTypeEnum == SurveyType.LOADING) "loaded" else "discharged"} cargo is ${"%.2f".format(cargoWeight)} MT."
        } else {
          "Tổng lượng hàng ${if (survey.surveyTypeEnum == SurveyType.LOADING) "xếp lên tàu" else "dỡ khỏi tàu"} xác định đạt ${"%.2f".format(cargoWeight)} MT."
        },
        severity = InsightSeverity.SUCCESS
      )
    }

    return list
  }

  data class HydrostaticLookupResult(
    val displacement: Double,
    val tpc: Double,
    val mtc: Double,
    val lcf: Double,
    val outOfRange: Boolean
  )

  fun lookupHydrostatics(rows: List<HydrostaticRow>, draft: Double): HydrostaticLookupResult {
    val sorted = rows.sortedBy { it.draft }
    val base = interpolateHydrostatics(sorted, draft)
    val mtcVal = interpolateField(sorted, draft) { it.mtc }
    return HydrostaticLookupResult(
      displacement = base.displacement,
      tpc = base.tpc,
      mtc = mtcVal,
      lcf = base.lcf,
      outOfRange = base.outOfRange
    )
  }

  private data class InterpHydrostatic(
    val displacement: Double,
    val tpc: Double,
    val lcf: Double,
    val outOfRange: Boolean
  )

  private fun interpolateHydrostatics(rows: List<HydrostaticRow>, draft: Double): InterpHydrostatic {
    if (rows.isEmpty()) return InterpHydrostatic(0.0, 0.0, 0.0, true)
    if (rows.size == 1) {
      val r = rows.first()
      return InterpHydrostatic(r.displacement, r.tpc, r.lcf, draft != r.draft)
    }
    val outOfRange = draft < rows.first().draft || draft > rows.last().draft
    val (r1, r2) = findBracket(rows, draft)
    val span = (r2.draft - r1.draft)
    val t = if (abs(span) < 1e-9) 0.0 else (draft - r1.draft) / span
    return InterpHydrostatic(
      displacement = lerp(r1.displacement, r2.displacement, t),
      tpc = lerp(r1.tpc, r2.tpc, t),
      lcf = lerp(r1.lcf, r2.lcf, t),
      outOfRange = outOfRange
    )
  }

  private fun interpolateField(
    rows: List<HydrostaticRow>,
    draft: Double,
    selector: (HydrostaticRow) -> Double
  ): Double {
    if (rows.isEmpty()) return 0.0
    if (rows.size == 1) return selector(rows.first())
    val (r1, r2) = findBracket(rows, draft)
    val span = r2.draft - r1.draft
    val t = if (abs(span) < 1e-9) 0.0 else (draft - r1.draft) / span
    return lerp(selector(r1), selector(r2), t)
  }

  private fun findBracket(rows: List<HydrostaticRow>, draft: Double): Pair<HydrostaticRow, HydrostaticRow> {
    if (draft <= rows.first().draft) return rows[0] to rows[1]
    if (draft >= rows.last().draft) return rows[rows.lastIndex - 1] to rows[rows.lastIndex]
    for (i in 0 until rows.lastIndex) {
      if (draft >= rows[i].draft && draft <= rows[i + 1].draft) {
        return rows[i] to rows[i + 1]
      }
    }
    return rows[rows.lastIndex - 1] to rows[rows.lastIndex]
  }

  private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t
}
