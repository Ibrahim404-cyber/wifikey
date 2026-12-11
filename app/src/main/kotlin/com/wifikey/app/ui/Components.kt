package com.wifikey.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Spring-based press scale modifier (React Bits / GSAP tactile micro-interaction).
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.965f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "bounceScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * Deep Obsidian canvas with subtle radial Cyan (top-left) and Emerald (bottom-right) atmospheric glow.
 */
@Composable
fun WkAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WkColors.BgAbyss),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WkColors.CyanPrimary.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.08f),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.15f, h * 0.08f),
                radius = w * 0.85f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WkColors.EmeraldPrimary.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.85f),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.88f, h * 0.85f),
                radius = w * 0.85f,
            )
        }
        content()
    }
}

/**
 * Refined Obsidian Glass Card with top-edge highlight border.
 */
@Composable
fun WkGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(WkDimens.RadiusXl),
    containerColor: Color = WkColors.SurfaceObsidian.copy(alpha = 0.92f),
    borderBrush: Brush = WkColors.CardBorderBrush,
    contentPadding: PaddingValues = PaddingValues(WkDimens.SpaceLg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val clickMod = if (onClick != null) {
        Modifier.bounceClick(onClick = onClick)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderBrush, shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Primary Gradient CTA Button with spring bounce and loading spinner.
 */
@Composable
fun WkPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    icon: ImageVector? = null,
    gradient: Brush = WkColors.PrimaryGradient,
    height: Dp = 50.dp,
) {
    val shape = RoundedCornerShape(WkDimens.RadiusMd)
    Box(
        modifier = modifier
            .height(height)
            .bounceClick(enabled = enabled && !busy, onClick = onClick)
            .clip(shape)
            .background(
                brush = if (enabled) gradient else Brush.linearGradient(
                    listOf(WkColors.SurfaceElevated, WkColors.SurfaceElevated)
                ),
            )
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.18f) else WkColors.BorderSubtle,
                shape = shape,
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = Color(0xFF041E30),
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) Color(0xFF041E30) else WkColors.TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = if (enabled) Color(0xFF041E30) else WkColors.TextMuted,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 0.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Subtle Glass Secondary Button with crisp border and spring bounce.
 */
@Composable
fun WkSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    accentColor: Color = WkColors.TextPrimary,
    borderColor: Color = WkColors.BorderHighlight,
    containerColor: Color = WkColors.SurfaceElevated.copy(alpha = 0.7f),
    height: Dp = 48.dp,
) {
    val shape = RoundedCornerShape(WkDimens.RadiusMd)
    Box(
        modifier = modifier
            .height(height)
            .bounceClick(enabled = enabled, onClick = onClick)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accentColor else WkColors.TextMuted,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) accentColor else WkColors.TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Unified Obsidian TextField with focus cyan border and optional monospace typography.
 */
@Composable
fun WkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefixText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    monospace: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 12.5.sp) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = WkColors.TextMuted, fontSize = 13.5.sp) }
        } else null,
        prefix = if (prefixText != null) {
            {
                Text(
                    text = prefixText,
                    color = WkColors.CyanPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                )
            }
        } else null,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
            color = WkColors.TextPrimary,
        ),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(WkDimens.RadiusMd),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = WkColors.SurfaceInput,
            unfocusedContainerColor = WkColors.SurfaceInput.copy(alpha = 0.75f),
            focusedBorderColor = WkColors.CyanPrimary,
            unfocusedBorderColor = WkColors.BorderSubtle,
            focusedLabelColor = WkColors.CyanPrimary,
            unfocusedLabelColor = WkColors.TextSecondary,
            cursorColor = WkColors.CyanPrimary,
        ),
    )
}

/**
 * Custom 4-bar visual signal strength meter with color-coded bars and dBm readout.
 */
@Composable
fun SignalMeterBars(
    levelDbm: Int,
    modifier: Modifier = Modifier,
    showDbmText: Boolean = true,
) {
    val activeBars = when {
        levelDbm >= -55 -> 4
        levelDbm >= -67 -> 3
        levelDbm >= -78 -> 2
        else -> 1
    }
    val barColor = when {
        levelDbm >= -62 -> WkColors.EmeraldBright
        levelDbm >= -75 -> WkColors.AmberDiamond
        else -> WkColors.ErrorCoral
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.height(20.dp),
        ) {
            val heights = listOf(6.dp, 10.dp, 15.dp, 20.dp)
            heights.forEachIndexed { idx, h ->
                val active = idx < activeBars
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(h)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (active) barColor else WkColors.BorderHighlight.copy(alpha = 0.45f)),
                )
            }
        }
        if (showDbmText) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$levelDbm dBm",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = barColor,
            )
        }
    }
}

/**
 * Semantic Status Pill Badge with glowing dot + label (never color alone).
 */
@Composable
fun WkStatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.38f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
            maxLines = 1,
        )
    }
}

/**
 * Interactive Filter Pill Chip with spring animation.
 */
@Composable
fun WkFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .bounceClick(onClick = onClick)
            .clip(shape)
            .background(
                brush = if (selected) WkColors.PrimaryGradient else Brush.linearGradient(
                    listOf(WkColors.SurfaceObsidian, WkColors.SurfaceObsidian)
                ),
            )
            .border(
                width = 1.dp,
                color = if (selected) WkColors.CyanBright.copy(alpha = 0.6f) else WkColors.BorderSubtle,
                shape = shape,
            )
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF041E30) else WkColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (selected) Color(0xFF041E30).copy(alpha = 0.2f)
                        else WkColors.SurfaceElevated
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "$count",
                    color = if (selected) Color(0xFF041E30) else WkColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

