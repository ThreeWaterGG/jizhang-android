package com.example.jizhang.ui

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.example.jizhang.data.LedgerEntry
import com.example.jizhang.data.LedgerRepository
import java.text.DecimalFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlinx.coroutines.android.awaitFrame

private val moneyFormatter = DecimalFormat("0.00")
private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val monthFormatter = DateTimeFormatter.ofPattern("yyyy年M月")
private val weekRangeFormatter = DateTimeFormatter.ofPattern("M月d日")
private val backupFileNameFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

enum class QuickFilter(val label: String) {
    Today("今天"),
    Week("本周"),
    Month("本月")
}

enum class StatsMode(val label: String, val actionLabel: String) {
    Day("按天", "查看这一天"),
    Week("按周", "查看这一周"),
    Month("按月", "查看这个月")
}

private enum class EdgeHint {
    Top,
    Bottom
}

data class AppliedFilter(
    val mode: StatsMode,
    val anchorEpochDay: Long
) {
    val anchorDate: LocalDate
        get() = LocalDate.ofEpochDay(anchorEpochDay)

    companion object {
        val Saver = listSaver<AppliedFilter, String>(
            save = { listOf(it.mode.name, it.anchorEpochDay.toString()) },
            restore = { AppliedFilter(StatsMode.valueOf(it[0]), it[1].toLong()) }
        )
    }
}

