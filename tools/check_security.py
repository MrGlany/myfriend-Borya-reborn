#!/usr/bin/env python3
"""Check tracked sources and current JAR; never print potential credentials."""
from pathlib import Path
import json
import re
import subprocess
import sys
import zipfile

root = Path(__file__).resolve().parent.parent
src = root / "src"
errors = []
tracked = subprocess.check_output(["git", "ls-files", "-z"], cwd=root).decode().split("\0")
for name in filter(None, tracked):
    if name.startswith("src-intermediary/"):
        errors.append("Historical source must not be committed: " + name)
    if name.endswith((".jar", ".zip")) and name not in {"gradle/wrapper/gradle-wrapper.jar"}:
        errors.append("Unexpected tracked archive: " + name)

credential = re.compile(rb"\b(?:sk-[A-Za-z0-9_-]{20,}|gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,})\b")
for name in filter(None, tracked):
    path = root / name
    if not path.is_file() or path.suffix.lower() not in {".java", ".json", ".properties", ".txt", ".md", ".py", ".sh", ".gradle", ".yml", ".yaml", ".html", ".js"}:
        continue
    if credential.search(path.read_bytes()):
        errors.append(f"{name}: possible embedded credential")

for path in src.rglob("*.java"):
    data = path.read_text(encoding="utf-8")
    relative = path.relative_to(root)
    if path.name in {"Llm.java", "ChatWithBorya.java"}:
        errors.append(f"{relative}: removed external chat integration returned")
    if re.search(r"\b(?:Llm\s*\.|ChatWithBorya\s*\.|java\.net\.http\.HttpClient|HttpURLConnection)\b", data):
        errors.append(f"{relative}: external HTTP client or LLM reference")
    if re.search(r'new\s+InetSocketAddress\s*\(\s*"0\.0\.0\.0"', data):
        errors.append(f"{relative}: debug server binds to all interfaces")
    if re.search(r'\b(?:apiKey|KEY)\s*=\s*"[^"\n]+"', data):
        errors.append(f"{relative}: possible embedded credential")

if "--jar" in sys.argv:
    jars = [p for p in (root / "build/libs").glob("*.jar")
            if not p.name.endswith("-sources.jar")]
    if not jars:
        errors.append("No compiled Fabric JAR found")
    for jar in jars:
        with zipfile.ZipFile(jar) as archive:
            names = archive.namelist()
            metadata = json.loads(archive.read("fabric.mod.json"))
            if metadata.get("id") != "mcfriend" or metadata.get("version") != "1.5.18":
                errors.append(f"{jar.name}: wrong mod id or release candidate version")
            if metadata.get("depends", {}).get("minecraft") != "1.21.1":
                errors.append(f"{jar.name}: wrong Minecraft target")
            if any("mcfriend_gametest" in n or n.endswith(("GameTests.class", "TestLootFixture.class")) for n in names):
                errors.append(f"{jar.name}: test fixture included in production JAR")
            if len(names) != len(set(names)):
                errors.append(f"{jar.name}: duplicate archive entries")
            if any(n.endswith(("/Llm.class", "/ChatWithBorya.class")) for n in names):
                errors.append(f"{jar.name}: external dialogue class found")
            dialogue = [n for n in names if re.match(r"assets/mcfriend/lines(?:_en)?/.*\.md$", n)]
            if len(dialogue) != 968:
                errors.append(f"{jar.name}: expected 968 built-in dialogue resources")
            else:
                print(f"{jar.name}: {len(dialogue)} dialogue resources")
            for name in names:
                if name.endswith((".class", ".json", ".properties", ".txt", ".md", ".html", ".js")):
                    if credential.search(archive.read(name)):
                        errors.append(f"{jar.name}: possible embedded credential in {name}")
    for path in sorted(src.rglob("*.java")):
        data = path.read_text(encoding="utf-8")
        if "ServerPlayNetworking.registerGlobalReceiver" in data or "CommandRegistrationCallback.EVENT.register" in data:
            print("Server entrypoint:", path.relative_to(root))
if errors:
    print("\n".join(errors), file=sys.stderr)
    sys.exit(1)
print("Security checks passed (current tracked tree and requested build only)")
