package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppIconCache
import com.example.data.model.ContextMenuTarget
import com.example.data.model.HomeGridItem
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherPrefs
import com.example.ui.components.AppDrawerSheet
import com.example.ui.components.AppIconTile
import com.example.ui.components.ClockHeader
import com.example.ui.components.ContextMenuSheet
import com.example.ui.components.WelcomeSetupSheet
import com.example.ui.theme.LocalLavendropTokens
import kotlinx.coroutines.launch

@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenOwnBatterySettings: () -> Unit,
    onClearSafeModeFlag: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalLavendropTokens.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val pageCount = uiState.prefs.pageCount.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pageCount }
    )

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LauncherEvent.ShowMessage -> {
                    val message = if (event.arg != null) {
                        context.getString(event.messageResId, event.arg)
                    } else {
                        context.getString(event.messageResId)
                    }
                    snackbarHostState.showSnackbar(message)
                }
                is LauncherEvent.JumpToPage -> {
                    val safePage = event.pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                    pagerState.animateScrollToPage(safePage)
                }
            }
        }
    }

    // Intercept Back on the home screen so the launcher never closes unexpectedly
    BackHandler(enabled = !uiState.isDrawerOpen && !uiState.isSetupSheetOpen) {
        when {
            uiState.contextMenuTarget != null -> viewModel.dismissContextMenu()
            uiState.movingItem != null -> viewModel.cancelMoveMode()
            pagerState.currentPage != 0 -> coroutineScope.launch {
                pagerState.animateScrollToPage(0)
            }
        }
    }

    var verticalSwipeDelta by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.wallpaperScrimTop,
                        Color.Transparent,
                        tokens.wallpaperScrimBottom
                    )
                )
            )
            .pointerInput(uiState.isDrawerOpen, uiState.isSetupSheetOpen, uiState.movingItem) {
                if (!uiState.isDrawerOpen && !uiState.isSetupSheetOpen && uiState.movingItem == null) {
                    detectVerticalDragGestures(
                        onDragStart = { verticalSwipeDelta = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            verticalSwipeDelta += dragAmount
                        },
                        onDragEnd = {
                            if (verticalSwipeDelta < -72f) {
                                viewModel.openDrawer()
                            }
                            verticalSwipeDelta = 0f
                        }
                    )
                }
            }
            .testTag("launcher_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Safe Recovery Banner (only visible after rapid crash-loop detection)
            AnimatedVisibility(visible = uiState.isSafeModeActive) {
                SafeModeRecoveryBanner(
                    onResetLayout = {
                        onClearSafeModeFlag()
                        viewModel.resetLayoutToDefault()
                    },
                    onDismiss = {
                        onClearSafeModeFlag()
                        viewModel.dismissSafeMode()
                    }
                )
            }

            // Active Move Mode Banner
            val movingItem = uiState.movingItem
            AnimatedVisibility(visible = movingItem != null) {
                if (movingItem != null) {
                    MoveModeBanner(
                        itemLabel = movingItem.app.label,
                        currentPage = pagerState.currentPage,
                        pageCount = pageCount,
                        onPrevPage = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        onNextPage = {
                            if (pagerState.currentPage < pageCount - 1) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        onCancel = viewModel::cancelMoveMode
                    )
                }
            }

            // Multi-Page Home Workspace
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("home_pager")
            ) { pageIndex ->
                val pageItems = uiState.homeItemsByPage[pageIndex].orEmpty()
                Column(modifier = Modifier.fillMaxSize()) {
                    if (pageIndex == 0 && movingItem == null) {
                        ClockHeader(
                            onOpenSetup = viewModel::openSetupSheet
                        )
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    HomePageGrid(
                        pageIndex = pageIndex,
                        columns = uiState.prefs.gridColumns,
                        rows = uiState.prefs.gridRows,
                        items = pageItems,
                        movingItem = movingItem,
                        iconCache = viewModel.iconCache,
                        onAppClick = onLaunchApp,
                        onAppLongClick = { item ->
                            viewModel.openContextMenu(ContextMenuTarget.HomeItem(item))
                        },
                        onSelectCellForMove = { row, col ->
                            viewModel.placeMovingItemOnGrid(pageIndex, row, col)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            // Page Indicator Dots + Swipe-Up Drawer Handle
            PageIndicatorAndDrawerTrigger(
                currentPage = pagerState.currentPage,
                pageCount = pageCount,
                onOpenDrawer = viewModel::openDrawer
            )

            // 4-Icon Frosted Dock
            LauncherDock(
                dockItems = uiState.dockItems,
                movingItem = uiState.movingItem,
                iconCache = viewModel.iconCache,
                onAppClick = onLaunchApp,
                onAppLongClick = { item ->
                    viewModel.openContextMenu(ContextMenuTarget.HomeItem(item))
                },
                onSelectDockSlotForMove = viewModel::placeMovingItemOnDock,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        // Swipe-Up App Drawer Overlay
        AnimatedVisibility(
            visible = uiState.isDrawerOpen,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppDrawerSheet(
                apps = uiState.filteredDrawerApps,
                isLoaded = uiState.isAppsLoaded,
                searchQuery = uiState.searchQuery,
                iconCache = viewModel.iconCache,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onAppClick = { app ->
                    viewModel.closeDrawer()
                    onLaunchApp(app)
                },
                onAppLongClick = { app ->
                    viewModel.openContextMenu(ContextMenuTarget.DrawerApp(app))
                },
                onOpenSetup = viewModel::openSetupSheet,
                onDismiss = viewModel::closeDrawer
            )
        }

        // First-Time Welcome & Setup Sheet
        AnimatedVisibility(
            visible = uiState.isSetupSheetOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WelcomeSetupSheet(
                isDefaultHome = uiState.isDefaultHome,
                prefs = uiState.prefs,
                displayRefreshInfo = uiState.displayRefreshInfo,
                onRequestDefaultHome = onRequestDefaultHome,
                onOpenHomeSettings = onOpenHomeSettings,
                onOpenBatterySettings = onOpenOwnBatterySettings,
                onGridSizeChange = viewModel::updateGridSize,
                onPageCountChange = viewModel::updatePageCount,
                onResetLayout = viewModel::resetLayoutToDefault,
                onDismiss = viewModel::dismissSetupSheet
            )
        }

        // Long-Press Context Menu
        val contextTarget = uiState.contextMenuTarget
        if (contextTarget != null) {
            ContextMenuSheet(
                target = contextTarget,
                onDismiss = viewModel::dismissContextMenu,
                onMoveHomeItem = viewModel::startMoveMode,
                onRemoveHomeItem = viewModel::removeHomeItem,
                onAddDrawerAppToHome = { app ->
                    viewModel.addAppToHome(
                        app = app,
                        currentPage = pagerState.currentPage,
                        addedMsgRes = R.string.toast_added_to_home,
                        expandedMsgRes = R.string.toast_home_full
                    )
                },
                onPinDrawerAppToDock = { app ->
                    viewModel.pinAppToDock(
                        app = app,
                        pinnedMsgRes = R.string.toast_added_to_dock,
                        fullMsgRes = R.string.toast_dock_full
                    )
                },
                onOpenAppInfo = onOpenAppInfo
            )
        }

        // Snackbar Feedback
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
        )
    }
}

@Composable
private fun HomePageGrid(
    pageIndex: Int,
    columns: Int,
    rows: Int,
    items: List<HomeGridItem>,
    movingItem: HomeGridItem?,
    iconCache: AppIconCache,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (HomeGridItem) -> Unit,
    onSelectCellForMove: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemByCell = remember(items) {
        items.associateBy { it.row to it.col }
    }

    Column(
        modifier = modifier.testTag("home_grid_page_$pageIndex"),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 0 until columns) {
                    val cellItem = itemByCell[r to c]
                    val isBeingMoved = movingItem != null && cellItem?.id == movingItem.id

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cellItem != null) {
                            AppIconTile(
                                app = cellItem.app,
                                iconCache = iconCache,
                                showLabel = true,
                                isHighlighted = isBeingMoved,
                                onWallpaperSurface = true,
                                onClick = {
                                    if (movingItem != null) {
                                        onSelectCellForMove(r, c)
                                    } else {
                                        onAppClick(cellItem.app)
                                    }
                                },
                                onLongClick = { onAppLongClick(cellItem) },
                                iconSize = if (columns >= 5) 46.dp else 52.dp,
                                testTagPrefix = "home_app"
                            )
                        } else if (movingItem != null) {
                            val emptyDesc = stringResource(R.string.cd_empty_slot_format, r + 1, c + 1)
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .semantics { contentDescription = emptyDesc }
                                    .clickable { onSelectCellForMove(r, c) }
                                    .testTag("empty_slot_${pageIndex}_${r}_${c}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LauncherDock(
    dockItems: Map<Int, HomeGridItem>,
    movingItem: HomeGridItem?,
    iconCache: AppIconCache,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (HomeGridItem) -> Unit,
    onSelectDockSlotForMove: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLavendropTokens.current
    val dockShape = RoundedCornerShape(30.dp)

    Row(
        modifier = modifier
            .clip(dockShape)
            .background(tokens.dockSurface)
            .border(1.dp, tokens.dockBorder, dockShape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("launcher_dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (slot in 0 until LauncherPrefs.DOCK_SLOTS) {
            val dockItem = dockItems[slot]
            val isBeingMoved = movingItem != null && dockItem?.id == movingItem.id

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (dockItem != null) {
                    AppIconTile(
                        app = dockItem.app,
                        iconCache = iconCache,
                        showLabel = false,
                        isHighlighted = isBeingMoved,
                        onWallpaperSurface = true,
                        onClick = {
                            if (movingItem != null) {
                                onSelectDockSlotForMove(slot)
                            } else {
                                onAppClick(dockItem.app)
                            }
                        },
                        onLongClick = { onAppLongClick(dockItem) },
                        iconSize = 52.dp,
                        testTagPrefix = "dock_app"
                    )
                } else if (movingItem != null) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectDockSlotForMove(slot) }
                            .testTag("dock_empty_slot_$slot"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(52.dp))
                }
            }
        }
    }
}

@Composable
private fun PageIndicatorAndDrawerTrigger(
    currentPage: Int,
    pageCount: Int,
    onOpenDrawer: () -> Unit
) {
    val tokens = LocalLavendropTokens.current
    val indicatorDesc = stringResource(
        R.string.cd_page_indicator_format,
        currentPage + 1,
        pageCount
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .semantics { contentDescription = indicatorDesc }
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until pageCount) {
                val selected = index == currentPage
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (selected) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                tokens.dropletAccentStart
                            } else {
                                Color.White.copy(alpha = 0.45f)
                            }
                        )
                )
            }
        }

        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.dockSurface.copy(alpha = 0.55f))
                .border(0.75.dp, tokens.dockBorder.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenDrawer)
                .padding(horizontal = 14.dp, vertical = 5.dp)
                .testTag("open_drawer_pill"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.cd_open_app_drawer),
                tint = tokens.homeTextColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.drawer_swipe_hint),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.homeTextColor.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun MoveModeBanner(
    itemLabel: String,
    currentPage: Int,
    pageCount: Int,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("move_mode_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevPage,
                enabled = currentPage > 0,
                modifier = Modifier.testTag("move_prev_page_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.move_to_prev_page)
                )
            }

            Text(
                text = stringResource(R.string.move_mode_banner_format, itemLabel),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onNextPage,
                enabled = currentPage < pageCount - 1,
                modifier = Modifier.testTag("move_next_page_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.move_to_next_page)
                )
            }

            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("move_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_cancel)
                )
            }
        }
    }
}

@Composable
private fun SafeModeRecoveryBanner(
    onResetLayout: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("safe_mode_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.safe_mode_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = stringResource(R.string.safe_mode_body),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onResetLayout,
                    modifier = Modifier.testTag("safe_mode_reset_button")
                ) {
                    Text(stringResource(R.string.safe_mode_reset_layout))
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("safe_mode_dismiss_button")
                ) {
                    Text(stringResource(R.string.safe_mode_dismiss))
                }
            }
        }
    }
}
