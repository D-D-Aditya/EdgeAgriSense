<div align="center">
  <img src="app/src/main/res/drawable-nodpi/eas_logo_emblem.png" alt="EdgeAgriSense Logo" width="128" />

  <h1>EdgeAgriSense (EASv.2.1)</h1>

  <p><strong>100% offline, bilingual (English &amp; Marathi) Android rice-leaf disease screening and organic-first remedy guide powered by an on-device 4-class INT8 MobileNetV2 model.</strong></p>

  <p>
    <a href="https://github.com/D-D-Aditya/EdgeAgriSense/actions/workflows/android-ci.yml"><img src="https://github.com/D-D-Aditya/EdgeAgriSense/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" /></a>
    <img src="https://img.shields.io/badge/Android-API%2026%2B-0D5229?logo=android&logoColor=white" alt="Android API 26+" />
    <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2.10" />
    <img src="https://img.shields.io/badge/TFLite-INT8%204--Class-FF6F00?logo=tensorflow&logoColor=white" alt="TFLite INT8 4-Class" />
    <img src="https://img.shields.io/badge/Offline-Zero%20Internet-6A9E38" alt="Offline Zero Internet" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-C6A44B" alt="Apache 2.0 License" /></a>
  </p>
</div>

---

## Overview

**EdgeAgriSense** helps paddy farmers and learners screen rice-leaf conditions directly on an Android smartphone — **with zero internet dependency**. Built for rural agricultural areas where mobile networks drop or disappear, the app requests **no `INTERNET` permission**: every prediction, crop thumbnail, scan record, remedy guide, and voice readout stays strictly on the device.

> **Version 2.1.0 (`versionCode = 3`)** activates the **4-class full-integer quantized (`INT8`) MobileNetV2** model with Pillow-parity antialiased image resizing, pure single-language English/Marathi UI switching, **Organic-first** remedy tabs, and `0.75× / 1× / 1.25×` offline Text-to-Speech (TTS) speed controls.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/splash.jpg" alt="Splash Screen" width="18%" />
  <img src="docs/screenshots/home.jpg" alt="Home Screen" width="18%" />
  <img src="docs/screenshots/remedy_report.jpg" alt="Diagnosis Report & Remedies" width="18%" />
  <img src="docs/screenshots/disease_guide.jpg" alt="Disease Guide" width="18%" />
  <img src="docs/screenshots/about.jpg" alt="About & On-Device Architecture" width="18%" />
</p>

<p align="center">
  <sub><i>Splash • Home • Symptoms, TTS &amp; Remedies • Offline Disease Guide • About</i></sub><br />
  <sub><i>Note: UI screenshots above were captured from the EAS v2.0 preview build (top status bars cropped). In v2.1.0, English/Marathi copy is cleanly separated per toggle, <b>Organic</b> opens first in the remedy tabs, and TTS includes 0.75× / 1× / 1.25× speed controls.</i></sub>
</p>

---

## Key Features

- **100% Offline On-Device Inference:** Runs a 4-class `INT8` MobileNetV2 TFLite model (`eas_mobilenet_quant.tflite`, 2.61 MiB / 2,736,072 bytes) locally on 2 CPU threads — ₹0 per scan and zero cloud uploads.
- **4 Active Rice Leaf Classes:** Screens for *Bacterial Leaf Blight*, *Brown Spot*, *Leaf Smut*, and *Healthy Crop* — never hides runner-up class probabilities.
- **Pillow-Parity Image Preparation:** Custom separable antialiased bilinear resizer in Kotlin (`NotebookImagePreparation.kt`) avoids Android `createScaledBitmap` aliasing and keeps pixel preprocessing faithful to Python Pillow's `Resample.c`.
- **CameraX 1:1 Scanner & Gallery Import:** Live square-viewport capture with torch toggle, plus EXIF-normalized system Photo Picker import.
- **Bilingual UI (English & Marathi):** Instant `ENG` / `मराठी` toggle with pure single-language screens (brand name and developer credit stay English).
- **Organic-First Offline Remedy Guide:** Searchable Room/SQLite knowledge base with **Organic**, **Chemical**, and **Prevention** tabs plus a persistent Krishi Kendra safety advisory.
- **Offline Voice Readout (TTS):** Uses Android's built-in `TextToSpeech` (`en-IN` / `mr-IN`) with `0.75×`, `1×`, and `1.25×` speech rate controls.
- **Local Scan History:** Saves 1:1 thumbnails, timestamps, confidence breakdowns, and source (`Camera` / `Gallery`) locally with category filters and instant thumbnail caching.
- **Shareable Text Report:** Exports diagnosis summary, confidence, symptoms, and treatment text via Android's share sheet for review with agricultural officers when back online.

