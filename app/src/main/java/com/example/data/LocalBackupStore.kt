package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.paxarDataStore by preferencesDataStore(name = "paxar_offline_store")

class LocalBackupStore(private val context: Context) {

  private fun draftKey(uid: String) = stringPreferencesKey("draft_report_$uid")
  private fun settingsKey(uid: String) = stringPreferencesKey("settings_$uid")
  private fun tabsKey(uid: String) = stringPreferencesKey("tabs_$uid")
  private fun reportsKey(uid: String) = stringPreferencesKey("reports_$uid")
  private fun pendingKey(uid: String) = stringPreferencesKey("pending_sync_$uid")

  suspend fun saveDraft(uid: String, report: MaintenanceReport) =
    withContext(Dispatchers.IO) {
      context.paxarDataStore.edit { prefs ->
        prefs[draftKey(uid)] = reportToJson(report).toString()
      }
    }

  suspend fun loadDraft(uid: String): MaintenanceReport? =
    withContext(Dispatchers.IO) {
      val raw = context.paxarDataStore.data.first()[draftKey(uid)] ?: return@withContext null
      runCatching { jsonToReport(JSONObject(raw)) }.getOrNull()
    }

  suspend fun clearDraft(uid: String) =
    withContext(Dispatchers.IO) {
      context.paxarDataStore.edit { prefs -> prefs.remove(draftKey(uid)) }
    }

  suspend fun saveSettingsLocal(uid: String, settings: WorkspaceSettings) =
    withContext(Dispatchers.IO) {
      context.paxarDataStore.edit { prefs ->
        prefs[settingsKey(uid)] = settingsToJson(settings).toString()
      }
    }

  suspend fun loadSettingsLocal(uid: String): WorkspaceSettings? =
    withContext(Dispatchers.IO) {
      val raw = context.paxarDataStore.data.first()[settingsKey(uid)] ?: return@withContext null
      runCatching { jsonToSettings(JSONObject(raw)) }.getOrNull()
    }

  suspend fun saveTabsLocal(uid: String, tabs: List<TabTemplate>) =
    withContext(Dispatchers.IO) {
      val arr = JSONArray()
      tabs.forEach { arr.put(tabToJson(it)) }
      context.paxarDataStore.edit { prefs -> prefs[tabsKey(uid)] = arr.toString() }
    }

