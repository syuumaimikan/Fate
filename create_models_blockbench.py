#!/usr/bin/env python3
"""
Create high-quality servant models in Blockbench based on specs
Uses the existing servant_model_specs.json for reference
"""
import json
from pathlib import Path

# Load the specs
with open("assets/specs/servant_model_specs.json") as f:
    specs = json.load(f)

servants = specs["servants"]

# Create a comprehensive Blockbench model template
def create_servant_model(servant):
    """Generate a Blockbench model JSON for a servant"""
    sid = servant["id"]
    height = servant["height_cm"]
    scale = servant["model_scale"]
    body_type = servant["body_type"]
    palette = servant["color_palette"]
    features = servant["unique_features"]
    has_cape = servant.get("has_cape", False)
    has_skirt = servant.get("has_skirt", False)
    hair_style = servant.get("hair_style", "short")
    eye_type = servant.get("eye_type", "normal")
    
    # Base proportions (in 1/16 block units)
    # Standard human: ~28 units tall (1.75 blocks)
    base_height = 28
    model_height = int(base_height * scale)
    
    # Body type adjustments
    if "muscular" in body_type:
        torso_width = 9
        arm_width = 4
        leg_width = 4
    elif "lean" in body_type or "slender" in body_type:
        torso_width = 7
        arm_width = 3
        leg_width = 3
    elif "massive" in body_type:
        torso_width = 12
        arm_width = 5
        leg_width = 5
    elif "petite" in body_type:
        torso_width = 6
        arm_width = 2
        leg_width = 2
        model_height = int(model_height * 0.85)
    elif "tall" in body_type:
        torso_width = 7
        arm_width = 3
        leg_width = 3
        model_height = int(model_height * 1.15)
    elif "regal" in body_type:
        torso_width = 8
        arm_width = 3
        leg_width = 3
    elif "androgynous" in body_type:
        torso_width = 7
        arm_width = 3
        leg_width = 3
    elif "emaciated" in body_type:
        torso_width = 5
        arm_width = 2
        leg_width = 2
    elif "variable" in body_type:
        torso_width = 7
        arm_width = 3
        leg_width = 3
    else:
        torso_width = 8
        arm_width = 3
        leg_width = 3
    
    # Build the model structure
    model = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.grailwar.{sid}",
                "texture_width": 512,
                "texture_height": 512,
                "visible_bounds_width": 4,
                "visible_bounds_height": 4,
                "visible_bounds_offset": [0, 1.5, 0]
            },
            "bones": []
        }]
    }
    
    bones = model["minecraft:geometry"][0]["bones"]
    
    # Root
    bones.append({"name": "root", "pivot": [0, 0, 0]})
    
    # Hips
    hip_y = int(model_height * 0.4)
    bones.append({
        "name": "hips",
        "pivot": [0, hip_y, 0],
        "parent": "root",
        "cubes": [{
            "origin": [-torso_width//2, hip_y-1, -2],
            "size": [torso_width, 2, 4],
            "uv": [0, 38],
            "inflate": 0.1
        }]
    })
    
    # Torso
    torso_y = hip_y + 1
    bones.append({
        "name": "torso",
        "pivot": [0, torso_y + 1, 0],
        "parent": "hips",
        "cubes": [{
            "origin": [-torso_width//2, torso_y, -2.5],
            "size": [torso_width, 6, 5],
            "uv": [0, 0]
        }]
    })
    
    # Head
    head_y = torso_y + 7
    bones.append({
        "name": "head",
        "pivot": [0, head_y, 0],
        "parent": "torso",
        "cubes": [{
            "origin": [-3.5, head_y, -3.5],
            "size": [7, 7, 7],
            "uv": [20, 0]
        }]
    })
    
    # Arms
    arm_y = torso_y + 5
    bones.append({
        "name": "arm_r",
        "pivot": [-torso_width//2 - 0.5, arm_y, 0],
        "parent": "torso",
        "cubes": [{
            "origin": [-torso_width//2 - 2, arm_y, -1.5],
            "size": [3, 6, 3],
            "uv": [38, 20]
        }]
    })
    bones.append({
        "name": "arm_l",
        "pivot": [torso_width//2 + 0.5, arm_y, 0],
        "parent": "torso",
        "cubes": [{
            "origin": [torso_width//2 - 1, arm_y, -1.5],
            "size": [3, 6, 3],
            "uv": [48, 44]
        }]
    })
    
    # Legs
    leg_y = hip_y - 1
    bones.append({
        "name": "leg_r",
        "pivot": [-2, hip_y, 0],
        "parent": "hips",
        "cubes": [{
            "origin": [-3.5, hip_y - 6, -1.5],
            "size": [3, 6, 3],
            "uv": [50, 20]
        }]
    })
    bones.append({
        "name": "leg_l",
        "pivot": [2, hip_y, 0],
        "parent": "hips",
        "cubes": [{
            "origin": [0.5, hip_y - 6, -1.5],
            "size": [3, 6, 3],
            "uv": [86, 20]
        }]
    })
    
    # Add cape if needed
    if has_cape:
        bones.append({
            "name": "cape",
            "pivot": [0, torso_y + 5, 2.6],
            "parent": "torso",
            "cubes": [{
                "origin": [-4, 4, 2.6],
                "size": [8, 18, 1],
                "uv": [40, 24],
                "inflate": -0.2
            }]
        })
    
    # Add skirt if needed
    if has_skirt:
        bones.append({
            "name": "skirt_f",
            "pivot": [0, hip_y, -2],
            "parent": "hips",
            "cubes": [{
                "origin": [-3, hip_y - 6, -2.6],
                "size": [6, 6, 1],
                "uv": [48, 53],
                "inflate": -0.1
            }]
        })
        bones.append({
            "name": "skirt_b",
            "pivot": [0, hip_y, 2],
            "parent": "hips",
            "cubes": [{
                "origin": [-3.5, hip_y - 6, 1.6],
                "size": [7, 6, 1],
                "uv": [32, 53],
                "inflate": -0.1
            }]
        })
    
    return model

# Generate models for all servants
output_dir = Path("src/main/resources/assets/grailwar/geo/entity")
output_dir.mkdir(parents=True, exist_ok=True)

for servant in servants:
    model = create_servant_model(servant)
    output_path = output_dir / f"{servant['id']}.geo.json"
    with open(output_path, 'w') as f:
        json.dump(model, f, indent=2)
    print(f"Created: {servant['id']}.geo.json")

print(f"\nTotal models created: {len(servants)}")
