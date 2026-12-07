#!/usr/bin/env python3
"""Inventory risk-bearing lines for manual TEST-05; validate declared runtime classes.
This is a navigation index, not a proof of semantic correctness."""
import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "src"
ASSETS = ROOT / "assets"
patterns = {
    "NBT / persistence": r"\b(?:readCustomDataFromNbt|writeCustomDataToNbt|fromNbt|readNbt|writeNbt|getCompound|getList|PersistentState)\b",
    "Network / commands": r"\b(?:registerGlobalReceiver|PacketCodec|PacketByteBuf|RegistryByteBuf|CommandRegistrationCallback|hasPermissionLevel)\b",
    "Block / item mutation": r"\b(?:setBlockState|breakBlock|removeBlock|setStack|decrement|increment|spawnEntity|dropStack|transferTo)\s*\(",
    "Combat / entity lifecycle": r"\b(?:damage|tryAttack|discard|remove|teleport|setTarget|onDeath|kill)\s*\(",
    "Async / lifecycle": r"\b(?:CompletableFuture|ExecutorService|Thread|synchronized|SERVER_STOPPING|SERVER_STOPPED|DISCONNECT)\b",
    "Mixins": r"@(?:Mixin|Inject|Redirect|ModifyArg|ModifyVariable|Accessor|Invoker|Overwrite)\b",
    "Client render / buffers": r"\b(?:RenderSystem|Framebuffer|BufferBuilder|VertexBuffer|GL11|GLFW|release|close)\b",
}
compiled = {key: re.compile(value) for key, value in patterns.items()}
files = sorted(SRC.rglob("*.java"))
entries = {key: [] for key in patterns}
packages = Counter()
for path in files:
    package = path.relative_to(SRC).parent.as_posix()
    packages[package] += 1
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        for key, pattern in compiled.items():
            if pattern.search(line):
                entries[key].append((path.relative_to(ROOT).as_posix(), number))
manifest = json.loads((ASSETS / "fabric.mod.json").read_text(encoding="utf-8"))
registered = []
def require_class(name):
    if not (SRC / (name.replace(".", "/") + ".java")).is_file():
        raise SystemExit("Missing declared runtime class: " + name)
    registered.append(name)
for values in manifest["entrypoints"].values():
    for name in values:
        require_class(name)
for entry in manifest["mixins"]:
    config = entry if isinstance(entry, str) else entry["config"]
    data = json.loads((ASSETS / config).read_text(encoding="utf-8"))
    if isinstance(entry, dict) and entry.get("environment") == "client" and data.get("mixins"):
        raise SystemExit("Client mixin config declares common mixins: " + config)
    for group in ("mixins", "client", "server"):
        for name in data.get(group, []):
            require_class(data["package"] + "." + name)
report = ROOT / "reports/source-boundaries.md"
report.parent.mkdir(exist_ok=True)
lines = ["# TEST-05 source boundary index", "",
         f"Files scanned: {len(files)}; declared entrypoint/mixin classes verified: {len(registered)}.",
         "Lexical matches only; not a completed manual review. Comments and harmless calls may match.",
         "", "## Packages", ""]
lines.extend(f"- {name}: {count}" for name, count in sorted(packages.items()))
for key, matches in entries.items():
    lines.extend(["", f"## {key} ({len(matches)} matches)", ""])
    by_path = {}
    for path, number in matches:
        by_path.setdefault(path, []).append(str(number))
    lines.extend(f"- {path}: {', '.join(numbers)}" for path, numbers in by_path.items())
report.write_text("\n".join(lines) + "\n", encoding="utf-8")
print(f"TEST-05 index: {len(files)} Java files, {len(registered)} declared classes, "
      f"{sum(map(len, entries.values()))} lexical matches; manual review not implied")
