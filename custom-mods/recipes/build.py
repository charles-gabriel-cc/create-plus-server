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
    "result": {"id": "minecraft:barrier"},
}

DISABLED_PATHS = (
    # Adventurer's Harness: non-Create harnesses & smithing recipe
    "data/adventurers_harness/recipe/iron_harness_arm.json",
    "data/adventurers_harness/recipe/iron_harness.json",
    "data/adventurers_harness/recipe/diamond_harness_arm.json",
    "data/adventurers_harness/recipe/diamond_harness.json",
    "data/adventurers_harness/recipe/netherite_harness_smithing.json",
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
    # Thaumaturge: duplicate brass & zinc-free crucible bypass
    "data/thaumaturge/recipe/crucible/ingot_brass.json",
    "data/thaumaturge/recipe/ingot_brass_from_block.json",
    "data/thaumaturge/recipe/metal_brass.json",
    "data/thaumaturge/recipe/nugget_brass.json",
    "data/thaumaturge/recipe/nugget_brass_from_nuggets.json",
    "data/thaumaturge/recipe/plate_brass.json",
    # Electro Energetics: duplicate plant_oil compacting
    "data/electroenergetics/recipe/compacting/plant_oil.json",
    # Create Thrusters: duplicate electrical blocks (use Electro Energetics)
    "data/createthrusters/recipe/alternator.json",
    "data/createthrusters/recipe/andesite_cable.json",
    "data/createthrusters/recipe/industrial_motor.json",
    # Create Diesel Generators: Overworld lava & cheap gapple/gcarrot shortcuts
    "data/createdieselgenerators/recipe/bulk_fermenting/lava.json",
    "data/createdieselgenerators/recipe/basin_fermenting/golden_apple.json",
    "data/createdieselgenerators/recipe/basin_fermenting/golden_carrot.json",
    # Friends & Foes: duplicate waxed/oxidized lightning rods (VanillaBackport provides vanilla ones)
    "data/friendsandfoes/recipe/waxed_lightning_rod_from_honeycomb.json",
    "data/friendsandfoes/recipe/waxed_exposed_lightning_rod_from_honeycomb.json",
    "data/friendsandfoes/recipe/waxed_weathered_lightning_rod_from_honeycomb.json",
    "data/friendsandfoes/recipe/waxed_oxidized_lightning_rod_from_honeycomb.json",
    # Quark: disabled backpack, crate, and duplicate crop/chorus compressed blocks
    "data/quark/recipe/oddities/crafting/backpack.json",
    "data/quark/recipe/oddities/crafting/backpack_no_hide.json",
    "data/quark/recipe/oddities/crafting/crate.json",
    "data/quark/recipe/building/crafting/compressed/beetroot_crate.json",
    "data/quark/recipe/building/crafting/compressed/beetroot_crateuncompress.json",
    "data/quark/recipe/building/crafting/compressed/carrot_crate.json",
    "data/quark/recipe/building/crafting/compressed/carrot_crateuncompress.json",
    "data/quark/recipe/building/crafting/compressed/potato_crate.json",
    "data/quark/recipe/building/crafting/compressed/potato_crateuncompress.json",
    "data/quark/recipe/building/crafting/compressed/chorus_fruit_block.json",
    "data/quark/recipe/building/crafting/compressed/chorus_fruit_blockuncompress.json",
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
    # Create: Adventurer's Harness hardened recipes
    "data/create_adventurers_harness/recipe/andesite_harness_arm.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "ISI",
            "CPC",
            "AGA",
        ],
        "key": {
            "I": {"item": "create:iron_sheet"},
            "S": {"item": "create:shaft"},
            "C": {"item": "create:andesite_casing"},
            "P": {"item": "create:mechanical_piston"},
            "A": {"item": "create:andesite_alloy"},
            "G": {"item": "create:large_cogwheel"},
        },
        "result": {"id": "create_adventurers_harness:andesite_harness_arm"},
    },
    "data/create_adventurers_harness/recipe/andesite_harness.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "A A",
            "AIA",
            "CLC",
        ],
        "key": {
            "A": {"item": "create_adventurers_harness:andesite_harness_arm"},
            "I": {"item": "minecraft:iron_chestplate"},
            "C": {"item": "create:copper_sheet"},
            "L": {"item": "minecraft:leather"},
        },
        "result": {"id": "create_adventurers_harness:andesite_harness"},
    },
    "data/create_adventurers_harness/recipe/brass_harness_arm.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "BMB",
            "EAE",
            "CSC",
        ],
        "key": {
            "B": {"item": "create:brass_sheet"},
            "M": {"item": "create:precision_mechanism"},
            "E": {"item": "create:electron_tube"},
            "A": {"item": "create:mechanical_arm"},
            "C": {"item": "create:brass_casing"},
            "S": {"item": "create:sturdy_sheet"},
        },
        "result": {"id": "create_adventurers_harness:brass_harness_arm"},
    },
    "data/create_adventurers_harness/recipe/brass_harness.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "AAA",
            "AHA",
            "SMS",
        ],
        "key": {
            "A": {"item": "create_adventurers_harness:brass_harness_arm"},
            "H": {"item": "create_adventurers_harness:andesite_harness"},
            "S": {"item": "create:sturdy_sheet"},
            "M": {"item": "create:precision_mechanism"},
        },
        "result": {"id": "create_adventurers_harness:brass_harness"},
    },
    "data/adventurers_harness/recipe/hud_visor.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [
            "BGB",
            "EME",
            " T ",
        ],
        "key": {
            "B": {"item": "create:brass_sheet"},
            "G": {"item": "create:goggles"},
            "E": {"item": "create:electron_tube"},
            "M": {"item": "create:precision_mechanism"},
            "T": {"item": "minecraft:tinted_glass"},
        },
        "result": {"id": "adventurers_harness:hud_visor"},
    },
    # Legacy conversion for existing Create Nuclear steel ingots
    "data/createplus_recipes/recipe/convert_createnuclear_steel_ingot.json": {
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
    # Cosmonautics (rocketnautics): fix 3 lunar slabs mistakenly using stairs pattern
    "data/rocketnautics/recipe/lunar_regolith_slab.json": {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "group": "lunar_regolith_slab",
        "key": {"X": {"item": "rocketnautics:lunar_regolith"}},
        "pattern": ["XXX"],
        "result": {"count": 6, "id": "rocketnautics:lunar_regolith_slab"},
    },
    "data/rocketnautics/recipe/lunar_regolith_brick_slab.json": {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "group": "lunar_regolith_brick_slab",
        "key": {"X": {"item": "rocketnautics:lunar_regolith_brick"}},
        "pattern": ["XXX"],
        "result": {"count": 6, "id": "rocketnautics:lunar_regolith_brick_slab"},
    },
    "data/rocketnautics/recipe/lunar_shattered_regolith_slab.json": {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "group": "lunar_shattered_regolith_slab",
        "key": {"X": {"item": "rocketnautics:lunar_shattered_regolith"}},
        "pattern": ["XXX"],
        "result": {"count": 6, "id": "rocketnautics:lunar_shattered_regolith_slab"},
    },
    # Miner's Delight: port legacy 1.20 Create filling/emptying recipes to 1.21.1 schema
    "data/minersdelight/recipe/create/emptying/empty_milk_cup.json": {
        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "minersdelight"}],
        "type": "create:emptying",
        "ingredients": [{"item": "minersdelight:milk_cup"}],
        "results": [
            {"id": "minersdelight:copper_cup"},
            {"amount": 1000, "id": "minecraft:milk"},
        ],
    },
    "data/minersdelight/recipe/create/emptying/empty_water_cup.json": {
        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "minersdelight"}],
        "type": "create:emptying",
        "ingredients": [{"item": "minersdelight:water_cup"}],
        "results": [
            {"id": "minersdelight:copper_cup"},
            {"amount": 1000, "id": "minecraft:water"},
        ],
    },
    "data/minersdelight/recipe/create/filling/fill_milk_cup.json": {
        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "minersdelight"}],
        "type": "create:filling",
        "ingredients": [
            {"item": "minersdelight:copper_cup"},
            {"type": "neoforge:tag", "amount": 1000, "tag": "c:milk"},
        ],
        "results": [{"id": "minersdelight:milk_cup"}],
    },
    "data/minersdelight/recipe/create/filling/fill_water_cup.json": {
        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "minersdelight"}],
        "type": "create:filling",
        "ingredients": [
            {"item": "minersdelight:copper_cup"},
            {"type": "neoforge:single", "amount": 1000, "fluid": "minecraft:water"},
        ],
        "results": [{"id": "minersdelight:water_cup"}],
    },
    # Cataclysm vs Brick & Mortar: use 2x2 purpur_pillar for cataclysm:purpur_tiles
    "data/cataclysm/recipe/purpur_bricks.json": {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "pattern": ["##", "##"],
        "key": {"#": {"item": "minecraft:purpur_pillar"}},
        "result": {"id": "cataclysm:purpur_tiles", "count": 4},
    },
    # Create: Thaumaturgy: accept #c:plates/brass instead of hardcoded thaumaturge:plate_brass
    "data/create_thaumaturgy/recipe/arcane_workbench/aura_churner.json": {
        "neoforge:conditions": [{"type": "create_thaumaturgy:feature", "feature": "aura_churner"}],
        "type": "thaumaturge:arcane_workbench_shaped",
        "crystals": [
            {"aspect": "thaumaturge:aer", "amount": 3},
            {"aspect": "thaumaturge:ordo", "amount": 3},
        ],
        "key": {
            "P": {"tag": "c:plates/brass"},
            "S": {"item": "thaumaturge:stone_arcane"},
            "M": {"item": "create:mechanical_bearing"},
        },
        "pattern": [" P ", "SMS", " S "],
        "research": {"entry": "create_thaumaturgy:aura_churner"},
        "result": {"id": "create_thaumaturgy:aura_churner", "count": 1},
        "vis": 30,
    },
    "data/create_thaumaturgy/recipe/arcane_workbench/brass_gutter_plate.json": {
        "neoforge:conditions": [{"type": "create_thaumaturgy:feature", "feature": "instability_siphon"}],
        "type": "thaumaturge:arcane_workbench_shaped",
        "crystals": [{"aspect": "thaumaturge:aqua", "amount": 1}],
        "key": {
            "W": {"item": "thaumaturge:plank_greatwood"},
            "P": {"tag": "c:plates/brass"},
        },
        "pattern": ["WPW"],
        "research": {"entry": "create_thaumaturgy:instability_siphon"},
        "result": {"id": "create_thaumaturgy:brass_gutter_plate", "count": 2},
        "vis": 5,
    },
    "data/create_thaumaturgy/recipe/arcane_workbench/primal_distiller.json": {
        "neoforge:conditions": [{"type": "create_thaumaturgy:feature", "feature": "primal_distiller"}],
        "type": "thaumaturge:arcane_workbench_shaped",
        "crystals": [
            {"aspect": "thaumaturge:aqua", "amount": 3},
            {"aspect": "thaumaturge:ignis", "amount": 3},
            {"aspect": "thaumaturge:ordo", "amount": 2},
        ],
        "key": {
            "B": {"tag": "c:plates/brass"},
            "C": {"item": "create_thaumaturgy:arcane_casing"},
            "G": {"item": "minecraft:glass_pane"},
            "P": {"item": "create:fluid_pipe"},
            "W": {"item": "create:whisk"},
        },
        "pattern": ["BGB", "PCP", "BWB"],
        "research": {"entry": "create_thaumaturgy:primal_distiller"},
        "result": {"id": "create_thaumaturgy:primal_distiller", "count": 1},
        "vis": 40,
    },
    "data/create_thaumaturgy/recipe/arcane_workbench/steam_alembic.json": {
        "neoforge:conditions": [{"type": "create_thaumaturgy:feature", "feature": "steam_alembic"}],
        "type": "thaumaturge:arcane_workbench_shaped",
        "crystals": [
            {"aspect": "thaumaturge:aer", "amount": 3},
            {"aspect": "thaumaturge:aqua", "amount": 2},
            {"aspect": "thaumaturge:ignis", "amount": 2},
        ],
        "key": {
            "A": {"item": "thaumaturge:alembic"},
            "B": {"tag": "c:plates/brass"},
            "G": {"item": "minecraft:glass_pane"},
            "T": {"item": "thaumaturge:plate_thaumium"},
            "U": {"item": "thaumaturge:tube"},
        },
        "pattern": [" B ", "TAG", " U "],
        "research": {"entry": "create_thaumaturgy:steam_alembic"},
        "result": {"id": "create_thaumaturgy:steam_alembic", "count": 1},
        "vis": 40,
    },
    "data/create_thaumaturgy/recipe/arcane_workbench/vis_still.json": {
        "neoforge:conditions": [{"type": "create_thaumaturgy:feature", "feature": "vis_still"}],
        "type": "thaumaturge:arcane_workbench_shaped",
        "crystals": [
            {"aspect": "thaumaturge:ignis", "amount": 3},
            {"aspect": "thaumaturge:aqua", "amount": 3},
            {"aspect": "thaumaturge:ordo", "amount": 3},
        ],
        "key": {
            "S": {"item": "create:shaft"},
            "B": {"tag": "c:plates/brass"},
            "A": {"item": "thaumaturge:alembic"},
            "T": {"item": "thaumaturge:plate_thaumium"},
            "P": {"item": "create:fluid_pipe"},
        },
        "pattern": [" S ", "BAB", "TPT"],
        "research": {"entry": "create_thaumaturgy:vis_still"},
        "result": {"id": "create_thaumaturgy:vis_still", "count": 1},
        "vis": 40,
    },
    # Legacy 1:1 conversions for existing Thaumaturge brass & Friends&Foes waxed rod stocks
    "data/createplus_recipes/recipe/convert_thaumaturge_ingot_brass.json": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": "thaumaturge:ingot_brass"}],
        "result": {"id": "create:brass_ingot", "count": 1},
    },
    "data/createplus_recipes/recipe/convert_thaumaturge_plate_brass.json": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": "thaumaturge:plate_brass"}],
        "result": {"id": "create:brass_sheet", "count": 1},
    },
    "data/createplus_recipes/recipe/convert_thaumaturge_nugget_brass.json": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": "thaumaturge:nugget_brass"}],
        "result": {"id": "create:brass_nugget", "count": 1},
    },
    "data/createplus_recipes/recipe/convert_thaumaturge_metal_brass.json": {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": "thaumaturge:metal_brass"}],
        "result": {"id": "create:brass_block", "count": 1},
    },
    "data/createplus_recipes/recipe/convert_friendsandfoes_waxed_lightning_rod.json": {
        "type": "minecraft:crafting_shapeless",
        "category": "redstone",
        "ingredients": [{"item": "friendsandfoes:waxed_lightning_rod"}],
        "result": {"id": "minecraft:waxed_lightning_rod", "count": 1},
    },
    # Thrusters progression alignment (Titanium RCS + Platinum & Electro Energetics Ion Thruster)
    "data/createthrusters/recipe/rcs_thruster.json": {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": [" I ", "IBI", " S "],
        "key": {
            "I": {"tag": "c:plates/titanium"},
            "B": {"item": "createthrusters:blackstone_alloy"},
            "S": {"item": "create:shaft"},
        },
        "result": {"id": "createthrusters:rcs_thruster", "count": 1},
    },
    "data/createpropulsion/recipe/crafting/ion_thruster.json": {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": ["ABI", "SPS", "SCS"],
        "key": {
            "A": {"item": "electroenergetics:accumulator"},
            "B": {"tag": "c:plates/platinum"},
            "I": {"item": "electroenergetics:inductor"},
            "S": {"item": "create:sturdy_sheet"},
            "P": {"item": "create:precision_mechanism"},
            "C": {"item": "create:chute"},
        },
        "result": {"count": 1, "id": "createpropulsion:ion_thruster"},
    },
}

