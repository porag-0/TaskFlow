# TaskFlow 📱✨

A modern, offline-first Android task and workflow management application built with **Jetpack Compose**, **Material Design 3**, and **Room Database**.

---

## 📦 Direct APK Download
The pre-compiled debug APK is included directly in this repository:
- **File**: [`TaskFlow.apk`](./TaskFlow.apk)
- **Architecture**: Android 8.0+ (API level 26+)
- **Size**: ~27 MB

### How to Install on Android
1. Download **`TaskFlow.apk`** to your Android device.
2. Open the downloaded file from your device's file manager or downloads notification.
3. If prompted, allow "Install from Unknown Sources" for your browser/file manager.
4. Tap **Install** and launch **TaskFlow**!

---

## 🌟 Key Features

### 📸 Camera & Photo Attachments
- **Direct Camera Capture**: Take photos of whiteboards, receipts, documents, or physical notes directly within the app using the device camera.
- **Local App Storage**: Captured photos are saved directly in app-internal storage (`task_attachments/`) and linked to tasks.
- **Photo Picker & Files**: Attach existing gallery photos or documents with custom per-attachment notes.
- **In-App Fullscreen Viewer**: Pinch-to-zoom, pan, share, and view high-resolution photo attachments.

### ⏰ Alarm-Style Ringing Reminders
- **Persistent Ringtone**: Rings continuously using the system alarm audio stream and synchronized vibration patterns until acknowledged or dismissed.
- **Lock Screen Heads-Up Notification**: Includes instant action buttons:
  - **Stop Alarm**: Silences ringing immediately.
  - **Done**: Completes the task and silences the alarm.
  - **Snooze (+10m)**: Reschedules for 10 minutes later.
- **Configurable Settings**: Toggle alarm mode and select ring durations (15s, 30s, 60s, 120s) with an instant test button in Preferences.

### 🎨 Warm Orange Aesthetic
- Tailored Material 3 palette featuring vibrant orange (`#FF6D00`), warm amber, and pastel metric badges.
- Dynamic dashboard with date headers, "Due Today", "Overdue", and "Completed" quick-filter metric cards.
- Custom vector app branding and adaptive launcher icons.

### 🗄️ Offline-First Room Architecture
- Local persistence for tasks, subtasks, categories, attachments, and user profiles.
- Category filters (Work, Study, Personal, Fitness, etc.) with custom color tags.
- Bulk actions: batch complete, batch delete, search, and priority sorting.

---

## 🛠️ Building from Source

```bash
# Clone repository
git clone <repository-url>
cd <repository-directory>

# Build debug APK
gradle :app:assembleDebug

# The generated APK will be located at:
# app/build/outputs/apk/debug/app-debug.apk
```
