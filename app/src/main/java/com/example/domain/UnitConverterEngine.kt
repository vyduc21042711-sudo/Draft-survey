package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

enum class UnitCategory(
  val titleVi: String,
  val subtitleVi: String,
  val defaultFromUnitId: String,
  val defaultToUnitId: String,
  val defaultSampleValue: String
) {
  CARGO_MASS(
    titleVi = "Hàng hóa & Khối lượng",
    subtitleVi = "MT, Long Ton (LT), Short Ton (ST), kg, lb",
    defaultFromUnitId = "mass_mt",
    defaultToUnitId = "mass_lt",
    defaultSampleValue = "1000"
  ),
  STOWAGE_FACTOR(
    titleVi = "Hệ số xếp hàng (SF)",
    subtitleVi = "m³/MT ↔ MT/m³ ↔ ft³/LT ↔ ft³/MT",
    defaultFromUnitId = "sf_m3_mt",
    defaultToUnitId = "sf_mt_m3",
    defaultSampleValue = "1.20"
  ),
  LENGTH_DRAFT(
    titleVi = "Mớn nước & Chiều dài",
    subtitleVi = "m, cm, mm, feet, inch, hải lý (NM)",
    defaultFromUnitId = "len_m",
    defaultToUnitId = "len_ft",
    defaultSampleValue = "9.000"
  ),
  DENSITY(
    titleVi = "Tỷ trọng & Độ API",
    subtitleVi = "MT/m³ (T/m³), m³/MT, kg/m³, lb/ft³, °API",
    defaultFromUnitId = "den_t_m3",
    defaultToUnitId = "den_m3_mt",
    defaultSampleValue = "1.025"
  ),
  VOLUME(
    titleVi = "Thể tích & Két chứa",
    subtitleVi = "m³, Lít, Thùng dầu (bbl), Gallon",
    defaultFromUnitId = "vol_m3",
    defaultToUnitId = "vol_bbl",
    defaultSampleValue = "100"
  ),
  TEMPERATURE(
    titleVi = "Nhiệt độ",
    subtitleVi = "°C, °F, Kelvin (K)",
    defaultFromUnitId = "temp_c",
    defaultToUnitId = "temp_f",
    defaultSampleValue = "35"
  ),
  SPEED(
    titleVi = "Tốc độ tàu & Gió",
    subtitleVi = "Hải lý/giờ (kn), km/h, m/s, mph",
    defaultFromUnitId = "spd_kn",
    defaultToUnitId = "spd_kmh",
    defaultSampleValue = "13.5"
  ),
  PRESSURE(
    titleVi = "Áp suất",
    subtitleVi = "bar, psi, kPa, hPa/mbar, atm",
    defaultFromUnitId = "prs_bar",
    defaultToUnitId = "prs_psi",
    defaultSampleValue = "1.013"
  ),
}

data class MeasurementUnit(
  val id: String,
  val symbol: String,
  val nameVi: String,
  val category: UnitCategory,
  val toBaseFactor: Double = 1.0, // Not used for non-linear units (Temp, API)
  val preferredDecimals: Int = 3
)

data class ConvertedUnitResult(
  val unit: MeasurementUnit,
  val value: Double,
  val formattedValue: String
)

object UnitConverterEngine {

