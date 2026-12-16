#!/usr/bin/env python3
"""Check tracked sources and current JAR; never print potential credentials."""
from pathlib import Path
import json
import re
import subprocess
import sys
import zipfile
from dialogue_inventory import ORIGINAL_DIALOGUE_COUNT, APPROVED_DIALOGUE_ADDITIONS, EXPECTED_DIALOGUE_COUNT

root = Path(__file__).resolve().parent.parent
src = root / "src"
errors = []
# Owner-provided, read-only reference archives. Only these exact Git blob IDs
# are permitted; they are not Gradle dependencies or production resources.
REFERENCE_ARCHIVES = {
    "fabric-api-0.116.15+1.21.1.jar": "4f43baf2a4698bd2c2c1b081c15095cef6095b60",
    "mcfriend-1.0.0.jar": "014fc52c26976d55cabb705d27e1dc2375df6ed7",
}
tracked = subprocess.check_output(["git", "ls-files", "-z"], cwd=root).decode().split("\0")
for name in filter(None, tracked):
    if name.startswith("src-intermediary/"):
        errors.append("Historical source must not be committed: " + name)
    if name.endswith((".jar", ".zip")) and name != "gradle/wrapper/gradle-wrapper.jar":
        expected = REFERENCE_ARCHIVES.get(name)
        if expected is None:
            errors.append("Unexpected tracked archive: " + name)
        elif subprocess.check_output(["git", "hash-object", "--", name], cwd=root).decode().strip() != expected:
            errors.append("Reference archive changed: " + name)

credential = re.compile(rb"\b(?:sk-[A-Za-z0-9_-]{20,}|gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,})\b")
for name in filter(None, tracked):
    path = root / name
    if not path.is_file() or path.suffix.lower() not in {".java", ".json", ".properties", ".txt", ".md", ".py", ".sh", ".gradle", ".yml", ".yaml", ".html", ".js"}:
        continue
    if credential.search(path.read_bytes()):
        errors.append(f"{name}: possible embedded credential")

for path in src.rglob("*.java"):
    data = path.read_text(encoding="utf-8")
    relative = path.relative_to(root)
    if path.name in {"Llm.java", "ChatWithBorya.java"}:
        errors.append(f"{relative}: removed external chat integration returned")
    if re.search(r"\b(?:Llm\s*\.|ChatWithBorya\s*\.)", data):
        errors.append(f"{relative}: removed external chat integration returned")
    if re.search(r"\b(?:java\.net\.http\.HttpClient|Https?URLConnection)\b", data):
        # The only authorized HTTP consumer is the client-only public release lookup.
        if relative.as_posix() != "src/net/donila/friend/client/ReleaseUpdate.java":
            errors.append(f"{relative}: unauthorized external HTTP client")
        elif ('https://api.github.com/repos/MrGlany/myfriend-Borya-reborn/releases?per_page=30' not in data
              or 'setInstanceFollowRedirects(false)' not in data
              or 'setConnectTimeout(' not in data or 'setReadTimeout(' not in data):
            errors.append(f"{relative}: release lookup lost its fixed endpoint or safety limits")
    if re.search(r'new\s+InetSocketAddress\s*\(\s*"0\.0\.0\.0"', data):
        errors.append(f"{relative}: debug server binds to all interfaces")
    if re.search(r'\b(?:apiKey|KEY)\s*=\s*"[^"\n]+"', data):
        errors.append(f"{relative}: possible embedded credential")

# A successful server test cannot detect missing client-only shader resources.
asset_root = root / "assets"
namespace = asset_root / "assets/mcfriend"
shader_root = namespace / "shaders/core"
required_shader_files = [
    shader_root / ("okno_mir." + suffix) for suffix in ("json", "vsh", "fsh")
]
for path in required_shader_files:
    if not path.is_file() or not path.stat().st_size:
        errors.append(f"Missing or empty client shader resource: {path.relative_to(root)}")

descriptor = required_shader_files[0]
if descriptor.is_file():
    try:
        shader = json.loads(descriptor.read_text(encoding="utf-8"))
        for stage in ("vertex", "fragment"):
            if shader.get(stage) != "mcfriend:okno_mir":
                errors.append(f"Unexpected okno_mir {stage} shader reference")
        samplers = {entry["name"] for entry in shader["samplers"]}
        uniforms = {entry["name"] for entry in shader["uniforms"]}
        # Validate both shader stages against the descriptor; the retired
        # decorative cutaway mask is no longer an obligatory sampler.
        declarations = set()
        for source in required_shader_files[1:]:
            if source.is_file():
                declarations.update(re.findall(r"^\s*uniform\s+(\w+)\s+(\w+)\s*;", source.read_text(encoding="utf-8"), re.M))
        declared_samplers = {name for kind, name in declarations if kind.startswith("sampler")}
        declared_uniforms = {name for kind, name in declarations if not kind.startswith("sampler")}
        if "Sampler0" not in samplers or samplers != declared_samplers:
            errors.append("okno_mir sampler descriptor differs from GLSL declarations")
        if uniforms != declared_uniforms:
            errors.append("okno_mir uniform descriptor differs from GLSL declarations")
        camera = (src / "net/donila/friend/client/okno/КамераБори.java").read_text(encoding="utf-8")
        expected_uniforms = set(re.findall(r'getUniformOrDefault\("([^"]+)"\)', camera))
        if expected_uniforms - uniforms:
            errors.append("Missing okno_mir uniforms: " + ", ".join(sorted(expected_uniforms - uniforms)))
    except (ValueError, KeyError, TypeError) as failure:
        errors.append(f"Invalid okno_mir descriptor: {failure}")

