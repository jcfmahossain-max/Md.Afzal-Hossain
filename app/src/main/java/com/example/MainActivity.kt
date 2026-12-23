package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.AppDatabase
import com.example.data.model.WorkerSummary
import com.example.data.repository.LedgerRepository
import com.example.ui.components.AddDateDialog
import com.example.ui.components.CellEditDialog
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.WorkerEditorDialog
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.SheetScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.screens.WorkersScreen
import com.example.ui.theme.SksLalpurTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.LedgerUiState
import com.example.ui.viewmodel.LedgerViewModel
import com.example.util.BengaliFormat
import com.example.util.ExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = LedgerRepository(db.ledgerDao())

        setContent {
            SksLalpurTheme {
                val vm: LedgerViewModel = viewModel(
                    factory = LedgerViewModel.Factory(repository),
                )
                SksLalpurApp(viewModel = vm)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val destinations = listOf(
    NavDestination(AppTab.SUMMARY, R.string.nav_summary, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_summary"),
    NavDestination(AppTab.SHEET, R.string.nav_sheet, Icons.Rounded.GridOn, Icons.Outlined.GridOn, "nav_sheet"),
    NavDestination(AppTab.WORKERS, R.string.nav_workers, Icons.Rounded.Group, Icons.Outlined.Group, "nav_workers"),
    NavDestination(AppTab.BACKUP, R.string.nav_backup, Icons.Rounded.CloudUpload, Icons.Outlined.CloudUpload, "nav_backup"),
)

@Composable
private fun SksLalpurApp(viewModel: LedgerViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeCellEdit by viewModel.activeCellEdit.collectAsStateWithLifecycle()

    // Dialog states
    var showAddWorker by remember { mutableStateOf(false) }
    var editingWorker by remember { mutableStateOf<WorkerSummary?>(null) }
    var deletingWorker by remember { mutableStateOf<WorkerSummary?>(null) }
    var showAddDate by remember { mutableStateOf(false) }
    var deletingDateIso by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back gesture from secondary tabs returns to Summary
    BackHandler(enabled = selectedTab != AppTab.SUMMARY) {
        viewModel.selectTab(AppTab.SUMMARY)
    }

    // Storage Access Framework launchers (zero broad storage permissions needed)
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val snap = viewModel.currentSnapshot() ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(ExportHelper.buildCsv(snap).toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                viewModel.notifyMessage(
                    if (ok) "Excel/CSV ফাইল সংরক্ষিত হয়েছে" else "CSV সংরক্ষণ করা যায়নি"
                )
            }
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val snap = viewModel.currentSnapshot() ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(ExportHelper.buildBackupJson(snap).toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                viewModel.notifyMessage(
                    if (ok) "ব্যাকআপ JSON ফাইল সংরক্ষিত হয়েছে" else "ব্যাকআপ সংরক্ষণ করা যায়নি"
                )
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (text != null) {
                    viewModel.restoreBackupJson(text)
                } else {
                    viewModel.notifyMessage("ফাইলটি পড়া যায়নি")
                }
            }
        }
    }

    // Active Modal Dialogs
    activeCellEdit?.let { edit ->
        CellEditDialog(
            cellEdit = edit,
            onDismiss = viewModel::dismissCellEdit,
            onSave = { raw -> viewModel.saveCellEdit(edit.workerId, edit.dateIso, raw) },
        )
    }

    if (showAddWorker) {
        WorkerEditorDialog(
            isEditing = false,
            onDismiss = { showAddWorker = false },
            onConfirm = { name, opening ->
                viewModel.addWorker(name, opening)
                showAddWorker = false
            },
        )
    }

    editingWorker?.let { worker ->
        WorkerEditorDialog(
            initialName = worker.name,
            initialOpening = worker.opening,
            isEditing = true,
            onDismiss = { editingWorker = null },
            onConfirm = { name, opening ->
                viewModel.updateWorker(worker.id, name, opening)
                editingWorker = null
            },
        )
    }

    deletingWorker?.let { worker ->
        ConfirmDangerDialog(
            title = "কর্মী মুছে ফেলবেন?",
            message = "${worker.name}-এর সব আদায়ের তথ্য স্থায়ীভাবে মুছে যাবে।",
            confirmText = stringResource(R.string.action_delete),
            onDismiss = { deletingWorker = null },
            onConfirm = { viewModel.deleteWorker(worker.id, worker.name) },
        )
    }

    if (showAddDate) {
        AddDateDialog(
            onDismiss = { showAddDate = false },
            onAddFromText = { raw -> viewModel.addDateFromUserText(raw) },
            onAddFromIso = { iso -> viewModel.addDateFromIso(iso) },
        )
    }

    deletingDateIso?.let { dateIso ->
        val displayDate = BengaliFormat.formatDateDisplay(dateIso)
        ConfirmDangerDialog(
            title = "তারিখের কলাম বাদ দেবেন?",
            message = "$displayDate তারিখের কলাম এবং ঐ দিনের সব আদায়ের হিসাব বাদ দেওয়া হবে।",
            confirmText = "বাদ দিন",
            onDismiss = { deletingDateIso = null },
            onConfirm = { viewModel.deleteDate(dateIso) },
        )
    }

    if (showResetConfirm) {
        ConfirmDangerDialog(
            title = "সব তথ্য মুছুন?",
            message = "সব সংরক্ষিত তথ্য মুছে প্রাথমিক ৫ জন কর্মী ও তারিখে নতুন করে শুরু হবে।",
            confirmText = "হ্যাঁ, মুছুন",
            onDismiss = { showResetConfirm = false },
            onConfirm = viewModel::resetAllData,
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag),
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
                    NavigationRail(modifier = Modifier.statusBarsPadding()) {
                        destinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("${dest.testTag}_rail"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = uiState) {
                        is LedgerUiState.Loading -> {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        }
                        is LedgerUiState.Ready -> {
                            val snapshot = state.snapshot
                            val triggerPrint: () -> Unit = {
                                runCatching {
                                    ExportHelper.printReport(context, snapshot)
                                }.onFailure {
                                    viewModel.notifyMessage("প্রিন্ট সেবা চালু করা যায়নি")
                                }
                            }
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(durationMillis = 180),
                                label = "tab_fade",
                            ) { tab ->
                                when (tab) {
                                    AppTab.SUMMARY -> SummaryScreen(
                                        snapshot = snapshot,
                                        onAddWorkerClick = { showAddWorker = true },
                                        onAddDateClick = { showAddDate = true },
                                        onOpenSheetClick = { viewModel.selectTab(AppTab.SHEET) },
                                        onOpenWorkersClick = { viewModel.selectTab(AppTab.WORKERS) },
                                        onPrintPdfClick = triggerPrint,
                                        onWorkerClick = { worker ->
                                            val latestDate = snapshot.dates.lastOrNull()
                                            if (latestDate != null) {
                                                viewModel.openCellEdit(
                                                    worker.id,
                                                    worker.name,
                                                    latestDate,
                                                    worker.amountOn(latestDate),
                                                )
                                            } else {
                                                editingWorker = worker
                                            }
                                        },
                                    )
                                    AppTab.SHEET -> SheetScreen(
                                        snapshot = snapshot,
                                        onAddWorkerClick = { showAddWorker = true },
                                        onAddDateClick = { showAddDate = true },
                                        onEditWorkerClick = { editingWorker = it },
                                        onDeleteWorkerClick = { deletingWorker = it },
                                        onDeleteDateClick = { deletingDateIso = it },
                                        onCellClick = { worker, dateIso ->
                                            viewModel.openCellEdit(
                                                worker.id,
                                                worker.name,
                                                dateIso,
                                                worker.amountOn(dateIso),
                                            )
                                        },
                                    )
                                    AppTab.WORKERS -> WorkersScreen(
                                        snapshot = snapshot,
                                        onAddWorkerClick = { showAddWorker = true },
                                        onAddDateClick = { showAddDate = true },
                                        onEditWorkerClick = { editingWorker = it },
                                        onDeleteWorkerClick = { deletingWorker = it },
                                        onQuickCollectClick = { worker, dateIso ->
                                            viewModel.openCellEdit(
                                                worker.id,
                                                worker.name,
                                                dateIso,
                                                worker.amountOn(dateIso),
                                            )
                                        },
                                    )
                                    AppTab.BACKUP -> BackupScreen(
                                        snapshot = snapshot,
                                        onSaveMeta = viewModel::updateReportMeta,
                                        onAddDateClick = { showAddDate = true },
                                        onDeleteDateClick = { deletingDateIso = it },
                                        onExportCsvClick = {
                                            exportCsvLauncher.launch("SKS_Lalpur_Bokeya_Report.csv")
                                        },
                                        onShareCsvClick = {
                                            runCatching {
                                                ExportHelper.shareCsv(context, snapshot)
                                            }.onFailure {
                                                viewModel.notifyMessage("CSV শেয়ার করা যায়নি")
                                            }
                                        },
                                        onPrintPdfClick = triggerPrint,
                                        onBackupJsonClick = {
                                            backupJsonLauncher.launch("SKS_Lalpur_Backup.json")
                                        },
                                        onRestoreJsonClick = {
                                            restoreJsonLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                                        },
                                        onResetAllClick = { showResetConfirm = true },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
