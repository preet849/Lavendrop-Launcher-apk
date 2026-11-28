package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class InstalledApp(
    val packageName: String,
    val className: String,
    val label: String
) {
    val componentKey: String
        get() = "$packageName/$className"
}

@Immutable
data class HomeGridItem(
    val id: Long,
    val pageIndex: Int,
    val row: Int,
    val col: Int,
    val isDock: Boolean,
    val dockSlot: Int,
    val app: InstalledApp
)

@Immutable
data class LauncherPrefs(
    val onboardingCompleted: Boolean = false,
    val layoutSeeded: Boolean = false,
    val gridColumns: Int = DEFAULT_COLUMNS,
    val gridRows: Int = DEFAULT_ROWS,
    val pageCount: Int = DEFAULT_PAGES
) {
    companion object {
        const val DEFAULT_COLUMNS = 4
        const val DEFAULT_ROWS = 5
        const val DEFAULT_PAGES = 2
        const val DOCK_SLOTS = 4
        const val MIN_COLUMNS = 4
        const val MAX_COLUMNS = 5
        const val MIN_ROWS = 4
        const val MAX_ROWS = 6
        const val MIN_PAGES = 1
        const val MAX_PAGES = 5
    }
}

@Immutable
data class DisplayRefreshInfo(
    val currentHz: Int,
    val supportedRatesHz: List<Int>
)

@Immutable
sealed interface ContextMenuTarget {
    data class HomeItem(val item: HomeGridItem) : ContextMenuTarget
    data class DrawerApp(val app: InstalledApp) : ContextMenuTarget
}
