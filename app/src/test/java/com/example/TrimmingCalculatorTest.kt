package com.example

import com.example.domain.TrimmingCalculator
import com.example.domain.TrimmingExcelCodec
import com.example.domain.TrimmingProjectCodec
import com.example.model.HoldTrimSpec
import com.example.model.LongitudinalSignMode
import com.example.model.SampleVesselPresets
import com.example.model.TrimmingHoldCountMode
import com.example.model.TrimmingMethod
import com.example.model.TrimmingProject
import com.example.model.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class TrimmingCalculatorTest {

  @Test
  fun testTrimmingTableSuperposition_computesExactNewDraftsAndTrim() {
    val project = TrimmingProject(
      lbp = 118.0,
      method = TrimmingMethod.TRIMMING_TABLE.code,
      initialFwdDraft = 4.200,
      initialAftDraft = 5.100,
      holds = listOf(
        HoldTrimSpec(holdNo = 1, name = "Hold 1", fwdEffectPer100MtCm = 10.0, aftEffectPer100MtCm = -2.0, plannedCargoMt = 500.0),
        HoldTrimSpec(holdNo = 2, name = "Hold 2", fwdEffectPer100MtCm = 5.0, aftEffectPer100MtCm = 4.0, plannedCargoMt = 1000.0),
        HoldTrimSpec(holdNo = 3, name = "Hold 3", fwdEffectPer100MtCm = -1.0, aftEffectPer100MtCm = 10.0, plannedCargoMt = 400.0)
      )
    )

    val summary = TrimmingCalculator.calculate(project)
    assertEquals(1900.0, summary.totalPlannedCargoMt, 1e-6)
    assertEquals(0.96, summary.totalDeltaFwdMeters, 1e-6)
    assertEquals(0.70, summary.totalDeltaAftMeters, 1e-6)
    assertEquals(5.16, summary.newFwdDraftMeters, 1e-6)
    assertEquals(5.80, summary.newAftDraftMeters, 1e-6)
    assertEquals(0.64, summary.newTrimMeters, 1e-6)
  }

  @Test
  fun testLcfHydrostaticMode_matchesNavalArchitectureMomentsAndSignConventions() {
    val base = TrimmingProject(
      lbp = 180.0,
      tpc = 50.0,
      lcfInput = 2.0,
      mtc = 700.0,
      lcfSignMode = LongitudinalSignMode.MIDSHIP_PLUS_AFT.code,
      lcgSignMode = LongitudinalSignMode.MIDSHIP_PLUS_AFT.code,
      method = TrimmingMethod.LCF_HYDROSTATIC.code,
      initialFwdDraft = 6.00,
      initialAftDraft = 6.00,
      holds = listOf(
        HoldTrimSpec(holdNo = 1, name = "Hold 1", lcgInput = -50.0, plannedCargoMt = 1000.0),
        HoldTrimSpec(holdNo = 2, name = "Hold 2", lcgInput = 2.0, plannedCargoMt = 0.0),
        HoldTrimSpec(holdNo = 3, name = "Hold 3", lcgInput = 40.0, plannedCargoMt = 0.0)
      )
    )
    val resHold1 = TrimmingCalculator.calculate(base)
    assertTrue(resHold1.newTrimMeters < 0.0)
    assertTrue(resHold1.newFwdDraftMeters > resHold1.newAftDraftMeters)

    val atLcfOnly = base.copy(
      holds = listOf(
        HoldTrimSpec(holdNo = 1, lcgInput = -50.0, plannedCargoMt = 0.0),
        HoldTrimSpec(holdNo = 2, lcgInput = 2.0, plannedCargoMt = 1000.0),
        HoldTrimSpec(holdNo = 3, lcgInput = 40.0, plannedCargoMt = 0.0)
      )
    )
    val resAtLcf = TrimmingCalculator.calculate(atLcfOnly)
    assertEquals(0.0, resAtLcf.trimChangeMeters, 1e-6)
    assertEquals(6.20, resAtLcf.newFwdDraftMeters, 1e-6)
    assertEquals(6.20, resAtLcf.newAftDraftMeters, 1e-6)

    val fromAp = atLcfOnly.copy(
      lcfSignMode = LongitudinalSignMode.FROM_AP.code,
      lcgSignMode = LongitudinalSignMode.FROM_AP.code,
      lcfInput = 88.0,
      holds = listOf(
        HoldTrimSpec(holdNo = 1, lcgInput = 140.0, plannedCargoMt = 0.0),
        HoldTrimSpec(holdNo = 2, lcgInput = 88.0, plannedCargoMt = 1000.0),
        HoldTrimSpec(holdNo = 3, lcgInput = 50.0, plannedCargoMt = 0.0)
      )
    )
    val resFromAp = TrimmingCalculator.calculate(fromAp)
    assertEquals(6.20, resFromAp.newFwdDraftMeters, 1e-6)
    assertEquals(6.20, resFromAp.newAftDraftMeters, 1e-6)
  }

  @Test
  fun testTwoHoldTargetTrimSolver_achievesExactEvenKeel() {
    val project = TrimmingProject.createDefaultProject().copy(
      initialFwdDraft = 4.20,
      initialAftDraft = 5.10,
      targetTrimMeters = 0.00
    )
    val populated = TrimmingCalculator.populateTableFromHydrostatics(project)
    val sol = TrimmingCalculator.solveTwoHoldDistribution(
      project = populated,
      holdANo = 1,
      holdBNo = 3,
      totalPairCargoMt = 1200.0
    )!!

    assertTrue(sol.isExactWithinBounds)
    assertEquals(1200.0, sol.solvedHoldAMt + sol.solvedHoldBMt, 1e-4)
    assertEquals(0.0, sol.achievedTrimMeters, 1e-4)
  }

  @Test
  fun testMpFortuneSixDraftsOneTwoThreeHoldModesAndComparison() {
    val mp = TrimmingProject.createMpFortuneTrimmingProject()
    assertEquals(9.355, mp.effectiveDfMean, 1e-4)
    assertEquals(9.620, mp.effectiveDmMean, 1e-4)
    assertEquals(9.890, mp.effectiveDaMean, 1e-4)
    assertEquals(0.535, mp.effectiveActualTrim, 1e-4)

    // 2 Holds (CH 1 & CH 5) Comparison
    val cmp2 = TrimmingCalculator.compareMethods(mp)
    assertTrue(cmp2.tableSolution.statusOk)
    assertTrue(cmp2.lcfSolution.statusOk)
    assertEquals(1500.0, cmp2.tableSolution.allocations.sumOf { it.weightMt }, 1e-3)
    assertEquals(1500.0, cmp2.lcfSolution.allocations.sumOf { it.weightMt }, 1e-3)
    assertEquals(0.0, cmp2.tableSolution.newTrimMeters, 1e-3)
    assertEquals(0.0, cmp2.lcfSolution.newTrimMeters, 1e-3)

    // 3 Holds (CH 1, CH 3, CH 5)
    val mp3 = mp.copy(
      holdCountMode = TrimmingHoldCountMode.THREE_HOLDS.code,
      selectedHoldNos = listOf(1, 3, 5)
    )
    val sol3 = TrimmingCalculator.solveForMethod(mp3, TrimmingMethod.LCF_HYDROSTATIC)
    assertTrue(sol3.statusOk)
    assertEquals(3, sol3.allocations.size)
    assertEquals(1500.0, sol3.allocations.sumOf { it.weightMt }, 1e-3)
    assertEquals(0.0, sol3.newTrimMeters, 1e-3)
    assertTrue(sol3.allocations.all { it.weightMt > 50.0 })

    // 1 Hold (CH 1)
    val mp1 = mp.copy(
      holdCountMode = TrimmingHoldCountMode.ONE_HOLD.code,
      selectedHoldNos = listOf(1)
    )
    val sol1 = TrimmingCalculator.solveForMethod(mp1, TrimmingMethod.TRIMMING_TABLE)
    assertEquals(1, sol1.allocations.size)
    assertEquals(1500.0, sol1.allocations.first().weightMt, 1e-3)

    // Generate Trimming Table from Hydrostatics & LCGs -> Table & LCF should closely converge!
    val generated = TrimmingCalculator.populateTableFromHydrostatics(mp)
    val cmpGenerated = TrimmingCalculator.compareMethods(generated)
    assertTrue(cmpGenerated.maxHoldDiffMt < 2.0)
    assertTrue(kotlin.math.abs(cmpGenerated.dfDiffCm) < 0.2)
  }

  @Test
  fun testDensityScalingAdjustsSinkageAndTrim() {
    val sw = TrimmingProject.createMpFortuneTrimmingProject().copy(waterDensity = 1.025)
    val fw = sw.copy(waterDensity = 1.000)
    val solSw = TrimmingCalculator.solveForMethod(sw, TrimmingMethod.LCF_HYDROSTATIC)
    val solFw = TrimmingCalculator.solveForMethod(fw, TrimmingMethod.LCF_HYDROSTATIC)
    // Fresh water (lower density) produces deeper sinkage than seawater
    assertTrue(solFw.newMeanDraftMeters > solSw.newMeanDraftMeters)
  }

  @Test
  fun testTrimmingExcelXlsxRoundTrip_forTrimTableAndHydrostatics() {
    val mp = TrimmingProject.createMpFortuneTrimmingProject()
    val holdNos = mp.holds.map { it.holdNo }

    // Trim Table .xlsx roundtrip
    val tableOut = ByteArrayOutputStream()
    TrimmingExcelCodec.exportTrimTableToXlsx(mp.trimTableRows, holdNos, mp.vesselName, tableOut)
    val (parsedRows, parsedHolds) = TrimmingExcelCodec.importTrimTableFromBytes(
      tableOut.toByteArray(),
      holdNos,
      "MP_Fortune_TrimTable.xlsx"
    ).getOrThrow()
    assertEquals(mp.trimTableRows.size, parsedRows.size)
    assertEquals(5, parsedHolds.size)
    assertEquals(mp.trimTableRows[1].draftMeters, parsedRows[1].draftMeters, 1e-4)
    assertEquals(
      mp.trimTableRows[1].holdEffects[1]!!.fwdCmPer100Mt,
      parsedRows[1].holdEffects[1]!!.fwdCmPer100Mt,
      1e-3
    )

    // Hydrostatic .xlsx roundtrip
    val hydroOut = ByteArrayOutputStream()
    TrimmingExcelCodec.exportTrimHydroToXlsx(mp.hydroRows, mp.vesselName, hydroOut)
    val parsedHydro = TrimmingExcelCodec.importTrimHydroFromBytes(
      hydroOut.toByteArray(),
      "MP_Fortune_Hydro.xlsx"
    ).getOrThrow()
    assertEquals(mp.hydroRows.size, parsedHydro.size)
    assertEquals(mp.hydroRows.first().tpc, parsedHydro.first().tpc, 1e-3)
    assertEquals(mp.hydroRows.last().lcfInput, parsedHydro.last().lcfInput, 1e-3)
  }

  @Test
  fun testExternalProjectImportCodec_parsesCsvAndJson() {
    val sampleCsv = TrimmingProjectCodec.sampleImportSnippet()
    val csvParsed = TrimmingProjectCodec.parseExternalProject(sampleCsv).getOrThrow()
    assertEquals(3, csvParsed.importedHoldCount)
    assertEquals(118.0, csvParsed.project.lbp, 1e-4)
    assertEquals(22.5, csvParsed.project.tpc, 1e-4)

    val mp = TrimmingProject.createMpFortuneTrimmingProject()
    val jsonStr = TrimmingProjectCodec.toJsonString(mp)
    val jsonParsed = TrimmingProjectCodec.parseExternalProject(jsonStr).getOrThrow()
    assertEquals("JSON", jsonParsed.formatDetected)
    assertEquals(5, jsonParsed.importedHoldCount)
    assertEquals(mp.trimTableRows.size, jsonParsed.project.trimTableRows.size)
    assertEquals(mp.hydroRows.size, jsonParsed.project.hydroRows.size)
    assertEquals(mp.dfPort, jsonParsed.project.dfPort, 1e-4)
  }

  @Test
  fun testBuildProjectFromVessel_extractsHoldsAndHydrostaticsWithSignConversion() {
    val vessel = Vessel(
      id = "v-sup",
      name = "MV PACIFIC HORIZON",
      lbp = 182.5,
      hydrostaticRows = SampleVesselPresets.supramaxHydrostaticRows(),
      cargoHolds = SampleVesselPresets.supramaxCargoHolds()
    )
    val built = TrimmingCalculator.buildProjectFromVessel(
      vessel = vessel,
      meanDraft = 8.0,
      includeAllHolds = false,
      targetSignMode = LongitudinalSignMode.MIDSHIP_PLUS_AFT
    )
    assertEquals(3, built.holds.size)
    assertEquals(182.5, built.lbp, 1e-4)
    assertEquals(56.9, built.tpc, 1e-2)
    assertEquals(-0.45, built.lcfInput, 1e-3)
    assertEquals(746.0, built.mtc, 1e-2)
    // Verify Ship Data hold LCGs from SampleVesselPresets.supramaxCargoHolds() are used directly
    assertEquals(-65.70, built.holds[0].lcgInput, 1e-2)
    assertEquals(-36.50, built.holds[1].lcgInput, 1e-2)
    assertEquals(-7.30, built.holds[2].lcgInput, 1e-2)
    assertTrue(built.trimTableRows.isNotEmpty())
    assertTrue(built.hydroRows.isNotEmpty())
  }

  @Test
  fun testShipDataHydrostaticsAndHoldLcgSyncBidirectional() {
    val vessel = Vessel(
      id = "v-mp",
      name = "M.V. MP FORTUNE",
      lbp = 160.50,
      stdDensity = 1.025,
      hydrostaticRows = SampleVesselPresets.mpFortuneHydrostaticRows(),
      cargoHolds = SampleVesselPresets.mpFortuneCargoHolds()
    )
    val project = TrimmingCalculator.buildProjectFromVessel(
      vessel = vessel,
      meanDraft = 9.0,
      includeAllHolds = true,
      targetSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD
    ).copy(remainingCargoMt = 1500.0, targetTrimMeters = 0.0)

    // +Fwd convention flips MIDSHIP_PLUS_AFT hold LCGs cleanly
    assertEquals(5, project.holds.size)
    assertEquals(62.80, project.holds[0].lcgInput, 1e-2)
    assertEquals(-54.00, project.holds[4].lcgInput, 1e-2)
    assertEquals(vessel.hydrostaticRows.size, project.hydroRows.size)

    // Edit Ship Data hold LCG & hydrostatic MTC -> syncProjectWithVessel pulls updates without wiping remainingCargoMt
    val updatedVessel = vessel.copy(
      cargoHolds = vessel.cargoHolds.map { if (it.holdNo == 1) it.copy(lcgMeters = -63.50) else it },
      hydrostaticRows = vessel.hydrostaticRows.map { if (it.draft == 9.0) it.copy(mtc = 540.0) else it }
    )
    val synced = TrimmingCalculator.syncProjectWithVessel(project, updatedVessel, rebuildTrimTable = true)
    assertEquals(1500.0, synced.remainingCargoMt, 1e-4)
    assertEquals(63.50, synced.holds.first().lcgInput, 1e-2)
    assertEquals(540.0, synced.mtc, 1e-2)

    // Edit inside Trimming -> applyProjectDataToVessel preserves Grain/Bale/Area/Tanktop while updating LCG
    val editedInTrim = synced.copy(
      holds = synced.holds.map { if (it.holdNo == 5) it.copy(lcgInput = -55.25) else it }
    )
    val mirroredBack = TrimmingCalculator.applyProjectDataToVessel(editedInTrim, updatedVessel)
    val hold5 = mirroredBack.cargoHolds.first { it.holdNo == 5 }
    assertEquals(55.25, hold5.lcgMeters, 1e-2)
    assertEquals(8190.0, hold5.grainVolumeM3, 1e-2)
    assertEquals(7820.0, hold5.baleVolumeM3, 1e-2)
    assertEquals(305.0, hold5.tanktopAreaM2, 1e-2)
    assertEquals(16.5, hold5.maxTanktopStrengthMtPerM2, 1e-2)
  }
}
