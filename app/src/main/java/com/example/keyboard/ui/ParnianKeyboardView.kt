package com.example.keyboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.R
import com.example.keyboard.autocorrect.AutoCorrectRecord
import com.example.keyboard.autocorrect.WordSuggestion
import com.example.keyboard.model.KeyAction
import com.example.keyboard.model.KeySpec
import com.example.keyboard.model.KeyboardLanguage
import com.example.keyboard.model.KeyboardLayoutData
import com.example.keyboard.model.KeyboardMode
import com.example.keyboard.model.KeyboardSettings
import com.example.keyboard.model.KeyboardThemeSpec
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.keyboard.model.ShiftState
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun ParnianKeyboardView(
    settings: KeyboardSettings,
    suggestions: List<WordSuggestion>,
    lastAutoCorrect: AutoCorrectRecord?,
    onKeyAction: (KeyAction) -> Unit,
    onSuggestionClick: (WordSuggestion) -> Unit,
    onUndoAutoCorrect: () -> Unit,
    onCycleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val theme = remember(settings.themeId) { ParnianKeyboardThemes.byId(settings.themeId) }
    var mode by remember { mutableStateOf(KeyboardMode.LETTERS) }
    var shiftState by remember { mutableStateOf(ShiftState.OFF) }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }
    var selectedEmojiCategoryIndex by remember { mutableStateOf(0) }

    val haptic = LocalHapticFeedback.current
    val keyHeight = (44f * settings.keyHeightScale).dp
    val cornerRadius = settings.keyRoundnessDp.dp

    fun triggerHaptic() {
        if (settings.hapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun dispatchAction(action: KeyAction) {
        triggerHaptic()
        when (action) {
            is KeyAction.Shift -> {
                val now = System.currentTimeMillis()
                shiftState = when {
                    shiftState == ShiftState.CAPS_LOCK -> ShiftState.OFF
                    shiftState == ShiftState.ONCE && (now - lastShiftTapMs) < 400L -> ShiftState.CAPS_LOCK
                    shiftState == ShiftState.ONCE -> ShiftState.OFF
                    else -> ShiftState.ONCE
                }
                lastShiftTapMs = now
            }
            is KeyAction.ToggleSymbols -> mode = KeyboardMode.SYMBOLS
            is KeyAction.ToggleExtendedSymbols -> mode = KeyboardMode.SYMBOLS_EXTENDED
            is KeyAction.ToggleLetters -> mode = KeyboardMode.LETTERS
            is KeyAction.ToggleEmoji -> {
                mode = if (mode == KeyboardMode.EMOJI) KeyboardMode.LETTERS else KeyboardMode.EMOJI
            }
            is KeyAction.SwitchLanguage -> {
                shiftState = ShiftState.OFF
                mode = KeyboardMode.LETTERS
                onKeyAction(action)
            }
            is KeyAction.Character -> {
                onKeyAction(action)
                if (shiftState == ShiftState.ONCE) {
                    shiftState = ShiftState.OFF
                }
            }
            else -> onKeyAction(action)
        }
    }

    // Standard keyboard geometry must remain Left-to-Right even when the surrounding Persian UI is RTL.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(theme.boardBackgroundStart, theme.boardBackgroundEnd)
                    )
                )
                .testTag("parnian_keyboard_root")
        ) {
            // Optional generated theme artwork backdrop
            theme.backgroundImageRes?.let { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = theme.backgroundImageAlpha,
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                // Top Suggestion & Auto-Correct Bar
                if (settings.showSuggestions) {
                    SuggestionStripBar(
                        theme = theme,
                        suggestions = suggestions,
                        lastAutoCorrect = lastAutoCorrect,
                        autoCorrectEnabled = settings.autoCorrectEnabled,
                        onSuggestionClick = {
                            triggerHaptic()
                            onSuggestionClick(it)
                        },
                        onUndoAutoCorrect = {
                            triggerHaptic()
                            onUndoAutoCorrect()
                        },
                        onCycleTheme = onCycleTheme?.let { callback ->
                            {
                                triggerHaptic()
                                callback()
                            }
                        }
                    )
                }

                if (mode == KeyboardMode.EMOJI) {
                    EmojiPickerPanel(
                        theme = theme,
                        selectedCategoryIndex = selectedEmojiCategoryIndex,
                        onSelectCategory = { selectedEmojiCategoryIndex = it },
                        onEmojiClick = { emoji ->
                            triggerHaptic()
                            onKeyAction(KeyAction.Character(emoji))
                        },
                        onBackspace = {
                            triggerHaptic()
                            onKeyAction(KeyAction.Backspace)
                        },
                        onBackToLetters = {
                            triggerHaptic()
                            mode = KeyboardMode.LETTERS
                        },
                        height = (keyHeight * 4) + if (settings.showNumberRow) 38.dp else 18.dp
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Optional Permanent Number Row
                        if (settings.showNumberRow && mode == KeyboardMode.LETTERS) {
                            val numbers = if (settings.activeLanguage == KeyboardLanguage.PERSIAN) {
                                KeyboardLayoutData.persianNumbers
                            } else {
                                KeyboardLayoutData.englishNumbers
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                numbers.forEach { digit ->
                                    TactileKeyCap(
                                        spec = KeySpec(label = digit, action = KeyAction.Character(digit)),
                                        theme = theme,
                                        language = settings.activeLanguage,
                                        shiftState = shiftState,
                                        height = 33.dp,
                                        cornerRadius = (cornerRadius.value * 0.85f).dp,
                                        popupEnabled = settings.keyPopupEnabled,
                                        isCompactDigit = true,
                                        onTrigger = { dispatchAction(KeyAction.Character(digit)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        val rows = when (mode) {
                            KeyboardMode.LETTERS -> KeyboardLayoutData.letterRows(settings.activeLanguage, shiftState)
                            KeyboardMode.SYMBOLS -> KeyboardLayoutData.symbolRows(settings.activeLanguage, extended = false)
                            KeyboardMode.SYMBOLS_EXTENDED -> KeyboardLayoutData.symbolRows(settings.activeLanguage, extended = true)
                            KeyboardMode.EMOJI -> emptyList()
                        }

                        rows.forEachIndexed { rowIndex, keys ->
                            val rowHorizontalPadding = if (
                                mode == KeyboardMode.LETTERS &&
                                settings.activeLanguage == KeyboardLanguage.ENGLISH &&
                                rowIndex == 1
                            ) 14.dp else 0.dp

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = rowHorizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                keys.forEach { spec ->
                                    TactileKeyCap(
                                        spec = spec,
                                        theme = theme,
                                        language = settings.activeLanguage,
                                        shiftState = shiftState,
                                        height = keyHeight,
                                        cornerRadius = cornerRadius,
                                        popupEnabled = settings.keyPopupEnabled,
                                        isCompactDigit = false,
                                        onTrigger = { dispatchAction(spec.action) },
                                        modifier = Modifier.weight(spec.weight)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionStripBar(
    theme: KeyboardThemeSpec,
    suggestions: List<WordSuggestion>,
    lastAutoCorrect: AutoCorrectRecord?,
    autoCorrectEnabled: Boolean,
    onSuggestionClick: (WordSuggestion) -> Unit,
    onUndoAutoCorrect: () -> Unit,
    onCycleTheme: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(theme.suggestionBarSurface)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (onCycleTheme != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(theme.suggestionChipSurface)
                    .border(0.75.dp, theme.keyBorder, CircleShape)
                    .clickable(onClick = onCycleTheme)
                    .testTag("keyboard_quick_theme_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = stringResource(R.string.nav_themes),
                    tint = theme.spacebarAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = lastAutoCorrect != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (lastAutoCorrect != null) {
                Surface(
                    onClick = onUndoAutoCorrect,
                    color = theme.modifierKeySurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, theme.spacebarAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("keyboard_undo_autocorrect_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.cd_undo_autocorrect),
                            tint = theme.spacebarAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = lastAutoCorrect.original,
                            color = theme.suggestionChipText,
                            fontFamily = VazirmatnFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            suggestions.forEachIndexed { idx, suggestion ->
                val isPrimaryAuto = suggestion.isAutoCorrect && autoCorrectEnabled
                val bgColor = if (isPrimaryAuto) theme.autoCorrectChipSurface else theme.suggestionChipSurface
                val txtColor = if (isPrimaryAuto) theme.autoCorrectChipText else theme.suggestionChipText

                Surface(
                    onClick = { onSuggestionClick(suggestion) },
                    color = bgColor,
                    shape = RoundedCornerShape(12.dp),
                    border = if (!isPrimaryAuto) BorderStroke(0.75.dp, theme.keyBorder.copy(alpha = 0.6f)) else null,
                    modifier = Modifier.testTag("suggestion_chip_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isPrimaryAuto) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = txtColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = suggestion.text,
                            color = txtColor,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = if (isPrimaryAuto) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileKeyCap(
    spec: KeySpec,
    theme: KeyboardThemeSpec,
    language: KeyboardLanguage,
    shiftState: ShiftState,
    height: Dp,
    cornerRadius: Dp,
    popupEnabled: Boolean,
    isCompactDigit: Boolean,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "key_scale"
    )
    val coroutineScope = rememberCoroutineScope()

    val isShiftHighlighted = spec.action is KeyAction.Shift && shiftState != ShiftState.OFF

    val containerColor = when {
        isPressed -> theme.keyPressedSurface
        spec.isAction || isShiftHighlighted -> theme.actionKeySurface
        spec.isModifier -> theme.modifierKeySurface
        else -> theme.keySurface
    }

    val contentColor = when {
        spec.isAction || isShiftHighlighted -> theme.actionKeyText
        spec.isModifier -> theme.modifierKeyText
        else -> theme.keyText
    }

    val shape = RoundedCornerShape(cornerRadius)
    val keyTag = when (val a = spec.action) {
        is KeyAction.Character -> "key_char_${a.primary}"
        is KeyAction.Backspace -> "key_backspace"
        is KeyAction.Enter -> "key_enter"
        is KeyAction.Space -> "key_space"
        is KeyAction.Shift -> "key_shift"
        is KeyAction.Zwnj -> "key_zwnj"
        is KeyAction.SwitchLanguage -> "key_language"
        is KeyAction.ToggleEmoji -> "key_emoji"
        is KeyAction.ToggleSymbols -> "key_symbols"
        is KeyAction.ToggleExtendedSymbols -> "key_ext_symbols"
        is KeyAction.ToggleLetters -> "key_letters"
    }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .testTag(keyTag)
            .pointerInput(spec.action) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        var repeatJob = if (spec.action is KeyAction.Backspace) {
                            coroutineScope.launch {
                                delay(420L)
                                while (isActive) {
                                    onTrigger()
                                    delay(65L)
                                }
                            }
                        } else null

                        val released = tryAwaitRelease()
                        repeatJob?.cancel()
                        isPressed = false
                        if (released) {
                            onTrigger()
                        }
                    }
                )
            }
    ) {
        // Mechanical 3D bottom lip when theme enables it
        if (theme.hasMechanicalLip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = 2.dp)
                    .clip(shape)
                    .background(theme.keyShadowColor)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(elevation = if (isPressed) 0.dp else 1.dp, shape = shape, clip = false)
                .clip(shape)
                .background(containerColor)
                .border(width = 0.75.dp, color = theme.keyBorder, shape = shape),
            contentAlignment = Alignment.Center
        ) {
            when (spec.action) {
                is KeyAction.Backspace -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                is KeyAction.Enter -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = stringResource(R.string.cd_enter),
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                is KeyAction.Shift -> {
                    if (language == KeyboardLanguage.PERSIAN && shiftState != ShiftState.OFF) {
                        Text(
                            text = "آ",
                            color = contentColor,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    } else {
                        Icon(
                            imageVector = if (shiftState == ShiftState.CAPS_LOCK) {
                                Icons.Filled.KeyboardCapslock
                            } else {
                                Icons.Outlined.KeyboardArrowUp
                            },
                            contentDescription = stringResource(R.string.cd_shift),
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                is KeyAction.SwitchLanguage -> {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = stringResource(R.string.cd_language),
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                is KeyAction.ToggleEmoji -> {
                    Icon(
                        imageVector = Icons.Filled.Mood,
                        contentDescription = stringResource(R.string.cd_emoji),
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                is KeyAction.Zwnj -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "نیم",
                            color = contentColor,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(theme.spacebarAccent)
                        )
                    }
                }
                is KeyAction.Space -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = spec.label,
                            color = contentColor.copy(alpha = 0.85f),
                            fontFamily = if (language == KeyboardLanguage.ENGLISH && theme.useSpaceGroteskForLatin) {
                                SpaceGroteskFontFamily
                            } else {
                                VazirmatnFontFamily
                            },
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(theme.spacebarAccent.copy(alpha = 0.75f))
                        )
                    }
                }
                else -> {
                    val fontFamily = if (language == KeyboardLanguage.ENGLISH && theme.useSpaceGroteskForLatin) {
                        SpaceGroteskFontFamily
                    } else {
                        VazirmatnFontFamily
                    }
                    Text(
                        text = spec.label,
                        color = contentColor,
                        fontFamily = fontFamily,
                        fontWeight = if (spec.isModifier) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = when {
                            isCompactDigit -> 14.sp
                            spec.isModifier -> 12.sp
                            language == KeyboardLanguage.PERSIAN -> 17.sp
                            else -> 18.sp
                        },
                        maxLines = 1
                    )
                }
            }
        }

        // Key-press floating preview popup bubble
        if (isPressed && popupEnabled && spec.action is KeyAction.Character) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -135),
                properties = PopupProperties(focusable = false)
            ) {
                Surface(
                    color = theme.popupSurface,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, theme.keyBorder)
                ) {
                    Box(
                        modifier = Modifier.size(width = 46.dp, height = 52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spec.label,
                            color = theme.popupText,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiPickerPanel(
    theme: KeyboardThemeSpec,
    selectedCategoryIndex: Int,
    onSelectCategory: (Int) -> Unit,
    onEmojiClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToLetters: () -> Unit,
    height: Dp
) {
    val categories = KeyboardLayoutData.emojiCategories
    val currentCategory = categories.getOrElse(selectedCategoryIndex) { categories.first() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        // Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackToLetters,
                color = theme.modifierKeySurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("emoji_back_to_letters")
            ) {
                Text(
                    text = "اب‌ج",
                    color = theme.modifierKeyText,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            categories.forEachIndexed { index, cat ->
                val selected = index == selectedCategoryIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) theme.actionKeySurface.copy(alpha = 0.25f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) theme.actionKeySurface else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectCategory(index) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = cat.icon, fontSize = 18.sp)
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.modifierKeySurface)
                    .clickable(onClick = onBackspace),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = theme.modifierKeyText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(currentCategory.emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEmojiClick(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 22.sp)
                }
            }
        }
    }
}
