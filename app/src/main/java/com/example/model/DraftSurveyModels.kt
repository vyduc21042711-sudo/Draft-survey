package com.example.model

enum class SurveyType(val labelVi: String, val code: String) {
  LOADING("Xếp hàng (Loading)", "LOADING"),
  DISCHARGING("Dỡ hàng (Discharging)", "DISCHARGING");

  companion object {
    fun fromRaw(raw: String?): SurveyType =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: LOADING
  }
}

enum class MeanDraftMode(val labelVi: String, val code: String) {
  QUARTER_MEAN("Quarter Mean (F + A + 6M)/8", "QUARTER_MEAN"),
  SIMPLE_MEAN("Simple Mean (F + A + 2M)/4", "SIMPLE_MEAN");

  companion object {
    fun fromRaw(raw: String?): MeanDraftMode =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: QUARTER_MEAN
  }
}

enum class SurveyStatus(val labelVi: String, val code: String) {
  DRAFT("Đang thực hiện", "DRAFT"),
  COMPLETED("Hoàn thành", "COMPLETED");

  companion object {
    fun fromRaw(raw: String?): SurveyStatus =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: DRAFT
  }
}

data class HydrostaticRow(
  val draft: Double = 0.0,
  val displacement: Double = 0.0,
  val tpc: Double = 0.0,
  val lcf: Double = 0.0,
  val mtc: Double = 0.0,
)

data class CargoHoldSpec(
  val holdNo: Int = 1,
  val name: String = "Hold 1",
  val grainVolumeM3: Double = 0.0,
  val baleVolumeM3: Double = 0.0,
  val tanktopAreaM2: Double = 0.0,
  val maxTanktopStrengthMtPerM2: Double = 20.0,
  /**
   * Longitudinal Center of Gravity from amidships (m), matching HydrostaticRow.lcf convention:
   * positive (+) Aft of amidships, negative (-) Forward of amidships.
   */
  val lcgMeters: Double = 0.0,
) {
  fun effectiveVolumeM3(useBale: Boolean): Double =
    if (useBale && baleVolumeM3 > 0.0) baleVolumeM3 else grainVolumeM3

  val maxTanktopWeightMt: Double
    get() = (tanktopAreaM2.coerceAtLeast(0.0)) * (maxTanktopStrengthMtPerM2.coerceAtLeast(0.0))
}

enum class HoldCompareBasis(val labelVi: String, val code: String) {
  DECLARED("Theo Cargo Declared", "DECLARED"),
  MAX_LOADABLE("Theo Max Loadable", "MAX_LOADABLE"),
  NOMINATION("Theo C/P Nomination", "NOMINATION");

  companion object {
    fun fromRaw(raw: String?): HoldCompareBasis =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: DECLARED
  }
}

enum class HoldAllocationMode(val labelVi: String, val code: String) {
  PROPORTIONAL("Tự động theo tỷ lệ", "PROPORTIONAL"),
  MANUAL("Bổ bằng tay", "MANUAL");

  companion object {
    fun fromRaw(raw: String?): HoldAllocationMode =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: PROPORTIONAL
  }
}

data class DraftMarkStep(
  val fromDraft: Double = 0.0,
  val markDist: Double = 0.0,
  val strictGreater: Boolean = false,
) {
  fun matches(draftMeters: Double): Boolean =
    if (strictGreater) draftMeters > fromDraft + 1e-6 else draftMeters >= fromDraft - 1e-6
}

data class DraftMarkRules(
  val fwdSteps: List<DraftMarkStep> = emptyList(),
  val midSteps: List<DraftMarkStep> = emptyList(),
  val aftSteps: List<DraftMarkStep> = emptyList(),
) {
  val hasAnyRule: Boolean
    get() = fwdSteps.isNotEmpty() || midSteps.isNotEmpty() || aftSteps.isNotEmpty()
}

data class DraftMarkOption(
  val code: String = "OPT-1",
  val label: String = "",
  val fwd: Double = 0.0,
  val mid: Double = 0.0,
  val aft: Double = 0.0,
)

data class SurveyFolder(
  val id: String = "",
  val name: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val isAutoVesselFolder: Boolean
    get() = id.startsWith(VESSEL_FOLDER_PREFIX)

  val linkedVesselId: String?
    get() = id.removePrefix(VESSEL_FOLDER_PREFIX).takeIf { isAutoVesselFolder && it.isNotBlank() }

  companion object {
    const val VESSEL_FOLDER_PREFIX = "vessel_folder_"

    fun vesselFolderId(vesselId: String): String =
      if (vesselId.isBlank()) "" else "$VESSEL_FOLDER_PREFIX${vesselId.trim()}"
  }
}

