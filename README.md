# Yuki School

Yuki School is an Android-first personal school companion built with Kotlin and Jetpack Compose.

## Version 1.0 scope

- Dark graphite interface with ice-blue and violet accents.
- Personal homework list: add tasks, subject, due-date text, notes, mark completed.
- Grade journal: add marks, dates and notes; calculate the average of entered marks.
- Local document library: import files from Android's document picker or share attachments into the app; copy imported files into app-private storage and open them with another installed app.
- Study helper handoff: compose a structured, step-by-step explanation prompt and share it to an installed AI assistant.

## Important integration boundary

This version does **not** claim automatic synchronization with the government "Моя школа" service. It imports files only when the user explicitly shares or selects them. Grades and homework can be entered manually. Direct service synchronization must wait for an official, permitted API or integration route. The app does not request or store Gosuslugi passwords, session cookies, or access tokens.

## Technical

- Native Android application (not a WebView wrapper).
- Kotlin, Jetpack Compose, Material 3.
- minSdk 26, targetSdk 35.
- Version name 1.0.0, version code 100.
- GitHub Actions builds a debug APK on pushes to `main`.

## Build

Open the project in Android Studio and run the `app` configuration, or run:

```bash
gradle assembleDebug
```

The CI artifact is named `yuki-school-debug` and is published after a successful workflow run.

## Privacy

Homework, grades and imported files are stored locally in the app's private storage. No school credentials are collected. Uninstalling the app removes its private local data unless Android backup restores it.
