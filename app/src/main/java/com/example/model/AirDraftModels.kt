package com.example.model

data class AirDraftHatchInput(
  val holdNo: Int,
  val name: String,
  val lcgMeters: Double,
  val keelToHatchHeightM: Double? = null,
)

data class AirDraftHatchResult(
  val holdNo: Int,
  val name: String,
  val lcgMeters: Double,
  val fromFpMeters: Double,
  val draftAtHatchM: Double?,
  val keelToHatchHeightM: Double?,
  val airDraftM: Double?,
  val isHighestPoint: Boolean = false,
)

data class AirDraftCalculationResult(
  val vesselName: String,
  val lbp: Double,
  val fwdDraftM: Double?,
  val aftDraftM: Double?,
  val trimMeters: Double?,
  val hatches: List<AirDraftHatchResult>,
  val highestHatch: AirDraftHatchResult?,
)

data class AirDraftSavedRun(
  val id: String = "",
  val vesselId: String = "",
  val vesselName: String = "",
  val runLabel: String = "",
  val stageTag: String = "",
  val lbp: Double = 0.0,
  val fwdDraftM: Double = 0.0,
  val aftDraftM: Double = 0.0,
  val trimMeters: Double = 0.0,
  val highestHoldNo: Int? = null,
  val highestHatchName: String = "",
  val highestAirDraftM: Double? = null,
  val hatches: List<AirDraftHatchResult> = emptyList(),
  val notes: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class AirDraftVesselHeights(
  val vesselId: String,
  val heightsByHoldNo: Map<Int, Double> = emptyMap(),
  val customHolds: List<CargoHoldSpec> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)
