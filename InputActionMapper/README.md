# Input Action Mapper

An Android app that maps mouse/pointer button triggers to automated taps at specific
screen coordinates, using an `AccessibilityService` to dispatch the taps.

- **Language:** Kotlin (null-safe)
- **UI:** Jetpack Compose + Material 3
- **Persistence:** Room (SQLite)
- **Async:** Kotlin coroutines
- **minSdk:** 24 · **targetSdk / compileSdk:** 35

## Features

1. **Mappings list** — every saved mapping shows its trigger type (Left/Right/Middle
   click), the `(x, y)` coordinate, and the creation timestamp, with per-item
   enable/disable, edit, and delete controls.
2. **Two-step add/edit flow** — Step 1 picks the trigger type via radio buttons;
   Step 2 accepts `x` (0–2560) and `y` (0–1440) with a **live visual preview** of where
   the coordinate lands, plus inline validation.
3. **Accessibility service** — detects pointer button triggers and dispatches a tap at
   the mapped coordinate via `dispatchGesture`, with 100 ms vibration feedback and full
   `Log` output for every detection and execution.
4. **Settings screen** — shows service running/stopped status, deep-links to the system
   Accessibility settings to enable/disable the service, and a **Run test action** button
   to verify the trigger → tap pipeline.
5. **Room database** — table `action_mappings` with columns `id`, `trigger_type`,
   `coordinate_x`, `coordinate_y`, `created_at`, `is_enabled`.

## Build & run

Requires the **Android SDK** (with an installed platform for API 35 and build-tools) and
**JDK 17**. From the `InputActionMapper/` directory:

```bash
# Point the build at your SDK (or set ANDROID_HOME / ANDROID_SDK_ROOT):
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# Debug build + install on a connected device/emulator:
./gradlew installDebug

# Release APK (minification + resource shrinking enabled):
./gradlew assembleRelease
# -> app/build/outputs/apk/release/app-release-unsigned.apk
```

The release build is unsigned; sign it with your own keystore (or configure a
`signingConfig`) before distribution.

### Tests

```bash
./gradlew testDebugUnitTest          # coordinate validation + trigger parsing (JVM)
./gradlew connectedDebugAndroidTest  # Room DAO tests (needs a device/emulator)
```

## Enabling the service

Automated taps require the accessibility service to be turned on by the user:

1. Open the app → **Settings** tab → **Enable service** (opens system Accessibility settings).
2. Enable **Input Action Mapper Service** and accept the consent dialog.
3. Return to the app; the status flips to **running**. Use **Run test action** to confirm.

## Notes on the original specification

A few items from the spec were adjusted so the project actually compiles and behaves
correctly on Android:

- **`BIND_ACCESSIBILITY_SERVICE`** is a system-held signature permission, not a
  `<uses-permission>`. It is declared as the service's `android:permission` (which is the
  correct wiring) rather than requested by the app.
- **`ACCESS_INPUT_DEVICE`** is a private/system-signature permission that a normal
  third-party app cannot hold, so it is omitted.
- Coordinate taps use **`AccessibilityService.dispatchGesture`** (the API that can tap an
  arbitrary `(x, y)`), not `performGlobalAction`, which only fires fixed system actions.
- **Real mouse-button detection** is delivered to accessibility services as pointer
  `MotionEvent`s only on **API 34+** (`flagSendMotionEvents`). On that path the service
  reacts to primary/secondary/tertiary button presses. On older devices — and for
  verification everywhere — the in-app **Run test action** button (an app-internal
  broadcast) drives the same trigger → tap pipeline.
