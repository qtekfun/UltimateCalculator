<!--
SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
SPDX-License-Identifier: GPL-3.0-or-later
-->

# Contributing

- **Free software only**, no telemetry, and **no permissions**: CI fails if the APK asks for one.
- Every visible string goes in `strings.xml`, in English (`values/`) and Spanish (`values-es/`).
- SPDX header in every source file.
- One task per branch, [Conventional Commits](https://www.conventionalcommits.org), pull request against `master`.
- `./gradlew check` must pass: warnings are errors.
- A change to the engine comes with cases in `core/engine/src/test`.
- Dependabot keeps versions up to date (`.github/dependabot.yml`), checksums included. When dependencies change, regenerate `gradle/verification-metadata.xml` from a clean Gradle home, never by hand.
