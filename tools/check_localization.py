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

ru, en = read("ru_ru.json"), read("en_us.json")
assert ru.keys() == en.keys(), "RU/EN key mismatch"
for key in ru:
    assert isinstance(ru[key], str) and isinstance(en[key], str), key
    if key.startswith(("mcfriend.command.", "mcfriend.ui.", "mcfriend.status.", "mcfriend.skill_text.", "mcfriend.wheel_text.")):
        assert ru[key].strip() and en[key].strip(), key
        assert not re.search(r"[А-Яа-яЁё]", en[key]), key
        assert sorted(re.findall(r"%\d+\$s", ru[key])) == sorted(re.findall(r"%\d+\$s", en[key])), key
for path in (root / "src").rglob("*.java"):
    source = path.read_text(encoding="utf-8")
    for key in re.findall(r'"(mcfriend\.(?:command|ui|status|skill_text|wheel_text)\.[a-z0-9_]+(?:\.[a-z0-9_]+)*)"', source):
        assert key in ru, f"{path}: missing {key}"
for i in range(1, 7):
    assert not re.search(r"[А-Яа-яЁё]", en[f"mcfriend.ask.mine.{i}"])
print(f"Localization: {len(ru)} matching RU/EN keys")
