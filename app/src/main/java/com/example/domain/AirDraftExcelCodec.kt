package com.example.domain

import com.example.data.local.AppLanguage
import com.example.model.AirDraftSavedRun
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object AirDraftExcelCodec {

  fun exportRunsToXlsxBytes(
    runs: List<AirDraftSavedRun>,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ): ByteArray {
    val out = ByteArrayOutputStream()
    exportRunsToXlsx(runs, out, language)
    return out.toByteArray()
  }

  fun exportRunsToXlsx(
    runs: List<AirDraftSavedRun>,
    outputStream: OutputStream,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ) {
    val ordered = runs.sortedBy { it.createdAtMillis }
    ZipOutputStream(outputStream).use { zip ->
      writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
      writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
      writeZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
      writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
      writeZipEntry(zip, "xl/styles.xml", STYLES_XML)
      writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildSummarySheetXml(ordered, language))
      writeZipEntry(zip, "xl/worksheets/sheet2.xml", buildDetailSheetXml(ordered, language))
    }
  }

  private fun buildSummarySheetXml(runs: List<AirDraftSavedRun>, language: AppLanguage): String {
    val isEn = language == AppLanguage.ENGLISH
    val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    val allHoldNumbers = runs
      .flatMap { r -> r.hatches.map { it.holdNo } }
      .distinct()
      .sorted()

    val sb = StringBuilder()
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
    sb.append("""<cols>""")
    sb.append("""<col min="1" max="1" width="8" customWidth="1"/>""")
    sb.append("""<col min="2" max="2" width="18" customWidth="1"/>""")
    sb.append("""<col min="3" max="3" width="22" customWidth="1"/>""")
    sb.append("""<col min="4" max="4" width="12" customWidth="1"/>""")
    sb.append("""<col min="5" max="5" width="22" customWidth="1"/>""")
    sb.append("""<col min="6" max="10" width="13" customWidth="1"/>""")
    sb.append("""<col min="11" max="11" width="17" customWidth="1"/>""")
    val endColIdx = 11 + allHoldNumbers.size + 1
    sb.append("""<col min="12" max="$endColIdx" width="15" customWidth="1"/>""")
    sb.append("""</cols>""")
    sb.append("""<sheetData>""")

    val titleText = if (isEn) {
      "AIR DRAFT CALCULATION LOG — MULTI-RUN SUMMARY"
    } else {
      "BANG TONG HOP TINH AIR DRAFT — NHIEU LAN LUU"
    }
    sb.append("""<row r="1" ht="24" customHeight="1">""")
    sb.append("""<c r="A1" t="inlineStr" s="1"><is><t>${escXml(titleText)}</t></is></c>""")
    sb.append("""</row>""")

    val headers = buildList {
      add(if (isEn) "Run #" else "Lan #")
      add(if (isEn) "Saved Time" else "Thoi gian")
      add(if (isEn) "Run Label" else "Ten lan tinh")
      add(if (isEn) "Stage" else "Giai doan")
      add(if (isEn) "Vessel" else "Ten tau")
      add("LBP (m)")
      add("Fwd FP (m)")
      add("Aft AP (m)")
      add("Trim (m)")
      add(if (isEn) "Highest Hatch" else "Ham cao nhat")
      add(if (isEn) "Highest Air Draft (m)" else "Air Draft Max (m)")
      allHoldNumbers.forEach { holdNo ->
        add("Hatch $holdNo AD (m)")
      }
      add(if (isEn) "Notes" else "Ghi chu")
    }

    sb.append("""<row r="2" ht="22" customHeight="1">""")
    headers.forEachIndexed { cIdx, h ->
      sb.append("""<c r="${colRef(cIdx)}2" t="inlineStr" s="2"><is><t>${escXml(h)}</t></is></c>""")
    }
    sb.append("""</row>""")

    runs.forEachIndexed { idx, run ->
      val rNum = idx + 3
      val timeStr = dateFmt.format(Date(run.createdAtMillis))
      val byHold = run.hatches.associateBy { it.holdNo }
      sb.append("""<row r="$rNum" ht="19" customHeight="1">""")
      var c = 0
      sb.append("""<c r="${colRef(c++)}$rNum" s="3"><v>${idx + 1}</v></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(timeStr)}</t></is></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(run.runLabel.ifBlank { "Run #${idx + 1}" })}</t></is></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(run.stageTag.ifBlank { "-" })}</t></is></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(run.vesselName)}</t></is></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(run.lbp, 2)}</v></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(run.fwdDraftM, 3)}</v></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(run.aftDraftM, 3)}</v></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(run.trimMeters, 3)}</v></c>""")
      sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="5"><is><t>${escXml(run.highestHatchName.ifBlank { "-" })}</t></is></c>""")
      if (run.highestAirDraftM != null) {
        sb.append("""<c r="${colRef(c++)}$rNum" s="5"><v>${fmtRaw(run.highestAirDraftM, 3)}</v></c>""")
      } else {
        sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>-</t></is></c>""")
      }
      allHoldNumbers.forEach { holdNo ->
        val ad = byHold[holdNo]?.airDraftM
        if (ad != null) {
          val cellStyle = if (byHold[holdNo]?.isHighestPoint == true) 5 else 4
          sb.append("""<c r="${colRef(c++)}$rNum" s="$cellStyle"><v>${fmtRaw(ad, 3)}</v></c>""")
        } else {
          sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>-</t></is></c>""")
        }
      }
      sb.append("""<c r="${colRef(c)}$rNum" t="inlineStr" s="3"><is><t>${escXml(run.notes)}</t></is></c>""")
      sb.append("""</row>""")
    }

    sb.append("""</sheetData></worksheet>""")
    return sb.toString()
  }

  private fun buildDetailSheetXml(runs: List<AirDraftSavedRun>, language: AppLanguage): String {
    val isEn = language == AppLanguage.ENGLISH
    val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    val sb = StringBuilder()
    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
    sb.append("""<cols>""")
    sb.append("""<col min="1" max="1" width="8" customWidth="1"/>""")
    sb.append("""<col min="2" max="2" width="18" customWidth="1"/>""")
    sb.append("""<col min="3" max="3" width="22" customWidth="1"/>""")
    sb.append("""<col min="4" max="4" width="20" customWidth="1"/>""")
    sb.append("""<col min="5" max="5" width="14" customWidth="1"/>""")
    sb.append("""<col min="6" max="11" width="16" customWidth="1"/>""")
    sb.append("""</cols>""")
    sb.append("""<sheetData>""")

    val titleText = if (isEn) {
      "AIR DRAFT PER-HATCH DETAIL — ALL EXPORTED RUNS"
    } else {
      "CHI TIET AIR DRAFT TUNG HAM — TAT CA CAC LAN LUU"
    }
    sb.append("""<row r="1" ht="24" customHeight="1">""")
    sb.append("""<c r="A1" t="inlineStr" s="1"><is><t>${escXml(titleText)}</t></is></c>""")
    sb.append("""</row>""")

    val headers = listOf(
      if (isEn) "Run #" else "Lan #",
      if (isEn) "Saved Time" else "Thoi gian",
      if (isEn) "Run Label" else "Ten lan tinh",
      if (isEn) "Vessel" else "Ten tau",
      if (isEn) "Hatch" else "Ham hang",
      "LCG Mid (m)",
      "From FP (m)",
      "Draft @ Hatch (m)",
      "Ht Keel->Hatch (m)",
      "Air Draft (m)",
      if (isEn) "Highest Point" else "Diem cao nhat"
    )

    sb.append("""<row r="2" ht="22" customHeight="1">""")
    headers.forEachIndexed { cIdx, h ->
      sb.append("""<c r="${colRef(cIdx)}2" t="inlineStr" s="2"><is><t>${escXml(h)}</t></is></c>""")
    }
    sb.append("""</row>""")

    var rNum = 3
    runs.forEachIndexed { runIdx, run ->
      val timeStr = dateFmt.format(Date(run.createdAtMillis))
      val label = run.runLabel.ifBlank { "Run #${runIdx + 1}" }
      run.hatches.sortedBy { it.holdNo }.forEach { hatch ->
        val rowStyle = if (hatch.isHighestPoint) 5 else 4
        val textStyle = if (hatch.isHighestPoint) 5 else 3
        sb.append("""<row r="$rNum" ht="18" customHeight="1">""")
        var c = 0
        sb.append("""<c r="${colRef(c++)}$rNum" s="3"><v>${runIdx + 1}</v></c>""")
        sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(timeStr)}</t></is></c>""")
        sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(label)}</t></is></c>""")
        sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>${escXml(run.vesselName)}</t></is></c>""")
        sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="$textStyle"><is><t>${escXml(hatch.name)}</t></is></c>""")
        sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(hatch.lcgMeters, 2)}</v></c>""")
        sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(hatch.fromFpMeters, 2)}</v></c>""")
        if (hatch.draftAtHatchM != null) {
          sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(hatch.draftAtHatchM, 3)}</v></c>""")
        } else {
          sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>-</t></is></c>""")
        }
        if (hatch.keelToHatchHeightM != null) {
          sb.append("""<c r="${colRef(c++)}$rNum" s="4"><v>${fmtRaw(hatch.keelToHatchHeightM, 3)}</v></c>""")
        } else {
          sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>-</t></is></c>""")
        }
        if (hatch.airDraftM != null) {
          sb.append("""<c r="${colRef(c++)}$rNum" s="$rowStyle"><v>${fmtRaw(hatch.airDraftM, 3)}</v></c>""")
        } else {
          sb.append("""<c r="${colRef(c++)}$rNum" t="inlineStr" s="3"><is><t>-</t></is></c>""")
        }
        val highLabel = if (hatch.isHighestPoint) (if (isEn) "HIGHEST" else "CAO NHAT") else ""
        sb.append("""<c r="${colRef(c)}$rNum" t="inlineStr" s="$textStyle"><is><t>$highLabel</t></is></c>""")
        sb.append("""</row>""")
        rNum++
      }
    }

    sb.append("""</sheetData></worksheet>""")
    return sb.toString()
  }

  private fun fmtRaw(v: Double, dec: Int): String = "%.${dec}f".format(Locale.US, v)

  private fun colRef(index: Int): String {
    var n = index
    val sb = StringBuilder()
    do {
      val rem = n % 26
      sb.append(('A' + rem))
      n = (n / 26) - 1
    } while (n >= 0)
    return sb.reverse().toString()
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

  private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats.org/spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

  private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

  private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Summary_Runs" sheetId="1" r:id="rId1"/>
    <sheet name="Hatches_Detail" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

  private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

  private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="0.000"/>
  </numFmts>
  <fonts count="4">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FF0F4C81"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF065F46"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F4C81"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD1FAE5"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="6">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
    <xf numFmtId="164" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