  suspend fun loadTabsLocal(uid: String): List<TabTemplate> =
    withContext(Dispatchers.IO) {
      val raw = context.paxarDataStore.data.first()[tabsKey(uid)] ?: return@withContext emptyList()
      runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { jsonToTab(arr.getJSONObject(it)) }
      }.getOrDefault(emptyList())
    }

  suspend fun saveReportsLocal(uid: String, reports: List<MaintenanceReport>) =
    withContext(Dispatchers.IO) {
      val arr = JSONArray()
      reports.forEach { arr.put(reportToJson(it)) }
      context.paxarDataStore.edit { prefs -> prefs[reportsKey(uid)] = arr.toString() }
    }

  suspend fun loadReportsLocal(uid: String): List<MaintenanceReport> =
    withContext(Dispatchers.IO) {
      val raw = context.paxarDataStore.data.first()[reportsKey(uid)] ?: return@withContext emptyList()
      runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { jsonToReport(arr.getJSONObject(it)) }
      }.getOrDefault(emptyList())
    }

  suspend fun markPendingSync(uid: String, entityKey: String) =
    withContext(Dispatchers.IO) {
      context.paxarDataStore.edit { prefs ->
        val current =
          prefs[pendingKey(uid)]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toMutableSet()
            ?: mutableSetOf()
        current.add(entityKey)
        prefs[pendingKey(uid)] = current.joinToString(",")
      }
    }

  suspend fun clearPendingSync(uid: String, entityKey: String) =
    withContext(Dispatchers.IO) {
      context.paxarDataStore.edit { prefs ->
        val current =
          prefs[pendingKey(uid)]
            ?.split(",")
            ?.filter { it.isNotBlank() && it != entityKey }
            ?: emptyList()
        prefs[pendingKey(uid)] = current.joinToString(",")
      }
    }

  suspend fun getPendingSyncKeys(uid: String): Set<String> =
    withContext(Dispatchers.IO) {
      context.paxarDataStore.data.first()[pendingKey(uid)]
        ?.split(",")
        ?.filter { it.isNotBlank() }
        ?.toSet()
        ?: emptySet()
    }

  fun exportBackupJson(
    settings: WorkspaceSettings,
    tabs: List<TabTemplate>,
    reports: List<MaintenanceReport>,
    draft: MaintenanceReport?,
  ): String {
    val root = JSONObject()
    root.put("schemaVersion", 1)
    root.put("exportedAt", DefaultTemplates.nowDateTimeString())
    root.put("settings", settingsToJson(settings))
    root.put("tabs", JSONArray().apply { tabs.forEach { put(tabToJson(it)) } })
    root.put("reports", JSONArray().apply { reports.forEach { put(reportToJson(it)) } })
    if (draft != null) root.put("draft", reportToJson(draft))
    return root.toString(2)
  }

  data class BackupBundle(
    val settings: WorkspaceSettings?,
    val tabs: List<TabTemplate>,
    val reports: List<MaintenanceReport>,
    val draft: MaintenanceReport?,
  )

  fun parseBackupJson(jsonText: String): BackupBundle {
    val root = JSONObject(jsonText)
    val settings = root.optJSONObject("settings")?.let { jsonToSettings(it) }
    val tabsArr = root.optJSONArray("tabs") ?: JSONArray()
    val tabs = (0 until tabsArr.length()).map { jsonToTab(tabsArr.getJSONObject(it)) }
    val repsArr = root.optJSONArray("reports") ?: JSONArray()
    val reports = (0 until repsArr.length()).map { jsonToReport(repsArr.getJSONObject(it)) }
    val draft = root.optJSONObject("draft")?.let { jsonToReport(it) }
    return BackupBundle(settings, tabs, reports, draft)
  }

  private fun settingsToJson(s: WorkspaceSettings) =
    JSONObject().apply {
      put("id", s.id)
      put("userId", s.userId)
      put("appName", s.appName)
      put("unitName", s.unitName)
      put("companyName", s.companyName)
      put("slogan", s.slogan)
      put("showWatermark", s.showWatermark)
      put("watermarkOpacity", s.watermarkOpacity)
      if (s.coverImageUri != null) put("coverImageUri", s.coverImageUri)
      put("coverScale", s.coverScale)
      put("coverOffsetY", s.coverOffsetY)
      put("themePreset", s.themePreset)
      put("reportLayout", s.reportLayout)
      put("lowDieselThresholdLiters", s.lowDieselThresholdLiters)
      put("notificationsEnabled", s.notificationsEnabled)
      put("shiftOptions", JSONArray(s.shiftOptions))
      put("reporterNames", JSONArray(s.reporterNames))
      put("statusOptions", JSONArray(s.statusOptions))
      put("activityStatusOptions", JSONArray(s.activityStatusOptions))
      put("remarkCategories", JSONArray(s.remarkCategories))
      put("equipmentCategories", JSONArray(s.equipmentCategories))
    }

  private fun jsonToSettings(j: JSONObject) =
    WorkspaceSettings(
      id = j.optString("id", "settings"),
      userId = j.optString("userId", ""),
      appName = j.optString("appName", "Paxar Unit-1"),
      unitName = j.optString("unitName", "PAXAR UNIT-1"),
      companyName = j.optString("companyName", "AVERY DENNISON"),
      slogan = j.optString("slogan", "MAKING POSSIBLE™"),
      showWatermark = j.optBoolean("showWatermark", true),
      watermarkOpacity = j.optDouble("watermarkOpacity", 0.08),
      coverImageUri = if (j.has("coverImageUri") && !j.isNull("coverImageUri")) j.optString("coverImageUri") else null,
      coverScale = j.optDouble("coverScale", 1.0),
      coverOffsetY = j.optDouble("coverOffsetY", 0.0),
      themePreset = j.optString("themePreset", ThemePreset.NAVY_INDUSTRIAL.name),
      reportLayout = j.optString("reportLayout", ReportLayoutStyle.EXECUTIVE_GRID.name),
      lowDieselThresholdLiters = j.optDouble("lowDieselThresholdLiters", 500.0),
      notificationsEnabled = j.optBoolean("notificationsEnabled", true),
      shiftOptions = j.optJSONArray("shiftOptions").toStringList(listOf("General", "A", "B", "C")),
      reporterNames = j.optJSONArray("reporterNames").toStringList(listOf("AD Robin Mia", "AD Mamun")),
      statusOptions = j.optJSONArray("statusOptions").toStringList(DefaultTemplates.defaultSettings().statusOptions),
      activityStatusOptions = j.optJSONArray("activityStatusOptions").toStringList(DefaultTemplates.defaultSettings().activityStatusOptions),
      remarkCategories = j.optJSONArray("remarkCategories").toStringList(DefaultTemplates.defaultSettings().remarkCategories),
      equipmentCategories = j.optJSONArray("equipmentCategories").toStringList(DefaultTemplates.defaultSettings().equipmentCategories),
    )

  private fun tabToJson(t: TabTemplate) =
    JSONObject().apply {
      put("id", t.id)
      put("userId", t.userId)
      put("title", t.title)
      put("tabType", t.tabType)
      put("iconKey", t.iconKey)
      put("sortOrder", t.sortOrder)
      put("enabled", t.enabled)
      put(
        "sections",
        JSONArray().apply {
          t.sections.forEach { sec ->
            put(
              JSONObject().apply {
                put("id", sec.id)
                put("title", sec.title)
                put("sectionType", sec.sectionType)
                put("category", sec.category)
                put("enabled", sec.enabled)
                put("sortOrder", sec.sortOrder)
                put(
                  "meters",
                  JSONArray().apply {
                    sec.meters.forEach { m ->
                      put(
                        JSONObject().apply {
                          put("id", m.id)
                          put("label", m.label)
                          put("unit", m.unit)
                          put("defaultPrevious", m.defaultPrevious)
                          put("enabled", m.enabled)
                          put("required", m.required)
                          put("category", m.category)
                        }
                      )
                    }
                  },
                )
                put(
                  "equipmentItems",
                  JSONArray().apply {
                    sec.equipmentItems.forEach { eq ->
                      put(
                        JSONObject().apply {
                          put("id", eq.id)
                          put("name", eq.name)
                          put("code", eq.code)
                          put("category", eq.category)
                          put("supportsFuel", eq.supportsFuel)
                          put("supportsHours", eq.supportsHours)
                          put("supportsLoad", eq.supportsLoad)
                          put("supportsTemp", eq.supportsTemp)
                          put("supportsPressure", eq.supportsPressure)
                          put("supportsVoltage", eq.supportsVoltage)
                          put("supportsCurrent", eq.supportsCurrent)
                          put("enabled", eq.enabled)
                          put("required", eq.required)
                        }
                      )
                    }
                  },
                )
                put(
                  "customFields",
                  JSONArray().apply {
                    sec.customFields.forEach { f ->
                      put(
                        JSONObject().apply {
                          put("id", f.id)
                          put("label", f.label)
                          put("fieldType", f.fieldType)
                          put("required", f.required)
                          put("options", JSONArray(f.options))
                          put("unit", f.unit)
                          put("placeholder", f.placeholder)
                          put("defaultValue", f.defaultValue)
                        }
                      )
                    }
                  },
                )
              }
            )
          }
        },
      )
    }

  private fun jsonToTab(j: JSONObject): TabTemplate {
    val secArr = j.optJSONArray("sections") ?: JSONArray()
    val sections =
      (0 until secArr.length()).map { i ->
        val sj = secArr.getJSONObject(i)
        val mArr = sj.optJSONArray("meters") ?: JSONArray()
        val meters =
          (0 until mArr.length()).map { mi ->
            val mj = mArr.getJSONObject(mi)
            MeterDefinition(
              id = mj.optString("id"),
              label = mj.optString("label"),
              unit = mj.optString("unit", "kWh"),
              defaultPrevious = mj.optDouble("defaultPrevious", 0.0),
              enabled = mj.optBoolean("enabled", true),
              required = mj.optBoolean("required", false),
              category = mj.optString("category", "Utility"),
            )
          }
        val eqArr = sj.optJSONArray("equipmentItems") ?: JSONArray()
        val eqs =
          (0 until eqArr.length()).map { ei ->
            val ej = eqArr.getJSONObject(ei)
            EquipmentDefinition(
              id = ej.optString("id"),
              name = ej.optString("name"),
              code = ej.optString("code"),
              category = ej.optString("category", "GENERATOR"),
              supportsFuel = ej.optBoolean("supportsFuel", false),
              supportsHours = ej.optBoolean("supportsHours", true),
              supportsLoad = ej.optBoolean("supportsLoad", true),
              supportsTemp = ej.optBoolean("supportsTemp", true),
              supportsPressure = ej.optBoolean("supportsPressure", false),
              supportsVoltage = ej.optBoolean("supportsVoltage", false),
              supportsCurrent = ej.optBoolean("supportsCurrent", false),
              enabled = ej.optBoolean("enabled", true),
              required = ej.optBoolean("required", false),
            )
          }
        val fArr = sj.optJSONArray("customFields") ?: JSONArray()
        val fields =
          (0 until fArr.length()).map { fi ->
            val fj = fArr.getJSONObject(fi)
            CustomFieldDefinition(
              id = fj.optString("id"),
              label = fj.optString("label"),
              fieldType = fj.optString("fieldType", FieldType.TEXT.name),
              required = fj.optBoolean("required", false),
              options = fj.optJSONArray("options").toStringList(emptyList()),
              unit = fj.optString("unit"),
              placeholder = fj.optString("placeholder"),
              defaultValue = fj.optString("defaultValue"),
            )
          }
        SectionTemplate(
          id = sj.optString("id"),
          title = sj.optString("title"),
          sectionType = sj.optString("sectionType", SectionType.EQUIPMENT_LIST.name),
          category = sj.optString("category"),
          enabled = sj.optBoolean("enabled", true),
          sortOrder = sj.optLong("sortOrder", i.toLong()),
          meters = meters,
          equipmentItems = eqs,
          customFields = fields,
        )
      }
    return TabTemplate(
      id = j.optString("id"),
      userId = j.optString("userId"),
      title = j.optString("title"),
      tabType = j.optString("tabType", TabType.CUSTOM.name),
      iconKey = j.optString("iconKey", "build"),
      sortOrder = j.optLong("sortOrder", 0L),
      enabled = j.optBoolean("enabled", true),
      sections = sections,
    )
  }

  private fun reportToJson(r: MaintenanceReport) =
    JSONObject().apply {
      put("id", r.id)
      put("userId", r.userId)
      put("reportDate", r.reportDate)
      put("shift", r.shift)
      put("preparedBy", r.preparedBy)
      put("department", r.department)
      put("dutyEngineer", r.dutyEngineer)
      put("reportingTime", r.reportingTime)
      put("approvedBy", r.approvedBy)
      put("reportStatus", r.reportStatus)
      put(
        "customInfoFields",
        JSONArray().apply {
          r.customInfoFields.forEach {
            put(
              JSONObject().apply {
                put("fieldId", it.fieldId)
                put("label", it.label)
                put("value", it.value)
                put("unit", it.unit)
              }
            )
          }
        },
      )
      put(
        "meterReadings",
        JSONArray().apply {
          r.meterReadings.forEach { m ->
            put(
              JSONObject().apply {
                put("meterId", m.meterId)
                put("label", m.label)
                put("unit", m.unit)
                put("previousReading", m.previousReading)
                put("currentReading", m.currentReading)
                put("consumption", m.consumption)
                put("readingTime", m.readingTime)
                put("photoUri", m.photoUri)
                put("notes", m.notes)
              }
            )
          }
        },
      )
      put(
        "equipmentStatuses",
        JSONArray().apply {
          r.equipmentStatuses.forEach { eq ->
            put(
              JSONObject().apply {
                put("equipmentId", eq.equipmentId)
                put("category", eq.category)
                put("name", eq.name)
                put("code", eq.code)
                put("status", eq.status)
                put("fuelLevel", eq.fuelLevel)
                put("runningHours", eq.runningHours)
                put("currentLoad", eq.currentLoad)
                put("temperature", eq.temperature)
                put("pressure", eq.pressure)
                put("voltage", eq.voltage)
                put("current", eq.current)
                put("lastMaintenanceDate", eq.lastMaintenanceDate)
                put("remarks", eq.remarks)
                put("photoUri", eq.photoUri)
                put("customValues", JSONObject(eq.customValues))
              }
            )
          }
        },
      )
      put(
        "maintenanceActivities",
        JSONArray().apply {
          r.maintenanceActivities.forEach { a ->
            put(
              JSONObject().apply {
                put("id", a.id)
                put("equipmentName", a.equipmentName)
                put("problemDescription", a.problemDescription)
                put("activity", a.activity)
                put("rootCause", a.rootCause)
                put("actionTaken", a.actionTaken)
                put("sparePartsUsed", a.sparePartsUsed)
                put("technicianName", a.technicianName)
                put("startTime", a.startTime)
                put("endTime", a.endTime)
                put("status", a.status)
                put("beforePhotoUri", a.beforePhotoUri)
                put("afterPhotoUri", a.afterPhotoUri)
                put("followUp", a.followUp)
              }
            )
          }
        },
      )
      put(
        "remarksAndIssues",
        JSONArray().apply {
          r.remarksAndIssues.forEach { ri ->
            put(
              JSONObject().apply {
                put("id", ri.id)
                put("category", ri.category)
                put("priority", ri.priority)
                put("timestamp", ri.timestamp)
                put("description", ri.description)
                put("equipmentName", ri.equipmentName)
                put("resolved", ri.resolved)
              }
            )
          }
        },
      )
      put(
        "customSectionValues",
        JSONArray().apply {
          r.customSectionValues.forEach { cs ->
            put(
              JSONObject().apply {
                put("sectionId", cs.sectionId)
                put("tabTitle", cs.tabTitle)
                put("sectionTitle", cs.sectionTitle)
                put(
                  "values",
                  JSONArray().apply {
                    cs.values.forEach { v ->
                      put(
                        JSONObject().apply {
                          put("fieldId", v.fieldId)
                          put("label", v.label)
                          put("value", v.value)
                          put("unit", v.unit)
                        }
                      )
                    }
                  },
                )
              }
            )
          }
        },
      )
      put(
        "attachments",
        JSONArray().apply {
          r.attachments.forEach { at ->
            put(
              JSONObject().apply {
                put("id", at.id)
                put("equipmentId", at.equipmentId)
                put("equipmentName", at.equipmentName)
                put("date", at.date)
                put("caption", at.caption)
                put("timestamp", at.timestamp)
                put("fileType", at.fileType)
                put("uri", at.uri)
                put("fileName", at.fileName)
              }
            )
          }
        },
      )
      put(
        "editHistory",
        JSONArray().apply {
          r.editHistory.forEach { eh ->
            put(
              JSONObject().apply {
                put("timestamp", eh.timestamp)
                put("editor", eh.editor)
                put("summary", eh.summary)
              }
            )
          }
        },
      )
    }

  private fun jsonToReport(j: JSONObject): MaintenanceReport {
    val infoArr = j.optJSONArray("customInfoFields") ?: JSONArray()
    val customInfo =
      (0 until infoArr.length()).map { i ->
        val fj = infoArr.getJSONObject(i)
        ReportCustomFieldValue(
          fieldId = fj.optString("fieldId"),
          label = fj.optString("label"),
          value = fj.optString("value"),
          unit = fj.optString("unit"),
        )
      }
    val mArr = j.optJSONArray("meterReadings") ?: JSONArray()
    val meters =
      (0 until mArr.length()).map { i ->
        val mj = mArr.getJSONObject(i)
        MeterReadingEntry(
          meterId = mj.optString("meterId"),
          label = mj.optString("label"),
          unit = mj.optString("unit"),
          previousReading = mj.optDouble("previousReading", 0.0),
          currentReading = mj.optDouble("currentReading", 0.0),
          consumption = mj.optDouble("consumption", 0.0),
          readingTime = mj.optString("readingTime"),
          photoUri = mj.optString("photoUri"),
          notes = mj.optString("notes"),
        )
      }
    val eqArr = j.optJSONArray("equipmentStatuses") ?: JSONArray()
    val equips =
      (0 until eqArr.length()).map { i ->
        val ej = eqArr.getJSONObject(i)
        val cvObj = ej.optJSONObject("customValues")
        val cvMap = mutableMapOf<String, String>()
        cvObj?.keys()?.forEach { key -> cvMap[key] = cvObj.optString(key) }
        EquipmentStatusEntry(
          equipmentId = ej.optString("equipmentId"),
          category = ej.optString("category"),
          name = ej.optString("name"),
          code = ej.optString("code"),
          status = ej.optString("status", "Running"),
          fuelLevel = ej.optString("fuelLevel"),
          runningHours = ej.optString("runningHours"),
          currentLoad = ej.optString("currentLoad"),
          temperature = ej.optString("temperature"),
          pressure = ej.optString("pressure"),
          voltage = ej.optString("voltage"),
          current = ej.optString("current"),
          lastMaintenanceDate = ej.optString("lastMaintenanceDate"),
          remarks = ej.optString("remarks"),
          photoUri = ej.optString("photoUri"),
          customValues = cvMap,
        )
      }
    val actArr = j.optJSONArray("maintenanceActivities") ?: JSONArray()
    val acts =
      (0 until actArr.length()).map { i ->
        val aj = actArr.getJSONObject(i)
        MaintenanceActivityEntry(
          id = aj.optString("id"),
          equipmentName = aj.optString("equipmentName"),
          problemDescription = aj.optString("problemDescription"),
          activity = aj.optString("activity"),
          rootCause = aj.optString("rootCause"),
          actionTaken = aj.optString("actionTaken"),
          sparePartsUsed = aj.optString("sparePartsUsed"),
          technicianName = aj.optString("technicianName"),
          startTime = aj.optString("startTime"),
          endTime = aj.optString("endTime"),
          status = aj.optString("status", "Completed"),
          beforePhotoUri = aj.optString("beforePhotoUri"),
          afterPhotoUri = aj.optString("afterPhotoUri"),
          followUp = aj.optString("followUp"),
        )
      }
    val remArr = j.optJSONArray("remarksAndIssues") ?: JSONArray()
    val remarks =
      (0 until remArr.length()).map { i ->
        val rj = remArr.getJSONObject(i)
        RemarkIssueEntry(
          id = rj.optString("id"),
          category = rj.optString("category", "General Remarks"),
          priority = rj.optString("priority", IssuePriority.MEDIUM.label),
          timestamp = rj.optString("timestamp"),
          description = rj.optString("description"),
          equipmentName = rj.optString("equipmentName"),
          resolved = rj.optBoolean("resolved", false),
        )
      }
    val csArr = j.optJSONArray("customSectionValues") ?: JSONArray()
    val customSecs =
      (0 until csArr.length()).map { i ->
        val csj = csArr.getJSONObject(i)
        val vArr = csj.optJSONArray("values") ?: JSONArray()
        val vals =
          (0 until vArr.length()).map { vi ->
            val vj = vArr.getJSONObject(vi)
            ReportCustomFieldValue(
              fieldId = vj.optString("fieldId"),
              label = vj.optString("label"),
              value = vj.optString("value"),
              unit = vj.optString("unit"),
            )
          }
        CustomSectionEntry(
          sectionId = csj.optString("sectionId"),
          tabTitle = csj.optString("tabTitle"),
          sectionTitle = csj.optString("sectionTitle"),
          values = vals,
        )
      }
    val atArr = j.optJSONArray("attachments") ?: JSONArray()
    val atts =
      (0 until atArr.length()).map { i ->
        val aj = atArr.getJSONObject(i)
        AttachmentEntry(
          id = aj.optString("id"),
          equipmentId = aj.optString("equipmentId"),
          equipmentName = aj.optString("equipmentName"),
          date = aj.optString("date"),
          caption = aj.optString("caption"),
          timestamp = aj.optString("timestamp"),
          fileType = aj.optString("fileType", "IMAGE"),
          uri = aj.optString("uri"),
          fileName = aj.optString("fileName"),
        )
      }
    val ehArr = j.optJSONArray("editHistory") ?: JSONArray()
    val history =
      (0 until ehArr.length()).map { i ->
        val ej = ehArr.getJSONObject(i)
        EditAuditEntry(
          timestamp = ej.optString("timestamp"),
          editor = ej.optString("editor"),
          summary = ej.optString("summary"),
        )
      }
    return MaintenanceReport(
      id = j.optString("id"),
      userId = j.optString("userId"),
      reportDate = j.optString("reportDate"),
      shift = j.optString("shift", "General"),
      preparedBy = j.optString("preparedBy"),
      department = j.optString("department", "Engineering & Maintenance"),
      dutyEngineer = j.optString("dutyEngineer"),
      reportingTime = j.optString("reportingTime"),
      approvedBy = j.optString("approvedBy"),
      reportStatus = j.optString("reportStatus", "DRAFT"),
      customInfoFields = customInfo,
      meterReadings = meters,
      equipmentStatuses = equips,
      maintenanceActivities = acts,
      remarksAndIssues = remarks,
      customSectionValues = customSecs,
      attachments = atts,
      editHistory = history,
    )
  }

  private fun JSONArray?.toStringList(fallback: List<String>): List<String> {
    if (this == null) return fallback
    val out = (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    return out.ifEmpty { fallback }
  }
}
