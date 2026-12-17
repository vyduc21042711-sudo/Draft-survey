package com.example.domain

import kotlin.math.exp
import kotlin.math.ln

enum class PsychrometerType(
  val coeffA: Double,
  val labelVi: String,
  val labelEn: String
) {
  ASPIRATED_WHIRLING(
    coeffA = 0.00066,
    labelVi = "Quạt gió / Whirling",
    labelEn = "Whirling / Aspirated"
  ),
  STATIC_SCREEN(
    coeffA = 0.00080,
    labelVi = "Tĩnh / Hộp gỗ",
    labelEn = "Static Screen"
  )
}

enum class RuleVerdict {
  VENTILATE,
  VENTILATE_NARROW_MARGIN,
  DO_NOT_VENTILATE
}

enum class OverallVentilationVerdict {
  VENTILATE_BOTH_PASS,
  CONDITIONAL_REVIEW,
  DO_NOT_VENTILATE
}

data class AirPsychrometrics(
  val dryBulbC: Double,
  val wetBulbC: Double,
  val dewPointC: Double,
  val relativeHumidityPct: Double,
  val vapourPressureHpa: Double,
  val absoluteHumidityGPerM3: Double
)

data class VentilationEvaluation(
  val holdAir: AirPsychrometrics,
  val outsideAir: AirPsychrometrics,
  val cargoTempReferenceC: Double,
  val usedExplicitCargoTemp: Boolean,
  val dewPointDiffC: Double, // DP_hold - DP_out (> 0 means outside air is drier)
  val dewPointVerdict: RuleVerdict,
  val threeDegreeDiffC: Double, // T_ref - T_dry_out (>= 3.0 means outside air is >= 3C cooler)
  val threeDegreeVerdict: RuleVerdict,
  val overallVerdict: OverallVentilationVerdict,
  val cargoSweatRisk: Boolean, // DP_out >= T_ref
  val shipSweatRisk: Boolean   // T_dry_out <= DP_hold
)

sealed class DewPointCalculationResult {
  data class Success(val evaluation: VentilationEvaluation) : DewPointCalculationResult()
  data class Error(val messageVi: String, val messageEn: String) : DewPointCalculationResult()
}

object DewPointCalculator {

  private const val STANDARD_PRESSURE_HPA = 1013.25
  private const val MAGNUS_C1 = 6.112
  private const val MAGNUS_A = 17.62
  private const val MAGNUS_B = 243.12

  /**
   * Computes saturation vapour pressure (hPa) using WMO Magnus-Tetens formulation.
   */
  fun saturationVapourPressureHpa(tempC: Double): Double {
    return MAGNUS_C1 * exp((MAGNUS_A * tempC) / (MAGNUS_B + tempC))
  }

  /**
   * Computes psychrometric air state from Dry Bulb & Wet Bulb readings (°C).
   * Returns null if wetBulbC > dryBulbC (physically invalid).
   */
  fun computePsychrometrics(
    dryBulbC: Double,
    wetBulbC: Double,
    psychrometerType: PsychrometerType = PsychrometerType.ASPIRATED_WHIRLING,
    pressureHpa: Double = STANDARD_PRESSURE_HPA
  ): AirPsychrometrics? {
    if (!dryBulbC.isFinite() || !wetBulbC.isFinite()) return null
    if (wetBulbC > dryBulbC + 1e-9) return null

    val clampedWet = wetBulbC.coerceAtMost(dryBulbC)
    val esDry = saturationVapourPressureHpa(dryBulbC)
    val esWet = saturationVapourPressureHpa(clampedWet)

    // Ferrel / Assmann psychrometric correction factor
    val aFactor = psychrometerType.coeffA * (1.0 + 0.00115 * clampedWet)
    val actualVapourPressure = (esWet - aFactor * pressureHpa * (dryBulbC - clampedWet))
      .coerceAtLeast(0.05)

    val relativeHumidity = ((actualVapourPressure / esDry) * 100.0).coerceIn(0.5, 100.0)

    val gamma = ln(actualVapourPressure / MAGNUS_C1)
    val dewPoint = (MAGNUS_B * gamma) / (MAGNUS_A - gamma)

    // Absolute humidity (g/m^3) = 216.7 * e(hPa) / T(K)
    val tempKelvin = (dryBulbC + 273.15).coerceAtLeast(1.0)
    val absoluteHumidity = (216.7 * actualVapourPressure) / tempKelvin

    return AirPsychrometrics(
      dryBulbC = dryBulbC,
      wetBulbC = clampedWet,
      dewPointC = dewPoint,
      relativeHumidityPct = relativeHumidity,
      vapourPressureHpa = actualVapourPressure,
      absoluteHumidityGPerM3 = absoluteHumidity
    )
  }

