package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppStrings
import com.example.data.AppTab
import com.example.data.ChartScope
import com.example.data.DailyMarketGroup
import com.example.data.HisabConstants
import com.example.data.SavedChartRecord
import com.example.data.SharedLedgerRepository
import com.example.data.SlipRecord
import com.example.data.formatAmount
import com.example.ui.HisabUiState
import com.example.ui.HisabViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.ChartScreen
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.DayDetailsBottomSheet
import com.example.ui.screens.FriendSlipsScreen
import com.example.ui.screens.FriendsBottomSheet
import com.example.ui.screens.FullChartBottomSheet
import com.example.ui.screens.HisabScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SlipScreen
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.TotalHisabTheme
import com.example.util.ChartImageRenderer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TotalHisabTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            val uid = user.uid
            val displayName = remember(user.uid, user.displayName, user.email) {
                user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: "Friend"
            }
            val viewModel: HisabViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        val repo = SharedLedgerRepository(db)
                        HisabViewModel(
                            appContext = app,
                            currentUserId = uid,
                            userDisplayName = displayName,
                            sharedRepo = repo,
                        )
                    }
                },
            )
            TotalHisabApp(viewModel = viewModel)
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private sealed interface ConfirmDialogState {
    data class DeleteSlip(val slip: SlipRecord) : ConfirmDialogState
    data class DeleteDay(val group: DailyMarketGroup) : ConfirmDialogState
    data class DeleteSavedChart(val chartId: Long, val title: String) : ConfirmDialogState
    data object ClearTodayMarket : ConfirmDialogState
}

