package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.ApkPackageLoader
import com.example.engine.ParallelSpaceManager
import com.example.model.CorruptionMode
import com.example.model.DeviceApkItem
import com.example.model.LabSection
import com.example.model.ParallelTab
import com.example.model.TabAccent
import com.example.model.TabComparisonResult
import com.example.model.TargetScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LabUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val tabs: List<ParallelTab> = emptyList(),
    val activeTabId: String = "",
    val activeSection: LabSection = LabSection.CORRUPTER,
    val isParallelMenuOpen: Boolean = false,
    val isCorruptMenuOpen: Boolean = false,
    val isDeviceApkPickerOpen: Boolean = false,
    val isLoadingDeviceApks: Boolean = false,
    val deviceApks: List<DeviceApkItem> = emptyList(),
    val renameDialogTabId: String? = null,
    val comparisonResult: TabComparisonResult? = null,
    val statusMessage: String? = null
) {
    val activeTab: ParallelTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
}

class LabViewModel(application: Application) : AndroidViewModel(application) {

    private val manager = ParallelSpaceManager(application.applicationContext)
    private val streamJobs = mutableMapOf<String, Job>()

    private val _uiState = MutableStateFlow(LabUiState())
    val uiState: StateFlow<LabUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val workspace = withContext(Dispatchers.IO) { manager.initializeOrLoad() }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    tabs = workspace.tabs,
                    activeTabId = workspace.activeTabId
                )
            }
        }
    }

    fun selectSection(section: LabSection) {
        _uiState.update { it.copy(activeSection = section) }
    }

    fun setParallelMenuOpen(open: Boolean) {
        _uiState.update { it.copy(isParallelMenuOpen = open) }
    }

    fun setCorruptMenuOpen(open: Boolean) {
        _uiState.update { it.copy(isCorruptMenuOpen = open) }
    }

    fun openDeviceApkPicker() {
        _uiState.update { it.copy(isDeviceApkPickerOpen = true, isLoadingDeviceApks = true) }
        viewModelScope.launch {
            val apks = withContext(Dispatchers.IO) {
                ApkPackageLoader.queryLaunchableDeviceApks(getApplication())
            }
            _uiState.update {
                it.copy(isLoadingDeviceApks = false, deviceApks = apks)
            }
        }
    }

    fun closeDeviceApkPicker() {
        _uiState.update { it.copy(isDeviceApkPickerOpen = false) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun openRenameDialog(tabId: String?) {
        _uiState.update { it.copy(renameDialogTabId = tabId) }
    }

    fun clearComparison() {
        _uiState.update { it.copy(comparisonResult = null) }
    }

    fun switchTab(tabId: String, closeMenu: Boolean = true) {
        _uiState.update { state ->
            val updated = state.copy(
                activeTabId = tabId,
                isParallelMenuOpen = if (closeMenu) false else state.isParallelMenuOpen
            )
            persistAsync(updated.tabs, updated.activeTabId)
            updated
        }
    }

    fun createNewTab(
        title: String? = null,
        accent: TabAccent? = null,
        preloadSelfApk: Boolean = false,
        switchToNew: Boolean = true
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val nextIndex = _uiState.value.tabs.size + 1
            val chosenAccent = accent ?: TabAccent.entries[nextIndex % TabAccent.entries.size]
            val chosenTitle = title?.takeIf { it.isNotBlank() }
                ?: "Space ${nextIndex.toString().padStart(2, '0')} • Sandbox"

            val created = withContext(Dispatchers.IO) {
                val blank = manager.createEmptyTab(chosenTitle, chosenAccent)
                if (preloadSelfApk) manager.loadSelfApkIntoTab(blank) else blank
            }

            _uiState.update { state ->
                val newTabs = state.tabs + created
                val nextActive = if (switchToNew) created.id else state.activeTabId
                persistAsync(newTabs, nextActive)
                state.copy(
                    isBusy = false,
                    tabs = newTabs,
                    activeTabId = nextActive,
                    isParallelMenuOpen = false,
                    statusMessage = "Created isolated tab '${created.title}'"
                )
            }
        }
    }

    fun cloneActiveOrTab(sourceTabId: String? = null) {
        val current = _uiState.value
        val source = current.tabs.firstOrNull { it.id == sourceTabId } ?: current.activeTab ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val nextIndex = current.tabs.size + 1
            val nextAccent = TabAccent.entries[(source.accent.ordinal + 1) % TabAccent.entries.size]
            val cloned = withContext(Dispatchers.IO) {
                manager.cloneTab(
                    source = source,
                    newTitle = "${source.title.substringBefore(" •")} • Clone $nextIndex",
                    newAccent = nextAccent
                )
            }
            _uiState.update { state ->
                val newTabs = state.tabs + cloned
                persistAsync(newTabs, cloned.id)
                state.copy(
                    isBusy = false,
                    tabs = newTabs,
                    activeTabId = cloned.id,
                    isParallelMenuOpen = false,
                    statusMessage = "Cloned '${source.title}' into Parallel Space"
                )
            }
        }
    }

    fun renameAndRecolorTab(tabId: String, newTitle: String, newAccent: TabAccent) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isEmpty()) return
        _uiState.update { state ->
            val newTabs = state.tabs.map { tab ->
                if (tab.id == tabId) tab.copy(title = cleanTitle, accent = newAccent) else tab
            }
            persistAsync(newTabs, state.activeTabId)
            state.copy(
                tabs = newTabs,
                renameDialogTabId = null,
                statusMessage = "Updated tab '$cleanTitle'"
            )
        }
    }

    fun togglePinTab(tabId: String) {
        _uiState.update { state ->
            val newTabs = state.tabs.map { tab ->
                if (tab.id == tabId) tab.copy(isPinned = !tab.isPinned) else tab
            }
            persistAsync(newTabs, state.activeTabId)
            state.copy(tabs = newTabs)
        }
    }

    fun closeTab(tabId: String) {
        val current = _uiState.value
        if (current.tabs.size <= 1) {
            _uiState.update { it.copy(statusMessage = "At least 1 Parallel Space tab must remain open") }
            return
        }
        val target = current.tabs.firstOrNull { it.id == tabId } ?: return
        stopStream(tabId)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { manager.deleteTabWorkspace(target) }
            _uiState.update { state ->
                val remaining = state.tabs.filterNot { it.id == tabId }
                val nextActive = if (state.activeTabId == tabId) remaining.first().id else state.activeTabId
                persistAsync(remaining, nextActive)
                state.copy(
                    tabs = remaining,
                    activeTabId = nextActive,
                    statusMessage = "Closed tab '${target.title}'"
                )
            }
        }
    }

    fun importApkUri(uri: Uri) {
        val active = _uiState.value.activeTab ?: return
        stopStream(active.id)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, isDeviceApkPickerOpen = false) }
            val result = withContext(Dispatchers.IO) {
                runCatching { manager.loadUriIntoTab(active, uri) }
            }
            result.onSuccess { updatedTab ->
                replaceTab(
                    updatedTab = updatedTab,
                    message = "Loaded '${updatedTab.sourceName}' in ${updatedTab.title} — ready for live corruption"
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Import failed: ${err.message ?: "unreadable stream"}"
                    )
                }
            }
        }
    }

    fun loadDeviceApkIntoActiveTab(item: DeviceApkItem, openMenuAfterLoad: Boolean = false) {
        val active = _uiState.value.activeTab ?: return
        stopStream(active.id)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, isDeviceApkPickerOpen = false) }
            val fileName = "${item.packageName}.apk"
            val result = withContext(Dispatchers.IO) {
                runCatching { manager.loadApkFilePathIntoTab(active, item.apkPath, fileName) }
            }
            result.onSuccess { updatedTab ->
                val renamed = updatedTab.copy(
                    title = "${item.appLabel.take(16)} • Live"
                )
                _uiState.update { state ->
                    val newTabs = state.tabs.map { if (it.id == renamed.id) renamed else it }
                    persistAsync(newTabs, state.activeTabId)
                    state.copy(
                        isBusy = false,
                        tabs = newTabs,
                        isCorruptMenuOpen = openMenuAfterLoad,
                        statusMessage = "Loaded ${item.appLabel} (${item.packageName}) into sandbox"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Unable to load APK: ${err.message ?: "permission denied"}"
                    )
                }
            }
        }
    }

    fun loadSelfApkIntoActiveTab() {
        val active = _uiState.value.activeTab ?: return
        stopStream(active.id)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val updated = withContext(Dispatchers.IO) { manager.loadSelfApkIntoTab(active) }
            replaceTab(updated, "Loaded sandboxed HexSplit Lab APK into ${updated.title}")
        }
    }

    fun updateCorruptionConfig(
        mode: CorruptionMode? = null,
        scope: TargetScope? = null,
        intensityPercent: Int? = null,
        streamIntervalMs: Long? = null,
        seed: Long? = null
    ) {
        val active = _uiState.value.activeTab ?: return
        val updated = active.copy(
            selectedMode = mode ?: active.selectedMode,
            selectedScope = scope ?: active.selectedScope,
            intensityPercent = intensityPercent?.coerceIn(1, 100) ?: active.intensityPercent,
            streamIntervalMs = streamIntervalMs?.coerceIn(250L, 2500L) ?: active.streamIntervalMs,
            seed = seed ?: active.seed
        )
        _uiState.update { state ->
            val newTabs = state.tabs.map { if (it.id == updated.id) updated else it }
            persistAsync(newTabs, state.activeTabId)
            state.copy(tabs = newTabs)
        }
    }

    fun toggleRealTimeStream(tabId: String? = null) {
        val targetId = tabId ?: _uiState.value.activeTab?.id ?: return
        val target = _uiState.value.tabs.firstOrNull { it.id == targetId } ?: return
        if (target.workingApkPath == null) {
            _uiState.update { it.copy(statusMessage = "Load any APK first to start real-time corruption") }
            return
        }

        if (target.isRealTimeStreaming) {
            stopStream(targetId)
        } else {
            startStream(targetId)
        }
    }

    private fun startStream(tabId: String) {
        streamJobs[tabId]?.cancel()
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { if (it.id == tabId) it.copy(isRealTimeStreaming = true) else it }
            )
        }
        streamJobs[tabId] = viewModelScope.launch {
            while (isActive) {
                val currentTab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: break
                if (!currentTab.isRealTimeStreaming || currentTab.workingApkPath == null) break

                val nextSeed = currentTab.seed + 79L
                val corrupted = withContext(Dispatchers.IO) {
                    manager.corruptTab(
                        tab = currentTab,
                        mode = currentTab.selectedMode,
                        scope = currentTab.selectedScope,
                        intensityPercent = currentTab.intensityPercent,
                        seed = nextSeed
                    )
                }

                _uiState.update { state ->
                    val liveTab = state.tabs.firstOrNull { it.id == tabId }
                    val merged = corrupted.copy(
                        // Preserve any live user changes made mid-tick to mode/scope/intensity/streaming
                        selectedMode = liveTab?.selectedMode ?: corrupted.selectedMode,
                        selectedScope = liveTab?.selectedScope ?: corrupted.selectedScope,
                        intensityPercent = liveTab?.intensityPercent ?: corrupted.intensityPercent,
                        streamIntervalMs = liveTab?.streamIntervalMs ?: corrupted.streamIntervalMs,
                        isRealTimeStreaming = liveTab?.isRealTimeStreaming ?: true
                    )
                    state.copy(
                        tabs = state.tabs.map { if (it.id == tabId) merged else it }
                    )
                }

                val interval = _uiState.value.tabs.firstOrNull { it.id == tabId }?.streamIntervalMs ?: 650L
                delay(interval)
            }
        }
    }

    private fun stopStream(tabId: String) {
        streamJobs.remove(tabId)?.cancel()
        _uiState.update { state ->
            val newTabs = state.tabs.map {
                if (it.id == tabId) it.copy(isRealTimeStreaming = false) else it
            }
            persistAsync(newTabs, state.activeTabId)
            state.copy(tabs = newTabs)
        }
    }

    fun corruptActiveTab(
        modeOverride: CorruptionMode? = null,
        scopeOverride: TargetScope? = null,
        intensityOverride: Int? = null,
        spawnParallelCloneFirst: Boolean = false,
        keepMenuOpen: Boolean = false
    ) {
        val active = _uiState.value.activeTab ?: return
        if (active.workingApkPath == null) {
            _uiState.update {
                it.copy(statusMessage = "Load any APK first (Browse or Device APK)")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = !keepMenuOpen,
                    isCorruptMenuOpen = keepMenuOpen
                )
            }
            val mode = modeOverride ?: active.selectedMode
            val scope = scopeOverride ?: active.selectedScope
            val intensity = intensityOverride ?: active.intensityPercent
            val nextSeed = active.seed + 79L

            if (spawnParallelCloneFirst) {
                val nextIdx = _uiState.value.tabs.size + 1
                val cloned = withContext(Dispatchers.IO) {
                    val copy = manager.cloneTab(
                        source = active,
                        newTitle = "Mutant $nextIdx • ${mode.shortLabel}",
                        newAccent = TabAccent.CRIMSON
                    )
                    manager.corruptTab(copy, mode, scope, intensity, nextSeed)
                }
                _uiState.update { state ->
                    val newTabs = state.tabs + cloned
                    persistAsync(newTabs, cloned.id)
                    state.copy(
                        isBusy = false,
                        tabs = newTabs,
                        activeTabId = cloned.id,
                        isParallelMenuOpen = true,
                        statusMessage = cloned.mutations.firstOrNull()?.summary ?: "Corrupted in Parallel Tab"
                    )
                }
            } else {
                val corrupted = withContext(Dispatchers.IO) {
                    manager.corruptTab(active, mode, scope, intensity, nextSeed)
                }
                val summary = corrupted.mutations.firstOrNull()?.summary ?: "Corruption applied"
                _uiState.update { state ->
                    val newTabs = state.tabs.map { if (it.id == corrupted.id) corrupted else it }
                    persistAsync(newTabs, state.activeTabId)
                    state.copy(
                        isBusy = false,
                        tabs = newTabs,
                        statusMessage = if (keepMenuOpen) null else summary
                    )
                }
            }
        }
    }

    fun restoreActiveTabClean() {
        val active = _uiState.value.activeTab ?: return
        stopStream(active.id)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val restored = withContext(Dispatchers.IO) { manager.restoreCleanTab(active) }
            replaceTab(restored, "Restored clean APK snapshot in ${restored.title}")
        }
    }

    fun jumpHexToOffset(offset: Int) {
        val active = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { manager.updateHexOffset(active, offset) }
            _uiState.update { state ->
                val newTabs = state.tabs.map { if (it.id == updated.id) updated else it }
                state.copy(tabs = newTabs, activeSection = LabSection.HEX_INSPECTOR)
            }
        }
    }

    fun shiftHexOffset(deltaBytes: Int) {
        val active = _uiState.value.activeTab ?: return
        val next = (active.hexOffset + deltaBytes).coerceAtLeast(0)
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { manager.updateHexOffset(active, next) }
            _uiState.update { state ->
                val newTabs = state.tabs.map { if (it.id == updated.id) updated else it }
                state.copy(tabs = newTabs)
            }
        }
    }

    fun exportActiveTabApk(destinationUri: Uri) {
        val active = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val ok = withContext(Dispatchers.IO) { manager.exportTabApk(active, destinationUri) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (ok) "Exported '${active.title}' APK" else "Export failed — no APK loaded"
                )
            }
        }
    }

    fun compareTabs(leftTabId: String, rightTabId: String) {
        val tabs = _uiState.value.tabs
        val left = tabs.firstOrNull { it.id == leftTabId } ?: return
        val right = tabs.firstOrNull { it.id == rightTabId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val comparison = withContext(Dispatchers.IO) { manager.compareTabs(left, right) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    comparisonResult = comparison,
                    isParallelMenuOpen = false
                )
            }
        }
    }

    private fun replaceTab(updatedTab: ParallelTab, message: String) {
        _uiState.update { state ->
            val newTabs = state.tabs.map { if (it.id == updatedTab.id) updatedTab else it }
            persistAsync(newTabs, state.activeTabId)
            state.copy(
                isBusy = false,
                tabs = newTabs,
                statusMessage = message
            )
        }
    }

    private fun persistAsync(tabs: List<ParallelTab>, activeTabId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            manager.saveIndex(tabs, activeTabId)
        }
    }

    override fun onCleared() {
        streamJobs.values.forEach { it.cancel() }
        streamJobs.clear()
        super.onCleared()
    }
}