enum class LoadLineSeason(
  val code: String,
  val zoneMatchName: String,
  val shortCode: String,
  val severityRank: Int,
  val labelVi: String,
  val labelEn: String
) {
  TROPICAL_FRESH("TROPICAL_FRESH", "TROPICAL FRESH", "TF", 5, "Nhiệt đới nước ngọt (TF)", "Tropical Fresh (TF)"),
  FRESH("FRESH", "FRESH", "F", 4, "Nước ngọt (F)", "Fresh (F)"),
  TROPICAL("TROPICAL", "TROPICAL", "T", 4, "Nhiệt đới (T)", "Tropical (T)"),
  SUMMER("SUMMER", "SUMMER", "S", 3, "Mùa hè (S)", "Summer (S)"),
  WINTER("WINTER", "WINTER", "W", 2, "Mùa đông (W)", "Winter (W)"),
  WNA("WINTER_NORTH_ATLANTIC", "WINTER NORTH ATLANTIC", "WNA", 1, "Đông Bắc ĐTD (WNA)", "Winter N. Atlantic (WNA)");

  companion object {
    fun fromRaw(raw: String?): LoadLineSeason? {
      val clean = raw?.trim()?.uppercase()?.replace('-', ' ')?.replace('_', ' ') ?: return null
      if (clean.isEmpty()) return null
      return when {
        clean == "TF" || clean.contains("TROPICAL FRESH") -> TROPICAL_FRESH
        clean == "WNA" || clean.contains("NORTH ATLANTIC") -> WNA
        clean == "F" || clean == "FRESH" || clean == "FRESH WATER" -> FRESH
        clean == "T" || clean.contains("TROPICAL") -> TROPICAL
        clean == "S" || clean.contains("SUMMER") -> SUMMER
        clean == "W" || clean.contains("WINTER") -> WINTER
        else -> entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) || it.name.equals(raw.trim(), ignoreCase = true) }
      }
    }
  }
}

enum class MaxLoadDraftMode(val code: String) {
  SEASONAL("SEASONAL"),
  CUSTOM("CUSTOM");

  companion object {
    fun fromRaw(raw: String?): MaxLoadDraftMode =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) } ?: CUSTOM
  }
}

data class SeasonalLoadLineDrafts(
  val tropicalFresh: Double = 0.0,
  val fresh: Double = 0.0,
  val tropical: Double = 0.0,
  val summer: Double = 0.0,
  val winter: Double = 0.0,
  val wna: Double = 0.0,
) {
  fun draftFor(season: LoadLineSeason): Double = when (season) {
    LoadLineSeason.TROPICAL_FRESH -> tropicalFresh
    LoadLineSeason.FRESH -> fresh
    LoadLineSeason.TROPICAL -> tropical
    LoadLineSeason.SUMMER -> summer
    LoadLineSeason.WINTER -> winter
    LoadLineSeason.WNA -> wna
  }

  fun withDraft(season: LoadLineSeason, value: Double): SeasonalLoadLineDrafts {
    val clean = value.coerceAtLeast(0.0)
    return when (season) {
      LoadLineSeason.TROPICAL_FRESH -> copy(tropicalFresh = clean)
      LoadLineSeason.FRESH -> copy(fresh = clean)
      LoadLineSeason.TROPICAL -> copy(tropical = clean)
      LoadLineSeason.SUMMER -> copy(summer = clean)
      LoadLineSeason.WINTER -> copy(winter = clean)
      LoadLineSeason.WNA -> copy(wna = clean)
    }
  }

  val hasAnyConfigured: Boolean
    get() = tropicalFresh > 0.0 || fresh > 0.0 || tropical > 0.0 || summer > 0.0 || winter > 0.0 || wna > 0.0
}

