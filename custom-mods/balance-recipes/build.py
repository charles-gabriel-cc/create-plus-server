import argparse
import json
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile


ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "src"
PROFILE = ROOT.parents[1]

DISABLED_RECIPE = {
    "neoforge:conditions": [
        {"type": "neoforge:false"}
    ],
    "type": "minecraft:crafting_shapeless",
    "ingredients": [],
    "result": {"id": "minecraft:barrier"},
}

DISABLED_PATHS = (
    # Create Nuclear: steel bypass (no heat) & duplicate compacting/decompacting recipes
    "data/createnuclear/recipe/mixing/steel.json",
    "data/createnuclear/recipe/crafting/crafting/steel_block_from_compacting.json",
    "data/createnuclear/recipe/crafting/crafting/steel_ingot_from_compacting.json",
    "data/createnuclear/recipe/crafting/crafting/steel_ingot_from_decompacting.json",
    "data/createnuclear/recipe/crafting/crafting/steel_nugget_from_decompacting.json",
    "data/createnuclear/recipe/crafting/steel_ingot_from_decompacting.json",
    "data/createnuclear/recipe/crafting/steel_nugget_from_decompacting.json",
    # Sophisticated Backpacks: banned upgrades
    "data/sophisticatedbackpacks/recipe/stack_upgrade_omega_tier.json",
    "data/sophisticatedbackpacks/recipe/inception_upgrade.json",
    # Create: Lanterns: meme dust smelting/smoking recipes
    "data/createlanterns/recipe/dust/miku_dust_smelting.json",
    "data/createlanterns/recipe/dust/miku_dust_smoking.json",
    "data/createlanterns/recipe/dust/playstation_dust_smelting.json",
    "data/createlanterns/recipe/dust/playstation_dust_smoking.json",
    "data/createlanterns/recipe/dust/steam_dust_smelting.json",
    "data/createlanterns/recipe/dust/steam_dust_smoking.json",
    "data/createlanterns/recipe/dust/whatsapp_dust_smelting.json",
    "data/createlanterns/recipe/dust/whatsapp_dust_smoking.json",
    "data/createlanterns/recipe/dust/xbox_dust_smelting.json",
    "data/createlanterns/recipe/dust/xbox_dust_smoking.json",
)


def backpack_upgrade(item_name, recipe_type, pattern, key):
    return {
        "neoforge:conditions": [
            {
                "type": "sophisticatedcore:item_enabled",
                "itemRegistryName": f"sophisticatedbackpacks:{item_name}",
            }
        ],
        "type": recipe_type,
        "category": "misc",
        "key": key,
        "pattern": pattern,
        "result": {
            "count": 1,
            "id": f"sophisticatedbackpacks:{item_name}",
        },
    }


