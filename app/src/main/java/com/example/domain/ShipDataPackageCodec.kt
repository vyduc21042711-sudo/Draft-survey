package com.example.domain

import com.example.model.CargoHoldSpec
import com.example.model.DraftMarkOption
import com.example.model.DraftMarkRules
import com.example.model.DraftMarkStep
import com.example.model.HydrostaticRow
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.Vessel
import java.io.InputStream
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin portable codec for exporting and importing full Ship Data ([Vessel] profiles,
 * draft mark options/rules, seasonal drafts, cargo holds, and hydrostatic tables) as JSON files
 * so officers can transfer vessel files cleanly between devices without re-entering data.
 */
object ShipDataPackageCodec {

  const val FORMAT_ID = "DRAFT_SURVEY_SHIP_DATA"
  const val FORMAT_VERSION = 1

  fun suggestedFileName(vessels: List<Vessel>): String {
    if (vessels.size == 1) {
      val clean = vessels.first().name
        .trim()
        .replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
        .trim('_')
        .ifBlank { "Vessel" }
      return "${clean}_ShipData.json"
    }
    return "ShipData_${vessels.size.coerceAtLeast(1)}_Vessels.json"
  }

  fun exportToBytes(
    vessels: List<Vessel>,
    exportedAtMillis: Long = System.currentTimeMillis()
  ): ByteArray = exportToJsonString(vessels, exportedAtMillis).toByteArray(StandardCharsets.UTF_8)

  fun exportToJsonString(
    vessels: List<Vessel>,
    exportedAtMillis: Long = System.currentTimeMillis()
  ): String {
    val root = linkedMapOf<String, Any?>(
      "format" to FORMAT_ID,
      "version" to FORMAT_VERSION,
      "exportedAtMillis" to exportedAtMillis,
      "vesselCount" to vessels.size,
      "vessels" to vessels.map { vesselToMap(it) }
    )
    return JsonCodec.stringify(root, indent = 2)
  }

  fun importFromStream(input: InputStream): Result<List<Vessel>> = runCatching {
    importFromBytes(input.readBytes()).getOrThrow()
  }

  fun importFromBytes(bytes: ByteArray): Result<List<Vessel>> = runCatching {
    val text = bytes.toString(StandardCharsets.UTF_8).removePrefix("\uFEFF")
    importFromJsonString(text).getOrThrow()
  }

  fun importFromJsonString(raw: String): Result<List<Vessel>> = runCatching {
    val trimmed = raw.trim().removePrefix("\uFEFF")
    require(trimmed.isNotEmpty()) { "Empty file." }

    val parsed = JsonCodec.parse(trimmed)
    val rawObjects: List<Map<String, Any?>> = when (parsed) {
      is Map<*, *> -> {
        @Suppress("UNCHECKED_CAST")
        val map = parsed as Map<String, Any?>
        val arr = map["vessels"] as? List<*>
        if (arr != null) {
          arr.mapNotNull { @Suppress("UNCHECKED_CAST") (it as? Map<String, Any?>) }
        } else {
          listOf(map)
        }
      }
      is List<*> -> parsed.mapNotNull { @Suppress("UNCHECKED_CAST") (it as? Map<String, Any?>) }
      else -> error("Invalid JSON root.")
    }

    val vessels = rawObjects.mapNotNull { parseVesselMap(it) }
    require(vessels.isNotEmpty()) { "No valid Ship Data vessel profiles found in file." }
    vessels
  }

