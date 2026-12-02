# TaskFlow

A modern, minimalist personal task management Android app built with **Kotlin** and **Jetpack Compose**. TaskFlow helps you organize daily tasks with dynamic statistics, smart filtering, sorting, and offline local persistence.

---

## Features

- **Adaptive Navigation Layout**
  - **Expanded screens (tablets/desktops):** Persistent sidebar drawer with live task count badges.
  - **Medium screens:** Compact Navigation Rail.
  - **Phones:** Bottom Navigation Bar + slide-out Sidebar Drawer.
  - Five dedicated sections: **Dashboard**, **My Tasks**, **Today**, **Completed**, and **Settings**.
- **Dynamic Dashboard & Statistics**
  - Time-aware greeting, current date, quick profile access, and real-time search bar.
  - Interactive statistics cards for **Total Tasks**, **Completed**, **Pending**, and **Overdue** tasks, plus an animated completion progress bar.
- **Full Task CRUD & Validation**
  - Create and edit tasks via a clean modal dialog with required title validation.
  - Set **Due Date** using a Material 3 Date Picker or quick chips (*Today*, *Tomorrow*, *Next Week*, *No Date*).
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

## Tech Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose + Material Design 3
- **Architecture:** MVVM (`ViewModel`, `StateFlow`, `Repository` pattern)
- **Local Storage:** Room Database (with KSP) & Jetpack DataStore Preferences
- **Concurrency:** Kotlin Coroutines & Flow
- **Typography:** Plus Jakarta Sans & Inter (bundled local `.ttf` fonts)
- **Testing:** JUnit 4, Kotlin Coroutines Test, Robolectric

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
├── ui/
│   ├── TaskFlowApp.kt
│   ├── TaskFlowViewModel.kt
│   ├── components/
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
   ./gradlew :app:testDebugUnitTest
   ```
3. Install and launch on a connected device or emulator (`app` module).
