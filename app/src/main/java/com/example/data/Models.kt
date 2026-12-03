package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TabType {
  DASHBOARD,
  REPORT_INFO,
  METER_READINGS,
  EQUIPMENT_SYSTEM,
  MAINTENANCE_ACTIVITIES,
  REMARKS_ISSUES,
  REPORT_HISTORY,
  SETTINGS_BACKUP,
  CUSTOM;

  companion object {
    fun fromRaw(raw: String?): TabType =
      entries.firstOrNull { it.name == raw } ?: CUSTOM
  }
}

enum class SectionType {
  METER_GROUP,
  EQUIPMENT_LIST,
  CUSTOM_FIELDS,
  NOTES_LOG;

  companion object {
    fun fromRaw(raw: String?): SectionType =
      entries.firstOrNull { it.name == raw } ?: CUSTOM_FIELDS
  }
}

enum class FieldType {
  TEXT,
  NUMBER,
  DROPDOWN,
  TOGGLE,
  DATE_TIME,
  MULTILINE;

  companion object {
    fun fromRaw(raw: String?): FieldType =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

enum class ThemePreset(val label: String) {
  NAVY_INDUSTRIAL("Navy Industrial"),
  SLATE_STEEL("Slate Steel"),
  CRIMSON_ACCENT("Avery Crimson"),
  DARK_CONTROL("Control Room Dark");

  companion object {
    fun fromRaw(raw: String?): ThemePreset =
      entries.firstOrNull { it.name == raw } ?: NAVY_INDUSTRIAL
  }
}

enum class ReportLayoutStyle(val label: String) {
  EXECUTIVE_GRID("Executive Grid"),
  COMPACT_TABLE("Compact Engineering Table"),
  TECHNICAL_SHEET("Detailed Technical Sheet");

  companion object {
    fun fromRaw(raw: String?): ReportLayoutStyle =
      entries.firstOrNull { it.name == raw } ?: EXECUTIVE_GRID
  }
}

enum class IssuePriority(val label: String) {
  CRITICAL("Critical"),
  HIGH("High"),
  MEDIUM("Medium"),
  LOW("Low");

  companion object {
    fun fromRaw(raw: String?): IssuePriority =
      entries.firstOrNull { it.name == raw } ?: MEDIUM
  }
}

@Keep
@IgnoreExtraProperties
data class CustomFieldDefinition(
  val id: String = "",
  val label: String = "",
  val fieldType: String = FieldType.TEXT.name,
  val required: Boolean = false,
  val options: List<String> = emptyList(),
  val unit: String = "",
  val placeholder: String = "",
  val defaultValue: String = "",
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "label" to label,
      "fieldType" to fieldType,
      "required" to required,
      "options" to options,
      "unit" to unit,
      "placeholder" to placeholder,
      "defaultValue" to defaultValue,
    )
}

@Keep
@IgnoreExtraProperties
data class MeterDefinition(
  val id: String = "",
  val label: String = "",
  val unit: String = "kWh",
  val defaultPrevious: Double = 0.0,
  val enabled: Boolean = true,
  val required: Boolean = false,
  val category: String = "Utility",
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "label" to label,
      "unit" to unit,
      "defaultPrevious" to defaultPrevious,
      "enabled" to enabled,
      "required" to required,
      "category" to category,
    )
}

@Keep
@IgnoreExtraProperties
data class EquipmentDefinition(
  val id: String = "",
  val name: String = "",
  val code: String = "",
  val category: String = "GENERATOR",
  val supportsFuel: Boolean = false,
  val supportsHours: Boolean = true,
  val supportsLoad: Boolean = true,
  val supportsTemp: Boolean = true,
  val supportsPressure: Boolean = false,
  val supportsVoltage: Boolean = false,
  val supportsCurrent: Boolean = false,
  val enabled: Boolean = true,
  val required: Boolean = false,
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "name" to name,
      "code" to code,
      "category" to category,
      "supportsFuel" to supportsFuel,
      "supportsHours" to supportsHours,
      "supportsLoad" to supportsLoad,
      "supportsTemp" to supportsTemp,
      "supportsPressure" to supportsPressure,
      "supportsVoltage" to supportsVoltage,
      "supportsCurrent" to supportsCurrent,
      "enabled" to enabled,
      "required" to required,
    )
}

@Keep
@IgnoreExtraProperties
data class SectionTemplate(
  val id: String = "",
  val title: String = "",
  val sectionType: String = SectionType.EQUIPMENT_LIST.name,
  val category: String = "",
  val enabled: Boolean = true,
  val sortOrder: Long = 0L,
  val meters: List<MeterDefinition> = emptyList(),
  val equipmentItems: List<EquipmentDefinition> = emptyList(),
  val customFields: List<CustomFieldDefinition> = emptyList(),
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "title" to title,
      "sectionType" to sectionType,
      "category" to category,
      "enabled" to enabled,
      "sortOrder" to sortOrder,
      "meters" to meters.map { it.toMap() },
      "equipmentItems" to equipmentItems.map { it.toMap() },
      "customFields" to customFields.map { it.toMap() },
    )
}

