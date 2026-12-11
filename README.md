# DAYFLOW

**Your Day. Your Plan. Your Flow.**

DAYFLOW is a native Android productivity application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Hilt, WorkManager, AlarmManager, and Jetpack Glance widgets (targeting Android 13 / API 33+).

## Features
- **Home Dashboard**: Time-of-day greeting, daily completion progress ring, completed/pending/overdue counts, top 3 focus tasks, today's tasks, upcoming tasks, and productivity overview.
- **Calendar**: Month, Week, and Day views with category-colored indicators, overdue rescheduling, and long-press drag-and-drop scheduling across dates and time slots.
- **Task Management**: Quick Add & full editor, priorities, categories, subtasks, multiple reminders, recurring rules (daily, weekly, monthly, custom days), ongoing/pending/completed/overdue statuses, search, filters, and sorting.
- **Notifications & Reminders**: Exact `AlarmManager` scheduling (with inexact fallback), `Complete` / `Snooze 15m` / `Open` actions, WorkManager morning agenda & evening summaries, and reboot/timezone restoration.
- **Built-in Notes**: Offline notes with debounced auto-save, pinning, categories/tags, search, and task linking.
- **Android Home-Screen Widgets (Jetpack Glance)**: Small (progress), Medium (interactive task list), and Large (daily agenda + priority indicators + upcoming + Quick Add) widgets supporting light/dark themes.
- **Productivity Analytics**: Room-backed daily/monthly completion stats, 7-day bar chart, category distribution, streaks, and most productive days.
- **Focus Mode**: Persistent countdown timer across screens with task linking and daily focus history.
- **Local Backup & Restore**: Storage Access Framework JSON export and validated Merge/Replace restore.

## Build
```bash
./gradlew testDebugUnitTest assembleDebug
```
