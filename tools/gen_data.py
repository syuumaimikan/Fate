"""Generates data-pack JSON (damage types, tags, recipes, loot modifiers) and simple asset JSON (block/item models)."""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
DATA = os.path.join(ROOT, "data")
ASSETS = os.path.join(ROOT, "assets", "grailwar")
NS = "grailwar"

SERVANTS = ["arthur", "cu_chulainn", "gilgamesh", "medusa", "medea", "kojiro", "heracles", "enkidu", "richard", "alcides", "hippolyta", "dumas", "assassin_alamut", "jack", "pale_rider"]


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


# ------------------------------------------------------------------ damage types
for name, scaling, exh in [("servant", "when_caused_by_living_non_player", 0.1),
                           ("noble_phantasm", "never", 0.0),
                           ("magecraft", "when_caused_by_living_non_player", 0.0),
                           ("curse", "never", 0.0)]:
    write(os.path.join(DATA, NS, "damage_type", name + ".json"),
          {"message_id": f"{NS}.{name}", "exhaustion": exh, "scaling": scaling})

write(os.path.join(DATA, "minecraft", "tags", "damage_type", "bypasses_armor.json"),
      {"replace": False, "values": [f"{NS}:curse"]})
write(os.path.join(DATA, "minecraft", "tags", "damage_type", "bypasses_shield.json"),
      {"replace": False, "values": [f"{NS}:noble_phantasm", f"{NS}:curse"]})
write(os.path.join(DATA, "minecraft", "tags", "damage_type", "is_explosion.json"),
      {"replace": False, "values": []})
write(os.path.join(DATA, "minecraft", "tags", "damage_type", "no_knockback.json"),
      {"replace": False, "values": [f"{NS}:curse"]})


# ------------------------------------------------------------------ recipes
def shaped(name, pattern, key, result, count=1):
    write(os.path.join(DATA, NS, "recipe", name + ".json"), {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
        "key": {k: {"item": v} for k, v in key.items()},
        "result": {"id": result, "count": count}})


def shapeless(name, items, result, count=1):
    write(os.path.join(DATA, NS, "recipe", name + ".json"), {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": i} for i in items],
        "result": {"id": result, "count": count}})


shapeless("mercury_chalk", ["minecraft:quartz", "minecraft:redstone", "minecraft:bone_meal", "minecraft:lapis_lazuli"], f"{NS}:mercury_chalk")
shapeless("master_grimoire", ["minecraft:book", "minecraft:lapis_lazuli", "minecraft:redstone", "minecraft:feather"], f"{NS}:master_grimoire")
shapeless("seal_ink", [f"{NS}:spirit_origin", "minecraft:redstone", "minecraft:redstone", "minecraft:glass_bottle"], f"{NS}:seal_ink")
shaped("counterfeit_grail_shard", ["NRN", "RFR", "NRN"], {"N": "minecraft:gold_nugget", "R": "minecraft:redstone", "F": f"{NS}:grail_fragment"},
       f"{NS}:counterfeit_grail_shard")
shaped("holy_grail", ["FFF", "FGF", "FSF"], {"F": f"{NS}:grail_fragment", "G": "minecraft:gold_block", "S": "minecraft:nether_star"}, f"{NS}:holy_grail")

CATALYST_RECIPES = {
    "arthur": (["GDG", "DSD", "GDG"], {"G": "minecraft:gold_ingot", "D": "minecraft:diamond", "S": f"{NS}:spirit_origin"}),
    "cu_chulainn": (["RBR", "BSB", "RBR"], {"R": "minecraft:redstone", "B": "minecraft:bone", "S": f"{NS}:spirit_origin"}),
    "gilgamesh": (["GEG", "ESE", "GEG"], {"G": "minecraft:gold_block", "E": "minecraft:emerald", "S": f"{NS}:spirit_origin"}),
    "medusa": (["PFP", "FSF", "PFP"], {"P": "minecraft:amethyst_shard", "F": "minecraft:feather", "S": f"{NS}:spirit_origin"}),
    "medea": (["LEL", "ESE", "LEL"], {"L": "minecraft:lapis_lazuli", "E": "minecraft:ender_pearl", "S": f"{NS}:spirit_origin"}),
    "kojiro": (["IBI", "BSB", "IBI"], {"I": "minecraft:iron_ingot", "B": "minecraft:bamboo", "S": f"{NS}:spirit_origin"}),
    "heracles": (["OLO", "LSL", "OLO"], {"O": "minecraft:obsidian", "L": "minecraft:leather", "S": f"{NS}:spirit_origin"}),
    "enkidu": (["CGC", "GSG", "CGC"], {"C": "minecraft:clay_ball", "G": "minecraft:gold_nugget", "S": f"{NS}:spirit_origin"}),
    "richard": (["RGR", "ISI", "RGR"], {"R": "minecraft:red_wool", "G": "minecraft:gold_ingot", "I": "minecraft:iron_ingot", "S": f"{NS}:spirit_origin"}),
    "alcides": (["SBS", "BOB", "SBS"], {"S": "minecraft:spider_eye", "B": "minecraft:bow", "O": f"{NS}:spirit_origin"}),
    "hippolyta": (["GLG", "ASA", "GLG"], {"G": "minecraft:gold_ingot", "L": "minecraft:leather", "A": "minecraft:iron_axe", "S": f"{NS}:spirit_origin"}),
    "dumas": (["FIF", "BSB", "FIF"], {"F": "minecraft:feather", "I": "minecraft:ink_sac", "B": "minecraft:book", "S": f"{NS}:spirit_origin"}),
    "assassin_alamut": (["FWF", "DSD", "FWF"], {"F": "minecraft:feather", "W": "minecraft:white_wool", "D": "minecraft:iron_sword", "S": f"{NS}:spirit_origin"}),
    "jack": (["GNG", "NSN", "GNG"], {"G": "minecraft:gray_dye", "N": "minecraft:shears", "S": f"{NS}:spirit_origin"}),
    "pale_rider": (["BRB", "RSR", "BRB"], {"B": "minecraft:bone_block", "R": "minecraft:rotten_flesh", "S": f"{NS}:spirit_origin"}),
}
for sid, (pat, key) in CATALYST_RECIPES.items():
    shaped("catalyst_" + sid, pat, key, f"{NS}:catalyst_{sid}")

