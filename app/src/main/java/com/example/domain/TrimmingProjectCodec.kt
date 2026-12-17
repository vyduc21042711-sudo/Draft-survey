package com.example.domain

import com.example.data.local.AppLanguage
import com.example.model.HoldTableEffect
import com.example.model.HoldTrimSpec
import com.example.model.LongitudinalSignMode
import com.example.model.TrimHydroRow
import com.example.model.TrimTableDraftRow
import com.example.model.TrimmingHoldCountMode
import com.example.model.TrimmingMethod
import com.example.model.TrimmingProject

data class TrimmingImportResult(
  val project: TrimmingProject,
  val formatDetected: String,
  val importedHoldCount: Int,
)

object TrimmingProjectCodec {

  private fun jsonEsc(raw: String): String = buildString(raw.length + 8) {
    for (ch in raw) {
      when (ch) {
        '\\' -> append("\\\\")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> append(ch)
      }
    }
  }

  fun toExtraPayloadJson(project: TrimmingProject): String {
    val sortedTable = project.trimTableRows.sortedBy { it.draftMeters }
    val sortedHydro = project.hydroRows.sortedBy { it.draftMeters }
    return buildString {
      append("{")
      append("\"holdCountMode\":\"${jsonEsc(project.holdCountModeEnum.code)}\",")
      append("\"selectedHoldNos\":[${project.selectedHoldNos.joinToString(",")}],")
      append("\"dfPort\":${project.dfPort},")
      append("\"dfStbd\":${project.dfStbd},")
      append("\"dmPort\":${project.dmPort},")
      append("\"dmStbd\":${project.dmStbd},")
      append("\"daPort\":${project.daPort},")
      append("\"daStbd\":${project.daStbd},")
      append("\"remainingCargoMt\":${project.remainingCargoMt},")
      append("\"waterDensity\":${project.waterDensity},")
      append("\"stdDensity\":${project.stdDensity},")
      append("\"trimTableRows\":[")
      sortedTable.forEachIndexed { rIdx, row ->
        append("{\"draftMeters\":${row.draftMeters},\"effects\":{")
        val entries = row.holdEffects.entries.sortedBy { it.key }
        entries.forEachIndexed { eIdx, (hNo, eff) ->
          append("\"$hNo\":{\"f\":${eff.fwdCmPer100Mt},\"a\":${eff.aftCmPer100Mt}}")
          if (eIdx < entries.lastIndex) append(",")
        }
        append("}}")
        if (rIdx < sortedTable.lastIndex) append(",")
      }
      append("],")
      append("\"hydroRows\":[")
      sortedHydro.forEachIndexed { hIdx, h ->
        append("{\"draftMeters\":${h.draftMeters},\"tpc\":${h.tpc},\"mtc\":${h.mtc},\"lcfInput\":${h.lcfInput}}")
        if (hIdx < sortedHydro.lastIndex) append(",")
      }
      append("]}")
    }
  }

