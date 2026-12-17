package com.example

import com.example.domain.InterpolationCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterpolationCalculatorTest {

  @Test
  fun solveSingle_standardInterpolationAndDescendingAndExtrapolation() {
    val mid = InterpolationCalculator.solveSingle(
      x1 = 8.40,
      x2 = 8.50,
      x = 8.46,
      t1 = 21450.0,
      t2 = 21790.0
    )
    assertNotNull(mid)
    assertEquals(0.6, mid!!.ratioX, 1e-6)
    assertEquals(21654.0, mid.answer, 1e-4)
    assertFalse(mid.isExtrapolated)

    // Descending X range (X1 > X2)
    val desc = InterpolationCalculator.solveSingle(
      x1 = 10.0,
      x2 = 8.0,
      x = 9.5,
      t1 = 26000.0,
      t2 = 20000.0
    )
    assertNotNull(desc)
    assertEquals(0.25, desc!!.ratioX, 1e-6)
    assertEquals(24500.0, desc.answer, 1e-4)
    assertFalse(desc.isExtrapolated)

    // Extrapolation outside bounds
    val extrap = InterpolationCalculator.solveSingle(
      x1 = 8.0,
      x2 = 9.0,
      x = 9.2,
      t1 = 100.0,
      t2 = 200.0
    )
    assertNotNull(extrap)
    assertEquals(220.0, extrap!!.answer, 1e-6)
    assertTrue(extrap.isExtrapolated)
  }

  @Test
  fun solveSingle_zeroSpanReturnsNull() {
    val res = InterpolationCalculator.solveSingle(
      x1 = 8.5,
      x2 = 8.5,
      x = 8.5,
      t1 = 100.0,
      t2 = 200.0
    )
    assertNull(res)
  }

  @Test
  fun solveDouble_bilinearTableWithNegativeTrim() {
    // Hydrostatic/Trimming 2D example:
    // X = Draft (8.0 to 9.0, target 8.3 -> ratioX = 0.3)
    // Y = Trim (-1.0 to 0.0, target -0.4 -> ratioY = 0.6)
    val res = InterpolationCalculator.solveDouble(
      x1 = 8.0,
      x2 = 9.0,
      x = 8.3,
      y1 = -1.0,
      y2 = 0.0,
      y = -0.4,
      tv11 = 18240.0,
      tv12 = 21180.0,
      tv21 = 18520.0,
      tv22 = 21500.0
    )
    assertNotNull(res)
    // interpAtY1 = 18240 + 0.3 * (21180 - 18240) = 19122.0
    // interpAtY2 = 18520 + 0.3 * (21500 - 18520) = 19414.0
    // result = 19122 + 0.6 * (19414 - 19122) = 19297.2
    assertEquals(0.3, res!!.ratioX, 1e-6)
    assertEquals(0.6, res.ratioY, 1e-6)
    assertEquals(19122.0, res.interpAtY1, 1e-4)
    assertEquals(19414.0, res.interpAtY2, 1e-4)
    assertEquals(19297.2, res.result, 1e-4)
    assertFalse(res.isExtrapolated)
  }

  @Test
  fun solveDouble_descendingAxesExtrapolationAndZeroSpan() {
    val descExtrap = InterpolationCalculator.solveDouble(
      x1 = 20.0,
      x2 = 10.0,
      x = 15.0,
      y1 = 4.0,
      y2 = 2.0,
      y = 1.0, // outside [2, 4]
      tv11 = 100.0,
      tv12 = 200.0,
      tv21 = 300.0,
      tv22 = 400.0
    )
    assertNotNull(descExtrap)
    assertFalse(descExtrap!!.isExtrapolatedX)
    assertTrue(descExtrap.isExtrapolatedY)
    assertTrue(descExtrap.isExtrapolated)
    // interpAtY1 = 150, interpAtY2 = 350, ratioY = (1 - 4) / (2 - 4) = 1.5 -> 150 + 1.5*200 = 450
    assertEquals(450.0, descExtrap.result, 1e-4)

    val zeroSpanX = InterpolationCalculator.solveDouble(
      x1 = 5.0, x2 = 5.0, x = 5.0,
      y1 = 1.0, y2 = 2.0, y = 1.5,
      tv11 = 1.0, tv12 = 2.0, tv21 = 3.0, tv22 = 4.0
    )
    assertNull(zeroSpanX)

    val zeroSpanY = InterpolationCalculator.solveDouble(
      x1 = 1.0, x2 = 2.0, x = 1.5,
      y1 = 3.0, y2 = 3.0, y = 3.0,
      tv11 = 1.0, tv12 = 2.0, tv21 = 3.0, tv22 = 4.0
    )
    assertNull(zeroSpanY)
  }
}
