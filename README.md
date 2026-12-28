# StaticBreaker

**Reclaim your sleep, focus, and presence—on your own schedule.**

StaticBreaker is a lightweight, standalone Android app that blocks distracting apps during the specific time windows you choose.

## Why StaticBreaker?

StaticBreaker started out as a personal fix for late-night doomscrolling that was wrecking my sleep schedule. Very quickly, it became clear it's useful for much more than bedtime—meetings, deep work, or simply being present with family and friends.

Social media and infinite feeds are engineered to keep us hooked. That's not our fault, but we *can* use simple tools to give those apps less of our time.

## How It's Different from Android's Digital Wellbeing

* **Schedules instead of daily time limits:** If you spend time chatting with friends in messaging or social apps, daily timers get in the way—you don't want to get locked out mid-conversation just because you hit a 30-minute quota. StaticBreaker lets you set **time windows** (including overnight schedules) per app, so you decide *when* an app is off-limits and when it's free to use.
* **Zero data collection:** StaticBreaker is a standalone app that does not collect, track, or send any data about you or the apps you use. No accounts, no analytics, no cloud sync—all your app selections and schedules stay locally on your device.
* **Does one thing and just works:** When a scheduled block is active and you open a blocked app, StaticBreaker immediately puts up a full-screen break overlay and returns you to your home screen.

## How It Works

1. Pick the apps you want to pause and set one or more time schedules for each.
2. Grant the required permissions so StaticBreaker can enforce your schedules in the background.
3. Toggle StaticBreaker **ON**. During active windows, opening a blocked app triggers a brief full-screen `"You're taking a Static break."` overlay and sends you back to the home screen.

## Permissions

StaticBreaker only requests permissions needed for core blocking functionality—everything is processed strictly on-device:

* **Usage Access (`PACKAGE_USAGE_STATS`):** Detects which app is currently in the foreground so StaticBreaker knows when to step in.
* **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`):** Draws the full-screen break overlay when a blocked app is opened during an active schedule.
* **Notifications (`POST_NOTIFICATIONS`, Android 13+):** Displays the persistent foreground service notification so Android keeps StaticBreaker running reliably in the background.

## Building from Source

Open the project in Android Studio, or build and install a debug APK from the command line:

```bash
# Windows
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug

# macOS / Linux
./gradlew assembleDebug
./gradlew installDebug
```

* **Minimum SDK:** Android 8.0 (API 26)
* **Package / Application ID:** `com.StaticBreaker.StaticBreak`