@Keep
@IgnoreExtraProperties
data class TabTemplate(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val tabType: String = TabType.CUSTOM.name,
  val iconKey: String = "build",
  val sortOrder: Long = 0L,
  val enabled: Boolean = true,
  val sections: List<SectionTemplate> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(ownerUid: String): Map<String, Any> =
    mapOf(
      "userId" to ownerUid,
      "title" to title.take(80).ifBlank { "Untitled Tab" },
      "tabType" to tabType.take(50),
      "iconKey" to iconKey.take(50).ifBlank { "build" },
      "sortOrder" to sortOrder.coerceIn(0L, 500L),
      "enabled" to enabled,
      "sections" to sections.take(50).map { it.toMap() },
      "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  fun toUpdateMap(): Map<String, Any> =
    mapOf(
      "title" to title.take(80).ifBlank { "Untitled Tab" },
      "tabType" to tabType.take(50),
      "iconKey" to iconKey.take(50).ifBlank { "build" },
      "sortOrder" to sortOrder.coerceIn(0L, 500L),
      "enabled" to enabled,
      "sections" to sections.take(50).map { it.toMap() },
      "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class WorkspaceSettings(
  @DocumentId val id: String = "",
  val userId: String = "",
  val appName: String = "Paxar Unit-1",
  val unitName: String = "PAXAR UNIT-1",
  val companyName: String = "AVERY DENNISON",
  val slogan: String = "MAKING POSSIBLE™",
  val showWatermark: Boolean = true,
  val watermarkOpacity: Double = 0.08,
  val coverImageUri: String? = null,
  val coverScale: Double = 1.0,
  val coverOffsetY: Double = 0.0,
  val themePreset: String = ThemePreset.NAVY_INDUSTRIAL.name,
  val reportLayout: String = ReportLayoutStyle.EXECUTIVE_GRID.name,
  val lowDieselThresholdLiters: Double = 500.0,
  val notificationsEnabled: Boolean = true,
  val shiftOptions: List<String> = listOf("General", "A", "B", "C"),
  val reporterNames: List<String> = listOf("AD Robin Mia", "AD Mamun", "Shift Engineer"),
  val statusOptions: List<String> =
    listOf("Running", "Stop", "Standby", "Auto", "Manual", "Under Maintenance", "Fault"),
  val activityStatusOptions: List<String> =
    listOf("Completed", "In Progress", "Pending", "Follow-up Required"),
  val remarkCategories: List<String> =
    listOf(
      "General Remarks",
      "Equipment Faults",
      "Production Impact",
      "Pending Maintenance",
      "Safety Issues",
      "Important Instructions",
      "Next Shift Handover Notes",
    ),
  val equipmentCategories: List<String> =
    listOf("GENERATOR", "CHILLER", "COMPRESSOR", "ELECTRICAL", "UPS", "SOLAR", "WATER"),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(ownerUid: String): Map<String, Any> =
    mapOf(
      "userId" to ownerUid,
      "appName" to appName.take(100).ifBlank { "Paxar Unit-1" },
      "unitName" to unitName.take(100).ifBlank { "PAXAR UNIT-1" },
      "companyName" to companyName.take(100).ifBlank { "AVERY DENNISON" },
      "slogan" to slogan.take(100),
      "showWatermark" to showWatermark,
      "watermarkOpacity" to watermarkOpacity.coerceIn(0.0, 1.0),
      "coverImageUri" to coverImageUri?.take(500),
      "coverScale" to coverScale.coerceIn(0.3, 4.0),
      "coverOffsetY" to coverOffsetY.coerceIn(-2.0, 2.0),
      "themePreset" to themePreset.take(50),
      "reportLayout" to reportLayout.take(50),
      "lowDieselThresholdLiters" to lowDieselThresholdLiters.coerceIn(0.0, 1000000.0),
      "notificationsEnabled" to notificationsEnabled,
      "shiftOptions" to shiftOptions.take(30),
      "reporterNames" to reporterNames.take(60),
      "statusOptions" to statusOptions.take(30),
      "activityStatusOptions" to activityStatusOptions.take(30),
      "remarkCategories" to remarkCategories.take(30),
      "equipmentCategories" to equipmentCategories.take(50),
      "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>

  fun toUpdateMap(): Map<String, Any> =
    mapOf(
      "appName" to appName.take(100).ifBlank { "Paxar Unit-1" },
      "unitName" to unitName.take(100).ifBlank { "PAXAR UNIT-1" },
      "companyName" to companyName.take(100).ifBlank { "AVERY DENNISON" },
      "slogan" to slogan.take(100),
      "showWatermark" to showWatermark,
      "watermarkOpacity" to watermarkOpacity.coerceIn(0.0, 1.0),
      "coverImageUri" to coverImageUri?.take(500),
      "coverScale" to coverScale.coerceIn(0.3, 4.0),
      "coverOffsetY" to coverOffsetY.coerceIn(-2.0, 2.0),
      "themePreset" to themePreset.take(50),
      "reportLayout" to reportLayout.take(50),
      "lowDieselThresholdLiters" to lowDieselThresholdLiters.coerceIn(0.0, 1000000.0),
      "notificationsEnabled" to notificationsEnabled,
      "shiftOptions" to shiftOptions.take(30),
      "reporterNames" to reporterNames.take(60),
      "statusOptions" to statusOptions.take(30),
      "activityStatusOptions" to activityStatusOptions.take(30),
      "remarkCategories" to remarkCategories.take(30),
      "equipmentCategories" to equipmentCategories.take(50),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ReportCustomFieldValue(
  val fieldId: String = "",
  val label: String = "",
  val value: String = "",
  val unit: String = "",
) {
  fun toMap(): Map<String, Any> =
    mapOf("fieldId" to fieldId, "label" to label, "value" to value, "unit" to unit)
}

@Keep
@IgnoreExtraProperties
data class MeterReadingEntry(
  val meterId: String = "",
  val label: String = "",
  val unit: String = "",
  val previousReading: Double = 0.0,
  val currentReading: Double = 0.0,
  val consumption: Double = 0.0,
  val readingTime: String = "",
  val photoUri: String = "",
  val notes: String = "",
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "meterId" to meterId,
      "label" to label,
      "unit" to unit,
      "previousReading" to previousReading,
      "currentReading" to currentReading,
      "consumption" to consumption,
      "readingTime" to readingTime,
      "photoUri" to photoUri,
      "notes" to notes,
    )
}

@Keep
@IgnoreExtraProperties
data class EquipmentStatusEntry(
  val equipmentId: String = "",
  val category: String = "",
  val name: String = "",
  val code: String = "",
  val status: String = "Running",
  val fuelLevel: String = "",
  val runningHours: String = "",
  val currentLoad: String = "",
  val temperature: String = "",
  val pressure: String = "",
  val voltage: String = "",
  val current: String = "",
  val lastMaintenanceDate: String = "",
  val remarks: String = "",
  val photoUri: String = "",
  val customValues: Map<String, String> = emptyMap(),
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "equipmentId" to equipmentId,
      "category" to category,
      "name" to name,
      "code" to code,
      "status" to status,
      "fuelLevel" to fuelLevel,
      "runningHours" to runningHours,
      "currentLoad" to currentLoad,
      "temperature" to temperature,
      "pressure" to pressure,
      "voltage" to voltage,
      "current" to current,
      "lastMaintenanceDate" to lastMaintenanceDate,
      "remarks" to remarks,
      "photoUri" to photoUri,
      "customValues" to customValues,
    )
}

@Keep
@IgnoreExtraProperties
data class MaintenanceActivityEntry(
  val id: String = "",
  val equipmentName: String = "",
  val problemDescription: String = "",
  val activity: String = "",
  val rootCause: String = "",
  val actionTaken: String = "",
  val sparePartsUsed: String = "",
  val technicianName: String = "",
  val startTime: String = "",
  val endTime: String = "",
  val status: String = "Completed",
  val beforePhotoUri: String = "",
  val afterPhotoUri: String = "",
  val followUp: String = "",
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "equipmentName" to equipmentName,
      "problemDescription" to problemDescription,
      "activity" to activity,
      "rootCause" to rootCause,
      "actionTaken" to actionTaken,
      "sparePartsUsed" to sparePartsUsed,
      "technicianName" to technicianName,
      "startTime" to startTime,
      "endTime" to endTime,
      "status" to status,
      "beforePhotoUri" to beforePhotoUri,
      "afterPhotoUri" to afterPhotoUri,
      "followUp" to followUp,
    )
}

@Keep
@IgnoreExtraProperties
data class RemarkIssueEntry(
  val id: String = "",
  val category: String = "General Remarks",
  val priority: String = IssuePriority.MEDIUM.label,
  val timestamp: String = "",
  val description: String = "",
  val equipmentName: String = "",
  val resolved: Boolean = false,
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "category" to category,
      "priority" to priority,
      "timestamp" to timestamp,
      "description" to description,
      "equipmentName" to equipmentName,
      "resolved" to resolved,
    )
}

@Keep
@IgnoreExtraProperties
data class CustomSectionEntry(
  val sectionId: String = "",
  val tabTitle: String = "",
  val sectionTitle: String = "",
  val values: List<ReportCustomFieldValue> = emptyList(),
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "sectionId" to sectionId,
      "tabTitle" to tabTitle,
      "sectionTitle" to sectionTitle,
      "values" to values.map { it.toMap() },
    )
}

