#!/usr/bin/env bash
# Run from the root after a clean package. Never use runtime credentials here.
set -euo pipefail
jars=(backend/target/backend-*.jar)
test "${#jars[@]}" -eq 1
jar=$(realpath "${jars[0]}")
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
jar tf "$jar" > entries
grep -qx 'BOOT-INF/classes/db/migration/V1__initial_schema.sql' entries
if grep -Eq '(^|/)(secrets\.properties|application-test\..*|\.env.*)$' entries; then
  echo 'Unexpected private or test resource in JAR' >&2
  exit 1
fi

# Supply a non-routable mail configuration to reach credential validation.
if env -i PATH="$PATH" MAIL_HOST=127.0.0.1 MAIL_PORT=1 timeout 30 java -jar "$jar" \
    --app.email-queue.worker.enabled=false --server.port=0 > startup.log 2>&1; then
  echo 'Started without required secrets' >&2
  exit 1
fi
grep -q "Could not resolve placeholder 'JWT_ACCESS_SECRET'" startup.log
