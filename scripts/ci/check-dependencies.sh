#!/usr/bin/env bash
# Gate newly introduced package/advisory pairs and report inherited findings.
set -euo pipefail
export LC_ALL=C
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
files=(package-lock.json frontend/package-lock.json backend/pom.xml)
mkdir "$work/base"
git archive "${1:?provide the base commit}" -- "${files[@]}" | tar -x -C "$work/base"

scan() {
  local root=$1 name=$2 args=() file
  for file in "${files[@]}"; do
    args+=(-L "$root/$file")
  done
  # OSV exits 1 for findings. A scanner failure must still fail this job.
  osv-scanner scan source "${args[@]}" --all-packages --format json \
    --output-file "$work/$name.json" || test "$?" -eq 1
  jq -e '([.results[].source.path] | unique | length == 3) and all(.results[]; .packages | length > 0)' \
    "$work/$name.json" > /dev/null
  jq --arg prefix "$root/" -r '.results[] | (.source.path | ltrimstr($prefix)) as $path | .packages[] |
    .package as $p | .vulnerabilities[]? |
    [$path, $p.ecosystem, $p.name, .id] | @tsv' \
    "$work/$name.json" | sort -u > "$work/$name"
}

scan "$work/base" before
scan "$PWD" after
echo 'Current dependency findings by manifest, package and OSV ID'
cat "$work/after"
comm -13 "$work/before" "$work/after" > "$work/new"
if test -s "$work/new"; then
  echo 'New dependency findings' >&2
  cat "$work/new" >&2
  exit 1
fi