  fun mergeExtraPayload(project: TrimmingProject, rawExtraJson: String): TrimmingProject {
    if (rawExtraJson.isBlank() || rawExtraJson.trim() == "{}") return project
    return runCatching {
      val obj = JsonLiteParser(rawExtraJson).parseObject()
      fun dbl(k: String, default: Double): Double = (obj[k] as? Number)?.toDouble() ?: default

      val holdCountMode = (obj["holdCountMode"] as? String)?.let { TrimmingHoldCountMode.fromRaw(it).code }
        ?: project.holdCountMode
      val selNos = (obj["selectedHoldNos"] as? List<*>)
        ?.mapNotNull { (it as? Number)?.toInt() }
        ?.takeIf { it.isNotEmpty() }
        ?: project.selectedHoldNos

      val parsedTable = (obj["trimTableRows"] as? List<*>)?.mapNotNull { rawRow ->
        val m = rawRow as? Map<*, *> ?: return@mapNotNull null
        val draft = (m["draftMeters"] as? Number)?.toDouble() ?: return@mapNotNull null
        val effMapRaw = m["effects"] as? Map<*, *> ?: emptyMap<Any?, Any?>()
        val effMap = linkedMapOf<Int, HoldTableEffect>()
        effMapRaw.forEach { (k, v) ->
          val hNo = k?.toString()?.toIntOrNull() ?: return@forEach
          val em = v as? Map<*, *> ?: return@forEach
          val f = (em["f"] as? Number)?.toDouble() ?: 0.0
          val a = (em["a"] as? Number)?.toDouble() ?: 0.0
          effMap[hNo] = HoldTableEffect(f, a)
        }
        TrimTableDraftRow(draftMeters = draft, holdEffects = effMap)
      } ?: project.trimTableRows

      val parsedHydro = (obj["hydroRows"] as? List<*>)?.mapNotNull { rawRow ->
        val m = rawRow as? Map<*, *> ?: return@mapNotNull null
        val draft = (m["draftMeters"] as? Number)?.toDouble() ?: return@mapNotNull null
        TrimHydroRow(
          draftMeters = draft,
          tpc = (m["tpc"] as? Number)?.toDouble() ?: 38.0,
          mtc = (m["mtc"] as? Number)?.toDouble() ?: 450.0,
          lcfInput = (m["lcfInput"] as? Number)?.toDouble() ?: 0.0
        )
      } ?: project.hydroRows

      project.copy(
        holdCountMode = holdCountMode,
        selectedHoldNos = selNos,
        dfPort = dbl("dfPort", project.dfPort),
        dfStbd = dbl("dfStbd", project.dfStbd),
        dmPort = dbl("dmPort", project.dmPort),
        dmStbd = dbl("dmStbd", project.dmStbd),
        daPort = dbl("daPort", project.daPort),
        daStbd = dbl("daStbd", project.daStbd),
        remainingCargoMt = dbl("remainingCargoMt", project.remainingCargoMt),
        waterDensity = dbl("waterDensity", project.waterDensity).takeIf { it > 0.5 } ?: project.waterDensity,
        stdDensity = dbl("stdDensity", project.stdDensity).takeIf { it > 0.5 } ?: project.stdDensity,
        trimTableRows = parsedTable.sortedBy { it.draftMeters },
        hydroRows = parsedHydro.sortedBy { it.draftMeters }
      )
    }.getOrElse { project }
  }

