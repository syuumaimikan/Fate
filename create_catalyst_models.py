#!/usr/bin/env python3
"""Create missing catalyst item model files"""

import json
from pathlib import Path

# All catalysts from GWItems.java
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

model_dir = Path("src/main/resources/assets/grailwar/models/item")
model_dir.mkdir(parents=True, exist_ok=True)

template = {
    "parent": "minecraft:item/generated",
    "textures": {
        "layer0": "grailwar:item/{name}"
    }
}

created = 0
for catalyst in CATALYSTS:
    model_path = model_dir / f"{catalyst}.json"
    if not model_path.exists():
        with open(model_path, 'w') as f:
            json.dump(template, f, indent=2)
            f.write('\n')
        created += 1
        print(f"Created: {catalyst}.json")
    else:
        print(f"Exists: {catalyst}.json")

print(f"\nTotal created: {created}")
