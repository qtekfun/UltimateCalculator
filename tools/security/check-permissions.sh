#!/usr/bin/env bash
#
# SPDX-FileCopyrightText: 2026 UltimateCalculator contributors
# SPDX-License-Identifier: GPL-3.0-or-later
#
# The calculator promises that it asks for no permission. This fails if the built APK asks for any.
#
#   tools/security/check-permissions.sh <file.apk>
set -euo pipefail

[ -s "${1:-}" ] || { echo "usage: $0 <file.apk>" >&2; exit 2; }
build_tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)
asked=$("$build_tools/aapt2" dump permissions "$1")
echo "$asked"

# AndroidX declares a permission of the app's own, signature level, to keep its receivers private.
others=$(echo "$asked" | grep '^uses-permission' \
  | grep -v "name='com\.alforjadigital\.ultimatecalculator\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'" || true)
if [ -n "$others" ]; then
  echo "The APK asks for permissions:" >&2
  echo "$others" >&2
  exit 1
fi
echo "No permissions."
