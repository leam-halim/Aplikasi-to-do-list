@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.todooffline

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkMode = remember {
                getSharedPreferences("settings", MODE_PRIVATE)
                    .getBoolean("dark_mode", false)
            }
            var isDark by remember { mutableStateOf(darkMode) }

            val view = LocalView.current
            SideEffect {
                val window = (view.context as Activity).window
                val controller = WindowCompat.getInsetsController(window, view)
                // Dark icons on light theme, light icons on dark theme
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            TodoOfflineTheme(darkTheme = isDark) {
                GlassBackground {
                    AppRoot(
                        isDark = isDark,
                        onDarkModeChange = { enabled ->
                            isDark = enabled
                            getSharedPreferences("settings", MODE_PRIVATE)
                                .edit()
                                .putBoolean("dark_mode", enabled)
                                .apply()
                        }
                    )
                }
            }
        }
    }
}

private class Tab(val label: String, val icon: ImageVector)

@Composable
fun AppRoot(
    viewModel: TaskViewModel = viewModel(),
    isDark: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {}
) {
    val tasks by viewModel.tasks.collectAsState()
    val streak by viewModel.streak.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onAppOpen()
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
    var deletingTask by remember { mutableStateOf<Task?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val todayStart = remember { localDayStart() }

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
                    Text(
                        text = when (selectedTab) {
                            0 -> "Daftar Tugas"
                            1 -> "Kalender"
                            2 -> "Arsip"
                            else -> "Pengaturan"
                        },
                        fontWeight = FontWeight.Bold
                    )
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
                        onClick = { selectedTab = index },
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
                    tasks = tasks,
                    todayStart = todayStart,
                    streak = streak,
                    onToggle = { viewModel.toggleDone(it) },
                    onEdit = { editingTask = it },
                    onDelete = { deletingTask = it },
                    modifier = Modifier.padding(innerPadding)
                )

                1 -> CalendarScreen(
                    tasks = tasks,
                    todayStart = todayStart,
                    onToggle = { viewModel.toggleDone(it) },
                    onEdit = { editingTask = it },
                    onDelete = { deletingTask = it },
                    modifier = Modifier.padding(innerPadding)
                )

                2 -> ArchiveScreen(
                    tasks = tasks,
                    onToggle = { viewModel.toggleDone(it) },
                    onDelete = { deletingTask = it },
                    modifier = Modifier.padding(innerPadding)
                )

                else -> SettingsScreen(
                    onTestAlarm = { viewModel.testAlarm() },
                    streak = streak,
                    isDark = isDark,
                    onDarkModeChange = onDarkModeChange,
                    modifier = Modifier.padding(innerPadding)
                )
            }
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
            onConfirm = { title, difficulty, dueDate, reminder, recurrence ->
                if (title.isNotBlank()) {
                    viewModel.addTask(title, difficulty, dueDate, reminder, recurrence)
                }
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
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
            onConfirm = { title, difficulty, dueDate, reminder, recurrence ->
                if (title.isNotBlank()) {
                    viewModel.updateTask(
                        task.copy(
                            title = title,
                            difficulty = difficulty,
                            dueDate = dueDate,
                            reminderTime = reminder,
                            recurrence = recurrence
                        )
                    )
                }
                editingTask = null
            },
            onDismiss = { editingTask = null }
        )
    }

    deletingTask?.let { task ->
        AlertDialog(
            onDismissRequest = { deletingTask = null },
            title = { Text("Hapus tugas?") },
            text = { Text("\"${task.title}\" akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask(task)
                    deletingTask = null
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingTask = null }) { Text("Batal") }
            }
        )
    }
}
