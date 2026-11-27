package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.keyboard.model.KeyboardThemeSpec
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun ThemesScreen(
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    onTryInPlayground: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTheme = ParnianKeyboardThemes.byId(selectedThemeId)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.themes_header),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.themes_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Featured Active Theme Spotlight Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            ActiveThemeSpotlightCard(
                theme = activeTheme,
                onTryInPlayground = onTryInPlayground
            )
        }

        items(ParnianKeyboardThemes.all, key = { it.id }) { themeSpec ->
            ThemeGalleryCard(
                theme = themeSpec,
                isSelected = themeSpec.id == selectedThemeId,
                onClick = { onSelectTheme(themeSpec.id) }
            )
        }
    }
}

@Composable
private fun ActiveThemeSpotlightCard(
    theme: KeyboardThemeSpec,
    onTryInPlayground: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_theme_spotlight")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(theme.boardBackgroundStart, theme.boardBackgroundEnd)
                    )
                )
        ) {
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = theme.autoCorrectChipSurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "تم انتخاب‌شده",
                                color = theme.autoCorrectChipText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = theme.nameFa,
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.keyText
                        )
                        Text(
                            text = theme.subtitleFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.keyText.copy(alpha = 0.8f)
                        )
                    }

                    Button(
                        onClick = onTryInPlayground,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("spotlight_try_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = "تست تایپ")
                    }
                }

                MiniKeyboardMockup(theme = theme, compact = false)
            }
        }
    }
}

@Composable
private fun ThemeGalleryCard(
    theme: KeyboardThemeSpec,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_card_${theme.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Visual Keyboard Preview Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(theme.boardBackgroundStart, theme.boardBackgroundEnd)
                        )
                    )
            ) {
                theme.backgroundImageRes?.let { resId ->
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = theme.backgroundImageAlpha,
                        modifier = Modifier.matchParentSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    MiniKeyboardMockup(theme = theme, compact = true)
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.theme_active),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Label Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = theme.nameFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (theme.isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = theme.subtitleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiniKeyboardMockup(
    theme: KeyboardThemeSpec,
    compact: Boolean
) {
    val row1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع")
    val row2 = listOf("ش", "س", "ی", "ب", "ل", "ا", "ت")
    val keyH = if (compact) 18.dp else 24.dp
    val fontSize = if (compact) 9.sp else 11.sp
    val corner = RoundedCornerShape(if (compact) 4.dp else 6.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
        ) {
            listOf(row1, row2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)
                ) {
                    row.forEach { ch ->
                        Box(modifier = Modifier.weight(1f).height(keyH)) {
                            if (theme.hasMechanicalLip) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .offset(y = 1.5.dp)
                                        .clip(corner)
                                        .background(theme.keyShadowColor)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(corner)
                                    .background(theme.keySurface)
                                    .border(0.6.dp, theme.keyBorder, corner),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch,
                                    color = theme.keyText,
                                    fontFamily = VazirmatnFontFamily,
                                    fontSize = fontSize,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Space & Action Row Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(keyH)
                        .clip(corner)
                        .background(theme.modifierKeySurface)
                        .border(0.6.dp, theme.keyBorder, corner),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "۱۲۳",
                        color = theme.modifierKeyText,
                        fontFamily = VazirmatnFontFamily,
                        fontSize = if (compact) 7.sp else 9.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(3.5f)
                        .height(keyH)
                        .clip(corner)
                        .background(theme.keySurface)
                        .border(0.6.dp, theme.keyBorder, corner),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 2.dp)
                            .clip(CircleShape)
                            .background(theme.spacebarAccent)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(keyH)
                        .clip(corner)
                        .background(theme.actionKeySurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↵",
                        color = theme.actionKeyText,
                        fontSize = if (compact) 9.sp else 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
