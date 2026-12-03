package com.professor360.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Jelly Checkbox translated from D:\bundle\mydbxui-kit (checkbox.css & Checkbox.tsx):
 * - Press squashes the box (0.84x, 0.90y)
 * - Release springs back with bouncy overshoot (Spring.DampingRatioMediumBouncy)
 * - Checkmark path draws smoothly from start to end on check
 */
@Composable
fun MdbJellyCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scaleX by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.84f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 120, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "jellyCheckScaleX"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 120, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "jellyCheckScaleY"
    )

    val strokeProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 280, delayMillis = if (checked) 60 else 0, easing = FastOutSlowInEasing),
        label = "jellyCheckTick"
    )

    val rowModifier = modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Checkbox,
            onClick = { onCheckedChange(!checked) }
        )
        .padding(vertical = 4.dp)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                }
                .clip(RoundedCornerShape(P360Spacing.radiusXs))
                .background(
                    brush = if (checked) {
                        Brush.verticalGradient(listOf(IndigoAccent, IndigoAccentDeep))
                    } else {
                        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
                    }
                )
                .border(
                    width = 1.5.dp,
                    color = if (checked) Color.Transparent else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(P360Spacing.radiusXs)
                )
                .alpha(if (enabled) 1f else 0.55f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(14.dp)) {
                if (strokeProgress > 0.01f) {
                    val fullPath = Path().apply {
                        moveTo(size.width * 0.20f, size.height * 0.54f)
                        lineTo(size.width * 0.42f, size.height * 0.75f)
                        lineTo(size.width * 0.82f, size.height * 0.25f)
                    }
                    val measure = PathMeasure().apply { setPath(fullPath, false) }
                    val drawn = Path()
                    measure.getSegment(0f, measure.length * strokeProgress, drawn, true)
                    drawPath(
                        path = drawn,
                        color = SurfaceWhite,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Jelly Switch translated from D:\bundle\mydbxui-kit (switch.css & Switch.tsx):
 * - Thumb stretches horizontally while pressed and springs across like a drop of jelly.
 */
@Composable
fun MdbJellySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = if (checked) TealSecondary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "jellySwitchTrack"
    )
    val thumbStretch by animateDpAsState(
        targetValue = if (isPressed && enabled) 6.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "jellySwitchStretch"
    )
    val thumbBias by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "jellySwitchPos"
    )

    val trackWidth = 48.dp
    val trackHeight = 28.dp
    val thumbSize = 22.dp
    val padding = 3.dp
    val maxOffset = trackWidth - thumbSize - thumbStretch - (padding * 2)

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(padding),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = maxOffset * thumbBias)
                .size(width = thumbSize + thumbStretch, height = thumbSize)
                .clip(RoundedCornerShape(999.dp))
                .background(SurfaceWhite)
        )
    }
}

/**
 * Animated integer counter translated from D:\bundle\mydbxui-kit (CountUp.tsx).
 */
@Composable
fun MdbCountUp(
    targetValue: Int,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    var startCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(targetValue) {
        startCount = targetValue
    }
    val animated by animateIntAsState(
        targetValue = startCount,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "mdbCountUp"
    )
    Text(
        text = animated.toString(),
        style = style,
        color = color,
        modifier = modifier
    )
}

/**
 * Staggered fade + upward entrance translated from D:\bundle\mydbxui-kit (PageEnter.tsx).
 */
@Composable
fun MdbPageEnter(
    index: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }
    val delay = (index.coerceAtMost(7)) * 45
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, delayMillis = delay, easing = FastOutSlowInEasing),
        label = "mdbEnterAlpha"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = tween(durationMillis = 460, delayMillis = delay, easing = FastOutSlowInEasing),
        label = "mdbEnterY"
    )

    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        }
    ) {
        content()
    }
}

/**
 * Blinking live indicator dot translated from D:\bundle\mydbxui-kit (badge.css).
 */
