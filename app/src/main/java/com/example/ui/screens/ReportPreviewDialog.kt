package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MaintenanceReport
import com.example.data.WorkspaceSettings
import com.example.reporting.GeneratedReportArtifacts
import com.example.reporting.ReportExportEngine

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportPreviewDialog(
  report: MaintenanceReport,
  settings: WorkspaceSettings,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var artifacts by remember { mutableStateOf<GeneratedReportArtifacts?>(null) }
  var caption by remember(report.id) {
    mutableStateOf(
      "${settings.unitName} Daily Maintenance Report (${report.reportDate} • Shift ${report.shift})"
    )
  }

  LaunchedEffect(report, settings) {
    artifacts = ReportExportEngine.generateReportArtifacts(context, report, settings)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Report Preview (${artifacts?.pageBitmaps?.size ?: 0} pg)", fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onDismiss) {
              Icon(Icons.Rounded.Close, contentDescription = "Close preview")
            }
          },
        )
      },
      bottomBar = {
        val ready = artifacts
        if (ready != null) {
          Surface(tonalElevation = 4.dp, shadowElevation = 6.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Optional WhatsApp Caption") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Button(
                  onClick = {
                    ReportExportEngine.shareFileToWhatsApp(
                      context = context,
                      file = ready.pdfFile,
                      mimeType = "application/pdf",
                      caption = caption,
                    )
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("preview_whatsapp_pdf_btn"),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("WhatsApp PDF")
                }
                Button(
                  onClick = {
                    ReportExportEngine.shareFileToWhatsApp(
                      context = context,
                      file = ready.pngFile,
                      mimeType = "image/png",
                      caption = caption,
                    )
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0369A1)),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("preview_whatsapp_png_btn"),
                ) {
                  Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("WhatsApp PNG")
                }
                OutlinedButton(
                  onClick = {
                    ReportExportEngine.printPdfReport(
                      context = context,
                      pdfFile = ready.pdfFile,
                      jobName = "Paxar_Unit1_${report.reportDate}",
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Print / Save PDF")
                }
                OutlinedButton(
                  onClick = {
                    ReportExportEngine.shareGenericFile(
                      context = context,
                      file = ready.pdfFile,
                      mimeType = "application/pdf",
                      title = "Save or Export PDF",
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Export PDF")
                }
              }
            }
          }
        }
      },
    ) { padding ->
      val ready = artifacts
      if (ready == null) {
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(10.dp))
            Text("Rendering multi-page branded report…")
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().background(Color(0xFFE2E8F0)).padding(padding).padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          itemsIndexed(ready.pageBitmaps) { index, bmp ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                "Page ${index + 1} of ${ready.pageBitmaps.size}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Report page ${index + 1}",
                contentScale = ContentScale.FillWidth,
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .aspectRatio(1240f / 1754f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(8.dp)),
              )
            }
          }
        }
      }
    }
  }
}
