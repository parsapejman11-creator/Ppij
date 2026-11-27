package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.keyboard.model.KeyboardSettings
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    onAutoCorrectChange: (Boolean) -> Unit,
    onAutoZwnjChange: (Boolean) -> Unit,
    onShowSuggestionsChange: (Boolean) -> Unit,
    onShowNumberRowChange: (Boolean) -> Unit,
    onKeyPopupChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onKeyHeightChange: (Float) -> Unit,
    onKeyRoundnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTheme = ParnianKeyboardThemes.byId(settings.themeId)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_header),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Smart Auto-Correction Section
        item {
            SettingsGroupCard(title = "هوش مصنوعی تایپ و تصحیح") {
                SettingToggleRow(
                    icon = Icons.Filled.Spellcheck,
                    title = stringResource(R.string.setting_autocorrect),
                    subtitle = stringResource(R.string.setting_autocorrect_desc),
                    checked = settings.autoCorrectEnabled,
                    onCheckedChange = onAutoCorrectChange,
                    testTag = "switch_autocorrect"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = Icons.Filled.SpaceBar,
                    title = stringResource(R.string.setting_auto_zwnj),
                    subtitle = stringResource(R.string.setting_auto_zwnj_desc),
                    checked = settings.autoZwnjEnabled,
                    onCheckedChange = onAutoZwnjChange,
                    testTag = "switch_auto_zwnj"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = stringResource(R.string.setting_suggestions),
                    subtitle = stringResource(R.string.setting_suggestions_desc),
                    checked = settings.showSuggestions,
                    onCheckedChange = onShowSuggestionsChange,
                    testTag = "switch_suggestions"
                )
            }
        }

        // Layout & Tactile Section
        item {
            SettingsGroupCard(title = "چیدمان و حس لمس") {
                SettingToggleRow(
                    icon = Icons.Filled.Pin,
                    title = stringResource(R.string.setting_number_row),
                    subtitle = stringResource(R.string.setting_number_row_desc),
                    checked = settings.showNumberRow,
                    onCheckedChange = onShowNumberRowChange,
                    testTag = "switch_number_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = Icons.Filled.TouchApp,
                    title = stringResource(R.string.setting_key_popup),
                    subtitle = stringResource(R.string.setting_key_popup_desc),
                    checked = settings.keyPopupEnabled,
                    onCheckedChange = onKeyPopupChange,
                    testTag = "switch_key_popup"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = stringResource(R.string.setting_haptic),
                    subtitle = stringResource(R.string.setting_haptic_desc),
                    checked = settings.hapticEnabled,
                    onCheckedChange = onHapticChange,
                    testTag = "switch_haptic"
                )
            }
        }

        // Keycap Geometry Sliders + Live Preview
        item {
            SettingsGroupCard(title = "شخصی‌سازی ابعاد کلیدها") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Keycap Preview
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(activeTheme.boardBackgroundStart, activeTheme.boardBackgroundEnd)
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val previewKeys = listOf("پ", "ر", "ن", "ی", "ا", "ن")
                            val previewHeight = (44f * settings.keyHeightScale).dp
                            val previewShape = RoundedCornerShape(settings.keyRoundnessDp.dp)
                            previewKeys.forEach { ch ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(previewHeight)
                                        .clip(previewShape)
                                        .background(activeTheme.keySurface)
                                        .border(0.8.dp, activeTheme.keyBorder, previewShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch,
                                        color = activeTheme.keyText,
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 17.sp
                                    )
                                }
                            }
                        }
                    }

                    // Key Height Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.setting_key_height),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(settings.keyHeightScale * 100).roundToInt()}٪",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.keyHeightScale,
                            onValueChange = onKeyHeightChange,
                            valueRange = 0.85f..1.25f,
                            modifier = Modifier.testTag("slider_key_height")
                        )
                    }

                    // Key Roundness Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.setting_key_roundness),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${settings.keyRoundnessDp.roundToInt()} dp",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.keyRoundnessDp,
                            onValueChange = onKeyRoundnessChange,
                            valueRange = 4f..18f,
                            modifier = Modifier.testTag("slider_key_roundness")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
