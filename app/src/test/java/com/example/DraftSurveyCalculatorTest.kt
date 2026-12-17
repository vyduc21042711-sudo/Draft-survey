package com.example

import com.example.data.local.AppLanguage
import com.example.domain.DraftSurveyCalculator
import com.example.domain.IntermediateSurveyBasis
import com.example.domain.RemainingCargoAction
import com.example.model.DraftMarkRules
import com.example.model.DraftMarkStep
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.MeanDraftMode
import com.example.model.SampleVesselPresets
import com.example.model.SurveyType
import com.example.model.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftSurveyCalculatorTest {

  private val supramaxVessel = Vessel(
    id = "v1",
    name = "MV PACIFIC HORIZON",
    lbp = 182.5,
    lightShip = 8450.0,
    dwt = 56800.0,
    stdDensity = 1.025,
    fwdMarkDist = 1.80,
    midMarkDist = 0.0,
    aftMarkDist = 2.40,
    hydrostaticRows = SampleVesselPresets.supramaxHydrostaticRows()
  )

  @Test
  fun testStageCalculation_appliesMarkCorrectionsTrimAndDensity() {
    val stage = DraftStageData(
      fwdPort = 6.00,
      fwdStbd = 6.00,
      midPort = 6.50,
      midStbd = 6.50,
      aftPort = 7.00,
      aftStbd = 7.00,
      waterDensity = 1.015,
      ballastWater = 1000.0,
      fuelOil = 300.0,
      dieselOil = 50.0,
      freshWater = 150.0,
      others = 20.0
    )

    val result = DraftSurveyCalculator.calculateStage(
      vessel = supramaxVessel,
      stage = stage,
      meanMode = MeanDraftMode.QUARTER_MEAN
    )

    // LBM = 182.5 - 1.8 - 2.4 = 178.3
    assertEquals(178.3, result.lbm, 1e-4)
    // Observed Trim = 7.00 - 6.00 = +1.00 m
    assertEquals(1.00, result.observedTrim, 1e-4)
    // Fwd corrected < 6.00 because mark is aft of FP while trimmed by stern
    assertTrue(result.fwdCorrected < 6.00)
    // Aft corrected > 7.00 because mark is fwd of AP while trimmed by stern
    assertTrue(result.aftCorrected > 7.00)
    // Net displacement = densityCorrected - totalDeductibles
    assertEquals(1520.0, result.totalDeductibles, 1e-4)
    assertEquals(result.densityCorrectedDisplacement - 1520.0, result.netDisplacement, 1e-4)
  }

  @Test
  fun testStationMeanDrafts_computePortStarboardAverages() {
    val stage = DraftStageData(
      fwdPort = 8.10,
      fwdStbd = 8.30,
      midPort = 8.60,
      midStbd = 8.70,
      aftPort = 9.05,
      aftStbd = 9.25,
      waterDensity = 1.025
    )

    val result = DraftSurveyCalculator.calculateStage(
      vessel = supramaxVessel,
      stage = stage,
      meanMode = MeanDraftMode.QUARTER_MEAN
    )

    assertEquals(8.20, result.fwdMean, 1e-4)
    assertEquals(8.65, result.midMean, 1e-4)
    assertEquals(9.15, result.aftMean, 1e-4)
  }

  @Test
  fun testLoadingSurvey_computesCargoAndConstantAndBilingualInsights() {
    val initial = DraftStageData(
      fwdPort = 3.10, fwdStbd = 3.12,
      midPort = 3.60, midStbd = 3.60,
      aftPort = 4.15, aftStbd = 4.15,
      waterDensity = 1.025,
      ballastWater = 14000.0,
      fuelOil = 400.0,
      dieselOil = 60.0,
      freshWater = 180.0,
      others = 20.0
    )
    val finalStage = DraftStageData(
      fwdPort = 10.60, fwdStbd = 10.62,
      midPort = 10.95, midStbd = 10.95,
      aftPort = 11.20, aftStbd = 11.22,
      waterDensity = 1.025,
      ballastWater = 400.0,
      fuelOil = 390.0,
      dieselOil = 58.0,
      freshWater = 160.0,
      others = 20.0
    )
    val survey = DraftSurvey(
      id = "s1",
      vesselId = "v1",
      vesselName = supramaxVessel.name,
      surveyType = SurveyType.LOADING.code,
      meanMode = MeanDraftMode.QUARTER_MEAN.code,
      blQuantity = 50000.0,
      initialStage = initial,
      finalStage = finalStage,
      hasFinalStage = true
    )

    val summaryVi = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey, AppLanguage.VIETNAMESE)
    val summaryEn = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey, AppLanguage.ENGLISH)

    assertTrue(summaryVi.cargoWeight > 40000.0)
    assertEquals(
      summaryVi.finalResult!!.netDisplacement - summaryVi.initialResult.netDisplacement,
      summaryVi.cargoWeight,
      1e-4
    )
    assertEquals(
      summaryVi.initialResult.netDisplacement - supramaxVessel.lightShip,
      summaryVi.shipConstant,
      1e-4
    )
    assertTrue(summaryVi.insights.isNotEmpty())
    assertTrue(summaryEn.insights.isNotEmpty())
    assertNotEquals(summaryVi.insights.first().title, summaryEn.insights.first().title)
  }

  @Test
  fun testIntegratedIntermediateStage_usesManualConstantWithoutPollutingInitialOrFinal() {
    val initial = DraftStageData(
      fwdPort = 3.10, fwdStbd = 3.10,
      midPort = 3.60, midStbd = 3.60,
      aftPort = 4.15, aftStbd = 4.15,
      waterDensity = 1.025,
      ballastWater = 14000.0,
      fuelOil = 400.0
    )
    val interStage = DraftStageData(
      fwdPort = 7.50, fwdStbd = 7.50,
      midPort = 7.90, midStbd = 7.90,
      aftPort = 8.30, aftStbd = 8.30,
      waterDensity = 1.025,
      ballastWater = 1200.0,
      fuelOil = 300.0,
      dieselOil = 50.0,
      freshWater = 150.0,
      others = 0.0
    )
    val finalStage = DraftStageData(
      fwdPort = 10.60, fwdStbd = 10.60,
      midPort = 10.95, midStbd = 10.95,
      aftPort = 11.20, aftStbd = 11.20,
      waterDensity = 1.025,
      ballastWater = 400.0,
      fuelOil = 390.0
    )
    val manualConst = 240.0
    val survey = DraftSurvey(
      id = "int_integrated",
      vesselId = "v1",
      vesselName = supramaxVessel.name,
      surveyType = SurveyType.LOADING.code,
      manualConstant = manualConst,
      blQuantity = 49000.0,
      initialStage = initial,
      intermediateStage = interStage,
      hasIntermediateStage = true,
      finalStage = finalStage,
      hasFinalStage = true
    )

    val summary = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey)

    // Initial/Final constant and cargo remain independent of manualConstant & intermediate
    assertEquals(summary.initialResult.netDisplacement - supramaxVessel.lightShip, summary.shipConstant, 1e-4)
    assertEquals(summary.finalResult!!.netDisplacement - summary.initialResult.netDisplacement, summary.cargoWeight, 1e-4)

    // Intermediate Cargo on Board uses manualConstant (NOT Initial constant)
    val expectedInterCargo = summary.intermediateResult!!.netDisplacement - supramaxVessel.lightShip - manualConst
    assertEquals(expectedInterCargo, summary.intermediateCargoOnBoard!!, 1e-4)

    // ReportExporter must strictly include Initial and Final only (no Intermediate)
    val exportedText = com.example.ui.reports.ReportExporter.buildPlainTextReport(summary, AppLanguage.ENGLISH)
    assertTrue(exportedText.contains("[INITIAL]"))
    assertTrue(exportedText.contains("[FINAL]"))
    assertTrue(!exportedText.contains("INTERMEDIATE"))
    assertTrue(!exportedText.contains("CARGO ON BOARD"))
  }

  @Test
  fun testDischargingSurvey_computesCargoDischarged() {
    val initial = DraftStageData(
      fwdPort = 10.60, fwdStbd = 10.60,
      midPort = 10.95, midStbd = 10.95,
      aftPort = 11.20, aftStbd = 11.20,
      waterDensity = 1.025,
      ballastWater = 400.0
    )
    val finalStage = DraftStageData(
      fwdPort = 3.10, fwdStbd = 3.10,
      midPort = 3.60, midStbd = 3.60,
      aftPort = 4.15, aftStbd = 4.15,
      waterDensity = 1.025,
      ballastWater = 14000.0
    )
    val survey = DraftSurvey(
      id = "dis1",
      vesselId = "v1",
      vesselName = supramaxVessel.name,
      surveyType = SurveyType.DISCHARGING.code,
      initialStage = initial,
      finalStage = finalStage,
      hasFinalStage = true
    )

    val summary = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey)
    val finalNet = summary.finalResult!!.netDisplacement
    assertEquals(
      finalNet - supramaxVessel.lightShip,
      summary.shipConstant,
      1e-4
    )
    assertEquals(
      summary.initialResult.netDisplacement - finalNet,
      summary.cargoWeight,
      1e-4
    )
  }

  @Test
  fun testDraftDependentMarkDistanceRules_switchAutomaticallyAtThreshold() {
    val vesselWithRules = supramaxVessel.copy(
      fwdMarkDist = 1.80,
      midMarkDist = 0.00,
      aftMarkDist = 2.40,
      markRules = DraftMarkRules(
        fwdSteps = listOf(DraftMarkStep(fromDraft = 8.0, markDist = 3.20)),
        midSteps = listOf(DraftMarkStep(fromDraft = 8.0, markDist = 0.45)),
        aftSteps = listOf(DraftMarkStep(fromDraft = 8.0, markDist = 4.10))
      )
    )

    val lowDraftStage = DraftStageData(
      fwdPort = 5.0, fwdStbd = 5.0,
      midPort = 5.5, midStbd = 5.5,
      aftPort = 6.0, aftStbd = 6.0,
      waterDensity = 1.025
    )
    val lowRes = DraftSurveyCalculator.calculateStage(vesselWithRules, lowDraftStage, MeanDraftMode.QUARTER_MEAN)
    assertEquals(1.80, lowRes.effectiveFwdMarkDist, 1e-6)
    assertEquals(0.00, lowRes.effectiveMidMarkDist, 1e-6)
    assertEquals(2.40, lowRes.effectiveAftMarkDist, 1e-6)
    assertEquals(182.5 - 1.80 - 2.40, lowRes.lbm, 1e-6)

    val highDraftStage = DraftStageData(
      fwdPort = 8.2, fwdStbd = 8.2,
      midPort = 8.6, midStbd = 8.6,
      aftPort = 9.0, aftStbd = 9.0,
      waterDensity = 1.025
    )
    val highRes = DraftSurveyCalculator.calculateStage(vesselWithRules, highDraftStage, MeanDraftMode.QUARTER_MEAN)
    assertEquals(3.20, highRes.effectiveFwdMarkDist, 1e-6)
    assertEquals(0.45, highRes.effectiveMidMarkDist, 1e-6)
    assertEquals(4.10, highRes.effectiveAftMarkDist, 1e-6)
    assertEquals(182.5 - 3.20 - 4.10, highRes.lbm, 1e-6)
    // Trim = +0.80 (by stern), M fwd of M.P. (+0.45) -> midCorrection = +(0.45 * 0.80) / lbm
    assertEquals((0.45 * 0.80) / highRes.lbm, highRes.midCorrection, 1e-6)
  }

  @Test
  fun testVesselDraftMarkOptions_defaultsAndSelection() {
    val legacyVessel = supramaxVessel.copy(
      fwdMarkDist = 1.5,
      midMarkDist = 0.0,
      aftMarkDist = 7.3
    )
    val defaults = legacyVessel.resolvedDraftMarkOptions()
    assertEquals(4, defaults.size)
    assertEquals("OPT-1", defaults[0].code)
    assertEquals(1.5, defaults[0].fwd, 1e-6)
    assertEquals(0.0, defaults[0].mid, 1e-6)
    assertEquals(7.3, defaults[0].aft, 1e-6)
    assertEquals("OPT-4", defaults[3].code)
    assertEquals(0, legacyVessel.resolvedActiveMarkOptionIndex())
  }

  @Test
  fun testPerStationTwoCaseAutoSwitch_strictGreaterAndIndependentStations() {
    val vesselTwoCases = supramaxVessel.copy(
      fwdMarkDist = 1.50,
      midMarkDist = 0.00,
      aftMarkDist = 7.30,
      markRules = DraftMarkRules(
        fwdSteps = listOf(DraftMarkStep(fromDraft = 9.50, markDist = 2.80, strictGreater = true)),
        midSteps = listOf(DraftMarkStep(fromDraft = 9.00, markDist = 1.80, strictGreater = true)),
        aftSteps = listOf(DraftMarkStep(fromDraft = 10.00, markDist = 5.40, strictGreater = false))
      )
    )

    // Exact boundary 9.00 on Mid with > 9.00 stays in Case 1 (0.00), Fwd & Aft stay in Case 1
    val atBoundaryStage = DraftStageData(
      fwdPort = 8.60, fwdStbd = 8.60,
      midPort = 9.00, midStbd = 9.00,
      aftPort = 9.40, aftStbd = 9.40,
      waterDensity = 1.025
    )
    val atBoundaryRes = DraftSurveyCalculator.calculateStage(vesselTwoCases, atBoundaryStage, MeanDraftMode.QUARTER_MEAN)
    assertEquals(1.50, atBoundaryRes.effectiveFwdMarkDist, 1e-6)
    assertEquals(0.00, atBoundaryRes.effectiveMidMarkDist, 1e-6)
    assertEquals(7.30, atBoundaryRes.effectiveAftMarkDist, 1e-6)
    assertEquals(null, atBoundaryRes.fwdRuleStep)
    assertEquals(null, atBoundaryRes.midRuleStep)
    assertEquals(null, atBoundaryRes.aftRuleStep)

    // Mid crosses > 9.00 (9.10m) while Fwd (8.80m <= 9.50) & Aft (9.60m < 10.00) stay Case 1
    val midCrossedStage = DraftStageData(
      fwdPort = 8.80, fwdStbd = 8.80,
      midPort = 9.10, midStbd = 9.10,
      aftPort = 9.60, aftStbd = 9.60,
      waterDensity = 1.025
    )
    val midCrossedRes = DraftSurveyCalculator.calculateStage(vesselTwoCases, midCrossedStage, MeanDraftMode.QUARTER_MEAN)
    assertEquals(1.50, midCrossedRes.effectiveFwdMarkDist, 1e-6)
    assertEquals(1.80, midCrossedRes.effectiveMidMarkDist, 1e-6)
    assertEquals(7.30, midCrossedRes.effectiveAftMarkDist, 1e-6)
    assertEquals(null, midCrossedRes.fwdRuleStep)
    assertEquals(9.00, midCrossedRes.midRuleStep!!.fromDraft, 1e-6)
    assertEquals(null, midCrossedRes.aftRuleStep)

    // All three stations cross their own Case 2 threshold (Aft at exact >= 10.00)
    val allCrossedStage = DraftStageData(
      fwdPort = 9.60, fwdStbd = 9.60,
      midPort = 9.80, midStbd = 9.80,
      aftPort = 10.00, aftStbd = 10.00,
      waterDensity = 1.025
    )
    val allCrossedRes = DraftSurveyCalculator.calculateStage(vesselTwoCases, allCrossedStage, MeanDraftMode.QUARTER_MEAN)
    assertEquals(2.80, allCrossedRes.effectiveFwdMarkDist, 1e-6)
    assertEquals(1.80, allCrossedRes.effectiveMidMarkDist, 1e-6)
    assertEquals(5.40, allCrossedRes.effectiveAftMarkDist, 1e-6)
    assertEquals(2.80, allCrossedRes.fwdRuleStep!!.markDist, 1e-6)
    assertEquals(1.80, allCrossedRes.midRuleStep!!.markDist, 1e-6)
    assertEquals(5.40, allCrossedRes.aftRuleStep!!.markDist, 1e-6)
  }

  @Test
  fun testStageCustomMarkDistanceOverride_takesPrecedenceOverVesselRules() {
    val vesselWithRules = supramaxVessel.copy(
      markRules = DraftMarkRules(
        fwdSteps = listOf(DraftMarkStep(fromDraft = 8.0, markDist = 3.20)),
        aftSteps = listOf(DraftMarkStep(fromDraft = 8.0, markDist = 4.10))
      )
    )
    val overriddenStage = DraftStageData(
      fwdPort = 8.5, fwdStbd = 8.5,
      midPort = 9.0, midStbd = 9.0,
      aftPort = 9.5, aftStbd = 9.5,
      useCustomMarkDist = true,
      customFwdMarkDist = 2.00,
      customMidMarkDist = 0.20,
      customAftMarkDist = 3.00
    )

    val res = DraftSurveyCalculator.calculateStage(vesselWithRules, overriddenStage, MeanDraftMode.QUARTER_MEAN)
    assertEquals(2.00, res.effectiveFwdMarkDist, 1e-6)
    assertEquals(0.20, res.effectiveMidMarkDist, 1e-6)
    assertEquals(3.00, res.effectiveAftMarkDist, 1e-6)
    assertEquals(182.5 - 2.00 - 3.00, res.lbm, 1e-6)
  }

  @Test
  fun testDraftSurveyDisplayTitle_prefersCustomFileName() {
    val named = DraftSurvey(vesselName = "MV TEST", surveyNumber = "DS-001", fileName = "Chuyến 08 - Than")
    val fallbackCert = DraftSurvey(vesselName = "MV TEST", surveyNumber = "DS-001", fileName = "")
    val fallbackVessel = DraftSurvey(vesselName = "MV TEST", surveyNumber = "", fileName = "")

    assertEquals("Chuyến 08 - Than", named.displayTitle)
    assertEquals("DS-001", fallbackCert.displayTitle)
    assertEquals("MV TEST", fallbackVessel.displayTitle)
  }

  @Test
  fun testTrimAndListAnglesInDegrees_computeExactTrigonometry() {
    val vessel = supramaxVessel.copy(
      lbp = 180.0,
      breadth = 32.0,
      fwdMarkDist = 0.0,
      midMarkDist = 0.0,
      aftMarkDist = 0.0
    )
    val stage = DraftStageData(
      fwdPort = 8.00, fwdStbd = 8.20,
      midPort = 8.40, midStbd = 9.00, // list = +0.60 m to Starboard
      aftPort = 9.20, aftStbd = 9.40, // fwdMean=8.10, aftMean=9.30 -> trim = +1.20 m by stern
      waterDensity = 1.025
    )

    val res = DraftSurveyCalculator.calculateStage(vessel, stage, MeanDraftMode.QUARTER_MEAN)
    val expectedTrimDeg = Math.toDegrees(kotlin.math.atan2(1.20, 180.0))
    val expectedListDeg = Math.toDegrees(kotlin.math.atan2(0.60, 32.0))

    assertEquals(1.20, res.trueTrim, 1e-6)
    assertEquals(0.60, res.listMeters, 1e-6)
    assertEquals(expectedTrimDeg, res.trimAngleDeg, 1e-6)
    assertEquals(expectedListDeg, res.listAngleDeg, 1e-6)
  }

  @Test
  fun testDraftSurveyExport_usesCustomFileName() {
    val survey = DraftSurvey(
      vesselId = supramaxVessel.id,
      vesselName = supramaxVessel.name,
      surveyNumber = "DS-2026-009",
      fileName = "Chuyen 09 - Than Cam Pha",
      initialStage = DraftStageData(
        fwdPort = 5.0, fwdStbd = 5.0,
        midPort = 5.5, midStbd = 5.5,
        aftPort = 6.0, aftStbd = 6.0,
        waterDensity = 1.025
      )
    )
    val summary = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey)
    val pdfName = com.example.ui.reports.ReportExporter.draftSurveyPdfJobName(survey, supramaxVessel.name)
    val text = com.example.ui.reports.ReportExporter.buildPlainTextReport(summary)

    assertEquals("Chuyen_09_-_Than_Cam_Pha", pdfName)
    assertTrue(text.contains("Tên hồ sơ: Chuyen 09 - Than Cam Pha"))
  }

  @Test
  fun testAftReadingAtRudder_zeroesAftMarkDistAndComputesHogSag() {
    val stageSag = DraftStageData(
      fwdPort = 8.00, fwdStbd = 8.00,
      midPort = 8.35, midStbd = 8.95, // Mid Mean = 8.65, List = +0.60m -> Heeling in deg & Sagging
      aftPort = 9.00, aftStbd = 9.00,
      aftAtRudder = true,
      waterDensity = 1.025
    )
    val sagRes = DraftSurveyCalculator.calculateStage(supramaxVessel, stageSag, MeanDraftMode.QUARTER_MEAN)

    assertEquals(0.0, sagRes.effectiveAftMarkDist, 1e-6)
    assertEquals(0.0, sagRes.aftCorrection, 1e-6)
    assertEquals(supramaxVessel.lbp - sagRes.effectiveFwdMarkDist, sagRes.lbm, 1e-6)
    assertTrue(sagRes.listAngleDeg > 0.0)
    assertTrue(sagRes.isSagging)
    assertTrue(!sagRes.isHogging)

    val stageHog = stageSag.copy(midPort = 8.10, midStbd = 8.50) // Mid Mean = 8.30 -> Hogging
    val hogRes = DraftSurveyCalculator.calculateStage(supramaxVessel, stageHog, MeanDraftMode.QUARTER_MEAN)
    assertTrue(hogRes.isHogging)
    assertTrue(!hogRes.isSagging)

    val survey = DraftSurvey(
      vesselId = supramaxVessel.id,
      vesselName = supramaxVessel.name,
      initialStage = stageSag.copy(aftAtRudder = false)
    )
    val summary = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey, com.example.data.local.AppLanguage.ENGLISH)
    assertTrue(summary.insights.any { it.detail.contains("cm") })
    val textReport = com.example.ui.reports.ReportExporter.buildPlainTextReport(summary, com.example.data.local.AppLanguage.ENGLISH)
    assertTrue(textReport.contains("Hog/Sag:") && textReport.contains("cm"))
  }

  @Test
  fun testAutoVesselFolderHelpersAndFileAccentColors() {
    val autoId = com.example.model.SurveyFolder.vesselFolderId("v-123")
    val autoFolder = com.example.model.SurveyFolder(id = autoId, name = "MV PACIFIC HORIZON")
    val customFolder = com.example.model.SurveyFolder(id = "custom-1", name = "Cam Pha 2026")

    assertTrue(autoFolder.isAutoVesselFolder)
    assertEquals("v-123", autoFolder.linkedVesselId)
    assertTrue(!customFolder.isAutoVesselFolder)
    assertEquals(null, customFolder.linkedVesselId)

    val light1 = com.example.ui.theme.vesselFileAccent("v-123", "MV PACIFIC HORIZON", isDark = false)
    val light1Again = com.example.ui.theme.vesselFileAccent("v-123", "MV PACIFIC HORIZON", isDark = false)
    val dark1 = com.example.ui.theme.vesselFileAccent("v-123", "MV PACIFIC HORIZON", isDark = true)
    assertEquals(light1, light1Again)
    assertTrue(light1.text != dark1.text)
  }

  @Test
  fun testHtmlReport_containsSinglePageA4DirectivesAndAllKeySections() {
    val stage = DraftStageData(
      fwdPort = 8.10, fwdStbd = 8.10,
      midPort = 8.50, midStbd = 8.50,
      aftPort = 8.90, aftStbd = 8.90,
      waterDensity = 1.025
    )
    val survey = DraftSurvey(
      vesselId = supramaxVessel.id,
      vesselName = supramaxVessel.name,
      fileName = "Single Page Check",
      initialStage = stage,
      finalStage = stage.copy(fwdPort = 10.5, fwdStbd = 10.5, midPort = 10.8, midStbd = 10.8, aftPort = 11.1, aftStbd = 11.1),
      hasFinalStage = true,
      notes = "Printed cleanly on 1 A4 sheet."
    )
    val summary = DraftSurveyCalculator.calculateSurvey(supramaxVessel, survey, AppLanguage.VIETNAMESE)
    val html = com.example.ui.reports.ReportExporter.buildHtmlReport(summary, AppLanguage.VIETNAMESE)

    assertTrue(html.contains("@page { size: A4 portrait;"))
    assertTrue(html.contains("page-break-inside: avoid;"))
    assertTrue(html.contains("Single Page Check"))
    assertTrue(html.contains("MARINE SURVEYOR"))
  }

  @Test
  fun testIntermediateCargoToLoadBalance_computesLoadAndDischargeRemaining() {
    // Loading under target -> TO_LOAD
    val loadRem = DraftSurveyCalculator.calculateIntermediateBalance(
      cargoToLoad = 50000.0,
      surveyType = SurveyType.LOADING,
      basis = IntermediateSurveyBasis.VS_INITIAL,
      cargoOnBoard = 48150.0,
      cargoVsInitial = 48000.0
    )
    assertEquals(2000.0, loadRem.absoluteRemaining, 1e-4)
    assertEquals(RemainingCargoAction.TO_LOAD, loadRem.action)

    // Loading over target -> TO_DISCHARGE
    val overload = DraftSurveyCalculator.calculateIntermediateBalance(
      cargoToLoad = 50000.0,
      surveyType = SurveyType.LOADING,
      basis = IntermediateSurveyBasis.ON_BOARD,
      cargoOnBoard = 50320.0,
      cargoVsInitial = 50100.0
    )
    assertEquals(320.0, overload.absoluteRemaining, 1e-4)
    assertEquals(-320.0, overload.remainingSigned, 1e-4)
    assertEquals(RemainingCargoAction.TO_DISCHARGE, overload.action)

    // Discharging vs Initial -> TO_DISCHARGE remaining
    val dischRem = DraftSurveyCalculator.calculateIntermediateBalance(
      cargoToLoad = 30000.0,
      surveyType = SurveyType.DISCHARGING,
      basis = IntermediateSurveyBasis.VS_INITIAL,
      cargoOnBoard = 2500.0,
      cargoVsInitial = 27500.0
    )
    assertEquals(2500.0, dischRem.absoluteRemaining, 1e-4)
    assertEquals(RemainingCargoAction.TO_DISCHARGE, dischRem.action)

    // Exact match -> ON_TARGET
    val exact = DraftSurveyCalculator.calculateIntermediateBalance(
      cargoToLoad = 25000.0,
      surveyType = SurveyType.LOADING,
      basis = IntermediateSurveyBasis.VS_INITIAL,
      cargoOnBoard = 25000.0,
      cargoVsInitial = null
    )
    assertEquals(IntermediateSurveyBasis.ON_BOARD, exact.basis)
    assertEquals(0.0, exact.absoluteRemaining, 1e-4)
    assertEquals(RemainingCargoAction.ON_TARGET, exact.action)
  }
}
