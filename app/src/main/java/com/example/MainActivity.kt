package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalBackupStore
import com.example.data.MaintenanceReport
import com.example.data.MaintenanceRepository
import com.example.data.TabTemplate
import com.example.data.TabType
import com.example.data.ThemePreset
import com.example.reporting.ReportExportEngine
import com.example.ui.MainViewModel
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.AveryWatermarkOverlay
import com.example.ui.screens.CustomTabScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EquipmentSystemTabScreen
import com.example.ui.screens.MaintenanceActivitiesTabScreen
import com.example.ui.screens.ManageSectionsDialog
import com.example.ui.screens.MeterReadingsTabScreen
import com.example.ui.screens.RemarksIssuesTabScreen
import com.example.ui.screens.ReportHistoryTabScreen
import com.example.ui.screens.ReportInfoTabScreen
import com.example.ui.screens.ReportPreviewDialog
import com.example.ui.screens.SettingsBackupTabScreen
import com.example.ui.theme.PaxarMaintenanceTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
  private var incomingLinkUri by mutableStateOf<Uri?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    incomingLinkUri = intent?.data
    enableEdgeToEdge()
    setContent {
      PaxarAppRoot(
        pendingDeepLinkUri = incomingLinkUri,
        onDeepLinkConsumed = { incomingLinkUri = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    incomingLinkUri = intent.data
  }
}

@Composable
fun PaxarAppRoot(
  pendingDeepLinkUri: Uri? = null,
  onDeepLinkConsumed: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
      onUnauthenticated = {},
      scope = scope,
    )
  }

  val isCloud = currentUser != null
  val uid = currentUser?.uid ?: MaintenanceRepository.LOCAL_DEVICE_ID
  val email = currentUser?.email ?: ""
  val displayName = currentUser?.displayName ?: ""
  key(uid) {
    PaxarWorkspaceScreen(
      currentUserId = uid,
      isCloudConnected = isCloud,
      currentUserEmail = email,
      currentUserName = displayName,
      pendingDeepLinkUri = pendingDeepLinkUri,
      onDeepLinkConsumed = onDeepLinkConsumed,
    )
  }
}

