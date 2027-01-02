<!--
SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
SPDX-License-Identifier: GPL-3.0-or-later
-->

# Releasing

## Versions

- The version lives in one place: `appVersion` in `gradle.properties`, as plain SemVer: `1.2.3`. There are no release candidates.
- The Android version code is derived from it, never set by hand: `(MAJOR*10000 + MINOR*100 + PATCH) * 100 + 99`. So `1.2.0` is `1020099`. The 99 keeps every version above the release candidates there were until December 2026.

## Signing

Releases are signed with the project's own key, in a job where nothing of the project runs. The repository holds these secrets:

- `UC_KEYSTORE_BASE64`: the keystore, in base64
- `UC_KEYSTORE_PASSWORD`, `UC_KEY_PASSWORD` (the alias, `release`, is in the workflow)

Keep a copy of the keystore and its password somewhere safe: without them, users would have to uninstall to update.

## Making a release

1. Move the `[Unreleased]` notes in `CHANGELOG.md` under `## [X.Y.Z] - YYYY-MM-DD`, set `appVersion=X.Y.Z` and add the store notes in `fastlane/metadata/android/*/changelogs/<versionCode>.txt` (at most 500 bytes).
2. Merge to `master`, then tag and push the tag:
   ```sh
   git tag vX.Y.Z && git push origin vX.Y.Z
   ```
3. The **Release** workflow checks the tag against `appVersion`, runs `./gradlew check`, builds, signs and publishes a release with the APK and its SHA-256. Run by hand, it is a dry run that publishes nothing.
4. The same workflow sends the version to internal testing in Google Play: see [docs/google-play.md](docs/google-play.md).

## F-Droid

`fdroid/com.alforjadigital.ultimatecalculator.yml` is the metadata to submit to [fdroiddata](https://gitlab.com/fdroid/fdroiddata) once the repository is public. It has not been submitted.