data class Vessel(
  val id: String = "",
  val name: String = "",
  val imoNumber: String = "",
  val callSign: String = "",
  val flag: String = "",
  val lbp: Double = 180.0,
  val breadth: Double = 32.2,
  val lightShip: Double = 8500.0,
  val dwt: Double = 55000.0,
  val stdDensity: Double = 1.025,
  val fwdMarkDist: Double = 1.5,
  val midMarkDist: Double = 0.0,
  val aftMarkDist: Double = 2.2,
  val markRules: DraftMarkRules = DraftMarkRules(),
  val draftMarkOptions: List<DraftMarkOption> = emptyList(),
  val activeMarkOptionIndex: Int = 0,
  val seasonalDrafts: SeasonalLoadLineDrafts = SeasonalLoadLineDrafts(),
  val hydrostaticRows: List<HydrostaticRow> = emptyList(),
  val cargoHolds: List<CargoHoldSpec> = emptyList(),
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val effectiveBreadth: Double
    get() = if (breadth > 1.0) breadth else (lbp / 5.7).coerceIn(12.0, 48.0)

  fun sortedRows(): List<HydrostaticRow> = hydrostaticRows.sortedBy { it.draft }
  fun sortedHolds(): List<CargoHoldSpec> = cargoHolds.sortedBy { it.holdNo }

  fun resolvedDraftMarkOptions(): List<DraftMarkOption> {
    val base = draftMarkOptions.mapIndexed { idx, opt ->
      opt.copy(code = opt.code.ifBlank { "OPT-${idx + 1}" })
    }
    if (base.isNotEmpty()) {
      return if (base.size >= 4) base
      else base + (base.size until 4).map { idx -> DraftMarkOption(code = "OPT-${idx + 1}") }
    }
    return listOf(
      DraftMarkOption(code = "OPT-1", fwd = fwdMarkDist, mid = midMarkDist, aft = aftMarkDist),
      DraftMarkOption(code = "OPT-2"),
      DraftMarkOption(code = "OPT-3"),
      DraftMarkOption(code = "OPT-4")
    )
  }

  fun resolvedActiveMarkOptionIndex(): Int {
    val opts = resolvedDraftMarkOptions()
    return activeMarkOptionIndex.coerceIn(0, opts.lastIndex.coerceAtLeast(0))
  }

  fun resolveFwdMarkDist(draftMeters: Double): Double =
    resolveMarkDist(fwdMarkDist, markRules.fwdSteps, draftMeters)

  fun resolveMidMarkDist(draftMeters: Double): Double =
    resolveMarkDist(midMarkDist, markRules.midSteps, draftMeters)

  fun resolveAftMarkDist(draftMeters: Double): Double =
    resolveMarkDist(aftMarkDist, markRules.aftSteps, draftMeters)

  fun resolveFwdRuleStep(draftMeters: Double): DraftMarkStep? =
    resolveMatchingRuleStep(markRules.fwdSteps, draftMeters)

  fun resolveMidRuleStep(draftMeters: Double): DraftMarkStep? =
    resolveMatchingRuleStep(markRules.midSteps, draftMeters)

  fun resolveAftRuleStep(draftMeters: Double): DraftMarkStep? =
    resolveMatchingRuleStep(markRules.aftSteps, draftMeters)

  private fun resolveMatchingRuleStep(steps: List<DraftMarkStep>, draftMeters: Double): DraftMarkStep? {
    if (steps.isEmpty() || draftMeters <= 1e-6) return null
    return steps
      .sortedBy { it.fromDraft }
      .lastOrNull { it.matches(draftMeters) }
  }

  private fun resolveMarkDist(baseDist: Double, steps: List<DraftMarkStep>, draftMeters: Double): Double =
    resolveMatchingRuleStep(steps, draftMeters)?.markDist ?: baseDist
}

data class DraftStageData(
  val surveyTimeText: String = "",
  val fwdPort: Double = 0.0,
  val fwdStbd: Double = 0.0,
  val midPort: Double = 0.0,
  val midStbd: Double = 0.0,
  val aftPort: Double = 0.0,
  val aftStbd: Double = 0.0,
  val waterDensity: Double = 1.025,
  val ballastWater: Double = 0.0,
  val fuelOil: Double = 0.0,
  val dieselOil: Double = 0.0,
  val freshWater: Double = 0.0,
  val others: Double = 0.0,
  val useCustomMarkDist: Boolean = false,
  val customFwdMarkDist: Double = 0.0,
  val customMidMarkDist: Double = 0.0,
  val customAftMarkDist: Double = 0.0,
  val aftAtRudder: Boolean = false,
  val cargoToLoad: Double = 0.0,
)