  fun toJsonString(project: TrimmingProject, pretty: Boolean = true): String {
    val nl = if (pretty) "\n" else ""
    val ind = if (pretty) "  " else ""
    val ind2 = if (pretty) "    " else ""
    val ind3 = if (pretty) "      " else ""
    val sortedHolds = project.holds.sortedBy { it.holdNo }
    val sortedTable = project.trimTableRows.sortedBy { it.draftMeters }
    val sortedHydro = project.hydroRows.sortedBy { it.draftMeters }
    return buildString {
      append("{").append(nl)
      append("${ind}\"schema\": \"draft_survey_trimming_v2\",").append(nl)
      append("${ind}\"projectName\": \"${jsonEsc(project.projectName)}\",").append(nl)
      append("${ind}\"vesselId\": \"${jsonEsc(project.vesselId)}\",").append(nl)
      append("${ind}\"vesselName\": \"${jsonEsc(project.vesselName)}\",").append(nl)
      append("${ind}\"method\": \"${jsonEsc(project.methodEnum.code)}\",").append(nl)
      append("${ind}\"holdCountMode\": \"${jsonEsc(project.holdCountModeEnum.code)}\",").append(nl)
      append("${ind}\"selectedHoldNos\": [${project.selectedHoldNos.joinToString(",")}],").append(nl)
      append("${ind}\"lcfSignMode\": \"${jsonEsc(project.lcfSignModeEnum.code)}\",").append(nl)
      append("${ind}\"lcgSignMode\": \"${jsonEsc(project.lcgSignModeEnum.code)}\",").append(nl)
      append("${ind}\"lbp\": ${project.lbp},").append(nl)
      append("${ind}\"initialFwdDraft\": ${project.initialFwdDraft},").append(nl)
      append("${ind}\"initialAftDraft\": ${project.initialAftDraft},").append(nl)
      append("${ind}\"dfPort\": ${project.dfPort},").append(nl)
      append("${ind}\"dfStbd\": ${project.dfStbd},").append(nl)
      append("${ind}\"dmPort\": ${project.dmPort},").append(nl)
      append("${ind}\"dmStbd\": ${project.dmStbd},").append(nl)
      append("${ind}\"daPort\": ${project.daPort},").append(nl)
      append("${ind}\"daStbd\": ${project.daStbd},").append(nl)
      append("${ind}\"remainingCargoMt\": ${project.remainingCargoMt},").append(nl)
      append("${ind}\"waterDensity\": ${project.waterDensity},").append(nl)
      append("${ind}\"stdDensity\": ${project.stdDensity},").append(nl)
      append("${ind}\"tpc\": ${project.tpc},").append(nl)
      append("${ind}\"lcfInput\": ${project.lcfInput},").append(nl)
      append("${ind}\"mtc\": ${project.mtc},").append(nl)
      append("${ind}\"targetTrimMeters\": ${project.targetTrimMeters},").append(nl)
      append("${ind}\"notes\": \"${jsonEsc(project.notes)}\",").append(nl)
      append("${ind}\"holds\": [").append(nl)
      sortedHolds.forEachIndexed { idx, h ->
        append("${ind2}{").append(nl)
        append("${ind3}\"holdNo\": ${h.holdNo},").append(nl)
        append("${ind3}\"name\": \"${jsonEsc(h.name)}\",").append(nl)
        append("${ind3}\"lcgInput\": ${h.lcgInput},").append(nl)
        append("${ind3}\"fwdEffectPer100MtCm\": ${h.fwdEffectPer100MtCm},").append(nl)
        append("${ind3}\"aftEffectPer100MtCm\": ${h.aftEffectPer100MtCm},").append(nl)
        append("${ind3}\"plannedCargoMt\": ${h.plannedCargoMt},").append(nl)
        append("${ind3}\"maxCapacityMt\": ${h.maxCapacityMt}").append(nl)
        append("${ind2}}${if (idx < sortedHolds.lastIndex) "," else ""}").append(nl)
      }
      append("${ind}],").append(nl)
      append("${ind}\"trimTableRows\": [").append(nl)
      sortedTable.forEachIndexed { rIdx, row ->
        append("${ind2}{\"draftMeters\": ${row.draftMeters}, \"effects\": {")
        val entries = row.holdEffects.entries.sortedBy { it.key }
        entries.forEachIndexed { eIdx, (hNo, eff) ->
          append("\"$hNo\": {\"f\": ${eff.fwdCmPer100Mt}, \"a\": ${eff.aftCmPer100Mt}}")
          if (eIdx < entries.lastIndex) append(", ")
        }
        append("}}${if (rIdx < sortedTable.lastIndex) "," else ""}").append(nl)
      }
      append("${ind}],").append(nl)
      append("${ind}\"hydroRows\": [").append(nl)
      sortedHydro.forEachIndexed { hIdx, h ->
        append("${ind2}{\"draftMeters\": ${h.draftMeters}, \"tpc\": ${h.tpc}, \"mtc\": ${h.mtc}, \"lcfInput\": ${h.lcfInput}}${if (hIdx < sortedHydro.lastIndex) "," else ""}").append(nl)
      }
      append("${ind}]").append(nl)
      append("}")
    }
  }

  fun toCsvTemplate(project: TrimmingProject): String = buildString {
    appendLine("# Project: ${project.displayTitle}")
    appendLine("# Vessel: ${project.vesselName.ifBlank { "-" }} | LBP=${project.lbp} | TPC=${project.tpc} | LCF=${project.lcfInput} | MTC=${project.mtc}")
    appendLine("# InitialFwd=${project.initialFwdDraft} | InitialAft=${project.initialAftDraft} | TargetTrim=${project.targetTrimMeters}")
    appendLine("Hold,Name,LCG(m),Fwd100(cm),Aft100(cm),Cargo(MT),MaxCap(MT)")
    project.holds.sortedBy { it.holdNo }.forEach { h ->
      val cleanName = h.name.replace(",", " ")
      appendLine("${h.holdNo},$cleanName,${h.lcgInput},${h.fwdEffectPer100MtCm},${h.aftEffectPer100MtCm},${h.plannedCargoMt},${h.maxCapacityMt}")
    }
  }

