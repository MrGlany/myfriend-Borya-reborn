#!/usr/bin/env python3
"""Regression checks for the active Fabric source tree, never print secrets."""
from pathlib import Path
import re
import sys
import zipfile

root = Path(__file__).resolve().parent.parent
src = root / "src"
errors = []
for path in src.rglob("*.java"):
    data = path.read_text(encoding="utf-8")
    relative = path.relative_to(root)
    if path.name in {"Llm.java", "ChatWithBorya.java"}:
        errors.append(f"{relative}: removed external chat integration returned")
    if re.search(r"\b(?:Llm\s*\.|ChatWithBorya\s*\.|java\.net\.http\.HttpClient)\b", data):
        errors.append(f"{relative}: external LLM reference or HTTP client")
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
            if any(n.endswith(("/Llm.class", "/ChatWithBorya.class")) for n in names):
                errors.append(f"{jar.name}: external dialogue class found")
            dialogue = [n for n in names if re.match(r"assets/mcfriend/lines(?:_en)?/.*\.md$", n)]
            if len(dialogue) != 968:
                errors.append(f"{jar.name}: expected 968 built-in dialogue resources")
            else:
                print(f"{jar.name}: {len(dialogue)} dialogue resources")
    # Inventory all custom server packet receivers and command registrations for review.
    for path in sorted(src.rglob("*.java")):
        data = path.read_text(encoding="utf-8")
        if "ServerPlayNetworking.registerGlobalReceiver" in data or "CommandRegistrationCallback.EVENT.register" in data:
            print("Server entrypoint:", path.relative_to(root))
if errors:
    print("\n".join(errors), file=sys.stderr)
    sys.exit(1)
print("Security source checks passed (active Fabric sources only)")
