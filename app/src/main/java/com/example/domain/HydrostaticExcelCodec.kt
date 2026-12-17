package com.example.domain

import com.example.model.HydrostaticRow
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

object HydrostaticExcelCodec {

  fun importFromBytes(bytes: ByteArray, fileNameHint: String? = null): Result<List<HydrostaticRow>> {
    return runCatching {
      val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
      val isLegacyXls = bytes.size >= 4 &&
        bytes[0] == 0xD0.toByte() &&
        bytes[1] == 0xCF.toByte() &&
        bytes[2] == 0x11.toByte() &&
        bytes[3] == 0xE0.toByte()

      require(!isLegacyXls) {
        "File .xls (Excel 97-2003) chưa được hỗ trợ trực tiếp. Vui lòng lưu lại thành .xlsx hoặc .csv rồi nhập."
      }

      val rows: List<HydrostaticRow> = if (isZip || fileNameHint?.endsWith(".xlsx", ignoreCase = true) == true) {
        extractAllRowsFromXlsx(ByteArrayInputStream(bytes))
      } else {
        val table = parseDelimitedTable(bytes.toString(StandardCharsets.UTF_8))
        extractHydrostaticRows(table)
      }

      require(rows.isNotEmpty()) {
        "Không tìm thấy dữ liệu hợp lệ. Cần tối thiểu cột Draft (Mớn nước) và Displacement (Lượng chiếm nước)."
      }
      rows
        .distinctBy { "%.4f".format(it.draft) }
        .sortedBy { it.draft }
    }
  }

  fun importFromStream(inputStream: InputStream, fileNameHint: String? = null): Result<List<HydrostaticRow>> {
    return runCatching {
      val bytes = inputStream.readBytes()
      importFromBytes(bytes, fileNameHint).getOrThrow()
    }
  }

