#!/usr/bin/env python3
"""Static inventory of active behavior tasks; not a substitute for in-game tests."""
from collections import Counter
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
TASKS = ROOT / "src/net/donila/friend/task"
REPORT = ROOT / "reports/behavior-registry.md"


def method(source, name):
    """Return starting line and body for the first concrete declaration."""
    match = re.search(r"\b(?:boolean|int)\s+" + re.escape(name) + r"\s*\([^)]*\)\s*\{", source)
    if not match:
        return None, ""
    start = match.end()
    # Mask comments and literals so braces inside dialogue do not end a method.
    masked = re.sub(
        r'//[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'',
        lambda m: " " * len(m.group()), source[start:])
    depth = 1
    for offset, char in enumerate(masked):
        if char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth == 0:
                return source.count("\n", 0, match.start()) + 1, source[start:start + offset]
    raise ValueError(f"Unclosed method {name}")


def rank(source):
    _, body = method(source, "rank")
    value = re.search(r"\breturn\s+(-?\d+)\s*;", body)
    if value:
        return int(value.group(1))
    value = re.search(r"\breturn\s+(\w+)\s*;", body)
    if value:
        constant = re.search(r"\bint\s+" + re.escape(value.group(1)) + r"\s*=\s*(-?\d+)\s*;", source)
        if constant:
            return int(constant.group(1))
    return None


def main():
    # Retired, unscheduled Poest graph: do not ship a second hunger implementation.
    if any((ROOT / "src/net/donila/friend/nodes").rglob("*.java")):
        raise SystemExit("Retired hunger graph is present in production sources")
    references = []
    for folder in ("src", "tests", "assets"):
        for path in (ROOT / folder).rglob("*"):
            if path.is_file() and path.suffix in {".java", ".json", ".properties", ".xml", ".cfg"}:
                if re.search(r"net[./]donila[./]friend[./]nodes(?:[./]|\b)", path.read_text(encoding="utf-8")):
                    references.append(str(path.relative_to(ROOT)))
    if references:
        raise SystemExit("References to retired hunger graph: " + ", ".join(sorted(references)))
    registry = (TASKS / "TaskRegistry.java").read_text(encoding="utf-8")
    active = re.findall(r"\bnew\s+(\w+)\s*\(\s*\)", registry)
    duplicates = [name for name, count in Counter(active).items() if count > 1]
    if duplicates or active.count("Поесть") != 1:
        raise SystemExit(f"Duplicate task registration or hunger implementation: {duplicates}")

    rows = []
    for order, name in enumerate(active):
        source = (TASKS / f"{name}.java").read_text(encoding="utf-8")
        priority = rank(source)
        claims_line, claims = method(source, "claims")
        holds_line, _ = method(source, "держит")
        # Predicate side effects deserve manual review; no assumptions about indirect calls.
        direct = sorted(set(re.findall(
            r"\b(?:who|боря)\.(stop|WalkTo|sendTo|перецелиться|requestTeleport|"
            r"setVelocity|setPose|setStackInHand|удирает|hurry|строить|вплавь)\s*\(", claims)))
        rows.append((priority, order, name, claims_line, holds_line, ", ".join(direct)))

    expected = {"Fallen": 100, "Faint": 60, "Тушится": 57, "Fight": 56, "Foe": 55, "Поесть": 11}
    actual = {name: priority for priority, _, name, *_ in rows}
    for name, priority in expected.items():
        if actual.get(name) != priority:
            raise SystemExit(f"Core authored rank changed: {name}: {actual.get(name)} != {priority}")

    rows.sort(key=lambda row: (row[0] is None, -(row[0] or 0), row[1]))
    report = [
        "# Active behavior registry", "",
        f"Registered tasks: {len(rows)}; Java files in task package: {len(list(TASKS.glob('*.java')))}.",
        "Stable authored order is used initially; completed tasks rotate within equal ranks.",
        "Line numbers point to predicates; direct calls are only a static review hint.",
        "This report does not prove that prerequisites or indirect side effects are safe.", "",
        "| Rank | Initial order | Task | claims | holds | Direct movement/action calls in claims |",
        "|---:|---:|---|---:|---:|---|",
    ]
    for priority, order, name, claims, holds, direct in rows:
        report.append(f"| {priority if priority is not None else 'dynamic'} | {order + 1} | "
                      f"{name} | {claims or '—'} | {holds or '—'} | {direct or '—'} |")
    report.extend(["", "## Predicate inventory", ""])
    for name in active:
        source = (TASKS / f"{name}.java").read_text(encoding="utf-8")
        report.extend([f"### {name}", ""])
        for predicate in ("rank", "claims", "done", "держит"):
            line, body = method(source, predicate)
            if line:
                report.extend([f"{predicate} (line {line})", "```java", body.strip(), "```", ""])
    report.extend(["## Other files in task package", ""])
    report.extend(f"- {p.name}" for p in sorted(TASKS.glob("*.java")) if p.stem not in active)
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text("\n".join(report) + "\n", encoding="utf-8")
    print(f"Behavior registry: {len(rows)} active tasks, {len(duplicates)} duplicate registrations; report {REPORT.name}")


if __name__ == "__main__":
    main()
