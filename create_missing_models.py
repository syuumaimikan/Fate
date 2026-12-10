#!/usr/bin/env python3
"""Create missing item models for spawn eggs and catalysts"""

import json
from pathlib import Path

# Spawn egg models (these use the built-in spawn_egg model)
SPAWN_EGGS = [
    "rogue_arthur_spawn_egg", "rogue_emiya_spawn_egg", "rogue_cu_chulainn_spawn_egg",
    "rogue_medusa_spawn_egg", "rogue_medea_spawn_egg", "rogue_kojiro_spawn_egg",
    "rogue_hassan_spawn_egg", "rogue_heracles_spawn_egg", "rogue_gilgamesh_spawn_egg",
    "rogue_angra_mainyu_spawn_egg", "rogue_enkidu_spawn_egg", "rogue_richard_spawn_egg",
    "rogue_alcides_spawn_egg", "rogue_hippolyta_spawn_egg", "rogue_dumas_spawn_egg",
    "rogue_assassin_alamut_spawn_egg", "rogue_jack_spawn_egg", "rogue_pale_rider_spawn_egg",
    "rogue_prelati_spawn_egg", "rogue_hassan_true_spawn_egg", "rogue_humbaba_spawn_egg",
    "rogue_watcher_spawn_egg", "rogue_artoria_alter_spawn_egg", "rogue_lancelot_berserker_spawn_egg",
    "rogue_diarmuid_spawn_egg", "rogue_iskandar_spawn_egg", "rogue_gilles_spawn_egg",
    "rogue_kirei_assassin_spawn_egg", "rogue_lancelot_saber_spawn_egg", "rogue_emiya_assassin_spawn_egg",
    "rogue_sakura_alter_spawn_egg", "rogue_taiga_spawn_egg", "rogue_zouken_spawn_egg",
    "rogue_shinji_spawn_egg", "rogue_nero_spawn_egg", "rogue_tamamo_spawn_egg",
    "rogue_altera_spawn_egg", "rogue_gawain_spawn_egg", "rogue_robin_hood_spawn_egg",
    "rogue_mordred_spawn_egg", "rogue_jeanne_spawn_egg", "rogue_siegfried_spawn_egg",
    "rogue_karna_spawn_egg", "rogue_vlad_apocrypha_spawn_egg", "rogue_achilles_spawn_egg",
    "rogue_astolfo_spawn_egg", "rogue_fran_spawn_egg", "rogue_semiramis_spawn_egg",
    "rogue_mash_spawn_egg", "rogue_orion_spawn_egg", "rogue_arcueid_spawn_egg",
    "rogue_shiki_tohno_spawn_egg", "rogue_shiki_ryougi_spawn_egg", "rogue_aoko_spawn_egg",
    "rogue_ciel_spawn_egg"
]

# Catalyst models
CATALYSTS = [
    "catalyst_arthur", "catalyst_emiya", "catalyst_cu_chulainn", "catalyst_gilgamesh",
    "catalyst_medusa", "catalyst_medea", "catalyst_kojiro", "catalyst_hassan",
    "catalyst_heracles", "catalyst_angra_mainyu", "catalyst_enkidu", "catalyst_richard",
    "catalyst_alcides", "catalyst_hippolyta", "catalyst_dumas", "catalyst_assassin_alamut",
    "catalyst_jack", "catalyst_pale_rider", "catalyst_prelati", "catalyst_hassan_true",
    "catalyst_humbaba", "catalyst_watcher", "catalyst_artoria_alter", "catalyst_lancelot_berserker",
    "catalyst_diarmuid", "catalyst_iskandar", "catalyst_gilles", "catalyst_kirei_assassin",
    "catalyst_lancelot_saber", "catalyst_emiya_assassin", "catalyst_sakura_alter",
    "catalyst_taiga", "catalyst_zouken", "catalyst_shinji", "catalyst_nero",
    "catalyst_tamamo", "catalyst_altera", "catalyst_gawain", "catalyst_robin_hood",
    "catalyst_mordred", "catalyst_jeanne", "catalyst_siegfried", "catalyst_karna",
    "catalyst_vlad_apocrypha", "catalyst_achilles", "catalyst_astolfo", "catalyst_fran",
    "catalyst_semiramis", "catalyst_mash", "catalyst_orion", "catalyst_arcueid",
    "catalyst_shiki_tohno", "catalyst_shiki_ryougi", "catalyst_aoko", "catalyst_ciel"
]

# Other items
OTHER_ITEMS = ["contract", "mercury_chalk", "spirit_origin", "grail_fragment", 
               "counterfeit_grail_shard", "holy_grail", "master_grimoire", "seal_ink",
               "gate_sword", "gate_spear", "gate_axe", "gate_greatsword", "gate_dagger", "crimson_spear"]

model_dir = Path("src/main/resources/assets/grailwar/models/item")
model_dir.mkdir(parents=True, exist_ok=True)

# Spawn egg model template
egg_template = {
    "parent": "item/template_spawn_egg"
}

# Catalyst/standard item template
item_template = {
    "parent": "minecraft:item/generated",
    "textures": {
        "layer0": "grailwar:item/{name}"
    }
}

# Other items template
other_template = {
    "parent": "minecraft:item/generated",
    "textures": {
        "layer0": "grailwar:item/{name}"
    }
}

created = 0

for name in SPAWN_EGGS:
    model_path = model_dir / f"{name}.json"
    if not model_path.exists():
        with open(model_path, 'w') as f:
            json.dump(egg_template, f, indent=2)
            f.write('\n')
        created += 1
        print(f"Created: {name}.json")
    else:
        print(f"Exists: {name}.json")

for name in CATALYSTS:
    model_path = model_dir / f"{name}.json"
    if not model_path.exists():
        t = dict(item_template)
        t["textures"]["layer0"] = f"grailwar:item/{name}"
        with open(model_path, 'w') as f:
            json.dump(t, f, indent=2)
            f.write('\n')
        created += 1
        print(f"Created: {name}.json")
    else:
        print(f"Exists: {name}.json")

for name in OTHER_ITEMS:
    model_path = model_dir / f"{name}.json"
    if not model_path.exists():
        t = dict(other_template)
        t["textures"]["layer0"] = f"grailwar:item/{name}"
        with open(model_path, 'w') as f:
            json.dump(t, f, indent=2)
            f.write('\n')
        created += 1
        print(f"Created: {name}.json")
    else:
        print(f"Exists: {name}.json")

print(f"\nTotal created: {created}")
