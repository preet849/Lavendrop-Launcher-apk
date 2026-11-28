package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AddHomeResult
import com.example.data.AppIconCache
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherRepository
import com.example.data.model.ContextMenuTarget
import com.example.data.model.DisplayRefreshInfo
import com.example.data.model.HomeGridItem
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherPrefs
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val isAppsLoaded: Boolean = false,
    val allApps: List<InstalledApp> = emptyList(),
    val filteredDrawerApps: List<InstalledApp> = emptyList(),
    val homeItemsByPage: Map<Int, List<HomeGridItem>> = emptyMap(),
    val dockItems: Map<Int, HomeGridItem> = emptyMap(),
    val prefs: LauncherPrefs = LauncherPrefs(),
    val searchQuery: String = "",
    val isDrawerOpen: Boolean = false,
    val isSetupSheetOpen: Boolean = false,
    val isDefaultHome: Boolean = false,
    val isSafeModeActive: Boolean = false,
    val movingItem: HomeGridItem? = null,
    val contextMenuTarget: ContextMenuTarget? = null,
    val displayRefreshInfo: DisplayRefreshInfo = DisplayRefreshInfo(60, listOf(60))
)

sealed interface LauncherEvent {
    data class ShowMessage(val messageResId: Int, val arg: String? = null) : LauncherEvent
    data class JumpToPage(val pageIndex: Int) : LauncherEvent
}

private data class TransientUiState(
    val searchQuery: String = "",
    val isDrawerOpen: Boolean = false,
    val isSetupSheetOpen: Boolean = false,
    val hasAutoShownWelcome: Boolean = false,
    val isDefaultHome: Boolean = false,
    val isSafeModeActive: Boolean = false,
    val movingItemId: Long? = null,
    val contextMenuTarget: ContextMenuTarget? = null,
    val displayRefreshInfo: DisplayRefreshInfo = DisplayRefreshInfo(60, listOf(60))
)

