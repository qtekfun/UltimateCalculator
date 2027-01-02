<!--
SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
SPDX-License-Identifier: GPL-3.0-or-later
-->

<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" alt="UltimateCalculator icon" width="112">

# UltimateCalculator

**An exact scientific calculator that asks for no permission.**

[![CI](https://github.com/alforjadigital/UltimateCalculator/actions/workflows/ci.yml/badge.svg)](https://github.com/alforjadigital/UltimateCalculator/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/alforjadigital/UltimateCalculator?sort=semver)](https://github.com/alforjadigital/UltimateCalculator/releases/latest)
[![License: GPL v3+](https://img.shields.io/badge/license-GPL--3.0--or--later-blue)](LICENSE)
[![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)](#requirements)

<p align="center">
  <a href="https://github.com/alforjadigital/UltimateCalculator/releases/latest"><img src="https://raw.githubusercontent.com/rubenpgrady/get-it-on-github/refs/heads/main/get-it-on-github.png" alt="Get it on GitHub" height="80"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/alforjadigital/UltimateCalculator"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>
</p>

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="A sum with its result shown while typing" width="30%">&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="The scientific keys" width="30%">&nbsp;
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="The history of past calculations" width="30%">

</div>

Free software (GPL-3.0-or-later), with no Google services, no ads, no telemetry and no internet access.

## Features

- **Exact arithmetic**: `0.1 + 0.2` is `0.3`, and `1 ÷ 3 × 3` is `1`. Sums, products, divisions and whole powers are done with fractions; only irrational functions are rounded. Up to 15 significant digits are shown.
- **Scientific**: trigonometry and its inverses (degrees or radians), logarithms, roots, powers, factorials, π, e, parentheses and `Ans`.
- **Editable expression**: the result shows while you type; tap anywhere to move the cursor; copy and paste.
- **History** of the last 100 calculations, kept only on the device.
- **Memory** (MC, MR, M+, M−, MS) that keeps the exact value, also when the app is closed.
- **Unit converter** with ten kinds of units, from the result on screen and back to the calculation.
- **Percentages** as on a desk calculator: `200 + 10%` is `220`.
- Upright, on its side and on tablets; light, dark and pure black themes; system colors if you want them; English and Spanish.

## Requirements

Android 12 (API 31) or newer.

## Building

Gradle with the version catalog in `gradle/libs.versions.toml`; Gradle needs JDK 21.

```sh
./gradlew assembleDebug              # debug APK
./gradlew check                      # unit tests, detekt, ktlint, Android Lint, licenses, Kover
./gradlew connectedDebugAndroidTest  # UI tests, on a connected device or emulator
./scripts/verify-reproducible.sh     # two clean release builds must be identical
```

Dependencies are verified (`gradle/verification-metadata.xml`) and their licenses checked: only free software is allowed.

The parts are `:core:engine` (the calculator itself, plain Kotlin), `:core:designsystem` (theme) and `:app`.

## Privacy

Nothing leaves the device. See [PRIVACY.md](PRIVACY.md).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

GPL-3.0-or-later. See [LICENSE](LICENSE). Irrational functions use [big-math](https://github.com/eobermuhlner/big-math) (MIT).
