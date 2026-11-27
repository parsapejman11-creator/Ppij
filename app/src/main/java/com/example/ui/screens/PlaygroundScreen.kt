package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.keyboard.autocorrect.WordSuggestion
import com.example.keyboard.model.KeyAction
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.keyboard.ui.ParnianKeyboardView
import com.example.ui.ImeSetupStatus
import com.example.ui.KeyboardStudioUiState
import com.example.ui.theme.SuccessGreen

@Composable
fun PlaygroundScreen(
    uiState: KeyboardStudioUiState,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onKeyAction: (KeyAction) -> Unit,
    onSuggestionClick: (WordSuggestion) -> Unit,
    onUndoAutoCorrect: () -> Unit,
    onClearText: () -> Unit,
    onRunDemo: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.playground_copied)
    val playground = uiState.playground
    val activeTheme = ParnianKeyboardThemes.byId(uiState.settings.themeId)

    val cursorTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Upper Interactive Workspace (scrolls safely on compact heights)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // System IME Activation Banner
            ImeSetupBanner(
                status = uiState.imeStatus,
                onEnableClick = onOpenImeSettings,
                onSelectClick = onShowImePicker
            )

            // Live Typing Canvas Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playground_editor_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header status row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (uiState.settings.autoCorrectEnabled) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (uiState.settings.autoCorrectEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (uiState.settings.autoCorrectEnabled) {
                                            stringResource(R.string.autocorrect_badge)
                                        } else {
                                            "تصحیح خاموش"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (uiState.settings.autoCorrectEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            if (playground.correctionsCount > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${playground.correctionsCount} تصحیح",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val text = playground.fullText
                                    if (text.isNotBlank()) {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Parnian", text))
                                        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("playground_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.playground_copy),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = onClearText,
                                modifier = Modifier.testTag("playground_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.playground_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Live Editable Text Display
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (playground.fullText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.playground_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        } else {
                            val primaryColor = MaterialTheme.colorScheme.primary
                            val annotated = buildAnnotatedString {
                                append(playground.committedText)
                                if (playground.composingWord.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = primaryColor,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = TextDecoration.Underline
                                        )
                                    ) {
                                        append(playground.composingWord)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = annotated,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 3.dp, start = 2.dp)
                                        .width(2.dp)
                                        .height(20.dp)
                                        .alpha(cursorAlpha)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }

                    // Real-time Auto-Correct Toast Pill
                    AnimatedVisibility(
                        visible = playground.lastAutoCorrect != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        playground.lastAutoCorrect?.let { record ->
                            Surface(
                                color = SuccessGreen.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "تصحیح خودکار: «${record.original}» ← «${record.corrected}»",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = onUndoAutoCorrect,
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("playground_undo_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                                contentDescription = stringResource(R.string.cd_undo_autocorrect),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "بازگردانی",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // One-Tap Live Auto-Correct Demo Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemoActionChip(
                            label = stringResource(R.string.demo_typo_fa),
                            onClick = { onRunDemo("typo_fa") },
                            tag = "demo_typo_fa_chip"
                        )
                        DemoActionChip(
                            label = stringResource(R.string.demo_zwnj_fa),
                            onClick = { onRunDemo("zwnj_fa") },
                            tag = "demo_zwnj_fa_chip"
                        )
                        DemoActionChip(
                            label = stringResource(R.string.demo_typo_en),
                            onClick = { onRunDemo("typo_en") },
                            tag = "demo_typo_en_chip"
                        )
                    }
                }
            }

            // Quick Horizontal Theme Switcher Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تم فعال: ${activeTheme.nameFa}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "۸ تم آماده",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ParnianKeyboardThemes.all.forEach { themeItem ->
                        val isSelected = themeItem.id == uiState.settings.themeId
                        Surface(
                            onClick = { onSelectTheme(themeItem.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("quick_theme_${themeItem.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(themeItem.boardBackgroundStart, themeItem.actionKeySurface)
                                            )
                                        )
                                        .border(1.dp, themeItem.keyBorder, CircleShape)
                                )
                                Text(
                                    text = themeItem.nameFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Docked Live Interactive Keyboard
        Surface(
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ParnianKeyboardView(
                settings = uiState.settings,
                suggestions = playground.suggestions,
                lastAutoCorrect = playground.lastAutoCorrect,
                onKeyAction = onKeyAction,
                onSuggestionClick = onSuggestionClick,
                onUndoAutoCorrect = onUndoAutoCorrect,
                onCycleTheme = onCycleTheme
            )
        }
    }
}

@Composable
private fun ImeSetupBanner(
    status: ImeSetupStatus,
    onEnableClick: () -> Unit,
    onSelectClick: () -> Unit
) {
    val containerColor = when (status) {
        ImeSetupStatus.ACTIVE -> SuccessGreen.copy(alpha = 0.14f)
        ImeSetupStatus.ENABLED_NOT_SELECTED -> MaterialTheme.colorScheme.secondaryContainer
        ImeSetupStatus.DISABLED -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when (status) {
        ImeSetupStatus.ACTIVE -> MaterialTheme.colorScheme.onSurface
        ImeSetupStatus.ENABLED_NOT_SELECTED -> MaterialTheme.colorScheme.onSecondaryContainer
        ImeSetupStatus.DISABLED -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val titleRes = when (status) {
        ImeSetupStatus.DISABLED -> R.string.setup_banner_title_disabled
        ImeSetupStatus.ENABLED_NOT_SELECTED -> R.string.setup_banner_title_select
        ImeSetupStatus.ACTIVE -> R.string.setup_banner_title_ready
    }
    val descRes = when (status) {
        ImeSetupStatus.DISABLED -> R.string.setup_banner_desc_disabled
        ImeSetupStatus.ENABLED_NOT_SELECTED -> R.string.setup_banner_desc_select
        ImeSetupStatus.ACTIVE -> R.string.setup_banner_desc_ready
    }
    val btnRes = when (status) {
        ImeSetupStatus.DISABLED -> R.string.action_enable_keyboard
        ImeSetupStatus.ENABLED_NOT_SELECTED -> R.string.action_select_keyboard
        ImeSetupStatus.ACTIVE -> R.string.action_change_keyboard
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            when (status) {
                ImeSetupStatus.ACTIVE -> SuccessGreen.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ime_setup_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (status) {
                        ImeSetupStatus.ACTIVE -> Icons.Filled.CheckCircle
                        ImeSetupStatus.ENABLED_NOT_SELECTED -> Icons.Filled.Keyboard
                        ImeSetupStatus.DISABLED -> Icons.Filled.SettingsInputComponent
                    },
                    contentDescription = null,
                    tint = if (status == ImeSetupStatus.ACTIVE) SuccessGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = stringResource(descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    if (status == ImeSetupStatus.DISABLED) onEnableClick() else onSelectClick()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("ime_setup_action_button")
            ) {
                Text(
                    text = stringResource(btnRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DemoActionChip(
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp
            )
        }
    }
}
