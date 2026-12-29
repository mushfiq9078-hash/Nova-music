package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AddMusicWizardState
import com.example.ui.WizardError
import com.example.ui.WizardStep
import com.example.ui.components.DynamicRedOutlinedButton
import com.example.ui.components.DynamicRedPrimaryButton
import com.example.ui.components.DynamicRedTextButton
import com.example.ui.components.SpinningDisc
import com.example.ui.theme.NovaCanvasBlush
import com.example.ui.theme.NovaCanvasWarm
import com.example.ui.theme.NovaInkPrimary
import com.example.ui.theme.NovaInkSecondary
import com.example.ui.theme.NovaInkTertiary
import com.example.ui.theme.NovaRedDeep
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaRedSoftContainer
import com.example.ui.theme.NovaSurfaceOutline
import com.example.ui.theme.NovaWhite
import com.example.util.formatDuration
import com.example.util.formatFileSize

@Composable
fun AddMusicWizardScreen(
    state: AddMusicWizardState,
    onAudioPicked: (android.net.Uri) -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NovaWhite)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        // Wizard Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onClose,
                enabled = !state.isSaving,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("wizard_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_wizard),
                    tint = NovaRedPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.wizard_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaInkPrimary,
                )
                Text(
                    text = stringResource(R.string.wizard_step_indicator, state.step.index),
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaRedPrimary,
                )
            }

            // Balance spacer matching close button width
            Spacer(modifier = Modifier.size(48.dp))
        }

        // Dynamic red step progress indicator
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = NovaRedPrimary,
            trackColor = NovaRedSoftContainer,
        )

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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (step) {
                        WizardStep.SELECT_AUDIO -> StepSelectAudio(
                            state = state,
                            onPickAudio = {
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            },
                        )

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
            color = NovaWhite,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = NovaSurfaceOutline, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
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

@Composable
private fun StepSelectAudio(
    state: AddMusicWizardState,
    onPickAudio: () -> Unit,
) {
    Text(
        text = stringResource(R.string.wizard_step1_heading),
        style = MaterialTheme.typography.headlineLarge,
        color = NovaInkPrimary,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.wizard_step1_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = NovaInkSecondary,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(28.dp))

    val audio = state.selectedAudio
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (audio != null) NovaCanvasBlush else NovaCanvasWarm)
            .border(
                width = if (audio != null) 2.dp else 1.5.dp,
                color = if (audio != null) NovaRedPrimary else NovaSurfaceOutline,
                shape = RoundedCornerShape(24.dp),
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (state.isInspectingAudio) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = NovaRedPrimary, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Reading audio info…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaRedPrimary,
                )
            }
        } else if (audio == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(NovaRedSoftContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = NovaRedPrimary,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.wizard_step1_empty_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaInkPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.wizard_step1_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaInkTertiary,
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(NovaRedPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = NovaWhite,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = NovaRedPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = audio.extension,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NovaRedPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = audio.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaInkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (audio.durationMs > 0L) {
                        MetaPill(text = formatDuration(audio.durationMs))
                    }
                    if (audio.sizeBytes > 0L) {
                        MetaPill(text = formatFileSize(audio.sizeBytes))
                    }
                }
            }
        }
    }

    if (state.error == WizardError.AUDIO_REQUIRED) {
        Spacer(modifier = Modifier.height(14.dp))
        ValidationBanner(text = stringResource(R.string.wizard_step1_required_error))
    }

    Spacer(modifier = Modifier.height(28.dp))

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
            color = NovaRedSoftContainer,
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
                    style = MaterialTheme.typography.bodySmall,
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
            unfocusedBorderColor = NovaSurfaceOutline,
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
private fun MetaPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NovaWhite)
            .border(1.dp, NovaRedSoftContainer, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = NovaRedPrimary,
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
