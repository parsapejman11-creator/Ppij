package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.KeyboardStudioUiState
import com.example.ui.KeyboardStudioViewModel
import com.example.ui.screens.DictionaryScreen
import com.example.ui.screens.PlaygroundScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.ParnianKeyboardAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParnianKeyboardAppTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ParnianKeyboardStudioApp()
                }
            }
        }
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val studioNavItems = listOf(
    NavItemSpec(AppDestination.PLAYGROUND, R.string.nav_playground, Icons.Filled.Keyboard, Icons.Outlined.Keyboard, "nav_playground"),
    NavItemSpec(AppDestination.THEMES, R.string.nav_themes, Icons.Filled.Palette, Icons.Outlined.Palette, "nav_themes"),
    NavItemSpec(AppDestination.DICTIONARY, R.string.nav_dictionary, Icons.Filled.Book, Icons.Outlined.Book, "nav_dictionary"),
    NavItemSpec(AppDestination.SETTINGS, R.string.nav_settings, Icons.Filled.Tune, Icons.Outlined.Tune, "nav_settings")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParnianKeyboardStudioApp(
    viewModel: KeyboardStudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshImeStatus()
    }

    BackHandler(enabled = uiState.selectedTab != AppDestination.PLAYGROUND) {
        viewModel.selectTab(AppDestination.PLAYGROUND)
    }

    fun openImeSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun showImePicker() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        studioNavItems.forEach { item ->
                            val selected = uiState.selectedTab == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        studioNavItems.forEach { item ->
                            val selected = uiState.selectedTab == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    StudioDestinationContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenImeSettings = ::openImeSettings,
                        onShowImePicker = ::showImePicker
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioDestinationContent(
    uiState: KeyboardStudioUiState,
    viewModel: KeyboardStudioViewModel,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit
) {
    when (uiState.selectedTab) {
        AppDestination.PLAYGROUND -> PlaygroundScreen(
            uiState = uiState,
            onOpenImeSettings = onOpenImeSettings,
            onShowImePicker = onShowImePicker,
            onKeyAction = viewModel::handlePlaygroundKeyAction,
            onSuggestionClick = viewModel::handlePlaygroundSuggestionClick,
            onUndoAutoCorrect = viewModel::undoPlaygroundAutoCorrect,
            onClearText = viewModel::clearPlayground,
            onRunDemo = viewModel::runAutoCorrectDemo,
            onSelectTheme = viewModel::selectTheme,
            onCycleTheme = viewModel::cycleTheme
        )
        AppDestination.THEMES -> ThemesScreen(
            selectedThemeId = uiState.settings.themeId,
            onSelectTheme = viewModel::selectTheme,
            onTryInPlayground = { viewModel.selectTab(AppDestination.PLAYGROUND) }
        )
        AppDestination.DICTIONARY -> DictionaryScreen(
            entries = uiState.personalDictionary,
            onAddEntry = viewModel::addPersonalWord,
            onRemoveEntry = viewModel::removePersonalWord
        )
        AppDestination.SETTINGS -> SettingsScreen(
            settings = uiState.settings,
            onAutoCorrectChange = viewModel::setAutoCorrect,
            onAutoZwnjChange = viewModel::setAutoZwnj,
            onShowSuggestionsChange = viewModel::setShowSuggestions,
            onShowNumberRowChange = viewModel::setShowNumberRow,
            onKeyPopupChange = viewModel::setKeyPopup,
            onHapticChange = viewModel::setHaptic,
            onKeyHeightChange = viewModel::setKeyHeightScale,
            onKeyRoundnessChange = viewModel::setKeyRoundnessDp
        )
    }
}
