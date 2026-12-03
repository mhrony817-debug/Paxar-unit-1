package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AttachmentEntry
import com.example.data.CustomFieldDefinition
import com.example.data.CustomSectionEntry
import com.example.data.DefaultTemplates
import com.example.data.EditAuditEntry
import com.example.data.EquipmentDefinition
import com.example.data.EquipmentStatusEntry
import com.example.data.MaintenanceActivityEntry
import com.example.data.MaintenanceReport
import com.example.data.MaintenanceRepository
import com.example.data.MeterDefinition
import com.example.data.MeterReadingEntry
import com.example.data.RemarkIssueEntry
import com.example.data.ReportCustomFieldValue
import com.example.data.SectionTemplate
import com.example.data.SectionType
import com.example.data.TabTemplate
import com.example.data.TabType
import com.example.data.WorkspaceSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DashboardMetrics(
  val totalEquipment: Int = 0,
  val runningCount: Int = 0,
  val stoppedCount: Int = 0,
  val underMaintenanceCount: Int = 0,
  val standbyCount: Int = 0,
  val totalActivities: Int = 0,
  val pendingIssuesCount: Int = 0,
  val currentFuelLiters: Double = 0.0,
  val isLowDiesel: Boolean = false,
  val faultAlerts: List<String> = emptyList(),
)

data class MainUiState(
  val isCloudConnected: Boolean = false,
  val userEmail: String = "",
  val userDisplayName: String = "",
  val settings: WorkspaceSettings = DefaultTemplates.defaultSettings(),
  val tabs: List<TabTemplate> = DefaultTemplates.defaultTabs(),
  val reports: List<MaintenanceReport> = emptyList(),
  val draftReport: MaintenanceReport = DefaultTemplates.createDraftFromTemplates("", DefaultTemplates.defaultTabs(), null),
  val selectedTabId: String = "tab_dashboard",
  val isLoading: Boolean = true,
  val isSaving: Boolean = false,
  val isSyncing: Boolean = false,
  val isOnline: Boolean = true,
  val pendingSyncCount: Int = 0,
  val currentDateTime: String = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.US).format(Date()),
  val statusBanner: String? = null,
  val errorBanner: String? = null,
)

