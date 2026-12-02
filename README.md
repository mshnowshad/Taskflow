# TaskFlow

A modern, minimalist personal task management Android app built with **Kotlin** and **Jetpack Compose**. TaskFlow helps you organize daily tasks with dynamic statistics, smart filtering, sorting, offline local persistence, and a reliable background alarm reminder system.

---

## Features

- **Adaptive Navigation Layout**
  - **Expanded screens (tablets/desktops):** Persistent sidebar drawer with live task count badges.
  - **Medium screens:** Compact Navigation Rail.
  - **Phones:** Bottom Navigation Bar + slide-out Sidebar Drawer.
  - Five dedicated sections: **Dashboard**, **My Tasks**, **Today**, **Completed**, and **Settings**.
- **Dynamic Dashboard & Statistics**
  - Upfront **Alarm Permissions & Reliability** card on the Home screen so permissions are configured before creating tasks.
  - Time-aware greeting, current date, quick profile access, and real-time search bar.
  - Interactive statistics cards for **Total Tasks**, **Completed**, **Pending**, and **Overdue** tasks, plus an animated completion progress bar.
  - **Upcoming Tasks** schedule preview with due time and reminder status.
- **Real Background Alarm System**
  - Schedule exact due times and lead-time reminders (*At task time*, *5/10/15/30 minutes before*) via `AlarmManager.setAlarmClock`.
  - Full-screen lock-screen **Alarm Ringing Screen** (`AlarmActivity`) + looping alarm sound and vibration (`AlarmRingService`) with **Dismiss Alarm** and **Snooze 5 Minutes** actions.
  - `TaskBootAndTimeReceiver` automatically restores all active task alarms after device reboot, app update, or time/timezone change.
  - Built-in **Send Test Alarm (10s)** button to verify closed-app alarm delivery anytime.
- **Full Task CRUD & Validation**
  - Create and edit tasks via a clean modal dialog with required title validation.
  - Set **Due Date** and **Task Time** using Material 3 Date and Time Pickers or quick chips.
  - Assign **Priority** (*Low*, *Medium*, *High*) and **Category** (*Work*, *Personal*, *Health*, *Finance*, *Learning*, *Errands*).
  - One-tap completion toggle with strikethrough animation and delete with **Undo** Snackbar.
- **Filtering, Search & Sorting**
  - Filter by status (*All*, *Pending*, *Completed*), priority, and category.
  - Search tasks in real time by title or description.
  - Sort by *Due Date (Earliest / Latest)*, *Priority (High to Low)*, or *Recently Added*.
- **Personalization & Local Persistence**
  - Customizes display name, theme mode (*System Default*, *Light Mode*, *Dark Mode*), and default sort order.
  - All tasks are stored locally with **Room (SQLite)** and preferences are saved with **Jetpack DataStore**.

---

## Quick Setup on Your Infinix Hot 50 Pro (1-time after installing the new APK)

1. Open **TaskFlow** — on the **Home (Dashboard)** screen (or **TaskFlow → Settings → Background Alarm Reliability**), make sure all permission rows are green:
   - **Notifications** → **Allow**
   - **Alarms & reminders** → **Enable** *(turn ON)*
   - **Battery Optimization** → **Settings → Battery → Unrestricted**
   - **Full-Screen Lock-Screen Alarm** *(Android 14+)* → **Allow** *(so the alarm screen pops open over the lock screen)*
2. In Infinix **Phone Master → App Management / Auto-start Management**, enable **Auto-start** for **TaskFlow** so alarms continue working after swiping from Recent Apps or restarting your phone.
3. Tap **Send Test Alarm (10s)** on the Home screen or in Settings, immediately close or lock your phone, and confirm the full-screen ringing alarm arrives in 10 seconds.

---

## Tech Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose + Material Design 3
- **Architecture:** MVVM (`ViewModel`, `StateFlow`, `Repository` pattern)
- **Local Storage:** Room Database (with KSP) & Jetpack DataStore Preferences
- **Background Alarms:** `AlarmManager` (`setAlarmClock`), `BroadcastReceiver` (including `BOOT_COMPLETED`), `ForegroundService` (`mediaPlayback`), `MediaPlayer` (`USAGE_ALARM`), Lock-screen `AlarmActivity`
- **Concurrency:** Kotlin Coroutines & Flow
- **Typography:** Plus Jakarta Sans & Inter (bundled local `.ttf` fonts)
- **Testing:** JUnit 4, Kotlin Coroutines Test

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── data/
│   ├── local/
│   │   ├── SettingsDataStore.kt
│   │   ├── TaskDao.kt
│   │   ├── TaskDatabase.kt
│   │   └── TaskEntity.kt
│   ├── model/
│   │   └── TaskModels.kt
│   └── repository/
│       └── TaskRepository.kt
├── notifications/
│   ├── AlarmActivity.kt
│   ├── AlarmRingService.kt
│   ├── TaskBootAndTimeReceiver.kt
│   ├── TaskReminderManager.kt
│   ├── TaskReminderReceiver.kt
│   └── TaskReminderScheduler.kt
├── ui/
│   ├── TaskFlowApp.kt
│   ├── TaskFlowViewModel.kt
│   ├── components/
│   │   ├── AlarmReliabilitySection.kt
│   │   ├── TaskEditorDialog.kt
│   │   └── TaskFlowComponents.kt
│   ├── screens/
│   │   └── SettingsScreen.kt
│   └── theme/
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
└── util/
    └── DateUtils.kt
```

---

## Getting Started

### Prerequisites

- Android Studio (Meerkat or newer recommended)
- JDK 11+
- Android SDK (compileSdk 36, minSdk 24)

### Build & Run

1. Open the project in Android Studio or run via Gradle:
   ```bash
   ./gradlew assembleDebug
   ```
2. Run unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest
   ```
3. Install `APK_DOWNLOAD/app-debug.apk` on your Android device or run the `app` module from Android Studio.
