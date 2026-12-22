# Aim Glue

Aim Glue is a small Android Studio project demonstrating working X/Y touch-response
scaling inside its own calibration pad.

- X scales horizontal pointer movement.
- Y scales vertical pointer movement.
- Values update live and persist using SharedPreferences.
- Reset returns both values to 1.00x.

Important: Android apps cannot generally change another app's game sensitivity or
globally rewrite touch input without privileged/system-level access. This project
only applies scaling inside Aim Glue's own test pad; it does not inject input into
Free Fire or other apps.

## Build
Open this folder in Android Studio, allow Gradle sync, then choose
Build > Build Bundle(s) / APK(s) > Build APK(s).
