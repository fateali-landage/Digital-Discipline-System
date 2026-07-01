package com.dds.discipline.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.dds.discipline.data.model.MonitoredAppEntity
import com.dds.discipline.ui.models.AppUsageUiState
import com.dds.discipline.ui.navigation.Screen
import com.dds.discipline.utils.TimeFormatter
import com.dds.discipline.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitoredAppsScreen(
    navController: NavController,
    viewModel: HomeViewModel
) {
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()

    var appToEditLimit by remember { mutableStateOf<MonitoredAppEntity?>(null) }
    var appToRemove by remember { mutableStateOf<MonitoredAppEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh on ON_RESUME
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Polling every 30 seconds while in composition
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            viewModel.refreshUsage()
        }
    }

    // Dialogs
    appToEditLimit?.let { app ->
        EditLimitDialog(
            app = app,
            onDismiss = { appToEditLimit = null },
            onSave = { newLimit ->
                viewModel.update(app.copy(dailyLimitMinutes = newLimit))
                appToEditLimit = null
            }
        )
    }

    appToRemove?.let { app ->
        RemoveAppDialog(
            app = app,
            onDismiss = { appToRemove = null },
            onConfirm = {
                viewModel.delete(app)
                appToRemove = null
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Monitored Apps") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (allApps.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Box(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Button(
                            onClick = { navController.navigate(Screen.InstalledApps.route) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Add More Apps",
                                modifier = Modifier.padding(vertical = 8.dp),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (allApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No monitored apps yet.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.navigate(Screen.InstalledApps.route) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Add Apps")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        if (!dashboardState.hasPermission) {
                            UsagePermissionCard()
                        } else {
                            DashboardSummaryCard(
                                allApps = allApps,
                                dashboardState = dashboardState
                            )
                        }
                    }

                    if (dashboardState.hasPermission && dashboardState.apps.all { it.usedTodayMinutes == 0 } && dashboardState.apps.isNotEmpty()) {
                        item {
                            Text(
                                text = "No usage data available yet.\nAndroid may require a few minutes after granting permission.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp, vertical = 16.dp)
                            )
                        }
                    }

                    items(allApps, key = { it.packageName }) { app ->
                        val usageState = dashboardState.apps.find { it.packageName == app.packageName }
                            ?: AppUsageUiState(
                                packageName = app.packageName,
                                appName = app.appName,
                                dailyLimitMinutes = app.dailyLimitMinutes,
                                usedTodayMinutes = 0,
                                isEnabled = app.isEnabled
                            )
                            
                        MonitoredAppCard(
                            app = app,
                            usageState = usageState,
                            onEditLimit = { appToEditLimit = app },
                            onToggleEnable = { enabled ->
                                viewModel.update(app.copy(isEnabled = enabled))
                            },
                            onRemove = { appToRemove = app }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UsagePermissionCard() {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Usage permission required.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    context.startActivity(intent)
                }
            ) {
                Text("Grant Permission")
            }
        }
    }
}

@Composable
fun DashboardSummaryCard(
    allApps: List<MonitoredAppEntity>,
    dashboardState: com.dds.discipline.viewmodel.DashboardUiState
) {
    val activeLimitsCount = allApps.count { it.isEnabled }
    val totalUsage = dashboardState.apps.sumOf { it.usedTodayMinutes }
    val appsOverLimit = dashboardState.apps.count { it.isOverLimit && it.isEnabled }
    
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val lastUpdatedText = if (dashboardState.lastUpdated > 0) {
        if (System.currentTimeMillis() - dashboardState.lastUpdated < 60_000) {
            "Updated just now"
        } else {
            "Last Updated ${timeFormat.format(Date(dashboardState.lastUpdated))}"
        }
    } else {
        "Updating..."
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Digital Discipline",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = lastUpdatedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Monitoring",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "${allApps.size} Apps",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column {
                    Text(
                        text = "Total Usage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = TimeFormatter.formatMinutes(totalUsage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column {
                    Text(
                        text = "Over Limit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "$appsOverLimit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (appsOverLimit > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
fun MonitoredAppCard(
    app: MonitoredAppEntity,
    usageState: AppUsageUiState,
    onEditLimit: () -> Unit,
    onToggleEnable: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val packageManager = context.packageManager

    // Dynamically load icon
    val iconBitmap = remember(app.packageName) {
        try {
            val drawable = packageManager.getApplicationIcon(app.packageName)
            drawable.toBitmap(width = 150, height = 150).asImageBitmap()
        } catch (e: PackageManager.NameNotFoundException) {
            null
        } catch (e: Exception) {
            null
        }
    }

    val displayLimit = TimeFormatter.formatMinutes(usageState.dailyLimitMinutes)
    val displayUsed = TimeFormatter.formatMinutes(usageState.usedTodayMinutes)
    
    val progressColor = when {
        usageState.progress < 0.8f -> Color(0xFF4CAF50) // Green
        usageState.progress < 1.0f -> Color(0xFFFFC107) // Yellow
        else -> MaterialTheme.colorScheme.error // Red
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = "${app.appName} Icon",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.appName.firstOrNull()?.toString()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = app.isEnabled,
                    onCheckedChange = onToggleEnable
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { usageState.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            
            Spacer(modifier = Modifier.height(12.dp))

            // Usage Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Used Today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedContent(
                        targetState = displayUsed,
                        transitionSpec = {
                            if (targetState != initialState) {
                                (slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
                            } else {
                                fadeIn().togetherWith(fadeOut())
                            }.using(
                                SizeTransform(clip = false)
                            )
                        },
                        label = "used_animation"
                    ) { targetUsed ->
                        Text(
                            text = targetUsed,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                
                Column {
                    Text(
                        text = "Daily Limit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedContent(
                        targetState = displayLimit,
                        transitionSpec = {
                            if (targetState != initialState) {
                                (slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
                            } else {
                                fadeIn().togetherWith(fadeOut())
                            }.using(
                                SizeTransform(clip = false)
                            )
                        },
                        label = "limit_animation"
                    ) { targetLimit ->
                        Text(
                            text = targetLimit,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (usageState.isOverLimit) {
                        Text(
                            text = "Exceeded by",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        val exceededBy = TimeFormatter.formatMinutes(usageState.usedTodayMinutes - usageState.dailyLimitMinutes)
                        AnimatedContent(
                            targetState = exceededBy,
                            transitionSpec = {
                                if (targetState != initialState) {
                                    (slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
                                } else {
                                    fadeIn().togetherWith(fadeOut())
                                }.using(
                                    SizeTransform(clip = false)
                                )
                            },
                            label = "exceeded_animation"
                        ) { targetExceeded ->
                            Text(
                                text = targetExceeded,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = "Remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val displayRemaining = TimeFormatter.formatMinutes(usageState.remainingMinutes)
                        AnimatedContent(
                            targetState = displayRemaining,
                            transitionSpec = {
                                if (targetState != initialState) {
                                    (slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
                                } else {
                                    fadeIn().togetherWith(fadeOut())
                                }.using(
                                    SizeTransform(clip = false)
                                )
                            },
                            label = "remaining_animation"
                        ) { targetRemaining ->
                            Text(
                                text = targetRemaining,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onRemove) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = onEditLimit) {
                    Text("Edit Limit")
                }
            }
        }
    }
}

@Composable
fun RemoveAppDialog(
    app: MonitoredAppEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove App") },
        text = { Text("Remove ${app.appName} from monitoring?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Remove", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditLimitDialog(
    app: MonitoredAppEntity,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val presets = listOf(15, 30, 45, 60, 90, 120, 180)
    val isPresetLimit = presets.contains(app.dailyLimitMinutes)
    
    var selectedPreset by remember { mutableStateOf<Int?>(if (isPresetLimit) app.dailyLimitMinutes else null) }
    var isCustom by remember { mutableStateOf(!isPresetLimit) }
    var customValue by remember { mutableStateOf(if (isPresetLimit) "" else app.dailyLimitMinutes.toString()) }
    
    val focusManager = LocalFocusManager.current

    val currentInputLimit: Int? = if (isCustom) customValue.trim().toIntOrNull() else selectedPreset

    val isValid = currentInputLimit != null && currentInputLimit in 1..1440
    val hasChanged = currentInputLimit != app.dailyLimitMinutes
    
    val errorMessage = if (isCustom && customValue.isNotEmpty() && !isValid) {
        "Please enter a value between 1 and 1440 minutes."
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Daily Limit") },
        text = {
            Column {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = !isCustom && selectedPreset == preset,
                            onClick = {
                                isCustom = false
                                selectedPreset = preset
                            },
                            label = { Text("$preset") }
                        )
                    }
                    FilterChip(
                        selected = isCustom,
                        onClick = {
                            isCustom = true
                            selectedPreset = null
                        },
                        label = { Text("Custom") }
                    )
                }

                if (isCustom) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = customValue,
                        onValueChange = { newValue ->
                            val sanitized = newValue.filter { it.isDigit() }
                            if (sanitized.length <= 5) {
                                customValue = sanitized
                            }
                        },
                        label = { Text("Custom Limit") },
                        suffix = { Text("minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = errorMessage != null,
                        supportingText = {
                            if (errorMessage != null) {
                                Text(errorMessage)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isValid && hasChanged) {
                        focusManager.clearFocus()
                        onSave(currentInputLimit!!)
                    }
                },
                enabled = isValid && hasChanged
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
