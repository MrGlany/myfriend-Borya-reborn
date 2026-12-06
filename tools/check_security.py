#!/usr/bin/env python3
"""Regression checks for the active Fabric source tree, never print secrets."""
from pathlib import Path
import re
import sys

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
if errors:
    print("\n".join(errors), file=sys.stderr)
    sys.exit(1)
print("Security source checks passed (active Fabric sources only)")
