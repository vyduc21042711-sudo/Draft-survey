package com.example.model

enum class BunkerLegType(val code: String) {
  PORT("PORT"),
  PASSAGE("PASSAGE");

  companion object {
    fun fromRaw(raw: String?): BunkerLegType =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: PORT
  }
}

enum class FuelOilGrade(val code: String) {
  VLSFO("VLSFO"),
  HSFO("HSFO"),
  ULSFO("ULSFO"),
  MFO("MFO"),
  HFO("HFO");

  companion object {
    fun fromRaw(raw: String?): FuelOilGrade =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: VLSFO
  }
}

enum class DieselOilGrade(val code: String) {
  LSMGO("LSMGO"),
  MGO("MGO"),
  MDO("MDO"),
  GASOIL("GASOIL");

  companion object {
    fun fromRaw(raw: String?): DieselOilGrade =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: LSMGO
  }
}

enum class BunkerLoadCondition(val code: String, val label: String) {
  BALLAST("BALLAST", "Ballast"),
  LADEN("LADEN", "Laden");

  companion object {
    fun fromRaw(raw: String?): BunkerLoadCondition? = when (raw?.trim()?.uppercase()) {
      "BALLAST", "B" -> BALLAST
      "LADEN", "L" -> LADEN
      else -> null
    }
  }
}

/**
 * Each row represents a port of call (No. 1 is origin/NOON with Sea Passage crossed out;
 * No. 2..N represent Sea Passage approaching this port -> Arrival ROB -> Port Stay + Supply -> Departure ROB).
 */
data class BunkerLeg(
  val id: String = java.util.UUID.randomUUID().toString(),
  val portOrPoint: String = "",
  // Sea Passage approaching this port (ignored on Row 1 / origin)
  val nonEcaNm: Double = 0.0,
  val ecaNm: Double = 0.0,
  val loadCondition: BunkerLoadCondition? = null,
  val avgSpeedKn: Double = 0.0,
  val seaFoPerDay: Double? = null,
  val seaDoPerDay: Double? = null,
  val seaFwPerDay: Double? = null,
  // Port Stay at this port
  val hoursInPort: Double = 0.0,
  val portFoPerDay: Double? = null,
  val portDoPerDay: Double? = null,
  val portFwPerDay: Double? = null,
  // Supply (bunkering & fresh water received at this port)
  val supplyFoMt: Double = 0.0,
  val supplyDoMt: Double = 0.0,
  val supplyFwMt: Double = 0.0,
  // Optional Fresh Water overrides (if null, auto-calculated from Sea FW, Port FW, and Supply FW)
  val fwArrMt: Double? = null,
  val fwDepMt: Double? = null,
  // Legacy fields retained cleanly for compatibility
  val type: BunkerLegType = BunkerLegType.PORT,
  val stayDays: Double = 0.0,
  val distanceNm: Double = 0.0,
  val speedKn: Double = 0.0,
  val recvFoMt: Double = 0.0,
  val recvDoMt: Double = 0.0,
  val customFoPerDay: Double? = null,
  val customDoPerDay: Double? = null,
)