class MainViewModel(
  private val repository: MaintenanceRepository,
  private val currentUserId: String,
  private val isCloudConnected: Boolean = false,
  private val currentUserEmail: String = "",
  private val currentUserName: String = "",
  private val appContext: Context,
) : ViewModel() {

  private val _uiState =
    MutableStateFlow(
      MainUiState(
        isCloudConnected = isCloudConnected,
        userEmail = currentUserEmail,
        userDisplayName = currentUserName,
        settings = DefaultTemplates.defaultSettings(currentUserId),
        tabs = DefaultTemplates.defaultTabs(currentUserId),
      )
    )
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private var draftSaveJob: Job? = null
  private var networkCallback: ConnectivityManager.NetworkCallback? = null

  private val settingsStream =
    repository
      .observeSettings(currentUserId)
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        _uiState.update { it.copy(errorBanner = (fsErr ?: error).message ?: "Cloud settings sync paused (offline mode)") }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  private val tabsStream =
    repository
      .observeTabs(currentUserId)
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        _uiState.update { it.copy(errorBanner = (fsErr ?: error).message ?: "Cloud tabs sync paused (offline mode)") }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val reportsStream =
    repository
      .observeReports(currentUserId)
      .catch { error ->
        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        _uiState.update { it.copy(errorBanner = (fsErr ?: error).message ?: "Cloud reports sync paused (offline mode)") }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  init {
    bootstrapWorkspace()
    startClock()
    registerNetworkMonitor()
  }

  private fun bootstrapWorkspace() {
    viewModelScope.launch {
      // Load local cache instantaneously so app works offline immediately
      val localSettings = repository.localStore.loadSettingsLocal(currentUserId)
      val localTabs = repository.localStore.loadTabsLocal(currentUserId)
      val localReports = repository.localStore.loadReportsLocal(currentUserId)
      val localDraft = repository.localStore.loadDraft(currentUserId)
      val pending = repository.localStore.getPendingSyncKeys(currentUserId).size

      val initialTabs = localTabs.ifEmpty { DefaultTemplates.defaultTabs(currentUserId) }
      val initialSettings = localSettings ?: DefaultTemplates.defaultSettings(currentUserId)
      val rawDraft =
        localDraft ?: DefaultTemplates.createDraftFromTemplates(currentUserId, initialTabs, localReports.firstOrNull())
      val engineerName = defaultEngineerName()
      val initialDraft =
        if (rawDraft.preparedBy.isBlank() && engineerName.isNotBlank()) rawDraft.copy(preparedBy = engineerName)
        else rawDraft

      _uiState.update {
        it.copy(
          userEmail = currentUserEmail,
          userDisplayName = currentUserName,
          settings = initialSettings,
          tabs = initialTabs,
          reports = localReports,
          draftReport = initialDraft,
          pendingSyncCount = pending,
          isLoading = false,
        )
      }

      // Initialize Firestore templates if brand-new user
      repository.ensureDefaultTemplatesIfEmpty(currentUserId)
      syncPendingNow()
    }

    // Observe cloud streams
    viewModelScope.launch {
      settingsStream.collect { cloudSettings ->
        if (cloudSettings != null) {
          repository.localStore.saveSettingsLocal(currentUserId, cloudSettings)
          _uiState.update { it.copy(settings = cloudSettings) }
        }
      }
    }

    viewModelScope.launch {
      tabsStream.collect { cloudTabs ->
        if (cloudTabs.isNotEmpty()) {
          val sorted = cloudTabs.sortedBy { it.sortOrder }
          repository.localStore.saveTabsLocal(currentUserId, sorted)
          _uiState.update { state ->
            val currentTabStillExists = sorted.any { it.id == state.selectedTabId && it.enabled }
            state.copy(
              tabs = sorted,
              selectedTabId = if (currentTabStillExists) state.selectedTabId else (sorted.firstOrNull { it.enabled }?.id ?: "tab_dashboard"),
              draftReport = reconcileDraftWithTemplates(state.draftReport, sorted, state.reports.firstOrNull()),
            )
          }
        }
      }
    }

    viewModelScope.launch {
      reportsStream.collect { cloudReports ->
        if (cloudReports.isNotEmpty()) {
          repository.localStore.saveReportsLocal(currentUserId, cloudReports)
          _uiState.update { it.copy(reports = cloudReports) }
        }
      }
    }
  }

  private fun startClock() {
    viewModelScope.launch {
      while (true) {
        val now = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.US).format(Date())
        _uiState.update { it.copy(currentDateTime = now) }
        delay(30_000L)
      }
    }
  }

  private fun registerNetworkMonitor() {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    val isCurrentlyOnline =
      cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    _uiState.update { it.copy(isOnline = isCurrentlyOnline) }

    val callback =
      object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          _uiState.update { it.copy(isOnline = true) }
          syncPendingNow()
        }

        override fun onLost(network: Network) {
          _uiState.update { it.copy(isOnline = false) }
        }
      }
    networkCallback = callback
    runCatching {
      cm.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
    }
  }

  override fun onCleared() {
    super.onCleared()
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    networkCallback?.let { runCatching { cm?.unregisterNetworkCallback(it) } }
  }

  private fun defaultEngineerName(): String =
    currentUserName.trim().ifBlank { currentUserEmail.substringBefore("@").trim() }

  fun selectTab(tabId: String) {
    _uiState.update { it.copy(selectedTabId = tabId) }
  }

  fun applyDeepLink(uri: Uri?) {
    if (uri == null) return
    val state = _uiState.value
    val action = uri.getQueryParameter("action")?.lowercase()
    val reportId =
      uri.getQueryParameter("reportId")
        ?: uri.pathSegments.takeIf { it.size >= 2 && it[0].equals("report", true) }?.getOrNull(1)
    val tabQuery =
      uri.getQueryParameter("tab")?.lowercase()
        ?: uri.pathSegments.firstOrNull { !it.equals("report", true) }?.lowercase()

    if (!reportId.isNullOrBlank()) {
      val match = state.reports.firstOrNull { it.id == reportId }
      if (match != null) {
        openReportForEditing(match)
        return
      }
    }

    if (action == "new") {
      startNewReport()
      val infoTab = state.tabs.firstOrNull { it.enabled && it.tabType == TabType.REPORT_INFO.name }
      if (infoTab != null) selectTab(infoTab.id)
      return
    }

    if (!tabQuery.isNullOrBlank()) {
      val targetTab =
        state.tabs.firstOrNull { it.enabled && it.id.equals(tabQuery, true) }
          ?: state.tabs.firstOrNull { it.enabled && it.tabType.equals(tabQuery, true) }
          ?: state.tabs.firstOrNull { it.enabled && it.title.contains(tabQuery, ignoreCase = true) }
      if (targetTab != null) {
        selectTab(targetTab.id)
        _uiState.update { it.copy(statusBanner = "Opened ${targetTab.title} from link") }
      }
    }
  }

  fun clearMessages() {
    _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
  }

  fun computeDashboardMetrics(): DashboardMetrics {
    val state = _uiState.value
    val equips = state.draftReport.equipmentStatuses
    val running = equips.count { it.status.equals("Running", true) || it.status.equals("Auto", true) || it.status.equals("Normal", true) }
    val stopped = equips.count { it.status.equals("Stop", true) || it.status.equals("Fault", true) }
    val maint = equips.count { it.status.equals("Under Maintenance", true) }
    val standby = equips.count { it.status.equals("Standby", true) || it.status.equals("Manual", true) }
    val dieselMeter =
      state.draftReport.meterReadings.firstOrNull {
        it.label.contains("Diesel", true) || it.label.contains("Fuel", true)
      }
    val fuelVal =
      if (dieselMeter != null && dieselMeter.currentReading > 0.0) dieselMeter.currentReading
      else dieselMeter?.previousReading ?: 0.0

    val alerts = mutableListOf<String>()
    if (state.settings.notificationsEnabled && fuelVal > 0.0 && fuelVal < state.settings.lowDieselThresholdLiters) {
      alerts.add("Low Diesel Stock: ${formatNum(fuelVal)} L (below ${formatNum(state.settings.lowDieselThresholdLiters)} L)")
    }
    equips.filter { it.status.equals("Fault", true) || it.status.equals("Stop", true) }.forEach {
      alerts.add("${it.name}: ${it.status}")
    }
    val pendingIssues = state.draftReport.remarksAndIssues.count { !it.resolved }
    return DashboardMetrics(
      totalEquipment = equips.size,
      runningCount = running,
      stoppedCount = stopped,
      underMaintenanceCount = maint,
      standbyCount = standby,
      totalActivities = state.draftReport.maintenanceActivities.size,
      pendingIssuesCount = pendingIssues,
      currentFuelLiters = fuelVal,
      isLowDiesel = fuelVal > 0.0 && fuelVal < state.settings.lowDieselThresholdLiters,
      faultAlerts = alerts,
    )
  }

  // --- Draft Report Updates (Auto-Saved Locally) ---

  private fun updateDraft(transform: (MaintenanceReport) -> MaintenanceReport) {
    _uiState.update { state ->
      val updated = transform(state.draftReport)
      scheduleDraftSave(updated)
      state.copy(draftReport = updated)
    }
  }

  private fun scheduleDraftSave(draft: MaintenanceReport) {
    draftSaveJob?.cancel()
    draftSaveJob =
      viewModelScope.launch {
        delay(250L)
        repository.localStore.saveDraft(currentUserId, draft)
      }
  }

  fun updateReportInfo(
    reportDate: String? = null,
    shift: String? = null,
    preparedBy: String? = null,
    department: String? = null,
    dutyEngineer: String? = null,
    reportingTime: String? = null,
    approvedBy: String? = null,
  ) {
    updateDraft { r ->
      r.copy(
        reportDate = reportDate ?: r.reportDate,
        shift = shift ?: r.shift,
        preparedBy = preparedBy ?: r.preparedBy,
        department = department ?: r.department,
        dutyEngineer = dutyEngineer ?: r.dutyEngineer,
        reportingTime = reportingTime ?: r.reportingTime,
        approvedBy = approvedBy ?: r.approvedBy,
      )
    }
  }

  fun updateCustomInfoField(fieldId: String, value: String) {
    updateDraft { r ->
      r.copy(
        customInfoFields =
          r.customInfoFields.map { if (it.fieldId == fieldId) it.copy(value = value) else it }
      )
    }
  }

  fun updateMeterReading(
    meterId: String,
    previousText: String? = null,
    currentText: String? = null,
    readingTime: String? = null,
    notes: String? = null,
    photoUri: String? = null,
  ) {
    updateDraft { r ->
      r.copy(
        meterReadings =
          r.meterReadings.map { m ->
            if (m.meterId != meterId) m
            else {
              val prev = previousText?.toDoubleOrNull() ?: m.previousReading
              val curr = currentText?.toDoubleOrNull() ?: m.currentReading
              val isStock = m.label.contains("Diesel", true) || m.label.contains("Stock", true)
              val cons =
                when {
                  curr <= 0.0 -> 0.0
                  isStock -> prev - curr
                  else -> (curr - prev).coerceAtLeast(0.0)
                }
              m.copy(
                previousReading = prev,
                currentReading = curr,
                consumption = cons,
                readingTime = readingTime ?: m.readingTime,
                notes = notes ?: m.notes,
                photoUri = photoUri ?: m.photoUri,
              )
            }
          }
      )
    }
  }

  fun updateEquipmentStatus(equipmentId: String, transform: (EquipmentStatusEntry) -> EquipmentStatusEntry) {
    updateDraft { r ->
      r.copy(
        equipmentStatuses =
          r.equipmentStatuses.map { eq -> if (eq.equipmentId == equipmentId) transform(eq) else eq }
      )
    }
  }

  fun addOrUpdateMaintenanceActivity(entry: MaintenanceActivityEntry) {
    updateDraft { r ->
      val list = r.maintenanceActivities.toMutableList()
      val idx = list.indexOfFirst { it.id == entry.id }
      val finalEntry =
        if (entry.id.isBlank()) entry.copy(id = "act_${UUID.randomUUID().toString().take(8)}")
        else entry
      if (idx >= 0) list[idx] = finalEntry else list.add(0, finalEntry)
      r.copy(maintenanceActivities = list)
    }
  }

  fun deleteMaintenanceActivity(activityId: String) {
    updateDraft { r ->
      r.copy(maintenanceActivities = r.maintenanceActivities.filterNot { it.id == activityId })
    }
  }

  fun addOrUpdateRemarkIssue(entry: RemarkIssueEntry) {
    updateDraft { r ->
      val list = r.remarksAndIssues.toMutableList()
      val finalEntry =
        if (entry.id.isBlank()) {
          entry.copy(
            id = "rem_${UUID.randomUUID().toString().take(8)}",
            timestamp = entry.timestamp.ifBlank { DefaultTemplates.nowDateTimeString() },
          )
        } else entry
      val idx = list.indexOfFirst { it.id == finalEntry.id }
      if (idx >= 0) list[idx] = finalEntry else list.add(0, finalEntry)
      r.copy(remarksAndIssues = list)
    }
  }

  fun deleteRemarkIssue(remarkId: String) {
    updateDraft { r -> r.copy(remarksAndIssues = r.remarksAndIssues.filterNot { it.id == remarkId }) }
  }

  fun updateCustomSectionField(sectionId: String, fieldId: String, value: String) {
    updateDraft { r ->
      r.copy(
        customSectionValues =
          r.customSectionValues.map { sec ->
            if (sec.sectionId != sectionId) sec
            else sec.copy(
              values = sec.values.map { f -> if (f.fieldId == fieldId) f.copy(value = value) else f }
            )
          }
      )
    }
  }

  fun addAttachment(
    equipmentId: String,
    equipmentName: String,
    caption: String,
    fileType: String,
    sourceUri: Uri,
  ) {
    viewModelScope.launch {
      val localPath = copyUriToInternalStorage(sourceUri, "attachments")
      if (localPath == null) {
        _uiState.update { it.copy(errorBanner = "Could not import attachment file") }
        return@launch
      }
      val fileName = resolveDisplayName(sourceUri) ?: File(localPath).name
      val entry =
        AttachmentEntry(
          id = "att_${UUID.randomUUID().toString().take(8)}",
          equipmentId = equipmentId,
          equipmentName = equipmentName.ifBlank { "General Plant" },
          date = _uiState.value.draftReport.reportDate,
          caption = caption.ifBlank { fileName },
          timestamp = DefaultTemplates.nowDateTimeString(),
          fileType = fileType,
          uri = localPath,
          fileName = fileName,
        )
      updateDraft { r -> r.copy(attachments = listOf(entry) + r.attachments) }
      _uiState.update { it.copy(statusBanner = "Attached $fileName") }
    }
  }

  fun attachPhotoToMeter(meterId: String, sourceUri: Uri) {
    viewModelScope.launch {
      val path = copyUriToInternalStorage(sourceUri, "attachments") ?: return@launch
      updateMeterReading(meterId = meterId, photoUri = path)
      val meterName = _uiState.value.draftReport.meterReadings.firstOrNull { it.meterId == meterId }?.label ?: "Meter"
      updateDraft { r ->
        r.copy(
          attachments =
            listOf(
              AttachmentEntry(
                id = "att_${UUID.randomUUID().toString().take(8)}",
                equipmentId = meterId,
                equipmentName = meterName,
                date = r.reportDate,
                caption = "$meterName reading photo",
                timestamp = DefaultTemplates.nowDateTimeString(),
                fileType = "IMAGE",
                uri = path,
                fileName = File(path).name,
              )
            ) + r.attachments
        )
      }
    }
  }

  fun attachPhotoToEquipment(equipmentId: String, equipmentName: String, sourceUri: Uri) {
    viewModelScope.launch {
      val path = copyUriToInternalStorage(sourceUri, "attachments") ?: return@launch
      updateEquipmentStatus(equipmentId) { it.copy(photoUri = path) }
      updateDraft { r ->
        r.copy(
          attachments =
            listOf(
              AttachmentEntry(
                id = "att_${UUID.randomUUID().toString().take(8)}",
                equipmentId = equipmentId,
                equipmentName = equipmentName,
                date = r.reportDate,
                caption = "$equipmentName inspection photo",
                timestamp = DefaultTemplates.nowDateTimeString(),
                fileType = "IMAGE",
                uri = path,
                fileName = File(path).name,
              )
            ) + r.attachments
        )
      }
    }
  }

  suspend fun copyActivityPhotoToInternal(sourceUri: Uri): String? =
    copyUriToInternalStorage(sourceUri, "attachments")

  fun deleteAttachment(attachmentId: String) {
    updateDraft { r -> r.copy(attachments = r.attachments.filterNot { it.id == attachmentId }) }
  }

  // --- Save / Finalize / New / Load / Duplicate / Delete Reports ---

  fun saveCurrentReport(finalize: Boolean = true) {
    val state = _uiState.value
    val draft = state.draftReport
    val resolvedPreparedBy = draft.preparedBy.ifBlank { defaultEngineerName().ifBlank { "Shift Engineer" } }
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, errorBanner = null) }
      val auditEntry =
        EditAuditEntry(
          timestamp = DefaultTemplates.nowDateTimeString(),
          editor = resolvedPreparedBy,
          summary = if (finalize) "Saved & finalized report" else "Saved draft",
        )
      val toSave =
        draft.copy(
          preparedBy = resolvedPreparedBy,
          reportStatus = if (finalize) "FINALIZED" else "DRAFT",
          editHistory = (draft.editHistory + auditEntry).takeLast(100),
        )
      val result = repository.saveReport(toSave)
      val pending = repository.localStore.getPendingSyncKeys(currentUserId).size
      val updatedLocalReports = repository.localStore.loadReportsLocal(currentUserId)
      _uiState.update {
        it.copy(
          isSaving = false,
          draftReport = toSave,
          reports = updatedLocalReports.ifEmpty { it.reports },
          pendingSyncCount = pending,
          statusBanner =
            when {
              !isCloudConnected -> "Report saved on device (No email needed)"
              result.isSuccess -> "Report saved & synced to cloud"
              else -> "Report saved offline — will sync automatically when online"
            },
        )
      }
    }
  }

  fun startNewReport() {
    val state = _uiState.value
    val rawFresh = DefaultTemplates.createDraftFromTemplates(currentUserId, state.tabs, state.reports.firstOrNull())
    val engineerName = defaultEngineerName()
    val fresh =
      if (rawFresh.preparedBy.isBlank() && engineerName.isNotBlank()) rawFresh.copy(preparedBy = engineerName)
      else rawFresh
    viewModelScope.launch { repository.localStore.saveDraft(currentUserId, fresh) }
    _uiState.update {
      it.copy(
        draftReport = fresh,
        statusBanner = "Started a fresh daily report with previous meter readings pre-filled",
      )
    }
  }

  fun openReportForEditing(report: MaintenanceReport) {
    val reconciled = reconcileDraftWithTemplates(report, _uiState.value.tabs, null)
    viewModelScope.launch { repository.localStore.saveDraft(currentUserId, reconciled) }
    _uiState.update {
      it.copy(
        draftReport = reconciled,
        selectedTabId = it.tabs.firstOrNull { t -> t.tabType == TabType.REPORT_INFO.name }?.id ?: "tab_dashboard",
        statusBanner = "Loaded report (${report.reportDate} • ${report.shift}) for editing",
      )
    }
  }

  fun duplicateReport(report: MaintenanceReport) {
    val duplicated =
      report.copy(
        id = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}",
        reportDate = DefaultTemplates.todayDateString(),
        reportingTime = DefaultTemplates.nowTimeString(),
        reportStatus = "DRAFT",
        createdAt = null,
        updatedAt = null,
        editHistory =
          listOf(
            EditAuditEntry(
              timestamp = DefaultTemplates.nowDateTimeString(),
              editor = report.preparedBy.ifBlank { "Engineer" },
              summary = "Duplicated from ${report.reportDate} (${report.shift})",
            )
          ),
      )
    viewModelScope.launch { repository.localStore.saveDraft(currentUserId, duplicated) }
    _uiState.update {
      it.copy(
        draftReport = duplicated,
        selectedTabId = it.tabs.firstOrNull { t -> t.tabType == TabType.REPORT_INFO.name }?.id ?: "tab_dashboard",
        statusBanner = "Duplicated report to today's draft",
      )
    }
  }

  fun deleteSavedReport(reportId: String) {
    viewModelScope.launch {
      repository.deleteReport(reportId)
      val local = repository.localStore.loadReportsLocal(currentUserId)
      _uiState.update {
        it.copy(
          reports = local,
          statusBanner = "Report deleted",
        )
      }
    }
  }

  // --- Dynamic Tab & Section Management ---

  fun addTab(title: String, tabType: TabType, iconKey: String) {
    val current = _uiState.value.tabs
    val newId = "tab_${UUID.randomUUID().toString().take(8)}"
    val starterSections =
      when (tabType) {
        TabType.METER_READINGS ->
          listOf(
            SectionTemplate(
              id = "sec_${UUID.randomUUID().toString().take(8)}",
              title = "$title Meters",
              sectionType = SectionType.METER_GROUP.name,
              category = title.uppercase().take(20),
              enabled = true,
              sortOrder = 0L,
            )
          )
        TabType.EQUIPMENT_SYSTEM ->
          listOf(
            SectionTemplate(
              id = "sec_${UUID.randomUUID().toString().take(8)}",
              title = "$title Equipment",
              sectionType = SectionType.EQUIPMENT_LIST.name,
              category = title.uppercase().take(20),
              enabled = true,
              sortOrder = 0L,
            )
          )
        else ->
          listOf(
            SectionTemplate(
              id = "sec_${UUID.randomUUID().toString().take(8)}",
              title = "$title Details",
              sectionType = SectionType.CUSTOM_FIELDS.name,
              category = title.uppercase().take(20),
              enabled = true,
              sortOrder = 0L,
            )
          )
      }

    val newTab =
      TabTemplate(
        id = newId,
        userId = currentUserId,
        title = title.trim().ifBlank { "New Tab" },
        tabType = tabType.name,
        iconKey = iconKey,
        sortOrder = (current.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
        enabled = true,
        sections = starterSections,
      )
    val updated = current + newTab
    persistTabs(updated, newTab)
  }

  fun renameTab(tabId: String, newTitle: String) {
    val updated =
      _uiState.value.tabs.map { if (it.id == tabId) it.copy(title = newTitle.trim().ifBlank { it.title }) else it }
    updated.firstOrNull { it.id == tabId }?.let { persistTabs(updated, it) }
  }

  fun toggleTabEnabled(tabId: String, enabled: Boolean) {
    val updated = _uiState.value.tabs.map { if (it.id == tabId) it.copy(enabled = enabled) else it }
    updated.firstOrNull { it.id == tabId }?.let { persistTabs(updated, it) }
  }

  fun moveTab(tabId: String, direction: Int) {
    val sorted = _uiState.value.tabs.sortedBy { it.sortOrder }.toMutableList()
    val idx = sorted.indexOfFirst { it.id == tabId }
    val targetIdx = idx + direction
    if (idx < 0 || targetIdx !in sorted.indices) return
    val item = sorted.removeAt(idx)
    sorted.add(targetIdx, item)
    val reindexed = sorted.mapIndexed { index, tab -> tab.copy(sortOrder = index.toLong()) }
    persistAllTabs(reindexed)
  }

  fun deleteTab(tabId: String) {
    val updated =
      _uiState.value.tabs
        .filterNot { it.id == tabId }
        .sortedBy { it.sortOrder }
        .mapIndexed { idx, tab -> tab.copy(sortOrder = idx.toLong()) }
    _uiState.update { state ->
      state.copy(
        tabs = updated,
        selectedTabId =
          if (state.selectedTabId == tabId) updated.firstOrNull { it.enabled }?.id ?: "tab_dashboard"
          else state.selectedTabId,
      )
    }
    viewModelScope.launch {
      repository.localStore.saveTabsLocal(currentUserId, updated)
      repository.deleteTab(tabId)
      repository.saveAllTabs(updated)
    }
  }

  fun updateTabSections(tabId: String, transform: (List<SectionTemplate>) -> List<SectionTemplate>) {
    val updated =
      _uiState.value.tabs.map { tab ->
        if (tab.id == tabId) tab.copy(sections = transform(tab.sections)) else tab
      }
    updated.firstOrNull { it.id == tabId }?.let { persistTabs(updated, it) }
  }

  fun addSectionToTab(tabId: String, title: String, sectionType: SectionType, category: String) {
    updateTabSections(tabId) { secs ->
      secs +
        SectionTemplate(
          id = "sec_${UUID.randomUUID().toString().take(8)}",
          title = title.trim().ifBlank { "Custom Section" },
          sectionType = sectionType.name,
          category = category.ifBlank { "CUSTOM" },
          enabled = true,
          sortOrder = (secs.maxOfOrNull { it.sortOrder } ?: -1L) + 1L,
        )
    }
  }

  fun addEquipmentToSection(tabId: String, sectionId: String, equipment: EquipmentDefinition) {
    updateTabSections(tabId) { secs ->
      secs.map { s ->
        if (s.id != sectionId) s
        else s.copy(
          equipmentItems =
            s.equipmentItems +
              equipment.copy(id = equipment.id.ifBlank { "eq_${UUID.randomUUID().toString().take(8)}" })
        )
      }
    }
  }

  fun removeEquipmentFromSection(tabId: String, sectionId: String, equipmentId: String) {
    updateTabSections(tabId) { secs ->
      secs.map { s ->
        if (s.id != sectionId) s
        else s.copy(equipmentItems = s.equipmentItems.filterNot { it.id == equipmentId })
      }
    }
  }

  fun addMeterToSection(tabId: String, sectionId: String, meter: MeterDefinition) {
    updateTabSections(tabId) { secs ->
      secs.map { s ->
        if (s.id != sectionId) s
        else s.copy(
          meters =
            s.meters + meter.copy(id = meter.id.ifBlank { "m_${UUID.randomUUID().toString().take(8)}" })
        )
      }
    }
  }

  fun removeMeterFromSection(tabId: String, sectionId: String, meterId: String) {
    updateTabSections(tabId) { secs ->
      secs.map { s ->
        if (s.id != sectionId) s else s.copy(meters = s.meters.filterNot { it.id == meterId })
      }
    }
  }

  fun addCustomFieldToSection(tabId: String, sectionId: String, field: CustomFieldDefinition) {
    updateTabSections(tabId) { secs ->
      secs.map { s ->
        if (s.id != sectionId) s
        else s.copy(
          customFields =
            s.customFields +
              field.copy(id = field.id.ifBlank { "fld_${UUID.randomUUID().toString().take(8)}" })
        )
      }
    }
  }

  fun removeCustomFieldFromSection(tabId: String, sectionId: String, fieldId: String) {
    updateTabSections(tabId) { secs ->
      secs.map { s ->
        if (s.id != sectionId) s else s.copy(customFields = s.customFields.filterNot { it.id == fieldId })
      }
    }
  }

  fun restoreDefaultTemplates() {
    val existingIds = _uiState.value.tabs.map { it.id }
    val defaults = DefaultTemplates.defaultTabs(currentUserId)
    val defaultSettings = DefaultTemplates.defaultSettings(currentUserId)
    viewModelScope.launch {
      existingIds.filterNot { id -> defaults.any { it.id == id } }.forEach { repository.deleteTab(it) }
      repository.saveSettings(defaultSettings)
      repository.saveAllTabs(defaults)
      _uiState.update { state ->
        state.copy(
          settings = defaultSettings,
          tabs = defaults,
          draftReport = reconcileDraftWithTemplates(state.draftReport, defaults, state.reports.firstOrNull()),
          statusBanner = "Default Paxar Unit-1 templates restored",
        )
      }
    }
  }

  private fun persistTabs(allTabs: List<TabTemplate>, changedTab: TabTemplate) {
    val sorted = allTabs.sortedBy { it.sortOrder }
    _uiState.update { state ->
      state.copy(
        tabs = sorted,
        draftReport = reconcileDraftWithTemplates(state.draftReport, sorted, state.reports.firstOrNull()),
      )
    }
    viewModelScope.launch {
      repository.localStore.saveTabsLocal(currentUserId, sorted)
      repository.saveTab(changedTab)
      val pending = repository.localStore.getPendingSyncKeys(currentUserId).size
      _uiState.update { it.copy(pendingSyncCount = pending) }
    }
  }

  private fun persistAllTabs(tabs: List<TabTemplate>) {
    _uiState.update { state ->
      state.copy(
        tabs = tabs,
        draftReport = reconcileDraftWithTemplates(state.draftReport, tabs, state.reports.firstOrNull()),
      )
    }
    viewModelScope.launch {
      repository.saveAllTabs(tabs)
      val pending = repository.localStore.getPendingSyncKeys(currentUserId).size
      _uiState.update { it.copy(pendingSyncCount = pending) }
    }
  }

  // --- Settings, Cover Image & Backup/Restore ---

  fun updateSettings(transform: (WorkspaceSettings) -> WorkspaceSettings) {
    val updated = transform(_uiState.value.settings)
    _uiState.update { it.copy(settings = updated) }
    viewModelScope.launch {
      repository.saveSettings(updated)
      val pending = repository.localStore.getPendingSyncKeys(currentUserId).size
      _uiState.update { it.copy(pendingSyncCount = pending) }
    }
  }

  fun setCoverImageFromUri(sourceUri: Uri) {
    viewModelScope.launch {
      val path = copyUriToInternalStorage(sourceUri, "attachments")
      if (path != null) {
        updateSettings { it.copy(coverImageUri = path) }
        _uiState.update { it.copy(statusBanner = "Cover image updated") }
      }
    }
  }

  fun clearCoverImage() {
    updateSettings { it.copy(coverImageUri = null, coverScale = 1.0, coverOffsetY = 0.0) }
    _uiState.update { it.copy(statusBanner = "Restored default Avery Dennison banner") }
  }

  fun syncPendingNow() {
    viewModelScope.launch {
      _uiState.update { it.copy(isSyncing = true) }
      val result = repository.syncPendingToCloud(currentUserId)
      val pending = repository.localStore.getPendingSyncKeys(currentUserId).size
      _uiState.update {
        val count = result.getOrDefault(0)
        it.copy(
          isSyncing = false,
          pendingSyncCount = pending,
          statusBanner = if (count > 0) "Synced $count pending item(s) to cloud" else it.statusBanner,
        )
      }
    }
  }

  fun exportFullBackupFile(): File? {
    return runCatching {
      val state = _uiState.value
      val json = repository.localStore.exportBackupJson(state.settings, state.tabs, state.reports, state.draftReport)
      val dir = File(appContext.filesDir, "backups").apply { mkdirs() }
      val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
      val outFile = File(dir, "paxar_unit1_backup_$stamp.json")
      outFile.writeText(json)
      outFile
    }.getOrNull()
  }

  fun importBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      val text =
        withContext(Dispatchers.IO) {
          appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }
      if (text.isNullOrBlank()) {
        _uiState.update { it.copy(errorBanner = "Selected backup file is empty") }
        return@launch
      }
      runCatching {
        val bundle = repository.localStore.parseBackupJson(text)
        bundle.settings?.let { repository.saveSettings(it.copy(userId = currentUserId)) }
        if (bundle.tabs.isNotEmpty()) {
          repository.saveAllTabs(bundle.tabs.map { it.copy(userId = currentUserId) })
        }
        val existingIds = _uiState.value.reports.map { it.id }.toMutableSet()
        bundle.reports.forEach { rep ->
          val normalized = rep.copy(userId = currentUserId)
          if (normalized.id.isNotBlank()) {
            existingIds.add(normalized.id)
            repository.saveReport(normalized)
          }
        }
        val restoredDraft = bundle.draft?.copy(userId = currentUserId)
        if (restoredDraft != null) repository.localStore.saveDraft(currentUserId, restoredDraft)
        val refreshedReports = repository.localStore.loadReportsLocal(currentUserId)
        _uiState.update {
          it.copy(
            settings = bundle.settings ?: it.settings,
            tabs = bundle.tabs.ifEmpty { it.tabs },
            reports = refreshedReports,
            draftReport = restoredDraft ?: it.draftReport,
            statusBanner = "Backup restored (${bundle.reports.size} reports, ${bundle.tabs.size} tabs)",
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(errorBanner = "Restore failed: ${err.localizedMessage ?: "Invalid backup"}") }
      }
    }
  }

  // --- Helpers ---

  private fun reconcileDraftWithTemplates(
    draft: MaintenanceReport,
    tabs: List<TabTemplate>,
    previousReport: MaintenanceReport?,
  ): MaintenanceReport {
    val existingMeters = draft.meterReadings.associateBy { it.meterId }
    val prevReportMeters = previousReport?.meterReadings?.associateBy { it.meterId }.orEmpty()
    val existingEquip = draft.equipmentStatuses.associateBy { it.equipmentId }
    val existingCustomInfo = draft.customInfoFields.associateBy { it.fieldId }
    val existingCustomSec = draft.customSectionValues.associateBy { it.sectionId }

    val nextMeters = mutableListOf<MeterReadingEntry>()
    val nextEquip = mutableListOf<EquipmentStatusEntry>()
    val nextCustomInfo = mutableListOf<ReportCustomFieldValue>()
    val nextCustomSec = mutableListOf<CustomSectionEntry>()

    tabs.filter { it.enabled }.sortedBy { it.sortOrder }.forEach { tab ->
      tab.sections.filter { it.enabled }.sortedBy { it.sortOrder }.forEach { sec ->
        sec.meters.filter { it.enabled }.forEach { m ->
          val prev = existingMeters[m.id]
          if (prev != null) {
            nextMeters.add(prev.copy(label = m.label, unit = m.unit))
          } else {
            val prevVal = prevReportMeters[m.id]?.takeIf { it.currentReading > 0.0 }?.currentReading ?: m.defaultPrevious
            nextMeters.add(
              MeterReadingEntry(
                meterId = m.id,
                label = m.label,
                unit = m.unit,
                previousReading = prevVal,
                readingTime = DefaultTemplates.nowTimeString(),
              )
            )
          }
        }
        sec.equipmentItems.filter { it.enabled }.forEach { eq ->
          val prev = existingEquip[eq.id]
          if (prev != null) {
            nextEquip.add(prev.copy(name = eq.name, code = eq.code, category = eq.category))
          } else {
            nextEquip.add(
              EquipmentStatusEntry(
                equipmentId = eq.id,
                category = eq.category,
                name = eq.name,
                code = eq.code,
                status = if (eq.category == "GENERATOR") "Auto" else "Running",
              )
            )
          }
        }
        if (sec.customFields.isNotEmpty()) {
          if (tab.tabType == TabType.REPORT_INFO.name) {
            sec.customFields.forEach { f ->
              val prev = existingCustomInfo[f.id]
              nextCustomInfo.add(
                prev?.copy(label = f.label, unit = f.unit)
                  ?: ReportCustomFieldValue(f.id, f.label, f.defaultValue, f.unit)
              )
            }
          } else {
            val prevValues = existingCustomSec[sec.id]?.values?.associateBy { it.fieldId }.orEmpty()
            val vals =
              sec.customFields.map { f ->
                prevValues[f.id]?.copy(label = f.label, unit = f.unit)
                  ?: ReportCustomFieldValue(f.id, f.label, f.defaultValue, f.unit)
              }
            nextCustomSec.add(CustomSectionEntry(sec.id, tab.title, sec.title, vals))
          }
        }
      }
    }

    return draft.copy(
      customInfoFields = nextCustomInfo,
      meterReadings = nextMeters,
      equipmentStatuses = nextEquip,
      customSectionValues = nextCustomSec,
    )
  }

  private suspend fun copyUriToInternalStorage(uri: Uri, folder: String): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(appContext.filesDir, folder).apply { mkdirs() }
        val name = resolveDisplayName(uri) ?: "file_${System.currentTimeMillis()}"
        val cleanName = "${System.currentTimeMillis()}_${name.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")}"
        val dest = File(dir, cleanName)
        appContext.contentResolver.openInputStream(uri)?.use { input ->
          dest.outputStream().use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        dest.absolutePath
      }.getOrNull()
    }

  private fun resolveDisplayName(uri: Uri): String? {
    if (uri.scheme == "file") return uri.lastPathSegment
    return runCatching {
      appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
      }
    }.getOrNull()
  }

  fun formatNum(value: Double): String {
    return if (value % 1.0 == 0.0) String.format(Locale.US, "%.0f", value)
    else String.format(Locale.US, "%.2f", value)
  }
}
