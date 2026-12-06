#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac --release 21 -encoding UTF-8 -d "$tmp" \
    src/net/donila/friend/move/RouteProgress.java \
    src/net/donila/friend/move/NavigationProfile.java \
    src/net/donila/friend/move/NavigationCorridor.java \
    src/net/donila/friend/move/MovementOwnership.java \
    tests/navigation/RouteProgressTest.java
java -cp "$tmp" RouteProgressTest
