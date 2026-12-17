package com.example

import com.example.domain.ImsbcCatalog
import com.example.domain.ImsbcGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImsbcCatalogTest {

  @Test
  fun catalogContainsUniqueIdsAndAllGroups() {
    val all = ImsbcCatalog.allCargoes
    assertTrue("Catalog should have at least 25 cargoes", all.size >= 25)
    assertEquals(all.size, all.map { it.id }.distinct().size)
    assertTrue(all.any { it.group == ImsbcGroup.A })
    assertTrue(all.any { it.group == ImsbcGroup.B })
    assertTrue(all.any { it.group == ImsbcGroup.A_AND_B })
    assertTrue(all.any { it.group == ImsbcGroup.C })
  }

  @Test
  fun filterByAmendment0723_returnsUpdatedAndNewSchedules() {
    val updated = ImsbcCatalog.filterCargoes(query = "", onlyUpdated0723 = true)
    assertTrue(updated.isNotEmpty())
    val ids = updated.map { it.id }.toSet()
    assertTrue("dri_d" in ids)
    assertTrue("eaf_dust" in ids)
    assertTrue("fish_meal" in ids)
    assertTrue("crushed_granodiorite_fines" in ids)
  }

  @Test
  fun filterByGroup_returnsMatchingGroupOnly() {
    ImsbcGroup.entries.forEach { group ->
      val results = ImsbcCatalog.filterCargoes(query = "", groupFilter = group)
      assertTrue(results.isNotEmpty())
      assertTrue(results.all { it.group == group })
    }
  }

  @Test
  fun accentInsensitiveVietnameseAndUnNumberSearch_matchesExpectedCargoes() {
    val coalResults = ImsbcCatalog.filterCargoes("than da")
    assertTrue(coalResults.any { it.id == "coal" })

    val nickelResults = ImsbcCatalog.filterCargoes("quăng niken")
    assertTrue(nickelResults.any { it.id == "nickel_ore" })

    val fishMealResults = ImsbcCatalog.filterCargoes("bot ca")
    assertTrue(fishMealResults.any { it.id == "fish_meal" })

    val fesiResults = ImsbcCatalog.filterCargoes("UN 1408")
    assertEquals(listOf("ferrosilicon_un1408"), fesiResults.map { it.id })

    val anbfResults = ImsbcCatalog.filterCargoes("2071")
    assertTrue(anbfResults.any { it.id == "anbf_un2071" })
  }

  @Test
  fun groupAAndDualHazardCargoesRequireTml_groupCDoesNot() {
    val groupAAndAB = ImsbcCatalog.allCargoes.filter {
      it.group == ImsbcGroup.A || it.group == ImsbcGroup.A_AND_B
    }
    assertTrue(groupAAndAB.all { it.tmlRequired })

    val groupC = ImsbcCatalog.allCargoes.filter { it.group == ImsbcGroup.C }
    assertTrue(groupC.none { it.tmlRequired })
    assertFalse(ImsbcCatalog.allCargoes.first { it.id == "iron_ore" }.tmlRequired)
  }
}