  /**
   * Evaluates cargo hold ventilation according to both maritime rules:
   * 1) Dew Point Rule: Ventilate if Outside Dew Point < Hold Dew Point
   *    (flags narrow margin if 0 < DP_hold - DP_out < 1.0°C).
   * 2) Three-Degree Rule: Ventilate if Outside Dry Bulb <= Reference Temp - 3.0°C
   *    (Reference Temp = Cargo Temp if provided, otherwise Hold Dry Bulb).
   */
  fun evaluateVentilation(
    holdDryC: Double,
    holdWetC: Double,
    outsideDryC: Double,
    outsideWetC: Double,
    explicitCargoTempC: Double? = null,
    psychrometerType: PsychrometerType = PsychrometerType.ASPIRATED_WHIRLING
  ): DewPointCalculationResult {
    if (holdDryC < -40.0 || holdDryC > 80.0 || outsideDryC < -40.0 || outsideDryC > 80.0) {
      return DewPointCalculationResult.Error(
        messageVi = "Nhiệt độ nằm ngoài dải đo hợp lệ (-40°C đến 80°C).",
        messageEn = "Temperature is outside valid maritime range (-40°C to 80°C)."
      )
    }
    if (holdWetC > holdDryC) {
      return DewPointCalculationResult.Error(
        messageVi = "Trong hầm: Nhiệt độ ướt ($holdWetC°C) không thể lớn hơn nhiệt độ khô ($holdDryC°C).",
        messageEn = "Inside Hold: Wet bulb ($holdWetC°C) cannot exceed dry bulb ($holdDryC°C)."
      )
    }
    if (outsideWetC > outsideDryC) {
      return DewPointCalculationResult.Error(
        messageVi = "Bên ngoài: Nhiệt độ ướt ($outsideWetC°C) không thể lớn hơn nhiệt độ khô ($outsideDryC°C).",
        messageEn = "Outside Air: Wet bulb ($outsideWetC°C) cannot exceed dry bulb ($outsideDryC°C)."
      )
    }

    val holdAir = computePsychrometrics(holdDryC, holdWetC, psychrometerType)
      ?: return DewPointCalculationResult.Error(
        messageVi = "Không thể tính thông số không khí trong hầm.",
        messageEn = "Unable to compute inside hold psychrometrics."
      )
    val outsideAir = computePsychrometrics(outsideDryC, outsideWetC, psychrometerType)
      ?: return DewPointCalculationResult.Error(
        messageVi = "Không thể tính thông số không khí bên ngoài.",
        messageEn = "Unable to compute outside air psychrometrics."
      )

    val cargoRef = explicitCargoTempC ?: holdDryC
    val dewPointDiff = holdAir.dewPointC - outsideAir.dewPointC
    val threeDegreeDiff = cargoRef - outsideAir.dryBulbC

    val dewPointVerdict = when {
      dewPointDiff >= 1.0 -> RuleVerdict.VENTILATE
      dewPointDiff > 0.0 -> RuleVerdict.VENTILATE_NARROW_MARGIN
      else -> RuleVerdict.DO_NOT_VENTILATE
    }

    val threeDegreeVerdict = if (threeDegreeDiff >= 3.0) {
      RuleVerdict.VENTILATE
    } else {
      RuleVerdict.DO_NOT_VENTILATE
    }

    val dpPass = dewPointVerdict != RuleVerdict.DO_NOT_VENTILATE
    val threePass = threeDegreeVerdict == RuleVerdict.VENTILATE

    val overallVerdict = when {
      dewPointVerdict == RuleVerdict.VENTILATE && threePass -> OverallVentilationVerdict.VENTILATE_BOTH_PASS
      !dpPass && !threePass -> OverallVentilationVerdict.DO_NOT_VENTILATE
      else -> OverallVentilationVerdict.CONDITIONAL_REVIEW
    }

    val cargoSweatRisk = outsideAir.dewPointC >= cargoRef
    val shipSweatRisk = outsideAir.dryBulbC <= holdAir.dewPointC

    return DewPointCalculationResult.Success(
      VentilationEvaluation(
        holdAir = holdAir,
        outsideAir = outsideAir,
        cargoTempReferenceC = cargoRef,
        usedExplicitCargoTemp = explicitCargoTempC != null,
        dewPointDiffC = dewPointDiff,
        dewPointVerdict = dewPointVerdict,
        threeDegreeDiffC = threeDegreeDiff,
        threeDegreeVerdict = threeDegreeVerdict,
        overallVerdict = overallVerdict,
        cargoSweatRisk = cargoSweatRisk,
        shipSweatRisk = shipSweatRisk
      )
    )
  }

  fun determineVentilationMethod(evaluation: VentilationEvaluation): com.example.model.VentilationMethod {
    return when {
      evaluation.cargoSweatRisk || evaluation.dewPointVerdict == RuleVerdict.DO_NOT_VENTILATE ->
        com.example.model.VentilationMethod.KEEP_SEALED_NO_VENT
      evaluation.overallVerdict == OverallVentilationVerdict.VENTILATE_BOTH_PASS ->
        com.example.model.VentilationMethod.SURFACE_VENTILATION_RECOMMENDED
      evaluation.dewPointVerdict == RuleVerdict.VENTILATE || evaluation.dewPointVerdict == RuleVerdict.VENTILATE_NARROW_MARGIN ->
        com.example.model.VentilationMethod.CONTROLLED_VENT_DP_ONLY
      else -> com.example.model.VentilationMethod.KEEP_SEALED_NO_VENT
    }
  }
}
