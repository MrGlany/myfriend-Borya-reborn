#!/usr/bin/env python3
"""Read-only bytecode inventory for AI-05. A matching listing is not a semantic proof."""
from collections import Counter
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
BASE = "e973c728c6c68c127592a8e7f00216921b02bc0f"
PACKAGE = "net/donila/friend/"
SUBSYSTEMS = {"task", "meter", "perception", "mind", "home", "food", "diary",
              "note", "place", "skills", "wood", "talk", "face", "entity"}
REPORT = ROOT / "reports/behavior-semantics.md"


def classes(jar):
    with zipfile.ZipFile(jar) as archive:
        return {name[:-6].replace("/", ".") for name in archive.namelist()
                if name.startswith(PACKAGE) and name.endswith(".class")
                and name[len(PACKAGE):].split("/")[0] in SUBSYSTEMS}


def disassemble(jar, names):
    """Match methods by binary owner, name and JVM descriptor, including overloads."""
    result = {}
    seen = set()
    for start in range(0, len(names), 32):
        batch = names[start:start + 32]
        output = subprocess.check_output(
            ["javap", "-J-Dfile.encoding=UTF-8", "-p", "-c", "-s",
             "-classpath", str(jar), *batch], encoding="utf-8")
        owner = header = descriptor = None
        body = []

        def flush():
            if header and descriptor and ("(" in header or header == "static {};"):
                if header == "static {};":
                    method = "<clinit>"
                else:
                    method = header.split("(", 1)[0].split()[-1]
                    if method == owner:
                        method = "<init>"
                key = (owner, method, descriptor)
                if key in result:
                    raise ValueError(f"Duplicate method: {key}")
                result[key] = (header, tuple(body))

        for line in output.splitlines():
            if line.endswith(" {") and not line.startswith(" "):
                flush()
                match = re.search(r"\b(?:class|interface|enum)\s+([^\s<{]+)", line)
                if not match:
                    raise ValueError(f"Unrecognized class declaration: {line}")
                owner = match.group(1)
                seen.add(owner)
                header = descriptor = None
                body = []
            elif line == "}" or re.match(r"^  \S", line):
                flush()
                header = None if line == "}" else line.strip()
                descriptor = None
                body = []
            elif header and line.strip().startswith("descriptor:"):
                descriptor = line.strip().split(":", 1)[1].strip()
            elif header and descriptor and line.strip():
                # Remove numeric constant-pool indexes only from instruction operands;
                # retain comments, literal contents, offsets and exception handlers.
                before, sep, after = line.strip().partition("//")
                if re.match(r"^\d+:", before):
                    before = re.sub(r"#\d+", "#", before)
                body.append(before.rstrip() + (sep + after if sep else ""))
        flush()
    if seen != set(names):
        raise ValueError(f"javap class coverage mismatch: missing={set(names)-seen}, extra={seen-set(names)}")
    return result


def main():
    with tempfile.TemporaryDirectory(prefix="mcfriend-audit-") as tmp:
        old = Path(tmp) / "original.jar"
        old.write_bytes(subprocess.check_output(
            ["git", "show", f"{BASE}:original-mcfriend-1.0.0.jar"], cwd=ROOT))
        new = ROOT / "build/libs/mcfriend-1.5.18.jar"
        old_classes, new_classes = classes(old), classes(new)
        a = disassemble(old, sorted(old_classes))
        b = disassemble(new, sorted(new_classes))
    counts = Counter()
    rows = []
    for key in sorted(a.keys() | b.keys()):
        if key not in b:
            status = "REMOVED"
        elif key not in a:
            status = "ADDED"
        elif a[key] != b[key]:
            status = "CHANGED"
        elif any("invokedynamic" in line for line in a[key][1]):
            status = "MATCH (bootstrap not verified)"
        else:
            status = "MATCH"
        counts[status] += 1
        rows.append(f"| {key[0]} | {key[1]} | `{key[2]}` | {status} |")
    summary = [
        f"Original classes: {len(old_classes)}; current classes: {len(new_classes)}",
        f"Original methods: {len(a)}; current methods: {len(b)}",
        *[f"{name}: {count}" for name, count in sorted(counts.items())],
    ]
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text("\n".join([
        "# AI-05 compiled behavior inventory", "", f"Historical archive: {BASE}", "",
        *summary, "", "Scope: " + ", ".join(sorted(SUBSYSTEMS)), "",
        "Read-only javap comparison; neither archive is executed. MATCH means matching normalized",
        "disassembly, not equivalence of behavior. Fields, external calls, bootstrap targets,",
        "resource effects, state and Minecraft runtime interactions require manual review.",
        "CHANGED/REMOVED/ADDED are review candidates, not automatically defects.", "",
        "## Removed classes", *[f"- {n}" for n in sorted(old_classes-new_classes)], "",
        "## Added classes", *[f"- {n}" for n in sorted(new_classes-old_classes)], "",
        "| Binary class | Method | JVM descriptor | Listing comparison |",
        "|---|---|---|---|", *rows, ""
    ]), encoding="utf-8")
    print("\n".join(summary))
    print("AI-05 method inventory written; manual semantic review still required.")


if __name__ == "__main__":
    main()
