#!/usr/bin/env python3
"""Locate exactly one installable versioned Fabric archive from a clean build."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
NAME = re.compile(r"myfriend-Borya-reborn-(.+)-fabric-(.+)\.jar")


def find_archive(root: Path = ROOT) -> Path:
    archives = sorted(
        p for p in (root / "build/libs").glob("myfriend-Borya-reborn-*-fabric-*.jar")
        if p.is_file() and NAME.fullmatch(p.name)
        and not p.name.endswith(("-sources.jar", "-dev.jar"))
    )
    if len(archives) != 1:
        raise SystemExit(f"Expected one installable Fabric JAR, found {len(archives)}; run gradlew clean build")
    return archives[0]


if __name__ == "__main__":
    print(find_archive())