  val allUnits: List<MeasurementUnit> = listOf(
    // 1. CARGO_MASS (base = kg) — PRIORITIZED FIRST
    MeasurementUnit("mass_mt", "MT", "Tấn mét (Metric Ton)", UnitCategory.CARGO_MASS, 1000.0, 3),
    MeasurementUnit("mass_lt", "LT", "Tấn Anh (Long Ton • 2,240 lb)", UnitCategory.CARGO_MASS, 1016.0469088, 3),
    MeasurementUnit("mass_st", "ST", "Tấn Mỹ (Short Ton • 2,000 lb)", UnitCategory.CARGO_MASS, 907.18474, 3),
    MeasurementUnit("mass_kg", "kg", "Kilogram", UnitCategory.CARGO_MASS, 1.0, 2),
    MeasurementUnit("mass_lb", "lb", "Pound (Avoirdupois)", UnitCategory.CARGO_MASS, 0.45359237, 2),
    MeasurementUnit("mass_quintal", "tạ", "Tạ (100 kg)", UnitCategory.CARGO_MASS, 100.0, 2),
    MeasurementUnit("mass_cwt_uk", "cwt (UK)", "Hundredweight Anh (112 lb)", UnitCategory.CARGO_MASS, 50.80234544, 2),

    // 2. STOWAGE_FACTOR (base = m³/MT; includes reciprocal MT/m³)
    MeasurementUnit("sf_m3_mt", "m³/MT", "Mét khối / Tấn mét (SF)", UnitCategory.STOWAGE_FACTOR, 1.0, 4),
    MeasurementUnit("sf_mt_m3", "MT/m³", "Tấn mét / m³ (Tỷ trọng khối)", UnitCategory.STOWAGE_FACTOR, Double.NaN, 4),
    MeasurementUnit("sf_ft3_lt", "ft³/LT", "Cubic Feet / Long Ton", UnitCategory.STOWAGE_FACTOR, 0.028316846592 / 1.0160469088, 2),
    MeasurementUnit("sf_ft3_mt", "ft³/MT", "Cubic Feet / Metric Ton", UnitCategory.STOWAGE_FACTOR, 0.028316846592, 2),
    MeasurementUnit("sf_l_kg", "L/kg", "Lít / Kilogram", UnitCategory.STOWAGE_FACTOR, 1.0, 4),

    // 3. LENGTH_DRAFT (base = meter)
    MeasurementUnit("len_m", "m", "Mét", UnitCategory.LENGTH_DRAFT, 1.0, 3),
    MeasurementUnit("len_cm", "cm", "Centimet", UnitCategory.LENGTH_DRAFT, 0.01, 2),
    MeasurementUnit("len_mm", "mm", "Milimet", UnitCategory.LENGTH_DRAFT, 0.001, 1),
    MeasurementUnit("len_ft", "ft", "Feet (Thước Anh)", UnitCategory.LENGTH_DRAFT, 0.3048, 3),
    MeasurementUnit("len_in", "in", "Inch", UnitCategory.LENGTH_DRAFT, 0.0254, 2),
    MeasurementUnit("len_nm", "NM", "Hải lý (Nautical Mile)", UnitCategory.LENGTH_DRAFT, 1852.0, 4),
    MeasurementUnit("len_cable", "cable", "Cáp (0.1 Hải lý)", UnitCategory.LENGTH_DRAFT, 185.2, 3),
    MeasurementUnit("len_km", "km", "Kilomet", UnitCategory.LENGTH_DRAFT, 1000.0, 4),

    // 4. DENSITY (base = T/m³ == MT/m³ == SG; includes reciprocal m³/MT)
    MeasurementUnit("den_t_m3", "T/m³", "Tấn / m³ (MT/m³ • SG)", UnitCategory.DENSITY, 1.0, 4),
    MeasurementUnit("den_m3_mt", "m³/MT", "Mét khối / Tấn mét (SF)", UnitCategory.DENSITY, Double.NaN, 4),
    MeasurementUnit("den_kg_m3", "kg/m³", "Kilogram / m³", UnitCategory.DENSITY, 0.001, 1),
    MeasurementUnit("den_lb_ft3", "lb/ft³", "Pound / Cubic Foot", UnitCategory.DENSITY, 0.01601846337, 3),
    MeasurementUnit("den_lb_gal", "lb/gal", "Pound / US Gallon", UnitCategory.DENSITY, 0.1198264273, 3),
    MeasurementUnit("den_api", "°API", "Độ API (Dầu mỏ / Bunker)", UnitCategory.DENSITY, Double.NaN, 2),

    // 5. VOLUME (base = liter)
    MeasurementUnit("vol_m3", "m³", "Mét khối", UnitCategory.VOLUME, 1000.0, 3),
    MeasurementUnit("vol_l", "L", "Lít", UnitCategory.VOLUME, 1.0, 2),
    MeasurementUnit("vol_bbl", "bbl", "Thùng dầu (Oil Barrel)", UnitCategory.VOLUME, 158.987294928, 3),
    MeasurementUnit("vol_gal_us", "gal (US)", "US Gallon", UnitCategory.VOLUME, 3.785411784, 2),
    MeasurementUnit("vol_gal_uk", "gal (UK)", "Imperial Gallon", UnitCategory.VOLUME, 4.54609, 2),
    MeasurementUnit("vol_ft3", "ft³", "Cubic Feet", UnitCategory.VOLUME, 28.316846592, 2),

    // 6. TEMPERATURE (non-linear)
    MeasurementUnit("temp_c", "°C", "Độ C (Celsius)", UnitCategory.TEMPERATURE, Double.NaN, 2),
    MeasurementUnit("temp_f", "°F", "Độ F (Fahrenheit)", UnitCategory.TEMPERATURE, Double.NaN, 2),
    MeasurementUnit("temp_k", "K", "Kelvin", UnitCategory.TEMPERATURE, Double.NaN, 2),

    // 7. SPEED (base = m/s)
    MeasurementUnit("spd_kn", "kn", "Hải lý/giờ (Knots)", UnitCategory.SPEED, 1852.0 / 3600.0, 2),
    MeasurementUnit("spd_kmh", "km/h", "Kilomet/giờ", UnitCategory.SPEED, 1.0 / 3.6, 2),
    MeasurementUnit("spd_ms", "m/s", "Mét/giây", UnitCategory.SPEED, 1.0, 2),
    MeasurementUnit("spd_mph", "mph", "Dặm/giờ (Miles/h)", UnitCategory.SPEED, 0.44704, 2),
    MeasurementUnit("spd_fts", "ft/s", "Feet/giây", UnitCategory.SPEED, 0.3048, 2),

    // 8. PRESSURE (base = kPa)
    MeasurementUnit("prs_bar", "bar", "Bar", UnitCategory.PRESSURE, 100.0, 4),
    MeasurementUnit("prs_kpa", "kPa", "Kilopascal", UnitCategory.PRESSURE, 1.0, 2),
    MeasurementUnit("prs_hpa", "hPa", "Hectopascal / mbar (Khí áp)", UnitCategory.PRESSURE, 0.1, 1),
    MeasurementUnit("prs_psi", "psi", "Pound / sq inch (PSI)", UnitCategory.PRESSURE, 6.894757293, 2),
    MeasurementUnit("prs_atm", "atm", "Atmosphere chuẩn", UnitCategory.PRESSURE, 101.325, 4),
    MeasurementUnit("prs_mmhg", "mmHg", "Milimet thủy ngân (Torr)", UnitCategory.PRESSURE, 0.1333223874, 1),
  )

