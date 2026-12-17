package com.example

import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterEngineTest {

  @Test
  fun cargoMassIsFirstPrioritizedCategory() {
    assertEquals(UnitCategory.CARGO_MASS, UnitCategory.entries.first())
  }

  @Test
  fun cargoMassConversionsAreAccurate() {
    // 1000 MT -> LT (~984.2065 LT), ST (~1102.3113 ST), kg (1,000,000 kg), lb (~2,204,622.62 lb)
    val toLt = UnitConverterEngine.convert(1000.0, "mass_mt", "mass_lt")
    val toSt = UnitConverterEngine.convert(1000.0, "mass_mt", "mass_st")
    val toKg = UnitConverterEngine.convert(1000.0, "mass_mt", "mass_kg")
    val toLb = UnitConverterEngine.convert(1.0, "mass_mt", "mass_lb")

    assertEquals(984.2065, toLt, 0.001)
    assertEquals(1102.3113, toSt, 0.001)
    assertEquals(1_000_000.0, toKg, 0.01)
    assertEquals(2204.6226, toLb, 0.001)

    // Roundtrip LT -> MT
    assertEquals(1000.0, UnitConverterEngine.convert(toLt, "mass_lt", "mass_mt"), 0.001)
  }

  @Test
  fun stowageFactorAndCargoVolumeConversionMatchCoalExample() {
    // 1.20 m3/MT -> ft3/LT (~43.0576 ft3/LT)
    val ft3PerLt = UnitConverterEngine.convert(1.20, "sf_m3_mt", "sf_ft3_lt")
    assertEquals(43.0576, ft3PerLt, 0.01)

    // 23,738.50 MT * 1.20 m3/MT = 28,486.20 m3
    val volM3 = UnitConverterEngine.cargoWeightToVolumeM3(23738.50, "mass_mt", 1.20)
    assertEquals(28486.20, volM3, 0.01)

    // Reverse: 28,486.20 m3 / 1.20 m3/MT = 23,738.50 MT
    val backMt = UnitConverterEngine.cargoVolumeToWeightMt(volM3, "vol_m3", 1.20)
    assertEquals(23738.50, backMt, 0.01)
  }

  @Test
  fun draftLengthAndFeetInchesWorkCorrectly() {
    val feet = UnitConverterEngine.convert(9.0, "len_m", "len_ft")
    assertEquals(29.5276, feet, 0.001)
    assertEquals("29' 06.3\"", UnitConverterEngine.formatFeetAndInches(9.0))
    assertEquals(1852.0, UnitConverterEngine.convert(1.0, "len_nm", "len_m"), 0.001)
  }

  @Test
  fun nonLinearDensityApiAndTemperatureWorkCorrectly() {
    // SG 0.85 -> API = 141.5 / 0.85 - 131.5 = 34.9706
    val api = UnitConverterEngine.convert(0.85, "den_t_m3", "den_api")
    assertEquals(34.9706, api, 0.001)
    val backSg = UnitConverterEngine.convert(api, "den_api", "den_t_m3")
    assertEquals(0.85, backSg, 0.0001)

    // Temperature: 100 C = 212 F = 373.15 K
    assertEquals(212.0, UnitConverterEngine.convert(100.0, "temp_c", "temp_f"), 0.001)
    assertEquals(373.15, UnitConverterEngine.convert(100.0, "temp_c", "temp_k"), 0.001)
    assertEquals(0.0, UnitConverterEngine.convert(32.0, "temp_f", "temp_c"), 0.001)
  }

  @Test
  fun volumeSpeedAndPressureConversionsWorkCorrectly() {
    // 100 m3 -> 628.981 bbl
    assertEquals(628.981, UnitConverterEngine.convert(100.0, "vol_m3", "vol_bbl"), 0.01)
    // 10 knots -> 18.52 km/h
    assertEquals(18.52, UnitConverterEngine.convert(10.0, "spd_kn", "spd_kmh"), 0.001)
    // 1 atm -> 1013.25 hPa
    assertEquals(1013.25, UnitConverterEngine.convert(1.0, "prs_atm", "prs_hpa"), 0.01)
  }

  @Test
  fun stowageFactorM3PerMtToMtPerM3ReciprocalConversionWorksInBothCategories() {
    // Coal SF = 1.20 m3/MT -> 0.83333 MT/m3
    val mtPerM3 = UnitConverterEngine.convert(1.20, "sf_m3_mt", "sf_mt_m3")
    assertEquals(1.0 / 1.20, mtPerM3, 0.0001)

    // Reverse: 0.80 MT/m3 -> 1.25 m3/MT
    assertEquals(1.25, UnitConverterEngine.convert(0.80, "sf_mt_m3", "sf_m3_mt"), 0.0001)

    // Iron Ore SF = 0.40 m3/MT -> 2.50 MT/m3
    assertEquals(2.50, UnitConverterEngine.convert(0.40, "sf_m3_mt", "sf_mt_m3"), 0.0001)

    // Cross unit: 40 ft3/LT -> m3/MT (~1.11478) -> MT/m3 (~0.89704)
    val m3MtFromFt3Lt = UnitConverterEngine.convert(40.0, "sf_ft3_lt", "sf_m3_mt")
    assertEquals(1.0 / m3MtFromFt3Lt, UnitConverterEngine.convert(40.0, "sf_ft3_lt", "sf_mt_m3"), 0.0001)

    // Zero input guard
    assertEquals(0.0, UnitConverterEngine.convert(0.0, "sf_m3_mt", "sf_mt_m3"), 0.0001)
    assertEquals(0.0, UnitConverterEngine.convert(0.0, "sf_mt_m3", "sf_m3_mt"), 0.0001)

    // Density category reciprocal: 1.025 T/m3 (MT/m3) -> 0.97561 m3/MT
    assertEquals(1.0 / 1.025, UnitConverterEngine.convert(1.025, "den_t_m3", "den_m3_mt"), 0.0001)
    assertEquals(1025.0, UnitConverterEngine.convert(1.0 / 1.025, "den_m3_mt", "den_kg_m3"), 0.05)

    // Cargo weight -> volume using sf_mt_m3 directly (1000 MT at 0.80 MT/m3 = 1250 m3)
    assertEquals(1250.0, UnitConverterEngine.cargoWeightToVolumeM3(1000.0, "mass_mt", 0.80, "sf_mt_m3"), 0.01)
  }
}