@Composable
fun MdbBlinkingDot(
    color: Color,
    pulse: Boolean = true,
    size: Dp = 7.dp
) {
    val alpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "mdbDotPulse")
        val a by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mdbDotAlpha"
        )
        a
    } else 1f

    Box(
        modifier = Modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Shimmering skeleton primitive translated from D:\bundle\mydbxui-kit (skeleton.css & Skeleton.tsx).
 */
@Composable
fun rememberMdbShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "mdbSkeletonShimmer")
    val shift by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mdbShimmerShift"
    )
    return Brush.linearGradient(
        colors = listOf(Color(0xFFE9EDE8), Color(0xFFF6F8F5), Color(0xFFE9EDE8)),
        start = Offset(shift - 260f, 0f),
        end = Offset(shift + 260f, 90f)
    )
}

@Composable
fun MdbSkeletonBox(
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp,
    brush: Brush = rememberMdbShimmerBrush()
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(brush)
    )
}

/**
 * Unified Skeleton placeholder layout matching Loading state in D:\bundle\mydbxui-kit.
 */
@Composable
fun MdbSkeletonLoadingDashboard(
    message: String = "Loading verified records...",
    modifier: Modifier = Modifier
) {
    val brush = rememberMdbShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 340.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(P360Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MdbSkeletonBox(modifier = Modifier.fillMaxWidth().height(48.dp), radius = 14.dp, brush = brush)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(P360Spacing.cardRadius),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MdbSkeletonBox(modifier = Modifier.size(36.dp), radius = 10.dp, brush = brush)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MdbSkeletonBox(modifier = Modifier.width(42.dp).height(16.dp), radius = 6.dp, brush = brush)
                            MdbSkeletonBox(modifier = Modifier.width(72.dp).height(10.dp), radius = 5.dp, brush = brush)
                        }
                    }
                }
            }
        }

        repeat(3) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(P360Spacing.cardRadius),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MdbSkeletonBox(modifier = Modifier.width(165.dp).height(14.dp), radius = 7.dp, brush = brush)
                        MdbSkeletonBox(modifier = Modifier.width(68.dp).height(20.dp), radius = 999.dp, brush = brush)
                    }
                    MdbSkeletonBox(modifier = Modifier.fillMaxWidth().height(11.dp), radius = 6.dp, brush = brush)
                    MdbSkeletonBox(modifier = Modifier.fillMaxWidth(0.62f).height(11.dp), radius = 6.dp, brush = brush)
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

enum class MdbErrorMotif {
    LENS, LOCK, CLOCK, GEAR, SIGNAL
}

/**
 * Animated state screen translated from D:\bundle\mydbxui-kit (ErrorPage.tsx & error-page.css):
 * dot-grid backdrop, breathing soft halo, animated SVG-style Canvas motif inside code digits or pill.
 */