  private fun vesselToMap(v: Vessel): Map<String, Any?> {
    fun stepToMap(s: DraftMarkStep): Map<String, Any?> = linkedMapOf(
      "fromDraft" to s.fromDraft,
      "markDist" to s.markDist,
      "strictGreater" to s.strictGreater
    )

    return linkedMapOf(
      "name" to v.name,
      "imoNumber" to v.imoNumber,
      "callSign" to v.callSign,
      "flag" to v.flag,
      "lbp" to v.lbp,
      "breadth" to v.breadth,
      "lightShip" to v.lightShip,
      "dwt" to v.dwt,
      "stdDensity" to v.stdDensity,
      "fwdMarkDist" to v.fwdMarkDist,
      "midMarkDist" to v.midMarkDist,
      "aftMarkDist" to v.aftMarkDist,
      "activeMarkOptionIndex" to v.resolvedActiveMarkOptionIndex(),
      "draftMarkOptions" to v.resolvedDraftMarkOptions().map { opt ->
        linkedMapOf(
          "code" to opt.code,
          "label" to opt.label,
          "fwd" to opt.fwd,
          "mid" to opt.mid,
          "aft" to opt.aft
        )
      },
      "markRules" to linkedMapOf(
        "fwd" to v.markRules.fwdSteps.sortedBy { it.fromDraft }.map(::stepToMap),
        "mid" to v.markRules.midSteps.sortedBy { it.fromDraft }.map(::stepToMap),
        "aft" to v.markRules.aftSteps.sortedBy { it.fromDraft }.map(::stepToMap)
      ),
      "seasonalDrafts" to linkedMapOf(
        "tf" to v.seasonalDrafts.tropicalFresh,
        "f" to v.seasonalDrafts.fresh,
        "t" to v.seasonalDrafts.tropical,
        "s" to v.seasonalDrafts.summer,
        "w" to v.seasonalDrafts.winter,
        "wna" to v.seasonalDrafts.wna
      ),
      "cargoHolds" to v.sortedHolds().map { h ->
        linkedMapOf(
          "holdNo" to h.holdNo,
          "name" to h.name,
          "grainVolumeM3" to h.grainVolumeM3,
          "baleVolumeM3" to h.baleVolumeM3,
          "tanktopAreaM2" to h.tanktopAreaM2,
          "maxTanktopStrengthMtPerM2" to h.maxTanktopStrengthMtPerM2,
          "lcgMeters" to h.lcgMeters
        )
      },
      "hydrostaticRows" to v.sortedRows().map { r ->
        linkedMapOf(
          "draft" to r.draft,
          "displacement" to r.displacement,
          "tpc" to r.tpc,
          "lcf" to r.lcf,
          "mtc" to r.mtc
        )
      }
    )
  }

  private fun parseVesselMap(obj: Map<String, Any?>): Vessel? {
    val name = obj.str("name").trim()
    val hydroList = (obj["hydrostaticRows"] as? List<*>)
      ?.mapNotNull { @Suppress("UNCHECKED_CAST") (it as? Map<String, Any?>) }
      ?.map { rowMap ->
        HydrostaticRow(
          draft = rowMap.dbl("draft", 0.0),
          displacement = rowMap.dbl("displacement", 0.0),
          tpc = rowMap.dbl("tpc", 0.0),
          lcf = rowMap.dbl("lcf", 0.0),
          mtc = rowMap.dbl("mtc", 0.0)
        )
      }
      ?.sortedBy { it.draft }
      ?: emptyList()

    val lbp = obj.dbl("lbp", 0.0)
    if (name.isEmpty() && lbp <= 0.0 && hydroList.isEmpty()) return null

    val holds = (obj["cargoHolds"] as? List<*>)
      ?.mapNotNull { @Suppress("UNCHECKED_CAST") (it as? Map<String, Any?>) }
      ?.mapIndexed { idx, h ->
        val no = h.int("holdNo", idx + 1)
        CargoHoldSpec(
          holdNo = no,
          name = h.str("name").ifBlank { "Hold $no" },
          grainVolumeM3 = h.dbl("grainVolumeM3", 0.0),
          baleVolumeM3 = h.dbl("baleVolumeM3", 0.0),
          tanktopAreaM2 = h.dbl("tanktopAreaM2", 0.0),
          maxTanktopStrengthMtPerM2 = h.dbl("maxTanktopStrengthMtPerM2", 20.0),
          lcgMeters = h.dbl("lcgMeters", h.dbl("lcg", 0.0))
        )
      }
      ?.sortedBy { it.holdNo }
      ?: emptyList()

    fun parseSteps(raw: Any?): List<DraftMarkStep> =
      (raw as? List<*>)
        ?.mapNotNull { @Suppress("UNCHECKED_CAST") (it as? Map<String, Any?>) }
        ?.map { s ->
          DraftMarkStep(
            fromDraft = s.dbl("fromDraft", 0.0),
            markDist = s.dbl("markDist", 0.0),
            strictGreater = s.bool("strictGreater", false)
          )
        }
        ?.sortedBy { it.fromDraft }
        ?: emptyList()

    @Suppress("UNCHECKED_CAST")
    val rulesMap = obj["markRules"] as? Map<String, Any?>
    val markRules = if (rulesMap != null) {
      DraftMarkRules(
        fwdSteps = parseSteps(rulesMap["fwd"]),
        midSteps = parseSteps(rulesMap["mid"]),
        aftSteps = parseSteps(rulesMap["aft"])
      )
    } else {
      DraftMarkRules()
    }

    val options = (obj["draftMarkOptions"] as? List<*>)
      ?.mapNotNull { @Suppress("UNCHECKED_CAST") (it as? Map<String, Any?>) }
      ?.mapIndexed { idx, opt ->
        DraftMarkOption(
          code = opt.str("code").ifBlank { "OPT-${idx + 1}" },
          label = opt.str("label"),
          fwd = opt.dbl("fwd", 0.0),
          mid = opt.dbl("mid", 0.0),
          aft = opt.dbl("aft", 0.0)
        )
      }
      ?: emptyList()

    @Suppress("UNCHECKED_CAST")
    val seasonalMap = obj["seasonalDrafts"] as? Map<String, Any?>
    val seasonalDrafts = if (seasonalMap != null) {
      SeasonalLoadLineDrafts(
        tropicalFresh = seasonalMap.dbl("tf", 0.0).coerceAtLeast(0.0),
        fresh = seasonalMap.dbl("f", 0.0).coerceAtLeast(0.0),
        tropical = seasonalMap.dbl("t", 0.0).coerceAtLeast(0.0),
        summer = seasonalMap.dbl("s", 0.0).coerceAtLeast(0.0),
        winter = seasonalMap.dbl("w", 0.0).coerceAtLeast(0.0),
        wna = seasonalMap.dbl("wna", 0.0).coerceAtLeast(0.0)
      )
    } else {
      SeasonalLoadLineDrafts()
    }

    return Vessel(
      id = "", // Fresh local ID assigned on save so existing vessels aren't overwritten
      name = name.ifBlank { "Imported Vessel" }.take(80),
      imoNumber = obj.str("imoNumber").take(20),
      callSign = obj.str("callSign").take(20),
      flag = obj.str("flag").take(40),
      lbp = if (lbp > 0.0) lbp else 180.0,
      breadth = obj.dbl("breadth", 32.2),
      lightShip = obj.dbl("lightShip", 8500.0),
      dwt = obj.dbl("dwt", 55000.0),
      stdDensity = obj.dbl("stdDensity", 1.025).takeIf { it in 0.95..1.10 } ?: 1.025,
      fwdMarkDist = obj.dbl("fwdMarkDist", 0.0),
      midMarkDist = obj.dbl("midMarkDist", 0.0),
      aftMarkDist = obj.dbl("aftMarkDist", 0.0),
      markRules = markRules,
      draftMarkOptions = options,
      activeMarkOptionIndex = obj.int("activeMarkOptionIndex", 0).coerceAtLeast(0),
      seasonalDrafts = seasonalDrafts,
      hydrostaticRows = hydroList,
      cargoHolds = holds
    )
  }

