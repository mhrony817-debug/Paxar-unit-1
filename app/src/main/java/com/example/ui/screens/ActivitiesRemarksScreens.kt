package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DefaultTemplates
import com.example.data.EquipmentStatusEntry
import com.example.data.IssuePriority
import com.example.data.MaintenanceActivityEntry
import com.example.data.MaintenanceReport
import com.example.data.RemarkIssueEntry
import com.example.data.SectionType
import com.example.data.TabTemplate
import com.example.data.WorkspaceSettings
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadgeChip
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun MaintenanceActivitiesTabScreen(
  report: MaintenanceReport,
  settings: WorkspaceSettings,
  onSaveActivity: (MaintenanceActivityEntry) -> Unit,
  onDeleteActivity: (String) -> Unit,
  onCopyPhoto: suspend (Uri) -> String?,
  onRequestCameraCapture: ((Uri) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingEntry by remember { mutableStateOf<MaintenanceActivityEntry?>(null) }
  val scope = rememberCoroutineScope()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Maintenance Activities", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Button(
          onClick = {
            editingEntry =
              MaintenanceActivityEntry(
                technicianName = report.dutyEngineer.ifBlank { report.preparedBy },
                startTime = DefaultTemplates.nowTimeString(),
                status = settings.activityStatusOptions.firstOrNull() ?: "Completed",
              )
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("add_activity_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Log Activity")
        }
      }
    }

    if (report.maintenanceActivities.isEmpty()) {
      item {
        SectionCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.Engineering, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Text("No maintenance activities logged today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
              "Tap 'Log Activity' to record problem, root cause, action taken, spare parts, and before/after photos.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(report.maintenanceActivities, key = { it.id }) { act ->
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(act.equipmentName.ifBlank { "General Equipment" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  "${act.startTime} - ${act.endTime.ifBlank { "Ongoing" }} • Tech: ${act.technicianName.ifBlank { "—" }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadgeChip(act.status)
            }

            if (act.problemDescription.isNotBlank()) {
              Text("Problem: ${act.problemDescription}", style = MaterialTheme.typography.bodyMedium)
            }
            if (act.activity.isNotBlank()) {
              Text("Activity: ${act.activity}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            if (act.rootCause.isNotBlank()) {
              Text("Root Cause: ${act.rootCause}", style = MaterialTheme.typography.bodySmall)
            }
            if (act.actionTaken.isNotBlank()) {
              Text("Action Taken: ${act.actionTaken}", style = MaterialTheme.typography.bodySmall)
            }
            if (act.sparePartsUsed.isNotBlank()) {
              Text("Spare Parts: ${act.sparePartsUsed}", style = MaterialTheme.typography.bodySmall)
            }
            if (act.followUp.isNotBlank()) {
              Text("Follow-up: ${act.followUp}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }

            if (act.beforePhotoUri.isNotBlank() || act.afterPhotoUri.isNotBlank()) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (act.beforePhotoUri.isNotBlank()) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Before", style = MaterialTheme.typography.labelSmall)
                    AsyncImage(
                      model = File(act.beforePhotoUri),
                      contentDescription = "Before maintenance",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(10.dp)),
                    )
                  }
                }
                if (act.afterPhotoUri.isNotBlank()) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("After", style = MaterialTheme.typography.labelSmall)
                    AsyncImage(
                      model = File(act.afterPhotoUri),
                      contentDescription = "After maintenance",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(10.dp)),
                    )
                  }
                }
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              IconButton(onClick = { editingEntry = act }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit activity")
              }
              IconButton(onClick = { onDeleteActivity(act.id) }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete activity", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }

  editingEntry?.let { initial ->
    ActivityEditorDialog(
      initial = initial,
      equipmentNames = report.equipmentStatuses.map { it.name }.distinct(),
      statusOptions = settings.activityStatusOptions,
      onCopyPhoto = { uri, onDone -> scope.launch { onCopyPhoto(uri)?.let(onDone) } },
      onRequestCamera = { onDone ->
        onRequestCameraCapture { uri -> scope.launch { onCopyPhoto(uri)?.let(onDone) } }
      },
      onDismiss = { editingEntry = null },
      onSave = {
        onSaveActivity(it)
        editingEntry = null
      },
    )
  }
}

@Composable
private fun ActivityEditorDialog(
  initial: MaintenanceActivityEntry,
  equipmentNames: List<String>,
  statusOptions: List<String>,
  onCopyPhoto: (Uri, (String) -> Unit) -> Unit,
  onRequestCamera: ((String) -> Unit) -> Unit,
  onDismiss: () -> Unit,
  onSave: (MaintenanceActivityEntry) -> Unit,
) {
  var entry by remember { mutableStateOf(initial) }
  var showEquipMenu by remember { mutableStateOf(false) }
  var showStatusMenu by remember { mutableStateOf(false) }
  var pickingBefore by remember { mutableStateOf(true) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onCopyPhoto(uri) { path ->
          entry = if (pickingBefore) entry.copy(beforePhotoUri = path) else entry.copy(afterPhotoUri = path)
        }
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial.id.isBlank()) "Log Maintenance Activity" else "Edit Activity") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        item {
          Box {
            OutlinedTextField(
              value = entry.equipmentName,
              onValueChange = { entry = entry.copy(equipmentName = it) },
              label = { Text("Equipment Name *") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
              trailingIcon = {
                Text(
                  "Pick",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.clickable { showEquipMenu = true }.padding(end = 8.dp),
                )
              },
            )
            DropdownMenu(expanded = showEquipMenu, onDismissRequest = { showEquipMenu = false }) {
              equipmentNames.forEach { name ->
                DropdownMenuItem(
                  text = { Text(name) },
                  onClick = {
                    entry = entry.copy(equipmentName = name)
                    showEquipMenu = false
                  },
                )
              }
            }
          }
        }
        item {
          OutlinedTextField(
            value = entry.problemDescription,
            onValueChange = { entry = entry.copy(problemDescription = it) },
            label = { Text("Problem Description") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = entry.activity,
            onValueChange = { entry = entry.copy(activity = it) },
            label = { Text("Maintenance Activity *") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = entry.rootCause,
            onValueChange = { entry = entry.copy(rootCause = it) },
            label = { Text("Root Cause") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = entry.actionTaken,
            onValueChange = { entry = entry.copy(actionTaken = it) },
            label = { Text("Action Taken") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = entry.sparePartsUsed,
            onValueChange = { entry = entry.copy(sparePartsUsed = it) },
            label = { Text("Spare Parts Used") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          OutlinedTextField(
            value = entry.technicianName,
            onValueChange = { entry = entry.copy(technicianName = it) },
            label = { Text("Technician Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = entry.startTime,
              onValueChange = { entry = entry.copy(startTime = it) },
              label = { Text("Start Time") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = entry.endTime,
              onValueChange = { entry = entry.copy(endTime = it) },
              label = { Text("End Time") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
        item {
          Box {
            OutlinedTextField(
              value = entry.status,
              onValueChange = {},
              readOnly = true,
              label = { Text("Maintenance Status") },
              modifier = Modifier.fillMaxWidth().clickable { showStatusMenu = true },
            )
            DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
              statusOptions.forEach { st ->
                DropdownMenuItem(
                  text = { Text(st) },
                  onClick = {
                    entry = entry.copy(status = st)
                    showStatusMenu = false
                  },
                )
              }
            }
          }
        }
        item {
          OutlinedTextField(
            value = entry.followUp,
            onValueChange = { entry = entry.copy(followUp = it) },
            label = { Text("Follow-up Requirements") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                pickingBefore = true
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (entry.beforePhotoUri.isBlank()) "Before Photo" else "Before ✓")
            }
            OutlinedButton(
              onClick = {
                onRequestCamera { path -> entry = entry.copy(afterPhotoUri = path) }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (entry.afterPhotoUri.isBlank()) "After Cam" else "After ✓")
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(entry) },
        enabled = entry.equipmentName.isNotBlank() || entry.activity.isNotBlank(),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun RemarksIssuesTabScreen(
  report: MaintenanceReport,
  settings: WorkspaceSettings,
  onSaveRemark: (RemarkIssueEntry) -> Unit,
  onDeleteRemark: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingRemark by remember { mutableStateOf<RemarkIssueEntry?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Remarks & Issues", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Button(
          onClick = {
            editingRemark =
              RemarkIssueEntry(
                category = settings.remarkCategories.firstOrNull() ?: "General Remarks",
                priority = IssuePriority.MEDIUM.label,
                timestamp = DefaultTemplates.nowDateTimeString(),
              )
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("add_remark_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Note")
        }
      }
    }

    if (report.remarksAndIssues.isEmpty()) {
      item {
        SectionCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Text("No remarks or handover notes yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
              "Log equipment faults, safety issues, pending work, or next-shift handover instructions.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(report.remarksAndIssues, key = { it.id }) { item ->
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(item.category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  buildString {
                    append(item.timestamp)
                    if (item.equipmentName.isNotBlank()) append(" • ${item.equipmentName}")
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadgeChip(if (item.resolved) "Completed" else item.priority)
            }

            Text(item.description, style = MaterialTheme.typography.bodyLarge)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onSaveRemark(item.copy(resolved = !item.resolved)) },
              ) {
                Checkbox(
                  checked = item.resolved,
                  onCheckedChange = { onSaveRemark(item.copy(resolved = it)) },
                )
                Text("Mark Resolved", style = MaterialTheme.typography.bodyMedium)
              }
              Row {
                IconButton(onClick = { editingRemark = item }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit remark")
                }
                IconButton(onClick = { onDeleteRemark(item.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete remark", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  editingRemark?.let { initial ->
    RemarkEditorDialog(
      initial = initial,
      categories = settings.remarkCategories,
      equipmentNames = report.equipmentStatuses.map { it.name }.distinct(),
      onDismiss = { editingRemark = null },
      onSave = {
        onSaveRemark(it)
        editingRemark = null
      },
    )
  }
}

@Composable
private fun RemarkEditorDialog(
  initial: RemarkIssueEntry,
  categories: List<String>,
  equipmentNames: List<String>,
  onDismiss: () -> Unit,
  onSave: (RemarkIssueEntry) -> Unit,
) {
  var entry by remember { mutableStateOf(initial) }
  var showCatMenu by remember { mutableStateOf(false) }
  var showPrioMenu by remember { mutableStateOf(false) }
  var showEqMenu by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial.id.isBlank()) "Add Remark / Handover Note" else "Edit Remark") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box {
          OutlinedTextField(
            value = entry.category,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            modifier = Modifier.fillMaxWidth().clickable { showCatMenu = true },
          )
          DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
            categories.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat) },
                onClick = {
                  entry = entry.copy(category = cat)
                  showCatMenu = false
                },
              )
            }
          }
        }
        Box {
          OutlinedTextField(
            value = entry.priority,
            onValueChange = {},
            readOnly = true,
            label = { Text("Priority") },
            modifier = Modifier.fillMaxWidth().clickable { showPrioMenu = true },
          )
          DropdownMenu(expanded = showPrioMenu, onDismissRequest = { showPrioMenu = false }) {
            IssuePriority.entries.forEach { prio ->
              DropdownMenuItem(
                text = { Text(prio.label) },
                onClick = {
                  entry = entry.copy(priority = prio.label)
                  showPrioMenu = false
                },
              )
            }
          }
        }
        Box {
          OutlinedTextField(
            value = entry.equipmentName,
            onValueChange = { entry = entry.copy(equipmentName = it) },
            label = { Text("Equipment (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
              Text(
                "Pick",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { showEqMenu = true }.padding(end = 8.dp),
              )
            },
          )
          DropdownMenu(expanded = showEqMenu, onDismissRequest = { showEqMenu = false }) {
            equipmentNames.forEach { name ->
              DropdownMenuItem(
                text = { Text(name) },
                onClick = {
                  entry = entry.copy(equipmentName = name)
                  showEqMenu = false
                },
              )
            }
          }
        }
        OutlinedTextField(
          value = entry.description,
          onValueChange = { entry = entry.copy(description = it) },
          label = { Text("Description / Instructions *") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(entry) }, enabled = entry.description.isNotBlank()) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun CustomTabScreen(
  tab: TabTemplate,
  report: MaintenanceReport,
  settings: WorkspaceSettings,
  formatNum: (Double) -> String,
  onUpdateMeter: (meterId: String, prevText: String?, currText: String?, time: String?, notes: String?) -> Unit,
  onUpdateEquipment: (equipmentId: String, (EquipmentStatusEntry) -> EquipmentStatusEntry) -> Unit,
  onUpdateCustomSectionField: (sectionId: String, fieldId: String, value: String) -> Unit,
  onManageSections: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sections = tab.sections.filter { it.enabled }.sortedBy { it.sortOrder }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(tab.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onManageSections, shape = RoundedCornerShape(10.dp)) {
          Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Configure")
        }
      }
    }

    if (sections.isEmpty()) {
      item {
        SectionCard {
          Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Empty Custom Tab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Tap 'Configure' to add sections, custom input fields, meters, or equipment to '${tab.title}'.")
          }
        }
      }
    } else {
      items(sections, key = { it.id }) { sec ->
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(sec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            when (SectionType.fromRaw(sec.sectionType)) {
              SectionType.METER_GROUP -> {
                sec.meters.filter { it.enabled }.forEach { m ->
                  val entry = report.meterReadings.firstOrNull { it.meterId == m.id }
                  var curr by remember(m.id, entry?.currentReading) {
                    mutableStateOf(if ((entry?.currentReading ?: 0.0) == 0.0) "" else formatNum(entry?.currentReading ?: 0.0))
                  }
                  OutlinedTextField(
                    value = curr,
                    onValueChange = {
                      curr = it
                      onUpdateMeter(m.id, null, it, DefaultTemplates.nowTimeString(), null)
                    },
                    label = { Text("${m.label} (${m.unit}) • Prev ${formatNum(entry?.previousReading ?: m.defaultPrevious)}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
              SectionType.EQUIPMENT_LIST -> {
                sec.equipmentItems.filter { it.enabled }.forEach { eq ->
                  val st = report.equipmentStatuses.firstOrNull { it.equipmentId == eq.id }?.status ?: "Running"
                  var expanded by remember { mutableStateOf(false) }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(eq.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Box {
                      StatusBadgeChip(status = st, onClick = { expanded = true })
                      DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        settings.statusOptions.forEach { opt ->
                          DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                              onUpdateEquipment(eq.id) { it.copy(status = opt) }
                              expanded = false
                            },
                          )
                        }
                      }
                    }
                  }
                }
              }
              else -> {
                val savedSec = report.customSectionValues.firstOrNull { it.sectionId == sec.id }
                sec.customFields.forEach { field ->
                  val v = savedSec?.values?.firstOrNull { it.fieldId == field.id }?.value ?: field.defaultValue
                  DynamicFieldInput(
                    definition = field,
                    value = v,
                    onValueChange = { onUpdateCustomSectionField(sec.id, field.id, it) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
