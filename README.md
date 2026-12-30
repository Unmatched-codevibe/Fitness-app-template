# Track M'Fit

An Android app written in Kotlin with Jetpack Compose. The UI uses a near-black background with lime and green accents. The launcher mark is a green tile with white `Tm'F` lettering.

## Features

- Daily dashboard for protein, fibre, calories, distance and Health Connect steps
- Workout screen with a stopwatch, rep counter, run/cycle distance and rough calorie estimates
- Foreground GPS distance tracking for runs and rides, with a local route trace and accuracy status
- Searchable Indian food log with editable gram portions
- Food rows show protein, dietary fibre and energy per 100 g
- Screenshot previews in [`screenshots/`](screenshots/)

The calorie figures for exercise are rough defaults (60 kcal/km for running, 32 kcal/km for cycling, and 1 kcal per counted rep). They are not personal measurements. The food tracker uses a 100 g protein target as a starter value.

## Food data

Raw ingredient figures are based on ICMR–NIN's *Indian Food Composition Tables 2017* (IFCT), Table 1. The table reports edible portion per 100 g. Rice and pulses shown as dry/raw must not be confused with the same weight after cooking. Roti, cooked rice, dal and khichdi are clearly marked as recipe estimates because water, oil and recipe proportions change the values.

## Build

The project includes the Gradle wrapper. On Windows, run `gradlew.bat assembleDebug`; on macOS/Linux, run `./gradlew assembleDebug`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The app targets Android SDK 36 and uses Android Gradle Plugin 9.0.0 with Kotlin 2.2.20.

GPS starts only after the user grants location permission and taps **Start GPS**. Keep the workout screen open while tracking; the route trace is drawn locally and no map service key is needed. Health Connect steps are optional and require the provider app/service on the device plus user permission. Google Fit's legacy APIs are being phased out; the app uses Health Connect for Android health data.
