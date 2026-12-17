package com.example.model

enum class TrimmingMethod(val code: String) {
  TRIMMING_TABLE("TRIMMING_TABLE"),
  LCF_HYDROSTATIC("LCF_HYDROSTATIC");

  companion object {
    fun fromRaw(raw: String?): TrimmingMethod =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: TRIMMING_TABLE
  }
}

enum class LongitudinalSignMode(val code: String) {
  MIDSHIP_PLUS_AFT("MIDSHIP_PLUS_AFT"), // + Aft of midship, - Fwd of midship (Draft Survey Hydrostatics)
  MIDSHIP_PLUS_FWD("MIDSHIP_PLUS_FWD"), // + Fwd of midship, - Aft of midship (Trimming LCF/LCG)
  FROM_AP("FROM_AP");                   // Positive meters forward from Aft Perpendicular (0 = AP, LBP = FP)

  companion object {
    fun fromRaw(raw: String?): LongitudinalSignMode =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: MIDSHIP_PLUS_AFT
  }
}

enum class TrimmingHoldCountMode(val count: Int, val code: String) {
  ONE_HOLD(1, "ONE_HOLD"),
  TWO_HOLDS(2, "TWO_HOLDS"),
  THREE_HOLDS(3, "THREE_HOLDS");

  companion object {
    fun fromRaw(raw: String?): TrimmingHoldCountMode =
      entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: TWO_HOLDS
  }
}

data class HoldTableEffect(
  val fwdCmPer100Mt: Double = 0.0,
  val aftCmPer100Mt: Double = 0.0,
)

data class TrimTableDraftRow(
  val draftMeters: Double = 6.0,
  val holdEffects: Map<Int, HoldTableEffect> = emptyMap(),
)

data class TrimHydroRow(
  val draftMeters: Double = 6.0,
  val tpc: Double = 38.0,
  val mtc: Double = 460.0,
  val lcfInput: Double = 0.0,
)

data class HoldTrimSpec(
  val holdNo: Int = 1,
  val name: String = "CH 1",
  /**
   * LCG coordinate in the project's [TrimmingProject.lcgSignMode] convention.
   */
  val lcgInput: Double = 0.0,
  /** Trimming Table effect on Forward draft per +100 MT loaded in this hold (cm, + sinks, - rises). */
  val fwdEffectPer100MtCm: Double = 0.0,
  /** Trimming Table effect on Aft draft per +100 MT loaded in this hold (cm, + sinks, - rises). */
  val aftEffectPer100MtCm: Double = 0.0,
  /** Planned cargo weight in MT (+ to load, - to discharge/shift out). */
  val plannedCargoMt: Double = 0.0,
  val maxCapacityMt: Double = 0.0,
) {
  val shortLabel: String
    get() = "CH $holdNo"
}

