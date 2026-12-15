"""Original pixel art and item models for the mod's foods and mystic weapons.

Every sprite is drawn here from scratch: shapes and palettes follow how the things are described in the stories
(a ritual dagger with a jewel in its pommel, a pair of black and white falchions, a bamboo practice sword with a tiger
strap and so on), never traced from any existing image.
"""

import json
import os

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "grailwar")
TEX = os.path.join(ROOT, "textures", "item")
MODELS = os.path.join(ROOT, "models", "item")


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + ((int(h[6:8], 16),) if len(h) == 8 else (255,))


def pix(rows, pal):
    h, w = len(rows), len(rows[0])
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    for y, r in enumerate(rows):
        assert len(r) == w, (y, r, len(r), w)
        for x, ch in enumerate(r):
            if ch != ".":
                px[x, y] = hexc(pal[ch])
    return img


# ------------------------------------------------------------------------------------------------- foods (16x16)
FOODS = {
    # a deep white bowl brimming with chilli-red mapo, tofu cubes and spring onion, steam rising
    "mapo_tofu": ([
        "....s...s.......",
        ".....s...s..s...",
        "....s...s..s....",
        "................",
        "..oooooooooooo..",
        ".oRrRrRrRRrRrRo.",
        "oRrWwRrRgRrWwRro",
        "oRrwWRrRRrRwwrRo",
        "oRgRrRWwRrRrRgRo",
        "obRrRrwwRrRgRrbo",
        ".obbbbbbbbbbbbo.",
        ".oBbbbbbbbbbbBo.",
        "..oBbbbbbbbbBo..",
        "...ooBBBBBBoo...",
        ".....oooooo.....",
        "................",
    ], {"s": "#e8e8e8c0", "o": "#5a2a20", "R": "#c4231a", "r": "#e2552a", "W": "#fff7e8", "w": "#e9dcc0",
        "g": "#5fbf3a", "b": "#f4f1ea", "B": "#cfc8bc"}),
    # a lacquered two-tier lunch box seen from above: rice with a pickled plum, rolled omelette, fried chicken, greens
    "emiya_bento": ([
        "................",
        ".kkkkkkkkkkkkkk.",
        ".kRRRRRRRRRRRRk.",
        ".kRwwwwwkYYyYRk.",
        ".kRwwwwwkYyYYRk.",
        ".kRwwpwwkyYYYRk.",
        ".kRwwwwwkkkkkRk.",
        ".kRwwwwwkCcCgRk.",
        ".kRwwwwwkcCCgRk.",
        ".kRwwwwwkCcGgRk.",
        ".kRwwwwwkcCgGRk.",
        ".kRRRRRRRRRRRRk.",
        ".kkkkkkkkkkkkkk.",
        "..hhhhhhhhhhhh..",
        "..HhhhhhhhhhhH..",
        "................",
    ], {"k": "#1c1210", "R": "#9b1f24", "w": "#f7f4ec", "p": "#c8243a", "Y": "#f6d248", "y": "#e3ae2a",
        "C": "#b7682a", "c": "#8a4a1c", "g": "#3c9a3a", "G": "#5cc24c", "h": "#d7c6a3", "H": "#a8946c"}),
    # rice on one side, thick golden curry on the other, carrots in it and a spoon resting on the rim
    "ciel_curry": ([
        "................",
        "............ss..",
        "...........sS...",
        "....oooooosS....",
        "..oowwwwwsSCoo..",
        ".owwwwwwsSCCcCo.",
        "owwwwwwwwCCaCCCo",
        "owwwwwwwCCcCCaCo",
        "owwwwwwCCCCCcCCo",
        "owwwwwwCaCCCCCco",
        ".owwwwwCCcCCaCo.",
        "..oowwwwCCCCoo..",
        "....oooooooo....",
        ".....pppppp.....",
        "................",
        "................",
    ], {"o": "#d9d4cc", "w": "#fbf8f1", "C": "#c98b2a", "c": "#9a5d18", "a": "#ee7b26", "s": "#b8bcc4",
        "S": "#e8ecf2", "p": "#a8a29a"}),
    # a little stoppered flask of something that should not glow that colour
    "kohaku_medicine": ([
        "................",
        "......cccc......",
        "......cCCc......",
        ".......gg.......",
        ".......gg.......",
        "......gGGg......",
        ".....gPPpPg.....",
        "....gPPpPPpg....",
        "...gPpPLLLPPg...",
        "...gPPPLaLPpg...",
        "...gPpPLLLPPg...",
        "...gPPpPPpPPg...",
        "....gPPPPPPg....",
        ".....gggggg.....",
        "................",
        "................",
    ], {"c": "#7a4b23", "C": "#a8703a", "g": "#cfe8e4", "G": "#eaf6f3", "P": "#d44aa8", "p": "#7cf0a0",
        "L": "#f3e1b0", "a": "#d08a1a"}),
    # a golden cup of the wine the kings once poured for one another
    "kings_wine": ([
        "................",
        "...GGGGGGGGGG...",
        "...GrrrrrrrrG...",
        "...GRrrrrrrRG...",
        "....GRRRRRRG....",
        "....GgGgGgGG....",
        ".....GgggggG....",
        "......GggG......",
        ".......GG.......",
        ".......Gg.......",
        ".......Gg.......",
        ".......GG.......",
        ".....GGggGG.....",
        "....GgggggggG...",
        "....GGGGGGGGG...",
        "................",
    ], {"G": "#f2c84b", "g": "#b8861a", "R": "#5c0a1c", "r": "#a3182e"}),
    # a tall burger from a drive-through: sesame bun, lettuce, a slice of cheese melting over the patty
    "hamburger": ([
        "................",
        ".....oooooo.....",
        "...ooBBsBBBoo...",
        "..oBBsBBBBsBBo..",
        ".oBBBBBBsBBBBBo.",
        ".oBsBBBBBBBsBBo.",
        ".obbbbbbbbbbbbo.",
        "gGgGGgGgGGgGgGgg",
        "oYYYYYYYYYYYYYYo",
        ".oYpYpppYppYppo.",
        ".opPpppPpppPppo.",
        ".oppppppppppppo.",
        ".oBBBBBBBBBBBBo.",
        "..obbbbbbbbbbo..",
        "...oooooooooo...",
        "................",
    ], {"o": "#5a3218", "B": "#e0a04a", "b": "#b8762e", "s": "#fff4d6", "g": "#3f9a32", "G": "#6cc84a",
        "Y": "#f6c632", "p": "#6a3a1e", "P": "#8a5230"}),
    # a thick round cake of batter off the griddle, browned on top with the shop's stamp, filled with sweet beans
    "obanyaki": ([
        "................",
        "................",
        "................",
        ".....oooooo.....",
        "...ooTTTTTToo...",
        "..oTTtTTTTtTTo..",
        ".oTTTTTkTTTTTTo.",
        ".oTtTkkkkkTTtTo.",
        ".oTTTTkTkTTTTTo.",
        ".oTTTkTTTkTTTTo.",
        ".oSooTTTTTTooSo.",
        ".oSSSooooooSSSo.",
        ".oSSSSSSSSSSSSo.",
        "..ooSSSSSSSSoo..",
        "....oooooooo....",
        "................",
    ], {"o": "#5a3214", "T": "#c9772e", "t": "#a85a20", "k": "#7a3a12", "S": "#f0c27a"}),
    # a small paper tub of strawberry ice cream with a wooden spoon stuck in, and a strawberry on top
    "strawberry_ice_cream": ([
        "................",
        "............ww..",
        "...........ww...",
        "......lgl.ww....",
        "......rsrww.....",
        "....pprrrwpp....",
        "..ppPpprpwpPpp..",
        ".pPppPpppwppPpp.",
        ".ppPpppPpppPppp.",
        "kkkkkkkkkkkkkkkk",
        ".cCCCCCCCCCCCCc.",
        ".cbbbbbbbbbbbbc.",
        "..cCCCCCCCCCCc..",
        "..cCCCCCCCCCCc..",
        "...cccccccccc...",
        "................",
    ], {"w": "#d8b070", "l": "#3f9a32", "g": "#6cc84a", "r": "#d82a3a", "s": "#ff8090", "p": "#f6b0c8",
        "P": "#e07898", "k": "#fffaf0", "C": "#fdf3e4", "c": "#b8a890", "b": "#c8283c"}),
    "black_tea": ([
        "................",
        "......s..s......",
        ".......s..s.....",
        "......s..s......",
        "................",
        "..WWWWWWWWWWW...",
        "..WtTTTTTTTtWhh.",
        "..WttTTTTTttW..h",
        "..gWttttttWWg..h",
        "...WWWWWWWWW.hh.",
        "...gWWWWWWWg....",
        "....WWWWWWW.....",
        ".SSSSSSSSSSSSS..",
        "SsSgggggggggSsS.",
        ".SSSSSSSSSSSSS..",
        "................",
    ], {"s": "#e8e4dc", "W": "#fbf8f2", "t": "#8a3a12", "T": "#b4561e", "h": "#ece6da", "g": "#d4af37", "S": "#eeeae2"}),
    # a maid's earnest stew on a good white plate: a glossy mauve heap, green bubbles, and a fume that should not be green
    "hisui_cooking": ([
        "................",
        ".....g....g.....",
        "....g....g..g...",
        ".....g....g.....",
        "....g..g...g....",
        "................",
        "......mmmm......",
        "....mmMMmMMm....",
        "...mMMbMMMMmm...",
        "..mMMMMMMbMMMm..",
        "..mmMbMMMMMMmm..",
        ".PPmmmmmmmmmmPP.",
        "PwwPPPPPPPPPPwwP",
        ".PwwwwwwwwwwwwP.",
        "..PPPPPPPPPPPP..",
        "................",
    ], {"g": "#9ad04a", "m": "#5a3a5e", "M": "#7a5a86", "b": "#a8e05a", "P": "#d8d4cc", "w": "#f6f4ee"}),
}

