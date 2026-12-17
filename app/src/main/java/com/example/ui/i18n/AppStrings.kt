package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.local.AppLanguage
import com.example.domain.MeasurementUnit
import com.example.domain.UnitCategory
import com.example.model.HoldAllocationMode
import com.example.model.HoldCompareBasis
import com.example.model.MeanDraftMode
import com.example.model.SurveyStatus
import com.example.model.SurveyType

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.VIETNAMESE }

@Composable
fun tr(vi: String, en: String): String =
  if (LocalAppLanguage.current == AppLanguage.ENGLISH) en else vi

fun str(lang: AppLanguage, vi: String, en: String): String =
  if (lang == AppLanguage.ENGLISH) en else vi

fun SurveyType.displayLabel(lang: AppLanguage): String = when (this) {
  SurveyType.LOADING -> str(lang, "Xếp hàng (Loading)", "Loading")
  SurveyType.DISCHARGING -> str(lang, "Dỡ hàng (Discharging)", "Discharging")
}

fun MeanDraftMode.displayLabel(lang: AppLanguage): String = when (this) {
  MeanDraftMode.QUARTER_MEAN -> "Quarter Mean (F + A + 6M)/8"
  MeanDraftMode.SIMPLE_MEAN -> "Simple Mean (F + A + 2M)/4"
}

fun SurveyStatus.displayLabel(lang: AppLanguage): String = when (this) {
  SurveyStatus.DRAFT -> str(lang, "Đang đo Initial", "Initial In Progress")
  SurveyStatus.COMPLETED -> str(lang, "Hoàn thành", "Completed")
}

fun HoldCompareBasis.displayLabel(lang: AppLanguage): String = when (this) {
  HoldCompareBasis.DECLARED -> str(lang, "Cargo Declared", "Cargo Declared")
  HoldCompareBasis.MAX_LOADABLE -> str(lang, "Max Loadable", "Max Loadable")
  HoldCompareBasis.NOMINATION -> str(lang, "C/P Nomination", "C/P Nomination")
}

fun HoldAllocationMode.displayLabel(lang: AppLanguage): String = when (this) {
  HoldAllocationMode.PROPORTIONAL -> str(lang, "Theo tỷ lệ thể tích", "Proportional (Vol)")
  HoldAllocationMode.MANUAL -> str(lang, "Bổ bằng tay (MT)", "Manual Input (MT)")
}

fun UnitCategory.title(lang: AppLanguage): String = when (this) {
  UnitCategory.CARGO_MASS -> str(lang, "Hàng hóa & Khối lượng", "Cargo & Mass")
  UnitCategory.STOWAGE_FACTOR -> str(lang, "Hệ số xếp hàng (SF)", "Stowage Factor (SF)")
  UnitCategory.LENGTH_DRAFT -> str(lang, "Mớn nước & Chiều dài", "Draft & Length")
  UnitCategory.DENSITY -> str(lang, "Tỷ trọng & Độ API", "Density & °API")
  UnitCategory.VOLUME -> str(lang, "Thể tích & Két chứa", "Volume & Tanks")
  UnitCategory.TEMPERATURE -> str(lang, "Nhiệt độ", "Temperature")
  UnitCategory.SPEED -> str(lang, "Tốc độ tàu & Gió", "Vessel & Wind Speed")
  UnitCategory.PRESSURE -> str(lang, "Áp suất", "Pressure")
}

fun UnitCategory.subtitle(lang: AppLanguage): String = when (this) {
  UnitCategory.CARGO_MASS -> "MT, Long Ton (LT), Short Ton (ST), kg, lb"
  UnitCategory.STOWAGE_FACTOR -> "m³/MT ↔ MT/m³ ↔ ft³/LT ↔ ft³/MT"
  UnitCategory.LENGTH_DRAFT -> str(lang, "m, cm, mm, feet, inch, hải lý (NM)", "m, cm, mm, feet, inch, Nautical Mile (NM)")
  UnitCategory.DENSITY -> str(lang, "MT/m³ (T/m³), m³/MT, kg/m³, lb/ft³, °API", "MT/m³ (T/m³), m³/MT, kg/m³, lb/ft³, °API")
  UnitCategory.VOLUME -> str(lang, "m³, Lít, Thùng dầu (bbl), Gallon", "m³, Liter, Oil Barrel (bbl), Gallon")
  UnitCategory.TEMPERATURE -> "°C, °F, Kelvin (K)"
  UnitCategory.SPEED -> str(lang, "Hải lý/giờ (kn), km/h, m/s, mph", "Knots (kn), km/h, m/s, mph")
  UnitCategory.PRESSURE -> "bar, psi, kPa, hPa/mbar, atm"
}