  private val unitsById: Map<String, MeasurementUnit> = allUnits.associateBy { it.id }

  fun unitsFor(category: UnitCategory): List<MeasurementUnit> =
    allUnits.filter { it.category == category }

  fun getUnit(id: String): MeasurementUnit? = unitsById[id]

  fun convert(value: Double, fromUnitId: String, toUnitId: String): Double {
    if (!value.isFinite()) return 0.0
    val from = unitsById[fromUnitId] ?: return value
    val to = unitsById[toUnitId] ?: return value
    if (from.category != to.category) return value
    if (from.id == to.id) return value

    return when (from.category) {
      UnitCategory.STOWAGE_FACTOR -> convertStowageFactor(value, from, to)
      UnitCategory.TEMPERATURE -> convertTemperature(value, from.id, to.id)
      UnitCategory.DENSITY -> convertDensity(value, from, to)
      else -> {
        val baseValue = value * from.toBaseFactor
        baseValue / to.toBaseFactor
      }
    }
  }

  fun convertAll(value: Double, fromUnitId: String): List<ConvertedUnitResult> {
    val from = unitsById[fromUnitId] ?: return emptyList()
    return unitsFor(from.category).map { target ->
      val converted = convert(value, from.id, target.id)
      ConvertedUnitResult(
        unit = target,
        value = converted,
        formattedValue = formatSmart(converted, target.preferredDecimals)
      )
    }
  }

