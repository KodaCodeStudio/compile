# रोज़ दो (Roz Do)

A small, offline-first Android app for choosing and finishing up to two tasks each day.

## What it does

- Keeps each day's tasks separate and saves them on the device.
- Lets you add, edit, complete, and remove tasks. The daily limit is two.
- Shows today's progress, completed task count, and consecutive completed-day streak.
- Uses a Hindi-first interface and needs no account, server, or network permission.

## Build

The Android project uses Java and the Android Gradle Plugin. From this directory, run:

```sh
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions builds and uploads this APK as the `roz-do-debug-apk` artifact whenever files under `android/` change.
