package com.example

import com.example.domain.ShipDataPackageCodec
import com.example.model.CargoHoldSpec
import com.example.model.DraftMarkOption
import com.example.model.DraftMarkRules
import com.example.model.DraftMarkStep
import com.example.model.HydrostaticRow
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class ShipDataPackageCodecTest {

  private fun sampleVessel(name: String, imo: String, lbp: Double): Vessel = Vessel(
    id = "existing-local-id-$imo",
    name = name,
    imoNumber = imo,
    callSign = "3WAB",
    flag = "Vietnam",
    lbp = lbp,
    breadth = 32.26,
    lightShip = 8450.5,
    dwt = 56800.0,
    stdDensity = 1.025,
    fwdMarkDist = 1.85,
    midMarkDist = -0.25,
    aftMarkDist = 2.40,
    activeMarkOptionIndex = 0,
    draftMarkOptions = listOf(
      DraftMarkOption(code = "OPT-1", label = "Standard", fwd = 1.85, mid = -0.25, aft = 2.40)
    ),
    markRules = DraftMarkRules(
      fwdSteps = listOf(
        DraftMarkStep(fromDraft = 0.0, markDist = 1.85, strictGreater = false),
        DraftMarkStep(fromDraft = 9.5, markDist = 2.15, strictGreater = true)
      ),
      midSteps = listOf(DraftMarkStep(fromDraft = 0.0, markDist = -0.25, strictGreater = false)),
      aftSteps = listOf(DraftMarkStep(fromDraft = 0.0, markDist = 2.40, strictGreater = false))
    ),
    seasonalDrafts = SeasonalLoadLineDrafts(
      tropicalFresh = 12.70,
      fresh = 12.45,
      tropical = 12.45,
      summer = 12.20,
      winter = 11.95,
      wna = 11.90
    ),
    cargoHolds = listOf(
      CargoHoldSpec(
        holdNo = 1,
        name = "Hold 1 \"Fwd\"",
        grainVolumeM3 = 12500.5,
        baleVolumeM3 = 11900.0,
        tanktopAreaM2 = 420.5,
        maxTanktopStrengthMtPerM2 = 22.0,
        lcgMeters = -58.4
      ),
      CargoHoldSpec(
        holdNo = 2,
        name = "Hold 2",
        grainVolumeM3 = 14800.0,
        baleVolumeM3 = 14200.0,
        tanktopAreaM2 = 510.0,
        maxTanktopStrengthMtPerM2 = 20.5,
        lcgMeters = -26.2
      )
    ),
    hydrostaticRows = listOf(
      HydrostaticRow(draft = 4.0, displacement = 18200.0, tpc = 48.5, lcf = -1.20, mtc = 610.0),
      HydrostaticRow(draft = 8.0, displacement = 40500.0, tpc = 56.2, lcf = 0.45, mtc = 735.0),
      HydrostaticRow(draft = 12.0, displacement = 65100.0, tpc = 60.4, lcf = 1.65, mtc = 845.0)
    )
  )

  @Test
  fun singleVesselExportAndImport_preservesFullShipDataAndClearsLocalId() {
    val original = sampleVessel("MV \"PACIFIC\" STAR\\01", "9482103", 182.5)
    val bytes = ShipDataPackageCodec.exportToBytes(listOf(original), exportedAtMillis = 123456789L)
    val restoredList = ShipDataPackageCodec.importFromBytes(bytes).getOrThrow()

    assertEquals(1, restoredList.size)
    val restored = restoredList.first()

    // Imported vessel gets blank id so saving on another device never overwrites an existing ship
    assertEquals("", restored.id)
    assertEquals(original.name, restored.name)
    assertEquals(original.imoNumber, restored.imoNumber)
    assertEquals(original.callSign, restored.callSign)
    assertEquals(original.flag, restored.flag)
    assertEquals(original.lbp, restored.lbp, 1e-6)
    assertEquals(original.breadth, restored.breadth, 1e-6)
    assertEquals(original.lightShip, restored.lightShip, 1e-6)
    assertEquals(original.dwt, restored.dwt, 1e-6)
    assertEquals(original.stdDensity, restored.stdDensity, 1e-6)
    assertEquals(original.fwdMarkDist, restored.fwdMarkDist, 1e-6)
    assertEquals(original.midMarkDist, restored.midMarkDist, 1e-6)
    assertEquals(original.aftMarkDist, restored.aftMarkDist, 1e-6)

    assertEquals(4, restored.draftMarkOptions.size)
    assertEquals("Standard", restored.draftMarkOptions.first().label)
    assertEquals(1.85, restored.draftMarkOptions.first().fwd, 1e-6)
    assertEquals(2, restored.markRules.fwdSteps.size)
    assertTrue(restored.markRules.fwdSteps[1].strictGreater)
    assertEquals(2.15, restored.markRules.fwdSteps[1].markDist, 1e-6)

    assertEquals(12.20, restored.seasonalDrafts.summer, 1e-6)
    assertEquals(11.90, restored.seasonalDrafts.wna, 1e-6)

    assertEquals(2, restored.cargoHolds.size)
    assertEquals("Hold 1 \"Fwd\"", restored.cargoHolds[0].name)
    assertEquals(-58.4, restored.cargoHolds[0].lcgMeters, 1e-6)

    assertEquals(3, restored.hydrostaticRows.size)
    assertEquals(65100.0, restored.hydrostaticRows[2].displacement, 1e-6)
    assertEquals(1.65, restored.hydrostaticRows[2].lcf, 1e-6)
  }

  @Test
  fun multiVesselFleetRoundTrip_withUtf8Bom_succeeds() {
    val fleet = listOf(
      sampleVessel("MV SUNRISE", "9111111", 171.5),
      sampleVessel("MV HORIZON", "9222222", 189.0)
    )
    val jsonWithBom = "\uFEFF" + ShipDataPackageCodec.exportToJsonString(fleet)
    val imported = ShipDataPackageCodec.importFromStream(
      ByteArrayInputStream(jsonWithBom.toByteArray(StandardCharsets.UTF_8))
    ).getOrThrow()

    assertEquals(2, imported.size)
    assertEquals("MV SUNRISE", imported[0].name)
    assertEquals("MV HORIZON", imported[1].name)
    assertEquals(189.0, imported[1].lbp, 1e-6)
  }

  @Test
  fun suggestedFileName_sanitizesVesselNameAndCountsFleet() {
    val one = sampleVessel("MV. MP / FORTUNE:01", "9510248", 171.5)
    assertEquals("MV._MP_FORTUNE_01_ShipData.json", ShipDataPackageCodec.suggestedFileName(listOf(one)))

    val two = listOf(one, sampleVessel("MV TWO", "9510249", 180.0))
    assertEquals("ShipData_2_Vessels.json", ShipDataPackageCodec.suggestedFileName(two))
  }

  @Test
  fun invalidOrEmptyFiles_failCleanly() {
    assertTrue(ShipDataPackageCodec.importFromJsonString("   ").isFailure)
    assertTrue(ShipDataPackageCodec.importFromJsonString("{not json}").isFailure)
    assertTrue(ShipDataPackageCodec.importFromJsonString("""{"format":"DRAFT_SURVEY_SHIP_DATA","vessels":[]}""").isFailure)
  }
}
