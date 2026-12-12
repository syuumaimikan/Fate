"""Item / block / GUI / remaining VFX textures for Grail War (all original procedural & pixel art).

Run: python tools/gen_assets.py
"""
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "grailwar")
TEX = os.path.join(ROOT, "textures")


def save(path, img):
    full = os.path.join(TEX, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + ((int(h[6:8], 16),) if len(h) == 8 else (255,))


# ============================================================================ pixel-art items
def pix(rows, pal):
    h, w = len(rows), len(rows[0])
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    for y, r in enumerate(rows):
        assert len(r) == w, (r, len(r), w)
        for x, ch in enumerate(r):
            if ch != ".":
                px[x, y] = hexc(pal[ch])
    return img


GOLD = {"o": "#4a2c08", "d": "#9a6a14", "g": "#e0a82a", "G": "#ffd55a", "W": "#fff6c8"}

ITEMS = {
    "mercury_chalk": ([
        "................",
        "...........oo...",
        "..........oWWo..",
        ".........oWWso..",
        "........oWWso...",
        ".......oWWso....",
        "......oWWso.....",
        ".....oWWso......",
        "....oWWso.......",
        "...oWWso........",
        "..oSSso.........",
        "..oSso....m.....",
        "...oo....mMm....",
        "..........m.....",
        "....m...........",
        "...mMm..........",
    ], {"o": "#3a3c44", "W": "#f4f4f8", "s": "#b8bcc8", "S": "#8a8e9c", "m": "#9aa4b8", "M": "#ffffff"}),
    "spirit_origin": ([
        "................",
        ".......oo.......",
        "......oBBo......",
        ".....oBccBo.....",
        "....oBcWWcBo....",
        "....oBcWWcBo....",
        "...oBccWWccBo...",
        "...oBcWWWWcBo...",
        "...oBcWWWWcBo...",
        "...oBccWWccBo...",
        "....oBccccBo....",
        "....oBBccBBo....",
        ".....oBBBBo.....",
        "......oooo......",
        "..s..........s..",
        "................",
    ], {"o": "#1c2050", "B": "#4a5ad8", "c": "#8ab0ff", "W": "#f0f6ff", "s": "#c8d8ff"}),
    "counterfeit_grail_shard": ([   # a jagged shard, gilt flaking off red beneath
        "................",
        ".........o......",
        "........oGo.....",
        ".......oGgGo....",
        "......oGgRgo....",
        "......oGRRgGo...",
        ".....oGgRrRGo...",
        ".....oGRrrRgo...",
        "....oGgRrRgGo...",
        "....oGRRRgGo....",
        "...oGgRgGgo.....",
        "...oGGgGGo......",
        "....oGgGo.......",
        ".....ooo........",
        "................",
        "................",
    ], {"o": "#2a0a08", "G": "#e0a030", "g": "#a06a18", "R": "#e02838", "r": "#801018"}),
    "grail_fragment": ([
        "................",
        "................",
        "..........o.....",
        ".........oWo....",
        "........oGGo....",
        ".......oGGgo....",
        "......oGGgdo....",
        ".....oGGgddo....",
        "....oGGggdo.....",
        "...oWGgddo......",
        "...oGgddo.......",
        "....oddo........",
        ".....oo.........",
        "................",
        "................",
        "................",
    ], GOLD),
    "holy_grail": ([
        "................",
        "..oooooooooooo..",
        "..oWllllllllWo..",
        "..oGgGGGGGGgdo..",
        "..ogGGGGGGGgdo..",
        "...ogGGGGGgdo...",
        "...ogGGRGGgdo...",
        "....ogGGGgdo....",
        ".....oggddo.....",
        "......oGdo......",
        "......oGdo......",
        "......ogdo......",
        ".....oGGgdo.....",
        "...ooGGGggdoo...",
        "..oGGGGggggddo..",
        "...oooooooooo...",
    ], dict(GOLD, l="#ff6a7a", R="#e8203a")),
    "master_grimoire": ([
        "................",
        "..oooooooooooo..",
        ".ogLLLLLLLLLLLo.",
        ".oLlLLLLLLLLLLo.",
        ".oLrLLLRLLLrLLo.",
        ".oLrLLLRLLLrLLo.",
        ".oLLrLLRLLrLLLo.",
        ".oLLrLRRRLrLLLo.",
        ".oLLLrLRLrLLLLo.",
        ".oLLLLrRrLLLLLo.",
        ".oLLLLLRLLLLLLo.",
        ".oLLLLLLLLLLLgo.",
        ".oppppppppppppo.",
        ".oPPPPPPPPPPPPo.",
        "..oooooooooooo..",
        "................",
    ], {"o": "#1a0e0a", "L": "#4a2418", "l": "#6a3a24", "g": "#e0b040", "r": "#c02028", "R": "#ff4a4a",
        "p": "#f0e6d0", "P": "#c8bca0"}),
    "seal_ink": ([
        "................",
        "......oooo......",
        "......okko......",
        "......okko......",
        ".......oo.......",
        "......oGGo......",
        ".....oWrrro.....",
        "....oWrRRrro....",
        "....orRRRRro....",
        "....orRRRRro....",
        "....orRlRRro....",
        "....orRRRRro....",
        ".....orrrro.....",
        "......oooo......",
        "................",
        "................",
    ], {"o": "#2a1012", "k": "#8a5a30", "G": "#c8c8d0", "W": "#ffd0d8", "r": "#a0101e", "R": "#e8283a", "l": "#ff8a9a"}),
    # ---- catalysts (relics from the legends)
    "catalyst_arthur": ([   # a fragment of a golden scabbard with blue enamel
        "................",
        "............oo..",
        "...........oGGo.",
        "..........oGbbo.",
        ".........oGbBbo.",
        "........oGbBbgo.",
        ".......oGbBbgo..",
        "......oGbWbgo...",
        ".....oGbBbgo....",
        "....oGbBbgo.....",
        "...oGbBbgo......",
        "..oWGbbgo.......",
        "..oGGggo........",
        "...oddo.........",
        "....oo..........",
        "................",
    ], dict(GOLD, b="#1e3a9a", B="#4a7aff")),
    "catalyst_cu_chulainn": ([   # barbed tip of sea-beast bone, stained crimson
        "................",
        "............o...",
        "...........oWo..",
        "..........oWbo..",
        ".........oWbbo..",
        "....o...oWbbo...",
        "...oro.oWbbo....",
        "....orobbbo.....",
        ".....orbbo......",
        "....oRrbo.ro....",
        "...oRRro.oro....",
        "..oRRro...o.....",
        ".oRRro..........",
        ".oRro...........",
        "..oo............",
        "................",
    ], {"o": "#2a0c0c", "W": "#f4ecdc", "b": "#d8ccb0", "r": "#c01828", "R": "#e8303a"}),
    "catalyst_gilgamesh": ([   # the shed skin of the serpent that stole the herb of youth
        "................",
        ".....oooooo.....",
        "....oSsSsSso....",
        "...oSs....sSo...",
        "...os..oo..so...",
        "...oS.oSSo.So...",
        "...os.oS.o.so...",
        "...oS..o.oSso...",
        "...osS..oSso....",
        "....oSsSsso.....",
        ".....oooo.......",
        "........oGo.....",
        ".......oGgo.....",
        "......oGeGo.....",
        ".......ooo......",
        "................",
    ], dict(GOLD, S="#c8d0a0", s="#8a9a6a", e="#2ad890")),
    "catalyst_medusa": ([   # shard of a mirror-polished bronze shield
        "................",
        "......oooo......",
        ".....oWMMdo.....",
        "....oWMMMddo....",
        "...oWMMpMMddo...",
        "...oMMpPpMddo...",
        "...oMMMpMMMdo...",
        "...oMMMMMMddo...",
        "....oMMMMMdo....",
        "....oMMMMddo....",
        ".....oMMddo.....",
        ".....oMddo......",
        "......odo.......",
        "......oo........",
        "................",
        "................",
    ], {"o": "#2a1a10", "W": "#fff4d8", "M": "#d8a860", "d": "#8a6030", "p": "#8a40ff", "P": "#f0d0ff"}),
    "catalyst_medea": ([   # a tuft of the golden fleece bound with violet thread
        "................",
        "................",
        ".....oo..oo.....",
        "....oGGooGGo....",
        "...oGWgGGgWGo...",
        "...oGgGgGgGgo...",
        "..oGgGgvvGgGgo..",
        "..ogGgvVVvgGgo..",
        "..oGgGgvvGgGgo..",
        "...oGgGgGgGgo...",
        "...ogGgGgGgdo...",
        "....oddggddo....",
        ".....oooooo.....",
        "................",
        "................",
        "................",
    ], dict(GOLD, v="#5a2aa0", V="#b080ff")),
    "catalyst_kojiro": ([   # a swallow's feather caught on a temple-gate cord
        "................",
        "...........oo...",
        "..........oNNo..",
        ".........oNnNo..",
        "........oNnNo...",
        ".......oNnNo....",
        "......oNnNo.....",
        ".....oNnWo......",
        "....oNnWo.......",
        "...oNWWo........",
        "...oWWo.........",
        "..oRo...........",
        ".oRo............",
        ".oo.............",
        "................",
        "................",
    ], {"o": "#0a0c18", "N": "#2a3460", "n": "#4a5a9a", "W": "#f0f0f8", "R": "#c02030"}),
    "catalyst_heracles": ([   # a great claw of the lion of Nemea
        "................",
        "................",
        "..........oo....",
        ".........oWWo...",
        "........oWWbo...",
        ".......oWWbo....",
        "......oWWbbo....",
        ".....oWWbbo.....",
        "....oWbbbo......",
        "...oFbbbo.......",
        "..oFFFbo........",
        "..oFfFFo........",
        "..oFFfFo........",
        "...oFFo.........",
        "....oo..........",
        "................",
    ], {"o": "#1a0e06", "W": "#f4ecd8", "b": "#c8b890", "F": "#b07a30", "f": "#7a4a18"}),
    "catalyst_enkidu": ([   # a clay tablet, still damp, a gold vein running through it
        "................",
        "...oooooooooo...",
        "..oCCCCCCCCCCo..",
        "..oCcCcCCcCCCo..",
        "..oCCCCCGCCCco..",
        "..oCcCCGGCcCCo..",
        "..oCCCGCCCCCCo..",
        "..oCCGCCcCcCCo..",
        "..oCCCGCCCCCco..",
        "..ocCCCGGCCCCo..",
        "..oCCcCCCGCcCo..",
        "..oCCCCcCCCCCo..",
        "..oDCCCCCCCCDo..",
        "...oDDDDDDDDo...",
        "....oooooooo....",
        "................",
    ], {"o": "#2a1a0c", "C": "#b88a5e", "c": "#8a6440", "D": "#6a4a2e", "G": "#ffd050"}),
    "catalyst_richard": ([   # a wax seal pressed with a lion, on a red ribbon
        "................",
        "......RR........",
        ".....RrrR.......",
        "....oooooo......",
        "...oWWWWWWo.....",
        "..oWWYWWYWWo....",
        "..oWYYYYYWWo....",
        "..oWWYwYYYWo....",
        "..oWWYYYYWWo....",
        "..oWYWYWYWWo....",
        "...oWWWWWWo.....",
        "....oooooo......",
        ".....RrR........",
        "....Rr..rR......",
        "...Rr....rR.....",
        "................",
    ], {"o": "#3a0608", "W": "#b01820", "w": "#600810", "Y": "#ffc23a", "R": "#c81e28", "r": "#801018"}),
    "catalyst_alcides": ([   # a blackened bronze arrowhead, venom still glistening on the point
        "................",
        "............oo..",
        "...........oVVo.",
        "..........oVbVo.",
        ".........oVbbo..",
        "........oBbbo...",
        ".......oBBbo....",
        "......oBBBo.....",
        ".....oBBBo......",
        "....owBBo.......",
        "...owwo.........",
        "..owwo..........",
        ".owo............",
        ".oo.............",
        "................",
        "................",
    ], {"o": "#0a060c", "B": "#3a3040", "b": "#5a4a62", "V": "#c060ff", "w": "#5a4030"}),
    "catalyst_hippolyta": ([   # a red-gold girdle buckle stamped with a crescent shield
        "................",
        "................",
        "...oooooooooo...",
        "..oGGGGGGGGGGo..",
        ".oGgggggggggGGo.",
        ".oGgRRggggRRgGo.",
        ".oGggRRRRRRggGo.",
        ".oGgggRRRRgggGo.",
        ".oGggggrrggggGo.",
        ".oGgggggggggGGo.",
        "..oGGGGGGGGGGo..",
        "...oooooooooo...",
        "......oGGo......",
        ".....oGggGo.....",
        "......oooo......",
        "................",
    ], {"o": "#3a1406", "G": "#ffc040", "g": "#c88a28", "R": "#ff3828", "r": "#a01c1c"}),
    "catalyst_dumas": ([   # a white goose quill, gold nib wet with blue ink
        "................",
        "............oo..",
        "...........oWWo.",
        "..........oWWWo.",
        ".........oWWWwo.",
        "........oWWWwo..",
        ".......oWWWwo...",
        "......oWWWwo....",
        ".....oWWwwo.....",
        "....oWwwoo......",
        "....oGo.........",
        "...oGo..........",
        "..oGo...........",
        "..oIo...........",
        ".oIo............",
        "..o.............",
    ], {"o": "#2a2018", "W": "#f4f0e8", "w": "#b8b0a0", "G": "#e0b048", "I": "#3a6aff"}),
    "catalyst_assassin_alamut": ([   # a white eagle feather bound with red cloth
        "................",
        "..........oo....",
        ".........oWWo...",
        "........oWWWo...",
        ".......oWWWWo...",
        ".......oWWkWo...",
        "......oWWWWo....",
        "......oWkWWo....",
        ".....oWWWWo.....",
        ".....oWkWWo.....",
        "....oWkkWo......",
        "....oRRRRo......",
        "...orRRrro......",
        "....oyo.........",
        "...oyo..........",
        "...oo...........",
    ], {"o": "#2a2420", "W": "#f4eedc", "k": "#8a8070", "R": "#c02028", "r": "#801018", "y": "#d0a040"}),
    "catalyst_jack": ([   # a fogged surgeon's scalpel
        "................",
        "..............o.",
        ".............oSo",
        "............oSso",
        "...........oSso.",
        "..........oSso..",
        ".........oSsof..",
        "........oSso.f..",
        ".......oSso.f...",
        "......oHHo......",
        ".....oHho..f....",
        "....oHho........",
        "...oHho...f.....",
        "..oHho..........",
        "..oho...........",
        "...o............",
    ], {"o": "#0e0c10", "S": "#e8ecf4", "s": "#9aa0b0", "H": "#3a3436", "h": "#1a1618", "f": "#b8bcc8"}),
    "catalyst_pale_rider": ([   # a pale horseshoe, its nails glowing grave-green
        "................",
        "................",
        "....oooooooo....",
        "...oPPPPPPPPo...",
        "..oPPppppppPPo..",
        "..oPpo....opPo..",
        ".oPPo......oPPo.",
        ".oPNo......oNPo.",
        ".oPPo......oPPo.",
        ".oPpo......opPo.",
        ".oPNo......oNPo.",
        ".oPpo......opPo.",
        ".oPPo......oPPo.",
        ".oNNo......oNNo.",
        ".oooo......oooo.",
        "................",
    ], {"o": "#1a2418", "P": "#b8c2ae", "p": "#6a7462", "N": "#a8ffb8"}),
    # ---- treasury weapons (handheld; tip toward the upper right)
    "gate_sword": ([
        "................",
        ".............oo.",
        "............oWo.",
        "...........oWso.",
        "..........oWso..",
        ".........oWso...",
        "........oWso....",
        ".......oWso.....",
        "..o...oWso......",
        "..oGooWso.......",
        "...oGgso........",
        "....ogGo........",
        "...odoGGo.......",
        "..oeo.ooGo......",
        "..oo.....o......",
        "................",
    ], dict(GOLD, s="#c8c0a8", W="#fffaf0", e="#e02838")),
    "gate_spear": ([
        "..............o.",
        ".............oWo",
        "............oWso",
        "...........oWsso",
        "..........oGsoo.",
        ".........oGgo...",
        "........odgo....",
        ".......odgo.....",
        "......odgo......",
        ".....odgo.......",
        "....odgo........",
        "...odgo.........",
        "..odgo..........",
        ".oego...........",
        ".ooo............",
        "................",
    ], dict(GOLD, s="#c8c0a8", W="#fffaf0", e="#2ad8c8")),
    "gate_axe": ([
        "................",
        "......ooo.......",
        ".....oWWso......",
        "....oWWsso.oo...",
        "....oWssoooGo...",
        ".....osoGGgo....",
        "......oGgdo.....",
        ".....oGgdoso....",
        "....odgo.oWso...",
        "...odgo..oWWso..",
        "..odgo....oWso..",
        ".odgo......oo...",
        ".ogo............",
        "oego............",
        "ooo.............",
        "................",
    ], dict(GOLD, s="#c8c0a8", W="#fffaf0", e="#8a40ff")),
    "gate_greatsword": ([
        "............ooo.",
        "...........oWWo.",
        "..........oWWso.",
        ".........oWWsso.",
        "........oWWsso..",
        ".......oWWsso...",
        "......oWWsso....",
        ".....oWWsso.....",
        ".o..oWWsso......",
        ".oGoWWsso.......",
        "..oGGsso........",
        "...oGGo.........",
        "..odoGGo........",
        ".oeo.oGGo.......",
        ".oo...ooo.......",
        "................",
    ], dict(GOLD, s="#c8c0a8", W="#fffaf0", e="#e02838")),
    "gate_dagger": ([
        "................",
        "................",
        "................",
        "..........oo....",
        ".........oWo....",
        "........oWso....",
        ".......oWso.....",
        "......oWso......",
        "...o.oWso.......",
        "...oGoso........",
        "....oGo.........",
        "...odoGo........",
        "..oeo.oo........",
        "..oo............",
        "................",
        "................",
    ], dict(GOLD, s="#c8c0a8", W="#fffaf0", e="#2ad890")),
}


def items():
    for name, (rows, pal) in ITEMS.items():
        save(f"item/{name}.png", pix(rows, pal))
    noble_weapon_textures()


def noble_weapon_textures():
    spear = Image.new("RGBA", (32, 32))
    red = ImageDraw.Draw(spear)
    red.line([(1, 30), (24, 7)], fill="#2f0c18", width=3)
    red.line([(2, 29), (24, 7)], fill="#c33541", width=1)
    red.polygon([(19, 12), (19, 8), (22, 8), (24, 4), (31, 0),
                 (28, 7), (24, 10), (23, 13), (21, 11)], fill="#4b0e21")
    red.polygon([(20, 10), (24, 5), (30, 1), (27, 7), (23, 10), (22, 12)], fill="#e63146")
    red.line([(22, 9), (28, 3), (30, 1)], fill="#ff9c98", width=1)
    red.line([(1, 30), (3, 28)], fill="#a98952", width=2)
    save("item/crimson_spear.png", spear)

    blade = Image.new("RGBA", (32, 32))
    steel = ImageDraw.Draw(blade)
    steel.polygon([(4, 27), (7, 25), (8, 21), (12, 20), (15, 14), (19, 13), (23, 7), (30, 1),
                   (30, 6), (25, 13), (22, 14), (20, 19), (15, 21), (13, 25), (9, 26), (6, 30)],
                  fill="#351e30")
    steel.polygon([(9, 23), (12, 20), (16, 16), (21, 12), (29, 3), (24, 12), (21, 13), (18, 18),
                   (15, 20), (12, 24)], fill="#8f8798")
    steel.line([(10, 23), (13, 22), (13, 18), (18, 18), (19, 13), (23, 13), (27, 7), (29, 3)], fill="#e3c7b5")
    steel.line([(9, 23), (10, 21), (15, 21), (15, 17), (20, 16), (21, 11), (25, 10), (29, 4)], fill="#dd514e")
    steel.line([(5, 23), (11, 29)], fill="#806247", width=2)
    steel.line([(4, 29), (7, 26)], fill="#ae8c63")
    save("item/caladbolg_ii.png", blade)


# ============================================================================ block: chalk circle
def summoning_circle(size=64):
    ss = 4
    S = size * ss
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = S / 2
    chalk = (238, 238, 244, 235)
    w = int(1.2 * ss)
    for r in (0.47, 0.41):
        d.ellipse([c - r * S, c - r * S, c + r * S, c + r * S], outline=chalk, width=w)
    # seven-fold star (one for each class) and inner ring
    pts = []
    for i in range(7):
        a = -math.pi / 2 + i * 2 * math.pi / 7
        pts.append((c + math.cos(a) * 0.41 * S, c + math.sin(a) * 0.41 * S))
    for i in range(7):
        d.line([pts[i], pts[(i + 3) % 7]], fill=chalk, width=w)
    r = 0.16
    d.ellipse([c - r * S, c - r * S, c + r * S, c + r * S], outline=chalk, width=w)
    # tick marks / glyph dashes between the rings
    rnd = random.Random(7)
    for i in range(28):
        a = i * 2 * math.pi / 28
        r0, r1 = 0.42, 0.46
        if i % 2:
            d.line([(c + math.cos(a) * r0 * S, c + math.sin(a) * r0 * S), (c + math.cos(a) * r1 * S, c + math.sin(a) * r1 * S)],
                   fill=chalk, width=w)
        else:
            x, y = c + math.cos(a) * 0.44 * S, c + math.sin(a) * 0.44 * S
            q = 0.012 * S
            d.rectangle([x - q, y - q, x + q, y + q], outline=chalk, width=max(1, w // 2))
    img = img.resize((size, size), Image.LANCZOS)
    # chalky grain: knock random holes in the strokes
    arr = np.array(img).astype(np.float32)
    g = np.random.default_rng(5).uniform(0.55, 1.0, arr.shape[:2])
    arr[..., 3] *= g
    save("block/summoning_circle.png", Image.fromarray(arr.clip(0, 255).astype(np.uint8)))


# ============================================================================ cracks
def crack_paths(rnd, n, length, branch=0.35, jag=0.45):
    """random-walk crack polylines from the origin, in unit space; returns list of (points, width0)."""
    out = []

    def walk(x, y, ang, L, w, depth):
        pts = [(x, y)]
        steps = int(L / 0.03) + 2
        for _ in range(steps):
            ang += rnd.uniform(-jag, jag)
            x += math.cos(ang) * 0.03
            y += math.sin(ang) * 0.03
            pts.append((x, y))
            if depth < 2 and rnd.random() < branch * 0.12:
                walk(x, y, ang + rnd.choice((-1, 1)) * rnd.uniform(0.5, 1.1), L * rnd.uniform(0.3, 0.55), w * 0.6, depth + 1)
        out.append((pts, w))

    for i in range(n):
        a = i * 2 * math.pi / n + rnd.uniform(-0.25, 0.25)
        walk(0, 0, a, length * rnd.uniform(0.7, 1.0), 1.0, 0)
    return out


def draw_cracks(size, paths, scale, cx, cy, width, color=(255, 255, 255)):
    ss = 3
    S = size * ss
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for pts, w0 in paths:
        n = len(pts)
        for i in range(n - 1):
            k = 1 - i / n
            ww = max(1, int(width * ss * w0 * (0.25 + 0.75 * k)))
            p0 = (cx * S + pts[i][0] * scale * S, cy * S + pts[i][1] * scale * S)
            p1 = (cx * S + pts[i + 1][0] * scale * S, cy * S + pts[i + 1][1] * scale * S)
            d.line([p0, p1], fill=color + (255,), width=ww)
    img = img.resize((size, size), Image.LANCZOS)
    a = img.split()[3]
    glow = a.filter(ImageFilter.GaussianBlur(size / 90))
    arr = np.array(img).astype(np.float32)
    arr[..., 3] = np.maximum(arr[..., 3], np.array(glow).astype(np.float32) * 0.55)
    arr[..., :3] = 255
    return Image.fromarray(arr.clip(0, 255).astype(np.uint8))


def ground_crack(size=256):
    rnd = random.Random(42)
    paths = crack_paths(rnd, 11, 0.48, branch=0.6)
    img = draw_cracks(size, paths, 1.0, 0.5, 0.5, 3.2)
    # crater rim
    d = ImageDraw.Draw(img)
    arr = np.array(img).astype(np.float32)
    yy, xx = np.mgrid[0:size, 0:size]
    r = np.hypot(xx - size / 2, yy - size / 2) / (size / 2)
    rim = np.exp(-((r - 0.12) / 0.04) ** 2) * 200 + np.clip(1 - r / 0.1, 0, 1) * 120
    edge = np.clip((1 - r) / 0.08, 0, 1)
    arr[..., 3] = np.maximum(arr[..., 3], rim) * edge
    save("vfx/ground_crack.png", Image.fromarray(arr.clip(0, 255).astype(np.uint8)))


def screen_crack(size=512):
    rnd = random.Random(77)
    paths = crack_paths(rnd, 14, 0.75, branch=0.8, jag=0.35)
    img = draw_cracks(size, paths, 1.0, 0.5, 0.5, 2.2)
    arr = np.array(img).astype(np.float32)
    # concentric fracture arcs
    ss = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(ss)
    for k, rr in enumerate((0.07, 0.15, 0.26)):
        for i in range(10 + k * 4):
            a0 = rnd.uniform(0, 360)
            d.arc([size / 2 - rr * size, size / 2 - rr * size, size / 2 + rr * size, size / 2 + rr * size],
                  a0, a0 + rnd.uniform(8, 22), fill=200, width=max(1, 3 - k))
    arr[..., 3] = np.maximum(arr[..., 3], np.array(ss).astype(np.float32))
    yy, xx = np.mgrid[0:size, 0:size]
    r = np.hypot(xx - size / 2, yy - size / 2) / (size / 2)
    arr[..., 3] *= np.clip(1.25 - r * 0.6, 0.3, 1)
    # bright impact point
    arr[..., 3] = np.maximum(arr[..., 3], np.clip(1 - r / 0.05, 0, 1) * 255)
    save("gui/screen_crack.png", Image.fromarray(arr.clip(0, 255).astype(np.uint8)))


# ============================================================================ chain link
def chain(w=32, h=64):
    ss = 4
    W, H = w * ss, h * ss
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pad = 2 * ss
    d.rounded_rectangle([pad, pad, W - pad, H - pad], radius=W // 2 - pad, outline=(255, 255, 255, 255), width=int(W * 0.24))
    img = img.resize((w, h), Image.LANCZOS)
    arr = np.array(img).astype(np.float32)
    # metallic shading: bright left edge, dark right edge, specular streak
    xx = np.linspace(0, 1, w)[None, :] * np.ones((h, 1))
    yy = np.linspace(0, 1, h)[:, None] * np.ones((1, w))
    shade = 0.55 + 0.45 * np.cos((xx - 0.3) * math.pi)
    spec = np.exp(-((xx - 0.28) / 0.06) ** 2) * 0.5 * (0.6 + 0.4 * np.sin(yy * math.pi))
    lum = np.clip(shade + spec, 0, 1.2)
    for c, k in zip(range(3), (1.0, 0.95, 0.82)):
        arr[..., c] = np.clip(255 * lum * k, 0, 255)
    save("vfx/chain.png", Image.fromarray(arr.clip(0, 255).astype(np.uint8)))


# ============================================================================ command seal crest (original tri-stroke sigil)
def seal_layers(size=64):
    ss = 6
    S = size * ss

    def canvas():
        return Image.new("L", (S, S), 0)

    def poly(d, pts):
        d.polygon([(x * S, y * S) for x, y in pts], fill=255)

    def tapered(d, path, w0, w1):
        """filled tapered stroke along a polyline (unit coords)."""
        left, right = [], []
        n = len(path)
        for i, (x, y) in enumerate(path):
            x0, y0 = path[max(0, i - 1)]
            x1, y1 = path[min(n - 1, i + 1)]
            dx, dy = x1 - x0, y1 - y0
            L = math.hypot(dx, dy) or 1
            nx, ny = -dy / L, dx / L
            k = i / (n - 1)
            w = w0 + (w1 - w0) * k
            left.append((x + nx * w, y + ny * w))
            right.append((x - nx * w, y - ny * w))
        poly(d, left + right[::-1])

    def bez(p0, p1, p2, p3, n=40):
        out = []
        for i in range(n + 1):
            t = i / n
            a = (1 - t) ** 3
            b = 3 * (1 - t) ** 2 * t
            c = 3 * (1 - t) * t * t
            e = t ** 3
            out.append((a * p0[0] + b * p1[0] + c * p2[0] + e * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + e * p3[1]))
        return out

    # stroke 0: the central blade with a diamond heart
    s0 = canvas()
    d = ImageDraw.Draw(s0)
    tapered(d, bez((0.5, 0.08), (0.5, 0.3), (0.5, 0.6), (0.5, 0.92)), 0.004, 0.05)
    poly(d, [(0.5, 0.40), (0.58, 0.52), (0.5, 0.64), (0.42, 0.52)])
    tapered(d, [(0.36, 0.7), (0.5, 0.74), (0.64, 0.7)], 0.02, 0.02)
    # stroke 1 / 2: sweeping wings that curl inward at the foot
    s1 = canvas()
    d = ImageDraw.Draw(s1)
    tapered(d, bez((0.12, 0.16), (0.1, 0.55), (0.3, 0.82), (0.46, 0.88)), 0.012, 0.05)
    tapered(d, bez((0.2, 0.24), (0.22, 0.5), (0.32, 0.64), (0.4, 0.68)), 0.004, 0.028)
    s2 = s1.transpose(Image.FLIP_LEFT_RIGHT)
    layers = []
    for m in (s0, s1, s2):
        m = m.resize((size, size), Image.LANCZOS)
        layers.append(np.array(m).astype(np.float32) / 255)
    union = np.clip(sum(layers), 0, 1)
    def tint(mask, core, edge, glow_a):
        blur = np.array(Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.6))).astype(np.float32) / 255
        a = np.maximum(mask, blur * glow_a)
        rgb = np.zeros((size, size, 3), np.float32)
        er = np.array(Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.MinFilter(3))).astype(np.float32) / 255
        for c in range(3):
            rgb[..., c] = edge[c] * (1 - er) + core[c] * er
        rgb = np.where(mask[..., None] > 0.05, rgb, np.array(edge, np.float32))
        return Image.fromarray(np.dstack([rgb, a * 255]).clip(0, 255).astype(np.uint8))
    # base: the faded tattoo left on the hand when a seal is spent
    save("gui/seal_base.png", tint(union * 0.55, (120, 40, 48), (70, 16, 22), 0.25))
    for i, m in enumerate(layers):
        save(f"gui/seal_{i}.png", tint(m, (255, 200, 200), (230, 30, 48), 0.9))


if __name__ == "__main__":
    items()
    summoning_circle()
    ground_crack()
    screen_crack()
    chain()
    seal_layers()
    print("assets written")
