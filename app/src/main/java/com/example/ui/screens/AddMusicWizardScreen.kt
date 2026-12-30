package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SelectedAudioMetadata
import com.example.player.PreviewPlaybackState
import com.example.ui.AddMusicWizardState
import com.example.ui.WizardError
import com.example.ui.WizardStep
import com.example.ui.components.DynamicRedIconPillButton
import com.example.ui.components.DynamicRedOutlinedButton
import com.example.ui.components.DynamicRedPrimaryButton
import com.example.ui.components.DynamicRedTextButton
import com.example.ui.components.SpinningDisc
import com.example.ui.components.rememberLiquidRedBrush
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
import com.example.util.formatFileSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AddMusicWizardScreen(
    state: AddMusicWizardState,
    previewState: PreviewPlaybackState,
    onAudioPicked: (android.net.Uri) -> Unit,
    onPreviewDeviceSong: (SelectedAudioMetadata) -> Unit,
    onUploadDeviceSong: (SelectedAudioMetadata) -> Unit,
    onRefreshDeviceSongs: () -> Unit,
    onSongTitleChanged: (String) -> Unit,
    onCoverPicked: (android.net.Uri) -> Unit,
    onRemoveCover: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hardware / gesture Back navigates one step back cleanly
    BackHandler(enabled = true) {
        onBack()
    }

    // Zero-permission SAF Audio Document Picker
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onAudioPicked(uri)
        }
    }

    // Zero-permission Android Photo Picker for optional JPG/PNG song cover art
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onCoverPicked(uri)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = state.step.index / 3f,
        animationSpec = tween(durationMillis = 320),
        label = "wizard_progress",
    )

    val isPreviewLive = previewState.isPlaying
    val bgMotion = rememberInfiniteTransition(label = "wizard_aura")
    val driftPhase by bgMotion.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPreviewLive) 6800 else 11800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wizard_aura_phase",
    )
    val breathAlpha by bgMotion.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.19f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wizard_aura_breath",
    )
    val ambientTint by animateColorAsState(
        targetValue = if (isPreviewLive) NovaRedBright else NovaRedPrimary,
        animationSpec = tween(500),
        label = "wizard_ambient_tint",
    )
    val effectiveGlow = if (isPreviewLive) breathAlpha else 0.075f
    val progressBrush = rememberLiquidRedBrush(isEnergized = isPreviewLive || state.selectedAudio != null)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NovaWhite)
            .drawBehind {
                // Smooth dynamic white vertical luminance base matching Home Screen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            NovaWhite,
                            NovaCanvasWarm.copy(alpha = if (isPreviewLive) 0.96f else 0.70f),
                            NovaWhite,
                        ),
                    ),
                )

                // Drifting primary crimson aura orb
                val orb1Center = Offset(
                    x = size.width * (0.50f + 0.14f * cos(driftPhase)),
                    y = size.height * (0.20f + 0.05f * sin(driftPhase)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientTint.copy(alpha = effectiveGlow),
                            NovaCanvasBlush.copy(alpha = effectiveGlow * 0.70f),
                            Color.Transparent,
                        ),
                        center = orb1Center,
                        radius = size.minDimension * 0.80f,
                    ),
                    radius = size.minDimension * 0.80f,
                    center = orb1Center,
                )

                // Counter-drifting blush aura near lower dynamic music box
                val orb2Center = Offset(
                    x = size.width * (0.52f - 0.18f * sin(driftPhase)),
                    y = size.height * (0.72f + 0.05f * cos(driftPhase)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NovaRedSoftContainer.copy(alpha = if (isPreviewLive) 0.62f else 0.34f),
                            Color.Transparent,
                        ),
                        center = orb2Center,
                        radius = size.minDimension * 0.70f,
                    ),
                    radius = size.minDimension * 0.70f,
                    center = orb2Center,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding(),
        ) {
            // Dynamic Minimalist Wizard Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DynamicRedIconPillButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_wizard),
                    isHighlighted = false,
                    onClick = { if (!state.isSaving) onClose() },
                    tag = "wizard_close_button",
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.wizard_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = NovaInkPrimary,
                    )
                    Text(
                        text = stringResource(R.string.wizard_step_indicator, state.step.index),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = NovaRedPrimary,
                    )
                }

                if (state.step == WizardStep.SELECT_AUDIO) {
                    DynamicRedIconPillButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.wizard_device_music_refresh_cd),
                        isHighlighted = state.isLoadingDeviceSongs,
                        onClick = {
                            if (!state.isLoadingDeviceSongs && !state.isSaving) {
                                onRefreshDeviceSongs()
                            }
                        },
                        tag = "wizard_refresh_device_music",
                    )
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Dynamic flowing liquid-red step progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NovaRedSoftContainer.copy(alpha = 0.85f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = NovaRedPrimary.copy(alpha = 0.40f),
                            spotColor = NovaRedDeep.copy(alpha = 0.42f),
                        )
                        .clip(RoundedCornerShape(50))
                        .background(progressBrush),
                )
            }

        // Step Body with crisp directional slide transitions
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    if (targetState.index > initialState.index) {
                        (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(260)) { -it / 3 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(180)))
                    }
                },
                label = "wizard_step_content",
            ) { step ->
                if (step == WizardStep.SELECT_AUDIO) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 520.dp)
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        StepSelectAudio(
                            state = state,
                            previewState = previewState,
                            onPickAudio = {
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            },
                            onPreviewDeviceSong = onPreviewDeviceSong,
                            onUploadDeviceSong = onUploadDeviceSong,
                            onRefreshDeviceSongs = onRefreshDeviceSongs,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when (step) {
                            WizardStep.SONG_NAME -> StepSongName(
                                state = state,
                                onSongTitleChanged = onSongTitleChanged,
                                onNext = onNext,
                            )

                            WizardStep.COVER_ART -> StepCoverArt(
                                state = state,
                                onPickImage = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onRemoveImage = onRemoveCover,
                            )

                            WizardStep.SELECT_AUDIO -> Unit
                        }
                    }
                }
            }

            if (state.isSaving) {
                Surface(
                    color = NovaWhite.copy(alpha = 0.88f),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(
                            color = NovaRedPrimary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.wizard_saving),
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaRedPrimary,
                        )
                    }
                }
            }
        }

        // Bottom Wizard Action Bar: Back | Skip (Step 3) | Next
        Surface(
            color = NovaWhite.copy(alpha = 0.92f),
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            border = BorderStroke(
                width = 1.2.dp,
                color = NovaRedPrimary.copy(alpha = 0.16f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    ambientColor = NovaRedPrimary.copy(alpha = 0.16f),
                    spotColor = NovaRedPrimary.copy(alpha = 0.20f),
                ),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Back button available across ALL steps
                    DynamicRedOutlinedButton(
                        text = stringResource(R.string.action_back),
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onBack,
                        enabled = !state.isSaving,
                        horizontalPadding = 14.dp,
                        tag = "wizard_back_button",
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Skip button on optional artwork step (Step 3)
                    if (state.step == WizardStep.COVER_ART) {
                        DynamicRedTextButton(
                            text = stringResource(R.string.action_skip),
                            onClick = onSkip,
                            enabled = !state.isSaving,
                            horizontalPadding = 10.dp,
                            tag = "wizard_skip_button",
                        )
                    }

                    // Next button across ALL steps (saves and plays on Step 3)
                    DynamicRedPrimaryButton(
                        text = stringResource(R.string.action_next),
                        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = onNext,
                        enabled = !state.isSaving && !state.isInspectingAudio,
                        horizontalPadding = 18.dp,
                        tag = "wizard_next_button",
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ColumnScope.StepSelectAudio(
    state: AddMusicWizardState,
    previewState: PreviewPlaybackState,
    onPickAudio: () -> Unit,
    onPreviewDeviceSong: (SelectedAudioMetadata) -> Unit,
    onUploadDeviceSong: (SelectedAudioMetadata) -> Unit,
    onRefreshDeviceSongs: () -> Unit,
) {
    Text(
        text = stringResource(R.string.wizard_step1_heading),
        style = MaterialTheme.typography.headlineMedium,
        color = NovaInkPrimary,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.wizard_step1_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = NovaInkSecondary,
        textAlign = TextAlign.Center,
        maxLines = 2,
    )

    Spacer(modifier = Modifier.height(12.dp))

    val audio = state.selectedAudio
    val shimmerBrush = rememberShimmerCrimsonBorderBrush(isActive = audio != null || previewState.isPlaying)
    val selectedIconBrush = rememberLiquidRedBrush(isEnergized = true)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (audio != null) 10.dp else 5.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = NovaRedPrimary.copy(alpha = if (audio != null) 0.24f else 0.10f),
                spotColor = NovaRedPrimary.copy(alpha = if (audio != null) 0.26f else 0.12f),
            )
            .clip(RoundedCornerShape(22.dp))
            .background(if (audio != null) NovaCanvasBlush.copy(alpha = 0.94f) else NovaWhite.copy(alpha = 0.88f))
            .border(
                width = if (audio != null) 1.8.dp else 1.3.dp,
                brush = shimmerBrush,
                shape = RoundedCornerShape(22.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (state.isInspectingAudio) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(color = NovaRedPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                Text(
                    text = "Reading audio info…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaRedPrimary,
                )
            }
        } else if (audio == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NovaRedSoftContainer.copy(alpha = 0.90f))
                        .border(1.2.dp, NovaRedPrimary.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = NovaRedPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.wizard_step1_empty_label),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = NovaInkPrimary,
                    )
                    Text(
                        text = stringResource(R.string.wizard_step1_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaInkTertiary,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = NovaRedPrimary.copy(alpha = 0.36f),
                            spotColor = NovaRedDeep.copy(alpha = 0.40f),
                        )
                        .clip(CircleShape)
                        .background(selectedIconBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = NovaWhite,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NovaRedPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = audio.extension,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NovaRedPrimary,
                        )
                        if (audio.durationMs > 0L) {
                            Text(
                                text = "• ${formatDuration(audio.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NovaInkSecondary,
                            )
                        }
                    }
                    Text(
                        text = audio.suggestedTitle.ifBlank { audio.displayName },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = NovaInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (audio.sizeBytes > 0L) {
                        Text(
                            text = formatFileSize(audio.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = NovaInkTertiary,
                        )
                    }
                }
            }
        }
    }

    if (state.error == WizardError.AUDIO_REQUIRED) {
        Spacer(modifier = Modifier.height(8.dp))
        ValidationBanner(text = stringResource(R.string.wizard_step1_required_error))
    }

    Spacer(modifier = Modifier.height(12.dp))

    DynamicRedPrimaryButton(
        text = if (audio == null) {
            stringResource(R.string.wizard_step1_pick_button)
        } else {
            stringResource(R.string.wizard_step1_change_button)
        },
        leadingIcon = Icons.Rounded.AudioFile,
        onClick = onPickAudio,
        modifier = Modifier.fillMaxWidth(),
        tag = "wizard_pick_audio_button",
    )

    Spacer(modifier = Modifier.height(16.dp))

    // Pure dynamic swirling box below Choose Audio File — no cluttered header or placeholder text
    val boxBorderBrush = rememberShimmerCrimsonBorderBrush(isActive = previewState.isPlaying || state.deviceSongs.isNotEmpty())
    val boxShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .shadow(
                elevation = if (previewState.isPlaying) 14.dp else 9.dp,
                shape = boxShape,
                ambientColor = NovaRedPrimary.copy(alpha = if (previewState.isPlaying) 0.24f else 0.13f),
                spotColor = NovaRedPrimary.copy(alpha = if (previewState.isPlaying) 0.28f else 0.16f),
            )
            .border(
                width = if (previewState.isPlaying) 2.dp else 1.5.dp,
                brush = boxBorderBrush,
                shape = boxShape,
            ),
        shape = boxShape,
        color = NovaWhite.copy(alpha = 0.90f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Dynamic curved red swirling ribbon waves echoing the user's curved sketch lines
            SwirlingRedWavesCanvas(
                isEnergized = previewState.isPlaying,
                isEmpty = state.deviceSongs.isEmpty(),
                modifier = Modifier.fillMaxSize(),
            )

            when {
                state.isLoadingDeviceSongs && state.deviceSongs.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = NovaRedPrimary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                state.deviceSongs.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wizard_device_music_list"),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        items(
                            items = state.deviceSongs,
                            key = { it.uri.toString() },
                        ) { song ->
                            val isPreviewTarget = previewState.uri == song.uri
                            val isPreviewPlaying = isPreviewTarget && previewState.isPlaying
                            val isPreviewPreparing = isPreviewTarget && previewState.isPreparing
                            val isSelected = state.selectedAudio?.uri == song.uri
                            DeviceAudioSongRow(
                                song = song,
                                isSelected = isSelected,
                                isPreviewTarget = isPreviewTarget,
                                isPreviewPlaying = isPreviewPlaying,
                                isPreviewPreparing = isPreviewPreparing,
                                onPreviewClick = { onPreviewDeviceSong(song) },
                                onUploadClick = { onUploadDeviceSong(song) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberShimmerCrimsonBorderBrush(
    isActive: Boolean,
): Brush {
    val borderMotion = rememberInfiniteTransition(label = "wizard_border_shimmer")
    val shimmerShift by borderMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 3200 else 6200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wizard_shimmer_shift",
    )
    return Brush.linearGradient(
        colors = listOf(
            NovaRedPrimary.copy(alpha = if (isActive) 0.78f else 0.42f),
            NovaRedPulse.copy(alpha = if (isActive) 0.36f else 0.16f),
            NovaRedBright.copy(alpha = if (isActive) 0.86f else 0.46f),
        ),
        start = Offset(x = shimmerShift * 380f, y = 0f),
        end = Offset(x = 120f + (1f - shimmerShift) * 420f, y = 600f),
    )
}

/**
 * Four gracefully arched, softly glowing dynamic crimson waves that curve, bend,
 * undulate, and drift continuously inside the box beneath Choose Audio File.
 */
@Composable
private fun SwirlingRedWavesCanvas(
    isEnergized: Boolean,
    isEmpty: Boolean,
    modifier: Modifier = Modifier,
) {
    val waveTransition = rememberInfiniteTransition(label = "swirling_red_waves")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isEnergized) 2600 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "swirl_phase",
    )
    val drift by waveTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isEnergized) 3400 else 6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "swirl_drift",
    )
    val ampScale by animateFloatAsState(
        targetValue = if (isEnergized) 1.25f else 1.0f,
        animationSpec = tween(480),
        label = "swirl_amp",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseAlpha = when {
            isEmpty && isEnergized -> 0.72f
            isEmpty -> 0.56f
            isEnergized -> 0.24f
            else -> 0.16f
        }

        // Subtle curved glowing ambient wash swirling behind the red lines
        val washCenter = Offset(
            x = w * (0.50f + 0.18f * drift),
            y = h * (0.50f + 0.08f * sin(phase)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NovaRedSoftContainer.copy(alpha = if (isEmpty) 0.55f else 0.24f),
                    Color.Transparent,
                ),
                center = washCenter,
                radius = size.minDimension * 0.65f,
            ),
            radius = size.minDimension * 0.65f,
            center = washCenter,
        )

        // Four distinct curved horizontal ribbons matching the user's hand-drawn arched lines
        data class RibbonSpec(
            val yRatio: Float,
            val archHeightDp: Float,
            val waveAmpDp: Float,
            val strokeDp: Float,
            val tiltFactor: Float,
            val phaseOffset: Float,
            val color: Color,
        )

        val ribbons = listOf(
            RibbonSpec(0.18f, -20f, 12f, 5.2f, -0.05f, 0.0f, NovaRedPrimary),
            RibbonSpec(0.41f, 16f, 15f, 5.8f, 0.04f, 1.45f, NovaRedBright),
            RibbonSpec(0.66f, -14f, 14f, 5.6f, -0.03f, 2.9f, NovaRedPulse),
            RibbonSpec(0.86f, 22f, 11f, 5.0f, 0.06f, 4.35f, NovaRedDeep),
        )

        val steps = 42
        ribbons.forEachIndexed { idx, spec ->
            val path = Path()
            val yBase = h * spec.yRatio + drift * (if (idx % 2 == 0) 9.dp.toPx() else -9.dp.toPx())
            val archPx = spec.archHeightDp.dp.toPx() * ampScale
            val wavePx = spec.waveAmpDp.dp.toPx() * ampScale
            val startX = w * 0.03f
            val endX = w * 0.97f

            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = startX + (endX - startX) * t
                val centered = t - 0.5f
                val arch = sin(t * PI).toFloat() * archPx * (0.70f + 0.30f * sin(phase + spec.phaseOffset))
                val undulation = sin(t * 2.2f * PI + phase + spec.phaseOffset).toFloat() * wavePx
                val swirlTilt = centered * h * spec.tiltFactor * cos(phase * 0.5f + spec.phaseOffset)
                val y = yBase + arch + undulation + swirlTilt
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            // Soft glowing crimson aura under each curved line
            drawPath(
                path = path,
                color = spec.color.copy(alpha = baseAlpha * 0.24f),
                style = Stroke(width = (spec.strokeDp * 2.5f).dp.toPx(), cap = StrokeCap.Round),
            )

            // Main dynamic crimson curved line with flowing horizontal gradient
            val lineBrush = Brush.horizontalGradient(
                colors = listOf(
                    spec.color.copy(alpha = baseAlpha * 0.32f),
                    NovaRedBright.copy(alpha = baseAlpha),
                    spec.color.copy(alpha = baseAlpha * 0.92f),
                    NovaRedPulse.copy(alpha = baseAlpha * 0.78f),
                    spec.color.copy(alpha = baseAlpha * 0.28f),
                ),
                startX = startX,
                endX = endX,
            )
            drawPath(
                path = path,
                brush = lineBrush,
                style = Stroke(width = spec.strokeDp.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun DeviceAudioSongRow(
    song: SelectedAudioMetadata,
    isSelected: Boolean,
    isPreviewTarget: Boolean,
    isPreviewPlaying: Boolean,
    isPreviewPreparing: Boolean,
    onPreviewClick: () -> Unit,
    onUploadClick: () -> Unit,
) {
    val isActive = isPreviewTarget || isSelected
    val rowInteraction = remember { MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (rowPressed) 0.965f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "device_row_scale",
    )
    val rowBg by animateColorAsState(
        targetValue = if (isActive) NovaCanvasBlush.copy(alpha = 0.93f) else NovaWhite.copy(alpha = 0.85f),
        animationSpec = tween(220),
        label = "device_row_bg",
    )
    val previewBrush = rememberLiquidRedBrush(isEnergized = isPreviewPlaying || isPreviewTarget)
    val uploadBrush = rememberLiquidRedBrush(isEnergized = true)

    val haloTransition = rememberInfiniteTransition(label = "preview_circle_halo")
    val haloScale by haloTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "preview_halo_scale",
    )
    val haloAlpha by haloTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "preview_halo_alpha",
    )

    val uploadInteraction = remember { MutableInteractionSource() }
    val uploadPressed by uploadInteraction.collectIsPressedAsState()
    val uploadScale by animateFloatAsState(
        targetValue = if (uploadPressed) 0.91f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "upload_btn_scale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
            }
            .shadow(
                elevation = if (isActive) 8.dp else 2.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = NovaRedPrimary.copy(alpha = if (isActive) 0.28f else 0.10f),
                spotColor = NovaRedPrimary.copy(alpha = if (isActive) 0.30f else 0.12f),
            )
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .border(
                width = if (isActive) 1.7.dp else 1.dp,
                color = if (isActive) NovaRedPrimary.copy(alpha = 0.80f) else NovaRedPrimary.copy(alpha = 0.18f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(
                interactionSource = rowInteraction,
                indication = ripple(color = NovaRedPrimary.copy(alpha = 0.18f)),
                onClick = onPreviewClick,
            )
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("device_song_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Active vertical glowing indicator bar matching Home Screen LibraryTrackRow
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

        // Play/Pause preview circle indicator with pulsing crimson halo when playing
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isPreviewPlaying) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                            alpha = haloAlpha
                        }
                        .clip(CircleShape)
                        .background(NovaRedBright.copy(alpha = 0.65f)),
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(
                        elevation = if (isPreviewTarget) 8.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = NovaRedPrimary.copy(alpha = 0.35f),
                        spotColor = NovaRedDeep.copy(alpha = 0.40f),
                    )
                    .clip(CircleShape)
                    .then(
                        if (isPreviewTarget) {
                            Modifier.background(previewBrush)
                        } else {
                            Modifier
                                .background(NovaRedSoftContainer.copy(alpha = 0.90f))
                                .border(1.dp, NovaRedPrimary.copy(alpha = 0.25f), CircleShape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isPreviewPreparing -> CircularProgressIndicator(
                        color = NovaWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    isPreviewPlaying -> Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = NovaWhite,
                        modifier = Modifier.size(22.dp),
                    )
                    isPreviewTarget -> Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = NovaWhite,
                        modifier = Modifier.size(22.dp),
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = NovaRedPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Song title & metadata
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = song.suggestedTitle.ifBlank { song.displayName },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isActive) NovaRedPrimary else NovaInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isPreviewPlaying) {
                    MiniEqualizerBars(color = NovaRedPrimary)
                }
            }
            val metaLine = when {
                isPreviewPlaying -> stringResource(R.string.wizard_device_music_preview_playing)
                isPreviewTarget && !isPreviewPreparing -> stringResource(R.string.wizard_device_music_preview_paused)
                else -> buildString {
                    append(song.extension)
                    if (song.durationMs > 0L) {
                        append(" • ")
                        append(formatDuration(song.durationMs))
                    }
                    song.artist?.let {
                        append(" • ")
                        append(it)
                    } ?: if (song.sizeBytes > 0L) {
                        append(" • ")
                        append(formatFileSize(song.sizeBytes))
                    } else {
                        Unit
                    }
                }
            }
            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPreviewPlaying) NovaRedPrimary else NovaInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Side Dynamic Liquid-Red Upload button -> selects song & auto-advances to Step 2
        Box(
            modifier = Modifier
                .height(48.dp)
                .graphicsLayer {
                    scaleX = uploadScale
                    scaleY = uploadScale
                }
                .clickable(
                    interactionSource = uploadInteraction,
                    indication = ripple(bounded = false, color = NovaRedPrimary.copy(alpha = 0.25f)),
                    role = Role.Button,
                    onClick = onUploadClick,
                )
                .padding(horizontal = 2.dp)
                .testTag("device_song_upload_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .shadow(
                        elevation = 7.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = NovaRedPrimary.copy(alpha = 0.36f),
                        spotColor = NovaRedDeep.copy(alpha = 0.40f),
                    )
                    .clip(RoundedCornerShape(50))
                    .background(uploadBrush)
                    .border(1.dp, NovaWhite.copy(alpha = 0.32f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = stringResource(R.string.wizard_device_music_upload_cd),
                    tint = NovaWhite,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.wizard_device_music_upload),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = NovaWhite,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StepSongName(
    state: AddMusicWizardState,
    onSongTitleChanged: (String) -> Unit,
    onNext: () -> Unit,
) {
    Text(
        text = stringResource(R.string.wizard_step2_heading),
        style = MaterialTheme.typography.headlineLarge,
        color = NovaInkPrimary,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.wizard_step2_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = NovaInkSecondary,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(24.dp))

    state.selectedAudio?.let { audio ->
        Surface(
            shape = RoundedCornerShape(50),
            color = NovaCanvasBlush.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, NovaRedPrimary.copy(alpha = 0.30f)),
            modifier = Modifier.shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(50),
                ambientColor = NovaRedPrimary.copy(alpha = 0.16f),
                spotColor = NovaRedPrimary.copy(alpha = 0.18f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = NovaRedPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.wizard_step2_file_chip, audio.displayName),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = NovaRedDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    val isError = state.error == WizardError.NAME_REQUIRED
    OutlinedTextField(
        value = state.songTitle,
        onValueChange = onSongTitleChanged,
        label = { Text(stringResource(R.string.wizard_step2_label)) },
        placeholder = { Text(stringResource(R.string.wizard_step2_placeholder)) },
        isError = isError,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NovaRedPrimary,
            unfocusedBorderColor = NovaRedPrimary.copy(alpha = 0.28f),
            focusedContainerColor = NovaWhite.copy(alpha = 0.94f),
            unfocusedContainerColor = NovaWhite.copy(alpha = 0.86f),
            focusedLabelColor = NovaRedPrimary,
            cursorColor = NovaRedPrimary,
            errorBorderColor = NovaRedDeep,
            errorLabelColor = NovaRedDeep,
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        trailingIcon = {
            if (state.songTitle.isNotEmpty()) {
                IconButton(
                    onClick = { onSongTitleChanged("") },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear song name",
                        tint = NovaInkTertiary,
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_song_name_input"),
    )

    if (isError) {
        Spacer(modifier = Modifier.height(10.dp))
        ValidationBanner(text = stringResource(R.string.wizard_step2_required_error))
    }
}

@Composable
private fun StepCoverArt(
    state: AddMusicWizardState,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
) {
    Text(
        text = stringResource(R.string.wizard_step3_heading),
        style = MaterialTheme.typography.headlineLarge,
        color = NovaInkPrimary,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.wizard_step3_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = NovaInkSecondary,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(24.dp))

    // Live spinning disc preview showing how the cover art (or default Nova logo) looks
    SpinningDisc(
        coverImageModel = state.coverImageUri,
        isPlaying = true,
        progressFraction = 0.62f,
        discSize = 216.dp,
        showAmbientPulse = true,
    )

    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = state.songTitle.ifBlank { stringResource(R.string.wizard_step3_preview_label) },
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = NovaInkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.wizard_step3_default_hint),
        style = MaterialTheme.typography.bodySmall,
        color = NovaInkTertiary,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(24.dp))

    DynamicRedPrimaryButton(
        text = if (state.coverImageUri == null) {
            stringResource(R.string.wizard_step3_pick_button)
        } else {
            stringResource(R.string.wizard_step3_change_button)
        },
        leadingIcon = Icons.Rounded.Image,
        onClick = onPickImage,
        modifier = Modifier.fillMaxWidth(),
        tag = "wizard_pick_image_button",
    )

    if (state.coverImageUri != null) {
        Spacer(modifier = Modifier.height(8.dp))
        DynamicRedTextButton(
            text = stringResource(R.string.wizard_step3_remove_button),
            onClick = onRemoveImage,
            tag = "wizard_remove_image_button",
        )
    }
}

@Composable
private fun ValidationBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NovaRedSoftContainer)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = NovaRedDeep,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = NovaRedDeep,
        )
    }
}
