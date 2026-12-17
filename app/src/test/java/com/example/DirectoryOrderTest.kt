package com.example

import com.example.ui.directory.DirectoryModule
import org.junit.Assert.assertEquals
import org.junit.Test

class DirectoryOrderTest {

  @Test
  fun testResolveOrder_preservesCustomOrderAndAppendsNewModules() {
    val saved = listOf(
      DirectoryModule.BUNKER_CALCULATE.name,
      DirectoryModule.VESSEL_DATA.name,
      "UNKNOWN_LEGACY_KEY",
      DirectoryModule.BUNKER_CALCULATE.name // duplicate should be ignored
    )
    val resolved = DirectoryModule.resolveOrder(saved)

    assertEquals(DirectoryModule.entries.size, resolved.size)
    assertEquals(DirectoryModule.BUNKER_CALCULATE, resolved[0])
    assertEquals(DirectoryModule.VESSEL_DATA, resolved[1])
    // All remaining entries are still present
    assertEquals(DirectoryModule.entries.toSet(), resolved.toSet())
  }

  @Test
  fun testMoveItem_shiftsPositionsCleanly() {
    val initial = DirectoryModule.entries
    val bunkerIdx = initial.indexOf(DirectoryModule.BUNKER_CALCULATE)
    val reordered = DirectoryModule.moveItem(initial, bunkerIdx, 0)

    assertEquals(DirectoryModule.BUNKER_CALCULATE, reordered[0])
    assertEquals(DirectoryModule.DRAFT_SURVEY, reordered[1])
    assertEquals(initial.size, reordered.size)
  }
}
