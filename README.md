# NOVA XR — Spatial Computing Android OS

NOVA XR is a native Kotlin + Jetpack Compose Android application combining a futuristic **Normal Mode** spatial desktop and a **VR Mode** stereoscopic split-screen environment designed for inexpensive smartphone VR Box headsets (~₹200).

## Build Status Note
This archive contains the **complete, buildable Android Studio source project**. The `.apk` binary has **not** yet been compiled because the generation sandbox does not have the Android SDK or Gradle build tools installed.

## Architecture & Technologies
- **UI & Windowing**: Kotlin + Jetpack Compose (Material 3)
- **3DoF Head Tracking**: Android `SensorManager` (`TYPE_GAME_ROTATION_VECTOR` / `TYPE_ROTATION_VECTOR` with Gyroscope + Accelerometer complementary fallback)
- **Camera Passthrough**: Android `CameraX` (`PreviewView`, `ProcessCameraProvider`)
- **3D Studio & Drawing**: Embedded HTML5/WebGL Canvas engine (`assets/spatial_studio.html`) with `.obj` export
- **Voice & AI**: Android `SpeechRecognizer` + `TextToSpeech` + local command router + optional Gemini API
- **Live Data**: Open-Meteo Weather API (no key required) & optional Finnhub Stock API

## How to Build the APK (Android Studio or CLI)
1. Extract `NOVA_XR_Android_Project.zip`.
2. Open the `NOVA_XR` folder in **Android Studio** (Hedgehog / Iguana / Jellyfish or newer).
3. Wait for **Gradle Sync** to download dependencies (requires internet).
4. Build the APK:
   - Menu: **Build → Build Bundle(s) / APK(s) → Build APK(s)**
   - Or via terminal inside `NOVA_XR/`:
     ```bash
     ./gradlew assembleDebug
     ```
5. Output APK path:
   `app/build/outputs/apk/debug/app-debug.apk`

## Installation Instructions
- **USB (ADB)**:
  ```bash
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```
- **Direct Phone Install**: Copy `app-debug.apk` to your Android phone and tap it to install (enable *Install unknown apps* if prompted).

## VR Box Compatibility & Limitations
- **3DoF Only**: Standard smartphone sensors (gyroscope + accelerometer) provide **3DoF rotational tracking** (yaw, pitch, roll), not 6DoF room-scale positional tracking.
- **Camera Passthrough**: Standard ₹200 VR Box headsets have an opaque front cover that blocks the rear camera. Use **VR Env** mode when the camera is covered, or **MR Cam** only if your headset has a rear camera cutout or removable front panel.
- **Controller-Free Interaction**: Use **Gaze Dwell** (look at a floating window until the reticle ring fills), or tap controls before inserting the phone into the headset.

## Troubleshooting
- **Gradle Sync Fails**: Ensure JDK 17 is selected in *Settings → Build, Execution, Deployment → Build Tools → Gradle*.
- **No Head Tracking in VR Mode**: Your phone may lack a hardware gyroscope; NOVA XR automatically falls back to accelerometer tilt or touch/preset navigation.
- **Stocks Show API Prompt**: Add a free Finnhub API key in *System Settings → Optional API Keys*. No fake prices are ever displayed.
