# Namma Platform

Kotlin Android app for the MindMatrix VTU internship brief: a Kannada-first local railway station guide for small stations.

## Features

- Select a live station.
- Show only the next 3 trains to avoid clutter.
- Display platform number clearly in a high-contrast blue/yellow interface.
- Show a horizontal coach sequence strip, including General and Ladies coach positions.
- Speak the selected train announcement using Android TextToSpeech with Kannada locale.
- Store sample train and coach data in `app/src/main/assets/stations.json`.

## Build

Open the folder in Android Studio and run the `app` configuration, or build from terminal:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK will be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

If Gradle says `SDK location not found`, install the Android SDK through Android Studio and set `ANDROID_HOME`, or create a `local.properties` file with:

```properties
sdk.dir=C\:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk
```
