package com.example

import com.example.domain.DewPointCalculationResult
import com.example.domain.DewPointCalculator
import com.example.domain.OverallVentilationVerdict
import com.example.domain.PsychrometerType
import com.example.domain.RuleVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DewPointCalculatorTest {

  @Test
  fun psychrometrics_matchesStandardAdmiraltyValues() {
    val saturated = DewPointCalculator.computePsychrometrics(20.0, 20.0)!!
    assertEquals(100.0, saturated.relativeHumidityPct, 0.2)
    assertEquals(20.0, saturated.dewPointC, 0.1)

    // Dry 25°C, Wet 21°C -> standard Admiralty ~ 70% RH, DP ~ 19.1°C
    val standard = DewPointCalculator.computePsychrometrics(25.0, 21.0, PsychrometerType.ASPIRATED_WHIRLING)!!
    assertEquals(69.8, standard.relativeHumidityPct, 1.0)
    assertEquals(19.1, standard.dewPointC, 0.4)

    // Invalid wet > dry returns null
    assertNull(DewPointCalculator.computePsychrometrics(20.0, 21.0))
  }

  @Test
  fun evaluateVentilation_bothRulesPass_recommendsVentilate() {
    val res = DewPointCalculator.evaluateVentilation(
      holdDryC = 28.0,
      holdWetC = 24.5,
      outsideDryC = 21.0,
      outsideWetC = 17.5
    ) as DewPointCalculationResult.Success

    val eval = res.evaluation
    assertTrue(eval.dewPointDiffC >= 1.0)
    assertEquals(RuleVerdict.VENTILATE, eval.dewPointVerdict)
    assertEquals(7.0, eval.threeDegreeDiffC, 0.01)
    assertEquals(RuleVerdict.VENTILATE, eval.threeDegreeVerdict)
    assertEquals(OverallVentilationVerdict.VENTILATE_BOTH_PASS, eval.overallVerdict)
    assertFalse(eval.cargoSweatRisk)
    assertTrue(eval.shipSweatRisk) // outDry 21.0 <= holdDP ~22.9
  }

  @Test
  fun evaluateVentilation_warmHumidOutside_recommendsDoNotVentilateAndFlagsCargoSweat() {
    val res = DewPointCalculator.evaluateVentilation(
      holdDryC = 20.0,
      holdWetC = 16.0,
      outsideDryC = 29.0,
      outsideWetC = 26.0
    ) as DewPointCalculationResult.Success

    val eval = res.evaluation
    assertTrue(eval.dewPointDiffC < 0.0)
    assertEquals(RuleVerdict.DO_NOT_VENTILATE, eval.dewPointVerdict)
    assertEquals(RuleVerdict.DO_NOT_VENTILATE, eval.threeDegreeVerdict)
    assertEquals(OverallVentilationVerdict.DO_NOT_VENTILATE, eval.overallVerdict)
    assertTrue(eval.cargoSweatRisk)
  }

  @Test
  fun evaluateVentilation_dewPointPassesWhileThreeDegreeFails_returnsConditional() {
    val res = DewPointCalculator.evaluateVentilation(
      holdDryC = 24.0,
      holdWetC = 21.5,
      outsideDryC = 23.0,
      outsideWetC = 18.0
    ) as DewPointCalculationResult.Success

    val eval = res.evaluation
    assertEquals(RuleVerdict.VENTILATE, eval.dewPointVerdict)
    assertEquals(RuleVerdict.DO_NOT_VENTILATE, eval.threeDegreeVerdict)
    assertEquals(OverallVentilationVerdict.CONDITIONAL_REVIEW, eval.overallVerdict)
  }

  @Test
  fun evaluateVentilation_explicitCargoTempAppliedToThreeDegreeRule() {
    val res = DewPointCalculator.evaluateVentilation(
      holdDryC = 24.0,
      holdWetC = 21.5,
      outsideDryC = 23.5,
      outsideWetC = 18.5,
      explicitCargoTempC = 27.0
    ) as DewPointCalculationResult.Success

    val eval = res.evaluation
    assertTrue(eval.usedExplicitCargoTemp)
    assertEquals(3.5, eval.threeDegreeDiffC, 0.01)
    assertEquals(RuleVerdict.VENTILATE, eval.threeDegreeVerdict)
    assertEquals(OverallVentilationVerdict.VENTILATE_BOTH_PASS, eval.overallVerdict)
  }

  @Test
  fun evaluateVentilation_narrowMarginAndInvalidWetBulb_handledProperly() {
    val invalid = DewPointCalculator.evaluateVentilation(
      holdDryC = 20.0,
      holdWetC = 21.0,
      outsideDryC = 18.0,
      outsideWetC = 16.0
    )
    assertTrue(invalid is DewPointCalculationResult.Error)

    val narrow = DewPointCalculator.evaluateVentilation(
      holdDryC = 22.0,
      holdWetC = 20.0,
      outsideDryC = 21.5,
      outsideWetC = 19.3
    ) as DewPointCalculationResult.Success

    assertEquals(RuleVerdict.VENTILATE_NARROW_MARGIN, narrow.evaluation.dewPointVerdict)
    assertEquals(OverallVentilationVerdict.CONDITIONAL_REVIEW, narrow.evaluation.overallVerdict)
  }

  @Test
  fun determineVentilationMethod_handlesMultiHoldCasesAndRoomMapper() {
    val nineHoldInputs = listOf(
      28.0 to 24.5, // CH 1: both pass -> SURFACE_VENTILATION_RECOMMENDED
      23.5 to 20.5, // CH 2: DP passes (~19.0 vs ~15.4), 2.5C < 3C -> CONTROLLED_VENT_DP_ONLY
      20.0 to 15.0, // CH 3: DP fails (~11.7 vs ~15.4) -> KEEP_SEALED_NO_VENT
      27.0 to 24.0, // CH 4
      25.5 to 22.5, // CH 5
      22.0 to 20.0, // CH 6
      26.0 to 22.0, // CH 7
      21.0 to 19.0, // CH 8
      29.0 to 25.0  // CH 9
    )
    val methods = nineHoldInputs.map { (d, w) ->
      val res = DewPointCalculator.evaluateVentilation(d, w, 21.0, 17.5) as DewPointCalculationResult.Success
      DewPointCalculator.determineVentilationMethod(res.evaluation)
    }
    assertEquals(com.example.model.VentilationMethod.SURFACE_VENTILATION_RECOMMENDED, methods[0])
    assertEquals(com.example.model.VentilationMethod.CONTROLLED_VENT_DP_ONLY, methods[1])
    assertEquals(com.example.model.VentilationMethod.KEEP_SEALED_NO_VENT, methods[2])
    assertEquals(9, methods.size)
  }
}