data class BunkerVoyagePlan(
  val id: String = "",
  val title: String = "",
  val foGrade: String = FuelOilGrade.VLSFO.code,
  val doGrade: String = DieselOilGrade.LSMGO.code,
  val seaFoPerDay: Double = 15.0,
  val portFoPerDay: Double = 3.5,
  val seaDoPerDay: Double = 0.20,
  val portDoPerDay: Double = 0.20,
  val seaFwPerDay: Double = 4.0,
  val portFwPerDay: Double = 6.0,
  val defaultFwPerDay: Double = 4.0,
  val ballastSpeedKn: Double = 12.0,
  val ballastSeaFoPerDay: Double = 14.0,
  val ballastSeaDoPerDay: Double = 0.20,
  val ladenSpeedKn: Double = 11.5,
  val ladenSeaFoPerDay: Double = 16.0,
  val ladenSeaDoPerDay: Double = 0.25,
  val startRobFoMt: Double = 0.0,
  val startRobDoMt: Double = 0.0,
  val startFwMt: Double = 0.0,
  val startTimeMillis: Long = System.currentTimeMillis(),
  val notes: String = "",
  val legs: List<BunkerLeg> = defaultSheetLegs(),
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  companion object {
    fun defaultSheetLegs(): List<BunkerLeg> = listOf(
      BunkerLeg(portOrPoint = "NOON", portFoPerDay = 4.50, portFwPerDay = 0.0),
      BunkerLeg(portOrPoint = "", portFoPerDay = 4.50),
      BunkerLeg(portOrPoint = ""),
      BunkerLeg(portOrPoint = ""),
      BunkerLeg(portOrPoint = ""),
    )

    fun sampleExcelVoyage(): BunkerVoyagePlan = BunkerVoyagePlan(
      title = "NOON → Indo → Limit 10 → Fangcheng",
      foGrade = FuelOilGrade.VLSFO.code,
      doGrade = DieselOilGrade.LSMGO.code,
      seaFoPerDay = 15.0,
      portFoPerDay = 3.50,
      seaDoPerDay = 0.20,
      portDoPerDay = 0.20,
      seaFwPerDay = 4.0,
      portFwPerDay = 6.0,
      defaultFwPerDay = 4.0,
      ballastSpeedKn = 12.0,
      ballastSeaFoPerDay = 15.0,
      ballastSeaDoPerDay = 0.20,
      ladenSpeedKn = 11.5,
      ladenSeaFoPerDay = 15.0,
      ladenSeaDoPerDay = 0.20,
      startRobFoMt = 396.0,
      startRobDoMt = 28.0,
      startFwMt = 290.0,
      legs = listOf(
        BunkerLeg(
          portOrPoint = "NOON",
          hoursInPort = 64.0,
          portFoPerDay = 4.50,
          portDoPerDay = 0.20,
          portFwPerDay = 0.0
        ),
        BunkerLeg(
          portOrPoint = "indo",
          nonEcaNm = 233.0,
          ecaNm = 0.0,
          loadCondition = BunkerLoadCondition.BALLAST,
          avgSpeedKn = 12.0,
          seaFoPerDay = 15.0,
          seaDoPerDay = 0.20,
          seaFwPerDay = 4.0,
          hoursInPort = 64.0,
          portFoPerDay = 4.50,
          portDoPerDay = 0.20,
          portFwPerDay = 6.0
        ),
        BunkerLeg(
          portOrPoint = "limit 10",
          nonEcaNm = 645.0,
          ecaNm = 0.0,
          loadCondition = BunkerLoadCondition.LADEN,
          avgSpeedKn = 11.5,
          seaFoPerDay = 15.0,
          seaDoPerDay = 0.20,
          seaFwPerDay = 4.0,
          hoursInPort = 0.0,
          portFoPerDay = 3.50,
          portDoPerDay = 0.20,
          portFwPerDay = 6.0
        ),
        BunkerLeg(
          portOrPoint = "fangcheng",
          nonEcaNm = 731.0,
          ecaNm = 0.0,
          loadCondition = BunkerLoadCondition.LADEN,
          avgSpeedKn = 11.5,
          seaFoPerDay = 15.0,
          seaDoPerDay = 0.20,
          seaFwPerDay = 4.0,
          hoursInPort = 96.0,
          portFoPerDay = 3.50,
          portDoPerDay = 0.20,
          portFwPerDay = 6.0
        ),
        BunkerLeg(
          portOrPoint = "",
          seaFoPerDay = 15.0,
          seaDoPerDay = 0.20,
          seaFwPerDay = 4.0,
          portFoPerDay = 3.50,
          portDoPerDay = 0.20,
          portFwPerDay = 6.0
        )
      )
    )
  }
}
