#!/usr/bin/env python3
"""Reject empty, skipped or failed test suites. Keep explicit floors to detect missing registration."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent

def verify(paths, minimum, label):
    paths = list(paths)
    if not paths:
        raise SystemExit(f"{label}: missing reports")
    count = 0
    for path in paths:
        tree = ET.parse(path)
        cases = list(tree.iter("testcase"))
        count += len(cases)
        for case in cases:
            if any(case.find(tag) is not None for tag in ("failure", "error", "skipped")):
                raise SystemExit(f"{label}: failed/skipped {case.get('name')}")
    if count < minimum:
        raise SystemExit(f"{label}: {count} < {minimum} expected tests")
    print(f"{label}: {count} executed, zero failure/error/skip")

if __name__ == "__main__":
    verify((ROOT / "build/test-results/test").glob("TEST-*.xml"), 45, "JUnit")
    verify([ROOT / "build/behavior-gametest.xml"], 233, "Fabric GameTest")
