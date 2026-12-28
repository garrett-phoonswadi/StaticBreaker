package com.StaticBreaker.StaticBreak

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.StaticBreaker.StaticBreak.ui.screens.MainAppListScreen
import com.StaticBreaker.StaticBreak.ui.theme.StaticBreakerTheme

class MainActivity : ComponentActivity() {

    // A hacky way to force Jetpack Compose to re-check permissions when we return to this screen
    private var triggerRecomposition by mutableStateOf(0)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            triggerRecomposition += 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Ask for Notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setContent {
            StaticBreakerTheme {
                PermissionCheckerScreen(
                    context = this,
                    trigger = triggerRecomposition
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Every time we come back from the Settings app, this increments 
        // forcing the screen to re-draw and re-check permission status
        triggerRecomposition += 1
    }
}

// -------------------------------------------------------------
fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

fun hasOverlayPermission(context: Context): Boolean {
    return Settings.canDrawOverlays(context)
}
// -------------------------------------------------------------

@Composable
fun PermissionCheckerScreen(context: Context, modifier: Modifier = Modifier, trigger: Int) {
    // Whenever 'trigger' changes, this screen will re-evaluate these two variables
    var usageGranted by remember(trigger) { mutableStateOf(hasUsageStatsPermission(context)) }
    var overlayGranted by remember(trigger) { mutableStateOf(hasOverlayPermission(context)) }

    LaunchedEffect(trigger) {
        if (usageGranted && overlayGranted) {
           val prefs = com.StaticBreaker.StaticBreak.preferences.AppPreferences(context) 
           if (prefs.isServiceEnabled()) {
               val serviceIntent = Intent(context, AppWatcherService::class.java)
               if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                   context.startForegroundService(serviceIntent)
               } else {
                   context.startService(serviceIntent)
               }
           }
        }
    }

    if (usageGranted && overlayGranted) {
        // Permissions granted! Show the main app screen.
        MainAppListScreen(modifier = modifier)
    } else {
        Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Show the permission request screen
                Text(
                    text = "StaticBreaker requires two powerful permissions to enforce your sleep schedule.",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = { 
                        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                    enabled = !usageGranted
                ) {
                    Text(if (usageGranted) "✅ Usage Stats Granted" else "Grant Usage Stats (See current app)")
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { 
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                    enabled = !overlayGranted
                ) {
                    Text(if (overlayGranted) "✅ Overlay Granted" else "Grant Display Over Apps (Block screen)")
                }
            }
        }
    }
}


