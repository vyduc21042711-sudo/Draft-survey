package com.example

import com.example.domain.CheckListDraftCalculator
import com.example.domain.KnownSideMode
import com.example.domain.ListSide
import com.example.domain.OppositeDraftListUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.tan

class CheckListDraftCalculatorTest {

  @Test
  fun testCalculateListAngle_starboardAndPort() {
    val stbdRes = CheckListDraftCalculator.calculateListAngle(
      portMidDraft = 2.5,
      stbdMidDraft = 5.6,
      breadth = 32.0
    )
    assertEquals(ListSide.STARBOARD, stbdRes.listSide)
    assertEquals(3.1, stbdRes.absDiffMeters, 1e-4)
    assertEquals(5.533, stbdRes.degrees, 0.002)

    val portRes = CheckListDraftCalculator.calculateListAngle(
      portMidDraft = 8.75,
      stbdMidDraft = 8.50,
      breadth = 28.0
    )
    assertEquals(ListSide.PORT, portRes.listSide)
    assertEquals(0.25, portRes.absDiffMeters, 1e-4)
    assertEquals(25.0, portRes.absDiffCm, 1e-2)
    assertEquals(0.512, portRes.degrees, 0.002)

    val evenRes = CheckListDraftCalculator.calculateListAngle(
      portMidDraft = 8.50,
      stbdMidDraft = 8.50,
      breadth = 32.0
    )
    assertEquals(ListSide.EVEN, evenRes.listSide)
    assertEquals(0.0, evenRes.degrees, 1e-6)
  }

  @Test
  fun testCalculateListHeight_matchesHalfDegreeAt27mBreadth() {
    val res = CheckListDraftCalculator.calculateListHeight(
      heelDegrees = 0.5,
      breadth = 27.0,
      listSide = ListSide.PORT
    )
    assertEquals(ListSide.PORT, res.listSide)
    assertEquals(0.2356, res.absDiffMeters, 0.0005)
    assertEquals(23.56, res.absDiffCm, 0.05)
    assertEquals(0.1178, res.halfBreadthDeltaMeters, 0.0005)
  }

  @Test
  fun testCalculateSixDraftsFromList_knownPortAndKnownStbd() {
    val expectedDiff = 32.0 * tan(Math.toRadians(0.5)) // ~0.27926 m

    // Case 1: List to Starboard, known Port drafts -> Stbd = Port + diff
    val stbdListRes = CheckListDraftCalculator.calculateSixDraftsFromList(
      breadth = 32.0,
      listValue = 0.5,
      listValueUnit = OppositeDraftListUnit.DEGREES,
      listSide = ListSide.STARBOARD,
      fwdKnownDraft = 8.400,
      fwdKnownSide = KnownSideMode.PORT,
      midKnownDraft = 8.500,
      midKnownSide = KnownSideMode.PORT,
      aftKnownDraft = 8.600,
      aftKnownSide = KnownSideMode.PORT
    )
    assertFalse(stbdListRes.hasNegativeCalculatedDraft)
    assertEquals(8.400, stbdListRes.drafts.fwdPort, 1e-4)
    assertEquals(8.400 + expectedDiff, stbdListRes.drafts.fwdStbd, 1e-4)
    assertEquals(8.500 + expectedDiff, stbdListRes.drafts.midStbd, 1e-4)
    assertEquals(8.600 + expectedDiff, stbdListRes.drafts.aftStbd, 1e-4)
    assertEquals(0.200, stbdListRes.observedTrim!!, 1e-4)

    // Case 2: List to Port, known Starboard drafts -> Port = Stbd + diff
    val portListRes = CheckListDraftCalculator.calculateSixDraftsFromList(
      breadth = 32.0,
      listValue = 0.5,
      listValueUnit = OppositeDraftListUnit.DEGREES,
      listSide = ListSide.PORT,
      fwdKnownDraft = 8.400,
      fwdKnownSide = KnownSideMode.STARBOARD,
      midKnownDraft = 8.500,
      midKnownSide = KnownSideMode.STARBOARD,
      aftKnownDraft = 8.600,
      aftKnownSide = KnownSideMode.STARBOARD
    )
    assertEquals(8.400 + expectedDiff, portListRes.drafts.fwdPort, 1e-4)
    assertEquals(8.400, portListRes.drafts.fwdStbd, 1e-4)
    assertEquals(8.500 + expectedDiff, portListRes.drafts.midPort, 1e-4)
    assertEquals(8.600 + expectedDiff, portListRes.drafts.aftPort, 1e-4)
  }