CUSTOM_RECIPES = {
    # Legacy conversion for existing Create Nuclear steel ingots
    "data/createplus_balance_recipes/recipe/convert_createnuclear_steel_ingot.json": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [
            {"item": "createnuclear:steel_ingot"}
        ],
        "result": {"id": "alloyed:steel_ingot", "count": 1},
    },
    # Hardened Nuclear Bomb (requires Alex's Caves blocks + Create Nuclear enriched yellowcake + steel blocks)
    "data/alexscaves/recipe/nuclear_bomb.json": {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": [
            "SUS",
            "UFE",
            "SRS",
        ],
        "key": {
            "S": {"tag": "c:storage_blocks/steel"},
            "U": {"item": "alexscaves:block_of_uranium"},
            "F": {"item": "alexscaves:fissile_core"},
            "E": {"item": "createnuclear:enriched_yellowcake"},
            "R": {"item": "alexscaves:uranium_rod"},
        },
        "result": {"id": "alexscaves:nuclear_bomb", "count": 1},
    },
    # Sophisticated Backpacks upgrades integrated with Create (backpack tiers left unchanged)
    "data/sophisticatedbackpacks/recipe/upgrade_base.json": backpack_upgrade(
        "upgrade_base",
        "minecraft:crafting_shaped",
        ["SIS", "ALA", "SIS"],
        {
            "S": {"tag": "c:strings"},
            "I": {"item": "create:iron_sheet"},
            "A": {"item": "create:andesite_alloy"},
            "L": {"tag": "c:leathers"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/magnet_upgrade.json": backpack_upgrade(
        "magnet_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        ["EBE", "TPT", "B L"],
        {
            "E": {"tag": "c:ender_pearls"},
            "B": {"item": "create:brass_sheet"},
            "T": {"item": "create:electron_tube"},
            "P": {"item": "sophisticatedbackpacks:pickup_upgrade"},
            "L": {"tag": "c:gems/lapis"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/advanced_magnet_upgrade.json": backpack_upgrade(
        "advanced_magnet_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        ["ESE", "MPM", "T T"],
        {
            "E": {"tag": "c:ender_pearls"},
            "S": {"tag": "c:plates/steel"},
            "M": {"item": "create:precision_mechanism"},
            "P": {"item": "sophisticatedbackpacks:advanced_pickup_upgrade"},
            "T": {"item": "create:electron_tube"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/advanced_magnet_upgrade_from_basic.json": backpack_upgrade(
        "advanced_magnet_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        [" D ", "SMS", "TPT"],
        {
            "D": {"tag": "c:gems/diamond"},
            "S": {"tag": "c:plates/steel"},
            "M": {"item": "sophisticatedbackpacks:magnet_upgrade"},
            "P": {"item": "create:precision_mechanism"},
            "T": {"item": "create:electron_tube"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/tank_upgrade.json": backpack_upgrade(
        "tank_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        ["CTC", "PBP", "CTC"],
        {
            "C": {"item": "create:copper_sheet"},
            "T": {"item": "create:fluid_tank"},
            "P": {"item": "create:fluid_pipe"},
            "B": {"item": "sophisticatedbackpacks:upgrade_base"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/compacting_upgrade.json": backpack_upgrade(
        "compacting_upgrade",
        "minecraft:crafting_shaped",
        ["IPI", "CBC", "RIR"],
        {
            "I": {"item": "create:iron_sheet"},
            "P": {"item": "create:mechanical_press"},
            "C": {"item": "create:cogwheel"},
            "B": {"item": "sophisticatedbackpacks:upgrade_base"},
            "R": {"tag": "c:dusts/redstone"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/advanced_compacting_upgrade.json": backpack_upgrade(
        "advanced_compacting_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        [" D ", "BCB", "BPB"],
        {
            "D": {"tag": "c:gems/diamond"},
            "B": {"item": "create:brass_sheet"},
            "C": {"item": "sophisticatedbackpacks:compacting_upgrade"},
            "P": {"item": "create:precision_mechanism"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/feeding_upgrade.json": backpack_upgrade(
        "feeding_upgrade",
        "minecraft:crafting_shaped",
        ["EBE", "TUT", "C A"],
        {
            "E": {"tag": "c:ender_pearls"},
            "B": {"item": "create:brass_sheet"},
            "T": {"item": "create:electron_tube"},
            "U": {"item": "sophisticatedbackpacks:upgrade_base"},
            "C": {"item": "minecraft:golden_carrot"},
            "A": {"item": "minecraft:golden_apple"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/advanced_feeding_upgrade.json": backpack_upgrade(
        "advanced_feeding_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        [" D ", "SFS", "TPT"],
        {
            "D": {"tag": "c:gems/diamond"},
            "S": {"tag": "c:plates/steel"},
            "F": {"item": "sophisticatedbackpacks:feeding_upgrade"},
            "P": {"item": "create:precision_mechanism"},
            "T": {"item": "create:electron_tube"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/crafting_upgrade.json": backpack_upgrade(
        "crafting_upgrade",
        "minecraft:crafting_shaped",
        [" M ", "BUB", " C "],
        {
            "M": {"item": "create:mechanical_crafter"},
            "B": {"item": "create:brass_sheet"},
            "U": {"item": "sophisticatedbackpacks:upgrade_base"},
            "C": {"tag": "c:chests"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/anvil_upgrade.json": backpack_upgrade(
        "anvil_upgrade",
        "minecraft:crafting_shaped",
        ["ADA", "SUS", " P "],
        {
            "A": {"item": "minecraft:anvil"},
            "D": {"tag": "c:gems/diamond"},
            "S": {"tag": "c:plates/steel"},
            "U": {"item": "sophisticatedbackpacks:upgrade_base"},
            "P": {"item": "create:precision_mechanism"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/smelting_upgrade.json": backpack_upgrade(
        "smelting_upgrade",
        "minecraft:crafting_shaped",
        ["RIR", "BUB", "RFR"],
        {
            "I": {"item": "create:iron_sheet"},
            "B": {"item": "create:blaze_burner"},
            "U": {"item": "sophisticatedbackpacks:upgrade_base"},
            "F": {"item": "minecraft:furnace"},
            "R": {"tag": "c:dusts/redstone"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/auto_smelting_upgrade.json": backpack_upgrade(
        "auto_smelting_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        ["DCD", "BSB", "CPC"],
        {
            "D": {"tag": "c:gems/diamond"},
            "C": {"item": "create:chute"},
            "B": {"item": "create:brass_sheet"},
            "S": {"item": "sophisticatedbackpacks:smelting_upgrade"},
            "P": {"item": "create:precision_mechanism"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/blasting_upgrade.json": backpack_upgrade(
        "blasting_upgrade",
        "minecraft:crafting_shaped",
        ["RSR", "BUB", "RFR"],
        {
            "S": {"tag": "c:plates/steel"},
            "B": {"item": "create:blaze_burner"},
            "U": {"item": "sophisticatedbackpacks:upgrade_base"},
            "F": {"item": "minecraft:blast_furnace"},
            "R": {"tag": "c:dusts/redstone"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/auto_blasting_upgrade.json": backpack_upgrade(
        "auto_blasting_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        ["DCD", "SBS", "CPC"],
        {
            "D": {"tag": "c:gems/diamond"},
            "C": {"item": "create:smart_chute"},
            "S": {"tag": "c:plates/steel"},
            "B": {"item": "sophisticatedbackpacks:blasting_upgrade"},
            "P": {"item": "create:precision_mechanism"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/smoking_upgrade.json": backpack_upgrade(
        "smoking_upgrade",
        "minecraft:crafting_shaped",
        ["RCR", "BUB", "RFR"],
        {
            "C": {"item": "create:copper_sheet"},
            "B": {"item": "create:blaze_burner"},
            "U": {"item": "sophisticatedbackpacks:upgrade_base"},
            "F": {"item": "minecraft:smoker"},
            "R": {"tag": "c:dusts/redstone"},
        },
    ),
    "data/sophisticatedbackpacks/recipe/auto_smoking_upgrade.json": backpack_upgrade(
        "auto_smoking_upgrade",
        "sophisticatedcore:upgrade_next_tier",
        ["DCD", "BSB", "CPC"],
        {
            "D": {"tag": "c:gems/diamond"},
            "C": {"item": "create:chute"},
            "B": {"item": "create:brass_sheet"},
            "S": {"item": "sophisticatedbackpacks:smoking_upgrade"},
            "P": {"item": "create:precision_mechanism"},
        },
    ),
}

HIDDEN_ITEMS = (
    # Sophisticated Backpacks banned upgrades
    "sophisticatedbackpacks:stack_upgrade_omega_tier",
    "sophisticatedbackpacks:inception_upgrade",
    # Create Nuclear duplicate steel
    "createnuclear:steel_ingot",
    "createnuclear:steel_block",
    "createnuclear:steel_nugget",
    # Create: Lanterns meme items
    "createlanterns:miku_dust",
    "createlanterns:miku_leek",
    "createlanterns:miku_liquid_light_bucket",
    "createlanterns:miku_power_battery",
    "createlanterns:miku_power_ring",
    "createlanterns:playstation_dust",
    "createlanterns:playstation_liquid_light_bucket",
    "createlanterns:playstation_power_battery",
    "createlanterns:playstation_power_ring",
    "createlanterns:steam_dust",
    "createlanterns:steam_liquid_light_bucket",
    "createlanterns:steam_power_battery",
    "createlanterns:steam_power_ring",
    "createlanterns:whatsapp_dust",
    "createlanterns:whatsapp_liquid_light_bucket",
    "createlanterns:whatsapp_power_battery",
    "createlanterns:whatsapp_power_ring",
    "createlanterns:xbox_dust",
    "createlanterns:xbox_liquid_light_bucket",
    "createlanterns:xbox_power_battery",
    "createlanterns:xbox_power_ring",
)


def main():
    parser = argparse.ArgumentParser(
        description="Package Create+ Balance Recipes, a data-only mod (no Java)."
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=PROFILE / "mods/createplus-balance-recipes-1.0.0.jar",
    )
    args = parser.parse_args()

    for rel in DISABLED_PATHS:
        target = SOURCE / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(DISABLED_RECIPE, indent=2) + "\n", encoding="utf-8")

    for rel, recipe in CUSTOM_RECIPES.items():
        target = SOURCE / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8")

    emi_hide = SOURCE / "assets/emi/index/stacks/createplus_balance_hidden.json"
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

    args.output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(args.output, "w", ZIP_DEFLATED) as jar:
        for path in files:
            jar.write(path, path.relative_to(SOURCE).as_posix())
    print(f"Built {args.output} ({len(files)} entries)")


if __name__ == "__main__":
    main()
