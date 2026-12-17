package com.example.domain

import com.example.model.BunkerLeg
import com.example.model.BunkerLoadCondition
import com.example.model.BunkerVoyagePlan
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToLong

data class BunkerLegComputed(
  val index: Int,
  val isOriginRow: Boolean,
  val isBlankRow: Boolean,
  val leg: BunkerLeg,
  val nonEcaNm: Double,
  val ecaNm: Double,
  val totalDistNm: Double,
  val avgSpeedKn: Double,
  val steamDays: Double,
  val seaFoPerDay: Double,
  val seaFoCons: Double,
  val seaEcaDoCons: Double,
  val seaDoPerDay: Double,
  val seaDoCons: Double,
  val seaFwPerDay: Double,
  val seaFwCons: Double,
  val hoursInPort: Double,
  val portFoPerDay: Double,
  val portFoCons: Double,
  val portDoPerDay: Double,
  val portDoCons: Double,
  val portFwPerDay: Double,
  val portFwCons: Double,
  val supplyFo: Double,
  val supplyDo: Double,
  val supplyFw: Double,
  val arrivalRobFo: Double,
  val arrivalRobDo: Double,
  val departureRobFo: Double,
  val departureRobDo: Double,
  val fwArrival: Double,
  val fwDeparture: Double,
  val etaArrivalMillis: Long,
  val etaDepartureMillis: Long,
)

data class BunkerVoyageSummary(
  val plan: BunkerVoyagePlan,
  val rows: List<BunkerLegComputed>,
  val totalNonEcaNm: Double,
  val totalEcaNm: Double,
  val totalDistanceNm: Double,
  val avgSpeedKn: Double,
  val totalSteamDays: Double,
  val avgSeaFoPerDay: Double,
  val totalSeaConsFo: Double,
  val totalSeaEcaDo: Double,
  val avgSeaDoPerDay: Double,
  val totalSeaConsDo: Double,
  val avgSeaFwPerDay: Double,
  val totalSeaConsFw: Double,
  val totalPortHours: Double,
  val totalStayDays: Double,
  val avgPortFoPerDay: Double,
  val totalPortConsFo: Double,
  val avgPortDoPerDay: Double,
  val totalPortConsDo: Double,
  val avgPortFwPerDay: Double,
  val totalPortConsFw: Double,
  val totalRecvFo: Double,
  val totalRecvDo: Double,
  val totalRecvFw: Double,
  val finalRobFo: Double,
  val finalRobDo: Double,
  val finalFwMt: Double,
  val minRobFo: Double,
  val minRobDo: Double,
  val minFwMt: Double,
  val finalArrivalMillis: Long,
  // Convenience totals
  val totalConsFo: Double,
  val totalConsDo: Double,
  val totalConsFw: Double,
  val totalDays: Double,
)

object BunkerCalculator {
  private const val MILLIS_PER_DAY = 86_400_000.0

