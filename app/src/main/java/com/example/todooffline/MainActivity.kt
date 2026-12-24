@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.todooffline

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Task
import com.example.todooffline.ui.ArchiveScreen
import com.example.todooffline.ui.CalendarScreen
import com.example.todooffline.ui.GlassBackground
import com.example.todooffline.ui.HomeScreen
import com.example.todooffline.ui.SettingsScreen
import com.example.todooffline.ui.TaskDialog
import com.example.todooffline.ui.localDayStart
import com.example.todooffline.ui.theme.GreenAccent
import com.example.todooffline.ui.theme.GreenDeep
import com.example.todooffline.ui.theme.GlassWhite
import com.example.todooffline.ui.theme.TodoOfflineTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.glance.appwidget.updateAll
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val sharedPayload = mutableStateOf<Pair<String, String>?>(null)
    private val quickAddRequested = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureShareIntent(intent)
        registerQuickAddShortcut()
        setContent {
            val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
            var themeMode by remember {
                mutableStateOf(prefs.getString("theme_mode", "system") ?: "system")
            }
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val isDark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }

            val view = LocalView.current
            SideEffect {
                val window = (view.context as Activity).window
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            TodoOfflineTheme(darkTheme = isDark) {
                GlassBackground {
                    AppRoot(
                        themeMode = themeMode,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            prefs.edit().putString("theme_mode", mode).apply()
                            kotlinx.coroutines.MainScope().launch {
                                try {
                                    com.example.todooffline.widget.TodoWidget()
                                        .updateAll(this@MainActivity)
                                } catch (_: Exception) {
                                }
                            }
                        },
                        sharedTitle = sharedPayload.value?.first,
                        sharedNotes = sharedPayload.value?.second,
                        onSharedConsumed = { sharedPayload.value = null },
                        quickAdd = quickAddRequested.value,
                        onQuickAddConsumed = { quickAddRequested.value = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureShareIntent(intent)
        if (intent.action == ACTION_QUICK_ADD) {
            quickAddRequested.value = true
        }
    }

    private fun captureShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (text.isNotEmpty()) {
                val lines = text.lines()
                val title = lines.first().trim().take(120)
                val notes = lines.drop(1).joinToString("\n").trim()
                sharedPayload.value = title to notes
            }
        }
        if (intent?.action == ACTION_QUICK_ADD) {
            quickAddRequested.value = true
        }
    }

    private fun registerQuickAddShortcut() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val shortcutManager =
                    getSystemService(android.content.pm.ShortcutManager::class.java)
                val shortcut = android.content.pm.ShortcutInfo.Builder(this, "quick_add")
                    .setShortLabel("Tambah Tugas")
                    .setLongLabel("Tambah tugas baru")
                    .setIcon(
                        android.graphics.drawable.Icon.createWithResource(
                            this, R.drawable.ic_launcher_foreground
                        )
                    )
                    .setIntent(
                        Intent(this, MainActivity::class.java).setAction(ACTION_QUICK_ADD)
                    )
                    .build()
                shortcutManager.dynamicShortcuts = listOf(shortcut)
            } catch (e: Exception) {
            }
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.example.todooffline.QUICK_ADD"
    }
}

private class Tab(val label: String, val icon: ImageVector)

private enum class SortMode(val label: String) {
    NEWEST("Terbaru"),
    DATE("Tanggal"),
    TITLE("Judul"),
    DIFFICULTY("Kesulitan")
}

