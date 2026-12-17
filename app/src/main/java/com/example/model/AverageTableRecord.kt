package com.example.model

data class AverageRowEntry(
  val stt: Int,
  val maxVal: Double? = null,
  val minVal: Double? = null,
) {
  val rowAverage: Double?
    get() = when {
      maxVal != null && minVal != null -> (maxVal + minVal) / 2.0
      maxVal != null -> maxVal
      minVal != null -> minVal
      else -> null
    }
}

data class AverageTableRecord(
  val id: String = "",
  val title: String = "",
  val notes: String = "",
  val rows: List<AverageRowEntry> = defaultTenEmptyRows(),
  val overallAverage: Double? = null,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  companion object {
    fun defaultTenEmptyRows(count: Int = 10): List<AverageRowEntry> =
      (1..count).map { AverageRowEntry(stt = it) }
  }
}