CUSTOM_TAGS = {
    "data/createnuclear/tags/item/anti_radiation_armor.json": {
        "replace": False,
        "values": [
            {"id": "alexscaves:hazmat_mask", "required": False},
            {"id": "alexscaves:hazmat_chestplate", "required": False},
            {"id": "alexscaves:hazmat_leggings", "required": False},
            {"id": "alexscaves:hazmat_boots", "required": False},
        ],
    },
    "data/createnuclear/tags/item/anti_radiation_helmet.json": {
        "replace": False,
        "values": [
            {"id": "alexscaves:hazmat_mask", "required": False},
        ],
    },
    "data/aileron/tags/item/elytra.json": {
        "replace": False,
        "values": [
            {"id": "cataclysm:ignitium_elytra_chestplate", "required": False},
        ],
    },
}

HIDDEN_ITEMS = (
    # Adventurer's Harness disabled non-Create tiers
    "adventurers_harness:iron_harness_arm",
    "adventurers_harness:iron_harness",
    "adventurers_harness:diamond_harness_arm",
    "adventurers_harness:diamond_harness",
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
    # Thaumaturge duplicate brass
    "thaumaturge:ingot_brass",
    "thaumaturge:plate_brass",
    "thaumaturge:nugget_brass",
    "thaumaturge:metal_brass",
    # Electro Energetics duplicate plant_oil bucket
    "electroenergetics:plant_oil_bucket",
    # Create Thrusters duplicate electrical items
    "createthrusters:alternator",
    "createthrusters:andesite_cable",
    "createthrusters:industrial_motor",
    # Friends & Foes duplicate lightning rods
    "friendsandfoes:exposed_lightning_rod",
    "friendsandfoes:weathered_lightning_rod",
    "friendsandfoes:oxidized_lightning_rod",
    "friendsandfoes:waxed_lightning_rod",
    "friendsandfoes:waxed_exposed_lightning_rod",
    "friendsandfoes:waxed_weathered_lightning_rod",
    "friendsandfoes:waxed_oxidized_lightning_rod",
    # Quark disabled backpack, crate, and duplicate compressed crop/chorus blocks
    "quark:backpack",
    "quark:crate",
    "quark:beetroot_crate",
    "quark:carrot_crate",
    "quark:potato_crate",
    "quark:chorus_fruit_block",
    # Create Nuclear 16 dyed anti-radiation armor variants (keep default_* visible)
    *(
        f"createnuclear:{color}_anti_radiation_{piece}"
        for color in (
            "black",
            "blue",
            "brown",
            "cyan",
            "gray",
            "green",
            "light_blue",
            "light_gray",
            "lime",
            "magenta",
            "orange",
            "pink",
            "purple",
            "red",
            "white",
            "yellow",
        )
        for piece in ("helmet", "chestplate", "leggings", "boots")
    ),
)

HIDDEN_FLUIDS = (
    "electroenergetics:plant_oil",
)


def main():
    parser = argparse.ArgumentParser(
        description="Package unified Create+ Recipes mod (overrides, EMI hiding, balance tweaks, and Harness Guide)."
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=PROFILE / "mods/createplus-recipes-1.0.0.jar",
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

    for rel, tag_data in CUSTOM_TAGS.items():
        target = SOURCE / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(tag_data, indent=2) + "\n", encoding="utf-8")

    emi_hide = SOURCE / "assets/emi/index/stacks/createplus_recipes_hidden.json"
    emi_hide.parent.mkdir(parents=True, exist_ok=True)
    emi_hide.write_text(
        json.dumps(
            {
                "removed": [
                    *(f"item:{item}" for item in HIDDEN_ITEMS),
                    *(f"fluid:{fluid}" for fluid in HIDDEN_FLUIDS),
                ]
            },
            indent=2,
        )
        + "\n",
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
    with tempfile.TemporaryDirectory(prefix="createplus-recipes-", dir=args.output.parent) as temporary:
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
    print(f"Built {args.output} ({len(files)} resource/data entries + {len(java_sources)} java files)")


if __name__ == "__main__":
    main()
