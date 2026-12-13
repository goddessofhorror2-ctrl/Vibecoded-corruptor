package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.LabSection
import com.example.model.TabAccent
import com.example.ui.LabViewModel
import com.example.ui.components.CorruptActionMenuOverlay
import com.example.ui.components.DeviceApkPickerDialog
import com.example.ui.components.FloatingParallelOrb
import com.example.ui.components.ParallelSpaceMenuOverlay
import com.example.ui.components.ParallelTabStrip
import com.example.ui.components.RenameTabDialog
import com.example.ui.components.TabComparisonDialog
import com.example.ui.screens.CorrupterScreen
import com.example.ui.screens.HexInspectorScreen
import com.example.ui.screens.ParallelSpaceScreen
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HexSplitLabTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HexSplitLabTheme {
                HexSplitLabApp()
            }
        }
    }
}

@Composable
fun HexSplitLabApp(viewModel: LabViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val importApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importApkUri(uri)
        }
    }

    val exportApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            viewModel.exportActiveTabApk(uri)
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BackHandler(
        enabled = state.isParallelMenuOpen ||
            state.isCorruptMenuOpen ||
            state.isDeviceApkPickerOpen ||
            state.comparisonResult != null ||
            state.renameDialogTabId != null ||
            state.activeSection != LabSection.CORRUPTER
    ) {
        when {
            state.isDeviceApkPickerOpen -> viewModel.closeDeviceApkPicker()
            state.comparisonResult != null -> viewModel.clearComparison()
            state.renameDialogTabId != null -> viewModel.openRenameDialog(null)
            state.isCorruptMenuOpen -> viewModel.setCorruptMenuOpen(false)
            state.isParallelMenuOpen -> viewModel.setParallelMenuOpen(false)
            state.activeSection != LabSection.CORRUPTER -> viewModel.selectSection(LabSection.CORRUPTER)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = ObsidianSurface,
                contentColor = TextPrimary
            ) {
                LabSection.entries.forEach { section ->
                    val selected = state.activeSection == section
                    val icon = when (section) {
                        LabSection.CORRUPTER -> if (selected) Icons.Filled.Bolt else Icons.Outlined.Bolt
                        LabSection.HEX_INSPECTOR -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
                        LabSection.PARALLEL_SPACE -> if (selected) Icons.Filled.Layers else Icons.Outlined.Layers
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectSection(section) },
                        icon = { Icon(icon, contentDescription = section.label) },
                        label = { Text(section.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberCyan,
                            selectedTextColor = CyberCyan,
                            indicatorColor = GraphiteCard,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        ),
                        modifier = Modifier.testTag("nav_${section.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyberCyan)
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ParallelTabStrip(
                        tabs = state.tabs,
                        activeTabId = state.activeTabId,
                        onSelectTab = { viewModel.switchTab(it, closeMenu = false) },
                        onOpenParallelMenu = { viewModel.setParallelMenuOpen(true) },
                        onNewTab = { viewModel.createNewTab(preloadSelfApk = true) }
                    )

                    if (state.isBusy) {
                        LinearProgressIndicator(
                            color = CyberCyan,
                            trackColor = GraphiteCard,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (state.activeSection) {
                            LabSection.CORRUPTER -> CorrupterScreen(
                                activeTab = state.activeTab,
                                onOpenDeviceApkPicker = { viewModel.openDeviceApkPicker() },
                                onImportApk = {
                                    importApkLauncher.launch(
                                        arrayOf(
                                            "application/vnd.android.package-archive",
                                            "application/zip",
                                            "application/octet-stream",
                                            "*/*"
                                        )
                                    )
                                },
                                onToggleRealTimeStream = { viewModel.toggleRealTimeStream() },
                                onOpenCorruptMenu = { viewModel.setCorruptMenuOpen(true) },
                                onOpenParallelMenu = { viewModel.setParallelMenuOpen(true) },
                                onSelectMode = { viewModel.updateCorruptionConfig(mode = it) },
                                onSelectScope = { viewModel.updateCorruptionConfig(scope = it) },
                                onIntensityChange = { viewModel.updateCorruptionConfig(intensityPercent = it) },
                                onRestoreClean = { viewModel.restoreActiveTabClean() },
                                onExportApk = {
                                    val baseName = state.activeTab?.sourceName?.removeSuffix(".apk") ?: "corrupted"
                                    exportApkLauncher.launch("${baseName}_corrupted.apk")
                                }
                            )

                            LabSection.HEX_INSPECTOR -> HexInspectorScreen(
                                activeTab = state.activeTab,
                                onShiftHexOffset = { viewModel.shiftHexOffset(it) },
                                onJumpToOffset = { viewModel.jumpHexToOffset(it) },
                                onCorruptEntryScope = { scope ->
                                    viewModel.updateCorruptionConfig(scope = scope)
                                    viewModel.setCorruptMenuOpen(true)
                                },
                                onLoadSampleApk = { viewModel.loadSelfApkIntoActiveTab() }
                            )

                            LabSection.PARALLEL_SPACE -> ParallelSpaceScreen(
                                tabs = state.tabs,
                                activeTabId = state.activeTabId,
                                onSelectTab = {
                                    viewModel.switchTab(it)
                                    viewModel.selectSection(LabSection.CORRUPTER)
                                },
                                onCreateTab = { preload -> viewModel.createNewTab(preloadSelfApk = preload) },
                                onCloneTab = { viewModel.cloneActiveOrTab(it) },
                                onTogglePin = { viewModel.togglePinTab(it) },
                                onRenameTab = { viewModel.openRenameDialog(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onCompareWithActive = { targetId ->
                                    viewModel.compareTabs(state.activeTabId, targetId)
                                },
                                onOpenFloatingMenu = { viewModel.setParallelMenuOpen(true) }
                            )
                        }
                    }
                }

                FloatingParallelOrb(
                    tabCount = state.tabs.size,
                    streamingCount = state.tabs.count { it.isRealTimeStreaming },
                    activeAccent = state.activeTab?.accent ?: TabAccent.CYAN,
                    isMenuOpen = state.isParallelMenuOpen,
                    onToggleMenu = { viewModel.setParallelMenuOpen(!state.isParallelMenuOpen) }
                )
            }

            ParallelSpaceMenuOverlay(
                visible = state.isParallelMenuOpen,
                tabs = state.tabs,
                activeTabId = state.activeTabId,
                onDismiss = { viewModel.setParallelMenuOpen(false) },
                onSelectTab = { viewModel.switchTab(it) },
                onCreateNewTab = { preload -> viewModel.createNewTab(preloadSelfApk = preload) },
                onCloneTab = { viewModel.cloneActiveOrTab(it) },
                onTogglePin = { viewModel.togglePinTab(it) },
                onRenameTab = { viewModel.openRenameDialog(it) },
                onCloseTab = { viewModel.closeTab(it) },
                onCompareWithActive = { targetId -> viewModel.compareTabs(state.activeTabId, targetId) },
                onToggleStreamForTab = { viewModel.toggleRealTimeStream(it) }
            )

            CorruptActionMenuOverlay(
                visible = state.isCorruptMenuOpen,
                activeTab = state.activeTab,
                onDismiss = { viewModel.setCorruptMenuOpen(false) },
                onToggleRealTimeStream = { viewModel.toggleRealTimeStream() },
                onSelectMode = { viewModel.updateCorruptionConfig(mode = it) },
                onSelectScope = { viewModel.updateCorruptionConfig(scope = it) },
                onIntensityChange = { viewModel.updateCorruptionConfig(intensityPercent = it) },
                onIntervalChange = { viewModel.updateCorruptionConfig(streamIntervalMs = it) },
                onPulseCorruptLive = { mode, scope, intensity ->
                    viewModel.corruptActiveTab(
                        modeOverride = mode,
                        scopeOverride = scope,
                        intensityOverride = intensity,
                        spawnParallelCloneFirst = false,
                        keepMenuOpen = true
                    )
                },
                onCorruptInNewParallelTab = { mode, scope, intensity ->
                    viewModel.corruptActiveTab(
                        modeOverride = mode,
                        scopeOverride = scope,
                        intensityOverride = intensity,
                        spawnParallelCloneFirst = true,
                        keepMenuOpen = false
                    )
                },
                onRestoreClean = { viewModel.restoreActiveTabClean() },
                onExportApk = {
                    viewModel.setCorruptMenuOpen(false)
                    val baseName = state.activeTab?.sourceName?.removeSuffix(".apk") ?: "corrupted"
                    exportApkLauncher.launch("${baseName}_corrupted.apk")
                }
            )

            DeviceApkPickerDialog(
                visible = state.isDeviceApkPickerOpen,
                isLoading = state.isLoadingDeviceApks,
                apks = state.deviceApks,
                onDismiss = { viewModel.closeDeviceApkPicker() },
                onSelectApk = { item -> viewModel.loadDeviceApkIntoActiveTab(item, openMenuAfterLoad = true) },
                onBrowseStorageApk = {
                    viewModel.closeDeviceApkPicker()
                    importApkLauncher.launch(
                        arrayOf(
                            "application/vnd.android.package-archive",
                            "application/zip",
                            "application/octet-stream",
                            "*/*"
                        )
                    )
                }
            )

            RenameTabDialog(
                tab = state.tabs.firstOrNull { it.id == state.renameDialogTabId },
                onDismiss = { viewModel.openRenameDialog(null) },
                onConfirm = { newTitle, newAccent ->
                    state.renameDialogTabId?.let { id ->
                        viewModel.renameAndRecolorTab(id, newTitle, newAccent)
                    }
                }
            )

            TabComparisonDialog(
                comparison = state.comparisonResult,
                onDismiss = { viewModel.clearComparison() }
            )
        }
    }
}