  /**
   * Computes cargo volume in m³ given cargo mass in [massUnitId] and Stowage Factor in [sfUnitId].
   */
  fun cargoWeightToVolumeM3(
    massValue: Double,
    massUnitId: String,
    stowageFactor: Double,
    sfUnitId: String = "sf_m3_mt"
  ): Double {
    val metricTons = convert(massValue, massUnitId, "mass_mt")
    val sfM3PerMt = convert(stowageFactor, sfUnitId, "sf_m3_mt")
    return (metricTons * sfM3PerMt).coerceAtLeast(0.0)
  }

  /**
   * Reverse calculation: given hold volume (m³ or ft³) and SF, computes cargo weight in MT.
   */
  fun cargoVolumeToWeightMt(
    volumeValue: Double,
    volumeUnitId: String,
    stowageFactor: Double,
    sfUnitId: String = "sf_m3_mt"
  ): Double {
    val volumeM3 = convert(volumeValue, volumeUnitId, "vol_m3")
    val sfM3PerMt = convert(stowageFactor, sfUnitId, "sf_m3_mt")
    if (sfM3PerMt <= 1e-9) return 0.0
    return (volumeM3 / sfM3PerMt).coerceAtLeast(0.0)
  }

  /**
   * Formats meters into maritime Feet & Inches string (e.g., 9.000 m -> 29' 06.3").
   */
  fun formatFeetAndInches(meters: Double): String {
    if (!meters.isFinite()) return "0' 00.0\""
    val sign = if (meters < 0) "-" else ""
    val totalInches = abs(meters) / 0.0254
    val wholeFeet = floor(totalInches / 12.0).toInt()
    val remInches = totalInches - wholeFeet * 12.0
    val formattedInches = String.format(Locale.US, "%04.1f", remInches)
    return "$sign$wholeFeet' $formattedInches\""
  }

  fun formatSmart(value: Double, decimals: Int = 3): String {
    if (!value.isFinite()) return "—"
    val absVal = abs(value)
    if (absVal > 0.0 && absVal < 0.0001) {
      return String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    }
    val effectiveDecimals = when {
      absVal >= 100_000 -> minOf(decimals, 2)
      else -> decimals
    }
    val pattern = if (effectiveDecimals <= 0) "#,##0" else "#,##0." + "#".repeat(effectiveDecimals)
    val symbols = DecimalFormatSymbols(Locale.US)
    return DecimalFormat(pattern, symbols).format(value)
  }

  private fun convertTemperature(value: Double, fromId: String, toId: String): Double {
    val celsius = when (fromId) {
      "temp_c" -> value
      "temp_f" -> (value - 32.0) * 5.0 / 9.0
      "temp_k" -> value - 273.15
      else -> value
    }
    return when (toId) {
      "temp_c" -> celsius
      "temp_f" -> celsius * 9.0 / 5.0 + 32.0
      "temp_k" -> celsius + 273.15
      else -> celsius
    }
  }

  private fun convertStowageFactor(value: Double, from: MeasurementUnit, to: MeasurementUnit): Double {
    val sfM3PerMt: Double = if (from.id == "sf_mt_m3") {
      if (abs(value) < 1e-9) return 0.0 else 1.0 / value
    } else {
      value * from.toBaseFactor
    }

    return if (to.id == "sf_mt_m3") {
      if (abs(sfM3PerMt) < 1e-9) 0.0 else 1.0 / sfM3PerMt
    } else {
      sfM3PerMt / to.toBaseFactor
    }
  }

  private fun convertDensity(value: Double, from: MeasurementUnit, to: MeasurementUnit): Double {
    val sg: Double = when (from.id) {
      "den_api" -> {
        val denom = value + 131.5
        if (abs(denom) < 1e-6) return 0.0 else 141.5 / denom
      }
      "den_m3_mt" -> {
        if (abs(value) < 1e-9) return 0.0 else 1.0 / value
      }
      else -> value * from.toBaseFactor
    }

    return when (to.id) {
      "den_api" -> if (sg <= 1e-6) 0.0 else (141.5 / sg) - 131.5
      "den_m3_mt" -> if (abs(sg) < 1e-9) 0.0 else 1.0 / sg
      else -> sg / to.toBaseFactor
    }
  }
}
