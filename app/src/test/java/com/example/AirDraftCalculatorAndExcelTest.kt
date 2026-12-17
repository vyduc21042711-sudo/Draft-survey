package com.example

import com.example.data.local.AppLanguage
import com.example.domain.AirDraftCalculator
import com.example.domain.AirDraftExcelCodec
import com.example.domain.AirDraftSurveyStage
import com.example.model.AirDraftHatchInput
import com.example.model.AirDraftSavedRun
import com.example.model.CargoHoldSpec
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.SampleVesselPresets
import com.example.model.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class AirDraftCalculatorAndExcelTest {

  @Test
  fun testFromFpAndHatchAirDraft_matchesMorningOrchidGeometry() {
    val lbp = 160.40
    val hatches = listOf(
      AirDraftHatchInput(1, "Hatch 1", -60.89, 22.50),
      AirDraftHatchInput(2, "Hatch 2", -37.00, 22.50),
      AirDraftHatchInput(3, "Hatch 3", -9.87, 22.50),
      AirDraftHatchInput(4, "Hatch 4", 17.37, 22.50),
      AirDraftHatchInput(5, "Hatch 5", 43.79, 22.50),
    )

    val result = AirDraftCalculator.calculate(
      vesselName = "MORNING ORCHID",
      lbp = lbp,
      fwdDraftM = 6.00,
      aftDraftM = 8.00, // Trim = +2.00 m by stern -> Hatch 1 has lowest draft and highest Air Draft
      hatches = hatches
    )

    assertEquals(2.00, result.trimMeters!!, 1e-6)
    assertEquals(19.31, result.hatches[0].fromFpMeters, 1e-2)
    assertEquals(43.20, result.hatches[1].fromFpMeters, 1e-2)
    assertEquals(70.33, result.hatches[2].fromFpMeters, 1e-2)
    assertEquals(97.57, result.hatches[3].fromFpMeters, 1e-2)
    assertEquals(123.99, result.hatches[4].fromFpMeters, 1e-2)

    val expectedDraft1 = 6.00 + 2.00 * (19.31 / 160.40)
    assertEquals(expectedDraft1, result.hatches[0].draftAtHatchM!!, 1e-4)
    assertEquals(22.50 - expectedDraft1, result.hatches[0].airDraftM!!, 1e-4)
    assertEquals(1, result.highestHatch?.holdNo)
    assertTrue(result.hatches[0].isHighestPoint)
  }

  @Test
  fun testExtractPerpendicularDraftsFromSurveyStage() {
    val vessel = Vessel(
      id = "v1",
      name = "MV TEST",
      lbp = 180.0,
      fwdMarkDist = 1.5,
      midMarkDist = 0.0,
      aftMarkDist = 2.0,
      hydrostaticRows = SampleVesselPresets.supramaxHydrostaticRows(),
      cargoHolds = listOf(CargoHoldSpec(holdNo = 1, lcgMeters = -50.0))
    )
    val survey = DraftSurvey(
      id = "s1",
      vesselId = vessel.id,
      initialStage = DraftStageData(
        fwdPort = 5.20,
        fwdStbd = 5.20,
        midPort = 5.60,
        midStbd = 5.60,
        aftPort = 6.00,
        aftStbd = 6.00
      )
    )
    val extracted = AirDraftCalculator.extractPerpendicularDrafts(vessel, survey, AirDraftSurveyStage.INITIAL)
    assertNotNull(extracted)
    // Trim = 0.80 over LBM = 176.5 -> Fwd corrected slightly < 5.20, Aft corrected slightly > 6.00
    assertTrue(extracted!!.first < 5.20)
    assertTrue(extracted.second > 6.00)
  }

  @Test
  fun testMultiRunExcelExport_containsMultipleRunsInSingleWorkbook() {
    val lbp = 160.40
    val r1Calc = AirDraftCalculator.calculate(
      "MORNING ORCHID", lbp, 5.50, 7.10,
      listOf(
        AirDraftHatchInput(1, "Hatch 1", -60.89, 22.0),
        AirDraftHatchInput(2, "Hatch 2", -37.00, 22.0)
      )
    )
    val r2Calc = AirDraftCalculator.calculate(
      "MORNING ORCHID", lbp, 8.20, 9.00,
      listOf(
        AirDraftHatchInput(1, "Hatch 1", -60.89, 22.0),
        AirDraftHatchInput(2, "Hatch 2", -37.00, 22.0)
      )
    )
    val run1 = AirDraftSavedRun(
      id = "r1",
      vesselId = "v1",
      vesselName = "MORNING ORCHID",
      runLabel = "Initial Arrival",
      stageTag = "INITIAL",
      lbp = lbp,
      fwdDraftM = 5.50,
      aftDraftM = 7.10,
      trimMeters = r1Calc.trimMeters ?: 0.0,
      highestHoldNo = r1Calc.highestHatch?.holdNo,
      highestHatchName = r1Calc.highestHatch?.name ?: "",
      highestAirDraftM = r1Calc.highestHatch?.airDraftM,
      hatches = r1Calc.hatches,
      createdAtMillis = 1_700_000_000_000L
    )
    val run2 = AirDraftSavedRun(
      id = "r2",
      vesselId = "v1",
      vesselName = "MORNING ORCHID",
      runLabel = "Interim Shifting",
      stageTag = "INTERIM",
      lbp = lbp,
      fwdDraftM = 8.20,
      aftDraftM = 9.00,
      trimMeters = r2Calc.trimMeters ?: 0.0,
      highestHoldNo = r2Calc.highestHatch?.holdNo,
      highestHatchName = r2Calc.highestHatch?.name ?: "",
      highestAirDraftM = r2Calc.highestHatch?.airDraftM,
      hatches = r2Calc.hatches,
      createdAtMillis = 1_700_000_100_000L
    )

    val xlsxBytes = AirDraftExcelCodec.exportRunsToXlsxBytes(listOf(run1, run2), AppLanguage.ENGLISH)
    assertTrue(xlsxBytes.size > 500)

    val entries = mutableMapOf<String, String>()
    ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zip ->
      var e = zip.nextEntry
      while (e != null) {
        entries[e.name] = zip.readBytes().toString(StandardCharsets.UTF_8)
        e = zip.nextEntry
      }
    }

    assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
    assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
    val sheet1 = entries.getValue("xl/worksheets/sheet1.xml")
    val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
    assertTrue(sheet1.contains("Initial Arrival"))
    assertTrue(sheet1.contains("Interim Shifting"))
    assertTrue(sheet2.contains("Initial Arrival"))
    assertTrue(sheet2.contains("Interim Shifting"))
    assertTrue(sheet2.contains("Hatch 1"))
    assertTrue(sheet2.contains("Hatch 2"))
  }
}
