#!/usr/bin/env python3
"""Regression for a change hidden behind the same invokedynamic instruction."""
from pathlib import Path
import subprocess
import tempfile
import zipfile
from check_behavior_semantics import disassemble, metadata


def fixture(root, method, field):
    root.mkdir()
    source = root / "Probe.java"
    source.write_text(
        "import java.util.function.Supplier;"
        "public class Probe {"
        f"public static final int VALUE = {field};"
        "public static String a(){return \"a\";}"
        "public static String b(){return \"b\";}"
        f"public static Supplier<String> supplier(){{return Probe::{method};}}"
        "}", encoding="utf-8")
    subprocess.run(["javac", "-g:none", str(source)], check=True)
    jar = root / "probe.jar"
    with zipfile.ZipFile(jar, "w") as archive:
        archive.write(root / "Probe.class", "Probe.class")
    meta = metadata(jar, {"Probe"})
    return meta["Probe"], disassemble(jar, ["Probe"], meta)


def main():
    with tempfile.TemporaryDirectory() as work:
        root = Path(work)
        a, methods_a = fixture(root / "a", "a", 1)
        b, methods_b = fixture(root / "b", "b", 2)
        assert a.fields[("VALUE", "I")] != b.fields[("VALUE", "I")]
        assert a.shape == b.shape
        key = ("Probe", "supplier", "()Ljava/util/function/Supplier;")
        assert methods_a[key] != methods_b[key], "changed bootstrap target was missed"
        assert methods_a[("Probe", "a", "()Ljava/lang/String;")] == methods_b[("Probe", "a", "()Ljava/lang/String;")]
        assert methods_a[("Probe", "<init>", "()V")] == methods_b[("Probe", "<init>", "()V")]
    print("Classfile audit regression: bootstrap targets and constant fields detected")


if __name__ == "__main__":
    main()