if "--jar" in sys.argv:
    # Validate against the same single numeric project version used by remapJar.
    versions = re.findall(r"(?m)^\s*version\s*=\s*['\"](\d+\.\d+\.\d+)['\"]\s*$",
                          (root / "build.gradle").read_text(encoding="utf-8"))
    if len(versions) != 1:
        sys.exit("Cannot identify a unique numeric release version in build.gradle")
    expected_version = versions[0]
    jars = [p for p in (root / "build/libs").glob("*.jar")
            if not p.name.endswith("-sources.jar")]
    if not jars:
        errors.append("No compiled Fabric JAR found")
    for jar in jars:
        with zipfile.ZipFile(jar) as archive:
            names = archive.namelist()
            if any(Path(n).name in REFERENCE_ARCHIVES for n in names):
                errors.append(f"{jar.name}: reference archive included in production JAR")
            # Every source asset in this namespace must reach the production JAR.
            expected_assets = {p.relative_to(asset_root).as_posix()
                               for p in namespace.rglob("*") if p.is_file()}
            missing_assets = sorted(expected_assets - set(names))
            if missing_assets:
                errors.append(f"{jar.name}: missing assets: " + ", ".join(missing_assets))
            for path in required_shader_files:
                entry = path.relative_to(asset_root).as_posix()
                if entry not in names:
                    errors.append(f"{jar.name}: missing shader {entry}")
                elif path.is_file() and archive.read(entry) != path.read_bytes():
                    errors.append(f"{jar.name}: shader bytes changed: {entry}")
            print(f"{jar.name}: checked {len(expected_assets)} source asset paths and client shader bytes")
            metadata = json.loads(archive.read("fabric.mod.json"))
            if metadata.get("id") != "mcfriend" or metadata.get("version") != expected_version:
                errors.append(f"{jar.name}: wrong mod id or release candidate version")
            if metadata.get("depends", {}).get("minecraft") != "1.21.1":
                errors.append(f"{jar.name}: wrong Minecraft target")
            if any("mcfriend_gametest" in n or n.endswith(("GameTests.class", "TestLootFixture.class")) for n in names):
                errors.append(f"{jar.name}: test fixture included in production JAR")
            if len(names) != len(set(names)):
                errors.append(f"{jar.name}: duplicate archive entries")
            if any(n.endswith(("/Llm.class", "/ChatWithBorya.class")) for n in names):
                errors.append(f"{jar.name}: external dialogue class found")
            dialogue = [n for n in names if re.match(r"assets/mcfriend/lines(?:_en)?/.*\.md$", n)]
            if len(dialogue) != EXPECTED_DIALOGUE_COUNT:
                errors.append(f"{jar.name}: expected {ORIGINAL_DIALOGUE_COUNT} original and "
                              f"{len(APPROVED_DIALOGUE_ADDITIONS)} approved additional dialogue resources; got {len(dialogue)}")
            else:
                print(f"{jar.name}: {len(dialogue)} dialogue resources")
            absent = APPROVED_DIALOGUE_ADDITIONS - set(dialogue)
            if absent:
                errors.append(f"{jar.name}: missing approved dialogue: " + ", ".join(sorted(absent)))
            for entry in dialogue:
                source = asset_root / entry
                if not source.is_file() or archive.read(entry) != source.read_bytes():
                    errors.append(f"{jar.name}: unexpected or modified dialogue resource {entry}")
            for name in names:
                if name.endswith((".class", ".json", ".properties", ".txt", ".md", ".html", ".js")):
                    if credential.search(archive.read(name)):
                        errors.append(f"{jar.name}: possible embedded credential in {name}")
    for path in sorted(src.rglob("*.java")):
        data = path.read_text(encoding="utf-8")
        if "ServerPlayNetworking.registerGlobalReceiver" in data or "CommandRegistrationCallback.EVENT.register" in data:
            print("Server entrypoint:", path.relative_to(root))
if errors:
    print("\n".join(errors), file=sys.stderr)
    sys.exit(1)
print("Security checks passed (current tracked tree and requested build only)")
