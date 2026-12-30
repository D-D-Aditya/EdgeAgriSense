# Contributing to EdgeAgriSense

Thank you for your interest in improving **EdgeAgriSense**!

## Getting Started

1. Fork the repository and create a feature branch from `main`.
2. Ensure you have **JDK 25** and **Android SDK 37** installed (matching `gradle/gradle-daemon-jvm.properties` and `app/build.gradle.kts`).
3. Do **not** commit local files such as `local.properties`, `.idea/`, `build/`, APKs, keystores, API keys, or personal/unconsented field photos.

## Before Opening a Pull Request

- Run unit tests:
  ```bash
  ./gradlew testDebugUnitTest
  ```
- If you modify image preprocessing, quantization, or `labels.json`, also run device/emulator tests:
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```
- Keep **English** and **Marathi** UI copy cleanly separated in `AppStrings.kt` (no mixed-language UI strings; brand name and developer credit remain in English).
- Preserve the app's **offline-only** guarantee (do **not** introduce `INTERNET` permissions, analytics SDKs, or cloud uploads).
- Keep agronomic remedies conservative and organic-first, and cite credible agricultural sources when editing remedy data.