@Keep
@IgnoreExtraProperties
data class AttachmentEntry(
  val id: String = "",
  val equipmentId: String = "",
  val equipmentName: String = "",
  val date: String = "",
  val caption: String = "",
  val timestamp: String = "",
  val fileType: String = "IMAGE",
  val uri: String = "",
  val fileName: String = "",
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "id" to id,
      "equipmentId" to equipmentId,
      "equipmentName" to equipmentName,
      "date" to date,
      "caption" to caption,
      "timestamp" to timestamp,
      "fileType" to fileType,
      "uri" to uri,
      "fileName" to fileName,
    )
}

@Keep
@IgnoreExtraProperties
data class EditAuditEntry(
  val timestamp: String = "",
  val editor: String = "",
  val summary: String = "",
) {
  fun toMap(): Map<String, Any> =
    mapOf("timestamp" to timestamp, "editor" to editor, "summary" to summary)
}

@Keep
@IgnoreExtraProperties
data class MaintenanceReport(
  @DocumentId val id: String = "",
  val userId: String = "",
  val reportDate: String = "",
  val shift: String = "General",
  val preparedBy: String = "",
  val department: String = "Engineering & Maintenance",
  val dutyEngineer: String = "",
  val reportingTime: String = "",
  val approvedBy: String = "",
  val reportStatus: String = "DRAFT",
  val customInfoFields: List<ReportCustomFieldValue> = emptyList(),
  val meterReadings: List<MeterReadingEntry> = emptyList(),
  val equipmentStatuses: List<EquipmentStatusEntry> = emptyList(),
  val maintenanceActivities: List<MaintenanceActivityEntry> = emptyList(),
  val remarksAndIssues: List<RemarkIssueEntry> = emptyList(),
  val customSectionValues: List<CustomSectionEntry> = emptyList(),
  val attachments: List<AttachmentEntry> = emptyList(),
  val editHistory: List<EditAuditEntry> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(ownerUid: String): Map<String, Any> =
    mapOf(
      "userId" to ownerUid,
      "reportDate" to reportDate.take(30).ifBlank { "2026-12-03" },
      "shift" to shift.take(50).ifBlank { "General" },
      "preparedBy" to preparedBy.take(100),
      "department" to department.take(100),
      "dutyEngineer" to dutyEngineer.take(100),
      "reportingTime" to reportingTime.take(50),
      "approvedBy" to approvedBy.take(100),
      "reportStatus" to if (reportStatus == "FINALIZED") "FINALIZED" else "DRAFT",
      "customInfoFields" to customInfoFields.take(50).map { it.toMap() },
      "meterReadings" to meterReadings.take(100).map { it.toMap() },
      "equipmentStatuses" to equipmentStatuses.take(150).map { it.toMap() },
      "maintenanceActivities" to maintenanceActivities.take(150).map { it.toMap() },
      "remarksAndIssues" to remarksAndIssues.take(150).map { it.toMap() },
      "customSectionValues" to customSectionValues.take(150).map { it.toMap() },
      "attachments" to attachments.take(200).map { it.toMap() },
      "editHistory" to editHistory.take(100).map { it.toMap() },
      "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  fun toUpdateMap(): Map<String, Any> =
    mapOf(
      "reportDate" to reportDate.take(30).ifBlank { "2026-12-03" },
      "shift" to shift.take(50).ifBlank { "General" },
      "preparedBy" to preparedBy.take(100),
      "department" to department.take(100),
      "dutyEngineer" to dutyEngineer.take(100),
      "reportingTime" to reportingTime.take(50),
      "approvedBy" to approvedBy.take(100),
      "reportStatus" to if (reportStatus == "FINALIZED") "FINALIZED" else "DRAFT",
      "customInfoFields" to customInfoFields.take(50).map { it.toMap() },
      "meterReadings" to meterReadings.take(100).map { it.toMap() },
      "equipmentStatuses" to equipmentStatuses.take(150).map { it.toMap() },
      "maintenanceActivities" to maintenanceActivities.take(150).map { it.toMap() },
      "remarksAndIssues" to remarksAndIssues.take(150).map { it.toMap() },
      "customSectionValues" to customSectionValues.take(150).map { it.toMap() },
      "attachments" to attachments.take(200).map { it.toMap() },
      "editHistory" to editHistory.take(100).map { it.toMap() },
      "updatedAt" to FieldValue.serverTimestamp(),
    )
}