data class DraftSurvey(
  val id: String = "",
  val vesselId: String = "",
  val vesselName: String = "",
  val imoNumber: String = "",
  val folderId: String = "",
  val fileName: String = "",
  val surveyNumber: String = "",
  val portName: String = "",
  val cargoName: String = "",
  val surveyType: String = SurveyType.LOADING.code,
  val meanMode: String = MeanDraftMode.QUARTER_MEAN.code,
  val blQuantity: Double = 0.0,
  val surveyorName: String = "",
  val chiefOfficerName: String = "",
  val notes: String = "",
  val status: String = SurveyStatus.DRAFT.code,
  val initialStage: DraftStageData = DraftStageData(),
  val intermediateStage: DraftStageData = DraftStageData(),
  val hasIntermediateStage: Boolean = false,
  val finalStage: DraftStageData = DraftStageData(),
  val hasFinalStage: Boolean = false,
  val useManualConstant: Boolean = false,
  val manualConstant: Double = 0.0,
  val cargoWeight: Double = 0.0,
  val shipConstant: Double = 0.0,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val surveyTypeEnum: SurveyType get() = SurveyType.fromRaw(surveyType)
  val meanModeEnum: MeanDraftMode get() = MeanDraftMode.fromRaw(meanMode)
  val statusEnum: SurveyStatus get() = SurveyStatus.fromRaw(status)
  val displayTitle: String
    get() = fileName.trim().ifBlank { surveyNumber.trim().ifBlank { vesselName } }
}

object SampleVesselPresets {
  fun supramaxHydrostaticRows(): List<HydrostaticRow> = listOf(
    HydrostaticRow(draft = 2.0, displacement = 8240.0, tpc = 48.2, lcf = 2.15, mtc = 540.0),
    HydrostaticRow(draft = 3.0, displacement = 13180.0, tpc = 50.4, lcf = 1.90, mtc = 585.0),
    HydrostaticRow(draft = 4.0, displacement = 18310.0, tpc = 52.1, lcf = 1.55, mtc = 625.0),
    HydrostaticRow(draft = 5.0, displacement = 23600.0, tpc = 53.6, lcf = 1.12, mtc = 660.0),
    HydrostaticRow(draft = 6.0, displacement = 29030.0, tpc = 54.9, lcf = 0.65, mtc = 692.0),
    HydrostaticRow(draft = 7.0, displacement = 34580.0, tpc = 56.0, lcf = 0.12, mtc = 720.0),
    HydrostaticRow(draft = 8.0, displacement = 40230.0, tpc = 56.9, lcf = -0.45, mtc = 746.0),
    HydrostaticRow(draft = 9.0, displacement = 45960.0, tpc = 57.7, lcf = -1.02, mtc = 771.0),
    HydrostaticRow(draft = 10.0, displacement = 51770.0, tpc = 58.4, lcf = -1.60, mtc = 795.0),
    HydrostaticRow(draft = 11.0, displacement = 57650.0, tpc = 59.1, lcf = -2.18, mtc = 818.0),
    HydrostaticRow(draft = 12.0, displacement = 63590.0, tpc = 59.7, lcf = -2.75, mtc = 840.0),
    HydrostaticRow(draft = 13.0, displacement = 69590.0, tpc = 60.2, lcf = -3.30, mtc = 862.0),
  )

  fun handysizeHydrostaticRows(): List<HydrostaticRow> = listOf(
    HydrostaticRow(draft = 2.0, displacement = 5120.0, tpc = 34.5, lcf = 1.80, mtc = 345.0),
    HydrostaticRow(draft = 3.0, displacement = 8650.0, tpc = 36.1, lcf = 1.45, mtc = 378.0),
    HydrostaticRow(draft = 4.0, displacement = 12320.0, tpc = 37.4, lcf = 1.05, mtc = 408.0),
    HydrostaticRow(draft = 5.0, displacement = 16120.0, tpc = 38.6, lcf = 0.60, mtc = 435.0),
    HydrostaticRow(draft = 6.0, displacement = 20030.0, tpc = 39.5, lcf = 0.10, mtc = 458.0),
    HydrostaticRow(draft = 7.0, displacement = 24020.0, tpc = 40.3, lcf = -0.42, mtc = 480.0),
    HydrostaticRow(draft = 8.0, displacement = 28090.0, tpc = 41.0, lcf = -0.95, mtc = 502.0),
    HydrostaticRow(draft = 9.0, displacement = 32220.0, tpc = 41.6, lcf = -1.48, mtc = 523.0),
    HydrostaticRow(draft = 10.0, displacement = 36410.0, tpc = 42.1, lcf = -2.02, mtc = 542.0),
  )