# the Mystic Eye Killer: plain dark frames with faintly blue lenses, the arms folded out
GLASSES = ([
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    ".kkkkkk..kkkkkk.",
    "kklLllkkkklLllkk",
    ".kllllk..kllllk.",
    ".kllllk..kllllk.",
    ".kkkkkk..kkkkkk.",
    "................",
    "................",
    "................",
    "................",
    "................",
], {"k": "#1c1a20", "l": "#9cc4e0b0", "L": "#eaf6ffd0"})


# --------------------------------------------------------------------------------------- weapons (32x32 drawn)
def azoth_sword():
    """The ritual dagger: short double-edged blade, gilt cross-guard, a red jewel set in the pommel."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)
    # blade from guard (12,20) to point (27,5)
    d.polygon([(11, 19), (14, 15), (24, 5), (28, 3), (26, 8), (16, 18), (13, 21)], fill="#3a3f4c")
    d.polygon([(13, 18), (15, 15), (24, 6), (27, 4), (25, 8), (16, 17), (14, 19)], fill="#c9cfda")
    d.line([(14, 18), (26, 5)], fill="#f5f8ff")
    d.line([(15, 18), (25, 7)], fill="#8e96a6")
    # cross-guard
    d.line([(7, 16), (16, 25)], fill="#5e3c0c", width=3)
    d.line([(8, 16), (16, 24)], fill="#e7b43c", width=1)
    d.point([(7, 15), (17, 25)], fill="#ffe08a")
    # grip
    d.line([(6, 25), (11, 20)], fill="#2a1410", width=3)
    d.line([(7, 24), (10, 21)], fill="#6a2a20", width=1)
    # pommel with the jewel
    d.ellipse([(2, 25), (7, 30)], fill="#5e3c0c")
    d.ellipse([(3, 26), (6, 29)], fill="#e7b43c")
    d.ellipse([(3, 26), (5, 28)], fill="#c0102c")
    d.point([(4, 26)], fill="#ff8090")
    return img


def black_key():
    """A long, thin blade of the Church, a simple black cross-hilt, nothing else."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)
    d.line([(9, 22), (30, 1)], fill="#2e3440", width=3)
    d.line([(10, 21), (30, 1)], fill="#d7dce6", width=1)
    d.line([(11, 21), (29, 3)], fill="#9aa3b4", width=1)
    # cross-hilt
    d.line([(5, 18), (13, 26)], fill="#0e0e12", width=3)
    d.line([(6, 18), (13, 25)], fill="#4a4a58", width=1)
    # grip and a small ring pommel
    d.line([(3, 28), (9, 22)], fill="#16161c", width=3)
    d.line([(4, 27), (8, 23)], fill="#3c3c48", width=1)
    d.ellipse([(1, 27), (4, 30)], outline="#7a7f8c")
    return img


