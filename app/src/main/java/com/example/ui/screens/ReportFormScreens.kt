package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CustomFieldDefinition
import com.example.data.DefaultTemplates
import com.example.data.EquipmentDefinition
import com.example.data.EquipmentStatusEntry
import com.example.data.FieldType
import com.example.data.MaintenanceReport
import com.example.data.MeterReadingEntry
import com.example.data.SectionTemplate
import com.example.data.TabTemplate
import com.example.data.WorkspaceSettings
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadgeChip
import com.example.ui.theme.StatusGreenFg
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportInfoTabScreen(
  report: MaintenanceReport,
  settings: WorkspaceSettings,
  tab: TabTemplate,
  onUpdateInfo: (
    reportDate: String?,
    shift: String?,
    preparedBy: String?,
    department: String?,
    dutyEngineer: String?,
    reportingTime: String?,
    approvedBy: String?,
  ) -> Unit,
  onUpdateCustomField: (fieldId: String, value: String) -> Unit,
  onManageSections: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showShiftMenu by remember { mutableStateOf(false) }
  var showCustomShiftInput by remember { mutableStateOf(false) }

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
        Text(tab.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onManageSections, shape = RoundedCornerShape(10.dp)) {
          Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Fields")
        }
      }
    }

    item {
      SectionCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = report.reportDate,
              onValueChange = { onUpdateInfo(it, null, null, null, null, null, null) },
              label = { Text("Report Date") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("report_date_input"),
            )
            Box(modifier = Modifier.weight(1f)) {
              OutlinedTextField(
                value = report.shift,
                onValueChange = { onUpdateInfo(null, it, null, null, null, null, null) },
                label = { Text("Shift") },
                singleLine = true,
                readOnly = !showCustomShiftInput,
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clickable { if (!showCustomShiftInput) showShiftMenu = true }
                    .testTag("shift_input"),
                trailingIcon = {
                  Text(
                    "Pick",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { showShiftMenu = true }.padding(end = 8.dp),
                  )
                },
              )
              DropdownMenu(expanded = showShiftMenu, onDismissRequest = { showShiftMenu = false }) {
                settings.shiftOptions.forEach { option ->
                  DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                      showCustomShiftInput = false
                      onUpdateInfo(null, option, null, null, null, null, null)
                      showShiftMenu = false
                    },
                  )
                }
                DropdownMenuItem(
                  text = { Text("Custom Shift…") },
                  onClick = {
                    showCustomShiftInput = true
                    showShiftMenu = false
                  },
                )
              }
            }
          }

          OutlinedTextField(
            value = report.preparedBy,
            onValueChange = { onUpdateInfo(null, null, it, null, null, null, null) },
            label = { Text("Prepared By *") },
            placeholder = { Text("Enter engineer or technician name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("prepared_by_input"),
          )

          if (settings.reporterNames.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              settings.reporterNames.forEach { preset ->
                FilterChip(
                  selected = report.preparedBy == preset,
                  onClick = { onUpdateInfo(null, null, preset, null, null, null, null) },
                  label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
          }

          OutlinedTextField(
            value = report.department,
            onValueChange = { onUpdateInfo(null, null, null, it, null, null, null) },
            label = { Text("Department") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = report.dutyEngineer,
              onValueChange = { onUpdateInfo(null, null, null, null, it, null, null) },
              label = { Text("Duty Engineer / Tech") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = report.reportingTime,
              onValueChange = { onUpdateInfo(null, null, null, null, null, it, null) },
              label = { Text("Reporting Time") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }

          OutlinedTextField(
            value = report.approvedBy,
            onValueChange = { onUpdateInfo(null, null, null, null, null, null, it) },
            label = { Text("Approved By (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    // Dynamic custom fields configured under Report Information sections
    val allFields = tab.sections.filter { it.enabled }.flatMap { it.customFields }
    if (allFields.isNotEmpty()) {
      item {
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Custom Report Fields", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            allFields.forEach { fieldDef ->
              val currentVal = report.customInfoFields.firstOrNull { it.fieldId == fieldDef.id }?.value ?: fieldDef.defaultValue
              DynamicFieldInput(
                definition = fieldDef,
                value = currentVal,
                onValueChange = { onUpdateCustomField(fieldDef.id, it) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun MeterReadingsTabScreen(
  report: MaintenanceReport,
  previousReport: MaintenanceReport?,
  tab: TabTemplate,
  formatNum: (Double) -> String,
  onUpdateMeter: (meterId: String, prevText: String?, currText: String?, time: String?, notes: String?) -> Unit,
  onAttachPhoto: (meterId: String, uri: Uri) -> Unit,
  onRequestCameraCapture: (onCaptured: (Uri) -> Unit) -> Unit,
  onManageSections: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var pendingPhotoMeterId by remember { mutableStateOf<String?>(null) }
  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val mId = pendingPhotoMeterId
      if (uri != null && mId != null) onAttachPhoto(mId, uri)
      pendingPhotoMeterId = null
    }

  val prevMap = remember(previousReport) { previousReport?.meterReadings?.associateBy { it.meterId }.orEmpty() }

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
        Text(tab.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onManageSections, shape = RoundedCornerShape(10.dp)) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Meter")
        }
      }
    }

    if (report.meterReadings.isEmpty()) {
      item {
        SectionCard {
          Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(8.dp))
            Text("No meters configured yet. Tap 'Add Meter' to add utility meters.")
          }
        }
      }
    } else {
      items(report.meterReadings, key = { it.meterId }) { meter ->
        MeterCard(
          meter = meter,
          historicalPrev = prevMap[meter.meterId],
          formatNum = formatNum,
          onUpdate = { prev, curr, time, notes -> onUpdateMeter(meter.meterId, prev, curr, time, notes) },
          onPickGallery = {
            pendingPhotoMeterId = meter.meterId
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          onCaptureCamera = {
            onRequestCameraCapture { uri -> onAttachPhoto(meter.meterId, uri) }
          },
        )
      }
    }
  }
}

@Composable
private fun MeterCard(
  meter: MeterReadingEntry,
  historicalPrev: MeterReadingEntry?,
  formatNum: (Double) -> String,
  onUpdate: (prev: String?, curr: String?, time: String?, notes: String?) -> Unit,
  onPickGallery: () -> Unit,
  onCaptureCamera: () -> Unit,
) {
  var prevText by remember(meter.meterId, meter.previousReading) {
    mutableStateOf(if (meter.previousReading == 0.0) "" else formatNum(meter.previousReading))
  }
  var currText by remember(meter.meterId, meter.currentReading) {
    mutableStateOf(if (meter.currentReading == 0.0) "" else formatNum(meter.currentReading))
  }

  SectionCard {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("${meter.label} (${meter.unit})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "Reading time: ${meter.readingTime.ifBlank { DefaultTemplates.nowTimeString() }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = "Usage: ${formatNum(meter.consumption)} ${meter.unit}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      if (historicalPrev != null) {
        Text(
          text = "Last saved reading: ${formatNum(historicalPrev.currentReading)} ${meter.unit} (Usage: ${formatNum(historicalPrev.consumption)} ${meter.unit})",
          style = MaterialTheme.typography.labelSmall,
          color = StatusGreenFg,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = prevText,
          onValueChange = {
            prevText = it
            onUpdate(it, null, null, null)
          },
          label = { Text("Previous (${meter.unit})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = currText,
          onValueChange = {
            currText = it
            onUpdate(null, it, DefaultTemplates.nowTimeString(), null)
          },
          label = { Text("Current (${meter.unit})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("meter_current_${meter.meterId}"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = meter.notes,
          onValueChange = { onUpdate(null, null, null, it) },
          label = { Text("Notes (optional)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onCaptureCamera) {
          Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture meter photo")
        }
        IconButton(onClick = onPickGallery) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pick meter photo")
        }
      }

      if (meter.photoUri.isNotBlank()) {
        AsyncImage(
          model = File(meter.photoUri),
          contentDescription = "${meter.label} photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)),
        )
      }
    }
  }
}

@Composable
fun EquipmentSystemTabScreen(
  tab: TabTemplate,
  report: MaintenanceReport,
  settings: WorkspaceSettings,
  onUpdateEquipment: (equipmentId: String, (EquipmentStatusEntry) -> EquipmentStatusEntry) -> Unit,
  onAttachPhoto: (equipmentId: String, equipmentName: String, uri: Uri) -> Unit,
  onRequestCameraCapture: (onCaptured: (Uri) -> Unit) -> Unit,
  onManageSections: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var pendingEquip by remember { mutableStateOf<Pair<String, String>?>(null) }
  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val target = pendingEquip
      if (uri != null && target != null) onAttachPhoto(target.first, target.second, uri)
      pendingEquip = null
    }

  val enabledSections = tab.sections.filter { it.enabled }.sortedBy { it.sortOrder }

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
          Text("Edit / Add")
        }
      }
    }

    enabledSections.forEach { sec ->
      item(key = "header_${sec.id}") {
        Text(sec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      items(sec.equipmentItems.filter { it.enabled }, key = { "${sec.id}_${it.id}" }) { def ->
        val entry =
          report.equipmentStatuses.firstOrNull { it.equipmentId == def.id }
            ?: EquipmentStatusEntry(equipmentId = def.id, category = def.category, name = def.name, code = def.code)
        EquipmentCard(
          definition = def,
          entry = entry,
          statusOptions = settings.statusOptions,
          onUpdate = { transform -> onUpdateEquipment(def.id, transform) },
          onPickPhoto = {
            pendingEquip = def.id to def.name
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          onCaptureCamera = {
            onRequestCameraCapture { uri -> onAttachPhoto(def.id, def.name, uri) }
          },
        )
      }
    }
  }
}

@Composable
private fun EquipmentCard(
  definition: EquipmentDefinition,
  entry: EquipmentStatusEntry,
  statusOptions: List<String>,
  onUpdate: ((EquipmentStatusEntry) -> EquipmentStatusEntry) -> Unit,
  onPickPhoto: () -> Unit,
  onCaptureCamera: () -> Unit,
) {
  var showStatusMenu by remember { mutableStateOf(false) }
  var expandedDetails by remember { mutableStateOf(false) }

  SectionCard {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (entry.code.isNotBlank()) {
            Text(
              "${entry.code} • ${entry.category}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Box {
          StatusBadgeChip(status = entry.status, onClick = { showStatusMenu = true })
          DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
            statusOptions.forEach { st ->
              DropdownMenuItem(
                text = { Text(st) },
                onClick = {
                  onUpdate { it.copy(status = st) }
                  showStatusMenu = false
                },
                trailingIcon = {
                  if (entry.status == st) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                },
              )
            }
          }
        }
      }

      // Fuel Level bar + input when applicable (e.g. Generators)
      if (definition.supportsFuel) {
        val pct = (entry.fuelLevel.toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Fuel Level", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { pct / 100f },
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )
          }
          OutlinedTextField(
            value = entry.fuelLevel,
            onValueChange = { onUpdate { e -> e.copy(fuelLevel = it) } },
            label = { Text("%") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.width(88.dp),
          )
        }
      }

      // Toggle telemetry details
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (expandedDetails) "Hide Telemetry & Remarks" else "Telemetry, Photo & Remarks",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.clickable { expandedDetails = !expandedDetails }.padding(vertical = 4.dp),
        )
        Row {
          IconButton(onClick = onCaptureCamera) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture equipment photo")
          }
          IconButton(onClick = onPickPhoto) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Attach equipment photo")
          }
        }
      }

      if (expandedDetails) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (definition.supportsHours) {
            OutlinedTextField(
              value = entry.runningHours,
              onValueChange = { onUpdate { e -> e.copy(runningHours = it) } },
              label = { Text("Run Hrs") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f),
            )
          }
          if (definition.supportsLoad) {
            OutlinedTextField(
              value = entry.currentLoad,
              onValueChange = { onUpdate { e -> e.copy(currentLoad = it) } },
              label = { Text("Load") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (definition.supportsTemp) {
            OutlinedTextField(
              value = entry.temperature,
              onValueChange = { onUpdate { e -> e.copy(temperature = it) } },
              label = { Text("Temp °C") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          if (definition.supportsPressure) {
            OutlinedTextField(
              value = entry.pressure,
              onValueChange = { onUpdate { e -> e.copy(pressure = it) } },
              label = { Text("Pressure") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
        if (definition.supportsVoltage || definition.supportsCurrent) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (definition.supportsVoltage) {
              OutlinedTextField(
                value = entry.voltage,
                onValueChange = { onUpdate { e -> e.copy(voltage = it) } },
                label = { Text("Voltage (V)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            if (definition.supportsCurrent) {
              OutlinedTextField(
                value = entry.current,
                onValueChange = { onUpdate { e -> e.copy(current = it) } },
                label = { Text("Current (A)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
        OutlinedTextField(
          value = entry.lastMaintenanceDate,
          onValueChange = { onUpdate { e -> e.copy(lastMaintenanceDate = it) } },
          label = { Text("Last Maintenance Date") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = entry.remarks,
          onValueChange = { onUpdate { e -> e.copy(remarks = it) } },
          label = { Text("Remarks / Notes") },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      if (entry.photoUri.isNotBlank()) {
        AsyncImage(
          model = File(entry.photoUri),
          contentDescription = "${entry.name} photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)),
        )
      }
    }
  }
}

@Composable
fun DynamicFieldInput(
  definition: CustomFieldDefinition,
  value: String,
  onValueChange: (String) -> Unit,
) {
  val labelText = buildString {
    append(definition.label)
    if (definition.unit.isNotBlank()) append(" (${definition.unit})")
    if (definition.required) append(" *")
  }
  when (FieldType.fromRaw(definition.fieldType)) {
    FieldType.DROPDOWN -> {
      var expanded by remember { mutableStateOf(false) }
      Box {
        OutlinedTextField(
          value = value,
          onValueChange = {},
          readOnly = true,
          label = { Text(labelText) },
          modifier = Modifier.fillMaxWidth().clickable { expanded = true },
          trailingIcon = {
            Text(
              "Select",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.clickable { expanded = true }.padding(end = 8.dp),
            )
          },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
          definition.options.forEach { opt ->
            DropdownMenuItem(
              text = { Text(opt) },
              onClick = {
                onValueChange(opt)
                expanded = false
              },
            )
          }
        }
      }
    }
    FieldType.TOGGLE -> {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(labelText, style = MaterialTheme.typography.bodyLarge)
        Switch(
          checked = value.equals("true", true) || value.equals("yes", true),
          onCheckedChange = { onValueChange(if (it) "Yes" else "No") },
        )
      }
    }
    FieldType.NUMBER -> {
      OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(labelText) },
        placeholder = { if (definition.placeholder.isNotBlank()) Text(definition.placeholder) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    FieldType.MULTILINE -> {
      OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(labelText) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    else -> {
      OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(labelText) },
        placeholder = { if (definition.placeholder.isNotBlank()) Text(definition.placeholder) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}