@Composable
fun PaxarWorkspaceScreen(
  currentUserId: String,
  isCloudConnected: Boolean = false,
  currentUserEmail: String = "",
  currentUserName: String = "",
  pendingDeepLinkUri: Uri? = null,
  onDeepLinkConsumed: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: MainViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val db =
              if (isCloudConnected) {
                val dbId = app.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(dbId).also { fs ->
                  runCatching {
                    fs.firestoreSettings = firestoreSettings {
                      setLocalCacheSettings(persistentCacheSettings { })
                    }
                  }
                }
              } else {
                null
              }
            val repo = MaintenanceRepository(db = db, localStore = LocalBackupStore(app.applicationContext))
            MainViewModel(
              repository = repo,
              currentUserId = currentUserId,
              isCloudConnected = isCloudConnected,
              currentUserEmail = currentUserEmail,
              currentUserName = currentUserName,
              appContext = app.applicationContext,
            )
          }
        },
    )

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  var showManageSections by remember { mutableStateOf(false) }
  var showCoverEditor by remember { mutableStateOf(false) }
  var previewReport by remember { mutableStateOf<MaintenanceReport?>(null) }
  var isExportingBusy by remember { mutableStateOf(false) }

  // Camera capture state with runtime CAMERA permission
  var pendingCameraCallback by remember { mutableStateOf<((Uri) -> Unit)?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

  val takePictureLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      val uri = pendingCameraUri
      val cb = pendingCameraCallback
      if (success && uri != null && cb != null) {
        cb(uri)
      }
      pendingCameraUri = null
      pendingCameraCallback = null
    }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
      } else {
        pendingCameraCallback = null
        scope.launch { snackbarHostState.showSnackbar("Camera permission denied. Use photo gallery instead.") }
      }
    }

  fun launchCameraCapture(onCaptured: (Uri) -> Unit) {
    pendingCameraCallback = onCaptured
    val hasPerm =
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    if (hasPerm) {
      val dir = File(context.cacheDir, "camera").apply { mkdirs() }
      val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      pendingCameraUri = uri
      takePictureLauncher.launch(uri)
    } else {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  fun shareReportDirectlyToWhatsApp(report: MaintenanceReport) {
    scope.launch {
      isExportingBusy = true
      val artifacts = ReportExportEngine.generateReportArtifacts(context, report, uiState.settings)
      isExportingBusy = false
      val caption = "${uiState.settings.unitName} Daily Maintenance Report (${report.reportDate} • Shift ${report.shift})"
      ReportExportEngine.shareFileToWhatsApp(context, artifacts.pdfFile, "application/pdf", caption)
    }
  }

  fun exportPdfDirectly(report: MaintenanceReport) {
    scope.launch {
      isExportingBusy = true
      val artifacts = ReportExportEngine.generateReportArtifacts(context, report, uiState.settings)
      isExportingBusy = false
      ReportExportEngine.shareGenericFile(context, artifacts.pdfFile, "application/pdf", "Save or Share PDF")
    }
  }

  fun copyAppLink() {
    val webUrl = context.getString(R.string.app_shared_url)
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Paxar Unit-1 Link", webUrl))
    scope.launch { snackbarHostState.showSnackbar("App link copied to clipboard") }
  }

  fun shareAppLink() {
    val webUrl = context.getString(R.string.app_shared_url)
    val deepUrl = context.getString(R.string.app_deep_link_url)
    val msg =
      "PAXAR UNIT-1 – Daily Maintenance Report\nOpen App Link: $webUrl\nDirect Mobile Link: $deepUrl\n(Opens directly — no sign-up or email required)"
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
      }
    val pm = context.packageManager
    val waPkg =
      listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
        ReportExportEngine.isPackageInstalled(pm, pkg)
      }
    if (waPkg != null) {
      intent.setPackage(waPkg)
      runCatching { context.startActivity(intent) }.onFailure {
        intent.setPackage(null)
        context.startActivity(Intent.createChooser(intent, "Share Paxar Unit-1 Link"))
      }
    } else {
      context.startActivity(Intent.createChooser(intent, "Share Paxar Unit-1 Link"))
    }
  }

  fun connectCloudSync() {
    onGoogleSignInClicked(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        scope.launch { snackbarHostState.showSnackbar("Google Cloud Sync connected") }
      },
      onAuthError = { err ->
        scope.launch { snackbarHostState.showSnackbar(err) }
      },
      scope = scope,
    )
  }

  LaunchedEffect(pendingDeepLinkUri, uiState.isLoading) {
    if (!uiState.isLoading && pendingDeepLinkUri != null) {
      viewModel.applyDeepLink(pendingDeepLinkUri)
      onDeepLinkConsumed()
    }
  }

  LaunchedEffect(uiState.statusBanner, uiState.errorBanner) {
    val msg = uiState.errorBanner ?: uiState.statusBanner
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessages()
    }
  }

  val enabledTabs = remember(uiState.tabs) { uiState.tabs.filter { it.enabled }.sortedBy { it.sortOrder } }
  val activeTab = enabledTabs.firstOrNull { it.id == uiState.selectedTabId } ?: enabledTabs.firstOrNull()

  BackHandler(enabled = activeTab != null && activeTab.tabType != TabType.DASHBOARD.name) {
    val dashId = enabledTabs.firstOrNull { it.tabType == TabType.DASHBOARD.name }?.id ?: enabledTabs.firstOrNull()?.id
    if (dashId != null) viewModel.selectTab(dashId)
  }

  PaxarMaintenanceTheme(themePreset = ThemePreset.fromRaw(uiState.settings.themePreset)) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 840.dp

      Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          if (activeTab?.tabType != TabType.DASHBOARD.name) {
            Surface(tonalElevation = 2.dp, shadowElevation = 2.dp) {
              Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = uiState.settings.unitName,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.tertiary,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = activeTab?.title ?: uiState.settings.appName,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { viewModel.saveCurrentReport(finalize = true) }) {
                      Icon(Icons.Rounded.Save, contentDescription = "Save report")
                    }
                    IconButton(onClick = { previewReport = uiState.draftReport }) {
                      Icon(Icons.Rounded.Share, contentDescription = "Preview and share report")
                    }
                    IconButton(onClick = { showManageSections = true }) {
                      Icon(Icons.Rounded.DashboardCustomize, contentDescription = "Manage sections")
                    }
                  }
                }
                if (!isWide) {
                  DynamicTabStrip(
                    tabs = enabledTabs,
                    selectedTabId = activeTab?.id ?: "",
                    onSelectTab = viewModel::selectTab,
                    onAddTab = { showManageSections = true },
                  )
                }
              }
            }
          } else {
            // On Dashboard, keep status bar padding and show dynamic tab strip right below or inside compact header
            Surface(color = MaterialTheme.colorScheme.primary) {
              Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                if (!isWide) {
                  DynamicTabStrip(
                    tabs = enabledTabs,
                    selectedTabId = activeTab.id,
                    onSelectTab = viewModel::selectTab,
                    onAddTab = { showManageSections = true },
                    darkHeader = true,
                  )
                }
              }
            }
          }
        },
        bottomBar = {
          if (!isWide) {
            val dashTab = enabledTabs.firstOrNull { it.tabType == TabType.DASHBOARD.name }
            val infoTab = enabledTabs.firstOrNull { it.tabType == TabType.REPORT_INFO.name }
            val meterTab = enabledTabs.firstOrNull { it.tabType == TabType.METER_READINGS.name }
            val histTab = enabledTabs.firstOrNull { it.tabType == TabType.REPORT_HISTORY.name }
            val setTab = enabledTabs.firstOrNull { it.tabType == TabType.SETTINGS_BACKUP.name }

            NavigationBar(modifier = Modifier.navigationBarsPadding()) {
              dashTab?.let { t ->
                NavigationBarItem(
                  selected = activeTab?.id == t.id,
                  onClick = { viewModel.selectTab(t.id) },
                  icon = { Icon(Icons.Rounded.Dashboard, contentDescription = t.title) },
                  label = { Text("Home", maxLines = 1) },
                )
              }
              (meterTab ?: infoTab)?.let { t ->
                NavigationBarItem(
                  selected = activeTab?.id == t.id,
                  onClick = { viewModel.selectTab(t.id) },
                  icon = { Icon(Icons.Rounded.Speed, contentDescription = t.title) },
                  label = { Text("Meters", maxLines = 1) },
                )
              }
              histTab?.let { t ->
                NavigationBarItem(
                  selected = activeTab?.id == t.id,
                  onClick = { viewModel.selectTab(t.id) },
                  icon = { Icon(Icons.Rounded.History, contentDescription = t.title) },
                  label = { Text("History", maxLines = 1) },
                )
              }
              setTab?.let { t ->
                NavigationBarItem(
                  selected = activeTab?.id == t.id,
                  onClick = { viewModel.selectTab(t.id) },
                  icon = { Icon(Icons.Rounded.Settings, contentDescription = t.title) },
                  label = { Text("Settings", maxLines = 1) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (isWide) {
            NavigationRail(
              modifier =
                Modifier
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState())
                  .navigationBarsPadding(),
            ) {
              enabledTabs.forEach { tab ->
                NavigationRailItem(
                  selected = activeTab?.id == tab.id,
                  onClick = { viewModel.selectTab(tab.id) },
                  icon = { Icon(iconForKey(tab.iconKey), contentDescription = tab.title) },
                  label = { Text(tab.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
              }
              Spacer(Modifier.height(8.dp))
              NavigationRailItem(
                selected = false,
                onClick = { showManageSections = true },
                icon = { Icon(Icons.Rounded.DashboardCustomize, contentDescription = "Manage Sections") },
                label = { Text("Manage") },
              )
            }
          }

          Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
          ) {
            // Subtle non-interfering Avery Dennison + MAKING POSSIBLE™ watermark
            AveryWatermarkOverlay(settings = uiState.settings)

            Box(modifier = Modifier.fillMaxSize().widthIn(max = 980.dp)) {
              if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
                }
              } else if (activeTab != null) {
                when (TabType.fromRaw(activeTab.tabType)) {
                  TabType.DASHBOARD -> {
                    val metrics = remember(uiState.draftReport, uiState.settings) {
                      viewModel.computeDashboardMetrics()
                    }
                    DashboardScreen(
                      uiState = uiState,
                      metrics = metrics,
                      formatNum = viewModel::formatNum,
                      onNewReport = viewModel::startNewReport,
                      onSaveReport = { viewModel.saveCurrentReport(finalize = true) },
                      onPreviewReport = { previewReport = uiState.draftReport },
                      onShareWhatsApp = { shareReportDirectlyToWhatsApp(uiState.draftReport) },
                      onOpenManageSections = { showManageSections = true },
                      onOpenCoverEditor = { showCoverEditor = true },
                      onSyncNow = viewModel::syncPendingNow,
                      onSwitchAccount = {
                        if (isCloudConnected) {
                          signOutUser(credentialManager, scope)
                        } else {
                          connectCloudSync()
                        }
                      },
                      onCopyAppLink = ::copyAppLink,
                      onShareAppLink = ::shareAppLink,
                      onSelectTabByType = { targetType ->
                        enabledTabs.firstOrNull { it.tabType == targetType.name }?.let { viewModel.selectTab(it.id) }
                      },
                      onOpenReport = viewModel::openReportForEditing,
                      onShareSpecificReport = { previewReport = it },
                    )
                  }
                  TabType.REPORT_INFO -> {
                    ReportInfoTabScreen(
                      report = uiState.draftReport,
                      settings = uiState.settings,
                      tab = activeTab,
                      onUpdateInfo = viewModel::updateReportInfo,
                      onUpdateCustomField = viewModel::updateCustomInfoField,
                      onManageSections = { showManageSections = true },
                    )
                  }
                  TabType.METER_READINGS -> {
                    MeterReadingsTabScreen(
                      report = uiState.draftReport,
                      previousReport = uiState.reports.firstOrNull(),
                      tab = activeTab,
                      formatNum = viewModel::formatNum,
                      onUpdateMeter = { mId, prev, curr, time, notes ->
                        viewModel.updateMeterReading(mId, prev, curr, time, notes, null)
                      },
                      onAttachPhoto = viewModel::attachPhotoToMeter,
                      onRequestCameraCapture = ::launchCameraCapture,
                      onManageSections = { showManageSections = true },
                    )
                  }
                  TabType.EQUIPMENT_SYSTEM -> {
                    EquipmentSystemTabScreen(
                      tab = activeTab,
                      report = uiState.draftReport,
                      settings = uiState.settings,
                      onUpdateEquipment = viewModel::updateEquipmentStatus,
                      onAttachPhoto = viewModel::attachPhotoToEquipment,
                      onRequestCameraCapture = ::launchCameraCapture,
                      onManageSections = { showManageSections = true },
                    )
                  }
                  TabType.MAINTENANCE_ACTIVITIES -> {
                    MaintenanceActivitiesTabScreen(
                      report = uiState.draftReport,
                      settings = uiState.settings,
                      onSaveActivity = viewModel::addOrUpdateMaintenanceActivity,
                      onDeleteActivity = viewModel::deleteMaintenanceActivity,
                      onCopyPhoto = viewModel::copyActivityPhotoToInternal,
                      onRequestCameraCapture = ::launchCameraCapture,
                    )
                  }
                  TabType.REMARKS_ISSUES -> {
                    RemarksIssuesTabScreen(
                      report = uiState.draftReport,
                      settings = uiState.settings,
                      onSaveRemark = viewModel::addOrUpdateRemarkIssue,
                      onDeleteRemark = viewModel::deleteRemarkIssue,
                    )
                  }
                  TabType.REPORT_HISTORY -> {
                    ReportHistoryTabScreen(
                      reports = uiState.reports,
                      settings = uiState.settings,
                      onOpenReport = viewModel::openReportForEditing,
                      onDuplicateReport = viewModel::duplicateReport,
                      onPreviewReport = { previewReport = it },
                      onDownloadPdf = ::exportPdfDirectly,
                      onShareWhatsApp = ::shareReportDirectlyToWhatsApp,
                      onDeleteReport = viewModel::deleteSavedReport,
                    )
                  }
                  TabType.SETTINGS_BACKUP -> {
                    SettingsBackupTabScreen(
                      uiState = uiState,
                      onUpdateSettings = viewModel::updateSettings,
                      onPickCoverImage = viewModel::setCoverImageFromUri,
                      onResetCoverImage = viewModel::clearCoverImage,
                      onOpenManageSections = { showManageSections = true },
                      onSyncNow = viewModel::syncPendingNow,
                      onCopyAppLink = ::copyAppLink,
                      onShareAppLink = ::shareAppLink,
                      onExportBackup = {
                        val file = viewModel.exportFullBackupFile()
                        if (file != null) {
                          ReportExportEngine.shareGenericFile(context, file, "application/json", "Save Paxar Unit-1 Backup")
                        }
                      },
                      onRestoreBackupUri = viewModel::importBackupFromUri,
                      onAddAttachment = viewModel::addAttachment,
                      onDeleteAttachment = viewModel::deleteAttachment,
                      onRequestCameraCapture = ::launchCameraCapture,
                      onConnectCloudSync = ::connectCloudSync,
                      onSignOut = {
                        signOutUser(credentialManager, scope)
                      },
                    )
                  }
                  TabType.CUSTOM -> {
                    CustomTabScreen(
                      tab = activeTab,
                      report = uiState.draftReport,
                      settings = uiState.settings,
                      formatNum = viewModel::formatNum,
                      onUpdateMeter = { mId, prev, curr, time, notes ->
                        viewModel.updateMeterReading(mId, prev, curr, time, notes, null)
                      },
                      onUpdateEquipment = viewModel::updateEquipmentStatus,
                      onUpdateCustomSectionField = viewModel::updateCustomSectionField,
                      onManageSections = { showManageSections = true },
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (isExportingBusy) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(shape = RoundedCornerShape(16.dp)) {
            Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
              CircularProgressIndicator(modifier = Modifier.size(26.dp))
              Spacer(Modifier.width(12.dp))
              Text("Generating formatted report…")
            }
          }
        }
      }
    }
  }

  if (showManageSections) {
    ManageSectionsDialog(
      tabs = uiState.tabs,
      onAddTab = viewModel::addTab,
      onRenameTab = viewModel::renameTab,
      onToggleTabEnabled = viewModel::toggleTabEnabled,
      onMoveTab = viewModel::moveTab,
      onDeleteTab = viewModel::deleteTab,
      onAddSection = viewModel::addSectionToTab,
      onUpdateSections = viewModel::updateTabSections,
      onAddEquipment = viewModel::addEquipmentToSection,
      onRemoveEquipment = viewModel::removeEquipmentFromSection,
      onAddMeter = viewModel::addMeterToSection,
      onRemoveMeter = viewModel::removeMeterFromSection,
      onAddCustomField = viewModel::addCustomFieldToSection,
      onRemoveCustomField = viewModel::removeCustomFieldFromSection,
      onRestoreDefaults = viewModel::restoreDefaultTemplates,
      onDismiss = { showManageSections = false },
    )
  }

  if (showCoverEditor) {
    CoverQuickEditorDialog(
      coverScale = uiState.settings.coverScale.toFloat(),
      coverOffsetY = uiState.settings.coverOffsetY.toFloat(),
      onPickCover = viewModel::setCoverImageFromUri,
      onResetCover = viewModel::clearCoverImage,
      onScaleChange = { v -> viewModel.updateSettings { it.copy(coverScale = v.toDouble()) } },
      onOffsetChange = { v -> viewModel.updateSettings { it.copy(coverOffsetY = v.toDouble()) } },
      onDismiss = { showCoverEditor = false },
    )
  }

  previewReport?.let { rep ->
    ReportPreviewDialog(
      report = rep,
      settings = uiState.settings,
      onDismiss = { previewReport = null },
    )
  }
}

@Composable
private fun DynamicTabStrip(
  tabs: List<TabTemplate>,
  selectedTabId: String,
  onSelectTab: (String) -> Unit,
  onAddTab: () -> Unit,
  darkHeader: Boolean = false,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    tabs.forEach { tab ->
      val selected = tab.id == selectedTabId
      val bg =
        when {
          selected && darkHeader -> Color.White
          selected -> MaterialTheme.colorScheme.primary
          darkHeader -> Color.White.copy(alpha = 0.14f)
          else -> MaterialTheme.colorScheme.surfaceVariant
        }
      val fg =
        when {
          selected && darkHeader -> MaterialTheme.colorScheme.primary
          selected -> Color.White
          darkHeader -> Color.White
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
      Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier =
          Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onSelectTab(tab.id) }
            .testTag("tab_pill_${tab.id}"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
          Icon(iconForKey(tab.iconKey), contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(5.dp))
          Text(tab.title, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
      }
    }

    Surface(
      color = if (darkHeader) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
      shape = RoundedCornerShape(50),
      modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onAddTab).testTag("tab_strip_manage_btn"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      ) {
        Icon(
          Icons.Rounded.Add,
          contentDescription = "Manage tabs",
          tint = if (darkHeader) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
          "Tabs",
          color = if (darkHeader) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }
  }
}

@Composable
private fun CoverQuickEditorDialog(
  coverScale: Float,
  coverOffsetY: Float,
  onPickCover: (Uri) -> Unit,
  onResetCover: () -> Unit,
  onScaleChange: (Float) -> Unit,
  onOffsetChange: (Float) -> Unit,
  onDismiss: () -> Unit,
) {
  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) onPickCover(uri)
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Customize Dashboard Cover") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.weight(1f),
          ) { Text("Upload / Replace") }
          OutlinedButton(onClick = onResetCover, modifier = Modifier.weight(1f)) { Text("Default") }
        }
        Text("Resize Zoom (${String.format("%.2fx", coverScale)})", style = MaterialTheme.typography.labelLarge)
        Slider(value = coverScale, onValueChange = onScaleChange, valueRange = 0.7f..2.0f)
        Text("Reposition Vertical (${String.format("%.2f", coverOffsetY)})", style = MaterialTheme.typography.labelLarge)
        Slider(value = coverOffsetY, onValueChange = onOffsetChange, valueRange = -1.0f..1.0f)
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
  )
}

private fun iconForKey(key: String): ImageVector =
  when (key) {
    "dashboard" -> Icons.Rounded.Dashboard
    "assignment" -> Icons.Rounded.Description
    "speed" -> Icons.Rounded.Speed
    "electric_bolt" -> Icons.Rounded.ElectricBolt
    "air" -> Icons.Rounded.Air
    "ac_unit" -> Icons.Rounded.AcUnit
    "power" -> Icons.Rounded.Power
    "battery_charging_full" -> Icons.Rounded.BatteryChargingFull
    "solar_power" -> Icons.Rounded.SolarPower
    "water_drop" -> Icons.Rounded.WaterDrop
    "engineering" -> Icons.Rounded.Engineering
    "warning" -> Icons.Rounded.Warning
    "history" -> Icons.Rounded.History
    "settings" -> Icons.Rounded.Settings
    else -> Icons.Rounded.Build
  }
