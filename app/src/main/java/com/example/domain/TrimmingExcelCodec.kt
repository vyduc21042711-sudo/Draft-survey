package com.example.domain

import com.example.model.HoldTableEffect
import com.example.model.TrimHydroRow
import com.example.model.TrimTableDraftRow
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

object TrimmingExcelCodec {

  // ---------------- TRIMMING TABLE (.xlsx / .csv) ----------------

  fun exportTrimTableToXlsx(
    rows: List<TrimTableDraftRow>,
    holdNos: List<Int>,
    vesselName: String,
    outputStream: OutputStream
  ) {
    val sortedHolds = holdNos.distinct().sorted()
    val sortedRows = rows.sortedBy { it.draftMeters }
    ZipOutputStream(outputStream).use { zip ->
      writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
      writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
      writeZipEntry(zip, "xl/workbook.xml", workbookXml("TrimmingTable"))
      writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
      writeZipEntry(zip, "xl/styles.xml", STYLES_XML)
      writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildTrimTableSheetXml(sortedRows, sortedHolds, vesselName))
    }
  }

  fun importTrimTableFromBytes(
    bytes: ByteArray,
    holdNosHint: List<Int>,
    fileNameHint: String? = null
  ): Result<Pair<List<TrimTableDraftRow>, List<Int>>> = runCatching {
    val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
    val isLegacyXls = bytes.size >= 4 &&
      bytes[0] == 0xD0.toByte() &&
      bytes[1] == 0xCF.toByte() &&
      bytes[2] == 0x11.toByte() &&
      bytes[3] == 0xE0.toByte()
    require(!isLegacyXls) {
      "File .xls (Excel 97-2003) chưa được hỗ trợ trực tiếp. Vui lòng lưu lại thành .xlsx hoặc .csv."
    }

    val tables: List<List<List<String>>> = if (isZip || fileNameHint?.endsWith(".xlsx", ignoreCase = true) == true) {
      extractSheetTablesFromXlsx(ByteArrayInputStream(bytes))
    } else {
      listOf(parseDelimitedTable(bytes.toString(StandardCharsets.UTF_8)))
    }

    var parsed: Pair<List<TrimTableDraftRow>, List<Int>>? = null
    for (tbl in tables) {
      val candidate = parseTrimTableMatrix(tbl, holdNosHint)
      if (candidate.first.isNotEmpty()) {
        parsed = candidate
        break
      }
    }
    require(parsed != null && parsed.first.isNotEmpty()) {
      "Không đọc được Bảng Trim (cần cột Draft (m) và các cột F / A cho từng hầm)."
    }
    parsed
  }

  fun importTrimTableFromStream(
    inputStream: InputStream,
    holdNosHint: List<Int>,
    fileNameHint: String? = null
  ): Result<Pair<List<TrimTableDraftRow>, List<Int>>> = runCatching {
    importTrimTableFromBytes(inputStream.readBytes(), holdNosHint, fileNameHint).getOrThrow()
  }

  private fun parseTrimTableMatrix(
    table: List<List<String>>,
    holdNosHint: List<Int>
  ): Pair<List<TrimTableDraftRow>, List<Int>> {
    if (table.isEmpty()) return emptyList<TrimTableDraftRow>() to emptyList()

    var headerRowIdx = -1
    var draftCol = -1
    // Map colIndex -> Pair(holdNo, isAft)
    val colSpec = linkedMapOf<Int, Pair<Int, Boolean>>()
    // Map colIndex -> holdNo for combined "F / A" columns
    val combinedColSpec = linkedMapOf<Int, Int>()

    val scanLimit = minOf(30, table.size)
    for (r in 0 until scanLimit) {
      val row = table[r].map { it.trim() }
      val lower = row.map { it.lowercase() }
      val foundDraft = lower.indexOfFirst {
        it.contains("draft") || it.contains("draught") || it.contains("mớn") || it == "d" || it == "t"
      }
      if (foundDraft < 0) continue

      val tempPair = linkedMapOf<Int, Pair<Int, Boolean>>()
      val tempCombined = linkedMapOf<Int, Int>()
      row.forEachIndexed { idx, rawHeader ->
        if (idx == foundDraft) return@forEachIndexed
        val h = rawHeader.lowercase()
        val holdNo = Regex("""(?:ch|hold|ham|hầm|h)\s*#?\s*(\d+)""").find(h)?.groupValues?.getOrNull(1)?.toIntOrNull()
          ?: Regex("""\b(\d+)\b""").find(h)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (holdNo != null) {
          val hasFwd = h.contains("fwd") || h.contains("fore") || h.contains("mũi") || Regex("""\bf\b""").containsMatchIn(h) || h.endsWith("_f") || h.contains(" f ")
          val hasAft = h.contains("aft") || h.contains("lái") || Regex("""\ba\b""").containsMatchIn(h) || h.endsWith("_a") || h.contains(" a ")
          when {
            hasFwd && hasAft -> tempCombined[idx] = holdNo
            hasFwd -> tempPair[idx] = holdNo to false
            hasAft -> tempPair[idx] = holdNo to true
          }
        }
      }
      if (tempPair.isNotEmpty() || tempCombined.isNotEmpty()) {
        headerRowIdx = r
        draftCol = foundDraft
        colSpec.putAll(tempPair)
        combinedColSpec.putAll(tempCombined)
        break
      }
    }

    // Headerless fallback: Draft, CH1_F, CH1_A, CH2_F, CH2_A...
    if (draftCol < 0) draftCol = 0
    val startRow = if (headerRowIdx >= 0) headerRowIdx + 1 else 0
    val rowsOut = mutableListOf<TrimTableDraftRow>()
    val discoveredHolds = linkedSetOf<Int>()

    for (r in startRow until table.size) {
      val row = table[r]
      val draft = parseDouble(row.getOrNull(draftCol), preferSmallDecimal = true) ?: continue
      if (draft < 0.1 || draft > 40.0) continue

      val effects = linkedMapOf<Int, HoldTableEffect>()
      if (colSpec.isNotEmpty() || combinedColSpec.isNotEmpty()) {
        colSpec.forEach { (colIdx, spec) ->
          val v = parseDouble(row.getOrNull(colIdx), preferSmallDecimal = true) ?: 0.0
          val (hNo, isAft) = spec
          discoveredHolds += hNo
          val prev = effects[hNo] ?: HoldTableEffect()
          effects[hNo] = if (isAft) prev.copy(aftCmPer100Mt = v) else prev.copy(fwdCmPer100Mt = v)
        }
        combinedColSpec.forEach { (colIdx, hNo) ->
          val raw = row.getOrNull(colIdx).orEmpty()
          val parts = raw.split("/", "|", ";")
          if (parts.size >= 2) {
            val f = parseDouble(parts[0], preferSmallDecimal = true) ?: 0.0
            val a = parseDouble(parts[1], preferSmallDecimal = true) ?: 0.0
            discoveredHolds += hNo
            effects[hNo] = HoldTableEffect(f, a)
          }
        }
      } else {
        // Fallback paired columns after draft
        val holdsOrder = if (holdNosHint.isNotEmpty()) holdNosHint else (1..((row.size - 1) / 2)).toList()
        holdsOrder.forEachIndexed { idx, hNo ->
          val fIdx = 1 + idx * 2
          val aIdx = 2 + idx * 2
          if (aIdx < row.size) {
            val f = parseDouble(row[fIdx], preferSmallDecimal = true) ?: 0.0
            val a = parseDouble(row[aIdx], preferSmallDecimal = true) ?: 0.0
            discoveredHolds += hNo
            effects[hNo] = HoldTableEffect(f, a)
          }
        }
      }

      if (effects.isNotEmpty()) {
        rowsOut += TrimTableDraftRow(draftMeters = draft, holdEffects = effects)
      }
    }
    return rowsOut.distinctBy { "%.4f".format(it.draftMeters) }.sortedBy { it.draftMeters } to discoveredHolds.sorted()
  }

  // ---------------- TRIM HYDROSTATIC TABLE (.xlsx / .csv) ----------------

  fun exportTrimHydroToXlsx(
    rows: List<TrimHydroRow>,
    vesselName: String,
    outputStream: OutputStream
  ) {
    val sortedRows = rows.sortedBy { it.draftMeters }
    ZipOutputStream(outputStream).use { zip ->
      writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
      writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
      writeZipEntry(zip, "xl/workbook.xml", workbookXml("Hydrostatic"))
      writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
      writeZipEntry(zip, "xl/styles.xml", STYLES_XML)
      writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildTrimHydroSheetXml(sortedRows, vesselName))
    }
  }

  fun importTrimHydroFromBytes(
    bytes: ByteArray,
    fileNameHint: String? = null
  ): Result<List<TrimHydroRow>> = runCatching {
    val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
    val isLegacyXls = bytes.size >= 4 &&
      bytes[0] == 0xD0.toByte() &&
      bytes[1] == 0xCF.toByte() &&
      bytes[2] == 0x11.toByte() &&
      bytes[3] == 0xE0.toByte()
    require(!isLegacyXls) {
      "File .xls (Excel 97-2003) chưa được hỗ trợ trực tiếp. Vui lòng lưu lại thành .xlsx hoặc .csv."
    }

    val tables: List<List<List<String>>> = if (isZip || fileNameHint?.endsWith(".xlsx", ignoreCase = true) == true) {
      extractSheetTablesFromXlsx(ByteArrayInputStream(bytes))
    } else {
      listOf(parseDelimitedTable(bytes.toString(StandardCharsets.UTF_8)))
    }

    val allRows = mutableListOf<TrimHydroRow>()
    for (tbl in tables) {
      val parsed = parseTrimHydroMatrix(tbl)
      if (parsed.isNotEmpty()) {
        allRows += parsed
      }
    }
    require(allRows.isNotEmpty()) {
      "Không đọc được dữ liệu thủy tĩnh. Cần các cột Draft, TPC, MTC (hoặc MCTC), và LCF."
    }
    allRows.distinctBy { "%.4f".format(it.draftMeters) }.sortedBy { it.draftMeters }
  }

  fun importTrimHydroFromStream(
    inputStream: InputStream,
    fileNameHint: String? = null
  ): Result<List<TrimHydroRow>> = runCatching {
    importTrimHydroFromBytes(inputStream.readBytes(), fileNameHint).getOrThrow()
  }

  private fun parseTrimHydroMatrix(table: List<List<String>>): List<TrimHydroRow> {
    if (table.isEmpty()) return emptyList()
    var headerRowIdx = -1
    var draftCol = -1
    var tpcCol = -1
    var mtcCol = -1
    var lcfCol = -1

    val scanLimit = minOf(40, table.size)
    for (r in 0 until scanLimit) {
      val current = table[r].map { it.lowercase().trim() }
      val next = if (r + 1 < table.size) table[r + 1].map { it.lowercase().trim() } else emptyList()
      val colCount = maxOf(current.size, next.size)
      val merged = (0 until colCount).map { idx ->
        listOf(current.getOrElse(idx) { "" }, next.getOrElse(idx) { "" })
          .filter { it.isNotBlank() }
          .joinToString(" ")
      }

      for (rowCells in listOf(current, merged)) {
        val dCol = rowCells.indexOfFirst { h ->
          h.contains("draft") || h.contains("draught") || h.contains("mớn") || h == "d" || h == "t" || h.startsWith("d (") || h.startsWith("t (")
        }
        val tCol = rowCells.indexOfFirst { it.contains("tpc") || it.contains("tp1") || it.contains("t/cm") || it.contains("mt/cm") }
        val mCol = rowCells.indexOfFirst { it.contains("mtc") || it.contains("mct") || it.contains("mt1") || it.contains("moment") }
        if (dCol >= 0 && (tCol >= 0 || mCol >= 0)) {
          headerRowIdx = if (rowCells === merged && next.any { it.contains("m") || it.contains("cm") }) r + 1 else r
          draftCol = dCol
          tpcCol = tCol
          mtcCol = mCol
          lcfCol = rowCells.indexOfFirst { it.contains("lcf") || it.contains("xf") || it.contains("floatation") || it.contains("tâm nổi") }
          break
        }
      }
      if (headerRowIdx >= 0) break
    }

    if (draftCol < 0) {
      draftCol = 0
      tpcCol = 1
      mtcCol = 2
      lcfCol = 3
    }
    val startRow = if (headerRowIdx >= 0) headerRowIdx + 1 else 0
    val result = mutableListOf<TrimHydroRow>()
    for (r in startRow until table.size) {
      val row = table[r]
      val draft = parseDouble(row.getOrNull(draftCol), preferSmallDecimal = true) ?: continue
      if (draft < 0.0 || draft > 45.0) continue
      val tpc = if (tpcCol >= 0) parseDouble(row.getOrNull(tpcCol), preferSmallDecimal = true) ?: continue else continue
      val mtc = if (mtcCol >= 0) parseDouble(row.getOrNull(mtcCol), preferSmallDecimal = true) ?: 0.0 else 0.0
      val lcf = if (lcfCol >= 0) parseDouble(row.getOrNull(lcfCol), preferSmallDecimal = true) ?: 0.0 else 0.0
      if (tpc <= 0.0) continue
      result += TrimHydroRow(draftMeters = draft, tpc = tpc, mtc = mtc.coerceAtLeast(1.0), lcfInput = lcf)
    }
    return result
  }

  // ---------------- XML / ZIP HELPERS ----------------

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

  private fun extractSheetTablesFromXlsx(inputStream: InputStream): List<List<List<String>>> {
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
    return sheetEntries.map { (_, bytes) ->
      parseSheetXml(ByteArrayInputStream(bytes), sharedStrings)
    }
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
        if (colIdx >= 0) rowMap[colIdx] = resolved.trim()
      }
      if (rowMap.isNotEmpty()) {
        val maxCol = rowMap.keys.maxOrNull() ?: 0
        val rowList = (0..maxCol).map { idx -> rowMap[idx] ?: "" }
        if (rowList.any { it.isNotBlank() }) rows += rowList
      }
    }
    return rows
  }

  private fun columnRefToIndex(cellRef: String): Int {
    var col = 0
    for (ch in cellRef) {
      if (ch.isLetter()) col = col * 26 + (ch.uppercaseChar() - 'A' + 1) else break
    }
    return (col - 1).coerceAtLeast(0)
  }

  private fun parseDouble(raw: String?, preferSmallDecimal: Boolean = false): Double? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
      .replace("\u00A0", "")
      .replace(" ", "")
      .replace("+", "")
      .replace(Regex("""(?i)(mt|tons?|m3|m³|cm|m)$"""), "")
      .trim()
    if (trimmed.isEmpty()) return null
    val cleaned = when {
      trimmed.contains('.') && trimmed.contains(',') -> {
        if (trimmed.lastIndexOf(',') > trimmed.lastIndexOf('.')) {
          trimmed.replace(".", "").replace(',', '.')
        } else trimmed.replace(",", "")
      }
      trimmed.contains(',') -> {
        val afterComma = trimmed.substringAfterLast(',')
        val commaCount = trimmed.count { it == ',' }
        if (commaCount == 1 && (afterComma.length <= 2 || (preferSmallDecimal && afterComma.length <= 4))) {
          trimmed.replace(',', '.')
        } else trimmed.replace(",", "")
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

  private fun colRef(index: Int): String {
    var i = index
    val sb = StringBuilder()
    while (i >= 0) {
      sb.insert(0, ('A' + (i % 26)))
      i = i / 26 - 1
    }
    return sb.toString()
  }

  private fun buildTrimTableSheetXml(
    rows: List<TrimTableDraftRow>,
    holdNos: List<Int>,
    vesselName: String
  ): String {
    val sb = StringBuilder()
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
    sb.append("""<row r="1"><c r="A1" t="inlineStr" s="1"><is><t>${escXml("TRIMMING TABLE 100MT - $vesselName")}</t></is></c></row>""")

    val headers = buildList {
      add("Draft (m)")
      holdNos.forEach { hNo ->
        add("CH$hNo F (cm)")
        add("CH$hNo A (cm)")
      }
    }
    sb.append("""<row r="2">""")
    headers.forEachIndexed { idx, h ->
      sb.append("""<c r="${colRef(idx)}2" t="inlineStr" s="1"><is><t>${escXml(h)}</t></is></c>""")
    }
    sb.append("""</row>""")

    rows.forEachIndexed { rIdx, row ->
      val rNum = rIdx + 3
      sb.append("""<row r="$rNum">""")
      sb.append("""<c r="${colRef(0)}$rNum"><v>${row.draftMeters}</v></c>""")
      holdNos.forEachIndexed { hIdx, hNo ->
        val eff = row.holdEffects[hNo] ?: HoldTableEffect()
        sb.append("""<c r="${colRef(1 + hIdx * 2)}$rNum"><v>${eff.fwdCmPer100Mt}</v></c>""")
        sb.append("""<c r="${colRef(2 + hIdx * 2)}$rNum"><v>${eff.aftCmPer100Mt}</v></c>""")
      }
      sb.append("""</row>""")
    }
    sb.append("""</sheetData></worksheet>""")
    return sb.toString()
  }

  private fun buildTrimHydroSheetXml(rows: List<TrimHydroRow>, vesselName: String): String {
    val sb = StringBuilder()
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
    sb.append("""<row r="1"><c r="A1" t="inlineStr" s="1"><is><t>${escXml("HYDROSTATIC TABLE (TRIM) - $vesselName")}</t></is></c></row>""")
    val headers = listOf("Draft (m)", "TPC (t/cm)", "MTC (t.m/cm)", "LCF (m)")
    sb.append("""<row r="2">""")
    headers.forEachIndexed { idx, h ->
      sb.append("""<c r="${colRef(idx)}2" t="inlineStr" s="1"><is><t>${escXml(h)}</t></is></c>""")
    }
    sb.append("""</row>""")
    rows.forEachIndexed { rIdx, row ->
      val rNum = rIdx + 3
      sb.append("""<row r="$rNum">""")
      sb.append("""<c r="A$rNum"><v>${row.draftMeters}</v></c>""")
      sb.append("""<c r="B$rNum"><v>${row.tpc}</v></c>""")
      sb.append("""<c r="C$rNum"><v>${row.mtc}</v></c>""")
      sb.append("""<c r="D$rNum"><v>${row.lcfInput}</v></c>""")
      sb.append("""</row>""")
    }
    sb.append("""</sheetData></worksheet>""")
    return sb.toString()
  }

  private fun workbookXml(sheetName: String) = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escXml(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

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
