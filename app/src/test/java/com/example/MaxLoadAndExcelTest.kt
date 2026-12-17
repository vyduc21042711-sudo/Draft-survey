package com.example

import com.example.domain.HydrostaticExcelCodec
import com.example.domain.MaxLoadCalculator
import com.example.model.HydrostaticRow
import com.example.model.MaxLoadCalculation
import com.example.model.SampleVesselPresets
import com.example.model.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class MaxLoadAndExcelTest {

  @Test
  fun mpFortuneMaxLoadMatchesPreLoadingPdfFigures() {
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lbp = 171.5,
      lightShip = 6443.0,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows()
    )
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      cargoName = "COAL",
      stowageFactor = 1.20,
      limitingPoint = 9.30,
      waterDensity = 1.025,
      maxLimitDraft = 9.000,
      sagAllowance = 0.000,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0,
      hoggingSaggingMt = 0.0,
      otherOrConsumption = 0.0,
      postConsumption = 0.0,
      cargoDeclaredToLoad = 23700.0,
      chartererNomination = 26000.0,
      molooPercent = 10.0,
    )

    val summary = MaxLoadCalculator.calculate(vessel, calc)

    assertEquals(9.000, summary.effectiveSaltWaterDraft, 0.001)
    assertEquals(31534.00, summary.displacementAtStdDensity, 0.01)
    assertEquals(0.00, summary.densityCorrection, 0.01)
    assertEquals(31534.00, summary.displacementAtLoadingPort, 0.01)
    assertEquals(25091.00, summary.totalDeadweight, 0.01)
    assertEquals(1352.50, summary.totalNcw, 0.01)
    assertEquals(23738.50, summary.maxLoadableCargo, 0.01)
    assertEquals(-38.50, summary.declaredDifference, 0.01)
    assertEquals(28600.00, summary.molooMoreTotal, 0.01)
    assertEquals(23400.00, summary.molooLessTotal, 0.01)
    assertEquals(-2261.50, summary.actualDiffVsNomination, 0.01)
    assertEquals(-8.698, summary.actualPctVsNomination, 0.05)
    assertTrue(summary.isWithinMoloo)
    assertFalse(summary.exceedsLimitingPoint)
  }

  @Test
  fun densityCorrectionAndSagAllowanceAffectMaxLoadCorrectly() {
    val vessel = Vessel(
      name = "Test Bulk",
      lightShip = 6000.0,
      stdDensity = 1.025,
      hydrostaticRows = listOf(
        HydrostaticRow(8.0, 27400.0, 40.0, -0.5, 510.0),
        HydrostaticRow(9.0, 31534.0, 41.0, -0.8, 532.0),
      )
    )
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      waterDensity = 1.015,
      maxLimitDraft = 9.05,
      sagAllowance = 0.05,
      lightShip = 6000.0,
      ballast = 200.0,
      freshWater = 100.0,
      fuelOil = 500.0,
      dieselOil = 50.0,
      constant = 150.0,
      chartererNomination = 26000.0,
      molooPercent = 5.0
    )

    val summary = MaxLoadCalculator.calculate(vessel, calc)

    assertEquals(9.000, summary.effectiveSaltWaterDraft, 0.001)
    // Density corr = ((1.015 - 1.025) * 31534.0) / 1.025 = -307.64878 MT
    assertEquals(-307.65, summary.densityCorrection, 0.05)
    assertEquals(31226.35, summary.displacementAtLoadingPort, 0.05)
    assertEquals(25226.35, summary.totalDeadweight, 0.05)
    assertEquals(1000.0, summary.totalNcw, 0.01)
    assertEquals(24226.35, summary.maxLoadableCargo, 0.05)
    assertFalse(summary.isWithinMoloo) // below 26000 - 5% = 24700
    val reportText = com.example.ui.reports.ReportExporter.buildMaxLoadText(summary)
    assertTrue(reportText.contains("Sag Allow: 5.0 cm") || reportText.contains("Sag Allow: 5,0 cm"))
  }

  @Test
  fun xlsxExportAndImportRoundTripPreservesHydrostaticRows() {
    val rows = SampleVesselPresets.mpFortuneHydrostaticRows()
    val out = ByteArrayOutputStream()
    HydrostaticExcelCodec.exportToXlsx(rows, "M.V. MP FORTUNE", out)
    val bytes = out.toByteArray()

    val imported = HydrostaticExcelCodec.importFromBytes(bytes, "MP_Fortune.xlsx").getOrThrow()

    assertEquals(rows.size, imported.size)
    rows.zip(imported).forEach { (expected, actual) ->
      assertEquals(expected.draft, actual.draft, 0.0001)
      assertEquals(expected.displacement, actual.displacement, 0.001)
      assertEquals(expected.tpc, actual.tpc, 0.001)
      assertEquals(expected.lcf, actual.lcf, 0.001)
      assertEquals(expected.mtc, actual.mtc, 0.001)
    }
  }

  @Test
  fun csvWithVietnameseHeadersAndSemicolonParsesCorrectly() {
    val csv = """
      Mớn nước (m);Chiếm nước (MT);TPC;LCF;MTC
      5,00;16250,5;38,2;0,45;430
      7,00;23780;39,5;-0,15;480
      9,00;31534;41,0;-0,82;532
    """.trimIndent()

    val imported = HydrostaticExcelCodec.importFromBytes(
      csv.toByteArray(StandardCharsets.UTF_8),
      "hydrostatic.csv"
    ).getOrThrow()

    assertEquals(3, imported.size)
    assertEquals(5.0, imported[0].draft, 0.001)
    assertEquals(16250.5, imported[0].displacement, 0.001)
    assertEquals(31534.0, imported[2].displacement, 0.001)
    assertEquals(-0.82, imported[2].lcf, 0.001)
  }

  @Test
  fun holdDistributionAllocatesProportionallyAndPassesMpFortuneChecks() {
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lightShip = 6443.0,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds()
    )
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      stowageFactor = 1.20,
      maxLimitDraft = 9.0,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0,
    )

    val summary = MaxLoadCalculator.calculate(vessel, calc)
    val hd = summary.holdDistribution

    assertTrue(hd.hasHoldsConfigured)
    assertEquals(5, hd.activeHoldCount)
    assertEquals(42800.0, hd.totalActiveHoldVolumeM3, 0.01)
    assertEquals(23738.50, hd.targetCargoMt, 0.01)
    assertTrue(hd.isAllVolumeSufficient)
    assertTrue(hd.isAllTanktopSafe)
    assertEquals(100.0, hd.holdResults.sumOf { it.volumeRatioPct }, 0.01)
    assertEquals(23738.50, hd.holdResults.sumOf { it.allocatedCargoMt }, 0.05)

    // Hold 1 has 6850 / 42800 = 16.00467% -> 3799.27 MT -> over 250 m2 = 15.197 MT/m2 <= 16.5
    val hold1 = hd.holdResults.first { it.hold.holdNo == 1 }
    assertEquals(3799.27, hold1.allocatedCargoMt, 0.2)
    assertEquals(15.197, hold1.appliedTanktopMtPerM2, 0.01)
    assertTrue(hold1.isTanktopSafe)
  }

  @Test
  fun excludingHoldsTriggersTanktopOverloadDetectionWhenPressureExceedsLimit() {
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lightShip = 6443.0,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds()
    )
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      stowageFactor = 1.20,
      maxLimitDraft = 9.0,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0,
      excludedHoldNos = listOf(2, 4) // Loading all 23,738.5 MT into only holds 1, 3, 5!
    )

    val hd = MaxLoadCalculator.calculate(vessel, calc).holdDistribution

    assertEquals(3, hd.activeHoldCount)
    assertFalse(hd.isAllTanktopSafe)
    assertTrue(hd.overloadedHoldNos.containsAll(listOf(1, 3, 5)))
    assertFalse(hd.isAllVolumeSufficient)
    assertEquals(0.0, hd.holdResults.first { it.hold.holdNo == 2 }.allocatedCargoMt, 0.001)
  }

  @Test
  fun bulkyCargoDetectsInsufficientHoldVolumeEvenWhenTanktopPasses() {
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lightShip = 6443.0,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds()
    )
    // Woodchips SF = 2.50 m3/MT -> 23,738.5 * 2.50 = 59,346.25 m3 > 42,800 m3 available!
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      cargoName = "WOODCHIPS",
      stowageFactor = 2.50,
      maxLimitDraft = 9.0,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0,
    )

    val hd = MaxLoadCalculator.calculate(vessel, calc).holdDistribution

    assertFalse(hd.isAllVolumeSufficient)
    assertTrue(hd.overallVolumeMarginM3 < 0.0)
    assertEquals(listOf(1, 2, 3, 4, 5), hd.overflowVolumeHoldNos)
    assertTrue(hd.isAllTanktopSafe)
  }

  @Test
  fun largeXlsxImportOver200RowsImportsAllRowsWithoutTruncation() {
    val largeRows = (0 until 500).map { idx ->
      val draft = 2.0 + idx * 0.02
      HydrostaticRow(
        draft = draft,
        displacement = 6000.0 + idx * 52.5,
        tpc = 35.0 + idx * 0.02,
        lcf = 1.5 - idx * 0.006,
        mtc = 380.0 + idx * 0.4,
      )
    }
    val out = ByteArrayOutputStream()
    HydrostaticExcelCodec.exportToXlsx(largeRows, "LARGE VESSEL", out)

    val imported = HydrostaticExcelCodec.importFromBytes(out.toByteArray(), "full_hydro.xlsx").getOrThrow()

    assertEquals(500, imported.size)
    assertEquals(2.0, imported.first().draft, 0.0001)
    assertEquals(11.98, imported.last().draft, 0.0001)
    assertEquals(6000.0, imported.first().displacement, 0.01)
  }

  @Test
  fun manualHoldAllocationUsesCargoDeclaredAsDefaultBasisAndChecksTanktopAndVolume() {
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lightShip = 6443.0,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds()
    )
    // Cargo Declared = 23,700 MT -> default basis is DECLARED
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      stowageFactor = 1.20,
      maxLimitDraft = 9.0,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0,
      cargoDeclaredToLoad = 23700.0,
      allocationMode = com.example.model.HoldAllocationMode.MANUAL.code,
      manualHoldWeights = mapOf(
        1 to 3800.0,
        2 to 5100.0,
        3 to 5400.0,
        4 to 5100.0,
        5 to 4300.0
      )
    )

    val hd = MaxLoadCalculator.calculate(vessel, calc).holdDistribution

    assertEquals(com.example.model.HoldAllocationMode.MANUAL, hd.allocationMode)
    assertEquals(23700.0, hd.targetCargoMt, 0.01)
    assertEquals(23700.0, hd.totalAllocatedCargoMt, 0.01)
    assertEquals(0.0, hd.allocationDifferenceMt, 0.01)
    assertTrue(hd.isAllTanktopSafe)
    assertTrue(hd.isAllVolumeSufficient)

    // Overload Hold 1 manually above its Tanktop limit (250 m2 * 16.5 MT/m2 = 4125 MT)
    val overloadedCalc = calc.copy(
      manualHoldWeights = mapOf(
        1 to 4500.0,
        2 to 5000.0,
        3 to 5000.0,
        4 to 5000.0,
        5 to 4000.0
      )
    )
    val overloadedHd = MaxLoadCalculator.calculate(vessel, overloadedCalc).holdDistribution
    assertEquals(23500.0, overloadedHd.totalAllocatedCargoMt, 0.01)
    assertEquals(-200.0, overloadedHd.allocationDifferenceMt, 0.01)
    assertFalse(overloadedHd.isAllTanktopSafe)
    assertEquals(listOf(1), overloadedHd.overloadedHoldNos)
  }

  @Test
  fun maxLoadCalculationPreservesCustomFileNameOrGeneratesSmartFallback() {
    val named = MaxLoadCalculation(
      vesselName = "M.V. MP FORTUNE",
      cargoName = "COAL",
      maxLimitDraft = 9.0,
      fileName = "MP_Fortune_CamPha_Voy05"
    )
    assertEquals("MP_Fortune_CamPha_Voy05", named.displayFileName)

    val unnamed = MaxLoadCalculation(
      vesselName = "M.V. MP FORTUNE",
      cargoName = "COAL",
      maxLimitDraft = 9.0,
      fileName = "   "
    )
    assertEquals("M.V. MP FORTUNE - COAL (9.00m)", unnamed.displayFileName)
  }

  @Test
  fun maxLoadExportExcludesCharterPartyAndHoldAllocationSections() {
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lightShip = 6443.0,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds()
    )
    val calc = MaxLoadCalculation(
      vesselName = vessel.name,
      cargoName = "COAL",
      maxLimitDraft = 9.0,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0,
      cargoDeclaredToLoad = 23700.0,
      chartererNomination = 26000.0,
      molooPercent = 10.0
    )
    val summary = MaxLoadCalculator.calculate(vessel, calc)

    val text = com.example.ui.reports.ReportExporter.buildMaxLoadText(summary)
    val html = com.example.ui.reports.ReportExporter.buildMaxLoadHtml(summary)

    assertTrue(text.contains("Max. Loadable Cargo"))
    assertTrue(text.contains("Cargo Declared to Load"))
    assertFalse(text.contains("Charterer Nomination"))
    assertFalse(text.contains("HOLD DISTRIBUTION"))

    assertTrue(html.contains("Max. Loadable Cargo"))
    assertTrue(html.contains("Cargo Declared to Load"))
    assertTrue(html.contains("Difference"))
    assertFalse(html.contains("CHARTER PARTY"))
    assertFalse(html.contains("Hold Allocation"))
  }

  @Test
  fun loadLineCatalogResolvesSeasonalDatesAndShipLengthCorrectly() {
    val chinaSea = com.example.domain.LoadLineCatalog.filterZones("Cam Pha")
      .first { it.id == "china_sea_seasonal_tropical" }
    // Tropical: 21 Jan - 30 Apr; Summer: 1 May - 20 Jan
    assertEquals(com.example.domain.LoadLineMarkCode.T, chinaSea.resolveMark(month = 1, day = 21, isShipOver100m = true))
    assertEquals(com.example.domain.LoadLineMarkCode.S, chinaSea.resolveMark(month = 1, day = 20, isShipOver100m = true))
    assertEquals(com.example.domain.LoadLineMarkCode.T, chinaSea.resolveMark(month = 4, day = 30, isShipOver100m = true))
    assertEquals(com.example.domain.LoadLineMarkCode.S, chinaSea.resolveMark(month = 5, day = 1, isShipOver100m = true))
    assertEquals(com.example.domain.LoadLineMarkCode.S, chinaSea.resolveMark(month = 12, day = 15, isShipOver100m = true))

    // Sea of Japan depends on ship length (>100m Summer all year vs <=100m Winter 1 Dec - 28/29 Feb)
    val seaOfJapan = com.example.domain.LoadLineCatalog.filterZones("Busan")
      .first { it.id == "sea_of_japan_winter_area" }
    assertEquals(com.example.domain.LoadLineMarkCode.S, seaOfJapan.resolveMark(month = 1, day = 15, isShipOver100m = true))
    assertEquals(com.example.domain.LoadLineMarkCode.W, seaOfJapan.resolveMark(month = 1, day = 15, isShipOver100m = false))
    assertEquals(com.example.domain.LoadLineMarkCode.S, seaOfJapan.resolveMark(month = 3, day = 1, isShipOver100m = false))
  }

  @Test
  fun seasonalDraftSelectionAndZoneOverloadWarningTriggerWhenExceedingLoadportOrDisportZone() {
    val seasonal = com.example.model.SeasonalLoadLineDrafts(
      tropicalFresh = 9.70,
      fresh = 9.50,
      tropical = 9.50,
      summer = 9.00,
      winter = 8.50,
      wna = 8.40
    )
    val vessel = Vessel(
      name = "M.V. MP FORTUNE",
      lightShip = 6443.0,
      stdDensity = 1.025,
      seasonalDrafts = seasonal,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows()
    )

    // 1. Selected Tropical (9.50m) when Loadport Zone is SUMMER (9.00m) -> exceeds Loadport Zone!
    val tropicalInSummerCalc = MaxLoadCalculation(
      vesselName = vessel.name,
      loadPortZone = "SUMMER",
      disportZone = "WINTER",
      draftMode = com.example.model.MaxLoadDraftMode.SEASONAL.code,
      selectedSeason = com.example.model.LoadLineSeason.TROPICAL.code,
      seasonalDrafts = seasonal,
      lightShip = 6443.0,
      ballast = 150.0,
      freshWater = 150.0,
      fuelOil = 632.5,
      dieselOil = 70.0,
      constant = 350.0
    )
    val overSummary = MaxLoadCalculator.calculate(vessel, tropicalInSummerCalc)
    assertEquals(9.50, overSummary.resolvedLimitDraft, 0.001)
    assertTrue(overSummary.hasAnyZoneOverloadWarning)
    assertTrue(overSummary.loadPortZoneCheck.isOverLimit)
    assertTrue(overSummary.disportZoneCheck.isOverLimit)
    assertEquals(9.00, overSummary.loadPortZoneCheck.zoneDraftLimitMeters ?: 0.0, 0.001)
    assertEquals(23738.50, overSummary.loadPortZoneCheck.zoneMaxLoadableMt ?: 0.0, 0.05)
    assertTrue(overSummary.loadPortZoneCheck.excessCargoMt > 1500.0)
    assertEquals(0.50, overSummary.loadPortZoneCheck.excessDraftMeters, 0.001)

    // 2. Custom draft 8.50m equals Winter limit -> satisfies both SUMMER Loadport and WINTER Disport!
    val safeWinterCalc = tropicalInSummerCalc.copy(
      draftMode = com.example.model.MaxLoadDraftMode.CUSTOM.code,
      maxLimitDraft = 8.50
    )
    val safeSummary = MaxLoadCalculator.calculate(vessel, safeWinterCalc)
    assertEquals(8.50, safeSummary.resolvedLimitDraft, 0.001)
    assertFalse(safeSummary.hasAnyZoneOverloadWarning)
    assertFalse(safeSummary.loadPortZoneCheck.isOverLimit)
    assertFalse(safeSummary.disportZoneCheck.isOverLimit)

    // 3. Custom draft 9.10m inside SUMMER Loadport (9.00m) -> overload warning triggered by custom draft!
    val customOverCalc = safeWinterCalc.copy(maxLimitDraft = 9.10)
    val customOverSummary = MaxLoadCalculator.calculate(vessel, customOverCalc)
    assertTrue(customOverSummary.hasAnyZoneOverloadWarning)
    assertTrue(customOverSummary.loadPortZoneCheck.isOverLimit)
    assertEquals(0.10, customOverSummary.loadPortZoneCheck.excessDraftMeters, 0.001)
  }
}
