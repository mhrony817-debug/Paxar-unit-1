package com.example

import com.example.data.DefaultTemplates
import com.example.data.TabType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun defaultTemplates_includeAll14DynamicTabsAndStarterEquipment() {
    val tabs = DefaultTemplates.defaultTabs("user_1")
    assertEquals(14, tabs.size)
    assertTrue(tabs.any { it.tabType == TabType.DASHBOARD.name })
    assertTrue(tabs.any { it.tabType == TabType.METER_READINGS.name })
    assertTrue(tabs.any { it.title.contains("Generator") })
    assertTrue(tabs.any { it.title.contains("Chiller") })

    val draft = DefaultTemplates.createDraftFromTemplates("user_1", tabs, null)
    assertTrue(draft.meterReadings.any { it.label.contains("Electricity") })
    assertTrue(draft.meterReadings.any { it.label.contains("Solar") })
    assertTrue(draft.meterReadings.any { it.label.contains("Water") })
    assertTrue(draft.meterReadings.any { it.label.contains("Diesel") })
    assertTrue(draft.equipmentStatuses.any { it.name == "G-1250 kVA" })
    assertTrue(draft.equipmentStatuses.any { it.name == "G-800 kVA" })
    assertTrue(draft.equipmentStatuses.any { it.name == "G-600 kVA" })
    assertTrue(draft.equipmentStatuses.any { it.name == "Chiller 200 Ton" })
    assertTrue(draft.equipmentStatuses.any { it.name == "Chiller 600 Ton" })
  }

  @Test
  fun defaultSettings_preserveAveryDennisonBranding() {
    val settings = DefaultTemplates.defaultSettings("user_1")
    assertEquals("PAXAR UNIT-1", settings.unitName)
    assertEquals("AVERY DENNISON", settings.companyName)
    assertEquals("MAKING POSSIBLE™", settings.slogan)
    assertTrue(settings.shiftOptions.containsAll(listOf("General", "A", "B", "C")))
  }
}