  @Test
  fun testCalculateSixDraftsFromList_mixedStationsAndCmInputAndClampNegative() {
    val mixed = CheckListDraftCalculator.calculateSixDraftsFromList(
      breadth = 30.0,
      listValue = 30.0, // 30 cm = 0.30 m
      listValueUnit = OppositeDraftListUnit.CENTIMETERS,
      listSide = ListSide.STARBOARD,
      fwdKnownDraft = 9.00,
      fwdKnownSide = KnownSideMode.PORT,      // -> Fwd Stbd = 9.30
      midKnownDraft = 9.45,
      midKnownSide = KnownSideMode.STARBOARD, // -> Mid Port = 9.15
      aftKnownDraft = 9.30,
      aftKnownSide = KnownSideMode.PORT       // -> Aft Stbd = 9.60
    )
    assertEquals(0.30, mixed.mid.absDiffMeters, 1e-6)
    assertEquals(9.30, mixed.drafts.fwdStbd, 1e-4)
    assertEquals(9.15, mixed.drafts.midPort, 1e-4)
    assertEquals(9.60, mixed.drafts.aftStbd, 1e-4)

    // Negative clamp safety when known Port draft < diff on Port list
    val clamped = CheckListDraftCalculator.calculateSixDraftsFromList(
      breadth = 30.0,
      listValue = 1.0, // 1.0 m diff
      listValueUnit = OppositeDraftListUnit.METERS,
      listSide = ListSide.PORT,
      fwdKnownDraft = 0.4, // Stbd would be -0.6 -> clamped to 0.0
      fwdKnownSide = KnownSideMode.PORT,
      midKnownDraft = 2.0,
      midKnownSide = KnownSideMode.PORT,
      aftKnownDraft = 2.0,
      aftKnownSide = KnownSideMode.PORT
    )
    assertTrue(clamped.hasNegativeCalculatedDraft)
    assertEquals(0.0, clamped.drafts.fwdStbd, 1e-6)
  }

  @Test
  fun testCalculateSixDraftsFromList_differentFwdMidAftBreadthsAndPartialStations() {
    val tanHalfDeg = tan(Math.toRadians(0.5))
    // Fwd B = 16 m, Mid B = 32 m, Aft B = 22 m under 0.5 deg Starboard list
    val res = CheckListDraftCalculator.calculateSixDraftsFromList(
      fwdBreadth = 16.0,
      midBreadth = 32.0,
      aftBreadth = 22.0,
      listValue = 0.5,
      listValueUnit = OppositeDraftListUnit.DEGREES,
      listSide = ListSide.STARBOARD,
      fwdKnownDraft = 8.400,
      fwdKnownSide = KnownSideMode.PORT,
      midKnownDraft = 8.500,
      midKnownSide = KnownSideMode.PORT,
      aftKnownDraft = 8.600,
      aftKnownSide = KnownSideMode.PORT
    )

    assertEquals(16.0 * tanHalfDeg, res.fwd.absDiffMeters, 1e-5)
    assertEquals(32.0 * tanHalfDeg, res.mid.absDiffMeters, 1e-5)
    assertEquals(22.0 * tanHalfDeg, res.aft.absDiffMeters, 1e-5)

    assertEquals(8.400 + 16.0 * tanHalfDeg, res.fwd.stbdDraft, 1e-4)
    assertEquals(8.500 + 32.0 * tanHalfDeg, res.mid.stbdDraft, 1e-4)
    assertEquals(8.600 + 22.0 * tanHalfDeg, res.aft.stbdDraft, 1e-4)

    // Partial input (only Fwd known, Mid/Aft omitted) + Mid cm input scaled by B_fwd / B_mid
    val partialCm = CheckListDraftCalculator.calculateSixDraftsFromList(
      fwdBreadth = 16.0,
      midBreadth = 32.0,
      aftBreadth = 22.0,
      listValue = 32.0, // 32 cm difference at Midships -> 16 cm at Fwd (half breadth)
      listValueUnit = OppositeDraftListUnit.CENTIMETERS,
      listSide = ListSide.PORT,
      fwdKnownDraft = 8.200,
      fwdKnownSide = KnownSideMode.STARBOARD, // List Port -> Port = Stbd + 0.16
      midKnownDraft = null,
      midKnownSide = KnownSideMode.PORT,
      aftKnownDraft = null,
      aftKnownSide = KnownSideMode.PORT
    )
    assertTrue(partialCm.fwd.hasKnownDraft)
    assertFalse(partialCm.mid.hasKnownDraft)
    assertFalse(partialCm.aft.hasKnownDraft)
    assertEquals(0.16, partialCm.fwd.absDiffMeters, 1e-4)
    assertEquals(8.360, partialCm.fwd.portDraft, 1e-4)
    assertNull(partialCm.quarterMean)
  }
}