fun UnitCategory.chipLabel(lang: AppLanguage): String = when (this) {
  UnitCategory.CARGO_MASS -> str(lang, "Hàng hóa", "Cargo")
  UnitCategory.STOWAGE_FACTOR -> str(lang, "Hệ số SF", "Stowage SF")
  UnitCategory.LENGTH_DRAFT -> str(lang, "Mớn & Dài", "Draft/Len")
  UnitCategory.DENSITY -> str(lang, "Tỷ trọng", "Density")
  UnitCategory.VOLUME -> str(lang, "Thể tích", "Volume")
  UnitCategory.TEMPERATURE -> str(lang, "Nhiệt độ", "Temp")
  UnitCategory.SPEED -> str(lang, "Tốc độ", "Speed")
  UnitCategory.PRESSURE -> str(lang, "Áp suất", "Pressure")
}

fun MeasurementUnit.displayName(lang: AppLanguage): String {
  if (lang == AppLanguage.VIETNAMESE) return nameVi
  return when (id) {
    "mass_mt" -> "Metric Ton (1,000 kg)"
    "mass_lt" -> "Long Ton (2,240 lb)"
    "mass_st" -> "Short Ton (2,000 lb)"
    "mass_kg" -> "Kilogram"
    "mass_lb" -> "Pound (Avoirdupois)"
    "mass_quintal" -> "Quintal (100 kg)"
    "mass_cwt_uk" -> "UK Hundredweight (112 lb)"
    "sf_m3_mt" -> "Cubic Meter / Metric Ton (SF)"
    "sf_mt_m3" -> "Metric Ton / m³ (Bulk Density)"
    "sf_ft3_lt" -> "Cubic Feet / Long Ton"
    "sf_ft3_mt" -> "Cubic Feet / Metric Ton"
    "sf_l_kg" -> "Liter / Kilogram"
    "len_m" -> "Meter"
    "len_cm" -> "Centimeter"
    "len_mm" -> "Millimeter"
    "len_ft" -> "Feet"
    "len_in" -> "Inch"
    "len_nm" -> "Nautical Mile"
    "len_cable" -> "Cable (0.1 NM)"
    "len_km" -> "Kilometer"
    "den_t_m3" -> "Ton / m³ (MT/m³ • SG)"
    "den_m3_mt" -> "Cubic Meter / Metric Ton (SF)"
    "den_kg_m3" -> "Kilogram / m³"
    "den_lb_ft3" -> "Pound / Cubic Foot"
    "den_lb_gal" -> "Pound / US Gallon"
    "den_api" -> "API Gravity (Petroleum)"
    "vol_m3" -> "Cubic Meter"
    "vol_l" -> "Liter"
    "vol_bbl" -> "Oil Barrel (42 US gal)"
    "vol_gal_us" -> "US Gallon"
    "vol_gal_uk" -> "Imperial Gallon"
    "vol_ft3" -> "Cubic Feet"
    "temp_c" -> "Celsius"
    "temp_f" -> "Fahrenheit"
    "temp_k" -> "Kelvin"
    "spd_kn" -> "Knots (NM/hr)"
    "spd_kmh" -> "Kilometers / hour"
    "spd_ms" -> "Meters / second"
    "spd_mph" -> "Miles / hour"
    "spd_fts" -> "Feet / second"
    "prs_bar" -> "Bar"
    "prs_kpa" -> "Kilopascal"
    "prs_hpa" -> "Hectopascal / mbar"
    "prs_psi" -> "Pound / sq inch (PSI)"
    "prs_atm" -> "Standard Atmosphere"
    "prs_mmhg" -> "Millimeter of Mercury"
    else -> nameVi
  }
}