  private fun Map<String, Any?>.str(key: String): String =
    when (val v = this[key]) {
      is String -> v
      is Number -> v.toString()
      is Boolean -> v.toString()
      else -> ""
    }

  private fun Map<String, Any?>.dbl(key: String, default: Double): Double =
    when (val v = this[key]) {
      is Number -> v.toDouble().let { if (it.isFinite()) it else default }
      is String -> v.trim().toDoubleOrNull()?.let { if (it.isFinite()) it else default } ?: default
      else -> default
    }

  private fun Map<String, Any?>.int(key: String, default: Int): Int =
    when (val v = this[key]) {
      is Number -> v.toInt()
      is String -> v.trim().toIntOrNull() ?: default
      else -> default
    }

  private fun Map<String, Any?>.bool(key: String, default: Boolean): Boolean =
    when (val v = this[key]) {
      is Boolean -> v
      is String -> v.trim().toBooleanStrictOrNull() ?: default
      else -> default
    }
}

private object JsonCodec {
  fun stringify(value: Any?, indent: Int = 2): String {
    val sb = StringBuilder()
    writeValue(value, sb, indent, depth = 0)
    return sb.toString()
  }

  private fun writeValue(value: Any?, sb: StringBuilder, indent: Int, depth: Int) {
    when (value) {
      null -> sb.append("null")
      is Boolean -> sb.append(if (value) "true" else "false")
      is Int, is Long -> sb.append(value.toString())
      is Number -> {
        val d = value.toDouble()
        if (!d.isFinite()) {
          sb.append("0")
        } else if (d % 1.0 == 0.0 && kotlin.math.abs(d) < 1e15) {
          val asLong = d.toLong()
          if (asLong.toDouble() == d) sb.append(asLong).append(".0") else sb.append(d)
        } else {
          sb.append(d)
        }
      }
      is String -> writeString(value, sb)
      is Map<*, *> -> {
        if (value.isEmpty()) {
          sb.append("{}")
          return
        }
        sb.append("{\n")
        val entries = value.entries.toList()
        entries.forEachIndexed { idx, entry ->
          sb.append(" ".repeat((depth + 1) * indent))
          writeString(entry.key.toString(), sb)
          sb.append(": ")
          writeValue(entry.value, sb, indent, depth + 1)
          if (idx < entries.lastIndex) sb.append(",")
          sb.append("\n")
        }
        sb.append(" ".repeat(depth * indent)).append("}")
      }
      is Iterable<*> -> {
        val list = value.toList()
        if (list.isEmpty()) {
          sb.append("[]")
          return
        }
        sb.append("[\n")
        list.forEachIndexed { idx, item ->
          sb.append(" ".repeat((depth + 1) * indent))
          writeValue(item, sb, indent, depth + 1)
          if (idx < list.lastIndex) sb.append(",")
          sb.append("\n")
        }
        sb.append(" ".repeat(depth * indent)).append("]")
      }
      else -> writeString(value.toString(), sb)
    }
  }