@Composable
fun JiZhangApp(context: Context) {
    val repository = remember { LedgerRepository(context) }
    val entries by repository.entries.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LedgerScreen(
            modifier = Modifier.padding(innerPadding),
            context = context,
            entries = entries,
            repository = repository,
            onMessage = { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LedgerScreen(
    modifier: Modifier = Modifier,
    context: Context,
    entries: List<LedgerEntry>,
    repository: LedgerRepository,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val now = LocalDate.now()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var quickFilter by rememberSaveable { mutableStateOf(QuickFilter.Today) }
    var todayAnchor by rememberSaveable { mutableStateOf(now.toEpochDay()) }
    var weekAnchor by rememberSaveable { mutableStateOf(now.startOfWeek().toEpochDay()) }
    var monthAnchor by rememberSaveable { mutableStateOf(now.withDayOfMonth(1).toEpochDay()) }
    var backupUri by rememberSaveable { mutableStateOf(repository.getLastBackupUri()) }
    var lastBackupLabel by rememberSaveable { mutableStateOf(repository.getLastBackupLabel()) }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    var addedEntryVersion by rememberSaveable { mutableStateOf(0) }
    var armedDeleteEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var heroNote by rememberSaveable { mutableStateOf(repository.getHeroNote()) }
    var heroEditing by rememberSaveable { mutableStateOf(false) }
    var heroEditorBounds by remember { mutableStateOf<Rect?>(null) }
    var activeDeleteCardBounds by remember { mutableStateOf<Rect?>(null) }
    var titleFieldBounds by remember { mutableStateOf<Rect?>(null) }
    var amountFieldBounds by remember { mutableStateOf<Rect?>(null) }
    var entryFieldFocused by rememberSaveable { mutableStateOf(false) }

    fun dismissTransientUi() {
        armedDeleteEntryId = null
        heroEditing = false
        activeDeleteCardBounds = null
        heroEditorBounds = null
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    fun handleGlobalTap(position: Offset) {
        if (entryFieldFocused) {
            val insideEntryField =
                titleFieldBounds?.contains(position) == true || amountFieldBounds?.contains(position) == true
            if (!insideEntryField) {
                entryFieldFocused = false
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
        }
        if (heroEditing) {
            val insideHeroEditor = heroEditorBounds?.contains(position) == true
            if (!insideHeroEditor) {
                heroEditing = false
                heroEditorBounds = null
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            }
        }
        if (armedDeleteEntryId != null) {
            val insideDeleteCard = activeDeleteCardBounds?.contains(position) == true
            if (!insideDeleteCard) {
                armedDeleteEntryId = null
                activeDeleteCardBounds = null
            }
        }
    }

    val todayDate = remember(todayAnchor) { LocalDate.ofEpochDay(todayAnchor) }
    val weekDate = remember(weekAnchor) { LocalDate.ofEpochDay(weekAnchor) }
    val monthDate = remember(monthAnchor) { LocalDate.ofEpochDay(monthAnchor) }
    val activeFilter = remember(quickFilter, todayAnchor, weekAnchor, monthAnchor) {
        when (quickFilter) {
            QuickFilter.Today -> AppliedFilter(StatsMode.Day, todayAnchor)
            QuickFilter.Week -> AppliedFilter(StatsMode.Week, weekAnchor)
            QuickFilter.Month -> AppliedFilter(StatsMode.Month, monthAnchor)
        }
    }
    val visibleEntries = remember(entries, activeFilter) {
        activeFilter?.let { filterEntries(entries, it) } ?: entries
    }
    val resultMeta = remember(quickFilter, activeFilter, visibleEntries.size) {
        buildResultMeta(quickFilter, activeFilter, visibleEntries.size)
    }
    val resultsHasOverflow = remember(visibleEntries.size) { visibleEntries.size > 4 }
    val pageScrollState = rememberScrollState()
    val suggestedBackupFileName = remember {
        "jizhang-backup-${backupFileNameFormatter.format(LocalDateTime.now())}.json"
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        backupUri = uri
        scope.launch {
            runCatching { repository.exportBackup(uri) }
                .onSuccess {
                    lastBackupLabel = repository.getLastBackupLabel()
                    onMessage("备份已导出到 ${lastBackupLabel ?: suggestedBackupFileName}")
                }
                .onFailure {
                    onMessage("导出失败，请重试")
                }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { repository.importBackup(uri) }
                .onSuccess { count ->
                    onMessage("已导入 $count 条记录")
                }
                .onFailure {
                    onMessage("导入失败，请确认 JSON 文件正确")
                }
        }
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            initialDate = monthDate,
            onDismiss = { showMonthPicker = false },
            onConfirm = { selected ->
                monthAnchor = selected.withDayOfMonth(1).toEpochDay()
                showMonthPicker = false
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .then(
                if (entryFieldFocused || heroEditing || armedDeleteEntryId != null) {
                    Modifier.pointerInput(
                        entryFieldFocused,
                        heroEditing,
                        armedDeleteEntryId,
                        titleFieldBounds,
                        amountFieldBounds,
                        heroEditorBounds,
                        activeDeleteCardBounds
                    ) {
                        awaitEachGesture {
                            val down = awaitFirstDown(pass = PointerEventPass.Initial)
                            val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                            if (up != null) {
                                handleGlobalTap(up.position)
                            } else {
                                handleGlobalTap(down.position)
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(pageScrollState)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
                HeroCard(
                    entries = entries,
                    heroNote = heroNote,
                    isEditing = heroEditing,
                    onBeginEditing = {
                        armedDeleteEntryId = null
                        heroEditing = true
                    },
                    onEndEditing = {
                        heroEditing = false
                        heroEditorBounds = null
                    },
                    onHeroNoteChange = {
                        heroNote = it
                        repository.saveHeroNote(it)
                    },
                    onEditorBoundsChange = { bounds -> heroEditorBounds = bounds }
                )
                EntryForm(
                    title = title,
                    amount = amount,
                    onTitleChange = {
                        title = it
                    },
                    onAmountChange = {
                        amount = it
                    },
                    onTitleFieldBoundsChange = { titleFieldBounds = it },
                    onAmountFieldBoundsChange = { amountFieldBounds = it },
                    onFieldFocusChange = { entryFieldFocused = it },
                    onSubmit = {
                        dismissTransientUi()
                        val parsedAmount = amount.toDoubleOrNull()
                        if (title.isBlank() || parsedAmount == null) {
                            false
                        } else {
                            val titleToSave = title
                            scope.launch {
                                repository.addEntry(titleToSave, parsedAmount)
                                addedEntryVersion += 1
                                onMessage("已记录一笔")
                            }
                            title = ""
                            amount = ""
                            true
                        }
                    }
                )
                LedgerInsightsPanel(
                    quickFilter = quickFilter,
                    activeFilter = activeFilter,
                    resultMeta = resultMeta,
                    visibleEntries = visibleEntries,
                    entries = entries,
                    allowDelete = true,
                    armedDeleteEntryId = armedDeleteEntryId,
                    canNavigateForward = when (quickFilter) {
                        QuickFilter.Today -> todayDate < now
                        QuickFilter.Week -> weekDate < now.startOfWeek()
                        QuickFilter.Month -> monthDate < now.withDayOfMonth(1)
                    },
                    listHasOverflow = resultsHasOverflow,
                    addedEntryVersion = addedEntryVersion,
                    onQuickFilterChange = { selected ->
                        dismissTransientUi()
                        quickFilter = selected
                    },
                    onPrevious = {
                        dismissTransientUi()
                        when (quickFilter) {
                            QuickFilter.Today -> todayAnchor = moveAnchor(todayDate, StatsMode.Day, -1).toEpochDay()
                            QuickFilter.Week -> weekAnchor = moveAnchor(weekDate, StatsMode.Week, -1).toEpochDay()
                            QuickFilter.Month -> monthAnchor = moveAnchor(monthDate, StatsMode.Month, -1).toEpochDay()
                        }
                    },
                    onNext = {
                        dismissTransientUi()
                        when (quickFilter) {
                            QuickFilter.Today -> if (todayDate < now) {
                                todayAnchor = moveAnchor(todayDate, StatsMode.Day, 1).toEpochDay()
                            }
                            QuickFilter.Week -> if (weekDate < now.startOfWeek()) {
                                weekAnchor = moveAnchor(weekDate, StatsMode.Week, 1).toEpochDay()
                            }
                            QuickFilter.Month -> if (monthDate < now.withDayOfMonth(1)) {
                                monthAnchor = moveAnchor(monthDate, StatsMode.Month, 1).toEpochDay()
                            }
                        }
                    },
                    onOpenPicker = {
                        dismissTransientUi()
                        when (quickFilter) {
                            QuickFilter.Today -> {
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                                        todayAnchor = minOf(selectedDate, now).toEpochDay()
                                    },
                                    todayDate.year,
                                    todayDate.monthValue - 1,
                                    todayDate.dayOfMonth
                                ).show()
                            }
                            QuickFilter.Week -> {
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                                        weekAnchor = minOf(selectedDate, now).startOfWeek().toEpochDay()
                                    },
                                    weekDate.year,
                                    weekDate.monthValue - 1,
                                    weekDate.dayOfMonth
                                ).show()
                            }
                            QuickFilter.Month -> showMonthPicker = true
                        }
                    },
                    onToggleDelete = { entryId ->
                        heroEditing = false
                        armedDeleteEntryId = if (armedDeleteEntryId == entryId) null else entryId
                    },
                    onDelete = { entry ->
                        scope.launch {
                            repository.deleteEntry(entry.id)
                            armedDeleteEntryId = null
                            activeDeleteCardBounds = null
                            onMessage("已删除 ${entry.title}")
                        }
                    },
                    onActiveDeleteCardBoundsChange = { bounds ->
                        activeDeleteCardBounds = bounds
                    }
                )
                BackupPanel(
                    recordCount = entries.size,
                    lastBackupLabel = lastBackupLabel,
                    expanded = backupExpanded,
                    onToggleExpanded = {
                        dismissTransientUi()
                        backupExpanded = !backupExpanded
                    },
                    onExport = {
                        dismissTransientUi()
                        if (backupUri != null) {
                            scope.launch {
                                runCatching { repository.exportBackup(backupUri!!) }
                                    .onSuccess {
                                        lastBackupLabel = repository.getLastBackupLabel()
                                        onMessage("已更新到同一个备份 JSON")
                                    }
                                    .onFailure {
                                        backupUri = null
                                        lastBackupLabel = null
                                        createBackupLauncher.launch(suggestedBackupFileName)
                                    }
                            }
                        } else {
                            createBackupLauncher.launch(suggestedBackupFileName)
                        }
                    },
                    onImport = {
                        dismissTransientUi()
                        importBackupLauncher.launch(arrayOf("application/json"))
                    }
                )
        }
    }
}

@Composable
private fun HeroCard(
    entries: List<LedgerEntry>,
    heroNote: String,
    isEditing: Boolean,
    onBeginEditing: () -> Unit,
    onEndEditing: () -> Unit,
    onHeroNoteChange: (String) -> Unit,
    onEditorBoundsChange: (Rect?) -> Unit
) {
    val today = LocalDate.now()
    val todayTotal = entries.filter { it.date == today }.sumOf { it.amount }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var editorValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(heroNote, selection = TextRange(heroNote.length)))
    }
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFF163734), Color(0xFF0B6A63), Color(0xFF88A79B))
    )

    LaunchedEffect(isEditing) {
        if (isEditing) {
            editorValue = TextFieldValue(heroNote, selection = TextRange(heroNote.length))
            awaitFrame()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(brush)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "今天花了多少",
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "¥${moneyFormatter.format(todayTotal)}",
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            if (isEditing) {
                OutlinedTextField(
                    value = editorValue,
                    onValueChange = {
                        editorValue = it
                        onHeroNoteChange(it.text)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { }
                        .focusRequester(focusRequester)
                        .onGloballyPositioned { onEditorBoundsChange(it.boundsInRoot()) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    placeholder = {
                        Text(
                            text = "少点冲动消费呀，今天也要记清每一笔开销",
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    },
                    singleLine = true,
                    maxLines = 1,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        cursorColor = Color.White,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White.copy(alpha = 0.45f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                        focusedLabelColor = Color.White.copy(alpha = 0.78f),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.56f)
                    )
                )
            } else {
                onEditorBoundsChange(null)
                Text(
                    text = heroNote,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBeginEditing() }
                        .padding(horizontal = 2.dp, vertical = 8.dp),
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun EntryForm(
    title: String,
    amount: String,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onTitleFieldBoundsChange: (Rect?) -> Unit,
    onAmountFieldBoundsChange: (Rect?) -> Unit,
    onFieldFocusChange: (Boolean) -> Unit,
    onSubmit: () -> Boolean
) {
    var errorText by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionTitle("记一笔", "输入名称和金额后，会自动记录当前时间")
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onTitleFieldBoundsChange(it.boundsInRoot()) }
                    .onFocusChanged { onFieldFocusChange(it.isFocused) },
                label = { Text("条目") },
                placeholder = { Text("例如：午餐、地铁、买书") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onAmountFieldBoundsChange(it.boundsInRoot()) }
                    .onFocusChanged { onFieldFocusChange(it.isFocused) },
                label = { Text("金额") },
                placeholder = { Text("例如：18.50") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )
            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { errorText = if (onSubmit()) null else "请输入有效的条目和金额" },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("保存记录", modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterPanel(
    quickFilter: QuickFilter,
    draftMode: StatsMode,
    draftDate: LocalDate,
    totalAmount: Double,
    count: Int,
    onQuickFilterChange: (QuickFilter) -> Unit,
    onModeChange: (StatsMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    onApply: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionTitle("筛选与统计", "常用场景可直接切换，自定义支持按天、按周、按月查看")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = quickFilter == filter,
                        onClick = { onQuickFilterChange(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }
            if (quickFilter == QuickFilter.Week) {
                HorizontalDivider()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatsMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draftMode == mode,
                            onClick = { onModeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                DateNavigator(draftMode, draftDate, onPrevious, onNext, onOpenPicker)
                Button(
                    onClick = onApply,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(draftMode.actionLabel)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryStat("匹配记录", "$count 笔", Modifier.weight(1f))
                SummaryStat("总金额", "¥${moneyFormatter.format(totalAmount)}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DateNavigator(
    mode: StatsMode,
    draftDate: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("选择${mode.label.removePrefix("按")}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallNavButton("<", onPrevious)
                OutlinedButton(
                    onClick = onOpenPicker,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(displayDraftLabel(mode, draftDate), textAlign = TextAlign.Center)
                }
                SmallNavButton(">", onNext)
            }
        }
    }
}

@Composable
private fun SmallNavButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerInsightsPanel(
    quickFilter: QuickFilter,
    activeFilter: AppliedFilter?,
    resultMeta: ResultMeta,
    visibleEntries: List<LedgerEntry>,
    entries: List<LedgerEntry>,
    allowDelete: Boolean,
    armedDeleteEntryId: String?,
    canNavigateForward: Boolean,
    listHasOverflow: Boolean,
    addedEntryVersion: Int,
    onQuickFilterChange: (QuickFilter) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    onToggleDelete: (String) -> Unit,
    onDelete: (LedgerEntry) -> Unit,
    onActiveDeleteCardBoundsChange: (Rect?) -> Unit
) {
    val listState = rememberLazyListState()
    val totalAmount = visibleEntries.sumOf { it.amount }
    val navigatorMode = when (quickFilter) {
        QuickFilter.Today -> StatsMode.Day
        QuickFilter.Week -> StatsMode.Week
        QuickFilter.Month -> StatsMode.Month
    }
    val navigatorLabel = displayFilterLabel(checkNotNull(activeFilter))

    LaunchedEffect(addedEntryVersion, listHasOverflow) {
        if (addedEntryVersion > 0 && listHasOverflow) {
            listState.animateScrollToItem(0)
        }
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = quickFilter == filter,
                        onClick = { onQuickFilterChange(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }

            if (navigatorMode != null && navigatorLabel != null) {
                CompactDateNavigator(
                    label = navigatorLabel,
                    canNavigateForward = canNavigateForward,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onOpenPicker = onOpenPicker
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${resultMeta.summaryLabel} · ${visibleEntries.size} 笔",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "¥${moneyFormatter.format(totalAmount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = resultMeta.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when {
                entries.isEmpty() -> EmptyStateCard()
                visibleEntries.isEmpty() -> FilterEmptyStateCard(resultMeta.subtitle)
                else -> ResultsList(
                    entries = visibleEntries,
                    listState = listState,
                    allowDelete = allowDelete,
                    armedDeleteEntryId = armedDeleteEntryId,
                    onToggleDelete = onToggleDelete,
                    onDelete = onDelete,
                    onActiveDeleteCardBoundsChange = onActiveDeleteCardBoundsChange
                )
            }
        }
    }
}

@Composable
private fun CompactDateNavigator(
    label: String,
    canNavigateForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallNavButton("<", onPrevious)
        TextButton(
            onClick = onOpenPicker,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        SmallNavButton(">", onNext, enabled = canNavigateForward)
    }
}

@Composable
private fun ResultsPanel(
    title: String,
    subtitle: String,
    summaryLabel: String,
    visibleEntries: List<LedgerEntry>,
    entries: List<LedgerEntry>,
    allowDelete: Boolean,
    armedDeleteEntryId: String?,
    onToggleDelete: (String) -> Unit,
    onDelete: (LedgerEntry) -> Unit,
    onActiveDeleteCardBoundsChange: (Rect?) -> Unit
) {
    val listState = rememberLazyListState()

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionTitle(title, subtitle)
            SummaryStat(summaryLabel, "共 ${visibleEntries.size} 笔 · ¥${moneyFormatter.format(visibleEntries.sumOf { it.amount })}")
            when {
                entries.isEmpty() -> EmptyStateCard()
                visibleEntries.isEmpty() -> FilterEmptyStateCard(subtitle)
                else -> ResultsList(
                    entries = visibleEntries,
                    listState = listState,
                    allowDelete = allowDelete,
                    armedDeleteEntryId = armedDeleteEntryId,
                    onToggleDelete = onToggleDelete,
                    onDelete = onDelete,
                    onActiveDeleteCardBoundsChange = onActiveDeleteCardBoundsChange
                )
            }
        }
    }
}

@Composable
private fun ResultsList(
    entries: List<LedgerEntry>,
    listState: LazyListState,
    allowDelete: Boolean,
    armedDeleteEntryId: String?,
    onToggleDelete: (String) -> Unit,
    onDelete: (LedgerEntry) -> Unit,
    onActiveDeleteCardBoundsChange: (Rect?) -> Unit
) {
    val showScrollIndicator = entries.size > 4
    val scope = rememberCoroutineScope()
    val topHintAlpha = remember { Animatable(0f) }
    val bottomHintAlpha = remember { Animatable(0f) }
    val showEdgeHint = remember<(EdgeHint, Boolean) -> Unit> {
        { edge, fromFling ->
            val target = if (edge == EdgeHint.Top) topHintAlpha else bottomHintAlpha
            scope.launch {
                target.stop()
                target.snapTo(maxOf(target.value, if (fromFling) 0.95f else 0.72f))
                target.animateTo(0f, animationSpec = tween(durationMillis = if (fromFling) 520 else 380))
            }
        }
    }
    val boundaryFlingBlocker = remember(showScrollIndicator, listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!showScrollIndicator || source != NestedScrollSource.UserInput) return Offset.Zero
                return consumeBoundaryScroll(
                    atTopBoundary = !listState.canScrollBackward,
                    atBottomBoundary = !listState.canScrollForward,
                    available = available,
                    onBlocked = { edge -> showEdgeHint(edge, false) }
                )
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!showScrollIndicator || source != NestedScrollSource.UserInput) return Offset.Zero
                return consumeBoundaryScroll(
                    atTopBoundary = !listState.canScrollBackward,
                    atBottomBoundary = !listState.canScrollForward,
                    available = available,
                    onBlocked = { edge -> showEdgeHint(edge, false) }
                )
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!showScrollIndicator) return Velocity.Zero
                return consumeBoundaryFling(
                    atTopBoundary = !listState.canScrollBackward,
                    atBottomBoundary = !listState.canScrollForward,
                    available = available,
                    onBlocked = { edge -> showEdgeHint(edge, true) }
                )
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!showScrollIndicator) return Velocity.Zero
                return consumeBoundaryFling(
                    atTopBoundary = !listState.canScrollBackward,
                    atBottomBoundary = !listState.canScrollForward,
                    available = available,
                    onBlocked = { edge -> showEdgeHint(edge, true) }
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 360.dp)
            .clip(RectangleShape)
            .nestedScroll(boundaryFlingBlocker)
    ) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = if (showScrollIndicator) 14.dp else 0.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                EntryRow(
                    entry = entry,
                    showDelete = allowDelete && armedDeleteEntryId == entry.id,
                    allowDelete = allowDelete,
                    onLongPress = { onToggleDelete(entry.id) },
                    onDelete = { onDelete(entry) },
                    onBoundsChange = { bounds ->
                        if (allowDelete && armedDeleteEntryId == entry.id) {
                            onActiveDeleteCardBoundsChange(
                                bounds?.let {
                                    Rect(
                                        left = it.left,
                                        top = it.top - 24f,
                                        right = it.right + 56f,
                                        bottom = it.bottom
                                    )
                                }
                            )
                        }
                    }
                )
            }
        }
        if (showScrollIndicator) {
            EdgeBoundaryHint(
                text = "已到顶部",
                alignToTop = true,
                alpha = topHintAlpha.value,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            EdgeBoundaryHint(
                text = "已到底部",
                alignToTop = false,
                alpha = bottomHintAlpha.value,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            SimpleScrollbar(
                listState = listState,
                modifier = Modifier.align(Alignment.CenterEnd).padding(vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun EdgeBoundaryHint(
    text: String,
    alignToTop: Boolean,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    if (alpha <= 0.01f) return

    val gradientColors = if (alignToTop) {
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f * alpha),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f * alpha),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.03f * alpha),
            Color.Transparent
        )
    } else {
        listOf(
            Color.Transparent,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.03f * alpha),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f * alpha),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f * alpha)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer(alpha = alpha)
            .drawWithCache {
                val waveHeight = size.height
                val crestDepth = waveHeight * 0.48f
                val wavePath = Path().apply {
                    if (alignToTop) {
                        moveTo(0f, 0f)
                        lineTo(0f, waveHeight * 0.45f)
                        cubicTo(
                            size.width * 0.18f, waveHeight + crestDepth * 0.1f,
                            size.width * 0.82f, waveHeight + crestDepth * 0.1f,
                            size.width, waveHeight * 0.45f
                        )
                        lineTo(size.width, 0f)
                        close()
                    } else {
                        moveTo(0f, waveHeight)
                        lineTo(0f, waveHeight * 0.55f)
                        cubicTo(
                            size.width * 0.18f, -crestDepth * 0.1f,
                            size.width * 0.82f, -crestDepth * 0.1f,
                            size.width, waveHeight * 0.55f
                        )
                        lineTo(size.width, waveHeight)
                        close()
                    }
                }

                onDrawBehind {
                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(colors = gradientColors)
                    )
                }
            }
    ) {
        Text(
            text = text,
            modifier = Modifier
                .align(if (alignToTop) Alignment.TopCenter else Alignment.BottomCenter)
                .padding(top = if (alignToTop) 6.dp else 0.dp, bottom = if (alignToTop) 0.dp else 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f * alpha)
        )
    }
}

private fun consumeBoundaryScroll(
    atTopBoundary: Boolean,
    atBottomBoundary: Boolean,
    available: Offset,
    onBlocked: (EdgeHint) -> Unit
): Offset {
    if (abs(available.y) <= 0.5f) return Offset.Zero

    return when {
        available.y > 0f && atTopBoundary -> {
            onBlocked(EdgeHint.Top)
            Offset(x = 0f, y = available.y)
        }
        available.y < 0f && atBottomBoundary -> {
            onBlocked(EdgeHint.Bottom)
            Offset(x = 0f, y = available.y)
        }
        else -> Offset.Zero
    }
}

private fun consumeBoundaryFling(
    atTopBoundary: Boolean,
    atBottomBoundary: Boolean,
    available: Velocity,
    onBlocked: (EdgeHint) -> Unit
): Velocity {
    if (abs(available.y) <= 120f) return Velocity.Zero

    return when {
        available.y > 0f && atTopBoundary -> {
            onBlocked(EdgeHint.Top)
            Velocity(x = 0f, y = available.y)
        }
        available.y < 0f && atBottomBoundary -> {
            onBlocked(EdgeHint.Bottom)
            Velocity(x = 0f, y = available.y)
        }
        else -> Velocity.Zero
    }
}

@Composable
private fun SimpleScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val layoutInfo = listState.layoutInfo
    val totalItems = layoutInfo.totalItemsCount
    val visibleItems = layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
    if (totalItems <= visibleItems) return

    val thumbFraction = (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(0.12f, 1f)
    val offsetFraction = (listState.firstVisibleItemIndex.toFloat() / totalItems.toFloat())
        .coerceIn(0f, 1f - thumbFraction)

    Box(
        modifier = modifier
            .height(220.dp)
            .padding(end = 2.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            modifier = Modifier
                .size(width = 4.dp, height = 220.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(999.dp)
        ) {}
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = 220.dp * offsetFraction)
                .size(width = 4.dp, height = 220.dp * thumbFraction),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            shape = RoundedCornerShape(999.dp)
        ) {}
    }
}

@Composable
private fun SummaryStat(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryRow(
    entry: LedgerEntry,
    showDelete: Boolean,
    allowDelete: Boolean,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
    onBoundsChange: (Rect?) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, end = 10.dp)
            .onGloballyPositioned { onBoundsChange(it.boundsInRoot()) }
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onLongClick = if (allowDelete) onLongPress else null
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(entry.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = entry.displayDate(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "¥${moneyFormatter.format(entry.amount)}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (showDelete) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(24.dp)
                    .clickable(onClick = onDelete),
                color = Color(0xFFDDE1E4).copy(alpha = 0.88f),
                shape = CircleShape,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "×",
                        color = Color(0xFF51606D),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("还没有记录，先记下第一笔。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FilterEmptyStateCard(title: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text("当前条件下没有明细记录", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BackupPanel(
    recordCount: Int,
    lastBackupLabel: String?,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().animateContentSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("数据管理", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Text("低频功能，默认收起", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onToggleExpanded) {
                    Text(if (expanded) "收起" else "展开")
                }
            }
            if (expanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryStat("当前记录", "$recordCount 笔", Modifier.weight(1f))
                    SummaryStat("备份状态", if (lastBackupLabel.isNullOrBlank()) "未备份数据" else "已导出", Modifier.weight(1f))
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("上次导出位置", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = lastBackupLabel ?: "未备份数据",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onExport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) {
                        Text("导出 JSON")
                    }
                    OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) {
                        Text("导入 JSON")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    var selectedYear by rememberSaveable { mutableStateOf(initialDate.year) }
    var selectedMonth by rememberSaveable { mutableStateOf(initialDate.monthValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalDate.of(selectedYear, selectedMonth, 1)) }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
        title = { Text("选择月份") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallNavButton("<", onClick = { selectedYear -= 1 })
                    Text("${selectedYear}年", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    SmallNavButton(">", onClick = { selectedYear += 1 })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..12).forEach { month ->
                        FilterChip(
                            selected = month == selectedMonth,
                            onClick = { selectedMonth = month },
                            label = { Text("${month}月") }
                        )
                    }
                }
            }
        }
    )
}

private data class ResultMeta(
    val title: String,
    val subtitle: String,
    val summaryLabel: String
)

private fun buildResultMeta(
    quickFilter: QuickFilter,
    appliedFilter: AppliedFilter?,
    matchCount: Int
): ResultMeta {
    return when (quickFilter) {
        QuickFilter.Today -> ResultMeta("今天", displayFilterLabel(checkNotNull(appliedFilter)), "按天")
        QuickFilter.Week -> ResultMeta("本周", displayFilterLabel(checkNotNull(appliedFilter)), "按周")
        QuickFilter.Month -> ResultMeta("本月", displayFilterLabel(checkNotNull(appliedFilter)), "按月")
    }
}

private fun filterEntries(
    entries: List<LedgerEntry>,
    appliedFilter: AppliedFilter
): List<LedgerEntry> {
    val anchorDate = appliedFilter.anchorDate
    return entries.filter { entry ->
        when (appliedFilter.mode) {
            StatsMode.Day -> entry.date == anchorDate
            StatsMode.Week -> entry.date in anchorDate..anchorDate.plusDays(6)
            StatsMode.Month -> entry.date.year == anchorDate.year && entry.date.monthValue == anchorDate.monthValue
        }
    }
}

private fun normalizeAnchorDate(date: LocalDate, mode: StatsMode): LocalDate {
    return when (mode) {
        StatsMode.Day -> date
        StatsMode.Week -> date.startOfWeek()
        StatsMode.Month -> date.withDayOfMonth(1)
    }
}

private fun moveAnchor(date: LocalDate, mode: StatsMode, step: Long): LocalDate {
    return when (mode) {
        StatsMode.Day -> date.plusDays(step)
        StatsMode.Week -> date.startOfWeek().plusWeeks(step)
        StatsMode.Month -> date.withDayOfMonth(1).plusMonths(step)
    }
}

private fun displayDraftLabel(mode: StatsMode, date: LocalDate): String {
    return when (mode) {
        StatsMode.Day -> fullDateFormatter.format(date)
        StatsMode.Week -> displayWeekRange(date.startOfWeek())
        StatsMode.Month -> monthFormatter.format(date)
    }
}

private fun displayFilterLabel(filter: AppliedFilter): String {
    return when (filter.mode) {
        StatsMode.Day -> fullDateFormatter.format(filter.anchorDate)
        StatsMode.Week -> displayWeekRange(filter.anchorDate.startOfWeek())
        StatsMode.Month -> monthFormatter.format(filter.anchorDate)
    }
}

private fun emptyStateText(mode: StatsMode): String {
    return when (mode) {
        StatsMode.Day -> "这一天还没有记录"
        StatsMode.Week -> "这一周还没有记录"
        StatsMode.Month -> "这个月还没有记录"
    }
}

private fun displayWeekRange(date: LocalDate): String {
    val start = date.startOfWeek()
    val end = start.plusDays(6)
    return "${weekRangeFormatter.format(start)} - ${weekRangeFormatter.format(end)}"
}

private fun LocalDate.startOfWeek(): LocalDate =
    with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