  fun sampleImportSnippet(): String = """
    # Project: Du an Trimming 3 Ham
    # Vessel: MV COASTAL TRADER | LBP=118.0 | TPC=22.5 | LCF=1.10 | MTC=165.0
    # InitialFwd=4.20 | InitialAft=5.10 | TargetTrim=0.00
    Hold,Name,LCG(m),Fwd100(cm),Aft100(cm),Cargo(MT)
    1,Hold 1,-28.5,10.65,-1.95,450
    2,Hold 2,-2.2,4.95,3.90,900
    3,Hold 3,24.5,-1.25,9.95,650
  """.trimIndent()

  fun parseExternalProject(
    rawInput: String,
    fallbackBase: TrimmingProject = TrimmingProject.createDefaultProject()
  ): Result<TrimmingImportResult> {
    val trimmed = rawInput.trim().removePrefix("\uFEFF")
    if (trimmed.isBlank()) {
      return Result.failure(IllegalArgumentException("Nội dung dự án trống / Input is empty"))
    }

    if (trimmed.startsWith("{")) {
      val jsonAttempt = runCatching { parseJsonProject(trimmed, fallbackBase) }
      if (jsonAttempt.isSuccess) return jsonAttempt
    }

    if (trimmed.startsWith("[")) {
      val arrAttempt = runCatching { parseJsonHoldsArray(trimmed, fallbackBase) }
      if (arrAttempt.isSuccess) return arrAttempt
    }

    return runCatching { parseDelimitedText(trimmed, fallbackBase) }
  }

