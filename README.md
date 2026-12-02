# CareLog

CareLog is a native Android application built with Kotlin. It helps users keep personal health details, measurements, medication schedules, and appointment notes together on their device.

> **Health disclaimer:** CareLog is a personal record-keeping tool. It does not diagnose conditions, recommend treatment, or replace advice from a qualified healthcare professional.

## Features

- **Health profile:** Save your name and an optional emergency contact.
- **Health measurements:** Record blood pressure, pulse, and body weight with the date and optional notes.
- **Medication list:** Save medication names, dosage instructions, and a daily reminder time.
- **Medication notifications:** Schedule approximate daily reminders. Notifications require permission on Android 13 and later.
- **Appointments:** Save appointment date and time, provider, location, and notes.
- **Overview and history:** See recent readings, record counts, and the next saved appointment.

## Technology

- Kotlin
- Android SDK (compile/target SDK 35; minimum Android 6.0 / API 23)
- SQLite for on-device records
- Android `AlarmManager` and notifications for medication reminders
- Android Views for the user interface

The app does not require an account or a network connection. Profile details are stored in Android preferences; measurements, medications, and appointments are stored in a local SQLite database. Data is specific to the device and is not synced or backed up by the app.

## Open in Android Studio

1. Open Android Studio and choose **Open**.
2. Select the CareLog repository folder.
3. Allow Android Studio to sync the Gradle project and install any requested Android SDK components.
4. Choose an Android emulator or connect a device with USB debugging enabled.
5. Select the `app` run configuration and press **Run**.

The project is configured for Gradle 9.5.0 in `gradle/wrapper/gradle-wrapper.properties`, which is required by the Android Gradle Plugin version used here. If Android Studio reports a missing Gradle class during sync, check **Settings > Build, Execution, Deployment > Build Tools > Gradle** and ensure the project uses Gradle 9.5.0 or newer. This repository does not currently include the Gradle wrapper launch scripts.

## Build a debug APK

From Android Studio, select **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The generated APK is placed under:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Reminders

Enter medication reminder times using 24-hour `HH:mm` format (for example, `08:30`). CareLog schedules a daily approximate alarm and restores saved reminders after the device restarts. On Android 13 and later, allow notifications when prompted; otherwise the reminder notification cannot be shown.

## Current scope

CareLog is an offline, single-device project app. It currently does not provide cloud sync, user accounts, appointment notifications, data export, or medical advice.
