package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DynamicRedPrimaryButton
import com.example.ui.components.DynamicRedTextButton
import com.example.ui.theme.NovaInkPrimary
import com.example.ui.theme.NovaInkSecondary
import com.example.ui.theme.NovaInkTertiary
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaRedSoftContainer
import com.example.ui.theme.NovaWhite

/**
 * Ultra-minimal 3-line navigation drawer containing strictly the Nova Music header
 * and the single "+ New Music" action button.
 */
@Composable
fun NovaDrawerContent(
    trackCount: Int,
    onNewMusic: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = NovaWhite,
        drawerContentColor = NovaInkPrimary,
        modifier = Modifier.width(296.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.nova_music_logo),
                        contentDescription = stringResource(R.string.cd_nova_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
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
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_menu),
                        tint = NovaInkSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Single clean action inside the 3-line menu: + New Music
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