  private fun parseJsonProject(rawJson: String, base: TrimmingProject): TrimmingImportResult {
    val root = JsonLiteParser(rawJson).parseObject()
    val holdsList = (root["holds"] as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
    val parsedHolds = holdsList.mapIndexed { i, h ->
      val no = (h["holdNo"] as? Number)?.toInt() ?: (i + 1)
      val rawName = (h["name"] as? String).orEmpty().ifBlank { "CH $no" }
      HoldTrimSpec(
        holdNo = no,
        name = rawName,
        lcgInput = (h["lcgInput"] as? Number ?: h["lcg"] as? Number)?.toDouble() ?: 0.0,
        fwdEffectPer100MtCm = (h["fwdEffectPer100MtCm"] as? Number ?: h["fwd100"] as? Number)?.toDouble() ?: 0.0,
        aftEffectPer100MtCm = (h["aftEffectPer100MtCm"] as? Number ?: h["aft100"] as? Number)?.toDouble() ?: 0.0,
        plannedCargoMt = (h["plannedCargoMt"] as? Number ?: h["cargo"] as? Number)?.toDouble() ?: 0.0,
        maxCapacityMt = (h["maxCapacityMt"] as? Number ?: h["maxCap"] as? Number)?.toDouble() ?: 0.0
      )
    }
    require(parsedHolds.isNotEmpty()) { "JSON không có danh sách hầm (holds) / JSON contains no holds" }

    fun strVal(k: String, default: String) = (root[k] as? String)?.takeIf { it.isNotBlank() } ?: default
    fun dblVal(k: String, vararg alts: String, default: Double): Double {
      val v = (root[k] as? Number)?.toDouble() ?: alts.firstNotNullOfOrNull { (root[it] as? Number)?.toDouble() }
      return if (v != null && !v.isNaN()) v else default
    }

    val initial = base.copy(
      id = "",
      projectName = strVal("projectName", base.projectName.ifBlank { "Imported Trimming Project" }),
      vesselName = strVal("vesselName", base.vesselName),
      method = TrimmingMethod.fromRaw(strVal("method", base.method)).code,
      lcfSignMode = LongitudinalSignMode.fromRaw(strVal("lcfSignMode", base.lcfSignMode)).code,
      lcgSignMode = LongitudinalSignMode.fromRaw(strVal("lcgSignMode", base.lcgSignMode)).code,
      lbp = dblVal("lbp", default = base.lbp).takeIf { it > 10.0 } ?: base.lbp,
      initialFwdDraft = dblVal("initialFwdDraft", default = base.initialFwdDraft),
      initialAftDraft = dblVal("initialAftDraft", default = base.initialAftDraft),
      tpc = dblVal("tpc", default = base.tpc).takeIf { it > 0.0 } ?: base.tpc,
      lcfInput = dblVal("lcfInput", "lcf", default = base.lcfInput),
      mtc = dblVal("mtc", default = base.mtc).takeIf { it > 0.0 } ?: base.mtc,
      targetTrimMeters = dblVal("targetTrimMeters", default = base.targetTrimMeters),
      holds = parsedHolds.sortedBy { it.holdNo },
      notes = (root["notes"] as? String) ?: base.notes
    )
    val merged = mergeExtraPayload(initial, rawJson)
    return TrimmingImportResult(merged, "JSON", parsedHolds.size)
  }

  private fun parseJsonHoldsArray(rawArr: String, base: TrimmingProject): TrimmingImportResult {
    val arr = JsonLiteParser(rawArr).parseArray().mapNotNull { it as? Map<*, *> }
    val holds = arr.mapIndexed { i, h ->
      val no = (h["holdNo"] as? Number)?.toInt() ?: (i + 1)
      HoldTrimSpec(
        holdNo = no,
        name = (h["name"] as? String).orEmpty().ifBlank { "CH $no" },
        lcgInput = (h["lcgInput"] as? Number ?: h["lcg"] as? Number)?.toDouble() ?: 0.0,
        fwdEffectPer100MtCm = (h["fwdEffectPer100MtCm"] as? Number ?: h["fwd100"] as? Number)?.toDouble() ?: 0.0,
        aftEffectPer100MtCm = (h["aftEffectPer100MtCm"] as? Number ?: h["aft100"] as? Number)?.toDouble() ?: 0.0,
        plannedCargoMt = (h["plannedCargoMt"] as? Number ?: h["cargo"] as? Number)?.toDouble() ?: 0.0,
        maxCapacityMt = (h["maxCapacityMt"] as? Number ?: h["maxCap"] as? Number)?.toDouble() ?: 0.0
      )
    }
    require(holds.isNotEmpty()) { "JSON array holds rỗng" }
    return TrimmingImportResult(
      project = base.copy(id = "", holds = holds.sortedBy { it.holdNo }),
      formatDetected = "JSON Holds",
      importedHoldCount = holds.size
    )
  }

  private class JsonLiteParser(private val src: String) {
    private var idx = 0

    private fun skipWs() {
      while (idx < src.length && src[idx].isWhitespace()) idx++
    }

    fun parseObject(): Map<String, Any?> {
      skipWs()
      require(idx < src.length && src[idx] == '{') { "Expected '{'" }
      idx++
      val map = linkedMapOf<String, Any?>()
      skipWs()
      if (idx < src.length && src[idx] == '}') {
        idx++
        return map
      }
      while (idx < src.length) {
        val key = parseString()
        skipWs()
        require(idx < src.length && src[idx] == ':') { "Expected ':'" }
        idx++
        map[key] = parseValue()
        skipWs()
        if (idx < src.length && src[idx] == ',') {
          idx++
        } else if (idx < src.length && src[idx] == '}') {
          idx++
          return map
        } else {
          break
        }
      }
      return map
    }

    fun parseArray(): List<Any?> {
      skipWs()
      require(idx < src.length && src[idx] == '[') { "Expected '['" }
      idx++
      val list = mutableListOf<Any?>()
      skipWs()
      if (idx < src.length && src[idx] == ']') {
        idx++
        return list
      }
      while (idx < src.length) {
        list += parseValue()
        skipWs()
        if (idx < src.length && src[idx] == ',') {
          idx++
        } else if (idx < src.length && src[idx] == ']') {
          idx++
          return list
        } else {
          break
        }
      }
      return list
    }

    private fun parseValue(): Any? {
      skipWs()
      require(idx < src.length) { "Unexpected EOF" }
      return when (src[idx]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't' -> { idx += 4; true }
        'f' -> { idx += 5; false }
        'n' -> { idx += 4; null }
        else -> parseNumberToken()
      }
    }

    private fun parseString(): String {
      skipWs()
      require(idx < src.length && src[idx] == '"') { "Expected '\"'" }
      idx++
      val sb = StringBuilder()
      while (idx < src.length) {
        val c = src[idx++]
        if (c == '"') return sb.toString()
        if (c == '\\' && idx < src.length) {
          when (val esc = src[idx++]) {
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            '\\', '"', '/' -> sb.append(esc)
            else -> sb.append(esc)
          }
        } else {
          sb.append(c)
        }
      }
      return sb.toString()
    }

    private fun parseNumberToken(): Number {
      val start = idx
      while (idx < src.length && (src[idx].isDigit() || src[idx] in listOf('-', '+', '.', 'e', 'E'))) {
        idx++
      }
      val token = src.substring(start, idx)
      return token.toLongOrNull() ?: token.toDouble()
    }
  }

  private fun parseDelimitedText(raw: String, base: TrimmingProject): TrimmingImportResult {
    var working = base.copy(id = "")
    val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }

    val dataLines = mutableListOf<String>()
    for (line in lines) {
      if (line.startsWith("#") || line.startsWith("//") || (line.contains("=") && !line.contains(","))) {
        working = applyMetadataLine(line.trimStart('#', '/', ' '), working)
      } else {
        val tokens = splitRow(line)
        val hasEq = tokens.any { it.contains("=") || it.contains(":") }
        val numericCount = tokens.count { parseNumber(it) != null }
        if (hasEq && numericCount <= 1) {
          working = applyMetadataLine(line, working)
        } else {
          dataLines += line
        }
      }
    }

    var colHold = -1
    var colName = -1
    var colLcg = -1
    var colFwd = -1
    var colAft = -1
    var colCargo = -1
    var colCap = -1
    var foundHeader = false

    val parsedHolds = mutableListOf<HoldTrimSpec>()

    for (line in dataLines) {
      val cells = splitRow(line)
      if (cells.isEmpty()) continue

      val lower = cells.map { it.lowercase() }
      val looksLikeHeader = !foundHeader && lower.any {
        it.contains("fwd") || it.contains("aft") || it.contains("lcg") || it.contains("hold") || it.contains("hầm") || it.contains("mui") || it.contains("lai")
      } && cells.count { parseNumber(it) != null } == 0

      if (looksLikeHeader) {
        foundHeader = true
        colHold = lower.indexOfFirst { it == "hold" || it.contains("hold no") || it == "no" || it.contains("hầm") || it == "ham" }
        colName = lower.indexOfFirst { it.contains("name") || it.contains("tên") || it.contains("ten") }
        colLcg = lower.indexOfFirst { it.contains("lcg") || it.contains("xg") || it.contains("tâm") }
        colFwd = lower.indexOfFirst { it.contains("fwd") || it.contains("mũi") || it.contains("mui") }
        colAft = lower.indexOfFirst { it.contains("aft") || it.contains("lái") || it.contains("lai") }
        colCargo = lower.indexOfFirst { it.contains("cargo") || it.contains("weight") || it.contains("hàng") || it.contains("hang") || it == "mt" }
        colCap = lower.indexOfFirst { it.contains("cap") || it.contains("max") }
        continue
      }

      if (foundHeader) {
        val rawHold = if (colHold >= 0) cells.getOrNull(colHold) else null
        val holdNo = extractHoldNumber(rawHold) ?: (parsedHolds.size + 1)
        val rawName = if (colName >= 0) cells.getOrNull(colName).orEmpty().trim() else ""
        val holdName = rawName.ifBlank { "CH $holdNo" }
        val lcg = if (colLcg >= 0) parseNumber(cells.getOrNull(colLcg)) ?: 0.0 else 0.0
        val fwd = if (colFwd >= 0) parseNumber(cells.getOrNull(colFwd)) ?: 0.0 else 0.0
        val aft = if (colAft >= 0) parseNumber(cells.getOrNull(colAft)) ?: 0.0 else 0.0
        val cargo = if (colCargo >= 0) parseNumber(cells.getOrNull(colCargo)) ?: 0.0 else 0.0
        val cap = if (colCap >= 0) parseNumber(cells.getOrNull(colCap)) ?: 0.0 else 0.0

        parsedHolds += HoldTrimSpec(
          holdNo = holdNo,
          name = holdName,
          lcgInput = lcg,
          fwdEffectPer100MtCm = fwd,
          aftEffectPer100MtCm = aft,
          plannedCargoMt = cargo,
          maxCapacityMt = cap
        )
      } else {
        val holdNo = extractHoldNumber(cells.firstOrNull()) ?: (parsedHolds.size + 1)
        val nums = cells.mapNotNull { parseNumber(it) }
        if (cells.size >= 5 && parseNumber(cells[1]) == null) {
          val name = cells[1].ifBlank { "CH $holdNo" }
          parsedHolds += HoldTrimSpec(
            holdNo = holdNo,
            name = name,
            lcgInput = parseNumber(cells.getOrNull(2)) ?: 0.0,
            fwdEffectPer100MtCm = parseNumber(cells.getOrNull(3)) ?: 0.0,
            aftEffectPer100MtCm = parseNumber(cells.getOrNull(4)) ?: 0.0,
            plannedCargoMt = parseNumber(cells.getOrNull(5)) ?: 0.0,
            maxCapacityMt = parseNumber(cells.getOrNull(6)) ?: 0.0
          )
        } else if (nums.size >= 5) {
          parsedHolds += HoldTrimSpec(
            holdNo = holdNo,
            name = "CH $holdNo",
            lcgInput = nums[1],
            fwdEffectPer100MtCm = nums[2],
            aftEffectPer100MtCm = nums[3],
            plannedCargoMt = nums[4],
            maxCapacityMt = nums.getOrElse(5) { 0.0 }
          )
        } else if (nums.size == 4) {
          parsedHolds += HoldTrimSpec(
            holdNo = holdNo,
            name = "CH $holdNo",
            lcgInput = base.holds.getOrNull(parsedHolds.size)?.lcgInput ?: 0.0,
            fwdEffectPer100MtCm = nums[1],
            aftEffectPer100MtCm = nums[2],
            plannedCargoMt = nums[3]
          )
        } else if (nums.size == 3) {
          parsedHolds += HoldTrimSpec(
            holdNo = holdNo,
            name = "CH $holdNo",
            lcgInput = base.holds.getOrNull(parsedHolds.size)?.lcgInput ?: 0.0,
            fwdEffectPer100MtCm = nums[1],
            aftEffectPer100MtCm = nums[2]
          )
        }
      }
    }

    require(parsedHolds.isNotEmpty()) {
      "Không đọc được dòng hầm hàng hợp lệ. Hãy dùng JSON hoặc CSV (Hold,Name,LCG,Fwd100,Aft100,Cargo)."
    }

    return TrimmingImportResult(
      project = working.copy(holds = parsedHolds.sortedBy { it.holdNo }),
      formatDetected = "CSV / Text",
      importedHoldCount = parsedHolds.size
    )
  }

