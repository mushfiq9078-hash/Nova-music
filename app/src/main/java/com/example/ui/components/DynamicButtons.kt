package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaRedBright
import com.example.ui.theme.NovaRedDeep
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaRedPulse
import com.example.ui.theme.NovaRedSoftContainer
import com.example.ui.theme.NovaWhite
import kotlinx.coroutines.launch

/**
 * Shared drifting crimson liquid gradient brush that smoothly glides across active buttons.
 */
@Composable
private fun rememberLiquidRedBrush(
    isEnergized: Boolean,
): Brush {
    val shiftTransition = rememberInfiniteTransition(label = "liquid_red")
    val phase by shiftTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isEnergized) 2200 else 4400,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liquid_phase",
    )
    return Brush.linearGradient(
        colors = listOf(
            NovaRedDeep,
            NovaRedPrimary,
            NovaRedBright,
            NovaRedPulse,
            NovaRedPrimary,
        ),
        start = Offset(x = -120f + phase * 240f, y = 0f),
        end = Offset(x = 180f + phase * 220f, y = 260f),
    )
}

/**
 * Hero dynamic-red Pause/Play button with:
 * - Flowing liquid red gradient
 * - Shape morphing (rounded square when ready/paused -> soft glowing squircle when playing)
 * - Outer pulsing halo ring while playing
 * - Spring bounce press physics and animated icon morph
 */
@Composable
fun DynamicRedPlayButton(
    icon: ImageVector,
    contentDescription: String,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    tag: String = "play_pause_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else if (isPlaying) 1.04f else 1.0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioMediumBouncy,
        ),
        label = "play_scale",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 30.dp else 20.dp,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = Spring.DampingRatioMediumBouncy,
        ),
        label = "play_corner",
    )
    val shape = RoundedCornerShape(cornerRadius)

    val pulseTransition = rememberInfiniteTransition(label = "play_halo")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "halo_scale",
    )
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "halo_alpha",
    )

    val liquidBrush = rememberLiquidRedBrush(isEnergized = isPlaying)

    Box(
        modifier = modifier.size(size + 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Radiating live red halo ring while playing
        if (isPlaying) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
                    .clip(shape)
                    .background(NovaRedBright.copy(alpha = 0.65f)),
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (isPlaying) 20.dp else 10.dp,
                    shape = shape,
                    ambientColor = NovaRedPrimary.copy(alpha = 0.50f),
                    spotColor = NovaRedDeep.copy(alpha = 0.55f),
                )
                .clip(shape)
                .background(liquidBrush)
                .border(
                    width = 1.5.dp,
                    color = NovaWhite.copy(alpha = if (isPlaying) 0.42f else 0.20f),
                    shape = shape,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = NovaWhite.copy(alpha = 0.40f)),
                    role = Role.Button,
                    onClick = onClick,
                )
                .testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    (scaleIn(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(120))) togetherWith
                        (scaleOut(tween(100)) + fadeOut(tween(100)))
                },
                label = "play_icon_morph",
            ) { targetIcon ->
                Icon(
                    imageVector = targetIcon,
                    contentDescription = contentDescription,
                    tint = NovaWhite,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

/**
 * Dynamic circular control button (Loop & Restart) with:
 * - Optional spinning icon burst on click (e.g., -360° for Restart, +180° toggle for Loop)
 * - Liquid flowing crimson fill when active
 * - Bouncy spring scale + glow ring when active or pressed
 */
@Composable
fun DynamicRedControlButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp,
    spinDirection: Float = 0f,
    tag: String = "control_button",
) {
    val coroutineScope = rememberCoroutineScope()
    val iconRotation = remember { Animatable(0f) }
    val pulseFlash = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else if (isActive) 1.05f else 1.0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioMediumBouncy,
        ),
        label = "ctrl_scale",
    )

    val containerColor by animateColorAsState(
        targetValue = if (isActive) NovaRedPrimary else NovaWhite,
        animationSpec = tween(220),
        label = "ctrl_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isActive) NovaWhite else NovaRedPrimary,
        animationSpec = tween(220),
        label = "ctrl_fg",
    )
    val liquidBrush = rememberLiquidRedBrush(isEnergized = isActive)

    // Subtle breathing glow when Loop is active
    val activePulse = rememberInfiniteTransition(label = "ctrl_active_pulse")
    val glowAlpha by activePulse.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ctrl_glow_alpha",
    )

    Box(
        modifier = modifier.size(size + 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer glow halo when active or immediately after tap burst
        val haloStrength = if (isActive) glowAlpha else pulseFlash.value * 0.45f
        if (haloStrength > 0.01f) {
            Box(
                modifier = Modifier
                    .size(size + 10.dp)
                    .clip(CircleShape)
                    .background(NovaRedBright.copy(alpha = haloStrength)),
            )
        }

        val bgModifier = if (isActive) {
            Modifier.background(liquidBrush)
        } else {
            Modifier.background(containerColor)
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (isActive) 12.dp else 5.dp,
                    shape = CircleShape,
                    ambientColor = NovaRedPrimary.copy(alpha = 0.35f),
                    spotColor = NovaRedDeep.copy(alpha = 0.38f),
                )
                .clip(CircleShape)
                .then(bgModifier)
                .border(
                    width = if (isActive) 1.2.dp else 1.8.dp,
                    color = if (isActive) NovaWhite.copy(alpha = 0.38f) else NovaRedPrimary.copy(alpha = 0.45f),
                    shape = CircleShape,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(
                        color = if (isActive) NovaWhite.copy(alpha = 0.40f) else NovaRedPrimary.copy(alpha = 0.25f),
                    ),
                    role = Role.Button,
                    onClick = {
                        if (spinDirection != 0f) {
                            coroutineScope.launch {
                                iconRotation.animateTo(
                                    targetValue = iconRotation.value + spinDirection,
                                    animationSpec = spring(
                                        dampingRatio = 0.58f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                        }
                        coroutineScope.launch {
                            pulseFlash.snapTo(1f)
                            pulseFlash.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
                        }
                        onClick()
                    },
                )
                .testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = iconRotation.value },
            )
        }
    }
}

