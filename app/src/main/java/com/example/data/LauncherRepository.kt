package com.example.data

import com.example.data.db.HomeItemDao
import com.example.data.db.HomeItemEntity
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherPrefs
import kotlinx.coroutines.flow.Flow

class LauncherRepository(private val homeItemDao: HomeItemDao) {

    val allHomeItems: Flow<List<HomeItemEntity>> = homeItemDao.observeAllItems()

    suspend fun seedDefaultLayoutIfNeeded(
        installedApps: List<InstalledApp>,
        columns: Int,
        rows: Int
    ) {
        if (installedApps.isEmpty()) return
        val existing = homeItemDao.getAllItemsOnce()
        if (existing.isNotEmpty()) return

        val seeded = buildInitialSeed(installedApps, columns, rows)
        if (seeded.isNotEmpty()) {
            homeItemDao.replaceAll(seeded)
        }
    }

    suspend fun resetDefaultLayout(
        installedApps: List<InstalledApp>,
        columns: Int,
        rows: Int
    ) {
        val seeded = buildInitialSeed(installedApps, columns, rows)
        homeItemDao.replaceAll(seeded)
    }

    suspend fun addAppToHome(
        app: InstalledApp,
        preferredPage: Int,
        pageCount: Int,
        columns: Int,
        rows: Int
    ): AddHomeResult {
        val existing = homeItemDao.getAllItemsOnce()
        val occupiedOnPreferred = existing
            .filter { !it.isDock && it.pageIndex == preferredPage }
            .map { it.row to it.col }
            .toSet()

        findFirstOpenCell(occupiedOnPreferred, columns, rows)?.let { (r, c) ->
            homeItemDao.insert(
                HomeItemEntity(
                    pageIndex = preferredPage,
                    row = r,
                    col = c,
                    isDock = false,
                    dockSlot = -1,
                    packageName = app.packageName,
                    className = app.className
                )
            )
            return AddHomeResult.Placed(preferredPage, expandedPageCount = null)
        }

        // Try remaining existing pages
        for (page in 0 until pageCount) {
            if (page == preferredPage) continue
            val occupied = existing
                .filter { !it.isDock && it.pageIndex == page }
                .map { it.row to it.col }
                .toSet()
            findFirstOpenCell(occupied, columns, rows)?.let { (r, c) ->
                homeItemDao.insert(
                    HomeItemEntity(
                        pageIndex = page,
                        row = r,
                        col = c,
                        isDock = false,
                        dockSlot = -1,
                        packageName = app.packageName,
                        className = app.className
                    )
                )
                return AddHomeResult.Placed(page, expandedPageCount = null)
            }
        }

        // Add a new page if below max
        if (pageCount < LauncherPrefs.MAX_PAGES) {
            val newPage = pageCount
            homeItemDao.insert(
                HomeItemEntity(
                    pageIndex = newPage,
                    row = 0,
                    col = 0,
                    isDock = false,
                    dockSlot = -1,
                    packageName = app.packageName,
                    className = app.className
                )
            )
            return AddHomeResult.Placed(newPage, expandedPageCount = pageCount + 1)
        }

        return AddHomeResult.Full
    }

    suspend fun addAppToDock(app: InstalledApp): Boolean {
        val existingDock = homeItemDao.getAllItemsOnce().filter { it.isDock }
        val usedSlots = existingDock.map { it.dockSlot }.toSet()
        val freeSlot = (0 until LauncherPrefs.DOCK_SLOTS).firstOrNull { it !in usedSlots }
            ?: return false

        homeItemDao.insert(
            HomeItemEntity(
                pageIndex = -1,
                row = -1,
                col = -1,
                isDock = true,
                dockSlot = freeSlot,
                packageName = app.packageName,
                className = app.className
            )
        )
        return true
    }

    suspend fun removeItem(itemId: Long) {
        homeItemDao.deleteById(itemId)
    }

    suspend fun moveOrSwapToGrid(itemId: Long, page: Int, row: Int, col: Int) {
        homeItemDao.moveOrSwap(
            itemId = itemId,
            targetIsDock = false,
            targetPage = page,
            targetRow = row,
            targetCol = col,
            targetDockSlot = -1
        )
    }

    suspend fun moveOrSwapToDock(itemId: Long, dockSlot: Int) {
        homeItemDao.moveOrSwap(
            itemId = itemId,
            targetIsDock = true,
            targetPage = -1,
            targetRow = -1,
            targetCol = -1,
            targetDockSlot = dockSlot
        )
    }