  private fun applyMetadataLine(line: String, current: TrimmingProject): TrimmingProject {
    var updated = current
    val parts = line.split("|", ";")
    for (part in parts) {
      val sepIdx = when {
        part.contains("=") -> part.indexOf('=')
        part.contains(":") -> part.indexOf(':')
        else -> -1
      }
      if (sepIdx <= 0) continue
      val key = part.substring(0, sepIdx).trim().lowercase()
      val value = part.substring(sepIdx + 1).trim()
      when {
        key.contains("project") || key.contains("dự án") -> {
          if (value.isNotBlank()) updated = updated.copy(projectName = value)
        }
        key.contains("vessel") || key.contains("tàu") -> {
          if (value.isNotBlank()) updated = updated.copy(vesselName = value)
        }
        key == "lbp" -> parseNumber(value)?.takeIf { it > 10.0 }?.let { updated = updated.copy(lbp = it) }
        key == "tpc" -> parseNumber(value)?.takeIf { it > 0.0 }?.let { updated = updated.copy(tpc = it) }
        key == "lcf" -> parseNumber(value)?.let { updated = updated.copy(lcfInput = it) }
        key == "mtc" -> parseNumber(value)?.takeIf { it > 0.0 }?.let { updated = updated.copy(mtc = it) }
        key.contains("initialfwd") || key == "fwd" -> parseNumber(value)?.let { updated = updated.copy(initialFwdDraft = it) }
        key.contains("initialaft") || key == "aft" -> parseNumber(value)?.let { updated = updated.copy(initialAftDraft = it) }
        key.contains("target") -> parseNumber(value)?.let { updated = updated.copy(targetTrimMeters = it) }
      }
    }
    return updated
  }

