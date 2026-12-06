#!/usr/bin/env bash
# Воспроизведение ремапа: intermediary -> named (Yarn) + декомпиляция.
# Нужны Java 21 и curl/unzip. Запуск: bash remap.sh
set -euo pipefail

[[ $# -eq 1 && -f "$1" ]] || { echo "Usage: bash remap.sh /path/to/local/original.jar" >&2; exit 1; }
JAR="$(realpath "$1")"
WORK="$(mktemp -d)"
cd "$WORK"

echo "== качаем инструменты =="
curl -fsSL -o cfr.jar                 https://repo1.maven.org/maven2/org/benf/cfr/0.152/cfr-0.152.jar
curl -fsSL -o tiny-remapper.jar       https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.15.0/tiny-remapper-0.15.0-fat.jar
curl -fsSL -o yarn-v2.jar             "https://maven.fabricmc.net/net/fabricmc/yarn/1.21.1+build.3/yarn-1.21.1+build.3-v2.jar"
curl -fsSL -o intermediary-v1.tiny    https://raw.githubusercontent.com/FabricMC/intermediary/master/mappings/1.21.1.tiny
curl -fsSL -o version_manifest.json   https://launchermeta.mojang.com/mc/game/version_manifest_v2.json
MC_URL="$(python3 -c 'import json,sys; m=json.load(open("version_manifest.json")); v=next(x for x in m["versions"] if x["id"]=="1.21.1"); print(v["url"])')"
curl -fsSL -o mc.json "$MC_URL"
CLIENT_URL="$(python3 -c 'import json; print(json.load(open("mc.json"))["downloads"]["client"]["url"])')"
curl -fsSL -o minecraft-client.jar "$CLIENT_URL"

unzip -oq yarn-v2.jar mappings/mappings.tiny

echo "== official (obfuscated) -> intermediary =="
java -jar tiny-remapper.jar minecraft-client.jar minecraft-intermediary.jar \
     intermediary-v1.tiny official intermediary minecraft-client.jar

echo "== intermediary -> named, с.--mixin =="
java -jar tiny-remapper.jar "$JAR" mcfriend-named.jar \
     mappings/mappings.tiny intermediary named minecraft-intermediary.jar --mixin

echo "== декомпиляция =="
java -Dfile.encoding=UTF-8 -jar cfr.jar mcfriend-named.jar --outputdir src --comments false

echo "== декодирование \\uXXXX =="
python3 - <<'PY'
import re, pathlib
pat = re.compile(r'\\u([0-9a-fA-F]{4})')
for p in pathlib.Path('src').rglob('*.java'):
    t = p.read_text(encoding='utf-8')
    p.write_text(pat.sub(lambda m: chr(int(m.group(1), 16)), t), encoding='utf-8')
PY

echo "== готово: $WORK/mcfriend-named.jar и $WORK/src =="