def kanshou_bakuya():
    """The married falchions, crossed: the black one patterned in red hexagons, the white one in pale blue."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)

    def falchion(bx, by, sign, outline, body_fill, shine, pattern, hilt):
        # a broad, curved single-edged blade: spine nearly straight, the edge swelling out toward the point
        pts = [(0, 0), (3, -4), (8, -10), (13, -16), (16, -20), (19, -22), (18, -18), (15, -13), (11, -7),
               (7, -2), (3, 2)]
        poly = [(bx + sign * x, by + y) for x, y in pts]
        d.polygon(poly, fill=body_fill, outline=outline)
        d.line([(bx + sign * x, by + y) for x, y in [(2, -1), (6, -6), (11, -12), (16, -18)]], fill=shine)
        for x, y in [(6, -3), (9, -7), (12, -11), (15, -15)]:
            d.point([(bx + sign * x, by + y), (bx + sign * (x + 1), by + y), (bx + sign * x, by + y + 1)], fill=pattern)
        hx, hy = bx - sign * 4, by + 4
        d.line([(bx, by), (hx, hy)], fill=hilt, width=2)
        d.ellipse([(hx - 2, hy - 1), (hx + 1, hy + 2)], outline=hilt)

    falchion(6, 26, 1, *KANSHOU)
    falchion(26, 26, -1, *BAKUYA)
    return img


KANSHOU = ("#4c3a52", "#1a161e", "#6a5a74", "#d0302c", "#7a2a1c")
BAKUYA = ("#7c8a9a", "#e6ebf0", "#ffffff", "#4a7cc0", "#8a7a6c")


def single_falchion(colours):
    """One of the pair on its own, as it is drawn spinning through the air."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)
    outline, body_fill, shine, pattern, hilt = colours
    pts = [(0, 0), (3, -4), (8, -10), (13, -16), (16, -20), (19, -22), (18, -18), (15, -13), (11, -7), (7, -2), (3, 2)]
    bx, by = 8, 25
    d.polygon([(bx + x, by + y) for x, y in pts], fill=body_fill, outline=outline)
    d.line([(bx + x, by + y) for x, y in [(2, -1), (6, -6), (11, -12), (16, -18)]], fill=shine)
    for x, y in [(6, -3), (9, -7), (12, -11), (15, -15)]:
        d.point([(bx + x, by + y), (bx + x + 1, by + y), (bx + x, by + y + 1)], fill=pattern)
    d.line([(bx, by), (bx - 4, by + 4)], fill=hilt, width=2)
    d.ellipse([(bx - 6, by + 3), (bx - 3, by + 6)], outline=hilt)
    return img


