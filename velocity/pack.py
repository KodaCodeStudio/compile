"""Build importable Modrinth profiles from a remapped local JAR and pinned CDN links."""
import json
import zipfile
from pathlib import Path

jar = Path("build/libs/koda-velocity-0.1.0+1.21.1.jar")
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    assert json.loads(z.read("fabric.mod.json"))["id"] == "koda_velocity"
    mixins = json.loads(z.read("koda-velocity.mixins.json"))
    for name in mixins["client"] + mixins["mixins"]:
        assert mixins["package"].replace(".", "/") + "/" + name + ".class" in z.namelist()
    assert mixins["refmap"] in z.namelist()
mods = json.loads(Path("mods.lock.json").read_text())
for entry in mods.values():
    assert entry["downloads"][0].startswith("https://cdn.modrinth.com/data/")
    assert len(entry["hashes"]["sha512"]) == 128
    assert Path(entry["path"]).parent == Path("mods")
base = ["fabric-api", "lithium", "ferrite-core", "dynamic-fps", "modernfix", "krypton", "noisium"]
for profile, extra in [("Scaled", []), ("Horizon", ["sodium", "distanthorizons", "c2me-fabric"])]:
    index = {
        "formatVersion": 1, "game": "minecraft", "versionId": "0.1.0",
        "name": "Koda Velocity " + profile,
        "dependencies": {"minecraft": "1.21.1", "fabric-loader": "0.20.1"},
        "files": [dict(mods[key], env={"client": "required", "server": "unsupported"})
                  for key in base + extra],
    }
    out = jar.parent / ("Velocity-" + profile + ".mrpack")
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        z.write(jar, "overrides/mods/" + jar.name)
    with zipfile.ZipFile(out) as z:
        assert z.testzip() is None
        assert z.read("overrides/mods/" + jar.name) == jar.read_bytes()
    print(out, len(index["files"]), "external downloads")