/**
 * Dynamic tactile red icon pill (used for top-left 3-line menu button).
 */
@Composable
fun DynamicRedIconPillButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    tag: String = "icon_pill_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pill_icon_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isHighlighted || pressed) NovaRedPrimary else NovaRedSoftContainer.copy(alpha = 0.85f),
        animationSpec = tween(180),
        label = "pill_icon_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isHighlighted || pressed) NovaWhite else NovaRedPrimary,
        animationSpec = tween(180),
        label = "pill_icon_fg",
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isHighlighted) 8.dp else 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = NovaRedPrimary.copy(alpha = 0.28f),
                spotColor = NovaRedPrimary.copy(alpha = 0.30f),
            )
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = NovaRedPrimary.copy(alpha = 0.24f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = NovaRedPrimary.copy(alpha = 0.28f)),
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(26.dp),
        )
    }
}

/**
 * Dynamic flowing gradient pill button (for Next, Add Music, Choose File, Choose Image, Clear, etc.).
 */
@Composable
fun DynamicRedPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    horizontalPadding: Dp = 20.dp,
    tag: String = "primary_red_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "primary_btn_scale",
    )
    val liquidBrush = rememberLiquidRedBrush(isEnergized = enabled)

    val bgModifier = if (enabled) {
        Modifier.background(liquidBrush)
    } else {
        Modifier.background(NovaRedSoftContainer)
    }

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = NovaRedPrimary.copy(alpha = 0.38f),
                spotColor = NovaRedDeep.copy(alpha = 0.42f),
            )
            .clip(RoundedCornerShape(28.dp))
            .then(bgModifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = NovaWhite.copy(alpha = 0.35f)),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = 14.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        val contentTint = if (enabled) NovaWhite else NovaRedPrimary.copy(alpha = 0.45f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentTint,
                maxLines = 1,
                softWrap = false,
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun DynamicRedOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    horizontalPadding: Dp = 16.dp,
    tag: String = "outlined_red_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "outlined_btn_scale",
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.6.dp, if (enabled) NovaRedPrimary else NovaRedPrimary.copy(alpha = 0.3f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = NovaWhite,
            contentColor = NovaRedPrimary,
            disabledContentColor = NovaRedPrimary.copy(alpha = 0.35f),
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun DynamicRedTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 12.dp,
    tag: String = "text_red_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "text_btn_scale",
    )

    TextButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = NovaRedPrimary,
            disabledContentColor = NovaRedPrimary.copy(alpha = 0.35f),
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(tag),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
        )
    }
}