  fun mpFortuneHydrostaticRows(): List<HydrostaticRow> = listOf(
    HydrostaticRow(draft = 3.0, displacement = 9250.0, tpc = 34.8, lcf = 1.65, mtc = 385.0),
    HydrostaticRow(draft = 4.0, displacement = 12820.0, tpc = 36.2, lcf = 1.32, mtc = 412.0),
    HydrostaticRow(draft = 5.0, displacement = 16490.0, tpc = 37.5, lcf = 0.96, mtc = 438.0),
    HydrostaticRow(draft = 6.0, displacement = 20230.0, tpc = 38.6, lcf = 0.55, mtc = 463.0),
    HydrostaticRow(draft = 7.0, displacement = 24010.0, tpc = 39.5, lcf = 0.10, mtc = 487.0),
    HydrostaticRow(draft = 8.0, displacement = 27790.0, tpc = 40.3, lcf = -0.35, mtc = 510.0),
    HydrostaticRow(draft = 9.0, displacement = 31534.0, tpc = 41.0, lcf = -0.82, mtc = 532.0),
    HydrostaticRow(draft = 10.0, displacement = 35710.0, tpc = 41.6, lcf = -1.30, mtc = 554.0),
    HydrostaticRow(draft = 11.0, displacement = 39920.0, tpc = 42.1, lcf = -1.78, mtc = 576.0),
  )

  fun mpFortuneCargoHolds(): List<CargoHoldSpec> = listOf(
    CargoHoldSpec(holdNo = 1, name = "Hầm 1 (Hold 1)", grainVolumeM3 = 6850.0, baleVolumeM3 = 6510.0, tanktopAreaM2 = 250.0, maxTanktopStrengthMtPerM2 = 16.5, lcgMeters = -62.80),
    CargoHoldSpec(holdNo = 2, name = "Hầm 2 (Hold 2)", grainVolumeM3 = 9120.0, baleVolumeM3 = 8750.0, tanktopAreaM2 = 340.0, maxTanktopStrengthMtPerM2 = 17.5, lcgMeters = -35.00),
    CargoHoldSpec(holdNo = 3, name = "Hầm 3 (Hold 3)", grainVolumeM3 = 9480.0, baleVolumeM3 = 9090.0, tanktopAreaM2 = 355.0, maxTanktopStrengthMtPerM2 = 18.0, lcgMeters = -1.00),
    CargoHoldSpec(holdNo = 4, name = "Hầm 4 (Hold 4)", grainVolumeM3 = 9160.0, baleVolumeM3 = 8780.0, tanktopAreaM2 = 340.0, maxTanktopStrengthMtPerM2 = 17.5, lcgMeters = 27.00),
    CargoHoldSpec(holdNo = 5, name = "Hầm 5 (Hold 5)", grainVolumeM3 = 8190.0, baleVolumeM3 = 7820.0, tanktopAreaM2 = 305.0, maxTanktopStrengthMtPerM2 = 16.5, lcgMeters = 54.00),
  )

  fun supramaxCargoHolds(): List<CargoHoldSpec> = listOf(
    CargoHoldSpec(holdNo = 1, name = "Hầm 1 (Hold 1)", grainVolumeM3 = 12350.0, baleVolumeM3 = 11750.0, tanktopAreaM2 = 410.0, maxTanktopStrengthMtPerM2 = 22.0, lcgMeters = -65.70),
    CargoHoldSpec(holdNo = 2, name = "Hầm 2 (Hold 2)", grainVolumeM3 = 15280.0, baleVolumeM3 = 14650.0, tanktopAreaM2 = 520.0, maxTanktopStrengthMtPerM2 = 22.0, lcgMeters = -36.50),
    CargoHoldSpec(holdNo = 3, name = "Hầm 3 (Hold 3)", grainVolumeM3 = 15450.0, baleVolumeM3 = 14800.0, tanktopAreaM2 = 525.0, maxTanktopStrengthMtPerM2 = 25.0, lcgMeters = -7.30),
    CargoHoldSpec(holdNo = 4, name = "Hầm 4 (Hold 4)", grainVolumeM3 = 15100.0, baleVolumeM3 = 14480.0, tanktopAreaM2 = 515.0, maxTanktopStrengthMtPerM2 = 22.0, lcgMeters = 21.90),
    CargoHoldSpec(holdNo = 5, name = "Hầm 5 (Hold 5)", grainVolumeM3 = 13320.0, baleVolumeM3 = 12700.0, tanktopAreaM2 = 450.0, maxTanktopStrengthMtPerM2 = 22.0, lcgMeters = 51.10),
  )

