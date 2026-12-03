package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.WorkspaceSettings
import com.example.ui.theme.LocalIndustrialColors
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusBlueFg
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenFg
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedFg
import com.example.ui.theme.StatusYellowBg
import com.example.ui.theme.StatusYellowFg

/**
 * Vector recreation of the Avery Dennison interlocking triangle emblem.
 */
@Composable
fun AveryTriangleLogo(
  color: Color,
  modifier: Modifier = Modifier,
  strokeWidthRatio: Float = 0.095f,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * strokeWidthRatio, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Outer rounded triangle loop
    val outer =
      Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.88f, h * 0.84f)
        lineTo(w * 0.12f, h * 0.84f)
        close()
      }
    drawPath(outer, color = color, style = stroke)

    // Inner interlocking geometric bars inspired by the Avery Dennison mark
    drawLine(
      color = color,
      start = Offset(w * 0.50f, h * 0.30f),
      end = Offset(w * 0.72f, h * 0.72f),
      strokeWidth = w * strokeWidthRatio,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = color,
      start = Offset(w * 0.34f, h * 0.62f),
      end = Offset(w * 0.64f, h * 0.62f),
      strokeWidth = w * strokeWidthRatio,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = color,
      start = Offset(w * 0.50f, h * 0.30f),
      end = Offset(w * 0.30f, h * 0.72f),
      strokeWidth = w * strokeWidthRatio,
      cap = StrokeCap.Round,
    )
  }
}

/**
 * Subtle, non-interfering Avery Dennison + MAKING POSSIBLE™ watermark layer.
 */
@Composable
fun AveryWatermarkOverlay(
  settings: WorkspaceSettings,
  modifier: Modifier = Modifier,
) {
  if (!settings.showWatermark) return
  val opacity = settings.watermarkOpacity.toFloat().coerceIn(0.03f, 0.35f)
  val markColor = MaterialTheme.colorScheme.primary.copy(alpha = opacity)
  val redMarkColor = LocalIndustrialColors.current.accentRed.copy(alpha = opacity * 1.1f)

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.graphicsLayer { rotationZ = -18f },
    ) {
      AveryTriangleLogo(
        color = redMarkColor,
        modifier = Modifier.size(160.dp),
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text = settings.companyName.uppercase(),
        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 3.sp),
        color = markColor,
        fontWeight = FontWeight.ExtraBold,
      )
      Text(
        text = settings.slogan,
        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.sp),
        color = redMarkColor,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun StatusBadgeChip(
  status: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val (bg, fg) = statusColorsFor(status)
  val shape = RoundedCornerShape(50)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    modifier =
      modifier
        .clip(shape)
        .background(bg)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 10.dp, vertical = 5.dp),
  ) {
    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(fg))
    Text(
      text = status,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

fun statusColorsFor(status: String): Pair<Color, Color> {
  val s = status.trim().lowercase()
  return when {
    s.contains("run") || s.contains("normal") || s.contains("completed") || s.contains("ok") ->
      StatusGreenBg to StatusGreenFg
    s.contains("stop") || s.contains("fault") || s.contains("critical") || s.contains("high") ->
      StatusRedBg to StatusRedFg
    s.contains("maint") || s.contains("warn") || s.contains("pending") || s.contains("follow") ->
      StatusYellowBg to StatusYellowFg
    else -> StatusBlueBg to StatusBlueFg
  }
}

@Composable
fun DashboardCoverHeader(
  settings: WorkspaceSettings,
  currentDateTime: String,
  isCloudConnected: Boolean,
  userEmail: String,
  isOnline: Boolean,
  pendingSyncCount: Int,
  isSyncing: Boolean,
  onEditCoverClick: () -> Unit,
  onSyncClick: () -> Unit,
  onSwitchAccountClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ext = LocalIndustrialColors.current
  val scale = settings.coverScale.toFloat().coerceIn(0.5f, 2.5f)
  val offsetYFraction = settings.coverOffsetY.toFloat().coerceIn(-1f, 1f)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
        .background(
          Brush.linearGradient(
            listOf(ext.headerGradientStart, ext.headerGradientEnd)
          )
        )
  ) {
    // Cover Image Layer (custom uploaded or bundled Avery Dennison banner at subtle opacity)
    if (!settings.coverImageUri.isNullOrBlank()) {
      AsyncImage(
        model = settings.coverImageUri,
        contentDescription = "Dashboard cover image",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .matchParentSize()
            .alpha(0.32f)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              translationY = offsetYFraction * 120f
            },
      )
    } else {
      Image(
        painter = painterResource(id = R.drawable.ad_cover_banner),
        contentDescription = "Avery Dennison banner",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .matchParentSize()
            .alpha(0.24f)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              translationY = offsetYFraction * 120f
            },
      )
    }

    // Readability scrim
    Box(
      modifier =
        Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              listOf(
                ext.headerGradientStart.copy(alpha = 0.72f),
                ext.headerGradientEnd.copy(alpha = 0.90f),
              )
            )
          )
    )

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              AveryTriangleLogo(color = Color.White, modifier = Modifier.size(24.dp))
            }
          }
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = "${settings.companyName}  •  ${settings.unitName}",
              color = Color.White.copy(alpha = 0.88f),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
            )
            Text(
              text = settings.slogan,
              color = Color(0xFFFFB4BE),
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          // Sync status pill
          Surface(
            color =
              when {
                !isCloudConnected -> Color.White.copy(alpha = 0.16f)
                !isOnline -> StatusYellowBg.copy(alpha = 0.22f)
                pendingSyncCount > 0 -> StatusBlueBg.copy(alpha = 0.24f)
                else -> StatusGreenBg.copy(alpha = 0.22f)
              },
            shape = RoundedCornerShape(50),
            modifier =
              Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = if (isCloudConnected) onSyncClick else onSwitchAccountClick)
                .testTag("sync_status_pill"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector =
                  when {
                    !isCloudConnected -> Icons.Rounded.CloudDone
                    isSyncing -> Icons.Rounded.Sync
                    !isOnline -> Icons.Rounded.CloudOff
                    else -> Icons.Rounded.CloudDone
                  },
                contentDescription = "Sync status",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text =
                  when {
                    !isCloudConnected -> "Device Mode"
                    isSyncing -> "Syncing"
                    !isOnline -> "Offline"
                    pendingSyncCount > 0 -> "Sync ($pendingSyncCount)"
                    else -> "Synced"
                  },
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }

          Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
            modifier =
              Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onEditCoverClick)
                .testTag("edit_cover_button"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Customize cover image",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("Cover", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      Text(
        text = "Daily Maintenance Report",
        color = Color.White,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(4.dp))
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Schedule,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.78f),
          modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = currentDateTime,
          color = Color.White.copy(alpha = 0.86f),
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      Spacer(Modifier.height(10.dp))
      Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        modifier =
          Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onSwitchAccountClick)
            .testTag("header_email_switch_pill"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccountCircle,
            contentDescription = "Storage mode",
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              if (isCloudConnected && userEmail.isNotBlank()) userEmail
              else "No Email Needed • Local Storage",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = if (isCloudConnected) "Switch Google email account" else "Optional cloud sync",
            tint = Color(0xFFFFB4BE),
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }
  }
}

@Composable
fun SectionCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 16.dp,
  content: @Composable () -> Unit,
) {
  val ext = LocalIndustrialColors.current
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, ext.cardBorder, RoundedCornerShape(cornerRadius)),
    shape = RoundedCornerShape(cornerRadius),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    content = content,
  )
}
