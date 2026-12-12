"""Create Shirou's school-clothes skin from the project's standard humanoid skin."""
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/grailwar/textures/skin"
skin = Image.open(root / "soujuurou.png").convert("RGBA")
for y in range(16):
    for x in range(64):
        r, g, b, a = skin.getpixel((x, y))
        if a and max(r, g, b) < 95 and (y < 12 or x >= 32):
            light = (r + g + b) // 3
            skin.putpixel((x, y), (min(255, 102 + light), 43 + light // 2, 25 + light // 3, a))
# Light body with dark blue sleeves, matching the familiar school outfit.
for y in range(16, 32):
    for x in range(16, 40):
        r, g, b, a = skin.getpixel((x, y))
        if a and max(r, g, b) < 95:
            shade = (r + g + b) // 3
            skin.putpixel((x, y), (189 + shade // 3, 196 + shade // 3, 204 + shade // 3, a))
skin.save(root / "shirou.png")
