package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Full-bleed Dark Galaxy canvas featuring the deep charcoal-to-midnight-blue gradient
 * and a 15% opacity 40dp architectural grid overlay.
 */
@Composable
fun DarkGalaxyBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val gridColor = GridLineColor
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        GalaxyBase,
                        GalaxyMidnight,
                        Color(0xFF090D18)
                    )
                )
            )
            .drawBehind {
                // Subtle cosmic radial accent top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonBlue.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.1f),
                        radius = size.maxDimension * 0.5f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.1f),
                    radius = size.maxDimension * 0.5f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonViolet.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.85f),
                        radius = size.maxDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.maxDimension * 0.45f
                )

                // 15% opacity architectural 40dp grid canvas
                val step = 40.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
            },
        content = content
    )
}

/**
 * Applies the Dark Galaxy active 1dp solid neon border + 10dp multi-pass glow shadow.
 */
fun Modifier.neonGlowFrame(
    active: Boolean,
    accentColor: Color = NeonBlue,
    cornerRadius: Dp = 12.dp
): Modifier = this
    .drawBehind {
        if (active) {
            val radiusPx = cornerRadius.toPx()
            val layers = listOf(
                10.dp.toPx() to 0.06f,
                7.dp.toPx() to 0.10f,
                4.dp.toPx() to 0.16f,
                2.dp.toPx() to 0.24f
            )
            layers.forEach { (spread, alpha) ->
                drawRoundRect(
                    color = accentColor.copy(alpha = alpha),
                    topLeft = Offset(-spread / 2f, -spread / 2f),
                    size = Size(size.width + spread, size.height + spread),
                    cornerRadius = CornerRadius(radiusPx + spread / 2f),
                    style = Stroke(width = spread)
                )
            }
        }
    }
    .border(
        width = 1.dp,
        color = if (active) accentColor else BorderSubtle,
        shape = RoundedCornerShape(cornerRadius)
    )

/**
 * Reusable Dark Galaxy StudioDropdown for the 10 horizontal manual parameter controls.
 */
@Composable
fun StudioDropdownChip(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = NeonBlue,
    isHighlighted: Boolean = false,
    warningText: String? = null,
    tagName: String = "dropdown_${label.lowercase().replace(" ", "_")}"
) {
    var expanded by remember { mutableStateOf(false) }
    val isActive = expanded || isHighlighted
    val borderColor by animateColorAsState(
        targetValue = when {
            warningText != null -> GuardianAmber
            isActive -> accentColor
            else -> BorderSubtle
        },
        animationSpec = tween(180),
        label = "dropdownBorder"
    )

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .widthIn(min = 118.dp, max = 164.dp)
                .heightIn(min = 52.dp)
                .neonGlowFrame(
                    active = isActive || warningText != null,
                    accentColor = if (warningText != null) GuardianAmber else accentColor,
                    cornerRadius = 10.dp
                )
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isActive) accentColor.copy(alpha = 0.12f)
                    else GalaxySurfaceElevated.copy(alpha = 0.92f)
                )
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag(tagName),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) accentColor else TextSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (warningText != null) GuardianAmber else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isActive) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Expand $label",
                    tint = borderColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = GalaxySurfaceElevated,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
        ) {
            if (warningText != null) {
                Text(
                    text = warningText,
                    style = MaterialTheme.typography.bodySmall,
                    color = GuardianAmber,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            options.forEach { option ->
                val selected = option == value
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) accentColor else TextPrimary
                            )
                            if (selected) {
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Reusable Style Titan macro-preset trigger button with glowing active frame.
 */
@Composable
fun StyleTitanButton(
    title: String,
    subtitle: String,
    isActive: Boolean,
    accentColor: Color = NeonBlue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tagName: String = "titan_${title.lowercase().replace(" ", "_")}"
) {
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .neonGlowFrame(active = isActive, accentColor = accentColor, cornerRadius = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tagName),
        color = if (isActive) accentColor.copy(alpha = 0.16f) else GalaxySurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isActive) accentColor else TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isActive) accentColor else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Live status banner confirming Firebase Spark no-cost connection and App Check protection.
 */
@Composable
fun FirebaseSparkStatusBanner(
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.firebase_spark_status)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GuardianGreen.copy(alpha = 0.12f))
            .border(1.dp, GuardianGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = GuardianGreen,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary.copy(alpha = 0.92f)
        )
    }
}

/**
 * Surfaces real Firebase AI Logic or Cloud Firestore errors transparently to the user.
 */
@Composable
fun StudioErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GuardianRed.copy(alpha = 0.14f))
            .border(1.dp, GuardianRed.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = GuardianRed,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}
