package com.example

import com.example.domain.BunkerCalculator
import com.example.model.BunkerLeg
import com.example.model.BunkerVoyagePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BunkerCalculatorTest {

  @Test
  fun testSampleExcelVoyage_matchesExcelSheetAndFwSeaPortConsumption() {
    val plan = BunkerVoyagePlan.sampleExcelVoyage()
    val summary = BunkerCalculator.calculate(plan)

    // Row 1 (NOON): Origin with 64h in port, start ARRIVAL ROB 396.00 / 28.00 / FW 290.0
    val r1 = summary.rows[0]
    assertTrue(r1.isOriginRow)
    assertEquals(12.00, r1.portFoCons, 1e-6)
    assertEquals(0.53, r1.portDoCons, 1e-6)
    assertEquals(0.0, r1.portFwCons, 1e-6)
    assertEquals(396.00, r1.arrivalRobFo, 1e-6)
    assertEquals(28.00, r1.arrivalRobDo, 1e-6)
    assertEquals(384.00, r1.departureRobFo, 1e-6)
    assertEquals(27.47, r1.departureRobDo, 1e-6)
    assertEquals(290.0, r1.fwDeparture, 1e-6)

    // Row 2 (indo): 233 NM @ 12.0 kn -> 0.81d, Sea FW = 0.81*4 = 3.24 -> FW Arr 286.76; Port 64h @ 6/d -> 16.00 -> FW Dep 270.76
    val r2 = summary.rows[1]
    assertEquals(233.0, r2.totalDistNm, 1e-6)
    assertEquals(0.81, r2.steamDays, 1e-6)
    assertEquals(12.15, r2.seaFoCons, 1e-6)
    assertEquals(0.16, r2.seaDoCons, 1e-6)
    assertEquals(3.24, r2.seaFwCons, 1e-6)
    assertEquals(16.00, r2.portFwCons, 1e-6)
    assertEquals(286.76, r2.fwArrival, 1e-6)
    assertEquals(270.76, r2.fwDeparture, 1e-6)
    assertEquals(371.85, r2.arrivalRobFo, 1e-6)
    assertEquals(27.31, r2.arrivalRobDo, 1e-6)
    assertEquals(359.85, r2.departureRobFo, 1e-6)

    // Row 3 (limit 10): 645 NM @ 11.5 kn -> 2.34d, Sea FW = 2.34*4 = 9.36 -> FW Arr & Dep = 261.40
    val r3 = summary.rows[2]
    assertEquals(2.34, r3.steamDays, 1e-6)
    assertEquals(35.10, r3.seaFoCons, 1e-6)
    assertEquals(9.36, r3.seaFwCons, 1e-6)
    assertEquals(0.0, r3.portFwCons, 1e-6)
    assertEquals(261.40, r3.fwArrival, 1e-6)
    assertEquals(261.40, r3.fwDeparture, 1e-6)
    assertEquals(324.75, r3.arrivalRobFo, 1e-6)
    assertEquals(324.75, r3.departureRobFo, 1e-6)

    // Row 4 (fangcheng): 731 NM @ 11.5 kn -> 2.65d, Sea FW = 10.60, Port 96h @ 6/d -> 24.00
    val r4 = summary.rows[3]
    assertEquals(2.65, r4.steamDays, 1e-6)
    assertEquals(39.75, r4.seaFoCons, 1e-6)
    assertEquals(10.60, r4.seaFwCons, 1e-6)
    assertEquals(24.00, r4.portFwCons, 1e-6)
    assertEquals(250.80, r4.fwArrival, 1e-6)
    assertEquals(226.80, r4.fwDeparture, 1e-6)
    assertEquals(285.00, r4.arrivalRobFo, 1e-6)
    assertEquals(14.00, r4.portFoCons, 1e-6)
    assertEquals(0.80, r4.portDoCons, 1e-6)
    assertEquals(271.00, r4.departureRobFo, 1e-6)

    // Totals matching spreadsheet bottom bar
    assertEquals(1609.0, summary.totalDistanceNm, 1e-6)
    assertEquals(11.67, summary.avgSpeedKn, 1e-6)
    assertEquals(5.80, summary.totalSteamDays, 1e-6)
    assertEquals(87.00, summary.totalSeaConsFo, 1e-6)
    assertEquals(1.16, summary.totalSeaConsDo, 1e-6)
    assertEquals(23.20, summary.totalSeaConsFw, 1e-6)
    assertEquals(224.0, summary.totalPortHours, 1e-6)
    assertEquals(40.00, summary.totalPortConsFw, 1e-6)
    assertEquals(63.20, summary.totalConsFw, 1e-6)
    assertEquals(271.00, summary.finalRobFo, 1e-6)
    assertEquals(226.80, summary.finalFwMt, 1e-6)
  }

  @Test
  fun testEcaSwitchFwSupplyAndShortageAlerts() {
    val plan = BunkerVoyagePlan(
      seaFoPerDay = 24.0,
      seaDoPerDay = 1.0,
      seaFwPerDay = 5.0,
      portFoPerDay = 4.0,
      portDoPerDay = 1.0,
      portFwPerDay = 8.0,
      startRobFoMt = 100.0,
      startRobDoMt = 50.0,
      startFwMt = 30.0,
      legs = listOf(
        BunkerLeg(portOrPoint = "Origin", hoursInPort = 0.0, portFwPerDay = 0.0),
        // 50% Non-ECA (240 NM) + 50% ECA (240 NM) = 480 NM @ 10 kn = 2.0 days
        // Sea FW = 2 * 5.0 = 10.0 -> FW ARR = 20.0
        // Port 24h = 1.0d -> Port FW = 8.0, Supply FW +15.0 -> FW DEP = 27.0
        BunkerLeg(
          portOrPoint = "Port A",
          nonEcaNm = 240.0,
          ecaNm = 240.0,
          avgSpeedKn = 10.0,
          hoursInPort = 24.0,
          supplyDoMt = 10.0,
          supplyFwMt = 15.0
        ),
        // Huge leg forcing negative FO & FW ROB
        BunkerLeg(
          portOrPoint = "Port B",
          nonEcaNm = 2400.0,
          avgSpeedKn = 10.0
        )
      )
    )

    val summary = BunkerCalculator.calculate(plan)
    val portA = summary.rows[1]
    assertEquals(480.0, portA.totalDistNm, 1e-6)
    assertEquals(2.0, portA.steamDays, 1e-6)
    assertEquals(24.0, portA.seaFoCons, 1e-6)
    assertEquals(24.0, portA.seaEcaDoCons, 1e-6)
    assertEquals(2.0, portA.seaDoCons, 1e-6)
    assertEquals(10.0, portA.seaFwCons, 1e-6)
    assertEquals(8.0, portA.portFwCons, 1e-6)
    assertEquals(76.0, portA.arrivalRobFo, 1e-6)
    assertEquals(24.0, portA.arrivalRobDo, 1e-6)
    assertEquals(20.0, portA.fwArrival, 1e-6)
    assertEquals(72.0, portA.departureRobFo, 1e-6)
    assertEquals(33.0, portA.departureRobDo, 1e-6)
    assertEquals(27.0, portA.fwDeparture, 1e-6)

    // Leg B: 10 days -> Sea FW = 50 -> FW = 27 - 50 = -23 (shortage!)
    assertEquals(-23.0, summary.finalFwMt, 1e-6)
    assertTrue(summary.minRobFo < 0.0)
    assertTrue(summary.minFwMt < 0.0)
    assertTrue(summary.finalRobFo < 0.0)
  }

  @Test
  fun testSingleRowOriginOnly_calculatesPortStayAndRobSafely() {
    val plan = BunkerVoyagePlan(
      startRobFoMt = 120.0,
      startRobDoMt = 30.0,
      startFwMt = 100.0,
      legs = listOf(
        BunkerLeg(
          portOrPoint = "NOON",
          hoursInPort = 48.0,
          portFoPerDay = 3.0,
          portDoPerDay = 0.5,
          portFwPerDay = 4.0,
          supplyFoMt = 20.0,
          supplyFwMt = 10.0
        )
      )
    )

    val summary = BunkerCalculator.calculate(plan)
    assertEquals(1, summary.rows.size)
    val row = summary.rows[0]
    assertTrue(row.isOriginRow)
    assertEquals(6.0, row.portFoCons, 1e-6)
    assertEquals(1.0, row.portDoCons, 1e-6)
    assertEquals(8.0, row.portFwCons, 1e-6)
    assertEquals(134.0, summary.finalRobFo, 1e-6) // 120 - 6 + 20
    assertEquals(29.0, summary.finalRobDo, 1e-6)  // 30 - 1
    assertEquals(102.0, summary.finalFwMt, 1e-6)  // 100 - 8 + 10
  }

  @Test
  fun testBallastAndLadenCondition_resolvesDefaultSpeedsAndFoDoRates() {
    val plan = BunkerVoyagePlan(
      ballastSpeedKn = 13.0,
      ballastSeaFoPerDay = 13.5,
      ballastSeaDoPerDay = 0.15,
      ladenSpeedKn = 11.0,
      ladenSeaFoPerDay = 17.5,
      ladenSeaDoPerDay = 0.30,
      startRobFoMt = 200.0,
      startRobDoMt = 40.0,
      legs = listOf(
        BunkerLeg(portOrPoint = "Origin"),
        BunkerLeg(
          portOrPoint = "Load Port",
          nonEcaNm = 312.0,
          loadCondition = com.example.model.BunkerLoadCondition.BALLAST
        ),
        BunkerLeg(
          portOrPoint = "Disch Port",
          nonEcaNm = 264.0,
          loadCondition = com.example.model.BunkerLoadCondition.LADEN
        )
      )
    )

    val summary = BunkerCalculator.calculate(plan)
    assertEquals(13.0, summary.rows[1].avgSpeedKn, 1e-6)
    assertEquals(1.0, summary.rows[1].steamDays, 1e-6) // 312 / (13 * 24)
    assertEquals(13.5, summary.rows[1].seaFoPerDay, 1e-6)
    assertEquals(13.5, summary.rows[1].seaFoCons, 1e-6)
    assertEquals(0.15, summary.rows[1].seaDoPerDay, 1e-6)
    assertEquals(0.15, summary.rows[1].seaDoCons, 1e-6)

    assertEquals(11.0, summary.rows[2].avgSpeedKn, 1e-6)
    assertEquals(1.0, summary.rows[2].steamDays, 1e-6) // 264 / (11 * 24)
    assertEquals(17.5, summary.rows[2].seaFoPerDay, 1e-6)
    assertEquals(17.5, summary.rows[2].seaFoCons, 1e-6)
    assertEquals(0.30, summary.rows[2].seaDoPerDay, 1e-6)
    assertEquals(0.30, summary.rows[2].seaDoCons, 1e-6)

    assertEquals(12.0, summary.avgSpeedKn, 1e-6)
    assertEquals(31.0, summary.totalSeaConsFo, 1e-6)
    assertEquals(0.45, summary.totalSeaConsDo, 1e-6)
    assertEquals(169.0, summary.finalRobFo, 1e-6)
    assertEquals(39.55, summary.finalRobDo, 1e-6)
  }
}
