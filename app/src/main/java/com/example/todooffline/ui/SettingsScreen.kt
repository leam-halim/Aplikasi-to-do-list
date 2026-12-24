@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.todooffline.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Task
import com.example.todooffline.ui.theme.GreenAccent
import com.example.todooffline.ui.theme.StatusError
import com.example.todooffline.ui.theme.StatusOk
import java.util.Locale

private fun weekStart(): Long = localDayStart() - 6L * 24 * 60 * 60 * 1000

@Composable
private fun WeekBarChart(tasks: List<Task>) {
    val todayStart = localDayStart()
    val counts = remember(tasks) {
        (0 until 7).map { dayOffset ->
            val dayStart = todayStart - (6 - dayOffset) * 24L * 60 * 60 * 1000
            dayStart to tasks.count {
                it.completedAt != null &&
                    it.completedAt!! >= dayStart &&
                    it.completedAt!! < dayStart + 24L * 60 * 60 * 1000
            }
        }
    }
    val maxCount = (counts.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        val barWidth = size.width / 7f * 0.6f
        val gap = size.width / 7f
        counts.forEachIndexed { index, (_, count) ->
            val h = (count.toFloat() / maxCount) * (size.height - 4.dp.toPx())
            val left = index * gap + (gap - barWidth) / 2f
            drawRoundRect(
                color = if (count > 0) GreenAccent else Color.Gray.copy(alpha = 0.25f),
                topLeft = Offset(left, size.height - h),
                size = Size(barWidth, h.coerceAtLeast(4.dp.toPx())),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        val labels = listOf("7h", "6h", "5h", "4h", "3h", "2h", "Hari")
        labels.forEach { label ->
            androidx.compose.material3.Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun SettingsScreen(
    onTestAlarm: () -> Unit,
    streak: Int = 0,
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
    onExport: (Uri) -> Unit = {},
    onImport: (Uri) -> Unit = {},
    tasks: List<com.example.todooffline.data.Task> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }

    val notifGranted = remember(refreshKey) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }
    val batteryOk = remember(refreshKey) { isIgnoringBatteryOptimizations(context) }
    val exactOk = remember(refreshKey) { canScheduleExactAlarms(context) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshKey++ }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExport) }

    var showImportConfirm by remember { mutableStateOf<Uri?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) showImportConfirm = uri }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(alpha = 0.72f, elevation = 10.dp) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Pengaturan & Izin",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Agar pengingat selalu berbunyi tepat waktu, berikan semua izin di bawah ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        GlassCard(alpha = 0.72f, elevation = 10.dp) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = GreenAccent,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (streak > 0) "$streak hari berturut-turut" else "Belum ada streak",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Selesaikan semua tugas hari ini tiap hari untuk menjaga streak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        GlassCard(alpha = 0.72f, elevation = 10.dp) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (themeMode == "dark") Icons.Filled.DarkMode
                        else if (themeMode == "light") Icons.Filled.LightMode
                        else Icons.Filled.Settings,
                        contentDescription = null,
                        tint = GreenAccent,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Tema",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (themeMode) {
                                "light" -> "Tema terang selalu aktif"
                                "dark" -> "Tema gelap selalu aktif"
                                else -> "Mengikuti pengaturan HP"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val options = listOf(
                        Triple("system", "System", Icons.Filled.Settings),
                        Triple("light", "Terang", Icons.Filled.LightMode),
                        Triple("dark", "Gelap", Icons.Filled.DarkMode)
                    )
                    options.forEachIndexed { index, (mode, label, _) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = options.size
                            )
                        ) { Text(label) }
                    }
                }
            }
        }

        GlassCard(alpha = 0.72f, elevation = 10.dp) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Save,
                        contentDescription = null,
                        tint = GreenAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Backup Data",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ekspor semua tugas sebagai file JSON, atau impor backup untuk menggantikan data saat ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val stamp = java.text.SimpleDateFormat(
                                "yyyyMMdd", Locale.ROOT
                            ).format(java.util.Date())
                            exportLauncher.launch("todooffline-$stamp.json")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ekspor")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Impor")
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = true,
            enter = expandVertically(tween(400)) + fadeIn(tween(400)),
            exit = fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PermissionItem(
                    icon = Icons.Filled.Notifications,
                    title = "Izin Notifikasi",
                    ok = notifGranted,
                    okText = "Sudah diberikan",
                    actionText = "Izinkan",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                PermissionItem(
                    icon = Icons.Filled.Warning,
                    title = "Penghemat Baterai",
                    ok = batteryOk,
                    okText = "Aplikasi tidak dibatasi",
                    actionText = "Atur",
                    onAction = {
                        openBatteryOptimizationSettings(context)
                        refreshKey++
                    }
                )

                PermissionItem(
                    icon = Icons.Filled.Notifications,
                    title = "Alarm Presisi",
                    ok = exactOk,
                    okText = "Alarm presisi aktif",
                    actionText = "Atur",
                    onAction = {
                        openExactAlarmSettings(context)
                        refreshKey++
                    }
                )
            }
        }

        GlassCard(alpha = 0.72f, elevation = 10.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.BarChart,
                        contentDescription = null,
                        tint = GreenAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Statistik 7 Hari",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                WeekBarChart(tasks = tasks)
                val doneThisWeek = tasks.count {
                    it.completedAt != null &&
                        it.completedAt!! >= weekStart()
                }
                Text(
                    text = "$doneThisWeek tugas diselesaikan minggu ini",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val byDiff = tasks.filter {
                    it.completedAt != null && it.completedAt!! >= weekStart()
                }.groupBy { it.difficulty }
                Text(
                    text = "Rendah ${byDiff[Difficulty.LOW]?.size ?: 0}  ·  " +
                        "Sedang ${byDiff[Difficulty.MEDIUM]?.size ?: 0}  ·  " +
                        "Sulit ${byDiff[Difficulty.HIGH]?.size ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        GlassCard(alpha = 0.72f) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Diagnostik",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Alarm tidak berbunyi? Coba uji, atau buka pengaturan aplikasi untuk mengaktifkan Auto-start (khusus HP TECNO/HiOS).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onTestAlarm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Uji alarm 10 detik")
                    }
                    OutlinedButton(
                        onClick = {
                            openAppSettings(context)
                            refreshKey++
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pengaturan HP")
                    }
                }
            }
        }

        GlassCard(alpha = 0.68f) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = GreenAccent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    val versionName = remember(context) {
                        try {
                            context.packageManager
                                .getPackageInfo(context.packageName, 0)
                                .versionName ?: "1.0"
                        } catch (e: Exception) {
                            "1.0"
                        }
                    }
                    Text(
                        text = "TodoOffline v$versionName",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Aplikasi tugas 100% offline. Data tersimpan di HP Anda saja.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }

    showImportConfirm?.let { uri ->
        AlertDialog(
            onDismissRequest = { showImportConfirm = null },
            title = { Text("Impor backup?") },
            text = {
                Text(
                    "Semua tugas saat ini akan diganti dengan isi file backup. " +
                        "Tindakan ini tidak bisa dibatalkan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showImportConfirm = null
                    onImport(uri)
                }) { Text("Impor & Ganti") }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirm = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun PermissionItem(
    icon: ImageVector,
    title: String,
    ok: Boolean,
    okText: String,
    actionText: String,
    onAction: () -> Unit
) {
    GlassCard(alpha = 0.72f, elevation = 8.dp) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (ok) Icons.Filled.CheckCircle else icon,
                contentDescription = null,
                tint = if (ok) StatusOk else GreenAccent,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (ok) okText else "Belum diizinkan",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok) StatusOk else StatusError
                )
            }
            if (!ok) {
                Button(onClick = onAction) {
                    Text(actionText)
                }
            }
        }
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    return am.canScheduleExactAlarms()
}

private fun openBatteryOptimizationSettings(context: Context) {
    val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        context.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
    }
}

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    )
}