data class TrimmingProject(
  val id: String = "",
  val projectName: String = "",
  val vesselId: String = "",
  val vesselName: String = "",
  val method: String = TrimmingMethod.TRIMMING_TABLE.code,
  val holdCountMode: String = TrimmingHoldCountMode.TWO_HOLDS.code,
  val selectedHoldNos: List<Int> = listOf(1, 3),
  val lcfSignMode: String = LongitudinalSignMode.MIDSHIP_PLUS_AFT.code,
  val lcgSignMode: String = LongitudinalSignMode.MIDSHIP_PLUS_AFT.code,
  val lbp: Double = 118.0,
  val initialFwdDraft: Double = 4.20,
  val initialAftDraft: Double = 5.10,
  // 6 Port / Starboard draft readings (when > 0, override initialFwdDraft/initialAftDraft cleanly)
  val dfPort: Double = 0.0,
  val dfStbd: Double = 0.0,
  val dmPort: Double = 0.0,
  val dmStbd: Double = 0.0,
  val daPort: Double = 0.0,
  val daStbd: Double = 0.0,
  val remainingCargoMt: Double = 1500.0,
  val waterDensity: Double = 1.025,
  val stdDensity: Double = 1.025,
  val tpc: Double = 22.5,
  val lcfInput: Double = 1.10,
  val mtc: Double = 165.0,
  val targetTrimMeters: Double = 0.0,
  val holds: List<HoldTrimSpec> = defaultThreeHoldSpecs(),
  val trimTableRows: List<TrimTableDraftRow> = emptyList(),
  val hydroRows: List<TrimHydroRow> = emptyList(),
  val notes: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val methodEnum: TrimmingMethod get() = TrimmingMethod.fromRaw(method)
  val holdCountModeEnum: TrimmingHoldCountMode get() = TrimmingHoldCountMode.fromRaw(holdCountMode)
  val lcfSignModeEnum: LongitudinalSignMode get() = LongitudinalSignMode.fromRaw(lcfSignMode)
  val lcgSignModeEnum: LongitudinalSignMode get() = LongitudinalSignMode.fromRaw(lcgSignMode)

  val hasSixDraftInputs: Boolean
    get() = dfPort > 0.0 || dfStbd > 0.0 || dmPort > 0.0 || dmStbd > 0.0 || daPort > 0.0 || daStbd > 0.0

  val effectiveDfMean: Double
    get() = if (dfPort > 0.0 || dfStbd > 0.0) {
      when {
        dfPort > 0.0 && dfStbd > 0.0 -> (dfPort + dfStbd) / 2.0
        dfPort > 0.0 -> dfPort
        else -> dfStbd
      }
    } else initialFwdDraft

  val effectiveDaMean: Double
    get() = if (daPort > 0.0 || daStbd > 0.0) {
      when {
        daPort > 0.0 && daStbd > 0.0 -> (daPort + daStbd) / 2.0
        daPort > 0.0 -> daPort
        else -> daStbd
      }
    } else initialAftDraft

  val effectiveEndsMean: Double
    get() = (effectiveDfMean + effectiveDaMean) / 2.0

  val effectiveDmMean: Double
    get() = if (dmPort > 0.0 || dmStbd > 0.0) {
      when {
        dmPort > 0.0 && dmStbd > 0.0 -> (dmPort + dmStbd) / 2.0
        dmPort > 0.0 -> dmPort
        else -> dmStbd
      }
    } else effectiveEndsMean

  val effectiveQuarterMean: Double
    get() = (effectiveDfMean + 6.0 * effectiveDmMean + effectiveDaMean) / 8.0

  val effectiveActualTrim: Double
    get() = effectiveDaMean - effectiveDfMean

  val displayTitle: String
    get() = projectName.trim().ifBlank {
      vesselName.trim().ifBlank { "MP Fortune" }
    }

  companion object {
    fun defaultThreeHoldSpecs(): List<HoldTrimSpec> = listOf(
      HoldTrimSpec(
        holdNo = 1,
        name = "CH 1",
        lcgInput = -28.5,
        fwdEffectPer100MtCm = 10.65,
        aftEffectPer100MtCm = -1.95,
        plannedCargoMt = 450.0,
        maxCapacityMt = 2800.0
      ),
      HoldTrimSpec(
        holdNo = 2,
        name = "CH 2",
        lcgInput = -2.2,
        fwdEffectPer100MtCm = 4.95,
        aftEffectPer100MtCm = 3.90,
        plannedCargoMt = 900.0,
        maxCapacityMt = 3400.0
      ),
      HoldTrimSpec(
        holdNo = 3,
        name = "CH 3",
        lcgInput = 24.5,
        fwdEffectPer100MtCm = -1.25,
        aftEffectPer100MtCm = 9.95,
        plannedCargoMt = 650.0,
        maxCapacityMt = 2900.0
      )
    )

    fun createDefaultProject(
      name: String = "Dự án Trimming 3 Hầm (Hold 1-2-3)",
      vesselName: String = "MV COASTAL TRADER"
    ): TrimmingProject = TrimmingProject(
      projectName = name,
      vesselName = vesselName,
      method = TrimmingMethod.TRIMMING_TABLE.code,
      holdCountMode = TrimmingHoldCountMode.TWO_HOLDS.code,
      selectedHoldNos = listOf(1, 3),
      lcfSignMode = LongitudinalSignMode.MIDSHIP_PLUS_AFT.code,
      lcgSignMode = LongitudinalSignMode.MIDSHIP_PLUS_AFT.code,
      lbp = 118.0,
      initialFwdDraft = 4.20,
      initialAftDraft = 5.10,
      remainingCargoMt = 1200.0,
      waterDensity = 1.025,
      stdDensity = 1.025,
      tpc = 22.5,
      lcfInput = 1.10,
      mtc = 165.0,
      targetTrimMeters = 0.0,
      holds = defaultThreeHoldSpecs(),
      notes = "Mẫu 3 hầm tiêu chuẩn: Hầm 1 (Mũi), Hầm 2 (Giữa), Hầm 3 (Lái)"
    )

    fun mpFortuneHydroRowsPlusFwd(): List<TrimHydroRow> = listOf(
      TrimHydroRow(draftMeters = 4.00, tpc = 36.2, mtc = 412.0, lcfInput = -1.32),
      TrimHydroRow(draftMeters = 5.00, tpc = 37.5, mtc = 438.0, lcfInput = -0.96),
      TrimHydroRow(draftMeters = 6.00, tpc = 38.6, mtc = 463.0, lcfInput = -0.55),
      TrimHydroRow(draftMeters = 7.00, tpc = 39.5, mtc = 487.0, lcfInput = -0.10),
      TrimHydroRow(draftMeters = 8.00, tpc = 40.3, mtc = 510.0, lcfInput = 0.35),
      TrimHydroRow(draftMeters = 9.00, tpc = 41.0, mtc = 532.0, lcfInput = 0.82),
      TrimHydroRow(draftMeters = 10.00, tpc = 41.6, mtc = 554.0, lcfInput = 1.30),
      TrimHydroRow(draftMeters = 11.00, tpc = 42.1, mtc = 576.0, lcfInput = 1.78),
    )

    fun mpFortuneFiveHoldsPlusFwd(): List<HoldTrimSpec> = listOf(
      HoldTrimSpec(holdNo = 1, name = "CH 1", lcgInput = 62.80, fwdEffectPer100MtCm = 8.90, aftEffectPer100MtCm = -3.60, plannedCargoMt = 898.0, maxCapacityMt = 4125.0),
      HoldTrimSpec(holdNo = 2, name = "CH 2", lcgInput = 35.00, fwdEffectPer100MtCm = 5.50, aftEffectPer100MtCm = -0.45, plannedCargoMt = 0.0, maxCapacityMt = 5950.0),
      HoldTrimSpec(holdNo = 3, name = "CH 3", lcgInput = 1.00, fwdEffectPer100MtCm = 2.40, aftEffectPer100MtCm = 2.50, plannedCargoMt = 0.0, maxCapacityMt = 6390.0),
      HoldTrimSpec(holdNo = 4, name = "CH 4", lcgInput = -27.00, fwdEffectPer100MtCm = -0.40, aftEffectPer100MtCm = 5.20, plannedCargoMt = 0.0, maxCapacityMt = 5950.0),
      HoldTrimSpec(holdNo = 5, name = "CH 5", lcgInput = -54.00, fwdEffectPer100MtCm = -3.05, aftEffectPer100MtCm = 7.75, plannedCargoMt = 602.0, maxCapacityMt = 5032.5),
    )

    fun mpFortuneSampleTrimTable(): List<TrimTableDraftRow> = listOf(
      TrimTableDraftRow(
        draftMeters = 6.00,
        holdEffects = mapOf(
          1 to HoldTableEffect(fwdCmPer100Mt = 9.85, aftCmPer100Mt = -4.25),
          2 to HoldTableEffect(fwdCmPer100Mt = 6.05, aftCmPer100Mt = -0.65),
          3 to HoldTableEffect(fwdCmPer100Mt = 2.55, aftCmPer100Mt = 2.65),
          4 to HoldTableEffect(fwdCmPer100Mt = -0.55, aftCmPer100Mt = 5.65),
          5 to HoldTableEffect(fwdCmPer100Mt = -3.50, aftCmPer100Mt = 8.50),
        )
      ),
      TrimTableDraftRow(
        draftMeters = 9.00,
        holdEffects = mapOf(
          1 to HoldTableEffect(fwdCmPer100Mt = 8.90, aftCmPer100Mt = -3.60),
          2 to HoldTableEffect(fwdCmPer100Mt = 5.50, aftCmPer100Mt = -0.45),
          3 to HoldTableEffect(fwdCmPer100Mt = 2.40, aftCmPer100Mt = 2.50),
          4 to HoldTableEffect(fwdCmPer100Mt = -0.40, aftCmPer100Mt = 5.20),
          5 to HoldTableEffect(fwdCmPer100Mt = -3.05, aftCmPer100Mt = 7.75),
        )
      )
    )

    fun createMpFortuneTrimmingProject(): TrimmingProject = TrimmingProject(
      projectName = "MP Fortune",
      vesselName = "MP Fortune",
      method = TrimmingMethod.TRIMMING_TABLE.code,
      holdCountMode = TrimmingHoldCountMode.TWO_HOLDS.code,
      selectedHoldNos = listOf(1, 5),
      lcfSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD.code,
      lcgSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD.code,
      lbp = 160.50,
      initialFwdDraft = 9.355,
      initialAftDraft = 9.890,
      dfPort = 9.36,
      dfStbd = 9.35,
      dmPort = 9.62,
      dmStbd = 9.62,
      daPort = 9.82,
      daStbd = 9.96,
      remainingCargoMt = 1500.0,
      waterDensity = 1.025,
      stdDensity = 1.025,
      tpc = 41.37,
      lcfInput = 1.12,
      mtc = 545.6,
      targetTrimMeters = 0.00,
      holds = mpFortuneFiveHoldsPlusFwd(),
      trimTableRows = mpFortuneSampleTrimTable(),
      hydroRows = mpFortuneHydroRowsPlusFwd(),
      notes = "MP Fortune 5-Hold Trimming (Trimming Table & Hydrostatic LCF)"
    )
  }
}
