package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import design0.platform.LocalD0
import design0.platform.d0Tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Task
import com.example.data.TaskContentMode
import com.example.data.TaskList
import com.example.data.resolveQuickAddDefaultListId
import com.example.data.TaskText
import com.example.data.transfer.DataTransferManager
import com.example.data.transfer.JsonBackupCodec
import com.example.ui.components.DataManagementDialog
import com.example.ui.components.ImportPreviewDialog
import com.example.ui.components.UndoMessageHost
import com.example.ui.theme.FlagFilledIcon
import com.example.ui.theme.FlagOutlinedIcon
import com.example.ui.theme.ListColorFallback
import com.example.ui.theme.ListThemePalette
import com.example.ui.theme.TodoTheme
import com.example.ui.theme.swatchCheckColor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import design0.platform.D0Tokens
import design0.platform.R as D0R
import design0.platform.d0IconPainter
import design0.platform.d0Window
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

internal fun Modifier.onEscape(enabled: Boolean = true, dismiss: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (!enabled || event.key != Key.Escape) return@onPreviewKeyEvent false
        // 在抬键时处理，避免同一按键关闭子窗后继续传给父层。
        if (event.type == KeyEventType.KeyUp) dismiss()
        true
    }

/** 拖动库在中断和正常松手时都会回调 onDragStopped，只有同一手势的 Stop 可以提交。 */
@Composable
private fun rememberDragSource(
    start: () -> Long?,
    save: (Long) -> Unit,
    cancel: (Long) -> Unit
): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    val begin by rememberUpdatedState(start)
    val finish by rememberUpdatedState(save)
    val abort by rememberUpdatedState(cancel)
    LaunchedEffect(source) {
        var entry: DragInteraction.Start? = null
        var token: Long? = null
        try {
            source.interactions.collect { event ->
                when (event) {
                    is DragInteraction.Start -> {
                        token?.let(abort)
                        entry = event
                        token = begin()
                    }
                    is DragInteraction.Cancel -> if (event.start === entry) {
                        token?.let(abort)
                        token = null
                    }
                    is DragInteraction.Stop -> if (event.start === entry) {
                        token?.let(finish)
                        token = null
                    }
                }
            }
        } finally {
            token?.let(abort)
        }
    }
    return source
}

/** 横向留白按完整可用窗口分档，单栏上限独立保留。 */
internal val ContentMaxWidth = 840.dp
internal fun pageHorizontalPadding(windowWidth: androidx.compose.ui.unit.Dp) =
    D0Tokens(window = d0Window(windowWidth)).spacePageGutter

