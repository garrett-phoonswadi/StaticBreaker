package com.example.sleepaid

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.ActivityManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.example.sleepaid.preferences.AppPreferences
import java.util.Calendar

class AppWatcherService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var blockOverlayWindow: BlockOverlayWindow
    private lateinit var preferences: AppPreferences

    // This gets called when the service starts
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("SleepAid", "AppWatcherService has started")
        
        // Android 8+ REQUIRES background services to show a sticky notification
        // so the user knows an app is actively running in the background.
        startForeground(1, createNotification())

        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        blockOverlayWindow = BlockOverlayWindow(this)
        preferences = AppPreferences(this)

        // Start watching apps
        startWatching()
        
        // Tells Android "keep this running, but restart it if the OS kills it for memory"
        return START_STICKY
    }

    private fun createNotification(): Notification {
        val channelId = "sleep_aid_channel"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW 
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("SleepAid Active")
                .setContentText("Enforcing your sleep schedule.")
                .setSmallIcon(R.drawable.ic_notification_sleep)
                .setContentIntent(pendingIntent)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("SleepAid Active")
                .setContentText("Enforcing your sleep schedule.")
                .setSmallIcon(R.drawable.ic_notification_sleep)
                .setContentIntent(pendingIntent)
                .build()
        }
    }

    private fun startWatching() {
        val runnable = object : Runnable {
            override fun run() {
                val foregroundApp = getForegroundApp()
                
                if (foregroundApp != null) {
                    val savedConfigs = preferences.getAppConfigs()
                    val config = savedConfigs.find { it.packageName == foregroundApp }

                    if (config != null && config.isBlocked) {
                        val calendar = Calendar.getInstance()
                        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
                        val currentMinute = calendar.get(Calendar.MINUTE)

                        // Convert times to minutes for easier comparison
                        val currentTotalMinutes = currentHour * 60 + currentMinute
                        val startTotalMinutes = config.blockStartHour * 60 + config.blockStartMinute
                        var endTotalMinutes = config.blockEndHour * 60 + config.blockEndMinute

                        var shouldBlock = false

                        // If the end time is "less" than the start time, it means it crosses midnight (e.g. 10 PM to 7 AM)
                        if (endTotalMinutes < startTotalMinutes) {
                            if (currentTotalMinutes >= startTotalMinutes || currentTotalMinutes < endTotalMinutes) {
                                shouldBlock = true
                            }
                        } else {
                            // Normal day window (e.g. 9 AM to 5 PM)
                            if (currentTotalMinutes in startTotalMinutes until endTotalMinutes) {
                                shouldBlock = true
                            }
                        }

                        if (shouldBlock) {
                            Log.d("SleepAid", "BLOCKING: $foregroundApp")

                            blockOverlayWindow.show()

                            // Send them back to the Home Screen so they can't sit the app in the background
                            val homeIntent = Intent(Intent.ACTION_MAIN)
                            homeIntent.addCategory(Intent.CATEGORY_HOME)
                            homeIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(homeIntent)
                        } else {
                            blockOverlayWindow.hide()
                        }
                    } else if (foregroundApp != packageName) {
                        // If they app isn't blocked, or it's not even in the list, hide the overlay.
                        // (We don't want to accidentally hide it if our own app is foregrounded and crashed or something,
                        // but hiding it generally is good if we switched away from a blocked app)
                        blockOverlayWindow.hide()
                    }
                }

                // Check again in 1 second (1000 milliseconds)
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(runnable)
    }

    // This function queries Android's Usage events to find the app currently on screen
    private fun getForegroundApp(): String? {
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 10000 // Look back 10 seconds

        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        var foregroundPackageName: String? = null

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            // EventType 1 means the app was Moved to Foreground
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                foregroundPackageName = event.packageName
            }
        }
        return foregroundPackageName
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null // We don't need UI-bound communication right now
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null) // Stop checking when stopped
        Log.d("SleepAid", "AppWatcherService has stopped")
    }
}





