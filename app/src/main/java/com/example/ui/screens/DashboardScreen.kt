package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MaintenanceReport
import com.example.data.TabType
import com.example.ui.DashboardMetrics
import com.example.ui.MainUiState
import com.example.ui.components.DashboardCoverHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadgeChip
import com.example.ui.theme.AveryRed
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusBlueFg
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenFg
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedFg
import com.example.ui.theme.StatusYellowBg
import com.example.ui.theme.StatusYellowFg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  uiState: MainUiState,
  metrics: DashboardMetrics,
  formatNum: (Double) -> String,
  onNewReport: () -> Unit,
  onSaveReport: () -> Unit,
  onPreviewReport: () -> Unit,
  onShareWhatsApp: () -> Unit,
  onOpenManageSections: () -> Unit,
  onOpenCoverEditor: () -> Unit,
  onSyncNow: () -> Unit,
  onSwitchAccount: () -> Unit,
  onCopyAppLink: () -> Unit,
  onShareAppLink: () -> Unit,
  onSelectTabByType: (TabType) -> Unit,
  onOpenReport: (MaintenanceReport) -> Unit,
  onShareSpecificReport: (MaintenanceReport) -> Unit,
  modifier: Modifier = Modifier,
) {
  var summaryPeriod by remember { mutableStateOf("Daily") }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      DashboardCoverHeader(
        settings = uiState.settings,
        currentDateTime = uiState.currentDateTime,
        isCloudConnected = uiState.isCloudConnected,
        userEmail = uiState.userEmail,
        isOnline = uiState.isOnline,
        pendingSyncCount = uiState.pendingSyncCount,
        isSyncing = uiState.isSyncing,
        onEditCoverClick = onOpenCoverEditor,
        onSyncClick = onSyncNow,
        onSwitchAccountClick = onSwitchAccount,
      )
    }

    // Active Smart Alerts Banner (Low Diesel Stock / Equipment Faults / Stops)
    if (metrics.faultAlerts.isNotEmpty() || metrics.pendingIssuesCount > 0) {
      item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          Surface(
            color = StatusRedBg.copy(alpha = 0.72f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusRedFg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Active Plant Alerts (${metrics.faultAlerts.size + (if (metrics.pendingIssuesCount > 0) 1 else 0)})",
                  style = MaterialTheme.typography.titleMedium,
                  color = StatusRedFg,
                  fontWeight = FontWeight.Bold,
                )
              }
              metrics.faultAlerts.take(4).forEach { alert ->
                Text("• $alert", style = MaterialTheme.typography.bodyMedium, color = StatusRedFg)
              }
              if (metrics.pendingIssuesCount > 0) {
                Text(
                  "• ${metrics.pendingIssuesCount} pending remark/maintenance issue(s) open",
                  style = MaterialTheme.typography.bodyMedium,
                  color = StatusRedFg,
                )
              }
            }
          }
        }
      }
    }

    // Quick Action Buttons
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Button(
            onClick = onSaveReport,
            enabled = !uiState.isSaving,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("dash_save_report_btn"),
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (uiState.isSaving) "Saving..." else "Save Report")
          }
          Button(
            onClick = onShareWhatsApp,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("dash_whatsapp_btn"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share WhatsApp")
          }
          FilledTonalButton(
            onClick = onPreviewReport,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("dash_preview_btn"),
          ) {
            Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Preview PDF/PNG")
          }
          FilledTonalButton(
            onClick = onNewReport,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("dash_new_report_btn"),
          ) {
            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("New Report")
          }
          OutlinedButton(
            onClick = onOpenManageSections,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("dash_manage_sections_btn"),
          ) {
            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Manage Sections")
          }
        }
      }
    }

    // KPI Bento Grid
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Plant Telemetry Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiCard(
            title = "Total Equipment",
            value = metrics.totalEquipment.toString(),
            subtitle = "Monitored assets",
            icon = Icons.Rounded.PrecisionManufacturing,
            bg = StatusBlueBg,
            fg = StatusBlueFg,
            modifier = Modifier.weight(1f).clickable { onSelectTabByType(TabType.EQUIPMENT_SYSTEM) },
          )
          KpiCard(
            title = "Running",
            value = metrics.runningCount.toString(),
            subtitle = "Normal / Auto",
            icon = Icons.Rounded.CheckCircle,
            bg = StatusGreenBg,
            fg = StatusGreenFg,
            modifier = Modifier.weight(1f).clickable { onSelectTabByType(TabType.EQUIPMENT_SYSTEM) },
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiCard(
            title = "Stopped / Fault",
            value = metrics.stoppedCount.toString(),
            subtitle = "Needs attention",
            icon = Icons.Rounded.PauseCircle,
            bg = StatusRedBg,
            fg = StatusRedFg,
            modifier = Modifier.weight(1f).clickable { onSelectTabByType(TabType.EQUIPMENT_SYSTEM) },
          )
          KpiCard(
            title = "Maintenance",
            value = metrics.underMaintenanceCount.toString(),
            subtitle = "Active service",
            icon = Icons.Rounded.Build,
            bg = StatusYellowBg,
            fg = StatusYellowFg,
            modifier = Modifier.weight(1f).clickable { onSelectTabByType(TabType.EQUIPMENT_SYSTEM) },
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiCard(
            title = "Daily Activities",
            value = metrics.totalActivities.toString(),
            subtitle = "Logged tasks",
            icon = Icons.Rounded.Engineering,
            bg = MaterialTheme.colorScheme.primaryContainer,
            fg = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f).clickable { onSelectTabByType(TabType.MAINTENANCE_ACTIVITIES) },
          )
          KpiCard(
            title = "Pending Issues",
            value = metrics.pendingIssuesCount.toString(),
            subtitle = "Open remarks",
            icon = Icons.Rounded.ErrorOutline,
            bg = if (metrics.pendingIssuesCount > 0) StatusYellowBg else StatusGreenBg,
            fg = if (metrics.pendingIssuesCount > 0) StatusYellowFg else StatusGreenFg,
            modifier = Modifier.weight(1f).clickable { onSelectTabByType(TabType.REMARKS_ISSUES) },
          )
        }
      }
    }

    // Current Fuel Stock & Latest Meter Readings
    item {
      Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Fuel Stock & Latest Meter Readings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "Edit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onSelectTabByType(TabType.METER_READINGS) }.padding(4.dp),
              )
            }

            // Fuel stock gauge bar
            Surface(
              color = if (metrics.isLowDiesel) StatusRedBg.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Rounded.LocalGasStation,
                      contentDescription = null,
                      tint = if (metrics.isLowDiesel) StatusRedFg else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Current Diesel Stock", style = MaterialTheme.typography.labelLarge)
                  }
                  Text(
                    text = "${formatNum(metrics.currentFuelLiters)} Liter",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (metrics.isLowDiesel) StatusRedFg else MaterialTheme.colorScheme.primary,
                  )
                }
                val cap = (uiState.settings.lowDieselThresholdLiters * 4.0).coerceAtLeast(1000.0)
                LinearProgressIndicator(
                  progress = { (metrics.currentFuelLiters / cap).toFloat().coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                  color = if (metrics.isLowDiesel) AveryRed else StatusGreenFg,
                )
              }
            }

            uiState.draftReport.meterReadings.forEach { meter ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(meter.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                  Text(
                    "Prev: ${formatNum(meter.previousReading)} ${meter.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text =
                      if (meter.currentReading > 0.0) "${formatNum(meter.currentReading)} ${meter.unit}"
                      else "Pending entry",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (meter.currentReading > 0.0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (meter.consumption != 0.0) {
                    Text(
                      text = "Δ ${formatNum(meter.consumption)} ${meter.unit}",
                      style = MaterialTheme.typography.labelSmall,
                      color = StatusGreenFg,
                    )
                  }
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }
          }
        }
      }
    }

    // Daily / Weekly / Monthly Summary Card
    item {
      Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        val summary = remember(uiState.reports, uiState.draftReport, summaryPeriod) {
          computePeriodSummary(uiState.reports + uiState.draftReport, summaryPeriod)
        }
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Performance Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Daily", "Weekly", "Monthly").forEach { p ->
                  FilterChip(
                    selected = summaryPeriod == p,
                    onClick = { summaryPeriod = p },
                    label = { Text(p, style = MaterialTheme.typography.labelSmall) },
                  )
                }
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              SummaryStatBox("Reports", summary.reportCount.toString(), Modifier.weight(1f))
              SummaryStatBox("Elec. kWh", formatNum(summary.electricityKwh), Modifier.weight(1f))
              SummaryStatBox("Solar kWh", formatNum(summary.solarKwh), Modifier.weight(1f))
              SummaryStatBox("Maint. Jobs", summary.activitiesCount.toString(), Modifier.weight(1f))
            }
          }
        }
      }
    }

    // Recent Reports
    item {
      Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Recent Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "View All",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onSelectTabByType(TabType.REPORT_HISTORY) }.padding(4.dp),
              )
            }

            if (uiState.reports.isEmpty()) {
              Text(
                text = "No saved reports yet. Fill in Report Information & Meter Readings, then tap Save Report.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              uiState.reports.take(4).forEach { rep ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(12.dp),
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { onOpenReport(rep) },
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${rep.reportDate} • Shift ${rep.shift}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "By ${rep.preparedBy.ifBlank { "Engineer" }} • ${rep.equipmentStatuses.size} units • ${rep.maintenanceActivities.size} jobs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      StatusBadgeChip(rep.reportStatus)
                      Icon(
                        Icons.Rounded.PictureAsPdf,
                        contentDescription = "Share report",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp).clickable { onShareSpecificReport(rep) },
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

    // Team Link & Multi-User Email Cloud Access
    item {
      Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionCard {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text("App Link & Email Cloud Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
              text =
                if (uiState.isCloudConnected) {
                  "Cloud Email: ${uiState.userEmail.ifBlank { "Google Account" }} (auto-synced)"
                } else {
                  "Running in Instant Local Mode — works directly with zero email or sign-up. Optional Google Cloud backup available anytime."
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onCopyAppLink,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dash_copy_app_link_btn"),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy App Link")
              }
              FilledTonalButton(
                onClick = onShareAppLink,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dash_share_app_link_btn"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Team Link")
              }
              OutlinedButton(
                onClick = onSwitchAccount,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dash_switch_email_btn"),
              ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (uiState.isCloudConnected) "Switch Email" else "Optional Cloud Sync")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  bg: Color,
  fg: Color,
  modifier: Modifier = Modifier,
) {
  SectionCard(modifier = modifier) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(bg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SummaryStatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    shape = RoundedCornerShape(10.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
  }
}

private data class PeriodSummary(
  val reportCount: Int,
  val electricityKwh: Double,
  val solarKwh: Double,
  val activitiesCount: Int,
)

private fun computePeriodSummary(all: List<MaintenanceReport>, period: String): PeriodSummary {
  val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  val cal = Calendar.getInstance()
  val cutoffDays =
    when (period) {
      "Daily" -> 0
      "Weekly" -> 7
      else -> 30
    }
  cal.add(Calendar.DAY_OF_YEAR, -cutoffDays)
  val cutoffStr = fmt.format(cal.time)
  val filtered = all.distinctBy { it.id }.filter { it.reportDate >= cutoffStr }
  val elec =
    filtered.sumOf { rep ->
      rep.meterReadings.firstOrNull { it.label.contains("Electricity", true) }?.consumption ?: 0.0
    }
  val solar =
    filtered.sumOf { rep ->
      rep.meterReadings.firstOrNull { it.label.contains("Solar", true) }?.consumption ?: 0.0
    }
  val jobs = filtered.sumOf { it.maintenanceActivities.size }
  return PeriodSummary(filtered.size, elec, solar, jobs)
}