---

## 4-Class On-Device AI Model

The app bundles `app/src/main/assets/eas_mobilenet_quant.tflite`, built using **MobileNetV2 transfer learning** (ImageNet-pretrained backbone + custom 4-class softmax head) and exported as a **full-integer quantized (`INT8`) TensorFlow Lite** model.

### Supported Classes (`app/src/main/assets/labels.json` & `disease_knowledge.json`)

| ID | Folder Key | English Name | Marathi Name | Category | Risk Severity |
|---:|---|---|---|---|---|
| `0` | `Bacterial leaf blight` | Bacterial Leaf Blight | जिवाणू करपा | Bacterial | High Risk |
| `1` | `Brown spot` | Brown Spot | तपकिरी ठिपके | Fungal | Moderate Risk |
| `2` | `Leaf smut` | Leaf Smut | काजळी रोग | Fungal | Moderate Risk |
| `3` | `healthy` | Healthy Crop | निरोगी पीक | Healthy | Healthy |

### Tensor Contract (`app/src/main/assets/preprocessing.json`)

Verified automatically by [`DiseaseClassifierTest.kt`](app/src/androidTest/java/com/example/edgeagrisense/ml/DiseaseClassifierTest.kt):

| Tensor | Data Type | Shape | Scale | Zero Point | Mapping |
|---|---|---|---|---|---|
| Input | `INT8` | `[1, 224, 224, 3]` | `1.0` | `-128` | `q = uint8_rgb - 128` (RGB `0..255`; `pixel/127.5 - 1` embedded in graph) |
| Output | `INT8` | `[1, 4]` | `1/256` | `-128` | `prob = (q + 128) / 256` (dequantized probabilities summing to ~`1.0`) |

### Training Dataset Context & Transparency

- Trained on curated 4-class rice leaf imagery incorporating the **Rice Leaf Diseases** dataset (`vbookshelf/rice-leaf-diseases` on Kaggle / UCI Machine Learning Repository) merged with a larger healthy-leaf subset:
  - **40** *Bacterial leaf blight* • **40** *Brown spot* • **40** *Leaf smut* • **350** *Healthy* (470 total images; class imbalance noted)
