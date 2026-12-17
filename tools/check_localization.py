"""Check stable RU/EN keys and migrated command/UI strings."""
import json
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
lang = root / "assets/assets/mcfriend/lang"

def read(name):
    def unique(pairs):
        out = {}
        for k, v in pairs:
            if k in out:
                raise AssertionError(f"duplicate localization key: {k}")
            out[k] = v
        return out
    return json.loads((lang / name).read_text(encoding="utf-8"), object_pairs_hook=unique)

assert not (lang / "ui_en.json").exists(), "obsolete UI dictionary returned"
ru, en = read("ru_ru.json"), read("en_us.json")
assert ru.keys() == en.keys(), "RU/EN key mismatch"
for key in ru:
    assert isinstance(ru[key], str) and isinstance(en[key], str), key
    if key.startswith(("mcfriend.command.", "mcfriend.ui.", "mcfriend.status.", "mcfriend.skill_text.", "mcfriend.wheel_text.", "mcfriend.text.")):
        assert ru[key].strip() and en[key].strip(), key
        # The Russian command spelling is intentionally unchanged.
        assert not re.search(r"[А-Яа-яЁё]", en[key].replace("/боря строй стоп", "")), key
        assert sorted(re.findall(r"%\d+\$s", ru[key])) == sorted(re.findall(r"%\d+\$s", en[key])), key
for path in (root / "src").rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    assert "ui_en.json" not in source, f"{path}: obsolete dictionary reference"
    for key in re.findall(r'"(mcfriend\.(?:command|ui|status|skill_text|wheel_text|text)\.[a-z0-9_]+(?:\.[a-z0-9_]+)*)"', source):
        assert key in ru, f"{path}: missing {key}"
for i in range(1, 7):
    assert not re.search(r"[А-Яа-яЁё]", en[f"mcfriend.ask.mine.{i}"])
# Catnip shuffle-bag variants must exist and be distinct in both languages.
for dictionary in (ru, en):
    catnip = [dictionary[f"mcfriend.catnip.enjoy.{i}"] for i in range(24)]
    assert len(set(catnip)) == 24 and all(s.strip() for s in catnip), "duplicate/empty catnip reaction"
    assert len([key for key in dictionary if key.startswith("mcfriend.catnip.enjoy.")]) == 24
print(f"Localization: {len(ru)} matching RU/EN keys")
