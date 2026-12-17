package com.example

import com.example.domain.DensityDraftCalculator
import com.example.domain.SixDraftsInput
import com.example.model.DraftStageData
import com.example.model.HydrostaticRow
import com.example.model.MeanDraftMode
import com.example.model.SampleVesselPresets
import com.example.model.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DensityDraftCalculatorTest {

  private val mpFortuneVessel = Vessel(
    id = "mp_fortune",
    name = "MP FORTUNE",
    lbp = 179.9,
    lightShip = 6443.0,
    dwt = 38500.0,
    stdDensity = 1.025,
    hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows()
  )

  @Test
  fun manualFwaAndSeaToFreshTransitionMatchTextbookFormula() {
    // Delta = 40,000 MT, TPC = 50 MT/cm
    // FWA = 40000 / (4 * 50) = 200 mm = 20.0 cm
    val result = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 10.000,
      fromDensity = 1.025,
      toDensity = 1.000,
      displacementMt = 40000.0,
      tpcMtPerCm = 50.0,
    )

    assertTrue(result.isValid)
    assertTrue(result.isSinkingDeeper)
    assertFalse(result.isRisingLighter)
    assertEquals(200.0, result.fwaMm, 0.001)
    assertEquals(20.0, result.fwaCm, 0.001)
    assertEquals(20.0, result.draftChangeCm, 0.001)
    assertEquals(200.0, result.draftChangeMm, 0.001)
    assertEquals(0.200, result.draftChangeMeters, 0.0001)
    assertEquals(10.200, result.newDraftMeters, 0.0001)
    assertNull(result.hydrostaticNewDraftMeters)
  }

  @Test
  fun freshToSeaTransitionProducesNegativeDraftChangeAndShipRises() {
    val result = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 10.200,
      fromDensity = 1.000,
      toDensity = 1.025,
      displacementMt = 40000.0,
      tpcMtPerCm = 50.0,
    )

    assertTrue(result.isValid)
    assertFalse(result.isSinkingDeeper)
    assertTrue(result.isRisingLighter)
    assertEquals(-20.0, result.draftChangeCm, 0.001)
    assertEquals(-200.0, result.draftChangeMm, 0.001)
    assertEquals(10.000, result.newDraftMeters, 0.0001)
  }

  @Test
  fun brackishWaterDwaIsSymmetricOnSwap() {
    // 1.025 -> 1.010 is 60% of 0.025 -> +12.0 cm for FWA=20cm
    val seaToBrackish = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 9.000,
      fromDensity = 1.025,
      toDensity = 1.010,
      displacementMt = 40000.0,
      tpcMtPerCm = 50.0,
    )
    assertEquals(12.0, seaToBrackish.draftChangeCm, 0.001)
    assertEquals(9.120, seaToBrackish.newDraftMeters, 0.0001)

    // Swap: 1.010 -> 1.025 -> -12.0 cm
    val brackishToSea = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 9.120,
      fromDensity = 1.010,
      toDensity = 1.025,
      displacementMt = 40000.0,
      tpcMtPerCm = 50.0,
    )
    assertEquals(-12.0, brackishToSea.draftChangeCm, 0.001)
    assertEquals(9.000, brackishToSea.newDraftMeters, 0.0001)

    // Dock-to-dock brackish 1.012 -> 1.002 = 40% of FWA (+8.0 cm)
    val dockToDock = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 9.000,
      fromDensity = 1.012,
      toDensity = 1.002,
      displacementMt = 40000.0,
      tpcMtPerCm = 50.0,
    )
    assertEquals(8.0, dockToDock.draftChangeCm, 0.001)
    assertEquals(9.080, dockToDock.newDraftMeters, 0.0001)
  }

  @Test
  fun vesselHydrostaticCalculationComputesBothFwaAndExactTableReverseLookup() {
    // At 9.0 m on MP FORTUNE: dispTab = 31534.0 MT, TPC = 41.0 MT/cm
    val result = DensityDraftCalculator.calculateWithVessel(
      vessel = mpFortuneVessel,
      currentDraftMeters = 9.000,
      fromDensity = 1.025,
      toDensity = 1.000,
    )

    assertTrue(result.isValid)
    assertFalse(result.isDraftOutOfTableRange)
    assertEquals(31534.0, result.displacementTabMt, 0.01)
    assertEquals(31534.0, result.actualDisplacementMt, 0.01)
    assertEquals(41.0, result.tpcUsedMtPerCm, 0.01)

    // FWA = 31534 / (4 * 41) = 192.280 mm = 19.228 cm
    assertEquals(19.228, result.fwaCm, 0.01)
    assertEquals(9.192, result.newDraftMeters, 0.001)

    // Exact hydrostatic lookup: targetDispTab = 31534 * 1.025 / 1.000 = 32322.35 MT
    // Segment 9.0..10.0m: disp 31534..35710 (span 4176) -> 9.0 + (32322.35 - 31534)/4176 = 9.18878 m
    assertNotNull(result.hydrostaticNewDraftMeters)
    assertNotNull(result.hydrostaticChangeCm)
    assertEquals(32322.35, result.hydrostaticTargetDispTabMt!!, 0.1)
    assertEquals(9.1888, result.hydrostaticNewDraftMeters!!, 0.001)
    assertEquals(18.88, result.hydrostaticChangeCm!!, 0.1)
  }

  @Test
  fun edgeCasesHandleInvalidInputsAndIdenticalDensitiesSafely() {
    val identical = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 8.500,
      fromDensity = 1.025,
      toDensity = 1.025,
      displacementMt = 30000.0,
      tpcMtPerCm = 40.0,
    )
    assertTrue(identical.isValid)
    assertEquals(0.0, identical.draftChangeCm, 1e-6)
    assertEquals(8.500, identical.newDraftMeters, 1e-6)

    val zeroTpc = DensityDraftCalculator.calculateManual(
      currentDraftMeters = 8.500,
      fromDensity = 1.025,
      toDensity = 1.000,
      displacementMt = 30000.0,
      tpcMtPerCm = 0.0,
    )
    assertFalse(zeroTpc.isValid)

    val zeroDensity = DensityDraftCalculator.calculateWithVessel(
      vessel = mpFortuneVessel,
      currentDraftMeters = 8.500,
      fromDensity = 1.025,
      toDensity = 0.0,
    )
    assertFalse(zeroDensity.isValid)
  }

  @Test
  fun sixDraftsManualAdjustsAllSixMarksPreservingTrimAndList() {
    val six = SixDraftsInput(
      fwdPort = 8.500,
      fwdStbd = 8.540,
      midPort = 9.000,
      midStbd = 9.020,
      aftPort = 9.500,
      aftStbd = 9.540,
    )
    // Quarter mean = (8.52 + 9.52 + 6 * 9.01) / 8 = 72.10 / 8 = 9.0125 m
    assertEquals(9.0125, six.quarterMean, 0.0001)

    // Delta = 40,000 MT, TPC = 50 MT/cm -> 1.025 -> 1.000 gives +0.200 m (+20.0 cm) across all 6 drafts
    val res = DensityDraftCalculator.calculateSixDraftsManual(
      drafts = six,
      meanMode = MeanDraftMode.QUARTER_MEAN,
      fromDensity = 1.025,
      toDensity = 1.000,
      displacementMt = 40000.0,
      tpcMtPerCm = 50.0,
    )

    assertTrue(res.densityResult.isValid)
    assertEquals(0.200, res.densityResult.draftChangeMeters, 0.0001)
    assertEquals(8.700, res.fwaAdjustedDrafts.fwdPort, 0.0001)
    assertEquals(8.740, res.fwaAdjustedDrafts.fwdStbd, 0.0001)
    assertEquals(9.200, res.fwaAdjustedDrafts.midPort, 0.0001)
    assertEquals(9.220, res.fwaAdjustedDrafts.midStbd, 0.0001)
    assertEquals(9.700, res.fwaAdjustedDrafts.aftPort, 0.0001)
    assertEquals(9.740, res.fwaAdjustedDrafts.aftStbd, 0.0001)
    // Observed trim (9.52 - 8.52 = 1.00 m) is preserved
    assertEquals(six.observedTrim, res.fwaAdjustedDrafts.observedTrim, 0.0001)
  }

  @Test
  fun sixDraftsWithVesselAndStageApplyUpdateAllSixDraftsAndDensity() {
    val stage = DraftStageData(
      fwdPort = 8.480,
      fwdStbd = 8.520,
      midPort = 8.990,
      midStbd = 9.010,
      aftPort = 9.480,
      aftStbd = 9.520,
      waterDensity = 1.025,
      ballastWater = 500.0,
      fuelOil = 300.0,
    )
    val six = SixDraftsInput.fromStage(stage)
    assertEquals(9.000, six.quarterMean, 0.0001)

    val res = DensityDraftCalculator.calculateSixDraftsWithVessel(
      vessel = mpFortuneVessel,
      drafts = six,
      meanMode = MeanDraftMode.QUARTER_MEAN,
      fromDensity = 1.025,
      toDensity = 1.000,
    )

    assertTrue(res.densityResult.isValid)
    assertNotNull(res.hydrostaticAdjustedDrafts)
    // Hydrostatic shift at 9.0m is +0.18878 m (~+18.88 cm)
    val hydro = res.hydrostaticAdjustedDrafts!!
    assertEquals(8.480 + 0.18878, hydro.fwdPort, 0.001)
    assertEquals(8.520 + 0.18878, hydro.fwdStbd, 0.001)
    assertEquals(8.990 + 0.18878, hydro.midPort, 0.001)
    assertEquals(9.010 + 0.18878, hydro.midStbd, 0.001)
    assertEquals(9.480 + 0.18878, hydro.aftPort, 0.001)
    assertEquals(9.520 + 0.18878, hydro.aftStbd, 0.001)

    val updatedStage = hydro.applyToStage(stage, 1.000)
    assertEquals(1.000, updatedStage.waterDensity, 0.0001)
    assertEquals(500.0, updatedStage.ballastWater, 0.0001)
    assertEquals(hydro.aftStbd, updatedStage.aftStbd, 0.0001)
  }

  @Test
  fun vesselHydrostaticAutoInterpolatesLcfMtcAndDerivesTpcWhenOmitted() {
    // Verify LCF & MTC are interpolated automatically on MP FORTUNE at 9.0m (LCF = -0.82, MTC = 532.0)
    val fullRes = DensityDraftCalculator.calculateWithVessel(
      vessel = mpFortuneVessel,
      currentDraftMeters = 9.000,
      fromDensity = 1.025,
      toDensity = 1.000,
    )
    assertEquals(-0.82, fullRes.lcfUsedMeters!!, 0.001)
    assertEquals(532.0, fullRes.mtcUsedMtMPerCm!!, 0.01)

    // Vessel whose hydrostatic table only has Draft & Displacement (tpc = 0.0)
    val minimalVessel = Vessel(
      id = "min_v",
      name = "MINIMAL HYDRO",
      stdDensity = 1.025,
      hydrostaticRows = listOf(
        HydrostaticRow(draft = 8.0, displacement = 28000.0, tpc = 0.0),
        HydrostaticRow(draft = 9.0, displacement = 32000.0, tpc = 0.0),
        HydrostaticRow(draft = 10.0, displacement = 36000.0, tpc = 0.0),
      )
    )
    val derivedRes = DensityDraftCalculator.calculateWithVessel(
      vessel = minimalVessel,
      currentDraftMeters = 9.000,
      fromDensity = 1.025,
      toDensity = 1.000,
    )
    assertTrue(derivedRes.isValid)
    // Slope = 4000 MT / 100 cm = 40.0 MT/cm
    assertEquals(40.0, derivedRes.tpcUsedMtPerCm, 0.01)
    assertEquals(20.0, derivedRes.fwaCm, 0.01)
    assertEquals(9.200, derivedRes.hydrostaticNewDraftMeters!!, 0.001)
  }

  @Test
  fun threeMeansModeAndAttitudeComputesTrimHogSagAndHeelingAccurately() {
    // Three Mean mode: Fwd Mean = 8.40m, Mid Mean = 9.05m, Aft Mean = 9.60m
    // Ends mean = (8.40 + 9.60)/2 = 9.00m -> Mid Mean 9.05m => Sagging +0.05m (+5.0 cm)
    val threeMeans = SixDraftsInput.fromThreeMeans(fwdMean = 8.40, midMean = 9.05, aftMean = 9.60)
    assertEquals(8.40, threeMeans.fwdMean, 0.0001)
    assertEquals(9.05, threeMeans.midMean, 0.0001)
    assertEquals(9.60, threeMeans.aftMean, 0.0001)
    assertEquals(1.20, threeMeans.observedTrim, 0.0001)
    assertEquals(5.0, threeMeans.hullDeflectionCm, 0.01)
    assertTrue(threeMeans.isSagging)
    assertFalse(threeMeans.isHogging)
    assertEquals(0.0, threeMeans.listMeters, 0.0001)
    assertEquals(0.0, threeMeans.listAngleDeg(32.2), 0.0001)

    // Hogging case: Mid Mean < Ends Mean by 4.0 cm -> -4.0 cm
    val hoggingInput = SixDraftsInput.fromThreeMeans(fwdMean = 9.20, midMean = 9.00, aftMean = 8.88)
    // Ends mean = (9.20 + 8.88)/2 = 9.04m -> 9.00 - 9.04 = -0.04m = -4.0 cm
    assertEquals(-4.0, hoggingInput.hullDeflectionCm, 0.01)
    assertTrue(hoggingInput.isHogging)
    assertFalse(hoggingInput.isSagging)

    // 6-Drafts Transverse Heeling & Trim angles
    // Trim = 9.52 - 8.52 = +1.00 m over LBP 180m -> atan2(1.0, 180.0) ~= +0.318 deg
    // Mid List = 9.12 - 8.92 = +0.20 m over Breadth 32.0m -> atan2(0.20, 32.0) ~= +0.358 deg (Stbd heel)
    val heeled = SixDraftsInput(
      fwdPort = 8.47,
      fwdStbd = 8.57,
      midPort = 8.92,
      midStbd = 9.12,
      aftPort = 9.47,
      aftStbd = 9.57,
    )
    assertEquals(1.00, heeled.observedTrim, 0.0001)
    assertEquals(0.3183, heeled.trimAngleDeg(180.0), 0.001)
    assertEquals(0.20, heeled.listMeters, 0.0001)
    assertEquals(0.3581, heeled.listAngleDeg(32.0), 0.001)
    assertEquals(0.10, heeled.fwdHeelMeters, 0.0001)
    assertEquals(0.20, heeled.midHeelMeters, 0.0001)
    assertEquals(0.10, heeled.aftHeelMeters, 0.0001)

    // Shifting 3 means via vessel hydrostatic table preserves Trim and Hog/Sag
    val shifted = DensityDraftCalculator.calculateSixDraftsWithVessel(
      vessel = mpFortuneVessel,
      drafts = threeMeans,
      meanMode = MeanDraftMode.QUARTER_MEAN,
      fromDensity = 1.025,
      toDensity = 1.000,
    )
    assertTrue(shifted.densityResult.isValid)
    val hydro = shifted.hydrostaticAdjustedDrafts!!
    assertEquals(1.20, hydro.observedTrim, 0.0001)
    assertEquals(5.0, hydro.hullDeflectionCm, 0.01)
  }
}