  private fun writeString(s: String, sb: StringBuilder) {
    sb.append('"')
    for (ch in s) {
      when (ch) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\b' -> sb.append("\\b")
        '\u000C' -> sb.append("\\f")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append("\\u%04x".format(ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
  }

  fun parse(text: String): Any? {
    val parser = Parser(text)
    val res = parser.readValue()
    parser.skipWs()
    if (!parser.isAtEnd()) error("Unexpected trailing content at index ${parser.pos}")
    return res
  }

  private class Parser(private val src: String) {
    var pos: Int = 0

    fun isAtEnd(): Boolean = pos >= src.length

    fun skipWs() {
      while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    fun readValue(): Any? {
      skipWs()
      if (pos >= src.length) error("Unexpected end of JSON")
      return when (val c = src[pos]) {
        '{' -> readObject()
        '[' -> readArray()
        '"' -> readString()
        't', 'f' -> readBoolean()
        'n' -> readNull()
        '-', in '0'..'9' -> readNumber()
        else -> error("Unexpected character '$c' at $pos")
      }
    }

    private fun readObject(): Map<String, Any?> {
      pos++ // '{'
      skipWs()
      val map = linkedMapOf<String, Any?>()
      if (pos < src.length && src[pos] == '}') {
        pos++
        return map
      }
      while (true) {
        skipWs()
        if (pos >= src.length || src[pos] != '"') error("Expected string key at $pos")
        val key = readString()
        skipWs()
        if (pos >= src.length || src[pos] != ':') error("Expected ':' at $pos")
        pos++
        map[key] = readValue()
        skipWs()
        if (pos >= src.length) error("Unterminated object")
        when (src[pos]) {
          ',' -> pos++
          '}' -> {
            pos++
            return map
          }
          else -> error("Expected ',' or '}' at $pos")
        }
      }
    }

    private fun readArray(): List<Any?> {
      pos++ // '['
      skipWs()
      val list = mutableListOf<Any?>()
      if (pos < src.length && src[pos] == ']') {
        pos++
        return list
      }
      while (true) {
        list += readValue()
        skipWs()
        if (pos >= src.length) error("Unterminated array")
        when (src[pos]) {
          ',' -> pos++
          ']' -> {
            pos++
            return list
          }
          else -> error("Expected ',' or ']' at $pos")
        }
      }
    }

    private fun readString(): String {
      pos++ // '"'
      val sb = StringBuilder()
      while (pos < src.length) {
        val c = src[pos++]
        when (c) {
          '"' -> return sb.toString()
          '\\' -> {
            if (pos >= src.length) error("Unterminated escape")
            when (val e = src[pos++]) {
              '"' -> sb.append('"')
              '\\' -> sb.append('\\')
              '/' -> sb.append('/')
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (pos + 4 > src.length) error("Invalid unicode escape")
                val hex = src.substring(pos, pos + 4)
                pos += 4
                sb.append(hex.toInt(16).toChar())
              }
              else -> sb.append(e)
            }
          }
          else -> sb.append(c)
        }
      }
      error("Unterminated string")
    }

    private fun readBoolean(): Boolean =
      if (src.startsWith("true", pos)) {
        pos += 4
        true
      } else if (src.startsWith("false", pos)) {
        pos += 5
        false
      } else {
        error("Invalid boolean at $pos")
      }

    private fun readNull(): Any? {
      if (src.startsWith("null", pos)) {
        pos += 4
        return null
      }
      error("Invalid literal at $pos")
    }

    private fun readNumber(): Number {
      val start = pos
      if (src[pos] == '-') pos++
      while (pos < src.length && src[pos].isDigit()) pos++
      var isFloat = false
      if (pos < src.length && src[pos] == '.') {
        isFloat = true
        pos++
        while (pos < src.length && src[pos].isDigit()) pos++
      }
      if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
        isFloat = true
        pos++
        if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
        while (pos < src.length && src[pos].isDigit()) pos++
      }
      val rawNum = src.substring(start, pos)
      return if (isFloat) {
        rawNum.toDoubleOrNull() ?: error("Invalid number: $rawNum")
      } else {
        rawNum.toLongOrNull() ?: rawNum.toDoubleOrNull() ?: error("Invalid number: $rawNum")
      }
    }
  }
}