- **Important:** Automated unit and instrumentation tests verify *implementation parity* (quantization math, rotation/cropping, Pillow-exact resizing, and runtime tensor contracts) — **not** real-world field diagnostic accuracy. See [Known Limitations](#known-limitations--safety-disclaimer) below.

---

## Architecture & Engineering Highlights

```text
  CameraX (1:1 ViewPort)   OR   System Photo Picker (EXIF Orientation)
            │                              │
            └──────────────┬───────────────┘
                           ▼
        Upright Crop & Center-Square Normalization
                  (CapturedImage.kt)
                           ▼
   Separable Antialiased Bilinear Resize → 224×224 uint8 RGB
             (NotebookImagePreparation.kt)
                           ▼
    Signed INT8 Quantization (scale=1, zero_point=-128)
                 (Int8Quantization.kt)
                           ▼
  TensorFlow Lite Interpreter • MobileNetV2 (2 CPU threads)
       eas_mobilenet_quant.tflite  [2,736,072 bytes]
                           ▼
     Signed INT8 Dequantization (scale=1/256, zp=-128)
                (DiseaseClassifier.kt)
                           ▼
    Room / SQLite Local Remedy Lookup (EN & MR) + History
     (AppDatabase.kt • ScanStorage.kt • OfflineTtsManager.kt)
```

### Key Engineering Fixes Built into EASv.2.1

1. **Signed `INT8` Quantization Fix:** TFLite expects signed bytes (`-128..127`), not raw unsigned bytes. `Int8Quantization` applies affine `quantize`/`dequantize` with clamping so high-value RGB pixels and high-confidence scores never wrap around.
2. **Antialiased Resizing Parity:** Replaced Android's default `Bitmap.createScaledBitmap` downsampling with a fixed-point separable triangle filter matching Python Pillow's `Resample.c`, reducing aliasing artifacts on high-resolution photos.
3. **Orientation & Framing Integrity:** Applies CameraX viewport crop and rotation metadata (`ImageProxy.toUprightCroppedBitmap()`) and EXIF orientation (`androidx.exifinterface`) *before* resizing.
4. **Safe Bitmap & Runtime Lifecycle:** Serializes TFLite inference/close calls with `@Synchronized`, recycles only internally owned bitmaps, and caches decoded scan thumbnails via an `LruCache` of `ImageBitmap`s.

---

## Technology Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Kotlin | `2.2.10` |
| UI Framework | Jetpack Compose (BOM) + Material 3 | `2026.02.01` |
| ML Runtime | TensorFlow Lite (`org.tensorflow:tensorflow-lite`) | `2.16.1` |
| Camera & Imaging | CameraX (`core`, `camera2`, `lifecycle`, `view`) + ExifInterface | `1.3.3` / `1.3.2` |
| Local Database | Room (`runtime`, `ktx`, `compiler`) with KSP | `2.6.1` / `2.2.10-2.0.2` |
| Async / Concurrency | Kotlin Coroutines Android | `1.8.1` |
| Speech Output | Android `TextToSpeech` (offline `en-IN` / `mr-IN`) | Platform API |
| Build Toolchain | Android Gradle Plugin / Gradle / JVM Toolchain | `9.3.3` / `9.5.0` / `25` |
| Android SDK | `minSdk` / `compileSdk` / `targetSdk` | `26` / `37` / `37` |
| CI | GitHub Actions (`ubuntu-latest`, Temurin JDK 25) | `testDebugUnitTest` |

---

## Project Structure

```text
app/src/
├── main/
│   ├── AndroidManifest.xml          # CAMERA permission only; allowBackup="false"
│   ├── assets/
│   │   ├── eas_mobilenet_quant.tflite  # 4-class INT8 MobileNetV2 model (2.61 MiB)
│   │   ├── labels.json                 # Sequential class IDs (0..3)
│   │   ├── disease_knowledge.json      # Class metadata
│   │   └── preprocessing.json          # Exact tensor & resize contract
│   ├── java/com/example/edgeagrisense/
│   │   ├── MainActivity.kt             # App navigation, startup warmup & scan flow
│   │   ├── audio/OfflineTtsManager.kt  # Offline EN/MR TTS + speech speed control
│   │   ├── data/                       # Room DB, DAOs, remedies & LRU thumbnail cache
│   │   ├── ml/                         # TFLite classifier, INT8 math, Pillow resizer
│   │   └── ui/
│   │       ├── components/             # Brand logo, CameraPreview, inline icons, nav bar
│   │       ├── localization/           # Pure English & Marathi AppStrings
│   │       ├── screens/                # Splash, Home, Camera, Result, History, Guide, About
│   │       └── theme/                  # Daylight Forest/Leaf/Gold Material 3 theme
│   └── keepRules/rules.keep            # Prepared R8 rules for TFLite & Room
├── test/                               # JVM unit tests (quantization, DB defaults, i18n)
└── androidTest/                        # Device tests (model contract, crop, Pillow parity)
```

---

## Privacy & Security

- **Zero `INTERNET` permission** — verified in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).
- **Minimal permissions** — only `CAMERA` (optional hardware feature) and Android's privacy-preserving system **Photo Picker** (`PickVisualMedia`).
- **Local-only storage** — `android:allowBackup="false"` prevents Android Auto Backup from uploading local scan history (`edge_agrisense_v2.db`) or thumbnails (`files/scan_history/`) to cloud backups.
- **No accounts, no trackers, no telemetry.**

