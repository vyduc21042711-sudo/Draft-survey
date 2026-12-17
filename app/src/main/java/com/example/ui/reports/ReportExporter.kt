package com.example.ui.reports

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.AppLanguage
import com.example.domain.StageCalculationResult
import com.example.domain.SurveyCalculationSummary
import com.example.model.SurveyType
import com.example.ui.i18n.displayLabel

object ReportExporter {

  fun draftSurveyPdfJobName(survey: com.example.model.DraftSurvey, vesselName: String): String =
    survey.displayTitle
      .replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
      .trim('_')
      .ifBlank { "DraftSurvey_${vesselName.replace(" ", "_")}" }

  fun sharePlainTextReport(
    context: Context,
    summary: SurveyCalculationSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ) {
    val text = buildPlainTextReport(summary, language)
    val isEn = language == AppLanguage.ENGLISH
    val title = summary.survey.displayTitle.ifBlank { summary.vessel.name }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(
        Intent.EXTRA_SUBJECT,
        if (isEn) "Draft Survey Report - $title" else "Báo cáo Giám định Mớn nước - $title"
      )
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
      Intent.createChooser(intent, if (isEn) "Share Draft Survey Report" else "Chia sẻ báo cáo giám định")
    )
  }

  fun printOrExportPdf(
    context: Context,
    summary: SurveyCalculationSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ) {
    val html = buildHtmlReport(summary, language)
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
      override fun onPageFinished(view: WebView?, url: String?) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = draftSurveyPdfJobName(summary.survey, summary.vessel.name)
        val adapter = webView.createPrintDocumentAdapter(jobName)
        val attrs = PrintAttributes.Builder()
          .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
          .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
          .build()
        printManager.print(jobName, adapter, attrs)
      }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
  }

  fun buildPlainTextReport(
    summary: SurveyCalculationSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ): String {
    val isEn = language == AppLanguage.ENGLISH
    val v = summary.vessel
    val s = summary.survey
    val i = summary.initialResult
    val f = summary.finalResult
    val sb = StringBuilder()
    sb.appendLine("==========================================")
    sb.appendLine(if (isEn) "DRAFT SURVEY REPORT" else "BÁO CÁO GIÁM ĐỊNH MỚN NƯỚC (DRAFT SURVEY)")
    sb.appendLine("==========================================")
    if (s.fileName.isNotBlank()) {
      sb.appendLine("${if (isEn) "File" else "Tên hồ sơ"}: ${s.fileName.trim()}")
    }
    sb.appendLine("${if (isEn) "Vessel" else "Tàu"}: ${v.name} (IMO: ${v.imoNumber.ifBlank { "-" }})")
    sb.appendLine("${if (isEn) "Cert No." else "Số chứng thư"}: ${s.surveyNumber.ifBlank { "-" }} | ${if (isEn) "Port" else "Cảng"}: ${s.portName.ifBlank { "-" }}")
    sb.appendLine("${if (isEn) "Operation" else "Loại hình"}: ${s.surveyTypeEnum.displayLabel(language)}")
    sb.appendLine("${if (isEn) "Cargo" else "Hàng hóa"}: ${s.cargoName.ifBlank { "-" }}")
    sb.appendLine("LBP: ${"%.2f".format(v.lbp)} m | Lightship: ${"%.2f".format(v.lightShip)} MT")
    sb.appendLine("------------------------------------------")
    sb.appendLine("[INITIAL] (${i.stage.surveyTimeText.ifBlank { "-" }})")
    sb.appendLine("  ${if (isEn) "Mean Drafts" else "Mớn TB"} (F/M/A): ${"%.3f".format(i.fwdMean)} / ${"%.3f".format(i.midMean)} / ${"%.3f".format(i.aftMean)} m")
    sb.appendLine("  ${if (isEn) "Mark Dist" else "K/C thước"} (dF/dM/dA): ${"%.2f".format(i.effectiveFwdMarkDist)} / ${"%.2f".format(i.effectiveMidMarkDist)} / ${"%.2f".format(i.effectiveAftMarkDist)} m")
    sb.appendLine("  ${if (isEn) "Corrected" else "Mớn hiệu chỉnh"} (F/M/A): ${"%.3f".format(i.fwdCorrected)} / ${"%.3f".format(i.midCorrected)} / ${"%.3f".format(i.aftCorrected)} m")
    fun fmtHogSagText(res: StageCalculationResult): String = when {
      res.isSagging -> "Sag +${"%.1f".format(res.hullDeflection * 100.0)} cm"
      res.isHogging -> "Hog ${"%.1f".format(res.hullDeflection * 100.0)} cm"
      else -> "0.0 cm"
    }
    sb.appendLine("  D(M/M): ${"%.4f".format(i.selectedMeanDraft)} m | Trim: ${"%.3f".format(i.trueTrim)} m (${"%.2f".format(i.trimAngleDeg)}°) | List: ${"%.3f".format(i.listMeters)} m (${"%.2f".format(i.listAngleDeg)}°) | Hog/Sag: ${fmtHogSagText(i)}")
    sb.appendLine("  Δ tab: ${"%.2f".format(i.displacementTab)} | Δ1: ${"%.2f".format(i.firstTrimCorrection)} | Δ2: ${"%.2f".format(i.secondTrimCorrection)}")
    sb.appendLine("  SG: ${"%.4f".format(i.stage.waterDensity)} -> Δ corr: ${"%.2f".format(i.densityCorrectedDisplacement)} MT")
    sb.appendLine("  ${if (isEn) "Deductibles" else "Tổng khấu trừ"}: ${"%.2f".format(i.totalDeductibles)} MT | Net Δ: ${"%.2f".format(i.netDisplacement)} MT")
    if (f != null) {
      sb.appendLine("------------------------------------------")
      sb.appendLine("[FINAL] (${f.stage.surveyTimeText.ifBlank { "-" }})")
      sb.appendLine("  ${if (isEn) "Mean Drafts" else "Mớn TB"} (F/M/A): ${"%.3f".format(f.fwdMean)} / ${"%.3f".format(f.midMean)} / ${"%.3f".format(f.aftMean)} m")
      sb.appendLine("  ${if (isEn) "Mark Dist" else "K/C thước"} (dF/dM/dA): ${"%.2f".format(f.effectiveFwdMarkDist)} / ${"%.2f".format(f.effectiveMidMarkDist)} / ${"%.2f".format(f.effectiveAftMarkDist)} m")
      sb.appendLine("  ${if (isEn) "Corrected" else "Mớn hiệu chỉnh"} (F/M/A): ${"%.3f".format(f.fwdCorrected)} / ${"%.3f".format(f.midCorrected)} / ${"%.3f".format(f.aftCorrected)} m")
      sb.appendLine("  D(M/M): ${"%.4f".format(f.selectedMeanDraft)} m | Trim: ${"%.3f".format(f.trueTrim)} m (${"%.2f".format(f.trimAngleDeg)}°) | List: ${"%.3f".format(f.listMeters)} m (${"%.2f".format(f.listAngleDeg)}°) | Hog/Sag: ${fmtHogSagText(f)}")
      sb.appendLine("  Δ tab: ${"%.2f".format(f.displacementTab)} | Δ1: ${"%.2f".format(f.firstTrimCorrection)} | Δ2: ${"%.2f".format(f.secondTrimCorrection)}")
      sb.appendLine("  SG: ${"%.4f".format(f.stage.waterDensity)} -> Δ corr: ${"%.2f".format(f.densityCorrectedDisplacement)} MT")
      sb.appendLine("  ${if (isEn) "Deductibles" else "Tổng khấu trừ"}: ${"%.2f".format(f.totalDeductibles)} MT | Net Δ: ${"%.2f".format(f.netDisplacement)} MT")
      sb.appendLine("==========================================")
      val cargoHeader = when (s.surveyTypeEnum) {
        SurveyType.LOADING -> if (isEn) "CARGO LOADED" else "LƯỢNG HÀNG ĐÃ XẾP"
        SurveyType.DISCHARGING -> if (isEn) "CARGO DISCHARGED" else "LƯỢNG HÀNG ĐÃ DỠ"
      }
      sb.appendLine("$cargoHeader: ${"%.2f".format(summary.cargoWeight)} MT")
    } else {
      sb.appendLine("==========================================")
      sb.appendLine(if (isEn) "FINAL DATA PENDING" else "CHƯA CÓ SỐ LIỆU FINAL")
    }
    sb.appendLine("${if (isEn) "SHIP'S CONSTANT" else "HẰNG SỐ TÀU (CONSTANT)"}: ${"%.2f".format(summary.shipConstant)} MT")
    if (summary.blDifference != null && summary.blDifferencePercent != null) {
      sb.appendLine("${if (isEn) "VS B/L" else "SO SÁNH B/L"} (${"%.2f".format(s.blQuantity)} MT): ${"%.2f".format(summary.blDifference)} MT (${"%.3f".format(summary.blDifferencePercent)}%)")
    }
    if (s.notes.isNotBlank()) {
      sb.appendLine("${if (isEn) "Remarks" else "Ghi chú"}: ${s.notes}")
    }
    return sb.toString()
  }

  private fun esc(raw: String): String = raw
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")

  internal fun buildHtmlReport(summary: SurveyCalculationSummary, language: AppLanguage): String {
    val isEn = language == AppLanguage.ENGLISH
    val v = summary.vessel
    val s = summary.survey
    val i = summary.initialResult
    val f = summary.finalResult

    fun fmt(d: Double?, p: Int = 2): String = if (d == null) "—" else "%.${p}f".format(d)
    fun lb(vi: String, en: String) = if (isEn) en else vi

    fun fmtHogSagHtml(res: StageCalculationResult?): String = when {
      res == null -> "—"
      res.isSagging -> "Sag +${"%.1f".format(res.hullDeflection * 100.0)} cm"
      res.isHogging -> "Hog ${"%.1f".format(res.hullDeflection * 100.0)} cm"
      else -> "0.0 cm"
    }

    val tableRows = listOf(
      Triple(lb("Thời gian đọc mớn", "Reading Time"), esc(i.stage.surveyTimeText.ifBlank { "-" }), esc(f?.stage?.surveyTimeText?.ifBlank { "-" } ?: "—")) to false,
      Triple(lb("Mớn mũi TB (Fwd Mean)", "Fwd Mean Draft"), "${fmt(i.fwdMean, 3)} m", "${fmt(f?.fwdMean, 3)} m") to false,
      Triple(lb("Mớn giữa TB (Mid Mean)", "Mid Mean Draft"), "${fmt(i.midMean, 3)} m", "${fmt(f?.midMean, 3)} m") to false,
      Triple(lb("Mớn lái TB (Aft Mean)", "Aft Mean Draft"), "${fmt(i.aftMean, 3)} m", "${fmt(f?.aftMean, 3)} m") to false,
      Triple(lb("Khoảng cách dF/dM/dA (m)", "Mark Dist dF/dM/dA (m)"), "${fmt(i.effectiveFwdMarkDist, 2)} / ${fmt(i.effectiveMidMarkDist, 2)} / ${fmt(i.effectiveAftMarkDist, 2)}", if (f != null) "${fmt(f.effectiveFwdMarkDist, 2)} / ${fmt(f.effectiveMidMarkDist, 2)} / ${fmt(f.effectiveAftMarkDist, 2)}" else "—") to false,
      Triple(lb("Mớn mũi hiệu chỉnh (Fwd Corr)", "Fwd Corrected Draft"), "${fmt(i.fwdCorrected, 3)} m", "${fmt(f?.fwdCorrected, 3)} m") to false,
      Triple(lb("Mớn giữa hiệu chỉnh (Mid Corr)", "Mid Corrected Draft"), "${fmt(i.midCorrected, 3)} m", "${fmt(f?.midCorrected, 3)} m") to false,
      Triple(lb("Mớn lái hiệu chỉnh (Aft Corr)", "Aft Corrected Draft"), "${fmt(i.aftCorrected, 3)} m", "${fmt(f?.aftCorrected, 3)} m") to false,
      Triple(lb("Độ chúi thực (True Trim)", "True Trim"), "${fmt(i.trueTrim, 3)} m (${fmt(i.trimAngleDeg, 2)}°)", if (f != null) "${fmt(f.trueTrim, 3)} m (${fmt(f.trimAngleDeg, 2)}°)" else "—") to false,
      Triple(lb("Độ nghiêng (List / Heel)", "List / Heel"), "${fmt(i.listMeters, 3)} m (${fmt(i.listAngleDeg, 2)}°)", if (f != null) "${fmt(f.listMeters, 3)} m (${fmt(f.listAngleDeg, 2)}°)" else "—") to false,
      Triple(lb("Biến dạng thân tàu (Hog / Sag)", "Hull Deflection (Hog / Sag)"), fmtHogSagHtml(i), fmtHogSagHtml(f)) to false,
      Triple(lb("Mớn chuẩn tính toán (D M/M)", "Calculated Mean Draft D(M/M)"), "${fmt(i.selectedMeanDraft, 4)} m", "${fmt(f?.selectedMeanDraft, 4)} m") to true,
      Triple(lb("Lượng chiếm nước bảng (Δ tab)", "Hydrostatic Displacement (Δ tab)"), "${fmt(i.displacementTab)} MT", "${fmt(f?.displacementTab)} MT") to false,
      Triple("TPC / LCF", "${fmt(i.tpc)} / ${fmt(i.lcf, 3)}", "${fmt(f?.tpc)} / ${fmt(f?.lcf, 3)}") to false,
      Triple(lb("Hiệu chỉnh chúi cấp 1 (Δ1)", "1st Trim Correction (Δ1)"), "${fmt(i.firstTrimCorrection)} MT", "${fmt(f?.firstTrimCorrection)} MT") to false,
      Triple(lb("Hiệu chỉnh Nemoto cấp 2 (Δ2)", "2nd Nemoto Correction (Δ2)"), "${fmt(i.secondTrimCorrection)} MT", "${fmt(f?.secondTrimCorrection)} MT") to false,
      Triple(lb("Lượng chiếm nước sau chúi", "Trim Corrected Displacement"), "${fmt(i.trimCorrectedDisplacement)} MT", "${fmt(f?.trimCorrectedDisplacement)} MT") to false,
      Triple(lb("Tỷ trọng nước đo được", "Observed Water Density"), fmt(i.stage.waterDensity, 4), fmt(f?.stage?.waterDensity, 4)) to false,
      Triple(lb("Lượng chiếm nước theo tỷ trọng", "Density Corrected Displacement"), "${fmt(i.densityCorrectedDisplacement)} MT", "${fmt(f?.densityCorrectedDisplacement)} MT") to true,
      Triple(lb("Nước dằn (Ballast Water)", "Ballast Water"), "${fmt(i.stage.ballastWater)} MT", "${fmt(f?.stage?.ballastWater)} MT") to false,
      Triple(lb("Dầu FO + DO", "Fuel Oil + Diesel Oil"), "${fmt(i.stage.fuelOil + i.stage.dieselOil)} MT", if (f != null) "${fmt(f.stage.fuelOil + f.stage.dieselOil)} MT" else "—") to false,
      Triple(lb("Nước ngọt + Khác", "Fresh Water + Others"), "${fmt(i.stage.freshWater + i.stage.others)} MT", if (f != null) "${fmt(f.stage.freshWater + f.stage.others)} MT" else "—") to false,
      Triple(lb("Tổng khấu trừ (Deductibles)", "Total Deductibles"), "${fmt(i.totalDeductibles)} MT", "${fmt(f?.totalDeductibles)} MT") to false,
      Triple(lb("Lượng chiếm nước tịnh (Net Δ)", "Net Displacement (Net Δ)"), "${fmt(i.netDisplacement)} MT", "${fmt(f?.netDisplacement)} MT") to true,
    ).joinToString("\n") { (triple, highlight) ->
      val (label, initVal, finalVal) = triple
      val cls = if (highlight) " class='hl'" else ""
      "<tr$cls><td>$label</td><td class='num'>$initVal</td><td class='num'>$finalVal</td></tr>"
    }

    val insightsHtml = summary.insights.joinToString("\n") { insight ->
      "<li><b>${esc(insight.title)}:</b> ${esc(insight.detail)}</li>"
    }

    val opLabel = when (s.surveyTypeEnum) {
      SurveyType.LOADING -> lb("XẾP HÀNG (LOADING)", "LOADING")
      SurveyType.DISCHARGING -> lb("DỠ HÀNG (DISCHARGING)", "DISCHARGING")
    }

    val cargoHeadline = when {
      f != null && s.surveyTypeEnum == SurveyType.LOADING -> "${lb("LƯỢNG HÀNG ĐÃ XẾP", "TOTAL CARGO LOADED")}: ${fmt(summary.cargoWeight)} MT"
      f != null -> "${lb("LƯỢNG HÀNG ĐÃ DỠ", "TOTAL CARGO DISCHARGED")}: ${fmt(summary.cargoWeight)} MT"
      else -> lb("Chưa hoàn tất Final", "Pending Final")
    }

    val blSnippet = if (summary.blDifference != null) {
      " &nbsp;|&nbsp; ${lb("So sánh B/L", "vs B/L")} (${fmt(s.blQuantity)} MT): <b>${fmt(summary.blDifference)} MT (${fmt(summary.blDifferencePercent, 3)}%)</b>"
    } else ""

    return """
      <!DOCTYPE html>
      <html lang="${language.code}">
      <head>
        <meta charset="UTF-8" />
        <style>
          @page { size: A4 portrait; margin: 7mm 9mm; }
          * { box-sizing: border-box; }
          html, body { margin: 0; padding: 0; font-family: sans-serif; color: #0B2545; font-size: 9.2px; line-height: 1.24; }
          .page-wrap { width: 100%; max-height: 278mm; page-break-inside: avoid; break-inside: avoid; }
          .header { border-bottom: 2px solid #0B2545; padding-bottom: 4px; margin-bottom: 6px; }
          h1 { margin: 0; font-size: 13.5px; letter-spacing: 0.4px; }
          .sub { color: #475569; margin-top: 2px; font-size: 8.6px; }
          .grid { display: table; width: 100%; margin-bottom: 6px; background: #F3F6FA; padding: 4px 6px; border-radius: 4px; border: 1px solid #DCE4F0; }
          .row { display: table-row; }
          .cell { display: table-cell; padding: 1.5px 6px; width: 50%; font-size: 9px; }
          table.calc { width: 100%; border-collapse: collapse; margin-top: 4px; }
          table.calc th, table.calc td { border: 1px solid #CBD5E1; padding: 2.3px 6px; text-align: left; font-size: 8.9px; line-height: 1.18; }
          table.calc th { background: #0B2545; color: #FFFFFF; font-size: 9.2px; padding: 3.5px 6px; }
          table.calc tr { page-break-inside: avoid; break-inside: avoid; }
          tr.hl { background: #E6F4F1; font-weight: bold; }
          td.num { text-align: right; font-family: monospace; white-space: nowrap; }
          .result-box { margin-top: 6px; padding: 6px 8px; background: #CCFBF1; border: 1.5px solid #0F766E; border-radius: 5px; page-break-inside: avoid; break-inside: avoid; }
          .cargo { font-size: 12.5px; font-weight: bold; color: #0F766E; margin-bottom: 2px; }
          .result-meta { font-size: 9px; color: #0B2545; }
          .insights-box { margin-top: 5px; padding: 4px 8px; background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 4px; page-break-inside: avoid; break-inside: avoid; }
          .insights-title { margin: 0 0 2px 0; font-size: 9.5px; font-weight: bold; color: #0B2545; }
          .insights-box ul { margin: 0; padding-left: 14px; }
          .insights-box li { font-size: 8.3px; line-height: 1.22; margin-bottom: 1px; color: #1E293B; }
          .remarks { margin: 4px 0 0 0; font-size: 8.5px; color: #334155; }
          .sign { margin-top: 8px; width: 100%; border-collapse: collapse; page-break-inside: avoid; break-inside: avoid; }
          .sign td { border: none; text-align: center; width: 50%; padding-top: 4px; font-size: 9px; }
          .sign-space { height: 28px; }
          @media print {
            body { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
          }
        </style>
      </head>
      <body>
        <div class="page-wrap">
          <div class="header">
            <h1>${lb("CHỨNG THƯ GIÁM ĐỊNH MỚN NƯỚC / DRAFT SURVEY REPORT", "DRAFT SURVEY CERTIFICATE & REPORT")}</h1>
            <div class="sub">${if (s.fileName.isNotBlank()) "${lb("Hồ sơ", "File")}: <b>${esc(s.fileName.trim())}</b> • " else ""}${lb("Số", "No.")}: ${esc(s.surveyNumber.ifBlank { "AUTO" })} • ${lb("Hình thức", "Operation")}: $opLabel • ${lb("Công thức", "Formula")}: ${esc(s.meanModeEnum.displayLabel(language))}</div>
          </div>
          <div class="grid">
            <div class="row">
              <div class="cell"><b>${lb("Tên tàu", "Vessel")}:</b> ${esc(v.name)} (IMO: ${esc(v.imoNumber.ifBlank { "-" })})</div>
              <div class="cell"><b>${lb("Cảng giám định", "Port")}:</b> ${esc(s.portName.ifBlank { "-" })}</div>
            </div>
            <div class="row">
              <div class="cell"><b>LBP / Lightship:</b> ${fmt(v.lbp)} m / ${fmt(v.lightShip)} MT</div>
              <div class="cell"><b>${lb("Tên hàng hóa", "Cargo")}:</b> ${esc(s.cargoName.ifBlank { "-" })}</div>
            </div>
            <div class="row">
              <div class="cell"><b>${lb("Giám định viên", "Marine Surveyor")}:</b> ${esc(s.surveyorName.ifBlank { "-" })}</div>
              <div class="cell"><b>${lb("Đại diện tàu", "Vessel Representative")}:</b> ${esc(s.chiefOfficerName.ifBlank { "-" })}</div>
            </div>
          </div>
          <table class="calc">
            <thead>
              <tr>
                <th>${lb("Hạng mục tính toán", "Calculation Item")}</th>
                <th style="text-align:right;">Initial</th>
                <th style="text-align:right;">Final</th>
              </tr>
            </thead>
            <tbody>
              $tableRows
            </tbody>
          </table>
          <div class="result-box">
            <div class="cargo">$cargoHeadline</div>
            <div class="result-meta">${lb("Hằng số tàu (Ship's Constant)", "Ship's Constant")}: <b>${fmt(summary.shipConstant)} MT</b>$blSnippet</div>
          </div>
          ${if (insightsHtml.isNotBlank()) "<div class='insights-box'><div class='insights-title'>${lb("Đánh giá tự động", "Automated Survey Insights")}</div><ul>$insightsHtml</ul></div>" else ""}
          ${if (s.notes.isNotBlank()) "<div class='remarks'><b>${lb("Ghi chú", "Remarks")}:</b> ${esc(s.notes)}</div>" else ""}
          <table class="sign">
            <tr>
              <td><b>MASTER / CHIEF OFFICER</b><div class="sign-space"></div>${esc(s.chiefOfficerName)}</td>
              <td><b>MARINE SURVEYOR</b><div class="sign-space"></div>${esc(s.surveyorName)}</td>
            </tr>
          </table>
        </div>
      </body>
      </html>
    """.trimIndent()
  }

  fun buildMaxLoadText(
    summary: com.example.domain.MaxLoadSummary
  ): String {
    val c = summary.calc
    val customName = c.displayFileName
    return buildString {
      appendLine("PRE-LOADING CALCULATION: MAX LOADABLE CARGO")
      appendLine("File: $customName")
      appendLine("Vessel: ${summary.vessel.name} | Voy: ${c.voyageNo.ifBlank { "-" }}")
      appendLine("Load Port: ${c.loadingPort.ifBlank { "-" }} -> Disport: ${c.dischargingPort.ifBlank { "-" }}")
      appendLine("Cargo: ${c.cargoName} (SF: ${"%.2f".format(c.stowageFactor)} m3/MT)")
      appendLine("Max Limit Draft: ${"%.3f".format(c.maxLimitDraft)} m | Sag Allow: ${"%.1f".format(c.sagAllowance * 100.0)} cm -> SW Draft: ${"%.3f".format(summary.effectiveSaltWaterDraft)} m")
      appendLine("Water Density: ${"%.4f".format(c.waterDensity)} T/m3")
      appendLine("Displ @ Std (${"%.3f".format(summary.vessel.stdDensity)}): ${"%.2f".format(summary.displacementAtStdDensity)} MT")
      appendLine("Density Corr: ${"%.2f".format(summary.densityCorrection)} MT")
      appendLine("Displ @ Loading Port (A): ${"%.2f".format(summary.displacementAtLoadingPort)} MT")
      appendLine("Light Ship (B): ${"%.2f".format(c.lightShip)} MT")
      appendLine("Total Deadweight (C = A - B): ${"%.2f".format(summary.totalDeadweight)} MT")
      appendLine("Total NCW (D): ${"%.2f".format(summary.totalNcw)} MT")
      appendLine("Loadable Cargo (E = C - D): ${"%.2f".format(summary.loadableCargoBeforeConsumption)} MT")
      appendLine("Max. Loadable Cargo: ${"%.2f".format(summary.maxLoadableCargo)} MT")
      appendLine("Cargo Declared to Load: ${"%.2f".format(c.cargoDeclaredToLoad)} MT")
      appendLine("Difference: ${"%.2f".format(summary.declaredDifference)} MT")
    }
  }

  fun shareMaxLoadText(
    context: Context,
    summary: com.example.domain.MaxLoadSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ) {
    val isEn = language == AppLanguage.ENGLISH
    val customName = summary.calc.displayFileName
    val text = buildMaxLoadText(summary)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, customName)
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
      Intent.createChooser(intent, if (isEn) "Share Max Loadable Calculation" else "Chia sẻ bảng tính Max Loadable")
    )
  }

  fun buildMaxLoadHtml(
    summary: com.example.domain.MaxLoadSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ): String {
    val c = summary.calc
    fun f(v: Double, d: Int = 2) = "%.${d}f".format(v)
    return """
      <!DOCTYPE html>
      <html lang="${language.code}">
      <head>
        <meta charset="UTF-8" />
        <style>
          body { font-family: sans-serif; color: #0B2545; margin: 22px; font-size: 12px; }
          h2 { text-align: center; text-decoration: underline; margin: 8px 0 14px 0; }
          table { width: 100%; border-collapse: collapse; margin-bottom: 12px; }
          td, th { border: 1px solid #CBD5E1; padding: 5px 8px; }
          th { background: #0B2545; color: #fff; text-align: left; }
          .num { text-align: right; font-family: monospace; }
          .bold { font-weight: bold; }
          .highlight { background: #CCFBF1; font-weight: bold; }
        </style>
      </head>
      <body>
        <table style="border:none;">
          <tr>
            <td style="border:none;"><b>M.V.: ${esc(summary.vessel.name)}</b><br/>Voy No.: ${esc(c.voyageNo.ifBlank { "-" })}</td>
            <td style="border:none; text-align:right;">Loading port: ${esc(c.loadingPort.ifBlank { "-" })}<br/>Discharging port: ${esc(c.dischargingPort.ifBlank { "-" })}</td>
          </tr>
        </table>
        <h2>Pre-Loading Calculation : Cargo by Deadweight AT LOADING PORT</h2>
        <div style="text-align:center; color:#475569; margin-bottom:10px;">File: <b>${esc(c.displayFileName)}</b></div>
        <table>
          <tr><td>Cargo: <b>${esc(c.cargoName)}</b></td><td>LOADPORT ZONE: <b>${esc(c.loadPortZone)}</b></td></tr>
          <tr><td>Cargo Stowage Factor (SF): <b>${f(c.stowageFactor)} m³/MT</b></td><td>DISPORT ZONE: <b>${esc(c.disportZone)}</b></td></tr>
          <tr><td>Water Density: <b>${f(c.waterDensity, 4)} T/m³</b></td><td>LIMITING Point: <b>${f(c.limitingPoint, 2)} m</b></td></tr>
        </table>
        <table>
          <tr><td>Maximum limit draft</td><td class="num">${f(c.maxLimitDraft, 3)} m</td></tr>
          <tr><td>Allowance for Sagging (-)</td><td class="num">${f(c.sagAllowance * 100.0, 1)} cm</td></tr>
          <tr class="bold"><td>Salt Water Draft (with Sag. Allow)</td><td class="num">${f(summary.effectiveSaltWaterDraft, 3)} m</td></tr>
          <tr><td>Displ. at den-${f(summary.vessel.stdDensity, 3)} Draft</td><td class="num">${f(summary.displacementAtStdDensity)} MT</td></tr>
          <tr><td>Density correction (S.G Corr.)</td><td class="num">${f(summary.densityCorrection)} MT</td></tr>
          <tr class="bold"><td>Displ at loading port (A)</td><td class="num">${f(summary.displacementAtLoadingPort)} MT</td></tr>
          <tr><td>Light Ship (B)</td><td class="num">${f(c.lightShip)} MT</td></tr>
          <tr class="bold"><td>Total Deadweight (C) = (A) - (B)</td><td class="num">${f(summary.totalDeadweight)} MT</td></tr>
        </table>
        <table>
          <thead><tr><th>Non Cargo Weights (NCW)</th><th style="text-align:right;">Weight (MT)</th></tr></thead>
          <tbody>
            <tr><td>1. Ballast</td><td class="num">${f(c.ballast)}</td></tr>
            <tr><td>2. Fresh Water</td><td class="num">${f(c.freshWater)}</td></tr>
            <tr><td>3. Fuel Oil</td><td class="num">${f(c.fuelOil)}</td></tr>
            <tr><td>4. Diesel Oil</td><td class="num">${f(c.dieselOil)}</td></tr>
            <tr><td>5. Constant</td><td class="num">${f(c.constant)}</td></tr>
            <tr><td>6. Hogging/Sagging</td><td class="num">${f(c.hoggingSaggingMt)}</td></tr>
            <tr><td>7. Other or total consumption</td><td class="num">${f(c.otherOrConsumption)}</td></tr>
            <tr class="bold"><td>Total NCW (D)</td><td class="num">${f(summary.totalNcw)} MT</td></tr>
            <tr class="bold"><td>Loadable Cargo (E) = (C - D)</td><td class="num">${f(summary.loadableCargoBeforeConsumption)} MT</td></tr>
            <tr><td>Consumption</td><td class="num">${f(c.postConsumption)} MT</td></tr>
            <tr class="highlight"><td>Max. Loadable Cargo</td><td class="num">${f(summary.maxLoadableCargo)} MT</td></tr>
            <tr><td>Cargo Declared to Load</td><td class="num">${f(c.cargoDeclaredToLoad)} MT</td></tr>
            <tr><td>Difference</td><td class="num">${f(summary.declaredDifference)} MT</td></tr>
          </tbody>
        </table>
        <p style="font-size:11px; color:#475569; margin-top:8px;">
          NOTE: The above calculation are pre-computation only, regardless of actual density, vessel stability and deflection (hogging &amp; sagging).
        </p>
        <table style="border:none; margin-top:20px;">
          <tr>
            <td style="border:none; text-align:center;">Prepared by:<br/><br/><br/><b>${esc(c.preparedBy)}</b></td>
            <td style="border:none; text-align:center;">Noted by:<br/><br/><br/><b>${esc(c.notedBy)}</b></td>
          </tr>
        </table>
      </body>
      </html>
    """.trimIndent()
  }

  fun printMaxLoadPdf(
    context: Context,
    summary: com.example.domain.MaxLoadSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ) {
    val c = summary.calc
    val html = buildMaxLoadHtml(summary, language)
    val safeJobName = c.displayFileName
      .replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
      .trim('_')
      .ifBlank { "MaxLoad_${summary.vessel.name.replace(" ", "_")}" }
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
      override fun onPageFinished(view: WebView?, url: String?) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = webView.createPrintDocumentAdapter(safeJobName)
        printManager.print(safeJobName, adapter, PrintAttributes.Builder().build())
      }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
  }
}
