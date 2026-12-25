package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ProtocolType
import com.example.data.model.TrafficSample
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.ElectricVioletLight
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldContainer
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.TextSecondary

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  borderColor: Color = CardBorder,
  containerColor: Color = CardSurface,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(20.dp)
  val cardModifier =
    if (onClick != null) {
      modifier.clip(shape).clickable(onClick = onClick)
    } else {
      modifier
    }
  Surface(
    modifier = cardModifier,
    shape = shape,
    color = containerColor.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.72f)),
    tonalElevation = 2.dp,
  ) {
    Column(content = content)
  }
}

@Composable
fun EarthHorizonBanner(
  modifier: Modifier = Modifier,
  contentDescription: String,
) {
  val previewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_earth_horizon) else null
  Box(modifier = modifier) {
    AsyncImage(
      model = R.drawable.img_earth_horizon,
      contentDescription = contentDescription,
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(0xFF090B1A).copy(alpha = 0.25f),
                Color(0xFF090B1A).copy(alpha = 0.78f),
                MaterialTheme.colorScheme.background,
              )
            )
          )
    )
  }
}

@Composable
fun BrandLogoImage(
  modifier: Modifier = Modifier,
  size: Dp = 64.dp,
  contentDescription: String,
) {
  val previewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.ic_threexui_logo) else null
  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = Color(0xFF0D132B),
    border = BorderStroke(1.5.dp, ElectricViolet.copy(alpha = 0.65f)),
    shadowElevation = 10.dp,
  ) {
    AsyncImage(
      model = R.drawable.ic_threexui_logo,
      contentDescription = contentDescription,
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
fun KpiStatCard(
  icon: ImageVector,
  iconTint: Color,
  iconBg: Color,
  value: String,
  label: String,
  accentDotColor: Color? = null,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  GlassCard(modifier = modifier, onClick = onClick) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (accentDotColor != null) {
            Spacer(modifier = Modifier.width(5.dp))
            Box(
              modifier = Modifier.size(6.dp).clip(CircleShape).background(accentDotColor)
            )
          }
        }
      }
    }
  }
}

@Composable
fun GlowingStatusRing(
  isHealthy: Boolean,
  modifier: Modifier = Modifier,
  ringSize: Dp = 112.dp,
) {
  val accent = if (isHealthy) NeonEmerald else AmberGlow
  val transition = rememberInfiniteTransition(label = "pulse_ring")
  val pulse by transition.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_scale",
  )

  Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            accent.copy(alpha = 0.34f * pulse),
            accent.copy(alpha = 0.08f * pulse),
            Color.Transparent,
          ),
          center = center,
          radius = radius,
        ),
        radius = radius,
      )
      drawCircle(
        color = accent.copy(alpha = 0.25f),
        radius = radius * 0.78f,
        style = Stroke(width = 8.dp.toPx()),
      )
      drawCircle(
        color = accent,
        radius = radius * 0.66f,
        style = Stroke(width = 4.dp.toPx()),
      )
      drawCircle(
        color = Color(0xFF0A1426).copy(alpha = 0.9f),
        radius = radius * 0.60f,
      )
    }
    Icon(
      imageVector = Icons.Rounded.PowerSettingsNew,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.size(34.dp),
    )
  }
}

@Composable
fun TrafficDonutChart(
  fraction: Float,
  centerText: String,
  modifier: Modifier = Modifier,
  size: Dp = 74.dp,
  progressColor: Color = NeonEmerald,
) {
  val clamped = fraction.coerceIn(0f, 1f)
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 8.dp.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
      val topLeft = Offset(inset, inset)
      drawArc(
        color = Color(0xFF252C57),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      val sweep = (clamped * 360f).coerceAtLeast(if (clamped > 0f) 10f else 0f)
      drawArc(
        brush = Brush.sweepGradient(listOf(ElectricVioletLight, progressColor, progressColor)),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    Text(
      text = centerText,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
    )
  }
}

@Composable
fun TrafficSparkline(
  samples: List<TrafficSample>,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (samples.isEmpty()) {
      drawLine(
        color = ElectricViolet.copy(alpha = 0.35f),
        start = Offset(0f, h * 0.8f),
        end = Offset(w, h * 0.8f),
        strokeWidth = 2.dp.toPx(),
      )
      return@Canvas
    }
    val values =
      if (samples.size == 1) {
        val v = samples.first().rateBytesPerSec.toFloat().coerceAtLeast(1f)
        listOf(v * 0.6f, v)
      } else {
        samples.map { it.rateBytesPerSec.toFloat() }
      }
    val maxVal = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    val stepX = w / (values.size - 1).coerceAtLeast(1)

    val points = values.mapIndexed { idx, v ->
      val normalized = (v / maxVal).coerceIn(0f, 1f)
      val y = h - (normalized * h * 0.78f) - h * 0.10f
      Offset(idx * stepX, y)
    }

    val linePath = Path().apply {
      moveTo(points.first().x, points.first().y)
      for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val cx = (prev.x + curr.x) / 2f
        cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
      }
    }

    val fillPath = Path().apply {
      addPath(linePath)
      lineTo(points.last().x, h)
      lineTo(points.first().x, h)
      close()
    }

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(ElectricVioletLight.copy(alpha = 0.45f), Color.Transparent),
      ),
    )
    drawPath(
      path = linePath,
      brush = Brush.horizontalGradient(listOf(ElectricViolet, ElectricVioletLight, NeonEmerald)),
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

@Composable
fun ProtocolBadge(protocol: ProtocolType, modifier: Modifier = Modifier) {
  val (fg, bg) =
    when (protocol) {
      ProtocolType.VLESS -> ElectricVioletLight to ElectricVioletContainer
      ProtocolType.VMESS -> SkyBlue to SkyBlueContainer
      ProtocolType.TROJAN -> AmberGlow to AmberContainer
      ProtocolType.SHADOWSOCKS -> PurpleGlow to PurpleContainer
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
  ) {
    Text(
      text = protocol.displayName,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun StatusPill(
  text: String,
  color: Color,
  backgroundColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = backgroundColor,
    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun QuickActionTile(
  icon: ImageVector,
  iconColor: Color,
  iconBg: Color,
  label: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  GlassCard(modifier = modifier, onClick = onClick) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconColor,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ErrorBanner(text: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = CoralContainer,
    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = CoralError,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    )
  }
}

@Composable
fun WarningBanner(text: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = AmberContainer,
    border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = AmberGlow,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    )
  }
}
