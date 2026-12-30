#!/usr/bin/env bash
# From the repository root. Only frontend sources and explicit build inputs enter the copy.
set -euo pipefail
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cp -R frontend/{src,public,e2e,package.json,package-lock.json,tsconfig.json,next.config.ts,postcss.config.mjs,playwright.config.ts} "$work"
runtime=(env -i HOME="$HOME" PATH="$PATH" BROWSER_PROJECT="$work")
if [[ -n "${BROWSER_CAPTURE:-}" ]]; then
  runtime+=("BROWSER_CAPTURE=$BROWSER_CAPTURE")
fi
if [[ -n "${PLAYWRIGHT_EXECUTABLE_PATH:-}" ]]; then
  runtime+=("PLAYWRIGHT_EXECUTABLE_PATH=$PLAYWRIGHT_EXECUTABLE_PATH")
fi
(
  cd "$work"
  "${runtime[@]}" npm ci --ignore-scripts --no-audit
  if [[ -z "${PLAYWRIGHT_EXECUTABLE_PATH:-}" ]]; then
    "${runtime[@]}" ./node_modules/.bin/playwright install chromium
  fi
)
cd backend
"${runtime[@]}" ./mvnw -B -ntp -Dit.test=BrowserJourney test-compile failsafe:integration-test failsafe:verify
