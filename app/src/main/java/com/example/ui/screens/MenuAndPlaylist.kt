package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DynamicRedPrimaryButton
import com.example.ui.components.DynamicRedTextButton
import com.example.ui.theme.NovaInkPrimary
import com.example.ui.theme.NovaInkSecondary
import com.example.ui.theme.NovaInkTertiary
import com.example.ui.theme.NovaRedBright
import com.example.ui.theme.NovaRedDeep
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaRedPulse
import com.example.ui.theme.NovaRedSoftContainer
import com.example.ui.theme.NovaWhite
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private const val DRAWER_AUTO_CLOSE_THRESHOLD = 0.34f

/**
 * Animated transparent vertical wavy lines flowing smoothly upward.
 * Strictly zero directional arrows—pure dynamic motion cue behind drawer & tutorial content.
 */
@Composable
fun UpwardFlowLinesCanvas(
    active: Boolean,
    intensity: Float = 1f,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    // Negative phase moves sine crests steadily upward from bottom to top
                    phase = (phase + dt * 2.1f) % (200f * PI.toFloat())
                }
                lastNanos = nanos
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        data class FlowStrand(
            val xFraction: Float,
            val amplitude: Float,
            val frequency: Float,
            val speedFactor: Float,
            val phaseOffset: Float,
            val coreWidth: Float,
            val glowWidth: Float,
            val baseAlpha: Float,
        )

        val strands = listOf(
            FlowStrand(0.16f, w * 0.058f, 2.3f, 1.00f, 0.0f, 4.5f, 34f, 0.16f),
            FlowStrand(0.39f, w * 0.068f, 1.9f, 0.85f, 1.7f, 5.5f, 42f, 0.21f),
            FlowStrand(0.64f, w * 0.048f, 2.6f, 1.15f, 3.1f, 4.8f, 36f, 0.18f),
            FlowStrand(0.84f, w * 0.052f, 2.1f, 0.92f, 4.6f, 4.0f, 30f, 0.14f),
        )

        val steps = 42
        strands.forEach { strand ->
            val path = Path()
            val centerX = w * strand.xFraction
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val y = h * (1.06f - t * 1.12f)
                // Envelope softens wave movement near very top and bottom edges
                val envelope = sin(t * PI).toFloat()
                val drift = sin((t * strand.frequency * 2f * PI.toFloat()) - phase * strand.speedFactor + strand.phaseOffset)
                val secondary = sin((t * strand.frequency * 3.7f * PI.toFloat()) - phase * strand.speedFactor * 1.35f) * 0.28f
                val x = centerX + (drift + secondary) * strand.amplitude * (0.35f + 0.65f * envelope)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            val boostedAlpha = (strand.baseAlpha * intensity).coerceIn(0f, 0.48f)

            // Soft wide translucent crimson aura
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        NovaRedPulse.copy(alpha = boostedAlpha * 0.85f),
                        NovaRedPrimary.copy(alpha = boostedAlpha),
                        NovaRedBright.copy(alpha = boostedAlpha * 0.72f),
                        Color.Transparent,
                    ),
                ),
                style = Stroke(width = strand.glowWidth, cap = StrokeCap.Round),
            )

            // Crisp translucent inner flowing ribbon
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        NovaWhite.copy(alpha = (0.58f * intensity).coerceIn(0f, 0.85f)),
                        NovaRedSoftContainer.copy(alpha = (0.85f * intensity).coerceIn(0f, 0.95f)),
                        NovaWhite.copy(alpha = (0.55f * intensity).coerceIn(0f, 0.85f)),
                        Color.Transparent,
                    ),
                ),
                style = Stroke(width = strand.coreWidth, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Minimalist 3-line navigation drawer:
 * - No top-right X close button (swipe left anywhere to dismiss)
 * - Dynamic upward-flowing transparent wavy lines behind content
 * - Dashed auto-close threshold edge feedback while dragging
 * - Only "+ New Music" action at top and capsule "TUTORIAL" button at bottom
 */
@Composable
fun NovaDrawerContent(
    trackCount: Int,
    drawerState: DrawerState,
    onNewMusic: () -> Unit,
    onOpenTutorial: () -> Unit,
) {
    var drawerWidthPx by remember { mutableFloatStateOf(0f) }

    val dismissProgress by remember(drawerState) {
        derivedStateOf {
            val rawOffset = drawerState.currentOffset
            if (drawerWidthPx > 0f && !rawOffset.isNaN()) {
                ((-rawOffset) / drawerWidthPx).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    }
    val isDraggingToClose by remember(drawerState) {
        derivedStateOf { drawerState.isOpen && dismissProgress > 0.025f }
    }
    val pastThreshold by remember {
        derivedStateOf { dismissProgress >= DRAWER_AUTO_CLOSE_THRESHOLD }
    }
    val waveActive = drawerState.isOpen || drawerState.isAnimationRunning

    val dashPhase = if (waveActive) {
        val dashPhaseTransition = rememberInfiniteTransition(label = "drawer_threshold_dash")
        dashPhaseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 36f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "drawer_dash_phase",
        ).value
    } else {
        0f
    }

    val edgeColor by animateColorAsState(
        targetValue = when {
            pastThreshold -> NovaRedPrimary
            isDraggingToClose -> NovaRedBright.copy(alpha = 0.72f)
            else -> NovaRedPrimary.copy(alpha = 0.22f)
        },
        animationSpec = tween(180),
        label = "drawer_edge_color",
    )

    val swipeHintText = if (pastThreshold) {
        stringResource(R.string.drawer_swipe_hint_release)
    } else {
        stringResource(R.string.drawer_swipe_hint_idle)
    }

    ModalDrawerSheet(
        drawerContainerColor = NovaWhite,
        drawerContentColor = NovaInkPrimary,
        modifier = Modifier
            .width(296.dp)
            .onSizeChanged { drawerWidthPx = it.width.toFloat() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = (1f - dismissProgress * 0.22f).coerceIn(0.75f, 1f)
                },
        ) {
            // Upward-flowing transparent dynamic wavy lines spanning drawer body
            UpwardFlowLinesCanvas(
                active = waveActive,
                intensity = if (pastThreshold) 1.45f else if (isDraggingToClose) 1.2f else 1.0f,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 72.dp, bottom = 76.dp),
            )

            // Subtle dashed auto-close threshold line on the trailing edge of the drawer
            Canvas(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .align(Alignment.CenterEnd),
            ) {
                val strokeWidth = if (pastThreshold) 6f else if (isDraggingToClose) 4f else 2.2f
                drawLine(
                    color = edgeColor,
                    start = Offset(size.width / 2f, 24f),
                    end = Offset(size.width / 2f, size.height - 24f),
                    strokeWidth = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), dashPhase),
                    cap = StrokeCap.Round,
                )
            }

            // Threshold vertical highlight indicator while actively dragging past ~34%
            if (isDraggingToClose) {
                val thresholdXFraction = (1f - DRAWER_AUTO_CLOSE_THRESHOLD).coerceIn(0.1f, 0.9f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tx = size.width * thresholdXFraction
                    drawLine(
                        color = if (pastThreshold) NovaRedPrimary.copy(alpha = 0.55f) else NovaRedBright.copy(alpha = 0.24f),
                        start = Offset(tx, 32f),
                        end = Offset(tx, size.height - 32f),
                        strokeWidth = if (pastThreshold) 4f else 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f), dashPhase * 0.8f),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
            ) {
                // Header: Nova Music logo + wordmark + track count (NO close X button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.nova_music_logo),
                        contentDescription = stringResource(R.string.cd_nova_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, NovaRedSoftContainer, RoundedCornerShape(14.dp)),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.brand_wordmark),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                            ),
                            color = NovaInkPrimary,
                        )
                        val countLabel = when (trackCount) {
                            0 -> stringResource(R.string.menu_tracks_count_zero)
                            1 -> stringResource(R.string.menu_tracks_count_one)
                            else -> stringResource(R.string.menu_tracks_count_many, trackCount)
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = NovaRedPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Single primary action inside the 3-line menu: + New Music
                DynamicRedPrimaryButton(
                    text = stringResource(R.string.menu_add_music),
                    leadingIcon = Icons.Rounded.Add,
                    onClick = onNewMusic,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "drawer_add_music_button",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.menu_add_music_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaInkTertiary,
                    modifier = Modifier.padding(start = 8.dp),
                )

                // Open breathing space where upward-flowing transparent wavy lines glide
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (isDraggingToClose) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = 14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (pastThreshold) NovaRedPrimary.copy(alpha = 0.14f)
                                    else NovaRedSoftContainer.copy(alpha = 0.85f),
                                )
                                .border(
                                    1.dp,
                                    if (pastThreshold) NovaRedPrimary else NovaRedPrimary.copy(alpha = 0.25f),
                                    RoundedCornerShape(50),
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = swipeHintText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = NovaRedPrimary,
                            )
                        }
                    }
                }

                // Bottom capsule TUTORIAL button
                TutorialCapsuleButton(
                    text = stringResource(R.string.menu_tutorial_button),
                    onClick = onOpenTutorial,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TutorialCapsuleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioMediumBouncy,
        ),
        label = "tutorial_capsule_scale",
    )

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 2.dp else 6.dp,
                shape = RoundedCornerShape(50),
                ambientColor = NovaRedPrimary.copy(alpha = 0.22f),
                spotColor = NovaRedDeep.copy(alpha = 0.22f),
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        NovaWhite,
                        NovaRedSoftContainer.copy(alpha = 0.92f),
                        NovaWhite,
                    ),
                ),
            )
            .border(
                width = 1.6.dp,
                color = NovaRedPrimary.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = NovaRedPrimary.copy(alpha = 0.22f)),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .testTag("drawer_tutorial_button"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = NovaRedPrimary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
                color = NovaRedPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Swipe-to-Dismiss Tutorial popup overlay:
 * - Zero X / close buttons
 * - Upward-flowing transparent wavy lines behind the card
 * - Dashed auto-close threshold border that illuminates as you swipe past the boundary
 * - Supports quick swipe in ANY direction (left, right, up, down) to dismiss
 * - Snaps smoothly back to center when released before crossing the threshold
 */
@Composable
fun SwipeTutorialOverlay(
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 104.dp.toPx() }
    val flyOutDistancePx = with(density) { 560.dp.toPx() }

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }

    val currentDistance = hypot(offsetX.value, offsetY.value)
    val dragProgress = (currentDistance / thresholdPx).coerceIn(0f, 1.4f)
    val pastThreshold = currentDistance >= thresholdPx

    val dashTransition = rememberInfiniteTransition(label = "tutorial_dash")
    val dashPhase by dashTransition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "tutorial_dash_phase",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            pastThreshold -> NovaRedPrimary
            isDragging -> NovaRedBright.copy(alpha = 0.78f)
            else -> NovaRedPrimary.copy(alpha = 0.42f)
        },
        animationSpec = tween(160),
        label = "tutorial_border_color",
    )

    val statusText = when {
        pastThreshold -> stringResource(R.string.tutorial_status_release)
        isDragging -> stringResource(R.string.tutorial_status_snap)
        else -> stringResource(R.string.tutorial_status_idle)
    }

    val rules = listOf(
        stringResource(R.string.tutorial_rule_1),
        stringResource(R.string.tutorial_rule_2),
        stringResource(R.string.tutorial_rule_3),
        stringResource(R.string.tutorial_rule_4),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A0B0E).copy(alpha = (0.48f - dragProgress * 0.20f).coerceIn(0.14f, 0.48f)))
            .pointerInput(thresholdPx) {
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = {
                        if (isDismissing) return@detectDragGestures
                        isDragging = true
                        velocityTracker.resetTracking()
                    },
                    onDragCancel = {
                        if (isDismissing) return@detectDragGestures
                        isDragging = false
                        coroutineScope.launch {
                            launch { offsetX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) }
                            launch { offsetY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) }
                        }
                    },
                    onDragEnd = {
                        if (isDismissing) return@detectDragGestures
                        isDragging = false
                        val vx = velocityTracker.calculateVelocity().x
                        val vy = velocityTracker.calculateVelocity().y
                        val speed = hypot(vx, vy)
                        val dx = offsetX.value
                        val dy = offsetY.value
                        val dist = hypot(dx, dy)

                        if (dist >= thresholdPx || speed >= 920f) {
                            isDismissing = true
                            val dirX = if (dist > 4f) dx / dist else if (speed > 1f) vx / speed else 0f
                            val dirY = if (dist > 4f) dy / dist else if (speed > 1f) vy / speed else -1f
                            coroutineScope.launch {
                                val targetX = dx + dirX * flyOutDistancePx
                                val targetY = dy + dirY * flyOutDistancePx
                                launch { offsetX.animateTo(targetX, tween(210)) }
                                offsetY.animateTo(targetY, tween(210))
                                onDismiss()
                            }
                        } else {
                            // Released halfway — smooth snap-back to center
                            coroutineScope.launch {
                                launch { offsetX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                                launch { offsetY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (isDismissing) return@detectDragGestures
                        change.consume()
                        velocityTracker.addPointerInputChange(change)
                        coroutineScope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                            offsetY.snapTo(offsetY.value + dragAmount.y)
                        }
                    },
                )
            }
            .padding(horizontal = 20.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .offset {
                    IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt())
                }
                .graphicsLayer {
                    val rot = (offsetX.value / thresholdPx) * 5.5f
                    rotationZ = rot.coerceIn(-12f, 12f)
                    val s = (1f - dragProgress * 0.055f).coerceIn(0.88f, 1f)
                    scaleX = s
                    scaleY = s
                    alpha = (1f - (dragProgress - 0.8f).coerceAtLeast(0f) * 0.55f).coerceIn(0.4f, 1f)
                }
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = NovaRedPrimary.copy(alpha = 0.30f),
                    spotColor = NovaRedDeep.copy(alpha = 0.35f),
                )
                .clip(RoundedCornerShape(30.dp))
                .background(NovaWhite)
                .testTag("swipe_tutorial_card"),
        ) {
            // Dynamic upward-flowing transparent lines inside the Tutorial popup
            UpwardFlowLinesCanvas(
                active = true,
                intensity = if (pastThreshold) 1.5f else 0.9f,
                modifier = Modifier.matchParentSize(),
            )

            // Dashed auto-close threshold frame wrapping the card
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 10f
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(64f, 64f),
                    style = Stroke(
                        width = if (pastThreshold) 5f else 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), dashPhase),
                        cap = StrokeCap.Round,
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Minimal drag handle pill (purely tactile indicator, no X button)
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(NovaRedPrimary.copy(alpha = 0.35f)),
                )

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NovaRedSoftContainer)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tutorial_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        ),
                        color = NovaRedPrimary,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.tutorial_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = NovaInkPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.tutorial_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaInkSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(22.dp))

                // 4 usage instructions (no arrow graphics)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rules.forEachIndexed { index, rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(NovaWhite.copy(alpha = 0.86f))
                                .border(1.dp, NovaRedSoftContainer, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(NovaRedPrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = NovaWhite,
                                )
                            }
                            Text(
                                text = rule,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 19.sp,
                                ),
                                color = NovaInkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Live swipe threshold status capsule
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (pastThreshold) NovaRedPrimary
                            else NovaRedSoftContainer.copy(alpha = 0.9f),
                        )
                        .border(
                            width = 1.dp,
                            color = if (pastThreshold) NovaRedPrimary else NovaRedPrimary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (pastThreshold) NovaWhite else NovaRedPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionSettingsDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaWhite,
        title = {
            Text(
                text = stringResource(R.string.permission_audio_required_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = NovaInkPrimary,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.permission_audio_required_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
                color = NovaInkSecondary,
            )
        },
        confirmButton = {
            DynamicRedPrimaryButton(
                text = stringResource(R.string.action_open_settings),
                onClick = onOpenSettings,
                tag = "open_settings_permission_button",
            )
        },
        dismissButton = {
            DynamicRedTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                tag = "cancel_permission_dialog_button",
            )
        },
    )
}
