#!/usr/bin/env python3
"""Copy the canonical manual acceptance section into the test ZIP."""
from pathlib import Path
root = Path(__file__).resolve().parent.parent
audit = (root / "DOCS FOR WORK/2026-12-06-AUDIT.md").read_text(encoding="utf-8")
start = audit.index("### Ручная приёмка перед выпуском — все разделы")
end = audit.index("\n## 8.", start)
out = root / "build/test-package/TESTING.md"
out.write_text("# McFriend 1.5.18 — тестовая сборка, НЕ релиз\n\n" + audit[start:end].strip() + "\n", encoding="utf-8")
