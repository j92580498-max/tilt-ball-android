# Tilt Ball — Android 4.0.3 starter

Minimal, original tilt-controlled ball game written for very old Android hardware.
Targets Android 4.0.3 Ice Cream Sandwich (API 15) on the **Qualcomm MSM7225A**
(ARMv7-A, Adreno 200, OpenGL ES 2.0).

This repository is a **clean-room starter project** — it does not contain any
assets, code, or binaries from any third-party game. It is provided as a
buildable shell on which you can build your own tilt-ball clone.

## Requirements

- JDK 17
- Android SDK platform-tools, build-tools 34.0.0, platform android-34
- Gradle 8.7 (project ships a wrapper, no manual install needed)

## Build

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

To install on a connected device:

```bash
./gradlew installDebug
```

## Targeting MSM7225A

`app/build.gradle` is configured with:

- `minSdkVersion 15` (Android 4.0.3)
- `targetSdkVersion 19` (avoids Java 8 desugaring requirements that break old runtimes)
- `ndk { abiFilters 'armeabi-v7a' }` (the only ABI the MSM7225A understands)
- OpenGL ES 2.0 enabled in the manifest
- No AndroidX (AndroidX requires API 19+ and bloats binary size)

## What's included

- `MainActivity` — locks orientation to landscape, claims the accelerometer.
- `GameView` — `GLSurfaceView` configured for ES 2.0.
- `GameRenderer` — minimal renderer that draws a tilting floor and a ball.
- `World` / `Ball` / `Floor` — pure Java tilt physics (Euler integration, AABB floor).
- `SensorBridge` — feeds `Sensor.TYPE_ACCELEROMETER` deltas into the world.

## What's NOT included

- Any assets, levels, sound or art from any commercial game.
- Online services, account systems, ads.

## License

MIT — see [LICENSE](./LICENSE).
