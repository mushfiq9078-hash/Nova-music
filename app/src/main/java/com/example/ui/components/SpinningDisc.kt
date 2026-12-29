package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.DiscGrooveDark
import com.example.ui.theme.DiscGrooveLight
import com.example.ui.theme.DiscOuterRing
import com.example.ui.theme.DiscSilverRim
import com.example.ui.theme.NovaRedBright
import com.example.ui.theme.NovaRedDeep
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaRedPulse
import com.example.ui.theme.NovaWhite
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * Minimalist studio vinyl disc centerpiece that rotates continuously while playing
 * and freezes at its exact angle when paused.
 */
@Composable
fun SpinningDisc(
    coverImageModel: Any?,
    isPlaying: Boolean,
    progressFraction: Float,
    modifier: Modifier = Modifier,
    discSize: Dp? = null,
    showAmbientPulse: Boolean = true,
) {
    val discDescription = stringResource(R.string.cd_album_disc)
    var rotationDegrees by remember { mutableFloatStateOf(0f) }

    // Continuous angle accumulator: freezes cleanly at current angle when paused
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val deltaSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            // ~33 RPM inspired gentle elegant spin (36 deg/sec = 10s per revolution)
            rotationDegrees = (rotationDegrees + deltaSec * 36f) % 360f
        }
    }

    val pulseScale: Float
    val pulseAlpha: Float
    if (isPlaying && showAmbientPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "disc_pulse")
        pulseScale = pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.075f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_scale",
        ).value
        pulseAlpha = pulseTransition.animateFloat(
            initialValue = 0.24f,
            targetValue = 0.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_alpha",
        ).value
    } else {
        pulseScale = 1.0f
        pulseAlpha = 0.07f
    }

    val sizeModifier = if (discSize != null) {
        Modifier.size(discSize)
    } else {
        Modifier.aspectRatio(1f)
    }

    Box(
        modifier = modifier
            .then(sizeModifier)
            .semantics { contentDescription = discDescription },
        contentAlignment = Alignment.Center,
    ) {
        // Ambient dynamic red halo rings when playing
        if (showAmbientPulse) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = size.minDimension * 0.44f
                val activeScale = pulseScale
                val outerAlpha = pulseAlpha

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NovaRedPrimary.copy(alpha = outerAlpha * 1.15f),
                            NovaRedPulse.copy(alpha = outerAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = baseRadius * 1.24f * activeScale,
                    ),
                    radius = baseRadius * 1.24f * activeScale,
                )

                // Outer delicate progress track arc
                val trackRadius = baseRadius * 1.06f
                drawCircle(
                    color = NovaRedPrimary.copy(alpha = 0.10f),
                    radius = trackRadius,
                    style = Stroke(width = 3.dp.toPx()),
                )

                if (progressFraction > 0.001f) {
                    val sweep = (progressFraction.coerceIn(0f, 1f)) * 360f
                    val arcTopLeft = Offset(center.x - trackRadius, center.y - trackRadius)
                    val arcSize = androidx.compose.ui.geometry.Size(trackRadius * 2f, trackRadius * 2f)
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(NovaRedDeep, NovaRedBright, NovaRedPrimary, NovaRedDeep),
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }

        // Rotating vinyl disc body
        Box(
            modifier = Modifier
                .fillMaxSize(0.84f)
                .shadow(
                    elevation = if (isPlaying) 24.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = NovaRedPrimary.copy(alpha = 0.28f),
                    spotColor = NovaRedDeep.copy(alpha = 0.34f),
                )
                .clip(CircleShape)
                .graphicsLayer { rotationZ = rotationDegrees },
            contentAlignment = Alignment.Center,
        ) {
            // Precision vinyl groove surface
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f

                // Rich dark obsidian-crimson vinyl base
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DiscGrooveLight,
                            DiscOuterRing,
                            DiscGrooveDark,
                            DiscOuterRing,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                )

                // Outer silver-rose edge bevel
                drawCircle(
                    color = DiscSilverRim.copy(alpha = 0.38f),
                    radius = radius - 2.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx()),
                )

                // Subtle crimson inner accent ring
                drawCircle(
                    color = NovaRedPrimary.copy(alpha = 0.72f),
                    radius = radius * 0.91f,
                    style = Stroke(width = 1.6.dp.toPx()),
                )

                // Concentric micro-grooves
                val grooveCount = 12
                for (i in 0 until grooveCount) {
                    val ratio = 0.54f + (i * 0.030f)
                    val alpha = if (i % 2 == 0) 0.20f else 0.10f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = radius * ratio,
                        style = Stroke(width = 0.9.dp.toPx()),
                    )
                }

                // Small radial red rotation markers on the rim so spinning is unmistakably crisp
                for (deg in listOf(0, 120, 240)) {
                    val rad = Math.toRadians(deg.toDouble())
                    val dotR = radius * 0.855f
                    drawCircle(
                        color = NovaRedBright.copy(alpha = 0.85f),
                        radius = 2.4.dp.toPx(),
                        center = Offset(
                            x = center.x + (dotR * cos(rad)).toFloat(),
                            y = center.y + (dotR * sin(rad)).toFloat(),
                        ),
                    )
                }
            }

            // Rotating center artwork: smoothly swaps from Nova Music logo to selected song's image
            Box(
                modifier = Modifier
                    .fillMaxSize(0.58f)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(listOf(NovaRedBright, NovaWhite, NovaRedDeep)),
                        shape = CircleShape,
                    )
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(NovaWhite),
                contentAlignment = Alignment.Center,
            ) {
                DiscCoverArtwork(coverImageModel = coverImageModel)
            }

            // Sleek minimal center spindle ring so custom song logos stay clearly visible
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(NovaRedPrimary.copy(alpha = 0.88f))
                    .border(2.dp, NovaWhite, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(NovaWhite),
                )
            }
        }

        // Static glossy specular light sheen (stays fixed while disc rotates underneath!)
        Canvas(modifier = Modifier.fillMaxSize(0.84f)) {
            val radius = size.minDimension / 2f
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.65f, size.height * 0.65f),
                ),
                startAngle = -145f,
                sweepAngle = 55f,
                useCenter = true,
                topLeft = Offset.Zero,
                size = size,
            )
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    start = Offset(size.width, size.height),
                    end = Offset(size.width * 0.35f, size.height * 0.35f),
                ),
                startAngle = 35f,
                sweepAngle = 48f,
                useCenter = true,
                topLeft = Offset.Zero,
                size = size,
            )
            // Crisp hairline rim highlight
            drawCircle(
                color = NovaWhite.copy(alpha = 0.14f),
                radius = radius - 0.5.dp.toPx(),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

@Composable
fun DiscCoverArtwork(
    coverImageModel: Any?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val logoDescription = stringResource(R.string.cd_nova_logo)

    val resolvedModel = remember(coverImageModel) {
        when (coverImageModel) {
            is String -> File(coverImageModel).takeIf { it.exists() }
            else -> coverImageModel
        }
    }

    androidx.compose.animation.AnimatedContent(
        targetState = resolvedModel,
        transitionSpec = {
            (androidx.compose.animation.fadeIn(tween(260)) + androidx.compose.animation.scaleIn(tween(260), initialScale = 0.88f)) togetherWith
                (androidx.compose.animation.fadeOut(tween(200)) + androidx.compose.animation.scaleOut(tween(200), targetScale = 0.92f))
        },
        label = "disc_cover_swap",
        modifier = modifier.fillMaxSize(),
    ) { model ->
        if (model != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(model)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cd_selected_cover),
                contentScale = ContentScale.Crop,
                error = painterResource(R.drawable.nova_music_logo),
                placeholder = painterResource(R.drawable.nova_music_logo),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.nova_music_logo),
                contentDescription = logoDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .background(NovaWhite)
                    .padding(10.dp),
            )
        }
    }
}
