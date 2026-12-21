# LUMEN — Premium Android Flashlight

LUMEN is a native Android flashlight app built with Kotlin, Jetpack Compose, Material 3, Camera2, coroutines, and Preferences DataStore. The hardware torch is controlled directly; screen brightness is never presented as a substitute for dimming the LED.

## Features

- One-touch Camera2 flashlight control with Android 13+ variable torch strength when the device reports multiple supported levels.
- Strobe with slow, medium, fast, and custom 1–12 Hz settings; repeating international SOS.
- Full-screen screen light with adjustable display brightness and six colors.
- A hardware diagnostics screen in Settings with device identity, Android release, flash/strength capability, and current torch state.
- Ongoing flashlight notification with an off action, plus a Quick Settings tile.
- Persisted theme, haptics, sound, brightness, screen-light, strobe, and battery-warning preferences.
- Up to 30 named local presets, battery status, and approximate activation/usage statistics.
- Dark, light, and system themes; animated first-launch experience; accessible Compose controls.

## Build

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0, and network access to Google Maven (`dl.google.com` / `maven.google.com`) for Android Gradle Plugin and AndroidX artifacts.

In Android Studio, install **Android SDK Platform 35**, **Android SDK Build-Tools 35.0.0**, and **Android SDK Platform-Tools** from **Tools → SDK Manager**. Alternatively, with the Android command-line tools installed:

```sh
sdkmanager --install "platforms;android-35" "build-tools;35.0.0" "platform-tools"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export JAVA_HOME="/path/to/jdk-17"
```

GitHub Actions installs the required JDK and Android SDK packages, runs the unit tests and debug build on pushes and pull requests, and publishes the APK as the `lumen-debug-apk` workflow artifact when the build succeeds.

On a Motorola Moto G Play (2024), enable USB debugging, connect and authorize the phone, then confirm `adb devices -l` lists it before installing.

```sh
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
./gradlew assembleDebug
```

`connectedDebugAndroidTest` requires a connected Android device or emulator.

Install the debug build on a connected device with:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.lumen.flashlight/.MainActivity
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Hardware and permission notes

- Android's Camera2 torch controls require the runtime `CAMERA` permission. LUMEN does not open a camera preview or capture images.
- LED dimming is available only on Android 13+ devices that report a maximum torch strength greater than one. Other devices retain working on/off control and show fixed hardware output; no software dimming is faked.
- Devices without a camera flash can still use Screen Light.
- Strobe and SOS require camera-flash hardware and stop when their mode is left. The torch notification and Quick Settings tile provide off controls while the app is in use.
- Android 13+ notification permission enables the notification in the notification drawer. If denied, torch use remains available, though Android may hide the notification.
- Battery and flashlight usage statistics are local estimates; session duration and accumulated use are approximate.
- Camera characteristics and flash output must be verified on the target Moto G Play (2024); no physical device was available to this build environment.

## Testing

Local unit tests cover strength conversion/capability detection, SOS timing, torch state transitions, and strobe cancellation. An Android instrumentation test covers DataStore updates. Physical flashlight output, vendor strength levels, notification policy, and Quick Settings behavior require testing on real Android hardware; they have not been verified in this build environment.