/**
 * Hero Radar Scanner & Telemetry Card (matches Stitch Dashboard Concept).
 */
@Composable
fun RadarScannerHero(
    scanning: Boolean,
    nearbyCount: Int,
    knownCount: Int,
    diamonds: Int,
    onRescan: () -> Unit,
    onDiamondsClick: () -> Unit,
    onVaultClick: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (scanning) 1600 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseRing",
    )
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (scanning) 2200 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweepAngle",
    )

    WkGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = WkColors.CyanCardBorderBrush,
        contentPadding = PaddingValues(18.dp),
    ) {
        // Top status bar + Rescan pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (scanning) WkColors.CyanPrimary else WkColors.EmeraldBright),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (scanning) "Scanning 2.4 / 5 GHz spectrum…" else "Live Wi-Fi Radar Active",
                color = if (scanning) WkColors.CyanBright else WkColors.EmeraldBright,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .bounceClick(onClick = onRescan)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WkColors.PrimaryGradient)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 1.8.dp,
                        color = Color(0xFF041E30),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Rescan",
                        tint = Color(0xFF041E30),
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (scanning) "Scanning" else "Rescan",
                    color = Color(0xFF041E30),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Concentric Radar Visualizer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(104.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f

                // Static concentric rings
                drawCircle(
                    color = WkColors.BorderHighlight.copy(alpha = 0.45f),
                    radius = maxR * 0.95f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = WkColors.BorderHighlight.copy(alpha = 0.35f),
                    radius = maxR * 0.65f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Expanding pulse ring
                drawCircle(
                    color = WkColors.CyanPrimary.copy(alpha = (1f - pulseProgress) * 0.55f),
                    radius = maxR * (0.28f + pulseProgress * 0.68f),
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )

                // Rotating radar sweep line
                val rad = Math.toRadians(sweepAngle.toDouble())
                val endX = center.x + (maxR * 0.9f * cos(rad)).toFloat()
                val endY = center.y + (maxR * 0.9f * sin(rad)).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(WkColors.CyanPrimary.copy(alpha = 0.65f), Color.Transparent),
                        start = center,
                        end = Offset(endX, endY),
                    ),
                    start = center,
                    end = Offset(endX, endY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(WkColors.CyanContainer)
                    .border(1.5.dp, WkColors.CyanPrimary.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Radar,
                    contentDescription = null,
                    tint = WkColors.CyanPrimary,
                    modifier = Modifier.size(25.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3 Telemetry Stat Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TelemetryStatTile(
                label = "Nearby\nNetworks",
                value = "$nearbyCount",
                valueColor = WkColors.TextPrimary,
                modifier = Modifier.weight(1f),
                onClick = onRescan,
            )
            TelemetryStatTile(
                label = "Vault\nKeys",
                value = "$knownCount",
                valueColor = WkColors.EmeraldBright,
                modifier = Modifier.weight(1f),
                onClick = onVaultClick,
            )
            TelemetryStatTile(
                label = "Diamond\nBalance",
                value = "💎 $diamonds",
                valueColor = WkColors.AmberDiamond,
                modifier = Modifier.weight(1f),
                onClick = onDiamondsClick,
            )
        }
    }
}

@Composable
private fun TelemetryStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(WkDimens.RadiusMd)
    Column(
        modifier = modifier
            .bounceClick(onClick = onClick)
            .clip(shape)
            .background(WkColors.BgDeepNavy.copy(alpha = 0.85f))
            .border(1.dp, WkColors.BorderSubtle, shape)
            .padding(vertical = 11.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically { h -> h / 2 } + fadeIn()).togetherWith(
                    slideOutVertically { h -> -h / 2 } + fadeOut()
                ).using(SizeTransform(clip = false))
            },
            label = "statValueAnim",
        ) { targetValue ->
            Text(
                text = targetValue,
                color = valueColor,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = WkColors.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/**
 * Shimmer Loading Skeleton Card for smooth scanning placeholder.
 */
@Composable
fun ShimmerNetworkCard() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerAlpha",
    )
    WkGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(WkColors.SurfaceElevated.copy(alpha = alpha)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(15.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(WkColors.SurfaceElevated.copy(alpha = alpha)),
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(WkColors.SurfaceElevated.copy(alpha = alpha)),
                )
            }
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WkColors.SurfaceElevated.copy(alpha = alpha)),
            )
        }
    }
}

/**
 * Nagad Merchant Brand Badge (#F6921E).
 */
@Composable
fun NagadBrandBadge() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(WkColors.NagadOrange)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = "নগদ · Nagad",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp,
            letterSpacing = 0.2.sp,
        )
    }
}

/**
 * App Brand Emblem with Cyan/Emerald dual ring.
 */
@Composable
fun WkBrandEmblem(size: Dp = 42.dp, iconSize: Dp = 22.dp) {
    val shape = RoundedCornerShape(size * 0.32f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(WkColors.CyanContainer, WkColors.EmeraldContainer)
                )
            )
            .border(1.2.dp, WkColors.CyanPrimary.copy(alpha = 0.55f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Wifi,
            contentDescription = null,
            tint = WkColors.CyanPrimary,
            modifier = Modifier.size(iconSize),
        )
    }
}