# ------------------------------------------------------------------ loot modifiers (catalysts in themed chests)
CHESTS = {
    "arthur": [("chests/stronghold_corridor", 0.10), ("chests/ancient_city", 0.06)],
    "cu_chulainn": [("chests/pillager_outpost", 0.12), ("chests/simple_dungeon", 0.05)],
    "gilgamesh": [("chests/desert_pyramid", 0.10), ("chests/bastion_treasure", 0.15)],
    "medusa": [("chests/underwater_ruin_big", 0.14), ("chests/shipwreck_treasure", 0.06)],
    "medea": [("chests/woodland_mansion", 0.20), ("chests/igloo_chest", 0.08)],
    "kojiro": [("chests/village/village_temple", 0.10), ("chests/abandoned_mineshaft", 0.04)],
    "heracles": [("chests/nether_bridge", 0.10), ("chests/bastion_bridge", 0.08)],
    "enkidu": [("chests/desert_pyramid", 0.08), ("chests/jungle_temple", 0.12)],
    "richard": [("chests/shipwreck_treasure", 0.08), ("chests/village/village_armorer", 0.06)],
    "alcides": [("chests/ruined_portal", 0.10), ("chests/nether_bridge", 0.06)],
    "hippolyta": [("chests/pillager_outpost", 0.10), ("chests/village/village_weaponsmith", 0.06)],
    "dumas": [("chests/woodland_mansion", 0.12), ("chests/village/village_cartographer", 0.06)],
    "assassin_alamut": [("chests/jungle_temple", 0.08), ("chests/desert_pyramid", 0.06)],
    "jack": [("chests/simple_dungeon", 0.08), ("chests/abandoned_mineshaft", 0.05)],
    "pale_rider": [("chests/ancient_city", 0.08), ("chests/simple_dungeon", 0.04)],
}
entries = []
for sid, tables in CHESTS.items():
    for table, chance in tables:
        name = f"catalyst_{sid}_{table.split('/')[-1]}"
        write(os.path.join(DATA, NS, "loot_modifiers", name + ".json"), {
            "type": f"{NS}:add_item",
            "conditions": [{"condition": "neoforge:loot_table_id", "loot_table_id": f"minecraft:{table}"}],
            "item": f"{NS}:catalyst_{sid}", "chance": chance})
        entries.append(f"{NS}:{name}")
for table, chance in [("chests/simple_dungeon", 0.35), ("chests/abandoned_mineshaft", 0.25), ("chests/desert_pyramid", 0.3)]:
    name = "chalk_" + table.split("/")[-1]
    write(os.path.join(DATA, NS, "loot_modifiers", name + ".json"), {
        "type": f"{NS}:add_item",
        "conditions": [{"condition": "neoforge:loot_table_id", "loot_table_id": f"minecraft:{table}"}],
        "item": f"{NS}:mercury_chalk", "chance": chance})
    entries.append(f"{NS}:{name}")
write(os.path.join(DATA, "neoforge", "loot_modifiers", "global_loot_modifiers.json"), {"replace": False, "entries": entries})

# ------------------------------------------------------------------ block assets
write(os.path.join(ASSETS, "blockstates", "summoning_circle.json"), {"variants": {"": {"model": f"{NS}:block/summoning_circle"}}})
write(os.path.join(ASSETS, "models", "block", "summoning_circle.json"), {
    "parent": "minecraft:block/block", "ambientocclusion": False,
    "textures": {"particle": f"{NS}:block/summoning_circle", "chalk": f"{NS}:block/summoning_circle"},
    "elements": [{"from": [0, 0, 0], "to": [16, 0.25, 16],
                  "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#chalk"},
                            "down": {"uv": [0, 0, 16, 16], "texture": "#chalk", "cullface": "down"}}}],
    "render_type": "minecraft:cutout"})

# ------------------------------------------------------------------ item models
GENERATED = ["mercury_chalk", "spirit_origin", "grail_fragment", "counterfeit_grail_shard", "holy_grail", "master_grimoire", "seal_ink"] + \
            ["catalyst_" + s for s in SERVANTS]
for it in GENERATED:
    write(os.path.join(ASSETS, "models", "item", it + ".json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{it}"}})
for it in ["gate_sword", "gate_spear", "gate_axe", "gate_greatsword", "gate_dagger", "crimson_spear"]:
    write(os.path.join(ASSETS, "models", "item", it + ".json"),
          {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{it}"}})
for s in SERVANTS:
    write(os.path.join(ASSETS, "models", "item", f"rogue_{s}_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})

print("data written,", len(entries), "loot modifiers")