@Composable
private fun TotalHisabApp(viewModel: HisabViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = AppStrings.of(state.lang)
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmDialog by remember { mutableStateOf<ConfirmDialogState?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle back button gracefully across tabs & modals
    BackHandler(
        enabled = state.showFriendsSheet ||
            state.activeChartPreview != null ||
            state.selectedDayKey != null ||
            state.currentTab != AppTab.HISAB,
    ) {
        when {
            state.showFriendsSheet -> viewModel.closeFriendsSheet()
            state.activeChartPreview != null -> viewModel.closeFullChart()
            state.selectedDayKey != null -> viewModel.closeDayDetails()
            else -> viewModel.selectTab(AppTab.HISAB)
        }
    }

    val destinations = if (state.isFriendMode) {
        listOf(
            NavDestination(AppTab.HISAB, strings.navPost, Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_hisab"),
            NavDestination(AppTab.SLIP, strings.navMySlips, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_slip"),
        )
    } else {
        listOf(
            NavDestination(AppTab.HISAB, strings.navHisab, Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_hisab"),
            NavDestination(AppTab.CHART, strings.navChart, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_chart"),
            NavDestination(AppTab.SLIP, strings.navSlip, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_slip"),
            NavDestination(AppTab.CONTROL, strings.navControl, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_control"),
            NavDestination(AppTab.HISTORY, strings.navHistory, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
        )
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Total Hisab", text))
        viewModel.showToast(strings.copied)
    }

    fun pasteAndSave() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (text.isBlank()) {
            viewModel.showToast(strings.clipboardEmpty)
        } else {
            viewModel.updateInput(text)
            viewModel.calculateAndSave(text)
        }
    }

    fun exportChart(
        title: String,
        subtitle: String,
        map1: Map<String, Int>,
        map2: Map<String, Int>,
        map3: Map<String, Int>,
        totalVal: Int,
        loadVal: Int,
        fileName: String,
        share: Boolean,
    ) {
        scope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                ChartImageRenderer.renderFullChartBitmap(
                    title = title,
                    subtitle = subtitle,
                    map1 = map1,
                    map2 = map2,
                    map3 = map3,
                    totalVal = totalVal,
                    loadingVal = loadVal,
                    lang = state.lang,
                    unit = state.unit,
                )
            }
            if (share) {
                val caption = buildString {
                    appendLine(title)
                    appendLine(subtitle)
                    appendLine("${strings.short1}: ${formatAmount(map1.values.sum(), state.unit)} | ${strings.short2}: ${formatAmount(map2.values.sum(), state.unit)} | ${strings.short3}: ${formatAmount(map3.values.sum(), state.unit)}")
                    append("${strings.loading}: ${formatAmount(loadVal, state.unit)}")
                    if (totalVal != loadVal) {
                        append("\n${strings.total}: ${formatAmount(totalVal, state.unit)}")
                    }
                }
                val ok = ChartImageRenderer.sharePng(context, bitmap, fileName, caption)
                if (!ok) viewModel.showToast(strings.pngFailed)
            } else {
                val saved = withContext(Dispatchers.IO) {
                    ChartImageRenderer.savePngToGallery(context, bitmap, fileName)
                }
                viewModel.showToast(if (saved) strings.pngSaved else strings.pngFailed)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = state.currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = LedgerTheme.colors.mintHighlight,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        destinations.forEach { dest ->
                            val selected = state.currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = LedgerTheme.colors.mintHighlight,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }

                // Centered fluid max-width container for tablets/foldables
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier.widthIn(max = 600.dp)
                    TabContent(
                        state = state,
                        modifier = contentModifier,
                        onToggleLang = viewModel::toggleLanguage,
                        onToggleUnit = viewModel::toggleUnit,
                        onSelectMarket = viewModel::selectMarket,
                        onSelectSession = viewModel::selectSession,
                        onInputChange = viewModel::updateInput,
                        onCalculateSave = { viewModel.calculateAndSave() },
                        onPasteAndSave = ::pasteAndSave,
                        onClearBox = viewModel::clearInput,
                        onTryExample = { viewModel.updateInput("2.5034567.50") },
                        onOpenFullChart = { viewModel.selectTab(AppTab.CHART) },
                        onOpenFriends = viewModel::openFriendsSheet,
                        onSelectChartScope = viewModel::setChartScope,
                        onSelectChartTab = viewModel::setChartTab,
                        onSelectPannaFilter = viewModel::setPannaFilter,
                        onSaveActiveChartPermanently = {
                            viewModel.saveChartSnapshot(viewModel.buildActiveChartTabSnapshot())
                        },
                        onDownloadActiveChart = {
                            val snap = viewModel.buildActiveChartTabSnapshot()
                            val m = HisabConstants.marketLabel(snap.market, state.lang)
                            val scopeLbl = if (snap.sessionScope == "OPEN_CLOSE") strings.openToClose else HisabConstants.sessionLabel(snap.sessionScope, state.lang)
                            exportChart(
                                title = snap.title,
                                subtitle = "${snap.dateISO} • ${strings.chart1Tab} + ${strings.chart2Tab} + ${strings.chart3Tab}",
                                map1 = snap.map1,
                                map2 = snap.map2,
                                map3 = snap.map3,
                                totalVal = snap.total,
                                loadVal = snap.lTot,
                                fileName = "${m}_${scopeLbl}_chart_${snap.dateISO}.png",
                                share = false,
                            )
                        },
                        onShareActiveChart = {
                            val snap = viewModel.buildActiveChartTabSnapshot()
                            val m = HisabConstants.marketLabel(snap.market, state.lang)
                            val scopeLbl = if (snap.sessionScope == "OPEN_CLOSE") strings.openToClose else HisabConstants.sessionLabel(snap.sessionScope, state.lang)
                            exportChart(
                                title = snap.title,
                                subtitle = "${snap.dateISO} • ${strings.chart1Tab} + ${strings.chart2Tab} + ${strings.chart3Tab}",
                                map1 = snap.map1,
                                map2 = snap.map2,
                                map3 = snap.map3,
                                totalVal = snap.total,
                                loadVal = snap.lTot,
                                fileName = "${m}_${scopeLbl}_chart_${snap.dateISO}.png",
                                share = true,
                            )
                        },
                        onSetSlipViewMode = viewModel::setSlipViewMode,
                        onSetSlipFormat = viewModel::setSlipFormat,
                        onSetSlipMarketFilter = viewModel::setSlipMarketFilter,
                        onSetSlipSessionFilter = viewModel::setSlipSessionFilter,
                        onSetSlipDateFilter = viewModel::setSlipDateFilter,
                        onOpenSlipFullChart = viewModel::openFullChartForMarketDate,
                        onCopyText = ::copyToClipboard,
                        onCopyAllSlips = {
                            if (state.slipCards.isEmpty()) {
                                viewModel.showToast(strings.noSlips)
                            } else {
                                copyToClipboard(state.slipCards.joinToString("\n\n====================\n\n") { it.text })
                            }
                        },
                        onSetHistoryViewMode = viewModel::setHistoryViewMode,
                        onSetHistoryMarketFilter = viewModel::setHistoryMarketFilter,
                        onSetHistoryDateFilter = viewModel::setHistoryDateFilter,
                        onRequestClearTodayMarket = { confirmDialog = ConfirmDialogState.ClearTodayMarket },
                        onOpenDayDetails = { viewModel.openDayDetails(it.key) },
                        onOpenDayChart = viewModel::openFullChartForDay,
                        onRequestDeleteDay = { confirmDialog = ConfirmDialogState.DeleteDay(it) },
                        onOpenSavedChart = viewModel::openSavedChart,
                        onRequestDeleteSavedChart = { sc ->
                            val m = HisabConstants.marketLabel(sc.market, state.lang)
                            confirmDialog = ConfirmDialogState.DeleteSavedChart(sc.id, "$m (${sc.dateISO})")
                        },
                        onToggleTotal = viewModel::toggleInTotal,
                        onToggleLoading = viewModel::toggleInLoading,
                        onOpenControl = { viewModel.selectTab(AppTab.CONTROL) },
                        onSetControlMarketFilter = viewModel::setControlMarketFilter,
                        onSetControlSessionFilter = viewModel::setControlSessionFilter,
                        onSetControlDateFilter = viewModel::setControlDateFilter,
                        onSetControlStatusFilter = viewModel::setControlStatusFilter,
                        onAllControlTotalOn = { viewModel.setAllControlInTotal(true) },
                        onAllControlLoadOn = { viewModel.setAllControlInLoading(true) },
                        onLockSlip = viewModel::loadSlipMarket,
                        onCopySlip = { copyToClipboard(viewModel.formatSingleSlipCopy(it)) },
                        onRequestDeleteSlip = { confirmDialog = ConfirmDialogState.DeleteSlip(it) },
                    )
                }
            }
        }
    }

    // Full-day detail modal sheet
    val openGroup = state.selectedDayGroup
    if (openGroup != null) {
        DayDetailsBottomSheet(
            group = openGroup,
            lang = state.lang,
            unit = state.unit,
            onDismiss = viewModel::closeDayDetails,
            onOpenFullChart = { viewModel.openFullChartForDay(openGroup) },
            onSaveChartPermanently = { viewModel.saveDayChart(openGroup) },
            onDownloadChart = {
                val m = HisabConstants.marketLabel(openGroup.market, state.lang)
                exportChart(
                    title = "$m — ${strings.openToClose} ${strings.chart}",
                    subtitle = "${openGroup.dateISO} • ${HisabConstants.sessionLabel("ओपन", state.lang)}:${formatAmount(openGroup.openTotal, state.unit)} | ${HisabConstants.sessionLabel("क्लोज़", state.lang)}:${formatAmount(openGroup.closeTotal, state.unit)} | ${HisabConstants.sessionLabel("जोड़ी/फुल", state.lang)}:${formatAmount(openGroup.jodiFullTotal, state.unit)}",
                    map1 = openGroup.map1,
                    map2 = openGroup.map2,
                    map3 = openGroup.map3,
                    totalVal = openGroup.total,
                    loadVal = openGroup.lTot,
                    fileName = "${m}_full_chart_${openGroup.dateISO}.png",
                    share = false,
                )
            },
            onShareWhatsApp = {
                val m = HisabConstants.marketLabel(openGroup.market, state.lang)
                exportChart(
                    title = "$m — ${strings.openToClose} ${strings.chart}",
                    subtitle = "${openGroup.dateISO} • ${HisabConstants.sessionLabel("ओपन", state.lang)}:${formatAmount(openGroup.openTotal, state.unit)} | ${HisabConstants.sessionLabel("क्लोज़", state.lang)}:${formatAmount(openGroup.closeTotal, state.unit)} | ${HisabConstants.sessionLabel("जोड़ी/फुल", state.lang)}:${formatAmount(openGroup.jodiFullTotal, state.unit)}",
                    map1 = openGroup.map1,
                    map2 = openGroup.map2,
                    map3 = openGroup.map3,
                    totalVal = openGroup.total,
                    loadVal = openGroup.lTot,
                    fileName = "${m}_full_chart_${openGroup.dateISO}.png",
                    share = true,
                )
            },
            onOpenControl = {
                viewModel.closeDayDetails()
                viewModel.selectTab(AppTab.CONTROL)
            },
            onCopySlip = { copyToClipboard(viewModel.formatSingleSlipCopy(it)) },
            onRequestDeleteSlip = { confirmDialog = ConfirmDialogState.DeleteSlip(it) },
        )
    }

    // Full Open-to-Close / Saved Chart visual bottom sheet
    val chartSnapshot = state.activeChartPreview
    if (chartSnapshot != null) {
        val m = HisabConstants.marketLabel(chartSnapshot.market, state.lang)
        val sub = if (chartSnapshot.sessionScope == "OPEN_CLOSE") {
            "${chartSnapshot.dateISO} • ${HisabConstants.sessionLabel("ओपन", state.lang)}:${formatAmount(chartSnapshot.openTotal, state.unit)} | ${HisabConstants.sessionLabel("क्लोज़", state.lang)}:${formatAmount(chartSnapshot.closeTotal, state.unit)} | ${HisabConstants.sessionLabel("जोड़ी/फुल", state.lang)}:${formatAmount(chartSnapshot.jodiFullTotal, state.unit)}"
        } else {
            "${chartSnapshot.dateISO} • ${strings.chart1Tab} + ${strings.chart2Tab} + ${strings.chart3Tab}"
        }
        FullChartBottomSheet(
            snapshot = chartSnapshot,
            lang = state.lang,
            unit = state.unit,
            onDismiss = viewModel::closeFullChart,
            onSavePermanently = { viewModel.saveChartSnapshot(chartSnapshot) },
            onDeleteSavedChart = chartSnapshot.savedChartId?.let { id ->
                {
                    confirmDialog = ConfirmDialogState.DeleteSavedChart(id, "$m (${chartSnapshot.dateISO})")
                }
            },
            onDownloadPng = {
                exportChart(
                    title = chartSnapshot.title,
                    subtitle = sub,
                    map1 = chartSnapshot.map1,
                    map2 = chartSnapshot.map2,
                    map3 = chartSnapshot.map3,
                    totalVal = chartSnapshot.total,
                    loadVal = chartSnapshot.lTot,
                    fileName = "${m}_full_chart_${chartSnapshot.dateISO}.png",
                    share = false,
                )
            },
            onShareWhatsApp = {
                exportChart(
                    title = chartSnapshot.title,
                    subtitle = sub,
                    map1 = chartSnapshot.map1,
                    map2 = chartSnapshot.map2,
                    map3 = chartSnapshot.map3,
                    totalVal = chartSnapshot.total,
                    loadVal = chartSnapshot.lTot,
                    fileName = "${m}_full_chart_${chartSnapshot.dateISO}.png",
                    share = true,
                )
            },
        )
    }

    // Friends & Shared Group bottom sheet
    if (state.showFriendsSheet) {
        FriendsBottomSheet(
            state = state,
            onDismiss = viewModel::closeFriendsSheet,
            onSelectLedger = viewModel::selectLedger,
            onCreateGroup = viewModel::createFriendGroup,
            onJoinGroup = viewModel::joinFriendGroup,
            onLeaveGroup = viewModel::leaveGroup,
            onRemoveMember = viewModel::removeMember,
            onCopyCode = ::copyToClipboard,
            onSignOut = {
                viewModel.closeFriendsSheet()
                signOut(credentialManager, scope)
            },
        )
    }

    // Confirmation dialogs
    when (val dlg = confirmDialog) {
        is ConfirmDialogState.DeleteSlip -> {
            val m = HisabConstants.marketLabel(dlg.slip.market, state.lang)
            val s = HisabConstants.sessionLabel(dlg.slip.session.ifBlank { "ओपन" }, state.lang)
            AlertDialog(
                onDismissRequest = { confirmDialog = null },
                title = { Text(strings.confirmDeleteTitle) },
                text = { Text("$m $s (${formatAmount(dlg.slip.total, state.unit)}) - ${strings.delete}?") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteSlip(dlg.slip)
                        confirmDialog = null
                    }) {
                        Text(strings.delete, color = LedgerTheme.colors.dangerText)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDialog = null }) {
                        Text(strings.cancel)
                    }
                },
            )
        }
        is ConfirmDialogState.DeleteDay -> {
            val m = HisabConstants.marketLabel(dlg.group.market, state.lang)
            AlertDialog(
                onDismissRequest = { confirmDialog = null },
                title = { Text(strings.confirmDeleteTitle) },
                text = { Text("$m (${dlg.group.dateISO}) - ${strings.delete}?") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteDay(dlg.group)
                        confirmDialog = null
                    }) {
                        Text(strings.delete, color = LedgerTheme.colors.dangerText)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDialog = null }) {
                        Text(strings.cancel)
                    }
                },
            )
        }
        is ConfirmDialogState.DeleteSavedChart -> {
            AlertDialog(
                onDismissRequest = { confirmDialog = null },
                title = { Text(dlg.title) },
                text = { Text(strings.confirmDeleteSavedChart) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteSavedChart(dlg.chartId)
                        confirmDialog = null
                    }) {
                        Text(strings.delete, color = LedgerTheme.colors.dangerText)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDialog = null }) {
                        Text(strings.cancel)
                    }
                },
            )
        }
        ConfirmDialogState.ClearTodayMarket -> {
            val m = HisabConstants.marketLabel(state.lockedMarket, state.lang)
            val s = HisabConstants.sessionLabel(state.lockedSession, state.lang)
            AlertDialog(
                onDismissRequest = { confirmDialog = null },
                title = { Text("$m $s") },
                text = { Text(strings.clearMarketConfirm) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.clearTodayActiveMarket()
                        confirmDialog = null
                    }) {
                        Text(strings.delete, color = LedgerTheme.colors.dangerText)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDialog = null }) {
                        Text(strings.cancel)
                    }
                },
            )
        }
        null -> Unit
    }
}