    suspend fun reflowItemsForGridResize(columns: Int, rows: Int) {
        val items = homeItemDao.getAllItemsOnce()
        val outOfBounds = items.filter { !it.isDock && (it.col >= columns || it.row >= rows) }
        if (outOfBounds.isEmpty()) return

        val occupied = items
            .filter { !it.isDock && it.col < columns && it.row < rows }
            .map { Triple(it.pageIndex, it.row, it.col) }
            .toMutableSet()

        for (item in outOfBounds) {
            var placed = false
            for (page in item.pageIndex until LauncherPrefs.MAX_PAGES) {
                for (r in 0 until rows) {
                    for (c in 0 until columns) {
                        val key = Triple(page, r, c)
                        if (key !in occupied) {
                            occupied.add(key)
                            homeItemDao.update(item.copy(pageIndex = page, row = r, col = c))
                            placed = true
                            break
                        }
                    }
                    if (placed) break
                }
                if (placed) break
            }
            if (!placed) {
                homeItemDao.deleteById(item.id)
            }
        }
    }

    private fun buildInitialSeed(
        installedApps: List<InstalledApp>,
        columns: Int,
        rows: Int
    ): List<HomeItemEntity> {
        val result = mutableListOf<HomeItemEntity>()
        val usedKeys = mutableSetOf<String>()

        // Pick 4 common dock essentials if available, otherwise fall back to first apps
        val dockKeywords = listOf(
            listOf("dialer", "phone", "contacts"),
            listOf("messaging", "messages", "mms", "sms"),
            listOf("chrome", "browser", "firefox", "edge"),
            listOf("camera", "photos", "gallery")
        )
        val dockApps = mutableListOf<InstalledApp>()
        for (keywords in dockKeywords) {
            val match = installedApps.firstOrNull { app ->
                app.componentKey !in usedKeys && keywords.any { kw ->
                    app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw)
                }
            }
            if (match != null) {
                dockApps.add(match)
                usedKeys.add(match.componentKey)
            }
        }
        for (app in installedApps) {
            if (dockApps.size >= LauncherPrefs.DOCK_SLOTS) break
            if (app.componentKey !in usedKeys) {
                dockApps.add(app)
                usedKeys.add(app.componentKey)
            }
        }
        dockApps.forEachIndexed { index, app ->
            result.add(
                HomeItemEntity(
                    pageIndex = -1,
                    row = -1,
                    col = -1,
                    isDock = true,
                    dockSlot = index,
                    packageName = app.packageName,
                    className = app.className
                )
            )
        }

        // Seed bottom 2 rows of Page 0 so the top area stays clean for clock & wallpaper
        val remaining = installedApps.filter { it.componentKey !in usedKeys }
        val startRow = (rows - 2).coerceAtLeast(0)
        var appIdx = 0
        for (r in startRow until rows) {
            for (c in 0 until columns) {
                if (appIdx >= remaining.size) break
                val app = remaining[appIdx++]
                result.add(
                    HomeItemEntity(
                        pageIndex = 0,
                        row = r,
                        col = c,
                        isDock = false,
                        dockSlot = -1,
                        packageName = app.packageName,
                        className = app.className
                    )
                )
            }
        }

        // Seed a couple of icons on Page 1 so multi-page swipe feels immediately rewarding
        var page1Col = 0
        val page1Max = columns.coerceAtMost(4)
        while (appIdx < remaining.size && page1Col < page1Max) {
            val app = remaining[appIdx++]
            result.add(
                HomeItemEntity(
                    pageIndex = 1,
                    row = 0,
                    col = page1Col++,
                    isDock = false,
                    dockSlot = -1,
                    packageName = app.packageName,
                    className = app.className
                )
            )
        }

        return result
    }

    private fun findFirstOpenCell(
        occupied: Set<Pair<Int, Int>>,
        columns: Int,
        rows: Int
    ): Pair<Int, Int>? {
        for (r in 0 until rows) {
            for (c in 0 until columns) {
                if ((r to c) !in occupied) return r to c
            }
        }
        return null
    }
}

sealed interface AddHomeResult {
    data class Placed(val pageIndex: Int, val expandedPageCount: Int?) : AddHomeResult
    data object Full : AddHomeResult
}
