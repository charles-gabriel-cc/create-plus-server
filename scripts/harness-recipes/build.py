import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile


ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "src"
JAVA_SRC = ROOT / "java"
PROFILE = ROOT.parents[1]
LIBRARIES = (
    "net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar",
    "net/neoforged/neoforge/21.1.266/neoforge-21.1.266-universal.jar",
    "net/neoforged/fancymodloader/loader/4.0.45/loader-4.0.45.jar",
    "net/neoforged/bus/8.0.5/bus-8.0.5.jar",
    "net/neoforged/mergetool/2.0.3/mergetool-2.0.3-api.jar",
    "net/fabricmc/sponge-mixin/0.16.5+mixin.0.8.7/sponge-mixin-0.16.5+mixin.0.8.7.jar",
    "org/joml/joml/1.10.8/joml-1.10.8.jar",
    "org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar",
    "com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar",
    "com/google/guava/guava/33.3.1-jre/guava-33.3.1-jre.jar",
    "com/google/code/gson/gson/2.11.0/gson-2.11.0.jar",
)

DISABLED_RECIPE = {
    "neoforge:conditions": [
        {"type": "neoforge:false"}
    ],
    "type": "minecraft:crafting_shapeless",
    "ingredients": [],
    "result": {"id": "minecraft:barrier"}
}

DISABLED_PATHS = (
    "data/adventurers_harness/recipe/iron_harness_arm.json",
    "data/adventurers_harness/recipe/iron_harness.json",
    "data/adventurers_harness/recipe/diamond_harness_arm.json",
    "data/adventurers_harness/recipe/diamond_harness.json",
    "data/adventurers_harness/recipe/netherite_harness_smithing.json",
)

HARDENED_RECIPES = {
    "data/create_adventurers_harness/recipe/andesite_harness_arm.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "ISI",
            "CPC",
            "AGA"
        ],
        "key": {
            "I": {"item": "create:iron_sheet"},
            "S": {"item": "create:shaft"},
            "C": {"item": "create:andesite_casing"},
            "P": {"item": "create:mechanical_piston"},
            "A": {"item": "create:andesite_alloy"},
            "G": {"item": "create:large_cogwheel"}
        },
        "result": {"id": "create_adventurers_harness:andesite_harness_arm"}
    },
    "data/create_adventurers_harness/recipe/andesite_harness.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "A A",
            "ABA",
            "CLC"
        ],
        "key": {
            "A": {"item": "create_adventurers_harness:andesite_harness_arm"},
            "B": {"item": "create:copper_backtank"},
            "C": {"item": "create:copper_sheet"},
            "L": {"item": "minecraft:leather_chestplate"}
        },
        "result": {"id": "create_adventurers_harness:andesite_harness"}
    },
    "data/create_adventurers_harness/recipe/brass_harness_arm.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "BMB",
            "EAE",
            "CSC"
        ],
        "key": {
            "B": {"item": "create:brass_sheet"},
            "M": {"item": "create:precision_mechanism"},
            "E": {"item": "create:electron_tube"},
            "A": {"item": "create:mechanical_arm"},
            "C": {"item": "create:brass_casing"},
            "S": {"item": "create:sturdy_sheet"}
        },
        "result": {"id": "create_adventurers_harness:brass_harness_arm"}
    },
    "data/create_adventurers_harness/recipe/brass_harness.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "AAA",
            "AHA",
            "SNS"
        ],
        "key": {
            "A": {"item": "create_adventurers_harness:brass_harness_arm"},
            "H": {"item": "create_adventurers_harness:andesite_harness"},
            "S": {"item": "create:sturdy_sheet"},
            "N": {"item": "create:netherite_backtank"}
        },
        "result": {"id": "create_adventurers_harness:brass_harness"}
    },
    "data/adventurers_harness/recipe/hud_visor.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "BGB",
            "EME",
            " T "
        ],
        "key": {
            "B": {"item": "create:brass_sheet"},
            "G": {"item": "create:goggles"},
            "E": {"item": "create:electron_tube"},
            "M": {"item": "create:precision_mechanism"},
            "T": {"item": "minecraft:tinted_glass"}
        },
        "result": {"id": "adventurers_harness:hud_visor"}
    },
}


HIDDEN_ITEMS = (
    "adventurers_harness:iron_harness_arm",
    "adventurers_harness:iron_harness",
    "adventurers_harness:diamond_harness_arm",
    "adventurers_harness:diamond_harness",
)


def main():
    parser = argparse.ArgumentParser(
        description="Package Create+ Harness Recipes (disables non-Create harnesses, hides them in EMI, and hardens Create recipes)."
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=PROFILE / "mods/createplus-harness-recipes-1.0.0.jar",
    )
    args = parser.parse_args()

    # Materialize recipes under src/ so they are inspectable in Git
    for rel in DISABLED_PATHS:
        target = SOURCE / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(DISABLED_RECIPE, indent=2) + "\n", encoding="utf-8")

    for rel, recipe in HARDENED_RECIPES.items():
        target = SOURCE / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8")

    # Hide disabled Iron/Diamond harnesses & arms from EMI (and generic recipe viewers)
    emi_hide = SOURCE / "assets/emi/index/stacks/createplus_harness_hidden.json"
    emi_hide.parent.mkdir(parents=True, exist_ok=True)
    emi_hide.write_text(
        json.dumps({"removed": [f"item:{item}" for item in HIDDEN_ITEMS]}, indent=2) + "\n",
        encoding="utf-8",
    )

    tag_hide = SOURCE / "data/c/tags/item/hidden_from_recipe_viewers.json"
    tag_hide.parent.mkdir(parents=True, exist_ok=True)
    tag_hide.write_text(
        json.dumps({"replace": False, "values": list(HIDDEN_ITEMS)}, indent=2) + "\n",
        encoding="utf-8",
    )

    files = sorted(path for path in SOURCE.rglob("*") if path.is_file())
    for path in files:
        if path.suffix == ".json":
            json.loads(path.read_text(encoding="utf-8"))

    libraries = PROFILE.parents[1] / "meta/libraries"
    harness_jars = sorted((PROFILE / "mods").glob("adventurers_harness-*.jar"))
    if not harness_jars:
        raise SystemExit("Missing Adventurer's Harness jar in mods/")
    deps = [libraries / path for path in LIBRARIES] + [harness_jars[0]]
    missing = [str(path) for path in deps if not path.is_file()]
    if missing:
        raise SystemExit("Missing build dependencies:\n" + "\n".join(missing))

    java_sources = sorted(JAVA_SRC.rglob("*.java"))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="harness-recipes-", dir=args.output.parent) as temporary:
        build = Path(temporary)
        classes = build / "classes"
        classes.mkdir()
        subprocess.run([
            "javac", "-encoding", "UTF-8", "--release", "21", "-proc:none",
            "-cp", os.pathsep.join(map(str, deps)), "-d", classes, *java_sources,
        ], check=True)
        artifact = build / args.output.name
        with ZipFile(artifact, "w", ZIP_DEFLATED) as jar:
            for folder in (classes, SOURCE):
                for path in sorted(folder.rglob("*")):
                    if path.is_file():
                        jar.write(path, path.relative_to(folder).as_posix())
        artifact.replace(args.output)
    print(f"Built {args.output}")


if __name__ == "__main__":
    main()