def nanaya_knife():
    """A plain folding knife: short blade, dark wooden handle with a small brass rivet."""
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    d.polygon([(7, 8), (13, 2), (14, 2), (14, 3), (8, 9)], fill="#cfd4dc")
    d.line([(8, 8), (13, 3)], fill="#ffffff")
    d.line([(8, 9), (14, 3)], fill="#7c828e")
    d.line([(2, 14), (7, 9)], fill="#2a1a12", width=2)
    d.line([(3, 13), (6, 10)], fill="#5a3a24")
    d.point([(5, 11)], fill="#d8b24a")
    d.point([(2, 14)], fill="#1a100c")
    return img


def tiger_shinai():
    """A bamboo practice sword with a striped tiger strap hanging from the hilt."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)
    d.line([(6, 25), (30, 1)], fill="#a88838", width=3)
    d.line([(6, 24), (29, 1)], fill="#f0dc90", width=1)
    for k in range(4):
        x = 11 + k * 5
        y = 20 - k * 5
        d.line([(x - 1, y - 1), (x + 1, y + 1)], fill="#7a5c20")
    d.point([(29, 2), (30, 1)], fill="#c0a050")
    # leather tsuba and grip
    d.ellipse([(5, 21), (10, 26)], fill="#3a2414")
    d.line([(1, 30), (6, 25)], fill="#f4f0e4", width=3)
    d.line([(2, 29), (5, 26)], fill="#d8d0bc")
    # tiger strap
    strap = [(3, 27), (2, 24), (1, 21), (2, 18)]
    d.line(strap, fill="#f0b020", width=2)
    for x, y in [(2, 24), (1, 20)]:
        d.point([(x, y), (x + 1, y)], fill="#1a1410")
    return img


def contender():
    """A single-shot break-action pistol: a long blued barrel, the frame with its exposed hammer, a walnut grip."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)
    # the long barrel, flat-sided, running up to the muzzle at the top right
    d.line([(11, 17), (29, 2)], fill="#0e1014", width=4)
    d.line([(12, 16), (28, 3)], fill="#3a4250", width=1)
    d.line([(13, 17), (29, 4)], fill="#22262e", width=1)
    d.point([(29, 2), (30, 3)], fill="#000000")
    # a small front sight near the muzzle
    d.point([(26, 3), (27, 2)], fill="#6a7280")
    # the frame and the exposed hammer
    d.polygon([(8, 17), (13, 13), (16, 16), (11, 21)], fill="#1a1d24", outline="#0a0b0e")
    d.line([(9, 15), (7, 13)], fill="#2a2e38", width=2)
    d.point([(6, 12)], fill="#4a5060")
    # trigger guard and trigger
    d.arc([(11, 19), (17, 25)], 200, 20, fill="#1a1d24")
    d.line([(13, 20), (13, 22)], fill="#3a4250")
    # the walnut grip, angled down and back, with a little checkering
    d.polygon([(8, 18), (11, 21), (6, 29), (2, 27)], fill="#6a3a1c", outline="#2a160a")
    for x, y in [(6, 22), (5, 24), (7, 24), (4, 26), (6, 26)]:
        d.point([(x, y)], fill="#4a2810")
    d.line([(3, 27), (6, 29)], fill="#1a1d24")
    return img


