"""Validate growth models and referenced cutout resources, without a client."""
import json
import math
import struct
from pathlib import Path

root = Path(__file__).resolve().parents[1] / "assets/assets/mcfriend"
variants = json.loads((root / "blockstates/catnip_bush.json").read_text())["variants"]
assert set(variants) == {f"age={i}" for i in range(8)}
counts = []
for stage in range(5):
    model = json.loads((root / f"models/block/catnip_{stage}.json").read_text())
    assert "parent" not in model, "No cross model"
    for texture in model["textures"].values():
        path = root / "textures" / (texture.split(":", 1)[1] + ".png")
        data = path.read_bytes()
        assert data[:8] == b"\x89PNG\r\n\x1a\n" and struct.unpack(">IIBB", data[16:26]) == (16, 16, 8, 6), path
    leaves = [e for e in model["elements"] if "rotation" in e]
    stems = [e for e in model["elements"] if "rotation" not in e]
    assert stems and leaves
    # Farmland collision surface is one model unit below the crop block.
    assert all(s["from"][1] == -1 for s in stems), (stage, "floating stem")
    for element in model["elements"]:
        lo, hi = element["from"], element["to"]
        assert all((-1 if axis == 1 and "rotation" not in element else 0) <= l <= h <= 16
                   for axis,(l,h) in enumerate(zip(lo,hi))), element
        for face in element["faces"].values():
            assert face["texture"][1:] in model["textures"]
    for leaf in leaves:
        assert set(leaf["faces"]) == {"up", "down"} and leaf["from"][1] == leaf["to"][1]
        rotation = leaf["rotation"]
        x,y,z = rotation["origin"]
        assert rotation["axis"] in ("x", "z") and abs(rotation["angle"]) in (22.5, 45)
        assert any(s["from"][0] <= x <= s["to"][0] and s["from"][2] <= z <= s["to"][2] and s["from"][1] <= y <= s["to"][1] for s in stems), leaf
        for xx in (leaf["from"][0], leaf["to"][0]):
            for zz in (leaf["from"][2], leaf["to"][2]):
                dx,dz = xx-x,zz-z
                angle = math.radians(rotation["angle"])
                if rotation["axis"] == "x":
                    point = (xx, y-dz*math.sin(angle), z+dz*math.cos(angle))
                else:
                    point = (x+dx*math.cos(angle), y+dx*math.sin(angle), zz)
                assert all(-1e-6 <= v <= 16+1e-6 for v in point), (stage, point)
    counts.append(len(leaves))
for age in range(8):
    stage = 4 if age == 7 else age//2
    options = variants[f"age={age}"]
    assert {v["y"] for v in options} == {0,90,180,270}
    assert all(v["model"] == f"mcfriend:block/catnip_{stage}" for v in options)
assert all(a < b for a,b in zip(counts,counts[1:]))
assert counts[4] >= 3*counts[1], "harvest age 2 must visibly thin the mature bush"
print("Catnip models: individual leaf counts", counts, "; all growth stages, stem attachments, texture references and rotated bounds verified")
