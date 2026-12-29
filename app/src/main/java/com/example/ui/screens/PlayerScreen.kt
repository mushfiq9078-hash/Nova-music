package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TrackEntity
import com.example.player.PlaybackSnapshot
import com.example.ui.components.DiscCoverArtwork
import com.example.ui.components.DynamicRedControlButton
import com.example.ui.components.DynamicRedIconPillButton
import com.example.ui.components.DynamicRedPlayButton
import com.example.ui.components.SpinningDisc
import com.example.ui.theme.NovaCanvasBlush
import com.example.ui.theme.NovaCanvasWarm
import com.example.ui.theme.NovaInkPrimary
import com.example.ui.theme.NovaInkSecondary
import com.example.ui.theme.NovaInkTertiary
import com.example.ui.theme.NovaRedBright
import com.example.ui.theme.NovaRedDeep
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaRedPulse
import com.example.ui.theme.NovaRedSoftContainer
import com.example.ui.theme.NovaSurfaceOutline
import com.example.ui.theme.NovaWhite
import com.example.util.formatDuration
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PlayerScreen(
    playlist: List<TrackEntity>,
    currentTrack: TrackEntity?,
    playback: PlaybackSnapshot,
    onOpenMenu: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
    onToggleLoop: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Dynamic Dashboard ambient motion: drifting luminous red orbs on pure dynamic white canvas
    val bgMotion = rememberInfiniteTransition(label = "dashboard_aura")
    val driftPhase by bgMotion.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (playback.isPlaying) 6800 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aura_phase",
    )
    val breathAlpha by bgMotion.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.19f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aura_breath",
    )

    val discScale by animateFloatAsState(
        targetValue = if (playback.isPlaying && currentTrack != null) 1.045f else 0.965f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "disc_live_scale",
    )

    val ambientTint by animateColorAsState(
        targetValue = when {
            playback.isLooping && playback.isPlaying -> NovaRedPulse
            playback.isPlaying -> NovaRedBright
            else -> NovaRedPrimary
        },
        animationSpec = tween(500),
        label = "ambient_tint",
    )
    val effectiveGlow = if (playback.isPlaying) breathAlpha else 0.055f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NovaWhite)
            .drawBehind {
                // Smooth dynamic white vertical luminance base
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            NovaWhite,
                            NovaCanvasWarm.copy(alpha = if (playback.isPlaying) 0.95f else 0.65f),
                            NovaWhite,
                        ),
                    ),
                )

                // Drifting primary red aura orb behind the spinning disc
                val orb1Center = Offset(
                    x = size.width * (0.50f + 0.12f * cos(driftPhase)),
                    y = size.height * (0.24f + 0.05f * sin(driftPhase)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientTint.copy(alpha = effectiveGlow),
                            NovaCanvasBlush.copy(alpha = effectiveGlow * 0.65f),
                            Color.Transparent,
                        ),
                        center = orb1Center,
                        radius = size.minDimension * 0.78f,
                    ),
                    radius = size.minDimension * 0.78f,
                    center = orb1Center,
                )

                // Secondary counter-drifting blush aura near lower library box
                val orb2Center = Offset(
                    x = size.width * (0.52f - 0.16f * sin(driftPhase)),
                    y = size.height * (0.78f + 0.04f * cos(driftPhase)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NovaRedSoftContainer.copy(alpha = if (playback.isPlaying) 0.55f else 0.25f),
                            Color.Transparent,
                        ),
                        center = orb2Center,
                        radius = size.minDimension * 0.66f,
                    ),
                    radius = size.minDimension * 0.66f,
                    center = orb2Center,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Dynamic Minimalist Top Bar
            MinimalTopBar(
                isPlaying = playback.isPlaying,
                onOpenMenu = onOpenMenu,
            )

            // Responsive Sketch Layout:
            // Compact: Disc -> Title/Slider -> 3 Dynamic Buttons (Loop | Pause/Play | Restart) -> Big Dynamic Box
            // Wide: Left column (Disc + 3 Buttons) | Right column (Big Dynamic Box)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 18.dp),
            ) {
                val isWide = maxWidth >= 680.dp && maxHeight >= 400.dp
                val durationMs = playback.durationMs.coerceAtLeast(currentTrack?.durationMs ?: 0L)
                val progressFraction = if (durationMs > 0L) {
                    (playback.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                if (isWide) {
                    val discSize = (maxHeight * 0.48f).coerceIn(170.dp, 260.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 16.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            SpinningDisc(
                                coverImageModel = currentTrack?.coverImagePath,
                                isPlaying = playback.isPlaying && currentTrack != null,
                                progressFraction = if (currentTrack != null) progressFraction else 0f,
                                discSize = discSize,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = discScale
                                    scaleY = discScale
                                },
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            ActiveTrackMetaAndSlider(
                                currentTrack = currentTrack,
                                playback = playback,
                                onSeek = onSeek,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            ThreeControlButtonsRow(
                                isPlaying = playback.isPlaying,
                                isLooping = playback.isLooping,
                                onToggleLoop = onToggleLoop,
                                onTogglePlayPause = onTogglePlayPause,
                                onRestart = onRestart,
                            )
                        }

                        BigMusicLibraryBox(
                            tracks = playlist,
                            activeTrackId = currentTrack?.id,
                            isPlaying = playback.isPlaying,
                            isLooping = playback.isLooping,
                            onSelectTrack = onSelectTrack,
                            onDeleteTrack = onDeleteTrack,
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    val discSize = minOf(maxWidth * 0.56f, maxHeight * 0.29f).coerceIn(156.dp, 230.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .align(Alignment.Center)
                            .padding(bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // 1. Dynamic Spinning Disc Stage
                        SpinningDisc(
                            coverImageModel = currentTrack?.coverImagePath,
                            isPlaying = playback.isPlaying && currentTrack != null,
                            progressFraction = if (currentTrack != null) progressFraction else 0f,
                            discSize = discSize,
                            modifier = Modifier.graphicsLayer {
                                scaleX = discScale
                                scaleY = discScale
                            },
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dynamic active song title & seek slider
                        ActiveTrackMetaAndSlider(
                            currentTrack = currentTrack,
                            playback = playback,
                            onSeek = onSeek,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 2. Exactly 3 Dynamic Red Buttons: Loop | Pause/Play | Restart
                        ThreeControlButtonsRow(
                            isPlaying = playback.isPlaying,
                            isLooping = playback.isLooping,
                            onToggleLoop = onToggleLoop,
                            onTogglePlayPause = onTogglePlayPause,
                            onRestart = onRestart,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 3. Big Dynamic Music Box with animated waves & glowing border
                        BigMusicLibraryBox(
                            tracks = playlist,
                            activeTrackId = currentTrack?.id,
                            isPlaying = playback.isPlaying,
                            isLooping = playback.isLooping,
                            onSelectTrack = onSelectTrack,
                            onDeleteTrack = onDeleteTrack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalTopBar(
    isPlaying: Boolean,
    onOpenMenu: () -> Unit,
) {
    val dotPulse = rememberInfiniteTransition(label = "live_dot")
    val dotScale by dotPulse.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "dot_scale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Dynamic 3-line menu pill button (ONLY entry to Add Music)
        DynamicRedIconPillButton(
            icon = Icons.Rounded.Menu,
            contentDescription = stringResource(R.string.cd_open_menu),
            onClick = onOpenMenu,
            tag = "menu_button",
        )

        // Dynamic Brand Pill with pulsing live crimson dot when playing
        Surface(
            shape = RoundedCornerShape(50),
            color = NovaWhite.copy(alpha = 0.92f),
            modifier = Modifier
                .shadow(
                    elevation = if (isPlaying) 8.dp else 3.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = NovaRedPrimary.copy(alpha = 0.22f),
                    spotColor = NovaRedPrimary.copy(alpha = 0.22f),
                )
                .border(
                    width = 1.dp,
                    color = if (isPlaying) NovaRedPrimary.copy(alpha = 0.40f) else NovaSurfaceOutline,
                    shape = RoundedCornerShape(50),
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.nova_music_logo),
                    contentDescription = stringResource(R.string.cd_nova_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(1.dp, NovaRedSoftContainer, CircleShape),
                )
                Text(
                    text = stringResource(R.string.brand_wordmark),
                    style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 2.0.sp),
                    color = NovaInkPrimary,
                )
                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(NovaRedBright),
                    )
                }
            }
        }

        // Balance spacer matching menu pill size
        Spacer(modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun ActiveTrackMetaAndSlider(
    currentTrack: TrackEntity?,
    playback: PlaybackSnapshot,
    onSeek: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (currentTrack == null) {
            Text(
                text = stringResource(R.string.brand_wordmark),
                style = MaterialTheme.typography.titleLarge,
                color = NovaInkPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = NovaInkTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        } else {
            val statusText = when {
                playback.isLooping && playback.isPlaying -> stringResource(R.string.status_looping)
                playback.isPlaying -> stringResource(R.string.status_playing)
                playback.isPrepared -> stringResource(R.string.status_paused)
                else -> stringResource(R.string.status_ready)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (playback.isPlaying) {
                    MiniEqualizerBars(color = NovaRedPrimary)
                } else if (playback.isPreparing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 2.dp,
                        color = NovaRedPrimary,
                    )
                }
                AnimatedContent(
                    targetState = currentTrack.title,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "track_title",
                ) { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = NovaInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val totalDurationMs = playback.durationMs.coerceAtLeast(currentTrack.durationMs).coerceAtLeast(1L)
            var isSeeking by remember(currentTrack.id) { mutableStateOf(false) }
            var sliderDraftMs by remember(currentTrack.id) { mutableFloatStateOf(0f) }
            val displayedPositionMs = if (isSeeking) {
                sliderDraftMs.toLong()
            } else {
                playback.currentPositionMs.coerceIn(0L, totalDurationMs)
            }

            Slider(
                value = displayedPositionMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                onValueChange = { value ->
                    isSeeking = true
                    sliderDraftMs = value
                },
                onValueChangeFinished = {
                    onSeek(sliderDraftMs.toLong())
                    isSeeking = false
                },
                valueRange = 0f..totalDurationMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = NovaRedPrimary,
                    activeTrackColor = NovaRedPrimary,
                    inactiveTrackColor = NovaRedSoftContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("playback_slider"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(displayedPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaInkSecondary,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (playback.isPlaying) NovaRedSoftContainer else Color.Transparent,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NovaRedPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = formatDuration(playback.durationMs.coerceAtLeast(currentTrack.durationMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaInkTertiary,
                )
            }
        }
    }
}

/**
 * Strictly 3 dynamic red buttons below the disc matching the user's sketch:
 * 1) Loop (spin burst on toggle + active liquid glow)
 * 2) Pause / Unpause (liquid gradient + shape morph + pulsing halo)
 * 3) Restart (-360° rewind spin burst on tap)
 */
@Composable
private fun ThreeControlButtonsRow(
    isPlaying: Boolean,
    isLooping: Boolean,
    onToggleLoop: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. Loop Button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DynamicRedControlButton(
                icon = if (isLooping) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = if (isLooping) {
                    stringResource(R.string.cd_loop_on)
                } else {
                    stringResource(R.string.cd_loop_off)
                },
                isActive = isLooping,
                spinDirection = 180f,
                onClick = onToggleLoop,
                size = 56.dp,
                tag = "loop_button",
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.action_loop),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isLooping) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isLooping) NovaRedPrimary else NovaInkSecondary,
            )
        }

        // 2. Center Dynamic Pause / Play Button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DynamicRedPlayButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) {
                    stringResource(R.string.cd_pause)
                } else {
                    stringResource(R.string.cd_play)
                },
                isPlaying = isPlaying,
                onClick = onTogglePlayPause,
                size = 68.dp,
                tag = "play_pause_button",
            )
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "play_label",
            ) { playing ->
                Text(
                    text = if (playing) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = NovaRedPrimary,
                )
            }
        }

        // 3. Restart Button (rewinds with -360° burst animation)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DynamicRedControlButton(
                icon = Icons.Rounded.Replay,
                contentDescription = stringResource(R.string.cd_restart),
                isActive = false,
                spinDirection = -360f,
                onClick = onRestart,
                size = 56.dp,
                tag = "restart_button",
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.action_restart),
                style = MaterialTheme.typography.bodySmall,
                color = NovaInkSecondary,
            )
        }
    }
}

/**
 * Dynamic big box directly below the 3 controls showing every added track.
 * Features a gliding gradient crimson border, rolling live soundwaves, and spring-animated rows.
 * Intentionally contains NO Add Music button — music addition is strictly from the 3-line menu.
 */
@Composable
private fun BigMusicLibraryBox(
    tracks: List<TrackEntity>,
    activeTrackId: Long?,
    isPlaying: Boolean,
    isLooping: Boolean,
    onSelectTrack: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Gliding shimmer border around the big box
    val borderMotion = rememberInfiniteTransition(label = "box_border_shimmer")
    val shimmerShift by borderMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 3200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer_shift",
    )

    val dynamicBorderBrush = Brush.linearGradient(
        colors = listOf(
            NovaRedPrimary.copy(alpha = if (isPlaying) 0.72f else 0.36f),
            NovaRedPulse.copy(alpha = if (isPlaying) 0.35f else 0.14f),
            NovaRedBright.copy(alpha = if (isPlaying) 0.80f else 0.40f),
        ),
        start = Offset(x = shimmerShift * 380f, y = 0f),
        end = Offset(x = 120f + (1f - shimmerShift) * 420f, y = 600f),
    )

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isPlaying) 14.dp else 8.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = NovaRedPrimary.copy(alpha = if (isPlaying) 0.24f else 0.12f),
                spotColor = NovaRedPrimary.copy(alpha = if (isPlaying) 0.28f else 0.14f),
            )
            .border(
                width = if (isPlaying) 2.dp else 1.5.dp,
                brush = dynamicBorderBrush,
                shape = RoundedCornerShape(28.dp),
            )
            .testTag("music_library_box"),
        shape = RoundedCornerShape(28.dp),
        color = NovaWhite,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live flowing soundwaves echoing the user's sketch
            SoundwaveDecoration(
                isActive = isPlaying,
                alpha = if (tracks.isEmpty()) 0.30f else if (isPlaying) 0.13f else 0.06f,
                modifier = Modifier.fillMaxSize(),
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Header bar inside the big box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    NovaCanvasBlush.copy(alpha = if (isPlaying) 0.88f else 0.60f),
                                    Color.Transparent,
                                ),
                            ),
                        )
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.library_box_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = NovaInkPrimary,
                        )
                        if (isPlaying && isLooping) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(NovaRedSoftContainer)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.status_looping),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = NovaRedPrimary,
                                )
                            }
                        }
                    }

                    // Dynamic animated track count pill
                    AnimatedContent(
                        targetState = tracks.size,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.6f)) + fadeIn(tween(150))) togetherWith
                                (scaleOut(tween(100)) + fadeOut(tween(100)))
                        },
                        label = "track_count_badge",
                    ) { count ->
                        val countText = when (count) {
                            0 -> stringResource(R.string.menu_tracks_count_zero)
                            1 -> stringResource(R.string.menu_tracks_count_one)
                            else -> stringResource(R.string.menu_tracks_count_many, count)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(NovaRedDeep, NovaRedBright),
                                    ),
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelSmall,
                                color = NovaWhite,
                            )
                        }
                    }
                }

                if (tracks.isEmpty()) {
                    // Clean empty state pointing strictly to the 3-line menu (no Add Music button here!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = NovaInkPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NovaInkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(tracks, key = { it.id }) { track ->
                            val isActive = track.id == activeTrackId
                            LibraryTrackRow(
                                track = track,
                                isActive = isActive,
                                isPlaying = isActive && isPlaying,
                                onClick = { onSelectTrack(track) },
                                onDelete = { onDeleteTrack(track) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTrackRow(
    track: TrackEntity,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "row_scale",
    )
    val rowBg by animateColorAsState(
        targetValue = if (isActive) NovaCanvasBlush else NovaCanvasWarm.copy(alpha = 0.72f),
        animationSpec = tween(220),
        label = "row_bg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isActive) 6.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = NovaRedPrimary.copy(alpha = 0.22f),
                spotColor = NovaRedPrimary.copy(alpha = 0.22f),
            )
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .border(
                width = if (isActive) 1.6.dp else 1.dp,
                color = if (isActive) NovaRedPrimary.copy(alpha = 0.72f) else NovaSurfaceOutline,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = NovaRedPrimary.copy(alpha = 0.18f)),
                onClick = onClick,
            )
            .padding(start = 10.dp, top = 7.dp, bottom = 7.dp, end = 2.dp)
            .testTag("home_track_${track.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Active vertical glowing indicator bar
        if (isActive) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(NovaRedBright, NovaRedDeep))),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .border(
                    width = if (isActive) 2.dp else 1.dp,
                    color = if (isActive) NovaRedPrimary else NovaRedSoftContainer,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            DiscCoverArtwork(coverImageModel = track.coverImagePath)
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isActive) NovaRedPrimary else NovaInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isPlaying) {
                    MiniEqualizerBars(color = NovaRedPrimary)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val subtitle = buildString {
                append(track.fileExtension)
                if (track.durationMs > 0L) {
                    append(" • ")
                    append(formatDuration(track.durationMs))
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = NovaInkTertiary,
                maxLines = 1,
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(48.dp)
                .testTag("home_delete_track_${track.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_track),
                tint = NovaRedPrimary.copy(alpha = 0.80f),
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

/**
 * Multi-layer flowing sine-like wave ribbons inside the big music box.
 * Gently breathes when idle and rolls smoothly when playing.
 */
@Composable
private fun SoundwaveDecoration(
    isActive: Boolean,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val waveTransition = rememberInfiniteTransition(label = "rolling_waves")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 2200 else 5800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val ampFactor by animateFloatAsState(
        targetValue = if (isActive) 1.0f else 0.55f,
        animationSpec = tween(500),
        label = "wave_amp",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val configs = listOf(
            Triple(0.36f, 22f, 0f),
            Triple(0.58f, 28f, 1.7f),
            Triple(0.80f, 19f, 3.2f),
        )
        val steps = 36
        configs.forEachIndexed { idx, (ratioY, baseAmp, phaseOffset) ->
            val centerY = h * ratioY
            val amp = baseAmp * ampFactor * density / 2.2f
            val path = Path()
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = w * (0.04f + 0.92f * t)
                val envelope = sin(t * PI).toFloat()
                val y = centerY + sin(t * 2.5f * PI + phase + phaseOffset).toFloat() * amp * envelope
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = (if (idx == 1) NovaRedBright else NovaRedPrimary).copy(alpha = alpha),
                style = Stroke(width = (2.8.dp).toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun MiniEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "eq1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(470), RepeatMode.Reverse),
        label = "eq2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.98f,
        animationSpec = infiniteRepeatable(tween(330), RepeatMode.Reverse),
        label = "eq3",
    )

    Row(
        modifier = modifier.height(13.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((13.dp * fraction).coerceAtLeast(3.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}
