package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineInk
import com.example.ui.theme.SignalVermilion

/**
 * Minimal rangefinder camera frame inspired by mechanical optics:
 * thin hairline corner brackets and faint rule-of-thirds ticks.
 */
@Composable
fun RangefinderFrame(
    isAnalyzing: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isAnalyzing) SignalVermilion else Color.White.copy(alpha = 0.82f)
    val guideColor = Color.White.copy(alpha = if (isAnalyzing) 0.12f else 0.18f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cornerLen = (minOf(w, h) * 0.11f).coerceAtLeast(20.dp.toPx())
        val strokeW = 1.5.dp.toPx()
        val inset = strokeW / 2f

        // Crisp 90-degree corner brackets
        drawLine(lineColor, Offset(inset, inset + cornerLen), Offset(inset, inset), strokeW, StrokeCap.Square)
        drawLine(lineColor, Offset(inset, inset), Offset(inset + cornerLen, inset), strokeW, StrokeCap.Square)

        drawLine(lineColor, Offset(w - inset - cornerLen, inset), Offset(w - inset, inset), strokeW, StrokeCap.Square)
        drawLine(lineColor, Offset(w - inset, inset), Offset(w - inset, inset + cornerLen), strokeW, StrokeCap.Square)

        drawLine(lineColor, Offset(inset, h - inset - cornerLen), Offset(inset, h - inset), strokeW, StrokeCap.Square)
        drawLine(lineColor, Offset(inset, h - inset), Offset(inset + cornerLen, h - inset), strokeW, StrokeCap.Square)

        drawLine(lineColor, Offset(w - inset - cornerLen, h - inset), Offset(w - inset, h - inset), strokeW, StrokeCap.Square)
        drawLine(lineColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - cornerLen), strokeW, StrokeCap.Square)

        // Faint rule-of-thirds hairline ticks
        val thirdW = w / 3f
        val thirdH = h / 3f
        val tick = 5.dp.toPx()
        val guideStroke = 0.75.dp.toPx()
        drawLine(guideColor, Offset(thirdW, 0f), Offset(thirdW, tick), guideStroke)
        drawLine(guideColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, tick), guideStroke)
        drawLine(guideColor, Offset(thirdW, h - tick), Offset(thirdW, h), guideStroke)
        drawLine(guideColor, Offset(thirdW * 2, h - tick), Offset(thirdW * 2, h), guideStroke)
        drawLine(guideColor, Offset(0f, thirdH), Offset(tick, thirdH), guideStroke)
        drawLine(guideColor, Offset(0f, thirdH * 2), Offset(tick, thirdH * 2), guideStroke)
        drawLine(guideColor, Offset(w - tick, thirdH), Offset(w, thirdH), guideStroke)
        drawLine(guideColor, Offset(w - tick, thirdH * 2), Offset(w, thirdH * 2), guideStroke)

        // Tiny center focus crosshair
        val cx = w / 2f
        val cy = h / 2f
        val ch = 6.dp.toPx()
        drawLine(lineColor.copy(alpha = 0.6f), Offset(cx - ch, cy), Offset(cx + ch, cy), 1.dp.toPx())
        drawLine(lineColor.copy(alpha = 0.6f), Offset(cx, cy - ch), Offset(cx, cy + ch), 1.dp.toPx())
        if (isAnalyzing) {
            drawCircle(color = SignalVermilion, radius = 3.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

/**
 * Editorial rectangular stamp badge for categories, rarity, and hazard levels.
 */
@Composable
fun StampTag(
    label: String,
    accentColor: Color,
    filled: Boolean = false,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val bg = if (filled) accentColor else Color.Transparent
    val fg = if (filled) Color.White else accentColor

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(bg)
            .border(1.dp, accentColor, RoundedCornerShape(2.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(11.dp),
            )
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Industrial 10-segment meter bar (Braun / archival catalog style)
 * replacing generic donut/radial gauges.
 */
@Composable
fun SegmentedIndexCell(
    eyebrow: String,
    levelLabel: String,
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = score.coerceIn(0, 100)
    val animatedValue by animateFloatAsState(
        targetValue = clamped / 10f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "index_bar",
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = levelLabel,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$clamped/100",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(1.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            repeat(10) { idx ->
                val fill = (animatedValue - idx).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .background(
                            if (fill >= 0.5f) accentColor
                            else if (fill > 0.1f) accentColor.copy(alpha = 0.4f)
                            else HairlineInk.copy(alpha = 0.55f)
                        )
                )
            }
        }
    }
}