  fun handysizeCargoHolds(): List<CargoHoldSpec> = listOf(
    CargoHoldSpec(holdNo = 1, name = "Hầm 1 (Hold 1)", grainVolumeM3 = 6100.0, baleVolumeM3 = 5800.0, tanktopAreaM2 = 225.0, maxTanktopStrengthMtPerM2 = 15.5, lcgMeters = -58.00),
    CargoHoldSpec(holdNo = 2, name = "Hầm 2 (Hold 2)", grainVolumeM3 = 8250.0, baleVolumeM3 = 7900.0, tanktopAreaM2 = 305.0, maxTanktopStrengthMtPerM2 = 17.0, lcgMeters = -32.00),
    CargoHoldSpec(holdNo = 3, name = "Hầm 3 (Hold 3)", grainVolumeM3 = 8400.0, baleVolumeM3 = 8050.0, tanktopAreaM2 = 315.0, maxTanktopStrengthMtPerM2 = 18.0, lcgMeters = -5.50),
    CargoHoldSpec(holdNo = 4, name = "Hầm 4 (Hold 4)", grainVolumeM3 = 8150.0, baleVolumeM3 = 7800.0, tanktopAreaM2 = 305.0, maxTanktopStrengthMtPerM2 = 17.0, lcgMeters = 20.50),
    CargoHoldSpec(holdNo = 5, name = "Hầm 5 (Hold 5)", grainVolumeM3 = 6950.0, baleVolumeM3 = 6600.0, tanktopAreaM2 = 260.0, maxTanktopStrengthMtPerM2 = 15.5, lcgMeters = 46.50),
  )
}

data class MaxLoadCalculation(
  val id: String = "",
  val vesselId: String = "",
  val fileName: String = "",
  val vesselName: String = "",
  val voyageNo: String = "",
  val loadingPort: String = "",
  val dischargingPort: String = "",
  val cargoName: String = "COAL",
  val stowageFactor: Double = 1.20,
  val loadPortZone: String = "SUMMER",
  val disportZone: String = "SUMMER",
  val limitingPoint: Double = 9.30,
  val waterDensity: Double = 1.025,
  val maxLimitDraft: Double = 9.000,
  val draftMode: String = MaxLoadDraftMode.CUSTOM.code,
  val selectedSeason: String = LoadLineSeason.SUMMER.code,
  val seasonalDrafts: SeasonalLoadLineDrafts = SeasonalLoadLineDrafts(),
  val sagAllowance: Double = 0.000,
  val lightShip: Double = 6443.0,
  val ballast: Double = 150.0,
  val freshWater: Double = 150.0,
  val fuelOil: Double = 632.5,
  val dieselOil: Double = 70.0,
  val constant: Double = 350.0,
  val hoggingSaggingMt: Double = 0.0,
  val otherOrConsumption: Double = 0.0,
  val postConsumption: Double = 0.0,
  val cargoDeclaredToLoad: Double = 0.0,
  val chartererNomination: Double = 26000.0,
  val molooPercent: Double = 10.0,
  val preparedBy: String = "Chief Officer",
  val notedBy: String = "Master",
  val maxLoadableResult: Double = 0.0,
  val useBaleVolume: Boolean = false,
  val compareBasis: String = HoldCompareBasis.DECLARED.code,
  val allocationMode: String = HoldAllocationMode.PROPORTIONAL.code,
  val manualHoldWeights: Map<Int, Double> = emptyMap(),
  val excludedHoldNos: List<Int> = emptyList(),
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val draftModeEnum: MaxLoadDraftMode get() = MaxLoadDraftMode.fromRaw(draftMode)
  val selectedSeasonEnum: LoadLineSeason get() = LoadLineSeason.fromRaw(selectedSeason) ?: LoadLineSeason.SUMMER
  val compareBasisEnum: HoldCompareBasis get() = HoldCompareBasis.fromRaw(compareBasis)
  val allocationModeEnum: HoldAllocationMode get() = HoldAllocationMode.fromRaw(allocationMode)
  val displayFileName: String
    get() = fileName.trim().ifBlank {
      val baseVessel = vesselName.ifBlank { "Tau" }
      val baseCargo = cargoName.ifBlank { "Cargo" }
      "$baseVessel - $baseCargo (${"%.2f".format(maxLimitDraft)}m)"
    }
}


