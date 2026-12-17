package com.example

import com.example.domain.AverageCalculator
import com.example.model.AverageRowEntry
import com.example.model.AverageTableRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AverageCalculatorTest {

  @Test
  fun sampleTenRowTable_matchesExpectedSpreadsheetValues() {
    val sampleRows = listOf(
      AverageRowEntry(1, 26.0, 35.0),
      AverageRowEntry(2, 29.0, 35.0),
      AverageRowEntry(3, 35.0, 35.0),
      AverageRowEntry(4, 20.0, 35.0),
      AverageRowEntry(5, 25.0, 35.0),
      AverageRowEntry(6, 25.0, 35.0),
      AverageRowEntry(7, 25.0, 35.0),
      AverageRowEntry(8, 25.0, 35.0),
      AverageRowEntry(9, 25.0, 35.0),
      AverageRowEntry(10, 25.0, 35.0),
    )

    val summary = AverageCalculator.summarize(sampleRows)

    assertEquals(10, summary.validRowCount)
    assertEquals(30.5, summary.rowAverages[0]!!, 1e-6)
    assertEquals(32.0, summary.rowAverages[1]!!, 1e-6)
    assertEquals(35.0, summary.rowAverages[2]!!, 1e-6)
    assertEquals(27.5, summary.rowAverages[3]!!, 1e-6)
    for (i in 4..9) {
      assertEquals(30.0, summary.rowAverages[i]!!, 1e-6)
    }

    assertEquals(30.5, summary.overallAverage!!, 1e-6)
    assertEquals("30.5", AverageCalculator.formatCleanNumber(summary.overallAverage))
    assertEquals("32", AverageCalculator.formatCleanNumber(summary.rowAverages[1]))
    assertEquals("35", AverageCalculator.formatCleanNumber(summary.rowAverages[2]))
    assertEquals("27.5", AverageCalculator.formatCleanNumber(summary.rowAverages[3]))
    assertEquals("30", AverageCalculator.formatCleanNumber(summary.rowAverages[4]))
    assertEquals(35.0, summary.overallMax!!, 1e-6)
    assertEquals(20.0, summary.overallMin!!, 1e-6)
  }

  @Test
  fun singleSideValueAndBlankRows_followExcelAverageSemantics() {
    val rows = listOf(
      AverageRowEntry(1, maxVal = 40.0, minVal = null),
      AverageRowEntry(2, maxVal = null, minVal = 20.0),
      AverageRowEntry(3, maxVal = null, minVal = null),
      AverageRowEntry(4, maxVal = 10.0, minVal = 20.0),
    )

    val summary = AverageCalculator.summarize(rows)

    assertEquals(3, summary.validRowCount)
    assertEquals(40.0, summary.rowAverages[0]!!, 1e-6)
    assertEquals(20.0, summary.rowAverages[1]!!, 1e-6)
    assertNull(summary.rowAverages[2])
    assertEquals(15.0, summary.rowAverages[3]!!, 1e-6)
    assertEquals(25.0, summary.overallAverage!!, 1e-6)
  }

  @Test
  fun emptyTable_returnsNullOverallAverageAndEmDash() {
    val emptyRows = AverageTableRecord.defaultTenEmptyRows()
    val summary = AverageCalculator.summarize(emptyRows)

    assertEquals(0, summary.validRowCount)
    assertNull(summary.overallAverage)
    assertNull(summary.overallMax)
    assertNull(summary.overallMin)
    assertEquals("—", AverageCalculator.formatCleanNumber(summary.overallAverage))
  }

  @Test
  fun averageTableRecord_preservesTitleNotesAndRowCount() {
    val record = AverageTableRecord(
      id = "avg-1",
      title = "Nhiệt độ hàng Hầm 1",
      notes = "Đo lúc 08:00 LT bằng đầu dò chuẩn",
      rows = AverageTableRecord.defaultTenEmptyRows(10),
      overallAverage = 30.5,
    )

    assertEquals("Nhiệt độ hàng Hầm 1", record.title)
    assertEquals("Đo lúc 08:00 LT bằng đầu dò chuẩn", record.notes)
    assertEquals(10, record.rows.size)
    assertEquals(30.5, record.overallAverage!!, 1e-6)
  }
}