def contender_round():
    """A long rifle cartridge: brass case, a copper-jacketed point."""
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    d.line([(3, 13), (10, 6)], fill="#c8962a", width=3)
    d.line([(4, 12), (10, 6)], fill="#f2cf6a", width=1)
    d.line([(10, 6), (12, 4)], fill="#a8582a", width=2)
    d.point([(13, 3)], fill="#d07a40")
    d.line([(2, 13), (4, 15)], fill="#8a6418", width=1)
    return img


def calico():
    """A compact submachine gun with its long helical magazine lying along the top: black steel, the drum ribbed
    where the rounds spiral inside, a pistol grip under the rear and a short barrel poking out in front."""
    img = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(img)
    # receiver and short barrel, running up to the muzzle at the top right
    d.line([(9, 21), (27, 6)], fill="#16181c", width=4)
    d.line([(10, 21), (27, 7)], fill="#2c3038", width=1)
    d.line([(27, 6), (30, 3)], fill="#0c0d10", width=2)
    d.point([(30, 3), (31, 2)], fill="#000000")
    # the helical magazine: a fat cylinder laid on top of the receiver, its rear overhanging the grip
    d.line([(6, 16), (22, 3)], fill="#24272e", width=6)
    d.line([(7, 14), (21, 2)], fill="#3e434e", width=1)
    d.line([(8, 18), (23, 5)], fill="#111316", width=1)
    # ribs where the rounds wind round inside it
    for i in range(6):
        cx, cy = 8 + i * 2.6, 15.5 - i * 2.15
        d.line([(cx - 1, cy - 2), (cx + 1.5, cy + 1.5)], fill="#5a606c", width=1)
    # the end caps of the magazine
    d.line([(4, 14), (7, 18)], fill="#0a0b0d", width=2)
    d.line([(21, 1), (24, 5)], fill="#0a0b0d", width=2)
    # trigger guard and trigger
    d.arc([(10, 20), (16, 26)], 200, 20, fill="#16181c")
    d.line([(12, 21), (12, 23)], fill="#3a3e48")
    # the pistol grip, black polymer with a little texture
    d.polygon([(8, 20), (11, 23), (7, 30), (4, 28)], fill="#1c1e22", outline="#08090b")
    for x, y in [(7, 24), (6, 26), (8, 26), (6, 28)]:
        d.point([(x, y)], fill="#2e3238")
    # a short foregrip under the barrel
    d.line([(20, 13), (21, 18)], fill="#1c1e22", width=2)
    return img


def parabellum_rounds():
    """A handful of short pistol cartridges: brass cases, rounded lead-grey noses."""
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    for i, (x, y) in enumerate([(3, 6), (7, 4), (11, 6), (5, 10), (9, 9)]):
        d.rectangle([(x, y + 2), (x + 2, y + 5)], fill="#c8962a")
        d.line([(x, y + 2), (x, y + 5)], fill="#f2cf6a")
        d.rectangle([(x, y), (x + 2, y + 1)], fill="#8a8e96")
        d.point([(x + 1, y - 1)], fill="#b0b4bc")
        d.line([(x, y + 5), (x + 2, y + 5)], fill="#8a6418")
    return img


