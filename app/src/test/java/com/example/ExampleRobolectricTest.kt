package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DefaultTemplates
import com.example.data.LocalBackupStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Paxar Unit-1", appName)
  }

  @Test
  fun `default templates include all 14 dynamic tabs and starter equipment`() {
    val tabs = DefaultTemplates.defaultTabs("user_1")
    assertEquals(14, tabs.size)
    val draft = DefaultTemplates.createDraftFromTemplates("user_1", tabs, null)
    assertTrue(draft.meterReadings.any { it.label.contains("Electricity") })
    assertTrue(draft.meterReadings.any { it.label.contains("Diesel") })
    assertTrue(draft.equipmentStatuses.any { it.name == "G-1250 kVA" })
    assertTrue(draft.equipmentStatuses.any { it.name == "Chiller 600 Ton" })
  }

  @Test
  fun `local backup export and restore roundtrip preserves tabs and reports`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = LocalBackupStore(context)
    val settings = DefaultTemplates.defaultSettings("user_1")
    val tabs = DefaultTemplates.defaultTabs("user_1")
    val draft = DefaultTemplates.createDraftFromTemplates("user_1", tabs, null)
      .copy(preparedBy = "AD Robin Mia", shift = "A")

    val json = store.exportBackupJson(settings, tabs, listOf(draft), draft)
    val restored = store.parseBackupJson(json)
    assertEquals("PAXAR UNIT-1", restored.settings?.unitName)
    assertEquals(14, restored.tabs.size)
    assertEquals(1, restored.reports.size)
    assertEquals("AD Robin Mia", restored.reports.first().preparedBy)
  }
}
