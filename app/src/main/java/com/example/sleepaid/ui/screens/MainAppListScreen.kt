package com.example.sleepaid.ui.screens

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
import com.example.sleepaid.data.AppRepository
import com.example.sleepaid.data.InstalledApp
import com.example.sleepaid.preferences.AppPreferences
import com.example.sleepaid.preferences.BlockedAppConfig
import java.util.Calendar

import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppListScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val appRepository = remember { AppRepository(context) }
    val preferences = remember { AppPreferences(context) }
    
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    
    // We need to know the current time to see if we should disable the sliders
    var currentMinutesOfDay by remember { mutableStateOf(0) }
    
    // Function to handle saving to disk whenever a change occurs
    val saveToDisk = { appList: List<InstalledApp> ->
        val configsToSave = appList.map { 
            BlockedAppConfig(
                packageName = it.packageName,
                isBlocked = it.isBlocked,
                blockStartHour = it.blockStartHour,
                blockStartMinute = it.blockStartMinute,
                blockEndHour = it.blockEndHour,
                blockEndMinute = it.blockEndMinute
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
                    blockStartHour = savedConfig.blockStartHour,
                    blockStartMinute = savedConfig.blockStartMinute,
                    blockEndHour = savedConfig.blockEndHour,
                    blockEndMinute = savedConfig.blockEndMinute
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

    Scaffold(
        topBar = {
            TopAppBar(
                  title = { Text("Sleep Scheduler", fontWeight = FontWeight.Bold) },
                  actions = {
                      var isServiceEnabled by remember { mutableStateOf(preferences.isServiceEnabled()) }

                      Text("ON", modifier = Modifier.padding(end = 8.dp), color = MaterialTheme.colorScheme.onPrimary)
                      Switch(
                          checked = isServiceEnabled,
                          onCheckedChange = { isChecked ->
                              isServiceEnabled = isChecked
                              preferences.setServiceEnabled(isChecked)
                              
                              val serviceIntent = Intent(context, com.example.sleepaid.AppWatcherService::class.java)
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
    onBlockToggled: (Boolean) -> Unit,
    onTimeUpdated: (InstalledApp) -> Unit
) {
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    // Check if the current time falls inside this app's block window
    val startTotalMinutes = app.blockStartHour * 60 + app.blockStartMinute
    val endTotalMinutes = app.blockEndHour * 60 + app.blockEndMinute
    
    var isCurrentlyInsideBlockWindow = false
    if (app.isBlocked) {
        if (endTotalMinutes < startTotalMinutes) {
            // Crosses midnight
            if (currentMinutesOfDay >= startTotalMinutes || currentMinutesOfDay < endTotalMinutes) {
                isCurrentlyInsideBlockWindow = true
            }
        } else {
            // Normal day window
            if (currentMinutesOfDay in startTotalMinutes until endTotalMinutes) {
                isCurrentlyInsideBlockWindow = true
            }
        }
    }

    // Determine opacity based on whether it is locked out
    val alpha = if (isCurrentlyInsideBlockWindow) 0.5f else 1f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .alpha(alpha)
    ) {
        // Top Row: Icon, Name, Switch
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
                            text = "Currently Blocked",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            Switch(
                checked = app.isBlocked,
                onCheckedChange = { onBlockToggled(it) },
                enabled = !isCurrentlyInsideBlockWindow // Disable clicking if currently blocked!
            )
        }

        // Expanded Options: Only show when the switch is ON
        AnimatedVisibility(visible = app.isBlocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp, start = 64.dp) // Indented to align with text
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TimePickerButton(
                    label = "Block From",
                    timeString = formatTime(app.blockStartHour, app.blockStartMinute),
                    onClick = { if (!isCurrentlyInsideBlockWindow) showStartTimePicker = true } // Prevent opening clock
                )
                
                TimePickerButton(
                    label = "Until",
                    timeString = formatTime(app.blockEndHour, app.blockEndMinute),
                    onClick = { if (!isCurrentlyInsideBlockWindow) showEndTimePicker = true } // Prevent opening clock
                )
            }
        }
    }

    if (showStartTimePicker) {
        TimePickerDialog(
            title = "Select Start Time",
            initialHour = app.blockStartHour,
            initialMinute = app.blockStartMinute,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { hour, minute ->
                onTimeUpdated(app.copy(blockStartHour = hour, blockStartMinute = minute))
                showStartTimePicker = false
                // Auto-open End Time picker after Start Time is selected!
                showEndTimePicker = true
            }
        )
    }

    if (showEndTimePicker) {
        TimePickerDialog(
            title = "Select End Time",
            initialHour = app.blockEndHour,
            initialMinute = app.blockEndMinute,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { hour, minute ->
                onTimeUpdated(app.copy(blockEndHour = hour, blockEndMinute = minute))
                showEndTimePicker = false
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


