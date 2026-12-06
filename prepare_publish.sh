#!/usr/bin/env bash
# Fabric 1.21.1 only. Run after a successful Gradle build.
set -euo pipefail
cd "$(dirname "$0")"
VERSION=$(sed -n "s/^version = '\([^']*\)'$/\1/p" build.gradle)
[[ -n "$VERSION" ]] || { echo "Version not found" >&2; exit 1; }
JAR="build/libs/mcfriend-$VERSION.jar"
[[ -f "$JAR" ]] || { echo "Missing $JAR; run ./gradlew build" >&2; exit 1; }
mkdir -p publish
NAME="mcfriend-$VERSION-1.21.1-fabric.jar"
cp "$JAR" "publish/$NAME"
cp assets/LICENSE_mcfriend publish/LICENSE.txt
cd publish
sha256sum "$NAME" > SHA256.txt
sha256sum -c SHA256.txt
unzip -t "$NAME" > /dev/null
printf 'McFriend (MyFriend Borya) %s — Fabric 1.21.1, Java 21.\nInstall the JAR in mods/ with Fabric API. Back up existing worlds.\n' "$VERSION" > ЧИТАТЬ_ПЕРЕД_ПУБЛИКАЦИЕЙ.txt
rm -f mcfriend-fabric-1.21.1-publish.zip
zip -q mcfriend-fabric-1.21.1-publish.zip "$NAME" SHA256.txt LICENSE.txt ЧИТАТЬ_ПЕРЕД_ПУБЛИКАЦИЕЙ.txt