---

## Building & Testing

### Prerequisites
- Android Studio with **Android SDK 37** and **JDK 25** (configured via `gradle/gradle-daemon-jvm.properties`)
- If building a fresh clone from the command line without opening Android Studio first, set `ANDROID_HOME` (or create a `local.properties` file, which is gitignored):
  - **Windows PowerShell:** `$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"`
  - **Linux / macOS:** `export ANDROID_HOME="$HOME/Android/Sdk"` *(or `~/Library/Android/sdk` on macOS)*

### Commands

**Clone the repository:**
```bash
git clone https://github.com/D-D-Aditya/EdgeAgriSense.git
cd EdgeAgriSense
```

**Linux / macOS:**
```bash
# Run local JVM unit tests
./gradlew testDebugUnitTest

# Build a debug APK
./gradlew assembleDebug

# Install and keep the app on a connected device/emulator
./gradlew installDebug

# Run instrumented device/emulator tests (uninstalls the app when finished)
./gradlew connectedDebugAndroidTest
```

**Windows (PowerShell):**
```powershell
# Run local JVM unit tests
.\gradlew.bat testDebugUnitTest

# Build a debug APK
.\gradlew.bat assembleDebug

# Install and keep the app on a connected device/emulator
.\gradlew.bat installDebug

# Run instrumented device/emulator tests (uninstalls the app when finished)
.\gradlew.bat connectedDebugAndroidTest
```

> **Debug diagnostics note:** When `BuildConfig.DEBUG` is `true`, `DiseaseClassifier` writes the latest inference crop/input (`captured_crop.png`, `model_input.png`, `model_input.rgb`, `scores.json`) to app-private storage (`files/scan_diagnostic/`) to support automated verification in `DiseaseClassifierTest`. This is disabled in release builds.

---

## Known Limitations & Safety Disclaimer

> **Advisory Tool Only:** EdgeAgriSense is an educational and preliminary screening tool — **not** a substitute for laboratory or agronomic confirmation. Always verify chemical treatments and dosages with your local **Krishi Kendra** or qualified agricultural officer before spraying.

- **No Non-Leaf / OOD Rejection Yet:** The current 4-class softmax model always assigns probabilities across the 4 rice classes and does not yet detect non-leaf or unknown scenes.
- **Dataset Scope & Imbalance:** The training set contains 40 images per disease class versus 350 healthy images. Larger, multi-region field datasets and formal outdoor benchmarks are required before production agronomic claims.
- **Offline Marathi Voice Pack:** Marathi TTS readout requires `mr-IN` voice data to be installed in Android's Text-to-Speech settings on the device.
- **Release Optimization:** R8 shrinking is currently disabled in `app/build.gradle.kts` (`optimization { enable = false }`), though `app/src/main/keepRules/rules.keep` is pre-configured.
- **Room Migrations:** Currently uses `.fallbackToDestructiveMigration()` for schema upgrades.

---

## Roadmap

- Add an out-of-distribution (OOD) / non-leaf rejection gate and calibrated confidence thresholds
- Expand training data with diverse outdoor field imagery and balanced classes
- Add more rice conditions (e.g., Rice Blast, Sheath Blight) and additional Indian languages
- Enable and verify R8 shrinking/obfuscation for signed release builds
- Replace destructive Room migrations with explicit versioned migrations

---

## Contributing & Security

- Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md).
- To report a security or privacy vulnerability privately, see [SECURITY.md](SECURITY.md).

## Author & Attribution

Developed by **Aditya Dongre** ([`@D-D-Aditya`](https://github.com/D-D-Aditya)).

See [NOTICE](NOTICE) for third-party algorithm, library, and dataset attributions.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
