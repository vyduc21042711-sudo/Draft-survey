package com.example.ui.bunker

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Html
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.AppLanguage
import com.example.domain.BunkerVoyageSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object BunkerReportExporter {

  fun printOrExportPdf(
    context: Context,
    summary: BunkerVoyageSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ) {
    val html = buildHtmlReport(summary, language)
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
      override fun onPageFinished(view: WebView?, url: String?) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val baseTitle = summary.plan.title
          .replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
          .trim('_')
          .ifBlank { "Bunker_Consumption_Sheet" }
        val adapter = webView.createPrintDocumentAdapter(baseTitle)
        val attrs = PrintAttributes.Builder()
          .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
          .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
          .build()
        printManager.print(baseTitle, adapter, attrs)
      }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
  }

  fun buildHtmlReport(
    summary: BunkerVoyageSummary,
    language: AppLanguage = AppLanguage.VIETNAMESE
  ): String {
    val isEn = language == AppLanguage.ENGLISH
    val plan = summary.plan
    val titleHeader = esc(plan.title.ifBlank { "BUNKER & FW CONSUMPTION SHEET" })
    val startFmt = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.ENGLISH).format(Date(plan.startTimeMillis))

    fun fmtOpt(v: Double, dec: Int): String =
      if (abs(v) < 1e-6) "-" else "%.${dec}f".format(Locale.US, v)

    val rowsHtml = buildString {
      summary.rows.forEach { r ->
        val portName = esc(r.leg.portOrPoint)
        val seaCells = if (r.isOriginRow) {
          "<td colspan='13' class='origin-x'>X</td>"
        } else {
          val condStr = r.leg.loadCondition?.label ?: "-"
          """
          <td class='num'>${fmtOpt(r.nonEcaNm, 0)}</td>
          <td class='num'>${fmtOpt(r.ecaNm, 0)}</td>
          <td class='num col-blue'>${fmtOpt(r.totalDistNm, 0)}</td>
          <td class='c'>$condStr</td>
          <td class='num spd'>${fmtOpt(r.avgSpeedKn, 2)}</td>
          <td class='num col-blue'>${fmtOpt(r.steamDays, 2)}</td>
          <td class='num col-yel'>${fmtOpt(r.seaFoPerDay, 2)}</td>
          <td class='num col-org'>${fmtOpt(r.seaFoCons, 0)}</td>
          <td class='num col-org'>${fmtOpt(r.seaEcaDoCons, 2)}</td>
          <td class='num col-pink'>${fmtOpt(r.seaDoPerDay, 2)}</td>
          <td class='num col-pink'>${fmtOpt(r.seaDoCons, 2)}</td>
          <td class='num col-fw'>${fmtOpt(r.seaFwPerDay, 1)}</td>
          <td class='num col-fw'>${fmtOpt(r.seaFwCons, 1)}</td>
          """.trimIndent()
        }

        val showRob = r.isOriginRow || !r.isBlankRow
        val arrFoStr = if (showRob) "%.2f".format(Locale.US, r.arrivalRobFo) else "-"
        val arrDoStr = if (showRob) "%.2f".format(Locale.US, r.arrivalRobDo) else "-"
        val depFoStr = if (showRob) "%.2f".format(Locale.US, r.departureRobFo) else "-"
        val depDoStr = if (showRob) "%.2f".format(Locale.US, r.departureRobDo) else "-"
        val fwArrStr = if (showRob) "%.1f".format(Locale.US, r.fwArrival) else "-"
        val fwDepStr = if (showRob) "%.1f".format(Locale.US, r.fwDeparture) else "-"

        append("<tr>")
        append("<td class='c idx'>${r.index}</td>")
        append("<td class='port'>$portName</td>")
        append(seaCells)
        append("<td class='num hrs'>${fmtOpt(r.hoursInPort, 0)}</td>")
        append("<td class='num'>${fmtOpt(r.portFoPerDay, 2)}</td>")
        append("<td class='num col-redcell'>${fmtOpt(r.portFoCons, 2)}</td>")
        append("<td class='num'>${fmtOpt(r.portDoPerDay, 2)}</td>")
        append("<td class='num col-pink'>${fmtOpt(r.portDoCons, 2)}</td>")
        append("<td class='num col-fw'>${fmtOpt(r.portFwPerDay, 1)}</td>")
        append("<td class='num col-fw'>${fmtOpt(r.portFwCons, 1)}</td>")
        append("<td class='num col-rob-arr ${if (r.isOriginRow) "u" else ""}'>${arrFoStr}</td>")
        append("<td class='num col-rob-arr ${if (r.isOriginRow) "u" else ""}'>${arrDoStr}</td>")
        append("<td class='num col-rob-dep ${if (r.isOriginRow) "u" else ""}'>${depFoStr}</td>")
        append("<td class='num col-rob-dep ${if (r.isOriginRow) "u" else ""}'>${depDoStr}</td>")
        append("<td class='num'>${fmtOpt(r.supplyFo, 2)}</td>")
        append("<td class='num'>${fmtOpt(r.supplyDo, 2)}</td>")
        append("<td class='num'>${fmtOpt(r.supplyFw, 1)}</td>")
        append("<td class='num col-fw ${if (r.isOriginRow) "fw-y" else ""} ${if (showRob && r.fwArrival < -1e-6) "neg" else ""}'>$fwArrStr</td>")
        append("<td class='num col-fw ${if (showRob && r.fwDeparture < -1e-6) "neg" else ""}'>$fwDepStr</td>")
        append("</tr>")
      }
    }

    return """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="UTF-8" />
        <style>
          @page { size: A4 landscape; margin: 6mm; }
          body { font-family: Arial, Helvetica, sans-serif; color: #0f172a; font-size: 8px; margin: 0; }
          .top { display: flex; justify-content: space-between; margin-bottom: 5px; font-size: 10px; }
          table { width: 100%; border-collapse: collapse; table-layout: fixed; }
          th, td { border: 1px solid #334155; padding: 2.5px 1.5px; text-align: center; }
          .sea-h { background: #92d050; font-weight: 800; font-size: 9px; }
          .sea-red { color: #dc2626; }
          .port-h { background: #ffe699; font-weight: 800; font-size: 9px; }
          .rob-h { background: #ffff00; font-weight: 800; font-size: 10px; }
          .sup-h { background: #00b050; font-weight: 800; font-size: 9px; }
          .fw-h { background: #b4c6e7; font-weight: 800; font-size: 9px; }
          .sub-pink { background: #fce4d6; font-size: 7.5px; }
          .sub-blue { background: #ddebf7; font-size: 7.5px; }
          .sub-org { background: #f4b084; font-size: 7.5px; font-weight: 700; }
          .sub-sage { background: #d9ead3; font-size: 7.5px; font-weight: 700; }
          .sub-sup { background: #f8cbad; font-size: 7.5px; font-weight: 700; }
          .sub-fw { background: #d9e1f2; font-size: 7.5px; font-weight: 700; }
          td.idx { color: #1d4ed8; font-weight: 700; }
          td.port { text-align: left; color: #1d4ed8; font-weight: 700; padding-left: 3px; }
          td.num { text-align: right; font-family: monospace; font-weight: 700; padding-right: 2px; }
          td.spd { color: #1d4ed8; }
          td.hrs { color: #1d4ed8; font-weight: 800; }
          td.col-blue { background: #edf4fb; }
          td.col-yel { background: #fffde7; }
          td.col-org { background: #f4b084; }
          td.col-pink { background: #fce4d6; }
          td.col-redcell { background: #f4cccc; }
          td.col-rob-arr { background: #d9ead3; color: #dc2626; font-weight: 800; }
          td.col-rob-dep { background: #e2efda; color: #0f172a; font-weight: 800; }
          td.col-fw { background: #d9e1f2; }
          td.fw-y { background: #ffff00; }
          td.neg { color: #dc2626; }
          td.u { text-decoration: underline; }
          td.origin-x { background: #f1f5f9; color: #64748b; letter-spacing: 8px; font-weight: 700; }
          tr.total td { background: #f8fafc; font-weight: 800; border-top: 2px solid #0f172a; }
        </style>
      </head>
      <body>
        <div class="top">
          <div>
            <strong>$titleHeader</strong> (${esc(plan.foGrade)} / ${esc(plan.doGrade)} / FW)
            <div style="font-size:8px;color:#334155;margin-top:2px;">
              Ballast: ${"%.2f".format(Locale.US, plan.ballastSpeedKn)} kn • FO ${"%.2f".format(Locale.US, plan.ballastSeaFoPerDay)}/d • DO ${"%.2f".format(Locale.US, plan.ballastSeaDoPerDay)}/d
              &nbsp;|&nbsp;
              Laden: ${"%.2f".format(Locale.US, plan.ladenSpeedKn)} kn • FO ${"%.2f".format(Locale.US, plan.ladenSeaFoPerDay)}/d • DO ${"%.2f".format(Locale.US, plan.ladenSeaDoPerDay)}/d
              &nbsp;|&nbsp;
              Port: FO ${"%.2f".format(Locale.US, plan.portFoPerDay)}/d • DO ${"%.2f".format(Locale.US, plan.portDoPerDay)}/d
            </div>
          </div>
          <div>${if (isEn) "Start" else "Khởi hành"}: <strong>$startFmt</strong></div>
        </div>
        <table>
          <thead>
            <tr>
              <th rowspan="3" style="width:18px;">No.</th>
              <th rowspan="3" style="width:60px;">PORTS<br/>OF CALL</th>
              <th colspan="13" class="sea-h">SEA PASSAGE <span class="sea-red">CONSUMPTIONS</span></th>
              <th colspan="7" class="port-h">PORT CONSUMPTIONS</th>
              <th colspan="4" class="rob-h">R.O.B.</th>
              <th colspan="3" class="sup-h">SUPPLY<br/>(REQUIRED)</th>
              <th colspan="2" class="fw-h">FW ROB</th>
            </tr>
            <tr>
              <th colspan="3">DISTANCES</th>
              <th rowspan="2" class="sub-blue">Cond.</th>
              <th rowspan="2" class="sub-blue">Ave.<br/>Spd.</th>
              <th rowspan="2" class="sub-blue">Steam<br/>Days</th>
              <th rowspan="2" class="sub-yel">PER DAY</th>
              <th rowspan="2" class="sub-org">F.O.</th>
              <th rowspan="2" class="sub-org">D.O</th>
              <th colspan="2" class="sub-pink">DO</th>
              <th colspan="2" class="sub-fw">FW</th>
              <th rowspan="2">Hours<br/>in Port</th>
              <th colspan="2">FO</th>
              <th colspan="2">DO</th>
              <th colspan="2" class="sub-fw">FW</th>
              <th colspan="2" class="sub-sage">ARRIVAL</th>
              <th colspan="2" class="sub-sage">DEPARTURE</th>
              <th rowspan="2" class="sub-sup">FO</th>
              <th rowspan="2" class="sub-sup">DO</th>
              <th rowspan="2" class="sub-sup">FW</th>
              <th rowspan="2" class="fw-h">ARR</th>
              <th rowspan="2" class="fw-h">DEP</th>
            </tr>
            <tr>
              <th class="sub-pink">Non-ECA</th>
              <th class="sub-pink">ECA</th>
              <th class="sub-blue">TOTAL</th>
              <th class="sub-pink">/d</th>
              <th class="sub-pink">Tot</th>
              <th class="sub-fw">/d</th>
              <th class="sub-fw">Tot</th>
              <th>/d</th>
              <th class="sub-pink">Tot</th>
              <th>/d</th>
              <th class="sub-pink">Tot</th>
              <th class="sub-fw">/d</th>
              <th class="sub-fw">Tot</th>
              <th class="sub-sage">FO</th>
              <th class="sub-sage">DO</th>
              <th class="sub-sage">FO</th>
              <th class="sub-sage">DO</th>
            </tr>
          </thead>
          <tbody>
            $rowsHtml
            <tr class="total">
              <td colspan="2" class="spd">TOTAL</td>
              <td class="num">${"%.0f".format(Locale.US, summary.totalNonEcaNm)}</td>
              <td class="num">${"%.0f".format(Locale.US, summary.totalEcaNm)}</td>
              <td class="num col-blue">${"%.0f".format(Locale.US, summary.totalDistanceNm)}</td>
              <td class="c"></td>
              <td class="num spd">${"%.2f".format(Locale.US, summary.avgSpeedKn)}</td>
              <td class="num">${"%.2f".format(Locale.US, summary.totalSteamDays)}</td>
              <td class="num spd">${"%.2f".format(Locale.US, summary.avgSeaFoPerDay)}</td>
              <td class="num col-org">${"%.0f".format(Locale.US, summary.totalSeaConsFo)}</td>
              <td class="num col-org">${"%.2f".format(Locale.US, summary.totalSeaEcaDo)}</td>
              <td class="num">${"%.2f".format(Locale.US, summary.avgSeaDoPerDay)}</td>
              <td class="num">${"%.2f".format(Locale.US, summary.totalSeaConsDo)}</td>
              <td class="num col-fw">${"%.1f".format(Locale.US, summary.avgSeaFwPerDay)}</td>
              <td class="num col-fw">${"%.1f".format(Locale.US, summary.totalSeaConsFw)}</td>
              <td class="num">${"%.0f".format(Locale.US, summary.totalPortHours)}</td>
              <td class="num">${"%.2f".format(Locale.US, summary.avgPortFoPerDay)}</td>
              <td class="num col-redcell">${"%.2f".format(Locale.US, summary.totalPortConsFo)}</td>
              <td class="num">${"%.2f".format(Locale.US, summary.avgPortDoPerDay)}</td>
              <td class="num">${"%.2f".format(Locale.US, summary.totalPortConsDo)}</td>
              <td class="num col-fw">${"%.1f".format(Locale.US, summary.avgPortFwPerDay)}</td>
              <td class="num col-fw">${"%.1f".format(Locale.US, summary.totalPortConsFw)}</td>
              <td colspan="4" class="num">TOTAL</td>
              <td class="num">${"%.0f".format(Locale.US, summary.totalRecvFo)}</td>
              <td class="num">${"%.0f".format(Locale.US, summary.totalRecvDo)}</td>
              <td class="num">${"%.0f".format(Locale.US, summary.totalRecvFw)}</td>
              <td colspan="2" class="num col-fw">FW: ${"%.1f".format(Locale.US, summary.finalFwMt)}</td>
            </tr>
          </tbody>
        </table>
      </body>
      </html>
    """.trimIndent()
  }

  private fun esc(input: String): String = Html.escapeHtml(input)
}
