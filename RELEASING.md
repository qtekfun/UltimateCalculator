<!--
SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
SPDX-License-Identifier: GPL-3.0-or-later
-->

# Releasing

## Versions

- The version lives in one place: `appVersion` in `gradle.properties`, as SemVer (`1.2.3`), or `1.2.3-rc.N` for a release candidate.
- The Android version code is derived from it: `(MAJOR*10000 + MINOR*100 + PATCH) * 100 + N`, with `N = 99` for a final release. So `0.1.0-rc.1` is `10001` and `0.1.0` is `10099`.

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
3. The **Release** workflow checks the tag against `appVersion`, runs `./gradlew check`, builds, signs and publishes a release with the APK and its SHA-256. `0.x` and `-rc.N` are pre-releases. Run by hand, it is a dry run that publishes nothing.
4. The same workflow sends the version to internal testing in Google Play: see [docs/google-play.md](docs/google-play.md).

## F-Droid

`fdroid/com.alforjadigital.ultimatecalculator.yml` is the metadata to submit to [fdroiddata](https://gitlab.com/fdroid/fdroiddata) once the repository is public. It has not been submitted.