@Composable
fun AppRoot(
    viewModel: TaskViewModel = viewModel(),
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
    sharedTitle: String? = null,
    sharedNotes: String? = null,
    onSharedConsumed: () -> Unit = {},
    quickAdd: Boolean = false,
    onQuickAddConsumed: () -> Unit = {}
) {
    val tasks by viewModel.tasks.collectAsState()
    val allSubtasks by viewModel.subtasks.collectAsState()
    val streak by viewModel.streak.collectAsState()
    val context = LocalContext.current
    val isDark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    LaunchedEffect(Unit) {
        viewModel.onAppOpen()
    }

    // --- Onboarding izin saat pertama buka ---
    val settingsPrefs = remember {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    var showOnboarding by remember {
        mutableStateOf(!settingsPrefs.getBoolean("onboarding_done", false))
    }

    fun finishOnboarding() {
        settingsPrefs.edit().putBoolean("onboarding_done", true).apply()
        showOnboarding = false
    }

    fun openBatteryAndFinish() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e2: Exception) {
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                try {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                } catch (e: Exception) {
                }
            }
        }
        finishOnboarding()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { openBatteryAndFinish() }

    // --- Search & sort ---
    val searchActive = remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(SortMode.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }

    val displayTasks = remember(tasks, searchQuery, sortMode) {
        var list = tasks
        if (searchQuery.isNotBlank()) {
            list = list.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.notes.contains(searchQuery, ignoreCase = true)
            }
        }
        when (sortMode) {
            SortMode.NEWEST -> list.sortedWith(
                compareBy<Task> { it.isDone }.thenByDescending { it.id }
            )

            SortMode.DATE -> list.sortedWith(
                compareBy<Task> { it.dueDate == null }.thenBy { it.dueDate ?: 0L }
            )

            SortMode.TITLE -> list.sortedBy { it.title.lowercase(Locale.ROOT) }

            SortMode.DIFFICULTY -> list.sortedByDescending { it.difficulty.ordinal }
        }
    }

    val tabs = listOf(
        Tab("Tugas", Icons.Filled.List),
        Tab("Kalender", Icons.Filled.DateRange),
        Tab("Arsip", Icons.Filled.Done),
        Tab("Pengaturan", Icons.Filled.Settings)
    )

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.text,
                actionLabel = event.undoTask?.let { "Urungkan" },
                duration = if (event.long) SnackbarDuration.Long else SnackbarDuration.Short,
                withDismissAction = event.undoTask != null
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.undoTask?.let { viewModel.restoreTask(it) }
            }
        }
    }

    var todayStart by remember { mutableStateOf(localDayStart()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val now = localDayStart()
            if (now != todayStart) todayStart = now
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (isDark) GreenAccent else GreenDeep,
                    contentColor = if (isDark) GreenDeep else Color.White,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    if (searchActive.value) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari tugas…") },
                            singleLine = true,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Text(
                            text = when (selectedTab) {
                                0 -> "Daftar Tugas"
                                1 -> "Kalender"
                                2 -> "Arsip"
                                else -> "Pengaturan"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    if (selectedTab in listOf(0, 2)) {
                        IconButton(onClick = {
                            searchActive.value = !searchActive.value
                            if (!searchActive.value) searchQuery = ""
                        }) {
                            Icon(
                                if (searchActive.value) Icons.Filled.Close
                                else Icons.Filled.Search,
                                contentDescription = if (searchActive.value) "Tutup pencarian"
                                else "Cari"
                            )
                        }
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = "Urutkan"
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    onClick = {
                                        sortMode = mode
                                        showSortMenu = false
                                    },
                                    trailingIcon = {
                                        if (sortMode == mode) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) GreenDeep.copy(alpha = 0.85f) else GlassWhite,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = if (isDark) GreenDeep.copy(alpha = 0.9f) else GlassWhite
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            searchActive.value = false
                            searchQuery = ""
                        },
                        icon = {
                            Icon(tab.icon, contentDescription = tab.label)
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedTab in 0..1,
                enter = scaleIn(tween(250)) + fadeIn(tween(250)),
                exit = scaleOut(tween(200)) + fadeOut(tween(200))
            ) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = GreenAccent,
                    contentColor = GreenDeep
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah tugas")
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState > initialState
                val dir = if (forward) 1 else -1
                (fadeIn(tween(300)) +
                    slideInHorizontally(tween(300)) { it / 6 * dir }
                    ) togetherWith
                    (fadeOut(tween(150)) +
                        slideOutHorizontally(tween(150)) { -it / 6 * dir })
            },
            label = "tabTransition"
        ) { tab ->
            when (tab) {
                0 -> HomeScreen(
                    tasks = displayTasks,
                    subtasks = allSubtasks,
                    todayStart = todayStart,
                    streak = streak,
                    onToggle = { viewModel.toggleDone(it) },
                    onEdit = { editingTask = it },
                    onDelete = { viewModel.deleteTask(it) },
                    onToggleSubtask = { viewModel.toggleSubtask(it) },
                    modifier = Modifier.padding(innerPadding)
                )

                1 -> CalendarScreen(
                    tasks = tasks,
                    todayStart = todayStart,
                    onToggle = { viewModel.toggleDone(it) },
                    onEdit = { editingTask = it },
                    onDelete = { viewModel.deleteTask(it) },
                    modifier = Modifier.padding(innerPadding)
                )

                2 -> ArchiveScreen(
                    tasks = displayTasks,
                    onToggle = { viewModel.toggleDone(it) },
                    onDelete = { viewModel.deleteTask(it) },
                    onClear = { viewModel.clearArchive() },
                    modifier = Modifier.padding(innerPadding)
                )

                else -> SettingsScreen(
                    onTestAlarm = { viewModel.testAlarm() },
                    streak = streak,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onExport = { uri -> viewModel.exportTo(uri) },
                    onImport = { uri -> viewModel.importFrom(uri) },
                    tasks = tasks,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    if (showOnboarding) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { },
            title = { Text("Aktifkan Pengingat") },
            text = {
                Text(
                    "Agar tugas mengingatkan Anda tepat waktu, izinkan notifikasi " +
                        "dan nonaktifkan penghemat baterai untuk aplikasi ini. " +
                        "Anda juga bisa mengaturnya nanti lewat tab Pengaturan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openBatteryAndFinish()
                    }
                }) { Text("Aktifkan Sekarang") }
            },
            dismissButton = {
                TextButton(onClick = { finishOnboarding() }) { Text("Nanti Saja") }
            }
        )
    }

    LaunchedEffect(quickAdd) {
        if (quickAdd) {
            onQuickAddConsumed()
            showAddDialog = true
        }
    }

    if (showAddDialog) {
        TaskDialog(
            title = "Tambah Tugas",
            initialTitle = "",
            initialDifficulty = Difficulty.MEDIUM,
            initialDueDate = null,
            initialReminderTime = null,
            initialRecurrence = com.example.todooffline.data.Recurrence.NONE,
            initialNotes = "",
            initialTags = "",
            initialSubtasks = emptyList(),
            onConfirm = { title, difficulty, dueDate, reminder, recurrence, notes, tags, subs ->
                if (title.isNotBlank()) {
                    viewModel.addTask(
                        title, difficulty, dueDate, reminder, recurrence, notes, tags, subs
                    )
                }
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    if (sharedTitle != null) {
        TaskDialog(
            title = "Tambah dari Bagikan",
            initialTitle = sharedTitle,
            initialDifficulty = Difficulty.MEDIUM,
            initialDueDate = null,
            initialReminderTime = null,
            initialRecurrence = com.example.todooffline.data.Recurrence.NONE,
            initialNotes = sharedNotes ?: "",
            initialTags = "",
            initialSubtasks = emptyList(),
            onConfirm = { title, difficulty, dueDate, reminder, recurrence, notes, tags, subs ->
                if (title.isNotBlank()) {
                    viewModel.addTask(
                        title, difficulty, dueDate, reminder, recurrence, notes, tags, subs
                    )
                }
                onSharedConsumed()
            },
            onDismiss = { onSharedConsumed() }
        )
    }

    editingTask?.let { task ->
        TaskDialog(
            title = "Edit Tugas",
            initialTitle = task.title,
            initialDifficulty = task.difficulty,
            initialDueDate = task.dueDate,
            initialReminderTime = task.reminderTime,
            initialRecurrence = task.recurrence,
            initialNotes = task.notes,
            initialTags = task.tags,
            initialSubtasks = com.example.todooffline.ui.draftsFromSubtasks(
                allSubtasks.filter { it.taskId == task.id }
            ),
            onConfirm = { title, difficulty, dueDate, reminder, recurrence, notes, tags, subs ->
                if (title.isNotBlank()) {
                    viewModel.updateTask(
                        task.copy(
                            title = title,
                            difficulty = difficulty,
                            dueDate = dueDate,
                            reminderTime = reminder,
                            recurrence = recurrence,
                            notes = notes,
                            tags = tags
                        ),
                        subtaskDrafts = subs
                    )
                }
                editingTask = null
            },
            onDismiss = { editingTask = null }
        )
    }
}
