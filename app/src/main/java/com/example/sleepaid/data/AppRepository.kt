package com.example.sleepaid.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val name: String,
    val icon: Drawable,
    var isBlocked: Boolean = false,
    var blockStartHour: Int = 22, // Default 10 PM
    var blockStartMinute: Int = 0,
    var blockEndHour: Int = 7,    // Default 7 AM
    var blockEndMinute: Int = 0
)

class AppRepository(private val context: Context) {
    
    fun getInstalledApps(): List<InstalledApp> {
        val packageManager = context.packageManager
        // Get all installed packages
        val packages = packageManager.getInstalledPackages(PackageManager.GET_META_DATA)
        
        val appList = mutableListOf<InstalledApp>()
        
        for (packageInfo in packages) {
            // We only want to show apps that the user actually launched, not invisible system services
            val startIntent = packageManager.getLaunchIntentForPackage(packageInfo.packageName)
            // We also don't want the user to block our own app!
            if (startIntent != null && packageInfo.packageName != context.packageName) {
                
                val appName = packageInfo.applicationInfo?.loadLabel(packageManager)?.toString() ?: packageInfo.packageName
                val icon = packageInfo.applicationInfo?.loadIcon(packageManager)
                
                if (icon != null) {
                    appList.add(
                        InstalledApp(
                            packageName = packageInfo.packageName,
                            name = appName,
                            icon = icon
                        )
                    )
                }
            }
        }
        
        // Return sorted alphabetically
        return appList.sortedBy { it.name.lowercase() }
    }
}
