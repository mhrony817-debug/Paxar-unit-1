package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object DefaultTemplates {

  fun todayDateString(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun nowTimeString(): String =
    SimpleDateFormat("hh:mm a", Locale.US).format(Date())

  fun nowDateTimeString(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

  fun defaultSettings(userId: String = ""): WorkspaceSettings =
    WorkspaceSettings(
      id = "settings",
      userId = userId,
      appName = "Paxar Unit-1",
      unitName = "PAXAR UNIT-1",
      companyName = "AVERY DENNISON",
      slogan = "MAKING POSSIBLE™",
      showWatermark = true,
      watermarkOpacity = 0.08,
      coverImageUri = null,
      coverScale = 1.0,
      coverOffsetY = 0.0,
      themePreset = ThemePreset.NAVY_INDUSTRIAL.name,
      reportLayout = ReportLayoutStyle.EXECUTIVE_GRID.name,
      lowDieselThresholdLiters = 500.0,
      notificationsEnabled = true,
      shiftOptions = listOf("General", "A", "B", "C"),
      reporterNames = listOf("AD Robin Mia", "AD Mamun", "Duty Technician"),
      statusOptions =
        listOf("Running", "Stop", "Standby", "Auto", "Manual", "Under Maintenance", "Fault"),
      activityStatusOptions =
        listOf("Completed", "In Progress", "Pending", "Follow-up Required"),
      remarkCategories =
        listOf(
          "General Remarks",
          "Equipment Faults",
          "Production Impact",
          "Pending Maintenance",
          "Safety Issues",
          "Important Instructions",
          "Next Shift Handover Notes",
        ),
      equipmentCategories =
        listOf("GENERATOR", "CHILLER", "COMPRESSOR", "ELECTRICAL", "UPS", "SOLAR", "WATER"),
    )

  fun defaultTabs(userId: String = ""): List<TabTemplate> =
    listOf(
      TabTemplate(
        id = "tab_dashboard",
        userId = userId,
        title = "Dashboard",
        tabType = TabType.DASHBOARD.name,
        iconKey = "dashboard",
        sortOrder = 0L,
        enabled = true,
        sections = emptyList(),
      ),
      TabTemplate(
        id = "tab_report_info",
        userId = userId,
        title = "Report Information",
        tabType = TabType.REPORT_INFO.name,
        iconKey = "assignment",
        sortOrder = 1L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_info_custom",
              title = "Additional Shift Metadata",
              sectionType = SectionType.CUSTOM_FIELDS.name,
              category = "REPORT_INFO",
              enabled = true,
              sortOrder = 0L,
              customFields =
                listOf(
                  CustomFieldDefinition(
                    id = "fld_ambient_temp",
                    label = "Plant Ambient Temp",
                    fieldType = FieldType.NUMBER.name,
                    required = false,
                    unit = "°C",
                    placeholder = "e.g. 28.5",
                  ),
                  CustomFieldDefinition(
                    id = "fld_power_source",
                    label = "Primary Power Source",
                    fieldType = FieldType.DROPDOWN.name,
                    required = false,
                    options = listOf("REB Grid", "Generator", "Solar + Grid", "Hybrid"),
                    defaultValue = "REB Grid",
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_meters",
        userId = userId,
        title = "Daily Meter Readings",
        tabType = TabType.METER_READINGS.name,
        iconKey = "speed",
        sortOrder = 2L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_utility_meters",
              title = "Primary Utility & Fuel Meters",
              sectionType = SectionType.METER_GROUP.name,
              category = "METERS",
              enabled = true,
              sortOrder = 0L,
              meters =
                listOf(
                  MeterDefinition(
                    id = "m_electricity",
                    label = "Electricity Meter",
                    unit = "kWh",
                    defaultPrevious = 21450.0,
                    enabled = true,
                    required = true,
                    category = "Electrical",
                  ),
                  MeterDefinition(
                    id = "m_solar",
                    label = "Solar Power Meter",
                    unit = "kWh",
                    defaultPrevious = 414100.0,
                    enabled = true,
                    required = false,
                    category = "Solar",
                  ),
                  MeterDefinition(
                    id = "m_water",
                    label = "Water Meter",
                    unit = "m³",
                    defaultPrevious = 105210.0,
                    enabled = true,
                    required = false,
                    category = "Water",
                  ),
                  MeterDefinition(
                    id = "m_diesel_stock",
                    label = "Diesel Stock",
                    unit = "Liter",
                    defaultPrevious = 650.0,
                    enabled = true,
                    required = true,
                    category = "Fuel",
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_generator",
        userId = userId,
        title = "Generator & Diesel Management",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "electric_bolt",
        sortOrder = 3L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_generators",
              title = "Standby & Prime Generators",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "GENERATOR",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_g1250",
                    name = "G-1250 kVA",
                    code = "GEN-01",
                    category = "GENERATOR",
                    supportsFuel = true,
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                    required = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_g800",
                    name = "G-800 kVA",
                    code = "GEN-02",
                    category = "GENERATOR",
                    supportsFuel = true,
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                    required = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_g600",
                    name = "G-600 kVA",
                    code = "GEN-03",
                    category = "GENERATOR",
                    supportsFuel = true,
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                    required = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_compressor",
        userId = userId,
        title = "Compressor System",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "air",
        sortOrder = 4L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_compressors",
              title = "Air Compressors & Dryers",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "COMPRESSOR",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_comp_1",
                    name = "Air Compressor 1",
                    code = "COMP-01",
                    category = "COMPRESSOR",
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_comp_2",
                    name = "Air Compressor 2",
                    code = "COMP-02",
                    category = "COMPRESSOR",
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_air_dryer",
                    name = "Refrigerated Air Dryer",
                    code = "DRY-01",
                    category = "COMPRESSOR",
                    supportsHours = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    enabled = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_chiller",
        userId = userId,
        title = "Chiller System",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "ac_unit",
        sortOrder = 5L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_chillers",
              title = "HVAC Chillers & Cooling",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "CHILLER",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_chiller_200",
                    name = "Chiller 200 Ton",
                    code = "CH-200",
                    category = "CHILLER",
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_chiller_600",
                    name = "Chiller 600 Ton",
                    code = "CH-600",
                    category = "CHILLER",
                    supportsHours = true,
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsPressure = true,
                    enabled = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_electrical",
        userId = userId,
        title = "Electrical System",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "power",
        sortOrder = 6L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_electrical",
              title = "Switchgear & Distribution Panels",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "ELECTRICAL",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_ht_panel",
                    name = "HT Switchgear 11kV",
                    code = "HT-01",
                    category = "ELECTRICAL",
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_lt_panel",
                    name = "Main LT Panel",
                    code = "LT-01",
                    category = "ELECTRICAL",
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_pfi",
                    name = "PFI Capacitor Bank",
                    code = "PFI-01",
                    category = "ELECTRICAL",
                    supportsLoad = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_ups",
        userId = userId,
        title = "UPS System",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "battery_charging_full",
        sortOrder = 7L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_ups",
              title = "Uninterruptible Power Supply",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "UPS",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_ups_main",
                    name = "Online UPS 100 kVA",
                    code = "UPS-01",
                    category = "UPS",
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_ups_it",
                    name = "IT & Digital UPS 20 kVA",
                    code = "UPS-02",
                    category = "UPS",
                    supportsLoad = true,
                    supportsVoltage = true,
                    enabled = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_solar",
        userId = userId,
        title = "Solar System",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "solar_power",
        sortOrder = 8L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_solar",
              title = "Rooftop Solar Inverters",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "SOLAR",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_inv_1",
                    name = "Solar Inverter 1",
                    code = "SOL-01",
                    category = "SOLAR",
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_inv_2",
                    name = "Solar Inverter 2",
                    code = "SOL-02",
                    category = "SOLAR",
                    supportsLoad = true,
                    supportsTemp = true,
                    supportsVoltage = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_water",
        userId = userId,
        title = "Water Management",
        tabType = TabType.EQUIPMENT_SYSTEM.name,
        iconKey = "water_drop",
        sortOrder = 9L,
        enabled = true,
        sections =
          listOf(
            SectionTemplate(
              id = "sec_water",
              title = "Pumps & Water Treatment",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = "WATER",
              enabled = true,
              sortOrder = 0L,
              equipmentItems =
                listOf(
                  EquipmentDefinition(
                    id = "eq_pump_1",
                    name = "Submersible Pump 1",
                    code = "WTP-P1",
                    category = "WATER",
                    supportsHours = true,
                    supportsPressure = true,
                    supportsCurrent = true,
                    enabled = true,
                  ),
                  EquipmentDefinition(
                    id = "eq_wtp",
                    name = "WTP Filtration Plant",
                    code = "WTP-01",
                    category = "WATER",
                    supportsHours = true,
                    supportsPressure = true,
                    enabled = true,
                  ),
                ),
            )
          ),
      ),
      TabTemplate(
        id = "tab_activities",
        userId = userId,
        title = "Maintenance Activities",
        tabType = TabType.MAINTENANCE_ACTIVITIES.name,
        iconKey = "engineering",
        sortOrder = 10L,
        enabled = true,
        sections = emptyList(),
      ),
      TabTemplate(
        id = "tab_remarks",
        userId = userId,
        title = "Remarks & Issues",
        tabType = TabType.REMARKS_ISSUES.name,
        iconKey = "warning",
        sortOrder = 11L,
        enabled = true,
        sections = emptyList(),
      ),
      TabTemplate(
        id = "tab_history",
        userId = userId,
        title = "Report History",
        tabType = TabType.REPORT_HISTORY.name,
        iconKey = "history",
        sortOrder = 12L,
        enabled = true,
        sections = emptyList(),
      ),
      TabTemplate(
        id = "tab_settings",
        userId = userId,
        title = "Settings & Backup",
        tabType = TabType.SETTINGS_BACKUP.name,
        iconKey = "settings",
        sortOrder = 13L,
        enabled = true,
        sections = emptyList(),
      ),
    )

  fun createDraftFromTemplates(
    userId: String,
    tabs: List<TabTemplate>,
    previousReport: MaintenanceReport?,
  ): MaintenanceReport {
    val prevMeterMap = previousReport?.meterReadings?.associateBy { it.meterId }.orEmpty()
    val prevEquipMap = previousReport?.equipmentStatuses?.associateBy { it.equipmentId }.orEmpty()

    val meters = mutableListOf<MeterReadingEntry>()
    val equipments = mutableListOf<EquipmentStatusEntry>()
    val customSections = mutableListOf<CustomSectionEntry>()
    val customInfoFields = mutableListOf<ReportCustomFieldValue>()

    tabs.filter { it.enabled }.sortedBy { it.sortOrder }.forEach { tab ->
      tab.sections.filter { it.enabled }.sortedBy { it.sortOrder }.forEach { sec ->
        sec.meters.filter { it.enabled }.forEach { m ->
          val prevVal =
            prevMeterMap[m.id]?.takeIf { it.currentReading > 0.0 }?.currentReading
              ?: m.defaultPrevious
          meters.add(
            MeterReadingEntry(
              meterId = m.id,
              label = m.label,
              unit = m.unit,
              previousReading = prevVal,
              currentReading = 0.0,
              consumption = 0.0,
              readingTime = nowTimeString(),
            )
          )
        }
        sec.equipmentItems.filter { it.enabled }.forEach { eq ->
          val prevEq = prevEquipMap[eq.id]
          val defaultStatus =
            prevEq?.status?.ifBlank { null }
              ?: when {
                eq.name.contains("1250") || eq.name.contains("800") || eq.name.contains("600") ->
                  if (eq.category == "GENERATOR") "Auto" else "Running"
                eq.name.contains("200") -> "Stop"
                else -> "Running"
              }
          equipments.add(
            EquipmentStatusEntry(
              equipmentId = eq.id,
              category = eq.category,
              name = eq.name,
              code = eq.code,
              status = defaultStatus,
              fuelLevel = if (eq.supportsFuel) prevEq?.fuelLevel ?: "" else "",
              runningHours = prevEq?.runningHours ?: "",
              currentLoad = "",
              temperature = "",
              pressure = "",
              voltage = "",
              current = "",
              lastMaintenanceDate = prevEq?.lastMaintenanceDate ?: "",
              remarks = "",
            )
          )
        }
        if (sec.customFields.isNotEmpty()) {
          val values =
            sec.customFields.map { f ->
              ReportCustomFieldValue(
                fieldId = f.id,
                label = f.label,
                value = f.defaultValue,
                unit = f.unit,
              )
            }
          if (tab.tabType == TabType.REPORT_INFO.name) {
            customInfoFields.addAll(values)
          } else {
            customSections.add(
              CustomSectionEntry(
                sectionId = sec.id,
                tabTitle = tab.title,
                sectionTitle = sec.title,
                values = values,
              )
            )
          }
        }
      }
    }

    return MaintenanceReport(
      id = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}",
      userId = userId,
      reportDate = todayDateString(),
      shift = "General",
      preparedBy = "",
      department = "Engineering & Maintenance",
      dutyEngineer = "",
      reportingTime = nowTimeString(),
      approvedBy = "",
      reportStatus = "DRAFT",
      customInfoFields = customInfoFields,
      meterReadings = meters,
      equipmentStatuses = equipments,
      maintenanceActivities = emptyList(),
      remarksAndIssues = emptyList(),
      customSectionValues = customSections,
      attachments = emptyList(),
      editHistory =
        listOf(
          EditAuditEntry(
            timestamp = nowDateTimeString(),
            editor = "System",
            summary = "Initialized new daily report draft",
          )
        ),
    )
  }
}