  private fun splitRow(line: String): List<String> = when {
    line.contains('\t') -> line.split('\t').map { it.trim() }
    line.contains(';') -> line.split(';').map { it.trim() }
    line.contains(',') -> line.split(',').map { it.trim() }
    else -> line.trim().split(Regex("""\s+""")).map { it.trim() }
  }

  private fun extractHoldNumber(cell: String?): Int? {
    val clean = cell?.trim() ?: return null
    clean.toIntOrNull()?.let { return it }
    val digits = Regex("""\d+""").find(clean)?.value
    return digits?.toIntOrNull()
  }

  private fun parseNumber(cell: String?): Double? {
    val clean = cell?.trim()?.replace("+", "") ?: return null
    if (clean.isEmpty()) return null
    val normalized = if (clean.contains(',') && !clean.contains('.')) {
      val after = clean.substringAfterLast(',')
      if (after.length <= 2) clean.replace(',', '.') else clean.replace(",", "")
    } else {
      clean.replace(",", "")
    }
    return normalized.toDoubleOrNull()
  }

  fun buildShareTextReport(summary: TrimmingSummary, language: AppLanguage): String {
    val isEn = language == AppLanguage.ENGLISH
    val p = summary.project
    fun f(v: Double, d: Int = 2) = "%.${d}f".format(v)
    return buildString {
      appendLine("==========================================")
      appendLine(if (isEn) "CARGO HOLD TRIMMING CALCULATION" else "BẢNG TÍNH TRIMMING HẦM HÀNG")
      appendLine("==========================================")
      appendLine("${if (isEn) "Project" else "Dự án"}: ${p.displayTitle}")
      if (p.vesselName.isNotBlank()) appendLine("${if (isEn) "Vessel" else "Tàu"}: ${p.vesselName} (LBP=${f(p.lbp)}m)")
      appendLine("${if (isEn) "Method" else "Phương pháp"}: ${if (p.methodEnum == TrimmingMethod.TRIMMING_TABLE) "Trimming Table (100MT)" else "Hydrostatic LCF & MTC"}")
      appendLine("TPC=${f(summary.effectiveParams.tpcActual)} | LCF=${f(summary.effectiveParams.lcfInput, 3)} m | MTC=${f(summary.effectiveParams.mtcActual)} | ρ=${f(p.waterDensity, 3)}")
      appendLine("------------------------------------------")
      appendLine("${if (isEn) "Initial Draft" else "Mớn ban đầu"}: Fwd ${f(summary.effectiveParams.dfMeanMeters, 3)} m / Aft ${f(summary.effectiveParams.daMeanMeters, 3)} m (Trim ${f(summary.initialTrimMeters, 3)} m)")
      appendLine("------------------------------------------")
      summary.holdResults.forEach { r ->
        appendLine("${r.hold.name}: ${f(r.hold.plannedCargoMt, 1)} MT | LCG=${f(r.hold.lcgInput)}m | dF=${f(r.deltaFwdCm)}cm, dA=${f(r.deltaAftCm)}cm")
      }
      appendLine("------------------------------------------")
      appendLine("${if (isEn) "Total Planned Cargo" else "Tổng hàng xếp"}: ${f(summary.totalPlannedCargoMt, 1)} MT")
      appendLine("${if (isEn) "Delta Fwd / Aft" else "Thay đổi Mũi / Lái"}: ${f(summary.totalDeltaFwdMeters, 3)} m / ${f(summary.totalDeltaAftMeters, 3)} m")
      appendLine("${if (isEn) "New Draft" else "Mớn sau xếp"}: Fwd ${f(summary.newFwdDraftMeters, 3)} m / Aft ${f(summary.newAftDraftMeters, 3)} m")
      appendLine("${if (isEn) "New Trim" else "Độ chúi mới (A-F)"}: ${f(summary.newTrimMeters, 3)} m (${f(summary.trimAngleDeg, 2)}°)")
    }
  }
}
