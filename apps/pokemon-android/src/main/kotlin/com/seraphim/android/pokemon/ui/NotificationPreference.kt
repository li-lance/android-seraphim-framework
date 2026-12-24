package com.seraphim.android.pokemon.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonDialog
import com.seraphim.android.pokemon.DailySetting
import com.seraphim.android.pokemon.R
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.daily_blocked
import com.seraphim.shared.i18n.daily_blocked_later
import com.seraphim.shared.i18n.daily_blocked_message
import com.seraphim.shared.i18n.daily_blocked_settings
import com.seraphim.shared.i18n.daily_blocked_title
import com.seraphim.shared.i18n.daily_description
import com.seraphim.shared.i18n.daily_group
import com.seraphim.shared.i18n.daily_label
import com.seraphim.shared.i18n.daily_off
import com.seraphim.shared.i18n.daily_permission
import com.seraphim.shared.i18n.daily_permission_continue
import com.seraphim.shared.i18n.daily_permission_skip
import com.seraphim.shared.i18n.daily_permission_title

@Composable
internal fun NotificationPreference(setting: DailySetting, onToggleDaily: () -> Unit) {
    val colors = MaterialTheme.pokemonColors
    val needsAccess = setting == DailySetting.NeedsPermission || setting == DailySetting.Blocked
    val enabled = setting == DailySetting.On
    var showDialog by rememberSaveable(setting) { mutableStateOf(false) }
    val action =
        if (needsAccess) {
            Modifier.clickable(role = Role.Button) { showDialog = true }
        } else {
            Modifier.toggleable(enabled, role = Role.Switch) { onToggleDaily() }
        }

    Column(verticalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap)) {
        Text(
            stringResource(MR.strings.daily_group.resourceId),
            color = colors.textPrimary,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 86.dp)
                .testTag("daily-reminder")
                .clip(RoundedCornerShape(PokemonDimensions.cardRadius))
                .background(colors.control)
                .then(action)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap),
        ) {
            Icon(
                painterResource(R.drawable.pdx_notifications),
                contentDescription = null,
                modifier =
                    Modifier.size(44.dp)
                        .background(colors.selectedBackground, CircleShape)
                        .padding(10.dp),
                tint = colors.selected,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(MR.strings.daily_label.resourceId),
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(MR.strings.daily_description.resourceId),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }
            if (needsAccess) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(
                            if (setting == DailySetting.Blocked) {
                                MR.strings.daily_blocked.resourceId
                            } else {
                                MR.strings.daily_off.resourceId
                            },
                        ),
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        painterResource(R.drawable.pdx_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colors.textSecondary,
                    )
                }
            } else {
                Switch(checked = enabled, onCheckedChange = null)
            }
        }
    }
    if (showDialog && needsAccess) {
        NotificationPermissionDialog(
            blocked = setting == DailySetting.Blocked,
            onConfirm = {
                showDialog = false
                onToggleDaily()
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun NotificationPermissionDialog(
    blocked: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = MR.strings
    PokemonDialog(
        title =
            stringResource(
                if (blocked) {
                    strings.daily_blocked_title.resourceId
                } else {
                    strings.daily_permission_title.resourceId
                },
            ),
        message =
            stringResource(
                if (blocked) {
                    strings.daily_blocked_message.resourceId
                } else {
                    strings.daily_permission.resourceId
                },
            ),
        confirmText =
            stringResource(
                if (blocked) {
                    strings.daily_blocked_settings.resourceId
                } else {
                    strings.daily_permission_continue.resourceId
                },
            ),
        dismissText =
            stringResource(
                if (blocked) {
                    strings.daily_blocked_later.resourceId
                } else {
                    strings.daily_permission_skip.resourceId
                },
            ),
        onConfirm = onConfirm,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("daily-permission"),
        icon = {
            Icon(
                painterResource(R.drawable.pdx_notifications),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        },
    )
}

@Preview(locale = "zh", widthDp = 412, heightDp = 164)
@Preview(locale = "zh", widthDp = 412, heightDp = 164, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationPreferencePreview() {
    PokemonTheme {
        Surface {
            Column(Modifier.padding(PokemonDimensions.pageMargin)) {
                NotificationPreference(DailySetting.NeedsPermission, {})
            }
        }
    }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 884)
@Preview(locale = "zh", widthDp = 412, heightDp = 884, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationRequestPreview() {
    PokemonTheme { NotificationPermissionDialog(blocked = false, onConfirm = {}, onDismiss = {}) }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 884)
@Preview(locale = "zh", widthDp = 412, heightDp = 884, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationBlockedPreview() {
    PokemonTheme { NotificationPermissionDialog(blocked = true, onConfirm = {}, onDismiss = {}) }
}
