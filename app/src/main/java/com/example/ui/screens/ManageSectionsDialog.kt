package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CustomFieldDefinition
import com.example.data.EquipmentDefinition
import com.example.data.FieldType
import com.example.data.MeterDefinition
import com.example.data.SectionTemplate
import com.example.data.SectionType
import com.example.data.TabTemplate
import com.example.data.TabType
import com.example.ui.components.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageSectionsDialog(
  tabs: List<TabTemplate>,
  onAddTab: (title: String, tabType: TabType, iconKey: String) -> Unit,
  onRenameTab: (tabId: String, newTitle: String) -> Unit,
  onToggleTabEnabled: (tabId: String, enabled: Boolean) -> Unit,
  onMoveTab: (tabId: String, direction: Int) -> Unit,
  onDeleteTab: (tabId: String) -> Unit,
  onAddSection: (tabId: String, title: String, sectionType: SectionType, category: String) -> Unit,
  onUpdateSections: (tabId: String, (List<SectionTemplate>) -> List<SectionTemplate>) -> Unit,
  onAddEquipment: (tabId: String, sectionId: String, EquipmentDefinition) -> Unit,
  onRemoveEquipment: (tabId: String, sectionId: String, equipmentId: String) -> Unit,
  onAddMeter: (tabId: String, sectionId: String, MeterDefinition) -> Unit,
  onRemoveMeter: (tabId: String, sectionId: String, meterId: String) -> Unit,
  onAddCustomField: (tabId: String, sectionId: String, CustomFieldDefinition) -> Unit,
  onRemoveCustomField: (tabId: String, sectionId: String, fieldId: String) -> Unit,
  onRestoreDefaults: () -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedTabId by remember(tabs) { mutableStateOf<String?>(null) }
  var showAddTabDialog by remember { mutableStateOf(false) }
  var renamingTab by remember { mutableStateOf<TabTemplate?>(null) }
  var deletingTab by remember { mutableStateOf<TabTemplate?>(null) }
  var confirmRestore by remember { mutableStateOf(false) }

  val activeTab = tabs.firstOrNull { it.id == selectedTabId }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = activeTab?.let { "Sections: ${it.title}" } ?: "Manage Tabs & Sections",
              fontWeight = FontWeight.Bold,
            )
          },
          navigationIcon = {
            IconButton(onClick = { if (activeTab != null) selectedTabId = null else onDismiss() }) {
              Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
          },
          actions = {
            if (activeTab == null) {
              TextButton(onClick = { confirmRestore = true }) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Defaults")
              }
            }
          },
        )
      },
    ) { padding ->
      if (activeTab == null) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Customize tabs, order, visibility & sections",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = { showAddTabDialog = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("manage_add_tab_btn"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Tab")
              }
            }
          }

          items(tabs.sortedBy { it.sortOrder }, key = { it.id }) { tab ->
            SectionCard {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier =
                      Modifier
                        .weight(1f)
                        .clickable { selectedTabId = tab.id },
                  ) {
                    Text(tab.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                      "${tab.tabType} • ${tab.sections.size} section(s)",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = tab.enabled,
                    onCheckedChange = { onToggleTabEnabled(tab.id, it) },
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedButton(
                    onClick = { selectedTabId = tab.id },
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text("Edit Sections & Fields")
                  }
                  Row {
                    IconButton(onClick = { onMoveTab(tab.id, -1) }) {
                      Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move tab up")
                    }
                    IconButton(onClick = { onMoveTab(tab.id, 1) }) {
                      Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move tab down")
                    }
                    IconButton(onClick = { renamingTab = tab }) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Rename tab")
                    }
                    if (tab.tabType != TabType.DASHBOARD.name && tab.tabType != TabType.SETTINGS_BACKUP.name) {
                      IconButton(onClick = { deletingTab = tab }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tab", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      } else {
        TabSectionsEditor(
          tab = activeTab,
          onBackToTabs = { selectedTabId = null },
          onAddSection = { title, type, cat -> onAddSection(activeTab.id, title, type, cat) },
          onUpdateSections = { transform -> onUpdateSections(activeTab.id, transform) },
          onAddEquipment = { secId, eq -> onAddEquipment(activeTab.id, secId, eq) },
          onRemoveEquipment = { secId, eqId -> onRemoveEquipment(activeTab.id, secId, eqId) },
          onAddMeter = { secId, m -> onAddMeter(activeTab.id, secId, m) },
          onRemoveMeter = { secId, mId -> onRemoveMeter(activeTab.id, secId, mId) },
          onAddCustomField = { secId, fld -> onAddCustomField(activeTab.id, secId, fld) },
          onRemoveCustomField = { secId, fId -> onRemoveCustomField(activeTab.id, secId, fId) },
          modifier = Modifier.padding(padding),
        )
      }
    }
  }

  if (showAddTabDialog) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TabType.EQUIPMENT_SYSTEM) }
    var showTypeMenu by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showAddTabDialog = false },
      title = { Text("Add New Tab") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Tab Name *") },
            placeholder = { Text("e.g. Boiler System") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("new_tab_title_input"),
          )
          Box {
            OutlinedTextField(
              value = selectedType.name,
              onValueChange = {},
              readOnly = true,
              label = { Text("Tab Module Type") },
              modifier = Modifier.fillMaxWidth().clickable { showTypeMenu = true },
            )
            DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
              listOf(TabType.EQUIPMENT_SYSTEM, TabType.METER_READINGS, TabType.CUSTOM).forEach { t ->
                DropdownMenuItem(
                  text = { Text(t.name) },
                  onClick = {
                    selectedType = t
                    showTypeMenu = false
                  },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val icon =
              when (selectedType) {
                TabType.METER_READINGS -> "speed"
                TabType.EQUIPMENT_SYSTEM -> "precision_manufacturing"
                else -> "build"
              }
            onAddTab(title, selectedType, icon)
            showAddTabDialog = false
          },
          enabled = title.isNotBlank(),
        ) {
          Text("Create Tab")
        }
      },
      dismissButton = { TextButton(onClick = { showAddTabDialog = false }) { Text("Cancel") } },
    )
  }

  renamingTab?.let { target ->
    var newName by remember { mutableStateOf(target.title) }
    AlertDialog(
      onDismissRequest = { renamingTab = null },
      title = { Text("Rename Tab") },
      text = {
        OutlinedTextField(
          value = newName,
          onValueChange = { newName = it },
          label = { Text("Tab Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameTab(target.id, newName)
            renamingTab = null
          },
          enabled = newName.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { renamingTab = null }) { Text("Cancel") } },
    )
  }

  deletingTab?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingTab = null },
      title = { Text("Delete Tab?") },
      text = { Text("Delete '${target.title}' and its section configuration?") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTab(target.id)
            deletingTab = null
          },
        ) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deletingTab = null }) { Text("Cancel") } },
    )
  }

  if (confirmRestore) {
    AlertDialog(
      onDismissRequest = { confirmRestore = false },
      title = { Text("Restore Default Templates?") },
      text = { Text("This restores the 14 default Paxar Unit-1 tabs, meters, and equipment definitions. Saved reports remain untouched.") },
      confirmButton = {
        Button(
          onClick = {
            onRestoreDefaults()
            confirmRestore = false
          },
        ) { Text("Restore") }
      },
      dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun TabSectionsEditor(
  tab: TabTemplate,
  onBackToTabs: () -> Unit,
  onAddSection: (title: String, sectionType: SectionType, category: String) -> Unit,
  onUpdateSections: ((List<SectionTemplate>) -> List<SectionTemplate>) -> Unit,
  onAddEquipment: (sectionId: String, EquipmentDefinition) -> Unit,
  onRemoveEquipment: (sectionId: String, equipmentId: String) -> Unit,
  onAddMeter: (sectionId: String, MeterDefinition) -> Unit,
  onRemoveMeter: (sectionId: String, meterId: String) -> Unit,
  onAddCustomField: (sectionId: String, CustomFieldDefinition) -> Unit,
  onRemoveCustomField: (sectionId: String, fieldId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddSection by remember { mutableStateOf(false) }
  var addEquipSectionId by remember { mutableStateOf<String?>(null) }
  var addMeterSectionId by remember { mutableStateOf<String?>(null) }
  var addFieldSectionId by remember { mutableStateOf<String?>(null) }
  var renamingSection by remember { mutableStateOf<SectionTemplate?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = onBackToTabs) { Text("← All Tabs") }
        Button(onClick = { showAddSection = true }, shape = RoundedCornerShape(10.dp)) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Section")
        }
      }
    }

    items(tab.sections.sortedBy { it.sortOrder }, key = { it.id }) { sec ->
      SectionCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(sec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(sec.sectionType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { renamingSection = sec }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Rename section")
              }
              Switch(
                checked = sec.enabled,
                onCheckedChange = { en ->
                  onUpdateSections { list -> list.map { if (it.id == sec.id) it.copy(enabled = en) else it } }
                },
              )
              IconButton(
                onClick = { onUpdateSections { list -> list.filterNot { it.id == sec.id } } }
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete section", tint = MaterialTheme.colorScheme.error)
              }
            }
          }

          HorizontalDivider()

          if (sec.equipmentItems.isNotEmpty() || sec.sectionType == SectionType.EQUIPMENT_LIST.name) {
            sec.equipmentItems.forEach { eq ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("• ${eq.name} (${eq.category})", style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { onRemoveEquipment(sec.id, eq.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove equipment", modifier = Modifier.size(18.dp))
                }
              }
            }
            OutlinedButton(onClick = { addEquipSectionId = sec.id }, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add Equipment")
            }
          }

          if (sec.meters.isNotEmpty() || sec.sectionType == SectionType.METER_GROUP.name) {
            sec.meters.forEach { m ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("• ${m.label} (${m.unit})", style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { onRemoveMeter(sec.id, m.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove meter", modifier = Modifier.size(18.dp))
                }
              }
            }
            OutlinedButton(onClick = { addMeterSectionId = sec.id }, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add Meter")
            }
          }

          if (sec.customFields.isNotEmpty() || sec.sectionType == SectionType.CUSTOM_FIELDS.name) {
            sec.customFields.forEach { f ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("• ${f.label} (${f.fieldType}${if (f.required) ", Req" else ""})", style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { onRemoveCustomField(sec.id, f.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove field", modifier = Modifier.size(18.dp))
                }
              }
            }
            OutlinedButton(onClick = { addFieldSectionId = sec.id }, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add Custom Input Field")
            }
          }
        }
      }
    }
  }

  if (showAddSection) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(SectionType.EQUIPMENT_LIST) }
    var category by remember { mutableStateOf(tab.title.uppercase().take(16)) }
    var showTypeMenu by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showAddSection = false },
      title = { Text("Add Section") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Section Title *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Box {
            OutlinedTextField(
              value = type.name,
              onValueChange = {},
              readOnly = true,
              label = { Text("Section Type") },
              modifier = Modifier.fillMaxWidth().clickable { showTypeMenu = true },
            )
            DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
              SectionType.entries.forEach { t ->
                DropdownMenuItem(
                  text = { Text(t.name) },
                  onClick = {
                    type = t
                    showTypeMenu = false
                  },
                )
              }
            }
          }
          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddSection(title, type, category)
            showAddSection = false
          },
          enabled = title.isNotBlank(),
        ) { Text("Add") }
      },
      dismissButton = { TextButton(onClick = { showAddSection = false }) { Text("Cancel") } },
    )
  }

  addEquipSectionId?.let { secId ->
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(tab.sections.firstOrNull { it.id == secId }?.category ?: "GENERAL") }
    var supportsFuel by remember { mutableStateOf(false) }
    var supportsTemp by remember { mutableStateOf(true) }
    var supportsPressure by remember { mutableStateOf(false) }
    var supportsVoltage by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { addEquipSectionId = null },
      title = { Text("Add Equipment") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Equipment Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Equipment ID / Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = supportsFuel, onCheckedChange = { supportsFuel = it })
            Text("Fuel %")
            Spacer(Modifier.width(8.dp))
            Checkbox(checked = supportsTemp, onCheckedChange = { supportsTemp = it })
            Text("Temp")
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = supportsPressure, onCheckedChange = { supportsPressure = it })
            Text("Pressure")
            Spacer(Modifier.width(8.dp))
            Checkbox(checked = supportsVoltage, onCheckedChange = { supportsVoltage = it })
            Text("Voltage")
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddEquipment(
              secId,
              EquipmentDefinition(
                name = name.trim(),
                code = code.trim(),
                category = category.trim().ifBlank { "GENERAL" },
                supportsFuel = supportsFuel,
                supportsTemp = supportsTemp,
                supportsPressure = supportsPressure,
                supportsVoltage = supportsVoltage,
                supportsCurrent = supportsVoltage,
              ),
            )
            addEquipSectionId = null
          },
          enabled = name.isNotBlank(),
        ) { Text("Add") }
      },
      dismissButton = { TextButton(onClick = { addEquipSectionId = null }) { Text("Cancel") } },
    )
  }

  addMeterSectionId?.let { secId ->
    var label by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kWh") }
    var prev by remember { mutableStateOf("0") }
    AlertDialog(
      onDismissRequest = { addMeterSectionId = null },
      title = { Text("Add Meter") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Meter Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (e.g. kWh, m³, Liter)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = prev, onValueChange = { prev = it }, label = { Text("Initial Previous Reading") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddMeter(secId, MeterDefinition(label = label.trim(), unit = unit.trim().ifBlank { "Unit" }, defaultPrevious = prev.toDoubleOrNull() ?: 0.0))
            addMeterSectionId = null
          },
          enabled = label.isNotBlank(),
        ) { Text("Add") }
      },
      dismissButton = { TextButton(onClick = { addMeterSectionId = null }) { Text("Cancel") } },
    )
  }

  addFieldSectionId?.let { secId ->
    var label by remember { mutableStateOf("") }
    var fieldType by remember { mutableStateOf(FieldType.TEXT) }
    var optionsCsv by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var required by remember { mutableStateOf(false) }
    var showTypes by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { addFieldSectionId = null },
      title = { Text("Add Custom Input Field") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Field Label *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Box {
            OutlinedTextField(
              value = fieldType.name,
              onValueChange = {},
              readOnly = true,
              label = { Text("Input Type") },
              modifier = Modifier.fillMaxWidth().clickable { showTypes = true },
            )
            DropdownMenu(expanded = showTypes, onDismissRequest = { showTypes = false }) {
              FieldType.entries.forEach { ft ->
                DropdownMenuItem(text = { Text(ft.name) }, onClick = { fieldType = ft; showTypes = false })
              }
            }
          }
          if (fieldType == FieldType.DROPDOWN) {
            OutlinedTextField(value = optionsCsv, onValueChange = { optionsCsv = it }, label = { Text("Dropdown Options (comma separated)") }, modifier = Modifier.fillMaxWidth())
          }
          OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = required, onCheckedChange = { required = it })
            Text("Required Field")
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddCustomField(
              secId,
              CustomFieldDefinition(
                label = label.trim(),
                fieldType = fieldType.name,
                required = required,
                options = optionsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                unit = unit.trim(),
              ),
            )
            addFieldSectionId = null
          },
          enabled = label.isNotBlank(),
        ) { Text("Add Field") }
      },
      dismissButton = { TextButton(onClick = { addFieldSectionId = null }) { Text("Cancel") } },
    )
  }

  renamingSection?.let { target ->
    var title by remember { mutableStateOf(target.title) }
    AlertDialog(
      onDismissRequest = { renamingSection = null },
      title = { Text("Rename Section") },
      text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Section Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
      confirmButton = {
        Button(
          onClick = {
            onUpdateSections { list -> list.map { if (it.id == target.id) it.copy(title = title.trim()) else it } }
            renamingSection = null
          },
          enabled = title.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { renamingSection = null }) { Text("Cancel") } },
    )
  }
}
