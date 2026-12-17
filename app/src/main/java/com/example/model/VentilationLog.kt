package com.example.model

enum class VentilationMethod(
  val code: String,
  val labelVi: String,
  val shortVi: String,
  val labelEn: String,
  val shortEn: String
) {
  SURFACE_VENTILATION_RECOMMENDED(
    code = "SURFACE_VENT",
    labelVi = "Thông gió tự nhiên / cơ học (Đạt DP & 3°C)",
    shortVi = "Thông gió",
    labelEn = "Natural / Mech. Ventilation (DP & 3°C Pass)",
    shortEn = "Ventilate"
  ),
  CONTROLLED_VENT_DP_ONLY(
    code = "CONTROLLED_DP",
    labelVi = "Thông gió bề mặt thận trọng (Đạt DP, chưa đủ 3°C)",
    shortVi = "Theo dõi (Đạt DP)",
    labelEn = "Caution / Surface Vent (DP Pass, <3°C)",
    shortEn = "Caution (DP)"
  ),
  KEEP_SEALED_NO_VENT(
    code = "KEEP_SEALED",
    labelVi = "Đóng kín hầm — Không thông gió (Tránh ngưng tụ)",
    shortVi = "Đóng kín",
    labelEn = "Keep Sealed — Do Not Ventilate",
    shortEn = "Seal Hold"
  );

  companion object {
    fun fromCode(raw: String): VentilationMethod =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: KEEP_SEALED_NO_VENT
  }
}

data class SavedHoldVentEntry(
  val holdNo: Int,
  val dryBulbC: Double,
  val wetBulbC: Double,
  val cargoTempC: Double? = null,
  val dewPointC: Double,
  val relativeHumidityPct: Double,
  val dewPointDiffC: Double,
  val threeDegreeDiffC: Double,
  val methodCode: String,
  val cargoSweatRisk: Boolean = false,
  val shipSweatRisk: Boolean = false,
) {
  val methodEnum: VentilationMethod
    get() = VentilationMethod.fromCode(methodCode)
}

data class VentilationLogRecord(
  val id: String = "",
  val logTimeText: String = "",
  val vesselName: String = "",
  val cargoName: String = "",
  val holdCount: Int = 5,
  val psychrometerType: String = "ASPIRATED_WHIRLING",
  val outsideDryC: Double = 0.0,
  val outsideWetC: Double = 0.0,
  val outsideDewPointC: Double = 0.0,
  val outsideRhPct: Double = 0.0,
  val holdEntries: List<SavedHoldVentEntry> = emptyList(),
  val notes: String = "",
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)