@Composable
private fun TabContent(
    state: HisabUiState,
    modifier: Modifier,
    onToggleLang: () -> Unit,
    onToggleUnit: () -> Unit,
    onSelectMarket: (String) -> Unit,
    onSelectSession: (String) -> Unit,
    onInputChange: (String) -> Unit,
    onCalculateSave: () -> Unit,
    onPasteAndSave: () -> Unit,
    onClearBox: () -> Unit,
    onTryExample: () -> Unit,
    onOpenFullChart: () -> Unit,
    onOpenFriends: () -> Unit,
    onSelectChartScope: (ChartScope) -> Unit,
    onSelectChartTab: (com.example.data.ChartTab) -> Unit,
    onSelectPannaFilter: (com.example.data.PannaFilter) -> Unit,
    onSaveActiveChartPermanently: () -> Unit,
    onDownloadActiveChart: () -> Unit,
    onShareActiveChart: () -> Unit,
    onSetSlipViewMode: (com.example.data.SlipViewMode) -> Unit,
    onSetSlipFormat: (com.example.data.SlipFormat) -> Unit,
    onSetSlipMarketFilter: (String) -> Unit,
    onSetSlipSessionFilter: (String) -> Unit,
    onSetSlipDateFilter: (String) -> Unit,
    onOpenSlipFullChart: (market: String, dateISO: String) -> Unit,
    onCopyText: (String) -> Unit,
    onCopyAllSlips: () -> Unit,
    onSetHistoryViewMode: (com.example.data.HistoryViewMode) -> Unit,
    onSetHistoryMarketFilter: (String) -> Unit,
    onSetHistoryDateFilter: (String) -> Unit,
    onRequestClearTodayMarket: () -> Unit,
    onOpenDayDetails: (DailyMarketGroup) -> Unit,
    onOpenDayChart: (DailyMarketGroup) -> Unit,
    onRequestDeleteDay: (DailyMarketGroup) -> Unit,
    onOpenSavedChart: (SavedChartRecord) -> Unit,
    onRequestDeleteSavedChart: (SavedChartRecord) -> Unit,
    onToggleTotal: (SlipRecord) -> Unit,
    onToggleLoading: (SlipRecord) -> Unit,
    onOpenControl: () -> Unit,
    onSetControlMarketFilter: (String) -> Unit,
    onSetControlSessionFilter: (String) -> Unit,
    onSetControlDateFilter: (String) -> Unit,
    onSetControlStatusFilter: (com.example.data.ControlStatusFilter) -> Unit,
    onAllControlTotalOn: () -> Unit,
    onAllControlLoadOn: () -> Unit,
    onLockSlip: (SlipRecord) -> Unit,
    onCopySlip: (SlipRecord) -> Unit,
    onRequestDeleteSlip: (SlipRecord) -> Unit,
) {
    when (state.currentTab) {
        AppTab.HISAB -> HisabScreen(
            state = state,
            onToggleLang = onToggleLang,
            onToggleUnit = onToggleUnit,
            onSelectMarket = onSelectMarket,
            onSelectSession = onSelectSession,
            onInputChange = onInputChange,
            onCalculateSave = onCalculateSave,
            onPasteAndSave = onPasteAndSave,
            onClearBox = onClearBox,
            onTryExample = onTryExample,
            onOpenFullChart = onOpenFullChart,
            onOpenFriends = onOpenFriends,
            modifier = modifier,
        )
        AppTab.CHART -> ChartScreen(
            state = state,
            onSelectChartScope = onSelectChartScope,
            onSelectChartTab = onSelectChartTab,
            onSelectPannaFilter = onSelectPannaFilter,
            onSaveChartPermanently = onSaveActiveChartPermanently,
            onDownloadPng = onDownloadActiveChart,
            onShareWhatsApp = onShareActiveChart,
            modifier = modifier,
        )
        AppTab.SLIP -> if (state.isFriendMode) {
            FriendSlipsScreen(
                state = state,
                onCopySlip = onCopySlip,
                onRequestDeleteSlip = onRequestDeleteSlip,
                modifier = modifier,
            )
        } else {
            SlipScreen(
                state = state,
                onSetViewMode = onSetSlipViewMode,
                onSetFormat = onSetSlipFormat,
                onSetMarketFilter = onSetSlipMarketFilter,
                onSetSessionFilter = onSetSlipSessionFilter,
                onSetDateFilter = onSetSlipDateFilter,
                onCopySlip = onCopyText,
                onCopyAll = onCopyAllSlips,
                onOpenFullChart = onOpenSlipFullChart,
                modifier = modifier,
            )
        }
        AppTab.CONTROL -> ControlScreen(
            state = state,
            onSetMarketFilter = onSetControlMarketFilter,
            onSetSessionFilter = onSetControlSessionFilter,
            onSetDateFilter = onSetControlDateFilter,
            onSetStatusFilter = onSetControlStatusFilter,
            onToggleTotal = onToggleTotal,
            onToggleLoading = onToggleLoading,
            onAllTotalOn = onAllControlTotalOn,
            onAllLoadOn = onAllControlLoadOn,
            modifier = modifier,
        )
        AppTab.HISTORY -> HistoryScreen(
            state = state,
            onSetViewMode = onSetHistoryViewMode,
            onSetMarketFilter = onSetHistoryMarketFilter,
            onSetDateFilter = onSetHistoryDateFilter,
            onRequestClearTodayMarket = onRequestClearTodayMarket,
            onOpenDayDetails = onOpenDayDetails,
            onOpenDayChart = onOpenDayChart,
            onRequestDeleteDay = onRequestDeleteDay,
            onOpenSavedChart = onOpenSavedChart,
            onRequestDeleteSavedChart = onRequestDeleteSavedChart,
            onOpenControl = onOpenControl,
            onLockSlip = onLockSlip,
            onCopySlip = onCopySlip,
            onRequestDeleteSlip = onRequestDeleteSlip,
            modifier = modifier,
        )
    }
}