class LauncherViewModel(
    private val installedAppsRepository: InstalledAppsRepository,
    private val preferencesRepository: LauncherPreferencesRepository,
    private val launcherRepository: LauncherRepository,
    val iconCache: AppIconCache,
    initialSafeMode: Boolean
) : ViewModel() {

    private val transientState = MutableStateFlow(
        TransientUiState(isSafeModeActive = initialSafeMode)
    )

    private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<LauncherEvent> = _events.asSharedFlow()

    val uiState: StateFlow<LauncherUiState> = combine(
        installedAppsRepository.installedApps,
        installedAppsRepository.isLoaded,
        launcherRepository.allHomeItems,
        preferencesRepository.preferences,
        transientState
    ) { apps, isLoaded, entities, prefs, ui ->
        val appByKey = apps.associateBy { it.componentKey }
        val appByPackage = apps.associateBy { it.packageName }

        val resolvedItems = entities.mapNotNull { entity ->
            val key = "${entity.packageName}/${entity.className}"
            val app = appByKey[key] ?: appByPackage[entity.packageName] ?: return@mapNotNull null
            HomeGridItem(
                id = entity.id,
                pageIndex = entity.pageIndex,
                row = entity.row,
                col = entity.col,
                isDock = entity.isDock,
                dockSlot = entity.dockSlot,
                app = app
            )
        }

        val dockMap = resolvedItems
            .filter { it.isDock && it.dockSlot in 0 until LauncherPrefs.DOCK_SLOTS }
            .associateBy { it.dockSlot }

        val pageMap = resolvedItems
            .filter { !it.isDock && it.pageIndex >= 0 }
            .groupBy { it.pageIndex }

        val trimmedQuery = ui.searchQuery.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            apps
        } else {
            apps.filter { it.label.contains(trimmedQuery, ignoreCase = true) }
        }

        val movingItem = ui.movingItemId?.let { id -> resolvedItems.firstOrNull { it.id == id } }

        val showWelcome = ui.isSetupSheetOpen || (!prefs.onboardingCompleted && !ui.hasAutoShownWelcome)

        LauncherUiState(
            isAppsLoaded = isLoaded,
            allApps = apps,
            filteredDrawerApps = filtered,
            homeItemsByPage = pageMap,
            dockItems = dockMap,
            prefs = prefs,
            searchQuery = ui.searchQuery,
            isDrawerOpen = ui.isDrawerOpen,
            isSetupSheetOpen = showWelcome,
            isDefaultHome = ui.isDefaultHome,
            isSafeModeActive = ui.isSafeModeActive,
            movingItem = movingItem,
            contextMenuTarget = ui.contextMenuTarget,
            displayRefreshInfo = ui.displayRefreshInfo
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(isSafeModeActive = initialSafeMode)
    )

    init {
        viewModelScope.launch {
            installedAppsRepository.isLoaded.first { it }
            val apps = installedAppsRepository.installedApps.value
            val prefs = preferencesRepository.preferences.first()
            if (!prefs.layoutSeeded && apps.isNotEmpty()) {
                launcherRepository.seedDefaultLayoutIfNeeded(
                    installedApps = apps,
                    columns = prefs.gridColumns,
                    rows = prefs.gridRows
                )
                preferencesRepository.setLayoutSeeded(true)
            }
        }
    }

    fun updateSystemStatus(isDefaultHome: Boolean, refreshInfo: DisplayRefreshInfo) {
        transientState.value = transientState.value.copy(
            isDefaultHome = isDefaultHome,
            displayRefreshInfo = refreshInfo
        )
    }

    fun openDrawer() {
        transientState.value = transientState.value.copy(
            isDrawerOpen = true,
            movingItemId = null,
            contextMenuTarget = null
        )
    }

    fun closeDrawer() {
        transientState.value = transientState.value.copy(
            isDrawerOpen = false,
            searchQuery = "",
            contextMenuTarget = null
        )
    }

    fun updateSearchQuery(query: String) {
        transientState.value = transientState.value.copy(searchQuery = query)
    }

    fun openSetupSheet() {
        transientState.value = transientState.value.copy(
            isSetupSheetOpen = true,
            isDrawerOpen = false,
            contextMenuTarget = null
        )
    }

    fun dismissSetupSheet() {
        transientState.value = transientState.value.copy(
            isSetupSheetOpen = false,
            hasAutoShownWelcome = true
        )
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun onHomeButtonPressed() {
        transientState.value = transientState.value.copy(
            isDrawerOpen = false,
            searchQuery = "",
            contextMenuTarget = null,
            movingItemId = null
        )
        _events.tryEmit(LauncherEvent.JumpToPage(0))
    }

    fun openContextMenu(target: ContextMenuTarget) {
        transientState.value = transientState.value.copy(contextMenuTarget = target)
    }

    fun dismissContextMenu() {
        transientState.value = transientState.value.copy(contextMenuTarget = null)
    }

    fun startMoveMode(item: HomeGridItem) {
        transientState.value = transientState.value.copy(
            movingItemId = item.id,
            contextMenuTarget = null,
            isDrawerOpen = false
        )
    }

    fun cancelMoveMode() {
        transientState.value = transientState.value.copy(movingItemId = null)
    }

    fun placeMovingItemOnGrid(pageIndex: Int, row: Int, col: Int) {
        val movingId = transientState.value.movingItemId ?: return
        transientState.value = transientState.value.copy(movingItemId = null)
        viewModelScope.launch {
            launcherRepository.moveOrSwapToGrid(movingId, pageIndex, row, col)
        }
    }

    fun placeMovingItemOnDock(dockSlot: Int) {
        val movingId = transientState.value.movingItemId ?: return
        transientState.value = transientState.value.copy(movingItemId = null)
        viewModelScope.launch {
            launcherRepository.moveOrSwapToDock(movingId, dockSlot)
        }
    }

    fun removeHomeItem(item: HomeGridItem) {
        transientState.value = transientState.value.copy(contextMenuTarget = null)
        viewModelScope.launch {
            launcherRepository.removeItem(item.id)
        }
    }

    fun addAppToHome(app: InstalledApp, currentPage: Int, addedMsgRes: Int, expandedMsgRes: Int) {
        transientState.value = transientState.value.copy(
            contextMenuTarget = null,
            isDrawerOpen = false,
            searchQuery = ""
        )
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            when (
                val result = launcherRepository.addAppToHome(
                    app = app,
                    preferredPage = currentPage,
                    pageCount = prefs.pageCount,
                    columns = prefs.gridColumns,
                    rows = prefs.gridRows
                )
            ) {
                is AddHomeResult.Placed -> {
                    if (result.expandedPageCount != null) {
                        preferencesRepository.setPageCount(result.expandedPageCount)
                        _events.emit(LauncherEvent.ShowMessage(expandedMsgRes, app.label))
                    } else {
                        _events.emit(LauncherEvent.ShowMessage(addedMsgRes, app.label))
                    }
                    _events.emit(LauncherEvent.JumpToPage(result.pageIndex))
                }
                AddHomeResult.Full -> {
                    _events.emit(LauncherEvent.ShowMessage(expandedMsgRes, app.label))
                }
            }
        }
    }

    fun pinAppToDock(app: InstalledApp, pinnedMsgRes: Int, fullMsgRes: Int) {
        transientState.value = transientState.value.copy(
            contextMenuTarget = null,
            isDrawerOpen = false,
            searchQuery = ""
        )
        viewModelScope.launch {
            val placed = launcherRepository.addAppToDock(app)
            if (placed) {
                _events.emit(LauncherEvent.ShowMessage(pinnedMsgRes, app.label))
            } else {
                _events.emit(LauncherEvent.ShowMessage(fullMsgRes, null))
            }
        }
    }

    fun updateGridSize(columns: Int, rows: Int) {
        viewModelScope.launch {
            preferencesRepository.setGridSize(columns, rows)
            launcherRepository.reflowItemsForGridResize(columns, rows)
        }
    }

    fun updatePageCount(pages: Int) {
        viewModelScope.launch {
            val clamped = pages.coerceIn(LauncherPrefs.MIN_PAGES, LauncherPrefs.MAX_PAGES)
            preferencesRepository.setPageCount(clamped)
        }
    }

    fun resetLayoutToDefault() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val apps = installedAppsRepository.installedApps.value
            preferencesRepository.setGridSize(
                LauncherPrefs.DEFAULT_COLUMNS,
                LauncherPrefs.DEFAULT_ROWS
            )
            preferencesRepository.setPageCount(LauncherPrefs.DEFAULT_PAGES)
            launcherRepository.resetDefaultLayout(
                installedApps = apps,
                columns = LauncherPrefs.DEFAULT_COLUMNS,
                rows = LauncherPrefs.DEFAULT_ROWS
            )
            preferencesRepository.setLayoutSeeded(true)
            transientState.value = transientState.value.copy(
                isSafeModeActive = false,
                movingItemId = null
            )
            _events.emit(LauncherEvent.JumpToPage(0))
        }
    }

    fun dismissSafeMode() {
        transientState.value = transientState.value.copy(isSafeModeActive = false)
    }

    class Factory(
        private val installedAppsRepository: InstalledAppsRepository,
        private val preferencesRepository: LauncherPreferencesRepository,
        private val launcherRepository: LauncherRepository,
        private val iconCache: AppIconCache,
        private val initialSafeMode: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                installedAppsRepository = installedAppsRepository,
                preferencesRepository = preferencesRepository,
                launcherRepository = launcherRepository,
                iconCache = iconCache,
                initialSafeMode = initialSafeMode
            ) as T
        }
    }
}
