package com.example

import com.example.domain.LoadLineLocator
import com.example.domain.LoadLineMarkCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadLineLocatorTest {

  @Test
  fun searchPorts_handlesVietnameseAccentsAndAliases() {
    val camPha = LoadLineLocator.searchPorts("cẩm phả")
    assertTrue(camPha.any { it.id == "vn_cph" })

    val camPhaPlain = LoadLineLocator.searchPorts("cam pha")
    assertTrue(camPhaPlain.any { it.id == "vn_cph" })

    val hp = LoadLineLocator.searchPorts("hai phong")
    assertTrue(hp.any { it.id == "vn_hph" })

    val rtm = LoadLineLocator.searchPorts("europoort")
    assertTrue(rtm.any { it.id == "nl_rtm" })
  }

  @Test
  fun resolveByPort_respectsSeasonAndVesselLength() {
    val hpPort = LoadLineLocator.worldPorts.first { it.id == "vn_hph" }
    val febHp = LoadLineLocator.resolveByPort(hpPort, month = 2, day = 15, isShipOver100m = true)
    assertEquals("china_sea_seasonal_tropical", febHp.zone.id)
    assertEquals(LoadLineMarkCode.T, febHp.activeMark)

    val decHp = LoadLineLocator.resolveByPort(hpPort, month = 12, day = 14, isShipOver100m = true)
    assertEquals(LoadLineMarkCode.S, decHp.activeMark)

    val rtm = LoadLineLocator.worldPorts.first { it.id == "nl_rtm" }
    val rtmOver = LoadLineLocator.resolveByPort(rtm, month = 1, day = 15, isShipOver100m = true)
    assertEquals(LoadLineMarkCode.S, rtmOver.activeMark)
    val rtmUnder = LoadLineLocator.resolveByPort(rtm, month = 1, day = 15, isShipOver100m = false)
    assertEquals(LoadLineMarkCode.W, rtmUnder.activeMark)

    val melbourne = LoadLineLocator.worldPorts.first { it.id == "au_mel" }
    val melJul = LoadLineLocator.resolveByPort(melbourne, month = 7, day = 10, isShipOver100m = true)
    assertEquals("southern_winter_seasonal", melJul.zone.id)
    assertEquals(LoadLineMarkCode.W, melJul.activeMark)
  }

  @Test
  fun parseCoordinateComponentAndPair_handlesDecimalDdmAndDms() {
    val ddmLat = LoadLineLocator.parseCoordinateComponent("20°51.6'N", isLatitude = true)
    assertNotNull(ddmLat)
    assertEquals(20.86, ddmLat!!, 0.01)

    val southLon = LoadLineLocator.parseCoordinateComponent("74°02.4'W", isLatitude = false)
    assertNotNull(southLon)
    assertEquals(-74.04, southLon!!, 0.01)

    val pairDdm = LoadLineLocator.parseCoordinatePair("20°51.6'N 106°40.8'E")
    assertNotNull(pairDdm)
    assertEquals(20.86, pairDdm!!.first, 0.01)
    assertEquals(106.68, pairDdm.second, 0.01)

    val pairSigned = LoadLineLocator.parseCoordinatePair("-20.31, 118.58")
    assertNotNull(pairSigned)
    assertEquals(-20.31, pairSigned!!.first, 1e-4)
    assertEquals(118.58, pairSigned.second, 1e-4)

    assertNull(LoadLineLocator.parseCoordinateComponent("95.0", isLatitude = true))
    assertNull(LoadLineLocator.parseCoordinateComponent("185.0", isLatitude = false))
  }

  @Test
  fun resolveByCoordinates_classifiesMajorGlobalZonesAndProjectsOntoChart() {
    // South China Sea -> China Sea Seasonal Tropical
    val scs = LoadLineLocator.resolveByCoordinates(16.0, 112.0, month = 3, day = 10, isShipOver100m = true)
    assertEquals("china_sea_seasonal_tropical", scs.zone.id)
    assertEquals(LoadLineMarkCode.T, scs.activeMark)

    // Singapore -> Permanent Tropical
    val sin = LoadLineLocator.resolveByCoordinates(1.26, 103.82, month = 7, day = 20, isShipOver100m = true)
    assertEquals("permanent_tropical_global", sin.zone.id)
    assertEquals(LoadLineMarkCode.T, sin.activeMark)

    // Port Hedland -> South Indian Ocean East Seasonal Tropical (Tropical May-Nov, Summer Dec-Apr)
    val pheJul = LoadLineLocator.resolveByCoordinates(-20.31, 118.58, month = 7, day = 1, isShipOver100m = true)
    assertEquals("south_indian_east_seasonal_tropical", pheJul.zone.id)
    assertEquals(LoadLineMarkCode.T, pheJul.activeMark)

    // Santos, Brazil -> Permanent Summer Zone
    val santos = LoadLineLocator.resolveByCoordinates(-23.95, -46.30, month = 1, day = 15, isShipOver100m = true)
    assertEquals("permanent_summer_zone", santos.zone.id)
    assertEquals(LoadLineMarkCode.S, santos.activeMark)

    // North Sea -> Baltic/North Sea
    val northSea = LoadLineLocator.resolveByCoordinates(55.0, 4.0, month = 12, day = 15, isShipOver100m = false)
    assertEquals("baltic_north_sea", northSea.zone.id)
    assertEquals(LoadLineMarkCode.W, northSea.activeMark)

    // Chart normalized coordinates stay within [0, 1]
    val (x, y) = LoadLineLocator.latLonToChartNormalized(20.86, 106.68)
    assertTrue(x in 0.03f..0.97f)
    assertTrue(y in 0.07f..0.85f)
  }
}