@Composable
fun MdbErrorPage(
    motif: MdbErrorMotif,
    toneFg: Color,
    toneSoft: Color,
    title: String,
    description: String,
    digitLeft: String? = null,
    digitRight: String? = null,
    pillLabel: String? = null,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    reference: String? = null,
    modifier: Modifier = Modifier
) {
    var entered by remember(motif) { mutableStateOf(false) }
    LaunchedEffect(motif) { entered = true }

    val dropLeft by animateFloatAsState(
        targetValue = if (entered) 0f else -36f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "epDropL"
    )
    val dropRight by animateFloatAsState(
        targetValue = if (entered) 0f else -36f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "epDropR"
    )
    val copyAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 140, easing = FastOutSlowInEasing),
        label = "epCopyAlpha"
    )

    val dotBaseColor = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 380.dp)
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // Radial dot grid matching .mdb-ep::before
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 20.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val maxR = minOf(size.width, size.height) * 0.58f
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    val dist = kotlin.math.hypot(x - cx, y - cy)
                    val falloff = (1f - (dist / maxR)).coerceIn(0f, 1f)
                    if (falloff > 0.04f) {
                        drawCircle(
                            color = dotBaseColor.copy(alpha = 0.12f * falloff),
                            radius = 1.3.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (digitLeft != null && digitRight != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = digitLeft,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.graphicsLayer { translationY = dropLeft }
                    )
                    MdbAnimatedMotifGlyph(
                        motif = motif,
                        toneFg = toneFg,
                        toneSoft = toneSoft,
                        glyphSize = 76.dp
                    )
                    Text(
                        text = digitRight,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.graphicsLayer { translationY = dropRight }
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MdbAnimatedMotifGlyph(
                        motif = motif,
                        toneFg = toneFg,
                        toneSoft = toneSoft,
                        glyphSize = 96.dp
                    )
                    if (!pillLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = toneSoft
                        ) {
                            Text(
                                text = pillLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = toneFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .alpha(copyAlpha),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (primaryLabel != null && onPrimary != null) {
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        P360PrimaryButton(
                            text = primaryLabel,
                            onClick = onPrimary,
                            modifier = Modifier.widthIn(min = 148.dp)
                        )
                        if (secondaryLabel != null && onSecondary != null) {
                            P360OutlinedButton(
                                text = secondaryLabel,
                                onClick = onSecondary,
                                modifier = Modifier.widthIn(min = 110.dp)
                            )
                        }
                    }
                }

                if (!reference.isNullOrBlank()) {
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reference", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                reference,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MdbAnimatedMotifGlyph(
    motif: MdbErrorMotif,
    toneFg: Color,
    toneSoft: Color,
    glyphSize: Dp
) {
    val inf = rememberInfiniteTransition(label = "mdbEpGlyph")
    val haloScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloScale"
    )
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "glyphPhase"
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "gearSpin"
    )

    Box(
        modifier = Modifier.size(glyphSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = haloScale * 1.25f
                    scaleY = haloScale * 1.25f
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(toneSoft, toneSoft.copy(alpha = 0.35f), Color.Transparent))
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension / 120f
            val strokeMain = Stroke(width = 12f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val strokeThin = Stroke(width = 5.5f * s, cap = StrokeCap.Round)
            val center = Offset(60f * s, 60f * s)

            when (motif) {
                MdbErrorMotif.LENS -> {
                    val dx = sin(phase * 2f * Math.PI).toFloat() * 4f * s
                    val dy = cos(phase * 2f * Math.PI).toFloat() * 3f * s
                    translate(left = dx, top = dy) {
                        drawCircle(color = toneFg, radius = 38f * s, center = center, style = strokeMain)
                        drawLine(
                            color = toneFg,
                            start = Offset(87f * s, 87f * s),
                            end = Offset(104f * s, 104f * s),
                            strokeWidth = 12f * s,
                            cap = StrokeCap.Round
                        )
                        val bob = -abs(sin(phase * 4f * Math.PI).toFloat()) * 3f * s
                        drawArc(
                            color = toneFg,
                            startAngle = -140f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(50f * s, (46f * s) + bob),
                            size = Size(20f * s, 18f * s),
                            style = Stroke(width = 6f * s, cap = StrokeCap.Round)
                        )
                        drawCircle(color = toneFg, radius = 3.5f * s, center = Offset(60f * s, (74f * s) + bob))
                    }
                }
                MdbErrorMotif.LOCK -> {
                    drawCircle(color = toneFg, radius = 38f * s, center = center, style = strokeMain)
                    val tugY = when {
                        phase < 0.08f -> -6f * s * (phase / 0.08f)
                        phase < 0.16f -> -6f * s * (1f - (phase - 0.08f) / 0.08f)
                        else -> 0f
                    }
                    drawArc(
                        color = toneFg,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(44f * s, (8f * s) + tugY),
                        size = Size(32f * s, 30f * s),
                        style = Stroke(width = 9f * s, cap = StrokeCap.Round)
                    )
                    drawCircle(color = toneFg, radius = 7f * s, center = Offset(60f * s, 56f * s))
                    drawLine(
                        color = toneFg,
                        start = Offset(60f * s, 60f * s),
                        end = Offset(60f * s, 72f * s),
                        strokeWidth = 7f * s,
                        cap = StrokeCap.Round
                    )
                }
                MdbErrorMotif.CLOCK -> {
                    drawCircle(color = toneFg, radius = 38f * s, center = center, style = strokeMain)
                    val tick = if (phase < 0.45f) (phase / 0.45f) * 360f else 360f
                    rotate(degrees = tick, pivot = center) {
                        drawLine(
                            color = toneFg,
                            start = center,
                            end = Offset(60f * s, 34f * s),
                            strokeWidth = 6f * s,
                            cap = StrokeCap.Round
                        )
                    }
                    rotate(degrees = (tick / 12f) + 55f, pivot = center) {
                        drawLine(
                            color = toneFg,
                            start = center,
                            end = Offset(60f * s, 42f * s),
                            strokeWidth = 7f * s,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = toneFg, radius = 4f * s, center = center)
                }
                MdbErrorMotif.GEAR -> {
                    rotate(degrees = spinDeg, pivot = center) {
                        drawCircle(color = toneFg, radius = 38f * s, center = center, style = strokeMain)
                        for (i in 0 until 10) {
                            rotate(degrees = i * 36f, pivot = center) {
                                drawLine(
                                    color = toneFg,
                                    start = Offset(60f * s, 10f * s),
                                    end = Offset(60f * s, 18f * s),
                                    strokeWidth = 12f * s
                                )
                            }
                        }
                    }
                    rotate(degrees = -spinDeg * 2f, pivot = center) {
                        drawCircle(color = toneFg, radius = 12f * s, center = center, style = strokeThin)
                        for (i in 0 until 6) {
                            rotate(degrees = i * 60f, pivot = center) {
                                drawLine(
                                    color = toneFg,
                                    start = Offset(60f * s, 40f * s),
                                    end = Offset(60f * s, 47f * s),
                                    strokeWidth = 6f * s
                                )
                            }
                        }
                    }
                }
                MdbErrorMotif.SIGNAL -> {
                    drawCircle(color = toneFg, radius = 38f * s, center = center, style = strokeMain)
                    val bars = listOf(44f to 70f, 55f to 60f, 66f to 50f, 77f to 40f)
                    bars.forEachIndexed { idx, (bx, topY) ->
                        val lit = phase > (idx * 0.1f) && phase < 0.85f
                        drawLine(
                            color = toneFg.copy(alpha = if (lit) 1f else 0.22f),
                            start = Offset(bx * s, 76f * s),
                            end = Offset(bx * s, topY * s),
                            strokeWidth = 7.5f * s,
                            cap = StrokeCap.Round
                        )
                    }
                    val slashProgress = ((phase - 0.42f) / 0.2f).coerceIn(0f, 1f)
                    if (slashProgress > 0.01f && phase < 0.92f) {
                        val startPt = Offset(36f * s, 36f * s)
                        val endPt = Offset(36f * s + 48f * s * slashProgress, 36f * s + 48f * s * slashProgress)
                        drawLine(
                            color = ErrorRose,
                            start = startPt,
                            end = endPt,
                            strokeWidth = 7f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

private fun abs(v: Float): Float = if (v < 0f) -v else v

data class MdbFilterChipItem(
    val value: String,
    val label: String,
    val count: Int? = null,
    val dotColor: Color? = null
)

/**
 * Scrollable FilterChips with sliding near-black jelly highlight pill translated from
 * D:\bundle\mydbxui-kit (FilterChips.tsx & lib/highlight.ts).
 */
@Composable
fun MdbFilterChips(
    items: List<MdbFilterChipItem>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    val target = bounds[selectedValue]

    val pillX by animateFloatAsState(
        targetValue = target?.first ?: 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "chipJellyX"
    )
    val pillW by animateFloatAsState(
        targetValue = target?.second ?: 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "chipJellyW"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp)
    ) {
        Box {
            if (pillW > 1f) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillX.roundToInt(), 0) }
                        .width(with(density) { pillW.toDp() })
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.value == selectedValue
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.95f else 1f,
                        animationSpec = if (pressed) tween(80) else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "chipPress"
                    )

                    val bg = if (selected && pillW <= 1f) MaterialTheme.colorScheme.primary else if (selected) Color.Transparent else MaterialTheme.colorScheme.surface
                    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    val countFg = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .onGloballyPositioned { coords ->
                                bounds[item.value] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .clip(CircleShape)
                            .background(bg)
                            .border(
                                width = if (selected) 0.dp else 1.dp,
                                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(item.value) }
                            )
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (item.dotColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(item.dotColor)
                                )
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = fg,
                                maxLines = 1
                            )
                            if (item.count != null) {
                                Text(
                                    text = item.count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = countFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pill search bar translated from D:\bundle\mydbxui-kit (Input.tsx type="search"):
 * SurfaceMuted resting fill lifting to SurfaceWhite with Indigo focus ring + inline clear button.
 */
@Composable
fun MdbSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Search...",
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg by animateColorAsState(
        targetValue = if (focused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(180),
        label = "searchBg"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(
            width = if (focused) 1.5.dp else 1.dp,
            color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    interactionSource = interaction,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Segmented control with sliding near-black jelly indicator translated from D:\bundle\mydbxui-kit (seg.css / Tabs.tsx).
 */
@Composable
fun MdbSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val target = bounds[selectedIndex]

    val pillX by animateFloatAsState(
        targetValue = target?.first ?: 0f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow),
        label = "segX"
    )
    val pillW by animateFloatAsState(
        targetValue = target?.second ?: 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "segW"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.padding(3.dp)) {
            if (pillW > 1f) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillX.roundToInt(), 0) }
                        .width(with(density) { pillW.toDp() })
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    val selected = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .onGloballyPositioned { coords ->
                                bounds[idx] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(idx) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive DateRangePicker + RangeCalendar + TimePanel translated from D:\bundle\mydbxui-kit
 * (DateRangePicker.tsx, RangeCalendar.tsx, TimePanel.tsx) for selecting Start Date, End Date,
 * and scheduled start/end times.
 */
@Composable
fun MdbDateRangeScheduleField(
    startDate: String,
    endDate: String,
    onDatesChange: (startIso: String, endIso: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultStart = remember { LocalDate.now() }
    val parsedStart = remember(startDate) { runCatching { LocalDate.parse(startDate) }.getOrNull() }
    val parsedEnd = remember(endDate) { runCatching { LocalDate.parse(endDate) }.getOrNull() }

    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("16:30") }
    var modalOpen by remember { mutableStateOf(false) }
    var initialTab by remember { mutableIntStateOf(0) } // 0 = Dates, 1 = Scheduled Time
    var initialTimeTarget by remember { mutableIntStateOf(0) } // 0 = Start Time, 1 = End Time

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    val rangeLabel = if (parsedStart != null && parsedEnd != null) {
        "${parsedStart.format(dateFormatter)} – ${parsedEnd.format(dateFormatter)}"
    } else if (startDate.isNotBlank() || endDate.isNotBlank()) {
        "${startDate.ifBlank { "Start Date" }} – ${endDate.ifBlank { "End Date" }}"
    } else {
        "Select Start & End Date"
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Start Date, End Date & Scheduled Time",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(CircleShape)
                .clickable {
                    initialTab = 0
                    modalOpen = true
                },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, if (modalOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (parsedStart != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(0, "Start", formatTime12h(startTime)),
                Triple(1, "End", formatTime12h(endTime))
            ).forEach { (targetIdx, lbl, formatted) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            initialTab = 1
                            initialTimeTarget = targetIdx
                            modalOpen = true
                        },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        Text("$lbl: ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }

    if (modalOpen) {
        MdbDateRangeScheduleModal(
            initialStart = parsedStart ?: defaultStart,
            initialEnd = parsedEnd ?: (parsedStart ?: defaultStart).plusDays(4),
            initialTab = initialTab,
            initialTimeTarget = initialTimeTarget,
            startTime = startTime,
            endTime = endTime,
            onDismiss = { modalOpen = false },
            onApply = { sDate, eDate, sTime, eTime ->
                startTime = sTime
                endTime = eTime
                onDatesChange(sDate.toString(), eDate.toString())
                modalOpen = false
            }
        )
    }
}

@Composable
private fun MdbDateRangeScheduleModal(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    initialTab: Int,
    initialTimeTarget: Int,
    startTime: String,
    endTime: String,
    onDismiss: () -> Unit,
    onApply: (LocalDate, LocalDate, String, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(initialTab) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(initialStart)) }
    var rangeStart by remember { mutableStateOf(initialStart) }
    var rangeEnd by remember { mutableStateOf(if (initialEnd.isBefore(initialStart)) initialStart else initialEnd) }
    var pickingFirst by remember { mutableStateOf<LocalDate?>(null) }

    var activeStartTime by remember { mutableStateOf(startTime) }
    var activeEndTime by remember { mutableStateOf(endTime) }
    var timeTarget by remember { mutableIntStateOf(initialTimeTarget) } // 0 = Start, 1 = End
    var timePeriod by remember { mutableIntStateOf(0) } // 0=Morning, 1=Afternoon, 2=Evening, 3=Night

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "drpScale"
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Schedule Date & Time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 36.dp)
                    )

                    MdbSegmentedTabs(
                        tabs = listOf("Dates (Start/End)", "Scheduled Time"),
                        selectedIndex = tab,
                        onSelect = { tab = it }
                    )

                    if (tab == 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1L to "1 Day", 3L to "3 Days", 5L to "5-Day FDP").forEach { (days, lbl) ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clip(CircleShape).clickable {
                                        rangeEnd = rangeStart.plusDays(days - 1L)
                                        pickingFirst = null
                                    }
                                ) {
                                    Text(
                                        lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(
                                text = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                                Text(
                                    text = wd,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val firstDay = visibleMonth.atDay(1)
                        val offset = firstDay.dayOfWeek.value - 1
                        val daysInMonth = visibleMonth.lengthOfMonth()
                        val totalCells = ((offset + daysInMonth + 6) / 7) * 7
                        val weeks = totalCells / 7

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (w in 0 until weeks) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val idx = w * 7 + c
                                        val dayNum = idx - offset + 1
                                        if (dayNum !in 1..daysInMonth) {
                                            Spacer(Modifier.weight(1f).height(34.dp))
                                        } else {
                                            val date = visibleMonth.atDay(dayNum)
                                            val isStart = date == rangeStart
                                            val isEnd = date == rangeEnd
                                            val inRange = !date.isBefore(rangeStart) && !date.isAfter(rangeEnd)

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp)
                                                    .background(
                                                        color = if (inRange && !(isStart && isEnd)) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                        shape = when {
                                                            isStart -> RoundedCornerShape(topStart = 17.dp, bottomStart = 17.dp)
                                                            isEnd -> RoundedCornerShape(topEnd = 17.dp, bottomEnd = 17.dp)
                                                            else -> RectangleShape
                                                        }
                                                    )
                                                    .clickable {
                                                        val first = pickingFirst
                                                        if (first == null) {
                                                            pickingFirst = date
                                                            rangeStart = date
                                                            rangeEnd = date
                                                        } else {
                                                            if (date.isBefore(first)) {
                                                                rangeStart = date
                                                                rangeEnd = first
                                                            } else {
                                                                rangeStart = first
                                                                rangeEnd = date
                                                            }
                                                            pickingFirst = null
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isStart || isEnd) IndigoAccent else Color.Transparent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isStart || isEnd) SurfaceWhite else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val cur = if (timeTarget == 0) activeStartTime else activeEndTime
                        MdbSegmentedTabs(
                            tabs = listOf("Start ${formatTime12h(activeStartTime)}", "End ${formatTime12h(activeEndTime)}"),
                            selectedIndex = timeTarget,
                            onSelect = { timeTarget = it }
                        )

                        val periods = listOf("Morning" to 6, "Afternoon" to 12, "Evening" to 18, "Night" to 0)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            periods.forEachIndexed { idx, (lbl, _) ->
                                val on = timePeriod == idx
                                Surface(
                                    modifier = Modifier.weight(1f).clip(CircleShape).clickable { timePeriod = idx },
                                    shape = CircleShape,
                                    color = if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                ) {
                                    Text(
                                        lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        val baseHour = periods[timePeriod].second
                        val slots = List(12) { idx ->
                            val h = (baseHour + (idx / 2)) % 24
                            val m = if (idx % 2 == 1) 30 else 0
                            "%02d:%02d".format(h, m)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (row in 0 until 3) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (col in 0 until 4) {
                                        val s = slots[row * 4 + col]
                                        val on = cur == s
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(32.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (timeTarget == 0) activeStartTime = s else activeEndTime = s
                                                },
                                            shape = CircleShape,
                                            color = if (on) IndigoAccent else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    formatTime12h(s).replace(" ", ""),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (on) SurfaceWhite else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${rangeStart.format(DateTimeFormatter.ofPattern("MMM d"))} ${formatTime12h(activeStartTime)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "→ ${rangeEnd.format(DateTimeFormatter.ofPattern("MMM d"))} ${formatTime12h(activeEndTime)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        P360PrimaryButton(
                            text = "Done",
                            onClick = { onApply(rangeStart, rangeEnd, activeStartTime, activeEndTime) },
                            modifier = Modifier.width(104.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close picker", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private fun formatTime12h(hhmm: String): String {
    val parts = hhmm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val ap = if (h >= 12) "PM" else "AM"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "%d:%02d %s".format(h12, m, ap)
}
