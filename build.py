"""Build against a local, unobfuscated Minecraft 26.4 Fabric installation."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

root = Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument("instance", type=Path, help="Fabric instance under .minecraft/versions")
parser.add_argument("--jdk", type=Path, default=os.getenv("JAVA_HOME"))
args = parser.parse_args()
instance = args.instance.resolve()
libraries = instance.parent.parent / "libraries"
metadata = json.loads((instance / (instance.name + ".json")).read_text("utf-8"))
resources = root / "src/main/resources"
mod = json.loads((resources / "fabric.mod.json").read_text("utf-8"))
game = instance / (instance.name + ".jar")
with zipfile.ZipFile(game) as z:
    if json.loads(z.read("version.json"))["id"] != mod["depends"]["minecraft"]:
        parser.error("Minecraft version must match fabric.mod.json")

classpath = [game]
for lib in metadata["libraries"]:
    group, artifact, version, *classifier = lib["name"].split(":")
    if classifier:
        continue
    path = libraries / group.replace(".", "/") / artifact / version / f"{artifact}-{version}.jar"
    if path.is_file():
        classpath.append(path)

out = root / "build/libs"
out.mkdir(parents=True, exist_ok=True)
jar = out / f"BetterFoliage-Remastered-{mod['version']}+mc26.4.jar"
compiler = args.jdk / "bin/javac" if args.jdk else "javac"
apis = list((instance / "mods").glob("fabric-api-*.jar"))
if len(apis) != 1:
    parser.error("Expected exactly one fabric-api-*.jar in mods")
with tempfile.TemporaryDirectory(dir=out.parent) as temp:
    classes = Path(temp) / "classes"
    with zipfile.ZipFile(apis[0]) as api:
        for name in api.namelist():
            if name.startswith("META-INF/jars/") and name.endswith(".jar"):
                module = Path(temp) / Path(name).name
                module.write_bytes(api.read(name))
                classpath.append(module)
    sources = sorted((root / "src/main/java").rglob("*.java"))
    subprocess.run([compiler, "--release", "25", "-encoding", "UTF-8", "-proc:none",
                    "-cp", os.pathsep.join(map(str, classpath)), "-d", classes, *sources], check=True)
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
        for folder in (classes, resources):
            for path in sorted(folder.rglob("*")):
                if path.is_file():
                    z.write(path, path.relative_to(folder))
print(jar)