/** 清单可选主题色的名称（与 [ListThemePalette] 一一对应），供读屏播报。 */
private val ListThemeColorNames = listOf(
    R.string.color_red, R.string.color_blue, R.string.color_green,
    R.string.color_amber, R.string.color_purple, R.string.color_cyan
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: TodoViewModel,
    onTaskClick: (Int) -> Unit
) {
    val tokens = LocalD0.current
    val pageTasks by viewModel.pageTasks.collectAsState()
    val upcoming by viewModel.upcomingReminders.collectAsStateWithLifecycle(initialValue = emptyMap())
    val lists by viewModel.allLists.collectAsState()
    val selectedListId by viewModel.selectedListId.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedTaskIds by viewModel.selectedTaskIds.collectAsState()
    val isListsLoaded by viewModel.isListsLoaded.collectAsState()
    val undoRecords by viewModel.undoRecords.collectAsState()
    val isInitialized by viewModel.isInitialized.collectAsState()

    val currentSelectedList = lists?.find { it.id == selectedListId }

    var showCompleted by rememberSaveable(selectedListId) { mutableStateOf(false) }
    val bulkDeleteFocus = remember { FocusRequester() }
    val cleanFocus = remember { FocusRequester() }
    val cleanup = viewModel.cleanupReview
    val deletion = viewModel.deleteReview

    var showAddListDialog by rememberSaveable { mutableStateOf(false) }
    val settings = viewModel.listSettingsReview
    var showQuickAddTaskDialog by rememberSaveable { mutableStateOf(false) }
    val moving = viewModel.moveReview

    val context = LocalContext.current
    val resources = LocalResources.current
    val appContext = context.applicationContext
    val transferManager = remember(appContext) { DataTransferManager(appContext) }
    var showReminderList by rememberSaveable { mutableStateOf(false) }
    var showAppSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showDataManagementDialog by rememberSaveable { mutableStateOf(false) }
    val imports = viewModel.importSession
    val importState = imports.state
    var previewTempPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingWrite by rememberSaveable { mutableStateOf(false) }
    var exportMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val exports = viewModel.exportSession
    val exporting = exports.busy || exports.result != null

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.taskNotices.collect { snackbarHostState.showSnackbar(resources.getString(it)) }
    }
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current

    val listState = rememberLazyListState()
    var scrollPage by rememberSaveable { mutableIntStateOf(selectedListId) }
    val coordinator = remember(listState, scope) {
        SwipeViewportCoordinator(scope, listState) { err ->
            scope.launch { snackbarHostState.showSnackbar(err) }
        }
    }

    val listColorMap = remember(lists) {
        lists?.associate { it.id to it.themeColor } ?: emptyMap()
    }

    val mergedListIds = remember(lists) {
        lists?.filter { it.contentMode == TaskContentMode.MERGED }?.map { it.id }?.toSet() ?: emptySet()
    }

    val activeFrame = coordinator.currentFrame?.takeIf { it.pageId == selectedListId }
        ?: SwipeViewportCoordinator.buildPageFrame(
            pageId = selectedListId,
            generation = 0L,
            rawTasks = if (pageTasks.pageId == selectedListId) pageTasks.tasks else emptyList(),
            lists = lists ?: emptyList()
        )
    val displayTasks = activeFrame.displayTasks
    val completedTasks = activeFrame.completedTasks
    var reopening by remember(selectedListId) { mutableStateOf<ReopenChoice?>(null) }
    fun reopen(tasks: List<Task>, apply: (Boolean) -> Unit) {
        val pending = tasks.filter { it.isCompleted }.mapNotNull { upcoming[it.id] }
        if (pending.isEmpty()) apply(true)
        else reopening = ReopenChoice(pending.sumOf { it.more + 1 }, pending.minOf { it.dateTime }, apply)
    }
    fun uncomplete(task: Task) {
        reopen(listOf(task)) { enable -> viewModel.uncompleteTask(task, enable) }
    }

    LaunchedEffect(Unit) {
        if (pageTasks.pageId == selectedListId) {
            coordinator.initFrameIfNeeded(selectedListId, pageTasks.tasks, lists ?: emptyList())
        }
    }

    LaunchedEffect(selectedListId) {
        coordinator.onPageSelected(selectedListId)
        // Returning from detail restores the saved LazyListState. Only an actual tab switch resets it.
        if (scrollPage != selectedListId) {
            scrollPage = selectedListId
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(pageTasks, lists, selectedListId) {
        if (pageTasks.pageId == selectedListId) {
            coordinator.onPageDataUpdated(pageTasks.pageId, pageTasks.tasks, lists ?: emptyList())
        }
    }

    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode) {
            coordinator.onUserInterruption()
        }
    }

    // 配置重建复用 ViewModel。进程丢失只恢复尚未提交的文件，不自动执行导入。
    LaunchedEffect(importState) {
        when (importState) {
            ImportState.Idle -> {
                val path = previewTempPath
                if (pendingWrite) {
                    pendingWrite = false
                    previewTempPath = null
                    snackbarHostState.showSnackbar(resources.getString(R.string.import_failed))
                } else if (path != null) {
                    imports.prepare {
                        withContext(Dispatchers.IO) {
                            val file = File(path)
                            require(file.parentFile == appContext.cacheDir && file.name.startsWith("todo_import_temp_"))
                            try {
                                JsonBackupCodec.readBackup(file) to file
                            } catch (e: Exception) {
                                transferManager.cleanTempFile(file)
                                throw e
                            }
                        }
                    }
                }
            }
            is ImportState.Ready -> previewTempPath = importState.preview.file.absolutePath
            is ImportState.Result -> {
                previewTempPath = null
                pendingWrite = false
                snackbarHostState.showSnackbar(
                    resources.getString(importState.message, importState.lists, importState.tasks)
                )
                imports.dismiss()
            }
            else -> Unit
        }
    }

    val isAnyDialogOpen = showAddListDialog ||
        moving != null ||
        showQuickAddTaskDialog ||
        settings != null ||
        showAppSettingsDialog || showReminderList ||
        showDataManagementDialog ||
        importState is ImportState.Ready || importState == ImportState.Writing || importState == ImportState.Reading ||
        cleanup != null ||
        deletion != null

    LaunchedEffect(isAnyDialogOpen) {
        if (isAnyDialogOpen) {
            coordinator.onUserInterruption()
        }
    }

    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                coordinator.onUserInterruption()
            }
        }
    }

    val hasTransientAction = !isAnyDialogOpen &&
        (isSelectionMode || viewModel.activeDragSession != null || viewModel.isDraggingList)
    val cancelAction: () -> Unit = {
        when {
            viewModel.activeDragSession != null -> viewModel.cancelDrag()
            viewModel.isDraggingList -> viewModel.cancelListDrag()
            else -> viewModel.exitSelectionMode()
        }
    }
    BackHandler(enabled = hasTransientAction, onBack = cancelAction)
    val activity = androidx.activity.compose.LocalActivity.current as? com.example.MainActivity
    val cancelCurrent by rememberUpdatedState(cancelAction)
    DisposableEffect(activity, hasTransientAction) {
        if (hasTransientAction) activity?.unhandledEscape = { cancelCurrent() }
        onDispose { if (hasTransientAction) activity?.unhandledEscape = null }
    }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.cancelDrag()
            viewModel.cancelListDrag()
        }
    }
    val exitFocus = remember { FocusRequester() }
    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode) exitFocus.requestFocus()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            exports.start {
                val version = appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
                val backup = viewModel.exportBackup(version)
                transferManager.exportToUri(backup, uri).getOrThrow()
                backup.lists.size to backup.tasks.size
            }
        }
    }
    LaunchedEffect(exports.result) {
        val notice = exports.result ?: return@LaunchedEffect
        val message = resources.getString(notice.message, notice.lists, notice.tasks)
        if (imports.state is ImportState.Ready) exportMessage = message
        else snackbarHostState.showSnackbar(message)
        exports.consume(notice)
    }

    val triggerExport = {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())
        exportLauncher.launch("todo-backup-$timestamp.json")
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) imports.prepare { transferManager.readAndValidateFromUri(uri).getOrThrow() }
    }

    // Auto-select "All tasks" if we somehow selected a list that's been deleted, or first launch
    LaunchedEffect(lists, selectedListId, isListsLoaded) {
        val currentLists = lists
        if (isListsLoaded && currentLists != null) {
            if (selectedListId != -1 && currentLists.none { it.id == selectedListId }) {
                viewModel.selectList(-1)
            }
        }
    }

    // 固定顶部、列表首项和底部操作区在短窗口里会相互挤占，合并工具入口。
    val shortWindow = LocalConfiguration.current.screenHeightDp < 420
    val incompleteCount = displayTasks.count { !it.isCompleted }
    val isPageLoaded = isInitialized && isListsLoaded && pageTasks.pageId == selectedListId &&
        pageTasks.revision > 0L
    val remaining = if (isPageLoaded) {
        pluralStringResource(R.plurals.incomplete_count, incompleteCount, incompleteCount)
    } else {
        ""
    }
    val pageActions: @Composable () -> Unit = {
        IconButton(enabled = isPageLoaded, onClick = {
            viewModel.listSettingsReview = com.example.data.ReviewedTasks(
                selectedListId, activeFrame.rawTasks, activeFrame.lists
            )
        }) {
            Icon(d0IconPainter(D0R.drawable.d0_settings_lg), stringResource(
                if (selectedListId == -1) R.string.summary_settings else R.string.list_settings
            ))
        }
        IconButton(onClick = { viewModel.isSelectionMode.value = true }) {
            Icon(d0IconPainter(D0R.drawable.d0_circle_check_lg), stringResource(R.string.select_tasks))
        }
    }
    val appSettings: @Composable () -> Unit = {
        IconButton(onClick = { showAppSettingsDialog = true }) {
            Icon(d0IconPainter(D0R.drawable.d0_ellipsis_lg), stringResource(R.string.app_settings))
        }
    }
    Scaffold(
        modifier = Modifier.onEscape(hasTransientAction, cancelAction),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                SwipeableSnackbar(data)
            }
        },
        topBar = {
            Column {
                if (isSelectionMode) {
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
                            .windowInsetsPadding(TopAppBarDefaults.windowInsets).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TodoTextButton(
                            modifier = Modifier.focusRequester(exitFocus).focusProperties { canFocus = true },
                            onClick = viewModel::exitSelectionMode,
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Text(stringResource(R.string.action_exit))
                        }
                        Text(
                            pluralStringResource(R.plurals.selected_count, selectedTaskIds.size, selectedTaskIds.size),
                            Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        TodoTextButton(
                            onClick = { viewModel.selectAllTasks((displayTasks + completedTasks).map { it.id }) },
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Text(stringResource(R.string.action_select_all))
                        }
                    }
                } else if (!shortWindow) {
                    TopAppBar(
                        title = { Text(stringResource(R.string.app_name)) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        actions = { appSettings() }
                    )
                }

                if (!shortWindow || !isSelectionMode) {
                    Row(
                        modifier = if (shortWindow) Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets) else Modifier,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f)) {
                            ListTabsRow(
                                lists = lists,
                                remaining = remaining.takeIf { shortWindow && isPageLoaded },
                                selectedListId = selectedListId,
                                hapticFeedback = hapticFeedback,
                                onSelectList = { viewModel.selectList(it) },
                                onAddList = { showAddListDialog = true },
                                onReorderLists = { from, to -> viewModel.reorderLists(from, to) },
                                onMoveList = viewModel::moveList,
                                onStartListDrag = viewModel::startListDrag,
                                onCancelListDrag = { viewModel.cancelListDrag(it) },
                                onSaveListOrder = { viewModel.saveListOrder(it) },
                                canReorder = !isSelectionMode
                            )
                        }
                        if (shortWindow) {
                            pageActions()
                            IconButton(onClick = { showQuickAddTaskDialog = true }) {
                                Icon(d0IconPainter(D0R.drawable.d0_plus_lg), stringResource(R.string.new_task))
                            }
                            appSettings()
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        floatingActionButton = {
            if (!isSelectionMode && !shortWindow) {
                CreateTaskButton { showQuickAddTaskDialog = true }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isSelectionMode,
                enter = fadeIn(d0Tween(tokens.motionDurationFast, tokens.motionEasingEnter)),
                exit = fadeOut(d0Tween(tokens.motionDurationFastExit, tokens.motionEasingExit))
            ) {
                val hasSelection = selectedTaskIds.isNotEmpty()
                BoxWithConstraints(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
                        .windowInsetsPadding(androidx.compose.material3.BottomAppBarDefaults.windowInsets)
                ) {
                    // 先均分，长标签按实际宽度展开，整行可横向滚动。
                    val slotWidth = (maxWidth / 4).coerceAtLeast(48.dp)
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        SelectionAction(
                            minWidth = slotWidth,
                            icon = Icons.Filled.CheckCircle,
                            label = stringResource(R.string.mark_done),
                            enabled = hasSelection,
                            onClick = { viewModel.markSelectedTasksStatus(true, activeFrame) }
                        )
                        SelectionAction(
                            minWidth = slotWidth,
                            icon = Icons.Filled.Clear,
                            label = stringResource(R.string.mark_undone),
                            enabled = hasSelection,
                            onClick = {
                                reopen(viewModel.reviewSelection(activeFrame).tasks) { enable ->
                                    viewModel.markSelectedTasksStatus(false, activeFrame, enable)
                                }
                            }
                        )
                        SelectionAction(
                            minWidth = slotWidth,
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            label = stringResource(R.string.move_to),
                            enabled = hasSelection,
                            onClick = {
                                viewModel.moveReview = viewModel.reviewSelection(activeFrame)
                            }
                        )
                        SelectionAction(
                            minWidth = slotWidth,
                            modifier = Modifier.focusRequester(bulkDeleteFocus).focusProperties { canFocus = true },
                            icon = Icons.Filled.Delete,
                            label = stringResource(R.string.action_delete),
                            enabled = hasSelection,
                            isDestructive = true,
                            onClick = {
                                viewModel.deleteReview = viewModel.reviewSelection(activeFrame)
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        val canDrag = if (selectedListId == -1) {
            true
        } else {
            currentSelectedList != null && !currentSelectedList.showInSummary
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val horizontalPadding = pageHorizontalPadding(maxWidth)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxHeight()
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
            ) {
                if (!isSelectionMode && !shortWindow) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(
                            start = horizontalPadding, end = horizontalPadding - 4.dp, top = 4.dp, bottom = 4.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            remaining,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        pageActions()
                    }
                }

                SlowPageIndicator(selectedListId, isPageLoaded)
                TaskListContent(
                    pageFrame = activeFrame,
                    viewportCommand = coordinator.viewportCommand,
                    listState = listState,
                    dragSession = { viewModel.activeDragSession },
                    selectedTaskIds = selectedTaskIds,
                    listColorMap = listColorMap,
                    mergedListIds = mergedListIds,
                    upcoming = upcoming,
                    isSelectionMode = isSelectionMode,
                    canDrag = canDrag,
                    reserveFabSpace = !shortWindow && !isSelectionMode,
                    showCompleted = showCompleted,
                    showEmptyState = isPageLoaded && pageTasks.tasks.isEmpty(),
                    needsList = lists.isNullOrEmpty(),
                    onAddList = { showAddListDialog = true },
                    horizontalPadding = horizontalPadding,
                    onCommandConsumed = { pageId, epoch, actionId, gen ->
                        coordinator.onCommandConsumed(pageId, epoch, actionId, gen)
                    },
                    onToggleFlag = { task ->
                        coordinator.onSwipeToggleFlag(
                            task = task,
                            currentPageId = selectedListId,
                            executeCommand = { onComplete ->
                                viewModel.toggleTaskFlag(task, onComplete)
                            }
                        )
                    },
                    onCardSettled = { taskId ->
                        coordinator.onSwipeCardSettled(taskId)
                    },
                    onCardDisposed = { taskId ->
                        coordinator.onSwipeCardDisposed(taskId)
                    },
                    onDragStarted = { taskId ->
                        coordinator.onUserInterruption()
                        viewModel.startDragSession(taskId)
                    },
                    onDragMove = { from, to ->
                        val session = viewModel.activeDragSession
                        if (canDrag && session?.pageId == selectedListId) {
                            viewModel.reorderTasks(from, to)?.let {
                                coordinator.onDragFrame(session.token, it, lists.orEmpty())
                            }
                        }
                    },
                    onSaveTaskOrder = { token -> viewModel.saveTaskOrder(token) },
                    onDragCancel = { token -> viewModel.cancelDrag(token) },
                    onMoveTask = { movedTaskId, targetTaskId ->
                        if (canDrag) {
                            coordinator.onUserInterruption()
                            viewModel.saveTaskOrder(movedTaskId, targetTaskId)
                        }
                    },
                    onToggleTaskCompletion = { task ->
                        if (task.isCompleted) uncomplete(task) else viewModel.completeTask(task)
                    },
                    onUncompleteTask = ::uncomplete,
                    onToggleTaskSelection = { taskId ->
                        viewModel.toggleTaskSelection(taskId)
                    },
                    onTaskClick = onTaskClick,
                    onToggleShowCompleted = { showCompleted = !showCompleted },
                    cleanFocus = cleanFocus,
                    onCleanCompletedClick = {
                        viewModel.cleanupReview = com.example.data.ReviewedTasks(
                            activeFrame.pageId, activeFrame.completedTasks, activeFrame.lists
                        )
                    },
                    onAddTaskClick = { showQuickAddTaskDialog = true }
                )
            }

            UndoMessageHost(
                records = undoRecords,
                isPaused = isAnyDialogOpen || isSelectionMode,
                onUndoClick = { record ->
                    if (record.actionType == UndoActionType.FLAG) {
                        coordinator.onUndoFlag(
                            record = record,
                            currentPageId = selectedListId,
                            executeCommand = { onResult ->
                                viewModel.undoAction(record, onResult)
                            }
                        )
                    } else {
                        viewModel.undoAction(record)
                    }
                },
                onDismiss = { viewModel.dismissUndoRecord(it) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = ContentMaxWidth)
                    .padding(bottom = if (isSelectionMode || shortWindow) 0.dp else 80.dp)
            )
        }

        reopening?.let { choice -> ReopenDialog(choice) { reopening = null } }

        if (deletion != null && isSelectionMode) {
            val count = deletion.ids.size
            ConfirmDialog(
                title = stringResource(R.string.delete_selected_title),
                message = pluralStringResource(R.plurals.delete_selected_message, count, count),
                confirmLabel = stringResource(R.string.action_delete),
                isDestructive = true,
                onConfirm = { viewModel.deleteSelectedTasks() },
                enabled = count > 0,
                onDismiss = {
                    viewModel.deleteReview = null
                    if (count > 0) bulkDeleteFocus.requestFocus()
                }
            )
        }

        if (cleanup != null) {
            val candidateCount = cleanup.tasks.size
            ConfirmDialog(
                title = stringResource(R.string.clean_completed_title),
                message = pluralStringResource(R.plurals.clean_completed_message, candidateCount, candidateCount),
                confirmLabel = stringResource(R.string.action_clean),
                isDestructive = true,
                onConfirm = {
                    viewModel.cleanCompletedInCurrentScope { deletedCount ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (deletedCount > 0) {
                                    resources.getQuantityString(R.plurals.clean_completed_done, deletedCount, deletedCount)
                                } else {
                                    resources.getString(R.string.clean_completed_none)
                                }
                            )
                        }
                    }
                },
                enabled = candidateCount > 0,
                onDismiss = {
                    viewModel.cleanupReview = null
                    if (candidateCount > 0 && listState.layoutInfo.visibleItemsInfo.any { it.key == "completed_header" }) {
                        cleanFocus.requestFocus()
                    }
                }
            )
        }

        if (showAddListDialog) {
            AddListDialog(
                lists = lists,
                onDismiss = { showAddListDialog = false },
                onConfirm = { name, color, contentMode ->
                    viewModel.addList(name, color, contentMode = contentMode)
                    showAddListDialog = false
                }
            )
        }

        if (moving != null) {
            MoveTasksDialog(
                lists = moving.lists,
                onDismiss = { viewModel.moveReview = null },
                onMove = { listId -> viewModel.moveSelectedTasksToList(listId) }
            )
        }

        if (showQuickAddTaskDialog) {
            val reminders = rememberReminderDraft()
            QuickAddTaskDialog(
                reminders = reminders,
                lists = lists ?: emptyList(),
                initialListId = resolveQuickAddDefaultListId(lists.orEmpty(), selectedListId, viewModel.defaultListId),
                onCreateListClick = { showAddListDialog = true },
                onDismiss = { showQuickAddTaskDialog = false },
                onConfirm = { listId, title, content, isFlagged ->
                    val pageIdAtConfirm = selectedListId
                    viewModel.addTask(listId, title, content, isFlagged, reminders.values) { newTaskId ->
                        if (isFlagged) {
                            coordinator.onFlaggedTaskCreated(newTaskId.toInt(), listId, pageIdAtConfirm)
                        }
                    }
                    showQuickAddTaskDialog = false
                }
            )
        }

        if (settings != null) {
            val close = { viewModel.listSettingsReview = null }
            if (settings.pageId == -1) {
                SummarySettingsDialog(
                    lists = settings.lists,
                    onDismiss = close,
                    onConfirm = { visibility ->
                        viewModel.updateSummaryVisibility(settings.lists, visibility)
                        close()
                    }
                )
            } else {
                val list = settings.lists.find { it.id == settings.pageId }
                if (list != null) {
                    ListSettingsDialog(
                        taskCount = settings.tasks.size,
                        currentName = list.name,
                        currentColor = list.themeColor,
                        currentCompletionMode = list.completionMode,
                        currentContentMode = list.contentMode,
                        onDismiss = close,
                        onConfirmRename = { name, color, mode, content ->
                            viewModel.updateListInfo(list, list.copy(
                                name = name, themeColor = color, completionMode = mode, contentMode = content
                            ))
                            close()
                        },
                        onDelete = {
                            viewModel.deleteList(settings)
                            close()
                        }
                    )
                } else {
                    LaunchedEffect(settings) { close() }
                }
            }
        }

        val appearance by viewModel.appearance.collectAsStateWithLifecycle()
        val failedChoice by viewModel.failedChoice.collectAsStateWithLifecycle()
        val savingAppearance by viewModel.savingAppearance.collectAsStateWithLifecycle()
        if (showAppSettingsDialog && appearance != null) {
            AppSettingsDialog(
                lists = lists.orEmpty(),
                defaultListId = viewModel.defaultListId,
                onDefaultListSelect = viewModel::setDefaultList,
                currentThemeMode = requireNotNull(appearance).mode,
                readFailed = appearance?.readFailed == true,
                writeFailed = failedChoice != null,
                saving = savingAppearance,
                onRetry = viewModel::retryAppearance,
                onThemeModeSelect = { viewModel.setThemeMode(it) },
                onRemindersClick = {
                    showAppSettingsDialog = false
                    showReminderList = true
                },
                onDataManagementClick = {
                    showAppSettingsDialog = false
                    showDataManagementDialog = true
                },
                onDismissRequest = { showAppSettingsDialog = false }
            )
        }

        if (showReminderList) {
            ReminderListDialog(viewModel, { showReminderList = false }) { id ->
                showReminderList = false
                onTaskClick(id)
            }
        }

        if (showDataManagementDialog) {
            DataManagementDialog(
                enabled = !exporting && importState == ImportState.Idle,
                onDismissRequest = { showDataManagementDialog = false },
                onExportClick = {
                    showDataManagementDialog = false
                    triggerExport()
                },
                onImportClick = {
                    showDataManagementDialog = false
                    importLauncher.launch(arrayOf("application/json", "*/*"))
                }
            )
        }

        if (importState is ImportState.Ready) {
            val preview = importState.preview
            ImportPreviewDialog(
                backupData = preview.backup,
                existingListCount = preview.lists,
                existingTaskCount = preview.tasks,
                exporting = exporting,
                exportMessage = exportMessage,
                onDismissRequest = {
                    previewTempPath = null
                    exportMessage = null
                    imports.dismiss()
                },
                onPreExportClick = triggerExport,
                onConfirmImport = { overwrite ->
                    if (imports.state !== importState || exporting) return@ImportPreviewDialog
                    pendingWrite = true
                    previewTempPath = null
                    exportMessage = null
                    imports.submit(preview, overwrite)
                }
            )
        }
        if (importState == ImportState.Writing || importState == ImportState.Reading) {
            val reading = importState == ImportState.Reading
            val cancelRead = {
                previewTempPath = null
                imports.dismiss()
            }
            TodoDialog(
                onDismissRequest = { if (reading) cancelRead() },
                dismissOnBack = reading,
                text = { Text(stringResource(if (reading) R.string.import_reading else R.string.importing)) },
                confirmButton = {
                    if (reading) TodoTextButton(onClick = closing(cancelRead)) { Text(stringResource(R.string.action_cancel)) }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListTabsRow(
    remaining: String?,
    lists: List<TaskList>?,
    selectedListId: Int,
    hapticFeedback: HapticFeedback,
    onSelectList: (Int) -> Unit,
    onAddList: () -> Unit,
    onReorderLists: (Int, Int) -> Unit,
    onMoveList: (Int, Int) -> Unit,
    onStartListDrag: () -> Long?,
    onCancelListDrag: (Long) -> Unit,
    onSaveListOrder: (Long) -> Unit,
    canReorder: Boolean
) {
    val summaryLabel = stringResource(R.string.summary)
    val newListLabel = stringResource(R.string.new_list)
    val moveLeftLabel = stringResource(R.string.move_left)
    val moveRightLabel = stringResource(R.string.move_right)
    val tabs = remember(lists, summaryLabel) {
        buildList {
            add(Pair(-1, summaryLabel))
            lists?.forEach { add(Pair(it.id, it.name)) }
            add(Pair(-2, ""))
        }
    }

    val selectedTabIndex = tabs.indexOfFirst { it.first == selectedListId }.takeIf { it >= 0 } ?: 0

    val tabsState = rememberLazyListState()
    // 仅在选项或次序改变时纠正裁切，不在用户滚动、拖动时抢回视口。
    LaunchedEffect(selectedListId, selectedTabIndex, canReorder) {
        if (!canReorder || tabsState.isScrollInProgress) return@LaunchedEffect
        val layout = tabsState.layoutInfo
        val visible = layout.visibleItemsInfo.firstOrNull { it.key == selectedListId }
        if (visible == null || visible.offset < layout.viewportStartOffset ||
            visible.size > layout.viewportEndOffset - layout.viewportStartOffset
        ) {
            tabsState.scrollToItem(selectedTabIndex)
        } else {
            val clipped = visible.offset + visible.size - layout.viewportEndOffset
            if (clipped > 0) tabsState.scrollBy(clipped.toFloat())
        }
    }
    val reorderableTabsState = rememberReorderableLazyListState(tabsState) { from, to ->
        val fromKey = from.key as? Int ?: return@rememberReorderableLazyListState
        val toKey = to.key as? Int ?: return@rememberReorderableLazyListState
        if (fromKey <= 0 || toKey <= 0) return@rememberReorderableLazyListState
        val currentLists = lists ?: return@rememberReorderableLazyListState
        val fromListIndex = currentLists.indexOfFirst { it.id == fromKey }
        val toListIndex = currentLists.indexOfFirst { it.id == toKey }
        if (fromListIndex >= 0 && toListIndex >= 0 && fromListIndex != toListIndex) {
            onReorderLists(fromListIndex, toListIndex)
        }
    }

    LazyRow(
        state = tabsState,
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(tabs, key = { _, tab -> tab.first }) { index, tab ->
            val isSelected = selectedTabIndex == index
            val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            val borderColor = if (isSelected) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
            val isDragEnabled = canReorder && tab.first > 0
            val pillShape = CircleShape

            ReorderableItem(
                state = reorderableTabsState,
                key = tab.first,
                enabled = isDragEnabled
            ) { isDragging ->
                val dragModifier = if (isDragging) {
                    Modifier.zIndex(1f).border(2.dp, LocalD0.current.colorFocus, pillShape)
                } else Modifier

                // 长按拖拽的无障碍替代操作：在自建清单之间左移、右移
                val listIndex = lists?.indexOfFirst { it.id == tab.first } ?: -1
                val reorderActions = if (isDragEnabled && lists != null && listIndex >= 0) {
                    buildList {
                        if (listIndex > 0) {
                            add(CustomAccessibilityAction(moveLeftLabel) {
                                onMoveList(listIndex, listIndex - 1)
                                true
                            })
                        }
                        if (listIndex < lists.size - 1) {
                            add(CustomAccessibilityAction(moveRightLabel) {
                                onMoveList(listIndex, listIndex + 1)
                                true
                            })
                        }
                    }
                } else {
                    emptyList()
                }

                val interactionModifier = if (tab.first == -2) {
                    Modifier.clickable(role = Role.Button, onClick = onAddList)
                } else {
                    Modifier
                        .onPreviewKeyEvent { event ->
                            if (!isDragEnabled || !event.isCtrlPressed || event.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }
                            val destination = when (event.key) {
                                Key.DirectionLeft -> listIndex - 1
                                Key.DirectionRight -> listIndex + 1
                                else -> return@onPreviewKeyEvent false
                            }
                            // 到达边界仍消费组合键，防止方向键把焦点移到汇总或新增入口。
                            if (lists != null && listIndex in lists.indices && destination in lists.indices) {
                                onMoveList(listIndex, destination)
                            }
                            true
                        }
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelectList(tab.first) }
                        )
                        .semantics { customActions = reorderActions }
                }

                Box(
                    modifier = Modifier
                        .then(dragModifier)
                        .longPressDraggableHandle(
                            enabled = isDragEnabled,
                            interactionSource = rememberDragSource(onStartListDrag, onSaveListOrder, onCancelListDrag),
                            onDragStarted = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        )
                        .heightIn(min = 48.dp)
                        .clip(pillShape)
                        .background(bgColor)
                        .border(1.dp, borderColor, pillShape)
                        .then(interactionModifier)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (tab.first == -2) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(d0IconPainter(D0R.drawable.d0_plus_md), contentDescription = null, tint = contentColor)
                            Text(newListLabel, color = contentColor, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Text(
                            text = if (isSelected && remaining != null) "${tab.second} · $remaining" else tab.second,
                            color = contentColor,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** 底部批量操作：图标 + 12sp 标签的整体按钮，图标不单独朗读。 */
@Composable
private fun SelectionAction(
    minWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val baseColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    val color = if (enabled) baseColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Column(
        modifier = modifier
            .widthIn(min = minWidth)
            .width(IntrinsicSize.Max)
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Text(
            label,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * 统一的确认对话框：确认在末端、取消在其左侧，危险动作使用描边与错误前景（规范 4.4）。
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
    dismissLabel: String = stringResource(R.string.action_cancel),
    enabled: Boolean = true
) {
    val safeFocus = remember { FocusRequester() }
    TodoDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            DialogAction(confirmLabel, isDestructive, enabled, closing(onConfirm))
        },
        dismissButton = {
            TodoTextButton(modifier = Modifier.focusRequester(safeFocus).focusProperties { canFocus = true }, onClick = closing(onDismiss)) {
                Text(dismissLabel)
            }
            LaunchedEffect(Unit) { safeFocus.requestFocus() }
        }
    )
}

/** 放弃修改确认（规范 4.4 决定 3）：操作为“继续编辑 / 放弃”。 */
@Composable
fun DiscardChangesDialog(onKeepEditing: () -> Unit, onDiscard: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.discard_title),
        message = stringResource(R.string.discard_message),
        confirmLabel = stringResource(R.string.action_discard),
        dismissLabel = stringResource(R.string.action_keep_editing),
        isDestructive = true,
        onConfirm = onDiscard,
        onDismiss = onKeepEditing
    )
}

/** 单选行：整行可点并作为一个焦点播报（规范第 6 节语义合并）。 */
@Composable
fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 分组标题（如“主题外观”），作为读屏标题。 */
@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = LocalD0.current.colorTextStrong,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
fun AppSettingsDialog(
    lists: List<TaskList>,
    defaultListId: Int?,
    onDefaultListSelect: (Int?) -> Unit,
    currentThemeMode: ThemeMode,
    readFailed: Boolean,
    writeFailed: Boolean,
    saving: Boolean,
    onRetry: () -> Unit,
    onThemeModeSelect: (ThemeMode) -> Unit,
    onRemindersClick: () -> Unit,
    onDataManagementClick: () -> Unit,
    onDismissRequest: () -> Unit
) {
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    val settingsScroll = rememberScrollState()
    if (showLicenses) {
        OpenSourceLicensesDialog { showLicenses = false }
        return
    }
    TodoDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.app_settings)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(settingsScroll)
            ) {
                SectionHeading(stringResource(R.string.theme_section))
                Spacer(modifier = Modifier.height(8.dp))

                val modes = listOf(
                    Triple(ThemeMode.SYSTEM, R.string.theme_system, R.string.theme_system_desc),
                    Triple(ThemeMode.LIGHT, R.string.theme_light, R.string.theme_light_desc),
                    Triple(ThemeMode.DARK, R.string.theme_dark, R.string.theme_dark_desc),
                    Triple(ThemeMode.OLED, R.string.theme_oled, R.string.theme_oled_desc)
                )

                if (writeFailed || readFailed) {
                    Text(
                        stringResource(if (writeFailed) R.string.theme_write_failed else R.string.theme_read_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics {
                            liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Assertive
                        }
                    )
                    TodoTextButton(onClick = onRetry, enabled = !saving) {
                        Text(stringResource(R.string.theme_retry))
                    }
                }
                Column(modifier = Modifier.selectableGroup()) {
                    modes.forEach { (mode, title, desc) ->
                        RadioOptionRow(
                            label = stringResource(title),
                            description = stringResource(desc),
                            selected = currentThemeMode == mode,
                            enabled = !saving,
                            onClick = { onThemeModeSelect(mode) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                TaskListPicker(
                    lists = lists,
                    selectedList = lists.find { it.id == defaultListId },
                    allowAutomatic = true,
                    onSelect = onDefaultListSelect
                )
                Spacer(modifier = Modifier.height(16.dp))
                SectionHeading(stringResource(R.string.data_section))
                Spacer(modifier = Modifier.height(8.dp))

                TodoOutlinedButton(onClick = closing(onRemindersClick), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.reminder_list))
                }
                TodoOutlinedButton(
                    onClick = closing(onDataManagementClick),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.data_transfer))
                }
                TodoTextButton(onClick = { showLicenses = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.open_source_licenses))
                }
            }
        },
        confirmButton = {
            TodoTextButton(onClick = closing(onDismissRequest)) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun OpenSourceLicensesDialog(onClose: () -> Unit) {
    val assets = LocalContext.current.assets
    val paragraphs = remember(assets) {
        assets.open("licenses.txt").bufferedReader().use { it.readText() }
            .trim().split("\n\n")
    }
    TodoDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.open_source_licenses)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                paragraphs.forEach { paragraph ->
                    Text(paragraph, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TodoTextButton(onClick = closing(onClose)) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

/**
 * 清单主题色选择：每个色块 48dp 触控区，作为单选组播报颜色名称。
 * 一行放不下全部色块时按行数均分（6 色在窄对话框中为 3×2），避免末尾色块被压扁成胶囊形。
 */
@Composable
private fun ThemeColorPicker(selectedColor: Long, onSelect: (Long) -> Unit) {
    Text(stringResource(R.string.theme_color), style = MaterialTheme.typography.labelLarge)
    Spacer(modifier = Modifier.height(4.dp))
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val slot = 48.dp
        val gap = 2.dp
        val fitPerRow = ((maxWidth + gap) / (slot + gap)).toInt().coerceAtLeast(1)
        val rowCount = (ListThemePalette.size + fitPerRow - 1) / fitPerRow
        val perRow = (ListThemePalette.size + rowCount - 1) / rowCount
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            ListThemePalette.withIndex().chunked(perRow).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    rowColors.forEach { (index, color) ->
                        ThemeColorSwatch(
                            color = color,
                            name = stringResource(ListThemeColorNames[index]),
                            isSelected = color == selectedColor,
                            onSelect = onSelect
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeColorSwatch(color: Long, name: String, isSelected: Boolean, onSelect: (Long) -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(color) })
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(color))
                .border(
                    width = if (isSelected) 3.dp else 0.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp), tint = swatchCheckColor(Color(color)))
            }
        }
    }
}

@Composable
fun AddListDialog(
    lists: List<TaskList>?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, color: Long, contentMode: Int) -> Unit
) {
    var text by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isTextFieldReady by remember { mutableStateOf(false) }

    val usedColors = lists?.map { it.themeColor } ?: emptyList()
    val defaultColor = ListThemePalette.firstOrNull { !usedColors.contains(it) } ?: ListThemePalette[0]
    var selectedColor by rememberSaveable { mutableStateOf(defaultColor) }
    var selectedContentMode by rememberSaveable { mutableStateOf(TaskContentMode.TITLE_AND_DETAIL) }
    val canCreate = text.isNotBlank()

    LaunchedEffect(isTextFieldReady) {
        if (isTextFieldReady) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    TodoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_list)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TodoField(
                    value = text,
                    onValueChange = { text = it },
                    labelRes = R.string.list_name,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (canCreate) onConfirm(text, selectedColor, selectedContentMode)
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onGloballyPositioned {
                            if (!isTextFieldReady) {
                                isTextFieldReady = true
                            }
                        }
                )
                Spacer(modifier = Modifier.height(16.dp))
                ThemeColorPicker(selectedColor = selectedColor, onSelect = { selectedColor = it })
                Spacer(modifier = Modifier.height(16.dp))
                ContentModeSelector(selected = selectedContentMode, onSelect = { selectedContentMode = it })
            }
        },
        confirmButton = {
            TodoTextButton(
                onClick = closing { if (canCreate) onConfirm(text, selectedColor, selectedContentMode) },
                enabled = canCreate
            ) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TodoTextButton(onClick = closing(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun MoveTasksDialog(
    lists: List<TaskList>?,
    onDismiss: () -> Unit,
    onMove: (Int) -> Unit
) {
    TodoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.move_to_list_title)) },
        text = {
            if (lists.isNullOrEmpty()) {
                Text(stringResource(R.string.no_lists))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(lists, key = { it.id }) { list ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(role = Role.Button, onClick = closing { onMove(list.id) })
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ListColorDot(list.themeColor, 16.dp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(list.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TodoTextButton(onClick = closing(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/** 清单色点：仅作装饰标识，不参与读屏。 */
@Composable
private fun ListColorDot(color: Long, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(color))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskListPicker(
    lists: List<TaskList>,
    selectedList: TaskList?,
    allowAutomatic: Boolean,
    onSelect: (Int?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var closedEmpty by rememberSaveable { mutableStateOf(false) }
    val missing = !allowAutomatic && closedEmpty && selectedList == null
    val hint = when {
        missing -> R.string.owner_required
        allowAutomatic -> R.string.default_list_hint
        else -> null
    }
    val automatic = when {
        !allowAutomatic -> ""
        lists.isEmpty() -> stringResource(R.string.no_lists_message)
        else -> stringResource(R.string.default_list_first, lists.first().name)
    }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it; closedEmpty = !it }
    ) {
        OutlinedTextField(
            value = selectedList?.name ?: automatic,
            onValueChange = {},
            readOnly = true,
            enabled = lists.isNotEmpty(),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            label = {
                if (allowAutomatic) Text(stringResource(R.string.default_list))
                else Row {
                    Text(stringResource(R.string.owner_list))
                    Text(" · " + stringResource(R.string.required_label))
                }
            },
            isError = missing,
            supportingText = hint?.let { { Text(stringResource(it)) } },
            placeholder = { Text(stringResource(R.string.choose_list)) },
            leadingIcon = selectedList?.let { list -> { ListColorDot(list.themeColor, 12.dp) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = lists.isNotEmpty())
        )
        ExposedDropdownMenu(
            expanded = expanded && lists.isNotEmpty(),
            onDismissRequest = { expanded = false; closedEmpty = true }
        ) {
            val options: List<TaskList?> = if (allowAutomatic) listOf(null) + lists else lists
            options.forEach { list ->
                val isSelected = list?.id == selectedList?.id
                DropdownMenuItem(
                    modifier = Modifier.heightIn(min = 48.dp).semantics { selected = isSelected },
                    text = { Text(list?.name ?: automatic) },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else null,
                    leadingIcon = list?.let { { ListColorDot(it.themeColor, 12.dp) } },
                    onClick = {
                        expanded = false
                        onSelect(list?.id)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

@Composable
fun QuickAddTaskDialog(
    lists: List<TaskList>,
    initialListId: Int?,
    onCreateListClick: () -> Unit,
    onDismiss: () -> Unit,
    reminders: ReminderDraft? = null,
    onConfirm: (listId: Int, title: String, content: String, isFlagged: Boolean) -> Unit
) {
    if (lists.isEmpty()) {
        ConfirmDialog(
            title = stringResource(R.string.no_lists_title),
            message = stringResource(R.string.no_lists_message),
            confirmLabel = stringResource(R.string.new_list),
            onConfirm = {
                onDismiss()
                onCreateListClick()
            },
            onDismiss = onDismiss
        )
    } else {
        QuickAddTaskFormDialog(
            reminders = reminders,
            lists = lists,
            initialListId = initialListId,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddTaskFormDialog(
    lists: List<TaskList>,
    initialListId: Int?,
    onDismiss: () -> Unit,
    reminders: ReminderDraft? = null,
    onConfirm: (listId: Int, title: String, content: String, isFlagged: Boolean) -> Unit
) {
    // The initial destination is a suggestion. Keep a user's choice and text stable
    // across list updates, including deletion of the destination during editing.
    var selectedListId by rememberSaveable { mutableStateOf(initialListId) }
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    // 合并格式清单的“信息”；切换到不同格式的清单时与标题、详细信息互相换算
    var info by rememberSaveable { mutableStateOf("") }
    var isFlagged by rememberSaveable { mutableStateOf(false) }
    fun isMergedList(listId: Int?) = lists.find { it.id == listId }?.contentMode == TaskContentMode.MERGED
    val selectedList = lists.find { it.id == selectedListId }
    var isMerged by rememberSaveable { mutableStateOf(isMergedList(selectedListId)) }
    val hasInput = title.isNotEmpty() || content.isNotEmpty() || info.isNotEmpty() || isFlagged ||
        !reminders?.values.isNullOrEmpty()
    var picked by rememberSaveable { mutableStateOf(false) }
    val changed = hasInput || (picked && selectedListId != initialListId)
    LaunchedEffect(initialListId, selectedList, hasInput, picked) {
        if (!hasInput && !picked) {
            selectedListId = initialListId
            isMerged = isMergedList(initialListId)
        }
    }
    DisposableEffect(changed) {
        if (changed) OpenEditors.beginEdit()
        onDispose { if (changed) OpenEditors.endEdit() }
    }
    var expired by remember { mutableStateOf(false) }
    fun hasExpired() = reminders?.values?.any { it.at <= System.currentTimeMillis() } == true
    val canSave = selectedList != null && (if (isMerged) info.isNotBlank() else title.isNotBlank())
    // 仅编辑当前格式后才转换，避免往返切换吞掉空行或把仅有的备注提升成标题。
    var formatEdited by rememberSaveable { mutableStateOf(false) }
    fun selectList(listId: Int) {
        val wasMerged = isMerged
        val nowMerged = isMergedList(listId)
        if (formatEdited && !wasMerged && nowMerged) {
            info = TaskText.merge(title, content)
        } else if (formatEdited && wasMerged && !nowMerged) {
            val (splitTitle, splitContent) = TaskText.split(info)
            title = splitTitle
            content = splitContent
        }
        if (wasMerged != nowMerged) formatEdited = false
        picked = true
        isMerged = nowMerged
        selectedListId = listId
    }
    fun save() {
        val listId = selectedListId
        if (canSave && listId != null) {
            if (isMerged) {
                val (splitTitle, splitContent) = TaskText.split(info)
                onConfirm(listId, splitTitle, splitContent, isFlagged)
            } else {
                onConfirm(listId, title, content, isFlagged)
            }
        }
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isTextFieldReady by remember { mutableStateOf(false) }

    LaunchedEffect(isTextFieldReady) {
        if (isTextFieldReady) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    TodoDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.new_task), modifier = Modifier.weight(1f))
                FlagToggleButton(isFlagged = isFlagged, onToggle = { isFlagged = !isFlagged })
            }
        },
        text = {
            // 内容可滚动：输入法弹出、窗口变矮时仍能到达所有输入框
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TaskListPicker(lists, selectedList, allowAutomatic = false) { id ->
                    if (id != null) selectList(id)
                }
                Spacer(modifier = Modifier.height(12.dp))
                val focusModifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onGloballyPositioned {
                        if (!isTextFieldReady) {
                            isTextFieldReady = true
                        }
                    }
                if (isMerged) {
                    TodoField(
                        value = info,
                        onValueChange = { info = it; formatEdited = true },
                        labelRes = R.string.field_info,
                        minLines = 3,
                        maxLines = 8,
                        modifier = focusModifier
                    )
                } else {
                    TodoField(
                        value = title,
                        onValueChange = { title = it; formatEdited = true },
                        labelRes = R.string.field_title,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = focusModifier
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TodoField(
                        value = content,
                        onValueChange = { content = it; formatEdited = true },
                        labelRes = R.string.field_detail,
                        required = false,
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (expired && hasExpired()) Text(stringResource(R.string.reminder_expired), color = MaterialTheme.colorScheme.error)
                reminders?.let { ReminderEditor(it) }
            }
        },
        confirmButton = {
            val finish = closing { save() }
            TodoTextButton(onClick = { if (hasExpired()) expired = true else finish() }, enabled = canSave) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TodoTextButton(onClick = closing(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
internal fun CreateTaskButton(onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.large
    ) {
        Icon(d0IconPainter(D0R.drawable.d0_plus_lg), stringResource(R.string.new_task), modifier = Modifier.size(24.dp))
    }
}

/** 插旗开关按钮（新建与编辑共用）：描述为将要执行的动作，并以选中状态表达当前是否插旗。 */
@Composable
fun FlagToggleButton(isFlagged: Boolean, onToggle: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onToggle, enabled = enabled, modifier = Modifier.semantics { selected = isFlagged }) {
        Icon(
            imageVector = if (isFlagged) FlagFilledIcon else FlagOutlinedIcon,
            contentDescription = stringResource(if (isFlagged) R.string.unflag else R.string.flag),
            tint = if (isFlagged) TodoTheme.colors.flag else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ListSettingsDialog(
    taskCount: Int?,
    currentName: String,
    currentColor: Long,
    currentCompletionMode: Int,
    currentContentMode: Int,
    onDismiss: () -> Unit,
    onConfirmRename: (name: String, color: Long, completionMode: Int, contentMode: Int) -> Unit,
    onDelete: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf(currentName) }
    var selectedColor by rememberSaveable { mutableStateOf(currentColor) }
    var selectedCompletionMode by rememberSaveable { mutableStateOf(currentCompletionMode) }
    var selectedContentMode by rememberSaveable { mutableStateOf(currentContentMode) }
    val deleteFocus = remember { FocusRequester() }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    TodoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.list_settings)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TodoField(
                    value = text,
                    onValueChange = { text = it },
                    labelRes = R.string.list_name,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                ThemeColorPicker(selectedColor = selectedColor, onSelect = { selectedColor = it })
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(R.string.completion_mode), style = MaterialTheme.typography.labelLarge)
                Column(modifier = Modifier.selectableGroup()) {
                    RadioOptionRow(
                        label = stringResource(R.string.completion_keep),
                        selected = selectedCompletionMode == 0,
                        onClick = { selectedCompletionMode = 0 }
                    )
                    RadioOptionRow(
                        label = stringResource(R.string.completion_bottom),
                        selected = selectedCompletionMode == 1,
                        onClick = { selectedCompletionMode = 1 }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                ContentModeSelector(selected = selectedContentMode, onSelect = { selectedContentMode = it })
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))
                // 危险区：删除清单不作为对话框的第三个按钮（规范 4.4）
                DialogAction(
                    label = stringResource(R.string.delete_list),
                    destructive = true,
                    enabled = taskCount != null,
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.focusRequester(deleteFocus).focusProperties { canFocus = true }
                )
            }
        },
        confirmButton = {
            TodoTextButton(
                onClick = closing { if (text.isNotBlank()) onConfirmRename(text, selectedColor, selectedCompletionMode, selectedContentMode) },
                enabled = text.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TodoTextButton(onClick = closing(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )

    if (showDeleteConfirm && taskCount != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_list_title),
            message = pluralStringResource(R.plurals.delete_list_message, taskCount, currentName, taskCount),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false; deleteFocus.requestFocus() }
        )
    }
}

@Composable
fun SummarySettingsDialog(
    lists: List<TaskList>,
    onDismiss: () -> Unit,
    onConfirm: (Map<Int, Boolean>) -> Unit
) {
    var tempVisibilityMap by rememberSaveable(lists) {
        mutableStateOf(lists.associate { it.id to it.showInSummary })
    }

    TodoDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.summary_settings)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.summary_lists_label),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (lists.isNotEmpty()) {
                        val allSelected = lists.all { tempVisibilityMap[it.id] == true }
                        TodoTextButton(
                            onClick = {
                                val target = !allSelected
                                tempVisibilityMap = lists.associate { it.id to target }
                            }
                        ) {
                            Text(stringResource(if (allSelected) R.string.action_deselect_all else R.string.action_select_all))
                        }
                    }
                }
                Text(
                    stringResource(R.string.summary_lists_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (lists.isEmpty()) {
                    Text(
                        stringResource(R.string.summary_no_lists),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column {
                        lists.forEach { list ->
                            val isChecked = tempVisibilityMap[list.id] ?: true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .toggleable(
                                        value = isChecked,
                                        role = Role.Checkbox,
                                        onValueChange = { checked ->
                                            tempVisibilityMap = tempVisibilityMap + (list.id to checked)
                                        }
                                    )
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ListColorDot(list.themeColor, 14.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = list.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Checkbox(checked = isChecked, onCheckedChange = null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TodoTextButton(onClick = closing { onConfirm(tempVisibilityMap) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TodoTextButton(onClick = closing(onDismiss)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun SwipeableSnackbar(data: SnackbarData) {
    var offset by remember { mutableStateOf(Offset.Zero) }
    var visible by remember { mutableStateOf(true) }
    val dismissLabel = stringResource(R.string.dismiss_message)

    if (visible) {
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier
                .offset { IntOffset(offset.x.toInt(), offset.y.toInt()) }
                .graphicsLayer { alpha = 1f - (offset.getDistance() / 500f).coerceIn(0f, 1f) }
                .semantics {
                    customActions = listOf(CustomAccessibilityAction(dismissLabel) {
                        visible = false
                        data.dismiss()
                        true
                    })
                }
                .pointerInput(data) {
                    detectDragGestures(
                        onDragEnd = {
                            if (offset.getDistance() > 300f) {
                                visible = false
                                data.dismiss()
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        offset += dragAmount
                    }
                }
        )
    }
}

@Composable
internal fun SlowPageIndicator(pageId: Int, loaded: Boolean) {
    var delayed by remember(pageId, loaded) { mutableStateOf(false) }
    LaunchedEffect(pageId, loaded) {
        if (!loaded) {
            delay(2_000)
            delayed = true
        }
    }
    if (!delayed || loaded) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp).semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (rememberCoroutineScope().coroutineContext[androidx.compose.ui.MotionDurationScale]?.scaleFactor != 0f) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp).clearAndSetSemantics {},
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(stringResource(R.string.loading_tasks), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TaskListContent(
    pageFrame: PageFrame,
    viewportCommand: ViewportCommand?,
    listState: LazyListState,
    dragSession: () -> DragSession?,
    selectedTaskIds: Set<Int>,
    listColorMap: Map<Int, Long>,
    mergedListIds: Set<Int>,
    upcoming: Map<Int, ReminderPreview>,
    isSelectionMode: Boolean,
    canDrag: Boolean,
    reserveFabSpace: Boolean,
    showCompleted: Boolean,
    showEmptyState: Boolean,
    needsList: Boolean,
    onAddList: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    onCommandConsumed: (Int, Long, Long, Long) -> Unit,
    onToggleFlag: (Task) -> Unit,
    onCardSettled: (Int) -> Unit,
    onCardDisposed: (Int) -> Unit,
    onDragStarted: (Int) -> Long?,
    onDragMove: (Int, Int) -> Unit,
    onSaveTaskOrder: (Long) -> Unit,
    onDragCancel: (Long) -> Unit,
    onMoveTask: (movedTaskId: Int, targetTaskId: Int) -> Unit,
    onToggleTaskCompletion: (Task) -> Unit,
    onUncompleteTask: (Task) -> Unit,
    onToggleTaskSelection: (Int) -> Unit,
    onTaskClick: (Int) -> Unit,
    onToggleShowCompleted: () -> Unit,
    cleanFocus: FocusRequester,
    onCleanCompletedClick: () -> Unit,
    onAddTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var lastConsumedActionId by remember { mutableStateOf(-1L) }

    SideEffect {
        val cmd = viewportCommand
        if (cmd != null && cmd.generation == pageFrame.generation && cmd.actionId != lastConsumedActionId) {
            lastConsumedActionId = cmd.actionId
            when (val intent = cmd.intent) {
                is ViewportIntent.PinPosition -> {
                    listState.requestScrollToItem(intent.index, intent.offset)
                }
                is ViewportIntent.KeepKey, is ViewportIntent.AnimateTop -> {
                    // Compose key anchoring preserves position without resetting animators
                }
            }
            onCommandConsumed(cmd.pageId, cmd.pageEpoch, cmd.actionId, cmd.generation)
        }
    }

    val flagLabel = stringResource(R.string.flag)
    val unflagLabel = stringResource(R.string.unflag)
    val moveUpLabel = stringResource(R.string.move_up)
    val moveDownLabel = stringResource(R.string.move_down)
    val moveTopLabel = stringResource(R.string.move_to_top)
    val expandedLabel = stringResource(R.string.state_expanded)
    val collapsedLabel = stringResource(R.string.state_collapsed)

    val drag = remember(listState) { TaskDragState(listState) }
    val listModifier = with(drag) {
        modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding)
            .taskDragGestures(
                pageId = pageFrame.pageId,
                enabled = canDrag && !isSelectionMode,
                mainCount = pageFrame.displayTasks.size,
                session = dragSession,
                start = onDragStarted,
                move = onDragMove,
                save = onSaveTaskOrder,
                cancel = onDragCancel
            )
    }
    LazyColumn(
        state = listState,
        modifier = listModifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
    ) {
        if (showEmptyState && pageFrame.displayTasks.isEmpty() && pageFrame.completedTasks.isEmpty()) {
            item(key = "empty_state") {
                Column(
                    modifier = Modifier
                        .padding(vertical = 16.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        stringResource(if (needsList) R.string.no_lists_title else R.string.empty_tasks),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (needsList) {
                        Text(stringResource(R.string.no_lists_message), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!isSelectionMode) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TodoTextButton(onClick = if (needsList) onAddList else onAddTaskClick) {
                            Text(stringResource(if (needsList) R.string.new_list else R.string.new_task))
                        }
                    }
                }
            }
        }

        val mTasks = pageFrame.displayTasks
        itemsIndexed(mTasks, key = { _, task -> task.id }) { index, task ->
            val isSelected = selectedTaskIds.contains(task.id)
            val listColor = listColorMap[task.listId] ?: ListColorFallback

            // 手势的无障碍等价入口：插旗 / 取消插旗；可拖拽范围内上移、下移、移到顶部
            val actions = if (isSelectionMode) {
                emptyList()
            } else {
                buildList {
                    add(CustomAccessibilityAction(if (task.isFlagged) unflagLabel else flagLabel) {
                        onToggleFlag(task)
                        true
                    })
                    if (canDrag) {
                        if (index > 0) {
                            add(CustomAccessibilityAction(moveUpLabel) {
                                onMoveTask(task.id, mTasks[index - 1].id)
                                true
                            })
                            add(CustomAccessibilityAction(moveTopLabel) {
                                onMoveTask(task.id, mTasks[0].id)
                                true
                            })
                        }
                        if (index < mTasks.size - 1) {
                            add(CustomAccessibilityAction(moveDownLabel) {
                                onMoveTask(task.id, mTasks[index + 1].id)
                                true
                            })
                        }
                    }
                }
            }

            val dragging = drag.draggingId == task.id
            val placement = if (dragging) {
                Modifier.zIndex(1f)
                    .graphicsLayer { translationY = drag.translationY(task.id) }
                    .border(2.dp, LocalD0.current.colorFocus, TodoTheme.taskShape)
            } else {
                Modifier.animateItem(
                    fadeInSpec = null,
                    fadeOutSpec = null,
                    placementSpec = d0Tween(LocalD0.current.motionDurationNormal, LocalD0.current.motionEasingStandard)
                )
            }
            Box(placement) {
                SwipeableTaskItem(
                    task = task,
                    isSelectionMode = isSelectionMode,
                    enableSwipeToFlag = !dragging,
                    onToggleFlag = { onToggleFlag(task) },
                    onCardSettled = onCardSettled,
                    onCardDisposed = onCardDisposed
                ) {
                    TaskCard(
                        task = task,
                        listThemeColor = listColor,
                        isMergedInfo = task.listId in mergedListIds,
                        reminderLabel = if (task.isCompleted) null else upcoming[task.id]?.label(),
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        accessibilityActions = actions,
                        onToggleTask = { onToggleTaskCompletion(task) },
                        onClick = {
                            if (isSelectionMode) {
                                onToggleTaskSelection(task.id)
                            } else {
                                onTaskClick(task.id)
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(TaskRowGap))
        }

        if (pageFrame.completedTasks.isNotEmpty()) {
            item(key = "completed_header") {
                // A 56dp FAB can sit directly over Clean before the last scroll.
                // Keep its column and the 16dp gap free even at that position.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = if (reserveFabSpace) 72.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button, onClick = onToggleShowCompleted)
                            .semantics {
                                heading()
                                stateDescription = if (showCompleted) expandedLabel else collapsedLabel
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (showCompleted) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.completed_header, pageFrame.completedTasks.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isSelectionMode) {
                        DialogAction(
                            label = stringResource(R.string.action_clean),
                            destructive = true,
                            enabled = true,
                            onClick = onCleanCompletedClick,
                            modifier = Modifier.focusRequester(cleanFocus).focusProperties { canFocus = true }
                        )
                    }
                }
            }

            if (showCompleted) {
                // 已完成区倒序显示：最近完成的在最上（APP-037）。存储顺序不变，新完成项仍追加到区域末尾
                items(pageFrame.completedTasks.asReversed(), key = { it.id }) { task ->
                    val isSelected = selectedTaskIds.contains(task.id)
                    val listColor = listColorMap[task.listId] ?: ListColorFallback

                    SwipeableTaskItem(
                        task = task,
                        isSelectionMode = isSelectionMode,
                        enableSwipeToFlag = false,
                        onToggleFlag = {},
                        onCardSettled = {},
                        onCardDisposed = {}
                    ) {
                        TaskCard(
                            task = task,
                            listThemeColor = listColor,
                            isMergedInfo = task.listId in mergedListIds,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            onToggleTask = { onUncompleteTask(task) },
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleTaskSelection(task.id)
                                } else {
                                    onTaskClick(task.id)
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskItem(
    task: Task,
    isSelectionMode: Boolean,
    enableSwipeToFlag: Boolean = true,
    onToggleFlag: () -> Unit,
    onCardSettled: (Int) -> Unit = {},
    onCardDisposed: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val currentOnToggleFlag by rememberUpdatedState(onToggleFlag)
    val currentOnCardSettled by rememberUpdatedState(onCardSettled)
    val currentOnCardDisposed by rememberUpdatedState(onCardDisposed)
    val hapticFeedback = LocalHapticFeedback.current
    var hasVibratedForCurrentSwipe by remember { mutableStateOf(false) }
    var hasFiredActionForCurrentSwipe by remember { mutableStateOf(false) }
    var currentGestureToken by remember { mutableStateOf(0L) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                if (!hasVibratedForCurrentSwipe) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                if (!hasFiredActionForCurrentSwipe) {
                    hasFiredActionForCurrentSwipe = true
                    currentGestureToken++
                    currentOnToggleFlag()
                }
                false
            } else {
                false
            }
        },
        positionalThreshold = { distance -> distance * 0.28f }
    )

    val isEndToStart = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
    val isThresholdReached = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart

    LaunchedEffect(isEndToStart, isThresholdReached) {
        if (!isEndToStart) {
            hasVibratedForCurrentSwipe = false
            if (!hasFiredActionForCurrentSwipe) {
                hasFiredActionForCurrentSwipe = false
            }
        } else if (isThresholdReached && !hasVibratedForCurrentSwipe) {
            hasVibratedForCurrentSwipe = true
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(task.isFlagged) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
        hasVibratedForCurrentSwipe = false
    }

    LaunchedEffect(hasFiredActionForCurrentSwipe, currentGestureToken) {
        if (hasFiredActionForCurrentSwipe) {
            snapshotFlow {
                val offset = runCatching { dismissState.requireOffset() }.getOrNull()
                val isSettled = dismissState.currentValue == SwipeToDismissBoxValue.Settled &&
                    dismissState.targetValue == SwipeToDismissBoxValue.Settled
                offset != null && !offset.isNaN() && !offset.isInfinite() && kotlin.math.abs(offset) <= 0.5f && isSettled
            }.first { it }
            hasFiredActionForCurrentSwipe = false
            hasVibratedForCurrentSwipe = false
            currentOnCardSettled(task.id)
        }
    }

    DisposableEffect(task.id) {
        onDispose {
            if (hasFiredActionForCurrentSwipe) {
                currentOnCardDisposed(task.id)
            }
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = !isSelectionMode && enableSwipeToFlag,
        backgroundContent = {
            if (isEndToStart && dismissState.progress > 0.01f) {
                val todoColors = TodoTheme.colors
                val bgColor = if (task.isFlagged) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    todoColors.swipeFlagContainer
                }
                val contentColor = if (task.isFlagged) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    todoColors.onSwipeFlagContainer
                }

                val progress = dismissState.progress
                val bgAlpha = (progress * 2.5f).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(TodoTheme.taskShape)
                        .background(bgColor.copy(alpha = bgAlpha))
                        .padding(horizontal = 24.dp)
                        .clearAndSetSemantics { },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(if (task.isFlagged) R.string.unflag else R.string.flag),
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor
                        )
                        Icon(
                            imageVector = if (task.isFlagged) FlagOutlinedIcon else FlagFilledIcon,
                            contentDescription = null,
                            tint = if (task.isFlagged) contentColor else todoColors.flag,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    ) {
        content()
    }
}
