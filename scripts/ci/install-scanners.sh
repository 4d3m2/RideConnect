#!/usr/bin/env bash
# Linux x86-64. Keep release URLs and checksums together when upgrading.
set -euo pipefail
cd "${1:?provide an empty tools directory}"

download() {
  curl --fail --silent --show-error --location --retry 3 "https://github.com/$1" -o "$2"
  echo "$3  $2" | sha256sum --check
}

download gitleaks/gitleaks/releases/download/v8.30.1/gitleaks_8.30.1_linux_x64.tar.gz \
  gitleaks.tar.gz 551f6fc83ea457d62a0d98237cbad105af8d557003051f41f3e7ca7b3f2470eb
tar -xzf gitleaks.tar.gz gitleaks
download google/osv-scanner/releases/download/v2.8.1/osv-scanner_linux_amd64 \
  osv-scanner 57f5f728d1d2e5fe74c38e9e900d3ce707316b206360cfc3a798eb997d183b1f
chmod +x osv-scanner
download rhysd/actionlint/releases/download/v1.7.12/actionlint_1.7.12_linux_amd64.tar.gz \
  actionlint.tar.gz 8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8
tar -xzf actionlint.tar.gz actionlint
