<!--
SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
SPDX-License-Identifier: GPL-3.0-or-later
-->

# Changelog

All notable changes to this project are documented here, following
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org).

## [Unreleased]

## [0.3.0-rc.4] - 2026-12-30

### Added

- Settings links to the privacy policy. It opens in the browser: the app still has no internet access.
- Every release also goes to internal testing in Google Play.

## [0.3.0-rc.3] - 2026-12-30

### Changed

- Built, signed and published from the project's own server. The app itself does not change.

## [0.3.0-rc.2] - 2026-12-29

### Changed
- New package name: `com.alforjadigital.ultimatecalculator`. Android sees a new app: it installs next to the old one and does not take its data.

## [0.3.0-rc.1] - 2026-12-27

### Added

- Memory keys (MC, MR, M+, M− and MS) in the scientific keypad. MR lights up while there is a number in the memory, which is
  also shown at the top when the phone is upright. It keeps its exact
  value and stays there when the app is closed.

## [0.2.0-rc.1] - 2026-12-27

### Added

- Unit converter, in the menu: length, area, volume, mass, temperature, speed, time, data, energy
  and pressure. It starts with the result on screen and can take the converted number back to the
  calculation. The factors are exact and it needs no connection.

## [0.1.0] - 2026-12-27

First release, with everything of the release candidate below.

### Fixed

- The release APK is the same whether or not the machine that builds it has the Android NDK.

## [0.1.0-rc.1] - 2026-12-27

First release candidate.

### Added

- Basic and scientific calculator with exact arithmetic and up to 15 significant digits.
- Result while typing, editable expression with a cursor, copy and paste.
- History of the last 100 calculations.
- Layouts for phones held upright or on their side, and for tablets.
- Light, dark, pure black and system color themes; vibration on key press; English and Spanish.
