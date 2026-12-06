#!/usr/bin/env bash
# Package current Fabric sources (not historical binaries).
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p release
git archive --format=zip --output=release/mcfriend-src.zip HEAD src assets tools gradle build.gradle settings.gradle gradle.properties gradlew README.md README.en.md LICENSE docs "DOCS FOR WORK" make_release.sh make_source_zip.sh prepare_publish.sh
unzip -t release/mcfriend-src.zip | tail -1
