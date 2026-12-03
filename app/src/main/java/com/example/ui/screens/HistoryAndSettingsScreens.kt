package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AttachmentEntry
import com.example.data.MaintenanceReport
import com.example.data.ReportLayoutStyle
import com.example.data.ThemePreset
import com.example.data.WorkspaceSettings
import com.example.ui.MainUiState
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadgeChip
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportHistoryTabScreen(
  reports: List<MaintenanceReport>,
  settings: WorkspaceSettings,
  onOpenReport: (MaintenanceReport) -> Unit,
  onDuplicateReport: (MaintenanceReport) -> Unit,
  onPreviewReport: (MaintenanceReport) -> Unit,
  onDownloadPdf: (MaintenanceReport) -> Unit,
  onShareWhatsApp: (MaintenanceReport) -> Unit,
  onDeleteReport: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedShift by remember { mutableStateOf("All") }
  var selectedEquipment by remember { mutableStateOf("All") }
  var deleteTarget by remember { mutableStateOf<MaintenanceReport?>(null) }
  var auditTarget by remember { mutableStateOf<MaintenanceReport?>(null) }

  val allEquipmentNames =
    remember(reports) {
      listOf("All") + reports.flatMap { r -> r.equipmentStatuses.map { it.name } }.distinct().sorted()
    }

  val filtered =
    remember(reports, searchQuery, selectedShift, selectedEquipment) {
      reports.filter { r ->
        val matchesQuery =
          searchQuery.isBlank() ||
            r.reportDate.contains(searchQuery, true) ||
            r.preparedBy.contains(searchQuery, true) ||
            r.dutyEngineer.contains(searchQuery, true) ||
            r.shift.contains(searchQuery, true)
        val matchesShift = selectedShift == "All" || r.shift.equals(selectedShift, true)
        val matchesEquip =
          selectedEquipment == "All" || r.equipmentStatuses.any { it.name == selectedEquipment }
        matchesQuery && matchesShift && matchesEquip
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Report History (${filtered.size})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        label = { Text("Search by date (YYYY-MM-DD), reporter, or shift") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
      )
    }

    item {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        (listOf("All") + settings.shiftOptions).forEach { sh ->
          FilterChip(
            selected = selectedShift == sh,
            onClick = { selectedShift = sh },
            label = { Text(sh, style = MaterialTheme.typography.labelSmall) },
          )
        }
      }
    }

    if (allEquipmentNames.size > 1) {
      item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          allEquipmentNames.take(8).forEach { eq ->
            FilterChip(
              selected = selectedEquipment == eq,
              onClick = { selectedEquipment = eq },
              label = { Text(eq, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        SectionCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(44.dp))
            Text("No matching reports found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Save a daily report or adjust your date/shift/equipment filters.")
          }
        }
      }
    } else {
      items(filtered, key = { it.id }) { rep ->
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${rep.reportDate}  •  Shift ${rep.shift}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Prepared by: ${rep.preparedBy.ifBlank { "—" }} • ${rep.reportingTime}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadgeChip(rep.reportStatus)
            }

            Text(
              text = "${rep.meterReadings.size} meters • ${rep.equipmentStatuses.size} equipment • ${rep.maintenanceActivities.size} activities • ${rep.remarksAndIssues.size} remarks",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(onClick = { onOpenReport(rep) }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit")
              }
              OutlinedButton(onClick = { onDuplicateReport(rep) }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Duplicate")
              }
              OutlinedButton(onClick = { onPreviewReport(rep) }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Preview")
              }
              OutlinedButton(onClick = { onDownloadPdf(rep) }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("PDF")
              }
              Button(
                onClick = { onShareWhatsApp(rep) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("WhatsApp")
              }
              TextButton(onClick = { auditTarget = rep }) {
                Text("Audit (${rep.editHistory.size})")
              }
              IconButton(onClick = { deleteTarget = rep }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete report", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }

  deleteTarget?.let { rep ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete Saved Report?") },
      text = { Text("Permanently delete report ${rep.reportDate} (Shift ${rep.shift})?") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteReport(rep.id)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }

  auditTarget?.let { rep ->
    AlertDialog(
      onDismissRequest = { auditTarget = null },
      title = { Text("Edit Audit Trail") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (rep.editHistory.isEmpty()) {
            Text("No edit history recorded.")
          } else {
            rep.editHistory.forEach { eh ->
              Column {
                Text("${eh.timestamp} • ${eh.editor}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(eh.summary, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { auditTarget = null }) { Text("Close") } },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBackupTabScreen(
  uiState: MainUiState,
  onUpdateSettings: ((WorkspaceSettings) -> WorkspaceSettings) -> Unit,
  onPickCoverImage: (Uri) -> Unit,
  onResetCoverImage: () -> Unit,
  onOpenManageSections: () -> Unit,
  onSyncNow: () -> Unit,
  onCopyAppLink: () -> Unit,
  onShareAppLink: () -> Unit,
  onExportBackup: () -> Unit,
  onRestoreBackupUri: (Uri) -> Unit,
  onAddAttachment: (equipmentId: String, equipmentName: String, caption: String, fileType: String, Uri) -> Unit,
  onDeleteAttachment: (String) -> Unit,
  onRequestCameraCapture: ((Uri) -> Unit) -> Unit,
  onConnectCloudSync: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val settings = uiState.settings
  var galleryFilterEquip by remember { mutableStateOf("All") }
  var newShiftText by remember { mutableStateOf("") }
  var newReporterText by remember { mutableStateOf("") }
  var attachCaption by remember { mutableStateOf("") }
  var attachEquipment by remember { mutableStateOf("General Plant") }
  var previewAttachment by remember { mutableStateOf<AttachmentEntry?>(null) }

  val coverPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) onPickCoverImage(uri)
    }

  val multiPhotoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
      uris.forEach { uri ->
        onAddAttachment(attachEquipment, attachEquipment, attachCaption, "IMAGE", uri)
      }
    }

  val docPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onAddAttachment(attachEquipment, attachEquipment, attachCaption, "PDF", uri)
      }
    }

  val restorePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onRestoreBackupUri(uri)
    }

  val equipmentChoices = remember(uiState.draftReport.equipmentStatuses) {
    listOf("All", "General Plant") + uiState.draftReport.equipmentStatuses.map { it.name }.distinct()
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text("Settings, Media & Backup", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }

    // Dynamic Tabs & Sections shortcut
    item {
      SectionCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Dynamic Tabs, Equipment & Fields", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "Add, rename, reorder, enable/disable, or delete tabs, sections, equipment, meters, and custom fields.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onOpenManageSections,
            modifier = Modifier.fillMaxWidth().testTag("settings_manage_sections_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Manage Sections Studio")
          }
        }
      }
    }

    // Company Branding, Watermark & Cover Image
    item {
      SectionCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Brand Identity, Watermark & Cover Image", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = settings.appName,
            onValueChange = { v -> onUpdateSettings { it.copy(appName = v) } },
            label = { Text("Application Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = settings.unitName,
              onValueChange = { v -> onUpdateSettings { it.copy(unitName = v) } },
              label = { Text("Unit Name") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = settings.companyName,
              onValueChange = { v -> onUpdateSettings { it.copy(companyName = v) } },
              label = { Text("Company") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          OutlinedTextField(
            value = settings.slogan,
            onValueChange = { v -> onUpdateSettings { it.copy(slogan = v) } },
            label = { Text("Brand Slogan") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Show Avery Dennison Watermark")
            Switch(
              checked = settings.showWatermark,
              onCheckedChange = { checked -> onUpdateSettings { it.copy(showWatermark = checked) } },
            )
          }
          if (settings.showWatermark) {
            Text("Watermark Opacity: ${(settings.watermarkOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
            Slider(
              value = settings.watermarkOpacity.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(watermarkOpacity = v.toDouble()) } },
              valueRange = 0.03f..0.25f,
            )
          }

          HorizontalDivider()
          Text("Dashboard Cover Image", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
              modifier = Modifier.weight(1f),
            ) {
              Text("Upload / Replace")
            }
            OutlinedButton(onClick = onResetCoverImage, modifier = Modifier.weight(1f)) {
              Text("Default Banner")
            }
          }
          Text("Cover Zoom (${String.format("%.2fx", settings.coverScale)})", style = MaterialTheme.typography.bodySmall)
          Slider(
            value = settings.coverScale.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(coverScale = v.toDouble()) } },
            valueRange = 0.7f..2.0f,
          )
          Text("Cover Vertical Position (${String.format("%.2f", settings.coverOffsetY)})", style = MaterialTheme.typography.bodySmall)
          Slider(
            value = settings.coverOffsetY.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(coverOffsetY = v.toDouble()) } },
            valueRange = -1.0f..1.0f,
          )
        }
      }
    }

    // Theme, Report Layout, Alerts & Dropdown Presets
    item {
      SectionCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Theme, Layout & Thresholds", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

          Text("Color Theme", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ThemePreset.entries.forEach { preset ->
              FilterChip(
                selected = settings.themePreset == preset.name,
                onClick = { onUpdateSettings { it.copy(themePreset = preset.name) } },
                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          Text("Report Layout Style", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReportLayoutStyle.entries.forEach { layout ->
              FilterChip(
                selected = settings.reportLayout == layout.name,
                onClick = { onUpdateSettings { it.copy(reportLayout = layout.name) } },
                label = { Text(layout.label, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          var thresholdText by remember(settings.lowDieselThresholdLiters) {
            mutableStateOf(settings.lowDieselThresholdLiters.toInt().toString())
          }
          OutlinedTextField(
            value = thresholdText,
            onValueChange = { txt ->
              thresholdText = txt
              txt.toDoubleOrNull()?.let { v -> onUpdateSettings { it.copy(lowDieselThresholdLiters = v) } }
            },
            label = { Text("Low Diesel Stock Warning Threshold (Liters)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Enable Smart Fault & Stock Alerts")
            Switch(
              checked = settings.notificationsEnabled,
              onCheckedChange = { en -> onUpdateSettings { it.copy(notificationsEnabled = en) } },
            )
          }

          HorizontalDivider()
          Text("Shift Options", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            settings.shiftOptions.forEach { sh ->
              FilterChip(
                selected = false,
                onClick = {
                  if (settings.shiftOptions.size > 1) {
                    onUpdateSettings { it.copy(shiftOptions = it.shiftOptions.filterNot { x -> x == sh }) }
                  }
                },
                label = { Text("$sh ✕", style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = newShiftText,
              onValueChange = { newShiftText = it },
              label = { Text("Add Shift Name") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                if (newShiftText.isNotBlank()) {
                  onUpdateSettings { it.copy(shiftOptions = (it.shiftOptions + newShiftText.trim()).distinct()) }
                  newShiftText = ""
                }
              },
            ) { Text("Add") }
          }

          Text("Reporter / Engineer Presets", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            settings.reporterNames.forEach { rep ->
              FilterChip(
                selected = false,
                onClick = { onUpdateSettings { it.copy(reporterNames = it.reporterNames.filterNot { x -> x == rep }) } },
                label = { Text("$rep ✕", style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = newReporterText,
              onValueChange = { newReporterText = it },
              label = { Text("Add Reporter Name") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                if (newReporterText.isNotBlank()) {
                  onUpdateSettings { it.copy(reporterNames = (it.reporterNames + newReporterText.trim()).distinct()) }
                  newReporterText = ""
                }
              },
            ) { Text("Add") }
          }
        }
      }
    }

    // Photo & Document Management Gallery
    item {
      SectionCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Photo & Document Gallery (${uiState.draftReport.attachments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = attachCaption,
            onValueChange = { attachCaption = it },
            label = { Text("Caption for new photo / document") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            equipmentChoices.drop(1).take(6).forEach { eq ->
              FilterChip(
                selected = attachEquipment == eq,
                onClick = { attachEquipment = eq },
                label = { Text(eq, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                onRequestCameraCapture { uri ->
                  onAddAttachment(attachEquipment, attachEquipment, attachCaption, "IMAGE", uri)
                }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Camera")
            }
            OutlinedButton(
              onClick = { multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Photos")
            }
            OutlinedButton(
              onClick = { docPicker.launch(arrayOf("application/pdf", "*/*")) },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("PDF/Doc")
            }
          }

          // Filter by equipment gallery
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            equipmentChoices.take(7).forEach { eq ->
              FilterChip(
                selected = galleryFilterEquip == eq,
                onClick = { galleryFilterEquip = eq },
                label = { Text(eq, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          val visibleAttachments =
            uiState.draftReport.attachments.filter {
              galleryFilterEquip == "All" || it.equipmentName == galleryFilterEquip
            }
          if (visibleAttachments.isEmpty()) {
            Text("No attachments for this filter.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            visibleAttachments.forEach { att ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().clickable { previewAttachment = att },
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  if (att.fileType == "IMAGE") {
                    AsyncImage(
                      model = File(att.uri),
                      contentDescription = att.caption,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)),
                    )
                  } else {
                    Box(
                      modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(att.caption, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${att.equipmentName} • ${att.timestamp}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  IconButton(onClick = { onDeleteAttachment(att.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete attachment", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Cloud Sync, Email Account, App Link & Backup
    item {
      SectionCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Email Cloud Sync, App Link & Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (uiState.isCloudConnected) uiState.userDisplayName.ifBlank { "Google Cloud User" }
                    else "Local Device Mode (No Email)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (uiState.isCloudConnected) "Synced Email: ${uiState.userEmail.ifBlank { "Signed in with Google" }}"
                    else "All data saves directly on this phone. No sign-up or email ID required.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          Text(
            if (uiState.isCloudConnected) {
              "Status: ${if (uiState.isOnline) "Online" else "Offline"} • Pending Sync: ${uiState.pendingSyncCount}"
            } else {
              "Storage: Local Offline Database + JSON Backup"
            },
            style = MaterialTheme.typography.bodyMedium,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.isCloudConnected) {
              Button(
                onClick = onSyncNow,
                enabled = !uiState.isSyncing,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sync Now")
              }
            } else {
              Button(
                onClick = onConnectCloudSync,
                modifier = Modifier.weight(1f).testTag("settings_connect_cloud_btn"),
              ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Cloud Sync")
              }
            }
            OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Export JSON")
            }
          }
          OutlinedButton(
            onClick = { restorePicker.launch(arrayOf("application/json", "*/*")) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restore From Backup JSON")
          }
          HorizontalDivider()
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Direct App Launch Links", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          }
          Text(
            text = "Web/App Link: https://ais-pre-htihbbbusozgsfkpyzfivu-628763717986.asia-northeast1.run.app\nDeep Link: paxar://unit1",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCopyAppLink, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Copy Link")
            }
            Button(onClick = onShareAppLink, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Share Link")
            }
          }
          if (uiState.isCloudConnected) {
            OutlinedButton(
              onClick = onSignOut,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
              modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
            ) {
              Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Switch to Local Mode / Change Email")
            }
          }
        }
      }
    }
  }

  previewAttachment?.let { att ->
    AlertDialog(
      onDismissRequest = { previewAttachment = null },
      title = { Text(att.caption) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${att.equipmentName} • ${att.timestamp}", style = MaterialTheme.typography.labelSmall)
          if (att.fileType == "IMAGE") {
            AsyncImage(
              model = File(att.uri),
              contentDescription = att.caption,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp)),
            )
          } else {
            Text("Document: ${att.fileName}")
          }
        }
      },
      confirmButton = { TextButton(onClick = { previewAttachment = null }) { Text("Close") } },
    )
  }
}