  fun exportToXlsx(rows: List<HydrostaticRow>, vesselName: String, outputStream: OutputStream) {
    val sorted = rows.sortedBy { it.draft }
    ZipOutputStream(outputStream).use { zip ->
      writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
      writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
      writeZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
      writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
      writeZipEntry(zip, "xl/styles.xml", STYLES_XML)
      writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildSheet1Xml(sorted, vesselName))
    }
  }

  fun exportToCsvBytes(rows: List<HydrostaticRow>): ByteArray {
    val sorted = rows.sortedBy { it.draft }
    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM for Excel
    sb.appendLine("Draft (m),Displacement (MT),TPC (MT/cm),LCF (m),MTC (MT.m/cm)")
    sorted.forEach { row ->
      sb.appendLine("${row.draft},${row.displacement},${row.tpc},${row.lcf},${row.mtc}")
    }
    return sb.toString().toByteArray(StandardCharsets.UTF_8)
  }

  private fun parseDelimitedTable(rawText: String): List<List<String>> {
    val cleaned = rawText.removePrefix("\uFEFF")
    val lines = cleaned.lines().filter { it.isNotBlank() }
    if (lines.isEmpty()) return emptyList()
    val sampleLine = lines.first()
    val delimiter = when {
      sampleLine.contains('\t') -> '\t'
      sampleLine.count { it == ';' } >= sampleLine.count { it == ',' } && sampleLine.contains(';') -> ';'
      else -> ','
    }
    return lines.map { line -> splitCsvLine(line, delimiter) }
  }

  private fun splitCsvLine(line: String, delimiter: Char): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    for (ch in line) {
      when {
        ch == '"' -> inQuotes = !inQuotes
        ch == delimiter && !inQuotes -> {
          result += current.toString().trim()
          current.clear()
        }
        else -> current.append(ch)
      }
    }
    result += current.toString().trim()
    return result
  }

  private fun extractAllRowsFromXlsx(inputStream: InputStream): List<HydrostaticRow> {
    val entries = mutableMapOf<String, ByteArray>()
    ZipInputStream(inputStream).use { zip ->
      var entry: ZipEntry? = zip.nextEntry
      while (entry != null) {
        if (!entry.isDirectory) {
          entries[entry.name] = zip.readBytes()
        }
        entry = zip.nextEntry
      }
    }

    val sharedStrings = entries["xl/sharedStrings.xml"]
      ?.let { parseSharedStrings(ByteArrayInputStream(it)) }
      ?: emptyList()

    val sheetEntries = entries.entries
      .filter {
        val lower = it.key.lowercase()
        lower.startsWith("xl/worksheets/") && lower.endsWith(".xml")
      }
      .sortedWith(
        compareBy<Map.Entry<String, ByteArray>> {
          Regex("""sheet(\d+)\.xml$""", RegexOption.IGNORE_CASE).find(it.key)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: Int.MAX_VALUE
        }.thenBy { it.key }
      )

    require(sheetEntries.isNotEmpty()) {
      "File Excel không chứa trang tính (worksheet)."
    }

    // Parse every sheet: if multiple sheets contain hydrostatic tables (e.g., split by draft range), combine all valid rows
    val extractedPerSheet = sheetEntries.map { (_, bytes) ->
      val table = parseSheetXml(ByteArrayInputStream(bytes), sharedStrings)
      extractHydrostaticRows(table)
    }.filter { it.isNotEmpty() }

    if (extractedPerSheet.isEmpty()) return emptyList()
    if (extractedPerSheet.size == 1) return extractedPerSheet.first()

    // Check if sheets represent disjoint draft ranges (multi-page workbook) vs auxiliary small summary sheet
    val maxSheetSize = extractedPerSheet.maxOf { it.size }
    val combined = mutableListOf<HydrostaticRow>()
    extractedPerSheet.forEach { sheetRows ->
      if (sheetRows.size >= 5 || sheetRows.size == maxSheetSize) {
        combined += sheetRows
      }
    }
    return if (combined.isNotEmpty()) combined else extractedPerSheet.maxBy { it.size }
  }

  private fun newSecureDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
    isNamespaceAware = false
    runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
    runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
    runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
  }.newDocumentBuilder()

  private fun parseSharedStrings(inputStream: InputStream): List<String> {
    val doc = newSecureDocumentBuilder().parse(inputStream)
    val siNodes = doc.getElementsByTagName("si")
    val strings = ArrayList<String>(siNodes.length)
    for (i in 0 until siNodes.length) {
      val siEl = siNodes.item(i) as? Element ?: continue
      val tNodes = siEl.getElementsByTagName("t")
      val sb = StringBuilder()
      for (j in 0 until tNodes.length) {
        sb.append(tNodes.item(j).textContent ?: "")
      }
      strings += sb.toString()
    }
    return strings
  }

  private fun parseSheetXml(inputStream: InputStream, sharedStrings: List<String>): List<List<String>> {
    val doc = newSecureDocumentBuilder().parse(inputStream)
    val rowNodes = doc.getElementsByTagName("row")
    val rows = mutableListOf<List<String>>()

    for (i in 0 until rowNodes.length) {
      val rowEl = rowNodes.item(i) as? Element ?: continue
      val cellNodes = rowEl.getElementsByTagName("c")
      val rowMap = mutableMapOf<Int, String>()

      for (j in 0 until cellNodes.length) {
        val cellEl = cellNodes.item(j) as? Element ?: continue
        val ref = cellEl.getAttribute("r")
        val colIdx = if (ref.isNotBlank()) columnRefToIndex(ref) else rowMap.size
        val cellType = cellEl.getAttribute("t")

        val resolved = when (cellType) {
          "s" -> {
            val vText = cellEl.getElementsByTagName("v").item(0)?.textContent?.trim().orEmpty()
            vText.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
          }
          "inlineStr" -> {
            val tNodes = cellEl.getElementsByTagName("t")
            buildString {
              for (k in 0 until tNodes.length) {
                append(tNodes.item(k).textContent ?: "")
              }
            }
          }
          else -> {
            cellEl.getElementsByTagName("v").item(0)?.textContent?.trim()
              ?: cellEl.getElementsByTagName("t").item(0)?.textContent?.trim()
              ?: ""
          }
        }

        if (colIdx >= 0) {
          rowMap[colIdx] = resolved.trim()
        }
      }

      if (rowMap.isNotEmpty()) {
        val maxCol = rowMap.keys.maxOrNull() ?: 0
        val rowList = (0..maxCol).map { idx -> rowMap[idx] ?: "" }
        if (rowList.any { it.isNotBlank() }) {
          rows += rowList
        }
      }
    }
    return rows
  }

  private fun columnRefToIndex(cellRef: String): Int {
    var col = 0
    for (ch in cellRef) {
      if (ch.isLetter()) {
        col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
      } else {
        break
      }
    }
    return (col - 1).coerceAtLeast(0)
  }

  private fun extractHydrostaticRows(table: List<List<String>>): List<HydrostaticRow> {
    if (table.isEmpty()) return emptyList()

    var headerRowIdx = -1
    var draftCol = -1
    var dispCol = -1
    var tpcCol = -1
    var lcfCol = -1
    var mtcCol = -1

    val scanLimit = minOf(60, table.size)
    for (r in 0 until scanLimit) {
      val current = table[r].map { it.lowercase().trim() }
      val next = if (r + 1 < table.size) table[r + 1].map { it.lowercase().trim() } else emptyList()
      val colCount = maxOf(current.size, next.size)
      val mergedHeaders = (0 until colCount).map { idx ->
        listOf(current.getOrElse(idx) { "" }, next.getOrElse(idx) { "" })
          .filter { it.isNotBlank() }
          .joinToString(" ")
      }

      fun findCol(candidates: List<String>, predicate: (String) -> Boolean): Int =
        candidates.indexOfFirst(predicate)

      // Check single row first, then merged 2-row headers
      for (rowCells in listOf(current, mergedHeaders)) {
        val foundDraft = findCol(rowCells) { h ->
          h.contains("draft") || h.contains("draught") || h.contains("mớn") || h == "d" || h == "t" || h.startsWith("d (") || h.startsWith("t (")
        }
        val foundDisp = findCol(rowCells) { h ->
          h.contains("disp") || h.contains("chiếm") || h.contains("δ") || h == "sw" || h.contains("tonnage")
        }
        if (foundDraft >= 0 && foundDisp >= 0) {
          headerRowIdx = if (rowCells === mergedHeaders && next.any { it.contains("m") || it.contains("mt") }) r + 1 else r
          draftCol = foundDraft
          dispCol = foundDisp
          tpcCol = findCol(rowCells) { it.contains("tpc") || it.contains("tp1") || it.contains("tons/cm") || it.contains("mt/cm") }
          lcfCol = findCol(rowCells) { it.contains("lcf") || it.contains("xf") || it.contains("floatation") || it.contains("tâm nổi") }
          mtcCol = findCol(rowCells) { it.contains("mtc") || it.contains("mct") || it.contains("mt1") || it.contains("moment") }
          break
        }
      }
      if (headerRowIdx >= 0) break
    }

    // Headerless fallback: assume standard 5 columns [Draft, Disp, TPC, LCF, MTC]
    if (draftCol < 0) draftCol = 0
    if (dispCol < 0) dispCol = 1
    if (headerRowIdx < 0) {
      if (tpcCol < 0) tpcCol = 2
      if (lcfCol < 0) lcfCol = 3
      if (mtcCol < 0) mtcCol = 4
    }

    val startRow = if (headerRowIdx >= 0) headerRowIdx + 1 else 0
    val result = mutableListOf<HydrostaticRow>()

    for (r in startRow until table.size) {
      val row = table[r]
      val draft = parseDouble(row.getOrNull(draftCol), preferSmallDecimal = true) ?: continue
      val disp = parseDouble(row.getOrNull(dispCol)) ?: continue
      if (draft < 0.0 || draft > 45.0 || disp <= 0.0) continue
      val tpc = if (tpcCol >= 0) parseDouble(row.getOrNull(tpcCol), preferSmallDecimal = true) ?: 0.0 else 0.0
      val lcf = if (lcfCol >= 0) parseDouble(row.getOrNull(lcfCol), preferSmallDecimal = true) ?: 0.0 else 0.0
      val mtc = if (mtcCol >= 0) parseDouble(row.getOrNull(mtcCol)) ?: 0.0 else 0.0
      result += HydrostaticRow(
        draft = draft,
        displacement = disp,
        tpc = tpc,
        lcf = lcf,
        mtc = mtc
      )
    }
    return result
  }

  private fun parseDouble(raw: String?, preferSmallDecimal: Boolean = false): Double? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
      .replace("\u00A0", "")
      .replace(" ", "")
      .replace(Regex("""(?i)(mt|tons?|m3|m³|cm|m)$"""), "")
      .trim()
    if (trimmed.isEmpty()) return null

    val cleaned = when {
      // Both '.' and ',' present -> determine which is thousands vs decimal
      trimmed.contains('.') && trimmed.contains(',') -> {
        if (trimmed.lastIndexOf(',') > trimmed.lastIndexOf('.')) {
          trimmed.replace(".", "").replace(',', '.')
        } else {
          trimmed.replace(",", "")
        }
      }
      // Only ',' present
      trimmed.contains(',') -> {
        val afterComma = trimmed.substringAfterLast(',')
        val commaCount = trimmed.count { it == ',' }
        if (commaCount == 1 && (afterComma.length <= 2 || (preferSmallDecimal && afterComma.length <= 4))) {
          trimmed.replace(',', '.')
        } else {
          trimmed.replace(",", "")
        }
      }
      else -> trimmed
    }
    return cleaned.toDoubleOrNull()
  }

  private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
    zip.putNextEntry(ZipEntry(name))
    zip.write(content.toByteArray(StandardCharsets.UTF_8))
    zip.closeEntry()
  }

  private fun escXml(text: String): String = text
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&apos;")

  private fun colLetter(index: Int): String = ('A' + index).toString()

  private fun buildSheet1Xml(rows: List<HydrostaticRow>, vesselName: String): String {
    val sb = StringBuilder()
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
    sb.append("""<sheetData>""")

    // Row 1: Title
    sb.append("""<row r="1"><c r="A1" t="inlineStr" s="1"><is><t>${escXml("HYDROSTATIC TABLE - $vesselName")}</t></is></c></row>""")

    // Row 2: Headers
    val headers = listOf("Draft (m)", "Displacement (MT)", "TPC (MT/cm)", "LCF (m)", "MTC (MT.m/cm)")
    sb.append("""<row r="2">""")
    headers.forEachIndexed { idx, h ->
      sb.append("""<c r="${colLetter(idx)}2" t="inlineStr" s="1"><is><t>${escXml(h)}</t></is></c>""")
    }
    sb.append("""</row>""")

    // Data rows starting at Row 3
    rows.forEachIndexed { idx, row ->
      val rNum = idx + 3
      sb.append("""<row r="$rNum">""")
      sb.append("""<c r="A$rNum"><v>${row.draft}</v></c>""")
      sb.append("""<c r="B$rNum"><v>${row.displacement}</v></c>""")
      sb.append("""<c r="C$rNum"><v>${row.tpc}</v></c>""")
      sb.append("""<c r="D$rNum"><v>${row.lcf}</v></c>""")
      sb.append("""<c r="E$rNum"><v>${row.mtc}</v></c>""")
      sb.append("""</row>""")
    }

    sb.append("""</sheetData></worksheet>""")
    return sb.toString()
  }

  private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

  private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

  private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="HydrostaticTable" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

  private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

  private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""
}
