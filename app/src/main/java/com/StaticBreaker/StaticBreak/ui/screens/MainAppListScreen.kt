package com.StaticBreaker.StaticBreak.ui.screens

import android.content.Intent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import com.StaticBreaker.StaticBreak.data.AppRepository
import com.StaticBreaker.StaticBreak.data.InstalledApp
import com.StaticBreaker.StaticBreak.preferences.AppPreferences
import com.StaticBreaker.StaticBreak.preferences.BlockedAppConfig
import com.StaticBreaker.StaticBreak.billing.BillingManager
import android.app.Activity
import androidx.compose.material3.IconButton
import java.util.Calendar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import com.StaticBreaker.StaticBreak.preferences.Schedule
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults

import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppListScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val appRepository = remember { AppRepository(context) }
    val preferences = remember { AppPreferences(context) }
    val billingManager = remember { BillingManager(context) }

    LaunchedEffect(Unit) {
        billingManager.startConnection()
    }
    
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    
    // We need to know the current time to see if we should disable the sliders
    var currentMinutesOfDay by remember { mutableStateOf(0) }
    var isServiceEnabled by remember { mutableStateOf(preferences.isServiceEnabled()) }
    var isStrictModeEnabled by remember { mutableStateOf(preferences.isStrictModeEnabled()) }
    var showStrictModeDialog by remember { mutableStateOf(false) }

    // Function to handle saving to disk whenever a change occurs
    val saveToDisk = { appList: List<InstalledApp> ->
        val configsToSave = appList.map { 
            BlockedAppConfig(
                packageName = it.packageName,
                isBlocked = it.isBlocked,
                schedules = it.schedules
            )
        }
        preferences.saveAppConfigs(configsToSave)
    }

    // Load the apps when the screen opens
    LaunchedEffect(Unit) {
        val loadedSystemApps = appRepository.getInstalledApps()
        val savedConfigs = preferences.getAppConfigs()

        // Merge the saved preferences with the freshly loaded system apps
        apps = loadedSystemApps.map { systemApp ->
            val savedConfig = savedConfigs.find { it.packageName == systemApp.packageName }
            if (savedConfig != null) {
                // If we found saved settings for this app, apply them
                systemApp.copy(
                    isBlocked = savedConfig.isBlocked,
                    schedules = savedConfig.schedules ?: emptyList() 
                )
            } else {
                systemApp
            }
        }
    }

    // Keep the current time updated every minute so blocks clear automatically
    LaunchedEffect(Unit) {
        while (true) {
            val calendar = Calendar.getInstance()
            currentMinutesOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
            delay(1000 * 60) // wait 1 minute
        }
    }

    // Determine if any app is currently in a blocked window
    val isAnyAppCurrentlyBlocked = remember(apps, currentMinutesOfDay, isServiceEnabled) {
        if (!isServiceEnabled) return@remember false
        apps.any { app ->
            if (!app.isBlocked) return@any false
            app.schedules.any { schedule ->
                val startTotalMinutes = schedule.startHour * 60 + schedule.startMinute
                val endTotalMinutes = schedule.endHour * 60 + schedule.endMinute
                if (endTotalMinutes < startTotalMinutes) {
                    currentMinutesOfDay >= startTotalMinutes || currentMinutesOfDay < endTotalMinutes
                } else {
                    currentMinutesOfDay in startTotalMinutes until endTotalMinutes
                }
            }
        }
    }

    // Main service toggle cannot be changed if Strict Mode is on AND an app is blocked
    val isMainToggleEnabled = !(isStrictModeEnabled && isAnyAppCurrentlyBlocked)

    if (showStrictModeDialog) {
        var dontShowAgain by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showStrictModeDialog = false },
            title = { Text("Enable Strict Mode?") },
            text = {
                Column {
                    Text("Entering Strict Mode will enforce schedules permanently. You cannot change them or disable the app until the schedules have ended.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { dontShowAgain = !dontShowAgain }
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = { dontShowAgain = it }
                        )
                        Text("Don't show this again")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (dontShowAgain) {
                        preferences.setStrictModeWarningSuppressed(true)
                    }
                    isStrictModeEnabled = true
                    preferences.setStrictModeEnabled(true)
                    showStrictModeDialog = false
                }) {
                    Text("Enable")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStrictModeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                  title = { Text("Static Scheduler", fontWeight = FontWeight.Bold) },
                  actions = {

                      IconButton(
                            onClick = { billingManager.launchBillingFlow(context as Activity) }
                        ) {
                            Text("", fontSize = 24.sp)
                        }

                        // Strict Mode Toggle
                        Text("Strict", modifier = Modifier.padding(end = 4.dp), color = MaterialTheme.colorScheme.onSurface)
                        Switch(
                            checked = isStrictModeEnabled,
                            onCheckedChange = { isChecked ->
                                if (isChecked && !preferences.isStrictModeWarningSuppressed()) {
                                    showStrictModeDialog = true
                                } else {
                                    isStrictModeEnabled = isChecked
                                    preferences.setStrictModeEnabled(isChecked)
                                }
                            },
                            modifier = Modifier.padding(end = 8.dp),
                            enabled = !isAnyAppCurrentlyBlocked || !isStrictModeEnabled // Can't turn off if already Strict + Blocked
                        )

                        Text("ON", modifier = Modifier.padding(end = 8.dp), color = MaterialTheme.colorScheme.onSurface)
                      Switch(
                          checked = isServiceEnabled,
                          enabled = isMainToggleEnabled,
                          onCheckedChange = { isChecked ->
                              isServiceEnabled = isChecked
                              preferences.setServiceEnabled(isChecked)
                              
                              val serviceIntent = Intent(context, com.StaticBreaker.StaticBreak.AppWatcherService::class.java)
                              if (isChecked) {
                                  if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                      context.startForegroundService(serviceIntent)
                                  } else {
                                      context.startService(serviceIntent)
                                  }
                              } else {
                                  context.stopService(serviceIntent)
                              }
                          }
                      )
                  }
              )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        
        if (apps.isEmpty()) {
            // Show while loading all the apps from the system
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Loading apps...")
            }
        } else {
            // Fast, scrollable list of apps
            LazyColumn(
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = apps, 
                    key = { it.packageName }
                ) { app ->
                    AppListItem(
                        app = app,
                        currentMinutesOfDay = currentMinutesOfDay,
                        isServiceEnabled = isServiceEnabled,
                        onBlockToggled = { isBlocked ->
                            // Update the list state when a switch is toggled
                            val index = apps.indexOf(app)
                            if (index != -1) {
                                val mutableApps = apps.toMutableList()
                                mutableApps[index] = app.copy(isBlocked = isBlocked)
                                apps = mutableApps
                                saveToDisk(mutableApps)
                            }
                        },
                        onTimeUpdated = { updatedApp ->
                            val index = apps.indexOfFirst { it.packageName == updatedApp.packageName }
                            if (index != -1) {
                                val mutableApps = apps.toMutableList()
                                mutableApps[index] = updatedApp
                                apps = mutableApps
                                saveToDisk(mutableApps)
                            }
                        }
                    )
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListItem(
    app: InstalledApp,
    currentMinutesOfDay: Int,
    isServiceEnabled: Boolean,
    onBlockToggled: (Boolean) -> Unit,
    onTimeUpdated: (InstalledApp) -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    var showStartTimePickerForIndex by remember { mutableStateOf<Int?>(null) }
    var showEndTimePickerForIndex by remember { mutableStateOf<Int?>(null) }

    var isCurrentlyInsideBlockWindow = false
    
    // Check if the current time falls inside any of this app's block windows
    // We check this even if the app is currently unblocked, so the user can't
    // unblock an app and then modify the window to bypass the block.
    // However, if the master service is disabled, we never lock the UI
    if (app.isBlocked && isServiceEnabled) {
        for (schedule in app.schedules) {
            val startTotalMinutes = schedule.startHour * 60 + schedule.startMinute
            val endTotalMinutes = schedule.endHour * 60 + schedule.endMinute
            if (endTotalMinutes < startTotalMinutes) {
                if (currentMinutesOfDay >= startTotalMinutes || currentMinutesOfDay < endTotalMinutes) {
                    isCurrentlyInsideBlockWindow = true
                    break
                }
            } else {
                if (currentMinutesOfDay in startTotalMinutes until endTotalMinutes) {
                    isCurrentlyInsideBlockWindow = true
                    break
                }
            }
        }
    }

    val isStrictModeEnabled = preferences.isStrictModeEnabled()
    val isAppLockedByStrictMode = isStrictModeEnabled && isCurrentlyInsideBlockWindow

    val alpha = if (isCurrentlyInsideBlockWindow) 0.5f else 1f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .alpha(alpha)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    bitmap = app.icon.toBitmap().asImageBitmap(),
                    contentDescription = "App Icon",
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = app.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (isCurrentlyInsideBlockWindow) {
                        Text(
                            text = if (isAppLockedByStrictMode) "Locked by Strict Mode" else "Currently Blocked",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            Switch(
                checked = app.isBlocked,
                onCheckedChange = { onBlockToggled(it) },
                enabled = !isAppLockedByStrictMode // Disable switch if strict mode is enforcing a block
            )
        }

        AnimatedVisibility(visible = app.isBlocked) {
            Column {
                app.schedules.forEachIndexed { index, schedule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 8.dp, start = 64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimePickerButton(
                            label = "Block From",
                            timeString = formatTime(schedule.startHour, schedule.startMinute),
                            onClick = { if (!isAppLockedByStrictMode) showStartTimePickerForIndex = index }
                        )
                        
                        TimePickerButton(
                            label = "Until",
                            timeString = formatTime(schedule.endHour, schedule.endMinute),
                            onClick = { if (!isAppLockedByStrictMode) showEndTimePickerForIndex = index }
                        )
                        
                        IconButton(onClick = {
                            val newSchedules = app.schedules.toMutableList()
                            if(newSchedules.size > 1) {
                                newSchedules.removeAt(index)
                                onTimeUpdated(app.copy(schedules = newSchedules))
                            }
                        }, enabled = app.schedules.size > 1 && !isAppLockedByStrictMode) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete schedule")
                        }
                    }
                }
                
                TextButton(
                    onClick = {
                        val newSchedules = app.schedules.toMutableList()
                        newSchedules.add(Schedule(11, 0, 14, 0)) // default 11am to 2pm for new blocks
                        onTimeUpdated(app.copy(schedules = newSchedules))
                    },
                    modifier = Modifier.padding(start = 64.dp),
                    enabled = !isAppLockedByStrictMode
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Schedule")
                    Spacer(Modifier.width(4.dp))
                    Text("Add Schedule")
                }
            }
        }
    }

    showStartTimePickerForIndex?.let { index ->
        val schedule = app.schedules[index]
        TimePickerDialog(
            title = "Select Start Time",
            initialHour = schedule.startHour,
            initialMinute = schedule.startMinute,
            onDismiss = { showStartTimePickerForIndex = null },
            onConfirm = { hour, minute ->
                val newSchedules = app.schedules.toMutableList()
                newSchedules[index] = schedule.copy(startHour = hour, startMinute = minute)
                onTimeUpdated(app.copy(schedules = newSchedules))
                showStartTimePickerForIndex = null
                showEndTimePickerForIndex = index
            }
        )
    }

    showEndTimePickerForIndex?.let { index ->
        val schedule = app.schedules[index]
        TimePickerDialog(
            title = "Select End Time",
            initialHour = schedule.endHour,
            initialMinute = schedule.endMinute,
            onDismiss = { showEndTimePickerForIndex = null },
            onConfirm = { hour, minute ->
                val newSchedules = app.schedules.toMutableList()
                newSchedules[index] = schedule.copy(endHour = hour, endMinute = minute)
                onTimeUpdated(app.copy(schedules = newSchedules))
                showEndTimePickerForIndex = null
            }
        )
    }
}

@Composable
fun TimePickerButton(label: String, timeString: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = timeString, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

fun formatTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    var hour12 = hour24 % 12
    if (hour12 == 0) hour12 = 12
    
    val minuteStr = minute.toString().padStart(2, '0')
    return "$hour12:$minuteStr $amPm"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                TimePicker(state = timeState)
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = { onConfirm(timeState.hour, timeState.minute) }
                    ) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}



