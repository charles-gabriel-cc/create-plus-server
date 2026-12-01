import argparse
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile


SOURCE = Path(__file__).resolve().parent
PROFILE = SOURCE.parents[1]
LIBRARIES = (
    "net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar",
    "net/neoforged/neoforge/21.1.266/neoforge-21.1.266-universal.jar",
    "net/neoforged/fancymodloader/loader/4.0.45/loader-4.0.45.jar",
    "net/neoforged/bus/8.0.5/bus-8.0.5.jar",
    "net/neoforged/mergetool/2.0.3/mergetool-2.0.3-api.jar",
    "net/fabricmc/sponge-mixin/0.16.5+mixin.0.8.7/sponge-mixin-0.16.5+mixin.0.8.7.jar",
    "org/joml/joml/1.10.8/joml-1.10.8.jar",
    "org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar",
    "it/unimi/dsi/fastutil/8.5.18/fastutil-8.5.18.jar",
    "com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar",
    "com/mojang/authlib/6.0.54/authlib-6.0.54.jar",
    "com/mojang/datafixerupper/8.0.16/datafixerupper-8.0.16.jar",
    "com/google/guava/guava/33.3.1-jre/guava-33.3.1-jre.jar",
    "com/google/code/gson/gson/2.11.0/gson-2.11.0.jar",
)


def find_single(directory: Path, pattern: str) -> Path:
    matches = sorted(directory.glob(pattern))
    if not matches:
        raise SystemExit(f"Missing mod dependency matching {pattern} in {directory}")
    return matches[-1]


def extract_jarjar(parent_jar: Path, prefix: str, dest_dir: Path) -> Path:
    with ZipFile(parent_jar, "r") as zf:
        for name in zf.namelist():
            if name.startswith(prefix) and name.endswith(".jar"):
                out = dest_dir / Path(name).name
                out.write_bytes(zf.read(name))
                return out
    raise SystemExit(f"Missing embedded jar {prefix}*.jar in {parent_jar}")


def main():
    parser = argparse.ArgumentParser(description="Build Punchy Sable Compat with JDK 21.")
    parser.add_argument(
        "--output",
        type=Path,
        default=PROFILE / "mods/punchy-sable-compat-1.0.0-neoforge-1.21.1.jar",
    )
    args = parser.parse_args()
    libraries = PROFILE.parents[1] / "meta/libraries"
    deps = [libraries / path for path in LIBRARIES]
    missing = [str(path) for path in deps if not path.is_file()]
    if missing:
        raise SystemExit("Missing build dependencies:\n" + "\n".join(missing))

    mods_dir = PROFILE / "mods"
    sable_jar = find_single(mods_dir, "sable-neoforge-*.jar")
    punchy_moves_jar = find_single(mods_dir, "punchy-moves-*.jar")
    punchy_jars = [
        p for p in sorted(mods_dir.glob("punchy-*.jar"))
        if not p.name.startswith(("punchy-moves-", "punchy-sable-"))
    ]
    if not punchy_jars:
        raise SystemExit(f"Missing Punchy jar in {mods_dir}")
    punchy_jar = punchy_jars[-1]

    sources = sorted((SOURCE / "src/main/java").rglob("*.java"))
    resources = SOURCE / "src/main/resources"
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="punchy-sable-compat-", dir=args.output.parent) as temporary:
        build = Path(temporary)
        classes = build / "classes"
        classes.mkdir()
        sable_companion_jar = extract_jarjar(sable_jar, "META-INF/jarjar/sable-companion-", build)
        classpath = [*deps, sable_jar, sable_companion_jar, punchy_moves_jar, punchy_jar]
        subprocess.run([
            "javac", "-encoding", "UTF-8", "--release", "21", "-proc:none",
            "-cp", os.pathsep.join(map(str, classpath)), "-d", classes, *sources,
        ], check=True)
        artifact = build / args.output.name
        with ZipFile(artifact, "w", ZIP_DEFLATED) as jar:
            for folder in (classes, resources):
                for path in sorted(folder.rglob("*")):
                    if path.is_file():
                        jar.write(path, path.relative_to(folder).as_posix())
        artifact.replace(args.output)
    print(f"Built {args.output}")


if __name__ == "__main__":
    main()
