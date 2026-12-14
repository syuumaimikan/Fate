# Get all servant types from ServantType.java and create comprehensive specs
import re
import json
import os

ROOT = os.path.dirname(os.path.abspath(__file__))

with open(os.path.join(ROOT, 'src/main/java/com/grailwar/core/ServantType.java'), 'r') as f:
    content = f.read()

# Extract all servant enum values with their data
pattern = r'^\s+([A-Z_]+)\("([^"]+)",\s+ServantClass\.(\w+),\s+\(\) -> GWEntities\.\w+\.get\(\),\s+\(\) -> GWItems\.\w+\.get\(\),\s+(0x[0-9A-F]+),\s+(0x[0-9A-F]+),\s+([\d.]+),\s+([\d.]+),\s+([\d.]+),\s+([\d.]+),\s+"([^"]+)",\s+"([^"]+)",\s+"([^"]+)",\s+"([^"]+)",\s+"([^"]+)",\s+"([^"]+)"\)'

matches = re.findall(pattern, content, re.MULTILINE)

servants = []
for m in matches:
    name = m[0].lower()
    true_id = m[1]
    cls = m[2]
    color1 = m[3]
    color2 = m[4]
    hp = float(m[5])
    atk = float(m[6])
    armor = float(m[7])
    speed = float(m[8])
    str_rank = m[9]
    end_rank = m[10]
    agi_rank = m[11]
    mana_rank = m[12]
    luck_rank = m[13]
    np_rank = m[14]
    servants.append({
        'id': name,
        'true_id': true_id,
        'class': cls,
        'color1': color1,
        'color2': color2,
        'hp': hp,
        'atk': atk,
        'armor': armor,
        'speed': speed,
        'str_rank': str_rank,
        'end_rank': end_rank,
        'agi_rank': agi_rank,
        'mana_rank': mana_rank,
        'luck_rank': luck_rank,
        'np_rank': np_rank
    })

with open(os.path.join(ROOT, 'servants_data.json'), 'w') as f:
    json.dump(servants, f, indent=2)

print(f'Total: {len(servants)}')