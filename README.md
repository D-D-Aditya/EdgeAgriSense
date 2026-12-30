# EdgeAgriSense (EASv.2.1)

**100% offline, bilingual (English & Marathi) Android rice-leaf disease screening and organic-first remedy guide powered by on-device TensorFlow Lite.**

Designed for rural paddy farming regions with weak or zero internet connectivity. The app requests **no `INTERNET` permission** — all inference, scan history, thumbnails, remedies, and voice readout stay strictly on the user's device.

---

## Key Features

- **100% Offline On-Device AI:** Runs a 4-class full-integer quantized (`INT8`) MobileNetV2 TFLite model (`eas_mobilenet_quant.tflite`, ~2.74 MB) locally on CPU with zero cloud calls.
- **Pillow-Parity Image Preprocessing:** Implements a custom separable antialiased bilinear resizer in Kotlin (`NotebookImagePreparation.kt`) to reduce aliasing and align Android preprocessing with training (`224×224` RGB).
- **CameraX 1:1 Scanner & Gallery Import:** Live square-cropped camera capture with EXIF-aware rotation handling for gallery photos.
- **4 Active Rice Leaf Classes:**
  0. Bacterial Leaf Blight (`जिवाणू करपा`)
  1. Brown Spot (`तपकिरी ठिपके`)
  2. Leaf Smut (`काजळी रोग`)
  3. Healthy Crop (`निरोगी पीक`)
- **Transparent Confidence Breakdown:** Displays predicted match probabilities for all 4 classes instead of hiding runner-up scores.
- **Bilingual UI & Organic-First Remedies:** Pure English / Marathi toggle (`ENG` / `मराठी`) with **Organic**, **Chemical**, and **Prevention** tabs stored locally in Room/SQLite.
- **Offline Voice Readout (TTS):** Uses Android `TextToSpeech` (`en-IN` / `mr-IN`) with `0.75×`, `1×`, and `1.25×` speech speed controls.
- **Local Privacy:** No accounts, no analytics, no `INTERNET` permission, and `android:allowBackup="false"` so scan history and thumbnails remain on-device.

---

## Architecture

```text
CameraX (1:1 crop) / System Photo Picker (EXIF normalized)
        │
        ▼
Separable Antialiased Bilinear Resize (224×224 uint8 RGB)
        │
        ▼
TensorFlow Lite INT8 MobileNetV2 (embedded norm: pixel/127.5 - 1)
        │
        ▼
Room / SQLite Local Remedy Lookup (English & Marathi)
        │
        ▼
Diagnosis Report UI + Full 4-Class Scores + Offline TTS + Local History
```

### Model Tensor Contract (`app/src/main/assets/preprocessing.json`)

| Tensor | Type | Shape | Scale | Zero Point | Notes |
|---|---|---|---|---|---|
| Input | `INT8` | `[1, 224, 224, 3]` | `1.0` | `-128` | RGB `0..255` quantized via `q = rgb - 128`; normalization embedded in graph |
| Output | `INT8` | `[1, 4]` | `1/256` | `-128` | Dequantized class probabilities for IDs `0..3` |

---

## Tech Stack & Requirements

- **Language:** Kotlin `2.2.10`
- **UI:** Jetpack Compose (BOM `2026.02.01`) + Material 3
- **ML Runtime:** TensorFlow Lite `2.16.1`
- **Camera:** CameraX `1.3.3` + AndroidX ExifInterface `1.3.2`
- **Local Storage:** Room `2.6.1` (KSP `2.2.10-2.0.2`)
- **Build Toolchain:** AGP `9.3.3`, Gradle `9.5.0`, JVM toolchain `25`
- **SDK:** `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`

---

## Building & Testing

1. Clone the repository:
   ```bash
   git clone https://github.com/d-d-aditya/EdgeAgriSense.git
   cd EdgeAgriSense
   ```
   *(Update the repository name above if your GitHub repo uses a different slug.)*

2. Open in Android Studio (or set `ANDROID_HOME` / let Android Studio generate `local.properties`).

3. Run local unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
   On Windows:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```

4. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```

5. Run instrumented tests (requires an attached device or emulator):
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```
   > **Note:** In debug builds, `DiseaseClassifier` saves diagnostic inspection files (`captured_crop.png`, `model_input.png`, `model_input.rgb`, `scores.json`) inside app-private storage (`files/scan_diagnostic/`) to support `DiseaseClassifierTest`. This is disabled in release builds (`BuildConfig.DEBUG`).

---

## Known Limitations & Safety Disclaimer

> **Advisory Tool Only:** EdgeAgriSense is an educational/decision-support prototype and is **not** a substitute for professional agronomic confirmation. Always verify chemical treatments and dosages with your local **Krishi Kendra** or qualified agricultural officer before spraying.

- The bundled 4-class softmax model does **not** yet include an out-of-distribution (non-leaf / unknown object) rejection gate and will still output scores across the 4 rice classes for non-leaf inputs.
- Real-world field generalization across diverse lighting, devices, and disease stages requires ongoing validation.
- Release R8 minification is currently disabled in `app/build.gradle.kts` (`optimization { enable = false }`); `app/src/main/keepRules/rules.keep` is pre-configured when you choose to enable it.
- Room currently uses `.fallbackToDestructiveMigration()` for schema upgrades.
- Offline Marathi voice readout depends on the device having `mr-IN` TTS voice data installed.

---

## Author & Attribution

Developed by **Aditya Dongre** ([`@d-d-aditya`](https://github.com/d-d-aditya)).

See [NOTICE](NOTICE) for third-party algorithm, library, and dataset attributions.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