def jewel_sword():
    """The jewel sword: a long blade cut like a gem, its facets breaking light into colours; a plain gilt guard with
    a red stone, a dark grip and a jewelled pommel."""
    import math
    img = Image.new("RGBA", (32, 32))
    px = img.load()
    base, tip = (11.5, 20.5), (29.5, 2.5)
    ax, ay = tip[0] - base[0], tip[1] - base[1]
    length = math.hypot(ax, ay)
    ux, uy = ax / length, ay / length
    facets = ["#f4fbff", "#cfe8ff", "#e2d4ff", "#ffd8ee", "#fff1c8", "#d4f6e4"]
    for y in range(32):
        for x in range(32):
            rx, ry = x + 0.5 - base[0], y + 0.5 - base[1]
            t = (rx * ux + ry * uy) / length
            u = -rx * uy + ry * ux
            if not 0 <= t <= 1:
                continue
            # wide near the guard, cut in steps like a stone, coming to a sharp point
            half = 2.3 * (1 - t) ** 0.55 + 0.35 + (0.45 if int(t * 7) % 2 == 0 else 0)
            if abs(u) > half:
                continue
            if abs(u) > half - 0.9:
                colour = "#4c3a8c" if u > 0 else "#6a5ab0"
            elif abs(u) < 0.45:
                colour = "#ffffff"
            else:
                colour = facets[(int(t * 9) + (1 if u > 0 else 4)) % len(facets)]
            px[x, y] = hexc(colour)
    d = ImageDraw.Draw(img)
    # glints along the facets
    for gx, gy in ((18, 13), (23, 8), (27, 4)):
        d.point([(gx, gy)], fill="#ffffff")
    # gilt cross-guard with a red stone at its heart
    d.line([(7, 17), (15, 25)], fill="#5e3c0c", width=3)
    d.line([(8, 17), (15, 24)], fill="#e7b43c", width=1)
    d.point([(7, 16), (16, 25)], fill="#ffe08a")
    d.ellipse([(10, 19), (13, 22)], fill="#7a0a1c")
    d.point([(11, 20)], fill="#ff5a70")
    # grip
    d.line([(5, 26), (10, 21)], fill="#241018", width=3)
    d.line([(6, 25), (9, 22)], fill="#5a2034", width=1)
    # pommel jewel
    d.ellipse([(1, 26), (6, 31)], fill="#5e3c0c")
    d.ellipse([(2, 27), (5, 30)], fill="#e7b43c")
    d.ellipse([(2, 27), (4, 29)], fill="#c0102c")
    d.point([(3, 27)], fill="#ff8090")
    return img


DISPLAY = {
    "kanshou": lambda: single_falchion(KANSHOU),
    "bakuya": lambda: single_falchion(BAKUYA),
}

WEAPONS = {
    "azoth_sword": azoth_sword,
    "black_key": black_key,
    "kanshou_bakuya": kanshou_bakuya,
    "nanaya_knife": nanaya_knife,
    "tiger_shinai": tiger_shinai,
    "contender": contender,
    "calico_m950": calico,
    "jewel_sword": jewel_sword,
}


def model(name, parent):
    with open(os.path.join(MODELS, f"{name}.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"parent": parent, "textures": {"layer0": f"grailwar:item/{name}"}}, f, indent=2)
        f.write("\n")


def main():
    os.makedirs(TEX, exist_ok=True)
    for name, (rows, pal) in FOODS.items():
        pix(rows, pal).save(os.path.join(TEX, f"{name}.png"))
        model(name, "minecraft:item/generated")
    for name, draw in WEAPONS.items():
        draw().save(os.path.join(TEX, f"{name}.png"))
        model(name, "minecraft:item/handheld")
    contender_round().save(os.path.join(TEX, "contender_round.png"))
    model("contender_round", "minecraft:item/generated")
    parabellum_rounds().save(os.path.join(TEX, "parabellum_rounds.png"))
    model("parabellum_rounds", "minecraft:item/generated")
    for name, draw in DISPLAY.items():
        draw().save(os.path.join(TEX, f"{name}.png"))
        model(name, "minecraft:item/handheld")
    pix(*GLASSES).save(os.path.join(TEX, "mystic_eye_killer.png"))
    # worn on the head, the glasses sit across the eyes rather than standing on top like a hat
    with open(os.path.join(MODELS, "mystic_eye_killer.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "grailwar:item/mystic_eye_killer"},
                   "display": {"head": {"rotation": [0, 180, 0], "translation": [0, -0.3, -8], "scale": [1, 1, 1]}}}, f, indent=2)
        f.write("\n")
    print(f"{len(FOODS)} foods and {len(WEAPONS)} weapons drawn")


if __name__ == "__main__":
    main()