  fun calculate(plan: BunkerVoyagePlan): BunkerVoyageSummary {
    val defSeaFo = plan.seaFoPerDay.coerceAtLeast(0.0)
    val defPortFo = plan.portFoPerDay.coerceAtLeast(0.0)
    val defSeaDo = plan.seaDoPerDay.coerceAtLeast(0.0)
    val defPortDo = plan.portDoPerDay.coerceAtLeast(0.0)
    val defSeaFw = plan.seaFwPerDay.coerceAtLeast(0.0)
    val defPortFw = plan.portFwPerDay.coerceAtLeast(0.0)

    var prevDepFo = plan.startRobFoMt
    var prevDepDo = plan.startRobDoMt
    var prevFwDep = plan.startFwMt
    var cumulativeDays = 0.0

    var totalNonEca = 0.0
    var totalEca = 0.0
    var totalDist = 0.0
    var totalSteamDays = 0.0
    var totalSeaFo = 0.0
    var totalSeaEcaDo = 0.0
    var totalSeaDo = 0.0
    var totalSeaFw = 0.0
    var totalPortHours = 0.0
    var totalPortFo = 0.0
    var totalPortDo = 0.0
    var totalPortFw = 0.0
    var totalSupplyFo = 0.0
    var totalSupplyDo = 0.0
    var totalSupplyFw = 0.0

    val activeSpeeds = mutableListOf<Double>()
    val activeSeaFoRates = mutableListOf<Double>()
    val activeSeaDoRates = mutableListOf<Double>()
    val activeSeaFwRates = mutableListOf<Double>()
    val activePortFoRates = mutableListOf<Double>()
    val activePortDoRates = mutableListOf<Double>()
    val activePortFwRates = mutableListOf<Double>()

    var minRobFo = plan.startRobFoMt
    var minRobDo = plan.startRobDoMt
    var minFwMt = plan.startFwMt

    val computedRows = plan.legs.mapIndexed { idx, leg ->
      val isOrigin = idx == 0

      val nonEca = if (isOrigin) 0.0 else (if (leg.nonEcaNm > 0.0 || leg.ecaNm > 0.0) leg.nonEcaNm else leg.distanceNm).coerceAtLeast(0.0)
      val eca = if (isOrigin) 0.0 else leg.ecaNm.coerceAtLeast(0.0)
      val totalLegDist = nonEca + eca
      val conditionSpeed = when (leg.loadCondition) {
        BunkerLoadCondition.BALLAST -> plan.ballastSpeedKn
        BunkerLoadCondition.LADEN -> plan.ladenSpeedKn
        null -> 0.0
      }
      val rawSpd = when {
        leg.avgSpeedKn > 0.0 -> leg.avgSpeedKn
        leg.speedKn > 0.0 -> leg.speedKn
        else -> conditionSpeed
      }
      val spd = if (isOrigin) 0.0 else rawSpd.coerceAtLeast(0.0)

      val rawSteamDays = if (!isOrigin && spd > 1e-6 && totalLegDist > 0.0) {
        totalLegDist / (spd * 24.0)
      } else {
        0.0
      }
      val steamDays = round2(rawSteamDays)
      val effectiveSteamDays = if (steamDays > 0.0) steamDays else rawSteamDays

      val conditionSeaFo = when (leg.loadCondition) {
        BunkerLoadCondition.BALLAST -> plan.ballastSeaFoPerDay
        BunkerLoadCondition.LADEN -> plan.ladenSeaFoPerDay
        null -> defSeaFo
      }
      val conditionSeaDo = when (leg.loadCondition) {
        BunkerLoadCondition.BALLAST -> plan.ballastSeaDoPerDay
        BunkerLoadCondition.LADEN -> plan.ladenSeaDoPerDay
        null -> defSeaDo
      }
      val legSeaFoRate = (leg.seaFoPerDay ?: leg.customFoPerDay ?: conditionSeaFo).coerceAtLeast(0.0)
      val legSeaDoRate = (leg.seaDoPerDay ?: leg.customDoPerDay ?: conditionSeaDo).coerceAtLeast(0.0)
      val legSeaFwRate = (leg.seaFwPerDay ?: defSeaFw).coerceAtLeast(0.0)

      // Outside ECA burns FO; inside ECA main engine strictly switches FO -> D.O; auxiliary DO & sea FW burn across whole passage
      val nonEcaRatio = if (totalLegDist > 1e-6) nonEca / totalLegDist else 1.0
      val ecaRatio = if (totalLegDist > 1e-6) eca / totalLegDist else 0.0

      val seaFoCons = if (!isOrigin && effectiveSteamDays > 0.0 && nonEca > 0.0) {
        round2(effectiveSteamDays * nonEcaRatio * legSeaFoRate)
      } else 0.0
      val seaEcaDoCons = if (!isOrigin && effectiveSteamDays > 0.0 && eca > 0.0) {
        round2(effectiveSteamDays * ecaRatio * legSeaFoRate)
      } else 0.0
      val seaDoCons = if (!isOrigin && effectiveSteamDays > 0.0) {
        round2(effectiveSteamDays * legSeaDoRate)
      } else 0.0
      val seaFwCons = if (!isOrigin && effectiveSteamDays > 0.0) {
        round2(effectiveSteamDays * legSeaFwRate)
      } else 0.0

      val hrs = (if (leg.hoursInPort > 0.0) leg.hoursInPort else leg.stayDays * 24.0).coerceAtLeast(0.0)
      val portDays = hrs / 24.0
      val legPortFoRate = (leg.portFoPerDay ?: defPortFo).coerceAtLeast(0.0)
      val legPortDoRate = (leg.portDoPerDay ?: defPortDo).coerceAtLeast(0.0)
      val legPortFwRate = (leg.portFwPerDay ?: defPortFw).coerceAtLeast(0.0)
      val portFoCons = if (hrs > 0.0) round2(portDays * legPortFoRate) else 0.0
      val portDoCons = if (hrs > 0.0) round2(portDays * legPortDoRate) else 0.0
      val portFwCons = if (hrs > 0.0) round2(portDays * legPortFwRate) else 0.0

      val supplyFo = (if (leg.supplyFoMt > 0.0) leg.supplyFoMt else leg.recvFoMt).coerceAtLeast(0.0)
      val supplyDo = (if (leg.supplyDoMt > 0.0) leg.supplyDoMt else leg.recvDoMt).coerceAtLeast(0.0)
      val supplyFw = leg.supplyFwMt.coerceAtLeast(0.0)

      val hasMovement = !isOrigin && (
        totalLegDist > 0.0 ||
          hrs > 0.0 ||
          supplyFo > 0.0 ||
          supplyDo > 0.0 ||
          supplyFw > 0.0 ||
          leg.portOrPoint.isNotBlank()
        )
      val isBlank = !isOrigin &&
        totalLegDist <= 1e-6 &&
        hrs <= 1e-6 &&
        supplyFo <= 1e-6 &&
        supplyDo <= 1e-6 &&
        supplyFw <= 1e-6 &&
        leg.portOrPoint.isBlank()

      val arrRobFo = if (isOrigin) {
        round2(plan.startRobFoMt)
      } else if (isBlank) {
        round2(prevDepFo)
      } else {
        round2(prevDepFo - seaFoCons)
      }

      val arrRobDo = if (isOrigin) {
        round2(plan.startRobDoMt)
      } else if (isBlank) {
        round2(prevDepDo)
      } else {
        round2(prevDepDo - seaEcaDoCons - seaDoCons)
      }

      val depRobFo = if (isBlank) arrRobFo else round2(arrRobFo - portFoCons + supplyFo)
      val depRobDo = if (isBlank) arrRobDo else round2(arrRobDo - portDoCons + supplyDo)

      val fwArr = leg.fwArrMt ?: if (isOrigin) {
        round2(plan.startFwMt)
      } else if (isBlank) {
        round2(prevFwDep)
      } else {
        round2(prevFwDep - seaFwCons)
      }

      val fwDep = leg.fwDepMt ?: if (isBlank) {
        round2(fwArr)
      } else {
        round2(fwArr - portFwCons + supplyFw)
      }

      if (!isOrigin) {
        cumulativeDays += steamDays
      }
      val etaArr = plan.startTimeMillis + (cumulativeDays * MILLIS_PER_DAY).roundToLong()
      cumulativeDays += portDays
      val etaDep = plan.startTimeMillis + (cumulativeDays * MILLIS_PER_DAY).roundToLong()

      if (!isBlank) {
        prevDepFo = depRobFo
        prevDepDo = depRobDo
        prevFwDep = fwDep
        if (arrRobFo < minRobFo) minRobFo = arrRobFo
        if (depRobFo < minRobFo) minRobFo = depRobFo
        if (arrRobDo < minRobDo) minRobDo = arrRobDo
        if (depRobDo < minRobDo) minRobDo = depRobDo
        if (fwArr < minFwMt) minFwMt = fwArr
        if (fwDep < minFwMt) minFwMt = fwDep
      }

      totalNonEca += nonEca
      totalEca += eca
      totalDist += totalLegDist
      totalSteamDays += steamDays
      totalSeaFo += seaFoCons
      totalSeaEcaDo += seaEcaDoCons
      totalSeaDo += seaDoCons
      totalSeaFw += seaFwCons
      totalPortHours += hrs
      totalPortFo += portFoCons
      totalPortDo += portDoCons
      totalPortFw += portFwCons
      totalSupplyFo += supplyFo
      totalSupplyDo += supplyDo
      totalSupplyFw += supplyFw

      if (!isOrigin && !isBlank && spd > 0.0) activeSpeeds += spd
      if (!isOrigin && hasMovement && legSeaFoRate > 0.0) activeSeaFoRates += legSeaFoRate
      if (!isOrigin && hasMovement && legSeaDoRate > 0.0) activeSeaDoRates += legSeaDoRate
      if (!isOrigin && hasMovement && legSeaFwRate > 0.0) activeSeaFwRates += legSeaFwRate
      if ((isOrigin || hasMovement) && hrs > 0.0 && legPortFoRate > 0.0) activePortFoRates += legPortFoRate
      if ((isOrigin || hasMovement) && hrs > 0.0 && legPortDoRate > 0.0) activePortDoRates += legPortDoRate
      if ((isOrigin || hasMovement) && hrs > 0.0 && legPortFwRate > 0.0) activePortFwRates += legPortFwRate

      BunkerLegComputed(
        index = idx + 1,
        isOriginRow = isOrigin,
        isBlankRow = isBlank,
        leg = leg,
        nonEcaNm = nonEca,
        ecaNm = eca,
        totalDistNm = totalLegDist,
        avgSpeedKn = spd,
        steamDays = steamDays,
        seaFoPerDay = legSeaFoRate,
        seaFoCons = seaFoCons,
        seaEcaDoCons = seaEcaDoCons,
        seaDoPerDay = legSeaDoRate,
        seaDoCons = seaDoCons,
        seaFwPerDay = legSeaFwRate,
        seaFwCons = seaFwCons,
        hoursInPort = hrs,
        portFoPerDay = legPortFoRate,
        portFoCons = portFoCons,
        portDoPerDay = legPortDoRate,
        portDoCons = portDoCons,
        portFwPerDay = legPortFwRate,
        portFwCons = portFwCons,
        supplyFo = supplyFo,
        supplyDo = supplyDo,
        supplyFw = supplyFw,
        arrivalRobFo = arrRobFo,
        arrivalRobDo = arrRobDo,
        departureRobFo = depRobFo,
        departureRobDo = depRobDo,
        fwArrival = fwArr,
        fwDeparture = fwDep,
        etaArrivalMillis = etaArr,
        etaDepartureMillis = etaDep
      )
    }

    val lastActive = computedRows.lastOrNull { !it.isBlankRow } ?: computedRows.lastOrNull()
    val avgSpd = if (activeSpeeds.isNotEmpty()) activeSpeeds.average() else 0.0
    val avgSeaFo = if (activeSeaFoRates.isNotEmpty()) activeSeaFoRates.average() else defSeaFo
    val avgSeaDo = if (activeSeaDoRates.isNotEmpty()) activeSeaDoRates.average() else defSeaDo
    val avgSeaFw = if (activeSeaFwRates.isNotEmpty()) activeSeaFwRates.average() else defSeaFw
    val avgPortFo = if (activePortFoRates.isNotEmpty()) activePortFoRates.average() else defPortFo
    val avgPortDo = if (activePortDoRates.isNotEmpty()) activePortDoRates.average() else defPortDo
    val avgPortFw = if (activePortFwRates.isNotEmpty()) activePortFwRates.average() else defPortFw

    return BunkerVoyageSummary(
      plan = plan,
      rows = computedRows,
      totalNonEcaNm = round2(totalNonEca),
      totalEcaNm = round2(totalEca),
      totalDistanceNm = round2(totalDist),
      avgSpeedKn = round2(avgSpd),
      totalSteamDays = round2(totalSteamDays),
      avgSeaFoPerDay = round2(avgSeaFo),
      totalSeaConsFo = round2(totalSeaFo),
      totalSeaEcaDo = round2(totalSeaEcaDo),
      avgSeaDoPerDay = round2(avgSeaDo),
      totalSeaConsDo = round2(totalSeaDo),
      avgSeaFwPerDay = round2(avgSeaFw),
      totalSeaConsFw = round2(totalSeaFw),
      totalPortHours = round2(totalPortHours),
      totalStayDays = round2(totalPortHours / 24.0),
      avgPortFoPerDay = round2(avgPortFo),
      totalPortConsFo = round2(totalPortFo),
      avgPortDoPerDay = round2(avgPortDo),
      totalPortConsDo = round2(totalPortDo),
      avgPortFwPerDay = round2(avgPortFw),
      totalPortConsFw = round2(totalPortFw),
      totalRecvFo = round2(totalSupplyFo),
      totalRecvDo = round2(totalSupplyDo),
      totalRecvFw = round2(totalSupplyFw),
      finalRobFo = lastActive?.departureRobFo ?: plan.startRobFoMt,
      finalRobDo = lastActive?.departureRobDo ?: plan.startRobDoMt,
      finalFwMt = lastActive?.fwDeparture ?: plan.startFwMt,
      minRobFo = minRobFo,
      minRobDo = minRobDo,
      minFwMt = minFwMt,
      finalArrivalMillis = lastActive?.etaDepartureMillis ?: plan.startTimeMillis,
      totalConsFo = round2(totalSeaFo + totalPortFo),
      totalConsDo = round2(totalSeaEcaDo + totalSeaDo + totalPortDo),
      totalConsFw = round2(totalSeaFw + totalPortFw),
      totalDays = round2(totalSteamDays + totalPortHours / 24.0)
    )
  }

  private fun round2(value: Double): Double =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
}
