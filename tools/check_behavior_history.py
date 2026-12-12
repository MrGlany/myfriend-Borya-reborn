#!/usr/bin/env python3
"""Read-only comparison with original release archive; never execute historical code."""
from pathlib import Path
from io import BytesIO
import tarfile
import re
import subprocess
import zipfile

from test_build_archive import find_archive

ROOT = Path(__file__).resolve().parents[1]
BASE = "e973c728c6c68c127592a8e7f00216921b02bc0f"
PACKAGE = "net/donila/friend/task/"
REPORT = ROOT / "reports/behavior-history.md"
from hashlib import sha1
from dialogue_inventory import APPROVED_DIALOGUE_ADDITIONS, APPROVED_DIALOGUE_REVISIONS

def historical(path):
    return subprocess.check_output(["git", "show", f"{BASE}:{path}"], cwd=ROOT)

def baseline_dialogues():
    data = subprocess.check_output(
        ["git", "archive", BASE, "assets/assets/mcfriend/lines", "assets/assets/mcfriend/lines_en"],
        cwd=ROOT,
    )
    with tarfile.open(fileobj=BytesIO(data), mode="r:") as archive:
        return {member.name.removeprefix("assets/"): archive.extractfile(member).read()
                for member in archive.getmembers() if member.isfile()
                and re.fullmatch(r"assets/assets/mcfriend/lines(?:_en)?/.*\.md", member.name)}


def registrations(source):
    return set(re.findall(r"\bnew\s+(\w+)\s*\(\s*\)", source))

def dialogues(archive):
    return {n for n in archive.namelist()
            if re.fullmatch(r"assets/mcfriend/lines(?:_en)?/.*\.md", n)}

def main():
    current = registrations((ROOT / "src" / PACKAGE / "TaskRegistry.java").read_text(encoding="utf-8"))
    old_source = historical("src-intermediary/" + PACKAGE + "Tasks.java").decode()
    start = old_source.index("forBorya(")
    original = registrations(old_source[start:old_source.index("return new Tasks", start)])
    if not original:
        raise SystemExit("Cannot locate original task registration")
    built = find_archive(ROOT)
    with zipfile.ZipFile(BytesIO(historical("original-mcfriend-1.0.0.jar"))) as old, zipfile.ZipFile(built) as new:
        old_names, new_names = set(old.namelist()), set(new.namelist())
        if any(name.startswith('net/donila/friend/nodes/') and name.endswith('.class') for name in new_names):
            raise SystemExit('Retired parallel hunger graph leaked into the compiled mod')
        absent_in_reference = sorted(name for name in original if PACKAGE + name + ".class" not in old_names)
        if absent_in_reference:
            raise SystemExit("Original source/archive mismatch: " + ", ".join(absent_in_reference))
        missing = sorted(name for name in original
                         if name not in current or PACKAGE + name + ".class" not in new_names)
        old_lines, new_lines = dialogues(old), dialogues(new)
        shared = old_lines & new_lines
        identical = sum(old.read(name) == new.read(name) for name in shared)
        changed = sorted(name for name in shared if old.read(name) != new.read(name))
        baseline = baseline_dialogues()
        baseline_missing = sorted(set(baseline) - new_lines)
        baseline_extra = sorted(new_lines - set(baseline))
        baseline_changed = sorted(name for name in new_lines & set(baseline)
                                  if baseline[name] != new.read(name))
        report = [
            "# Original release comparison", "",
            f"Historical reference: {BASE}. Original archive read as ZIP; no historical code executed.",
            f"Original registered task classes: {len(original)}; current registry: {len(current)}.",
            f"Original tasks retained in registry and compiled archive: {len(original)-len(missing)}/{len(original)}.",
            f"Missing original tasks: {', '.join(missing) or 'none'}.",
            f"Additional registered tasks: {', '.join(sorted(current-original)) or 'none'}.",
            f"Original dialogue assets: {len(old_lines)}; current: {len(new_lines)}; shared: {len(shared)}; byte-identical: {identical}.",
            f"Missing original dialogue assets: {len(old_lines-new_lines)}; modified shared assets: {len(changed)}.",
            f"Dialogue changes versus pre-fork source: {len(baseline_changed)}; missing: {len(baseline_missing)}; extra: {len(baseline_extra)}.",
            "", "Changed or absent original dialogue resource paths (no contents):",
            *[f"- {name}" for name in sorted(set(changed) | (old_lines-new_lines))],
            "", "Registration and asset checks do not prove behavioral equivalence of compiled methods.",
        ]
        REPORT.parent.mkdir(parents=True, exist_ok=True)
        REPORT.write_text("\n".join(report) + "\n", encoding="utf-8")
        print("\n".join(report[:8]))
        if missing:
            raise SystemExit("Original registered tasks disappeared")
        if old_lines - new_lines:
            raise SystemExit("Original dialogue assets disappeared: " + ", ".join(sorted(old_lines - new_lines)))
        unexpected = sorted(set(baseline_extra) - APPROVED_DIALOGUE_ADDITIONS)
        absent_approved = sorted(APPROVED_DIALOGUE_ADDITIONS - set(baseline_extra))
        # Allow only explicitly reviewed dialogue contents, not a blanket file
        # exemption. All other historical byte-level checks remain in force.
        def blob_sha(name):
            data = new.read(name)
            return sha1(b"blob " + str(len(data)).encode("ascii") + b"\x00" + data).hexdigest()
        unapproved_changes = sorted(set(baseline_changed) - set(APPROVED_DIALOGUE_REVISIONS))
        wrong_revisions = sorted(name for name, digest in APPROVED_DIALOGUE_REVISIONS.items()
                                 if name not in new_lines or name not in baseline_changed or blob_sha(name) != digest)
        problems = unapproved_changes + wrong_revisions + baseline_missing + unexpected + absent_approved
        if problems:
            raise SystemExit("Dialogue inventory changed outside approved additions/revisions: "
                             + ", ".join(problems))

if __name__ == "__main__":
    main()
