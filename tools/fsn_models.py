"""Fate/stay night heroic spirits — original designs drawn from legend, built as GeckoLib models.

Coordinates (bedrock units, 16 = 1 block): front = -Z, entity's right = -X.
All cube sizes are integers (box-UV safe); thin parts use negative inflate.
"""
import sys

from modeler import Model, Mat, pixel_art, stripe, combine, emblem

# ============================================================================ face art
def face(skin, eye, white="#f4f0ea", brow="#3a2a20", mouth="#9a5a50", lash="#1c1410", fringe=None, hair=None,
         eye_glow=False, marks=None, closed=False, beard=None):
    """14x14 face (7 units * 2px). fringe: list of 14-char rows (top rows) using 'h' for hair."""
    rows = [list("." * 14) for _ in range(14)]
    if fringe:
        for j, r in enumerate(fringe):
            for i, ch in enumerate(r):
                if ch != ".":
                    rows[j][i] = ch
    if not closed:
        for (x0, d) in ((2, 1), (11, -1)):
            # lash line, white, iris, pupil with highlight
            rows[6][x0] = rows[6][x0 + d] = rows[6][x0 + 2 * d] = "l"
            rows[7][x0] = "w"
            rows[7][x0 + d] = "i"
            rows[7][x0 + 2 * d] = "i"
            rows[8][x0] = "w"
            rows[8][x0 + d] = "i"
            rows[8][x0 + 2 * d] = "p"
            rows[7][x0 + 2 * d] = "s"
    else:
        for (x0, d) in ((2, 1), (11, -1)):
            rows[8][x0] = rows[8][x0 + d] = rows[8][x0 + 2 * d] = "l"
    for (x0, d) in ((2, 1), (11, -1)):
        rows[5][x0] = rows[5][x0 + d] = "b"
        rows[5][x0 + 2 * d] = "b"
    rows[10][7] = "n"
    rows[12][6] = rows[12][7] = "m"
    if marks:
        for (x, y, ch) in marks:
            rows[y][x] = ch
    if beard:
        for j, r in enumerate(beard):
            for i, ch in enumerate(r):
                if ch != ".":
                    rows[14 - len(beard) + j][i] = ch
    pal = {"l": lash, "w": white, "i": eye, "p": "#0c0808", "s": "#ffffff", "b": brow, "n": "#00000000", "m": mouth}
    pal["n"] = None
    if hair:
        pal["h"] = hair
    pal["B"] = beard_col_holder[0]
    pal["r"] = "#c8504a"
    pal["t"] = "#4a7ae0"
    pal["g"] = "#ffd34d"
    out = ["".join(r) for r in rows]
    out = [r.replace("n", ".") for r in out]
    # nose shading as slightly darker skin
    pal2 = {k: v for k, v in pal.items() if v}
    return pixel_art(out, pal2, glow_keys="ip" if eye_glow else "")


beard_col_holder = ["#2a1a12"]

# ============================================================================ humanoid base
def humanoid(name, tex=(128, 128), skin="#f0cfb4", slim=False, broad=False, seed=1):
    m = Model(name, tex[0], tex[1], px=2, seed=seed)
    sk = Mat(skin, "skin", outline=0.12, noise=0.02)
    m.skin = sk
    m.slim = slim
    root = m.bone("root", pivot=(0, 0, 0))
    hips = m.bone("hips", "root", pivot=(0, 12, 0))
    torso = m.bone("torso", "hips", pivot=(0, 13, 0))
    head = m.bone("head", "torso", pivot=(0, 22.5, 0))
    aw = 2 if slim else 3
    cx = 3.5 if slim else (4.5 if broad else 4)
    arm_x = cx + aw / 2  # arm centre |x|
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * arm_x
        m.bone(f"arm_{side}", "torso", pivot=(ax, 21, 0))
        m.bone(f"forearm_{side}", f"arm_{side}", pivot=(ax, 16, 0))
        m.bone(f"hand_{side}", f"forearm_{side}", pivot=(ax, 11, 0))
        m.bone(f"weapon_{side}", f"hand_{side}", pivot=(ax, 10, 0))
        lx = sgn * 2
        m.bone(f"leg_{side}", "hips", pivot=(lx, 12, 0))
        m.bone(f"shin_{side}", f"leg_{side}", pivot=(lx, 6, 0))
    m.arm_x = arm_x
    m.aw = aw
    m.cx = cx
    return m


def body_parts(m, chest, belly, hips_mat, upper_arm, forearm, hand, thigh, shin, boot=None, neck=None, chest_size=None,
               face_fn=None, head_mat=None, hide_hands=False):
    """Standard body volumes; each part's material can carry trims/patterns."""
    slim = m.slim
    cx = m.cx
    cw = int(cx * 2)
    cd = 4 if slim else 5
    if chest_size:
        cw, cd = chest_size
    m["torso"].cube([-cw / 2, 16, -cd / 2], [cw, 6, cd], chest)
    m["torso"].cube([-(cw - 1) / 2, 13, -(cd - 1) / 2], [cw - 1, 3, cd - 1], belly)
    m["hips"].cube([-(cw - 1) / 2, 11, -(cd - 1) / 2], [cw - 1, 2, cd - 1], hips_mat, inflate=0.1)
    m["torso"].cube([-1, 22, -1], [2, 1, 2], neck or m.skin)
    hm = head_mat or m.skin
    m["head"].cube([-3.5, 23, -3.5], [7, 7, 7], hm, faces={"front": face_fn} if face_fn else None)
    aw = m.aw
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        x0 = ax - aw / 2
        d = aw
        m[f"arm_{side}"].cube([x0, 16, -d / 2], [aw, 6, d], upper_arm)
        m[f"forearm_{side}"].cube([x0, 11, -d / 2], [aw, 5, d], forearm)
        if not hide_hands:
            m[f"hand_{side}"].cube([x0, 9, -d / 2], [aw, 2, d], hand, inflate=-0.1)
        lx0 = sgn * 2 - 1.5
        m[f"leg_{side}"].cube([lx0, 6, -1.5], [3, 6, 3], thigh)
        m[f"shin_{side}"].cube([lx0, 0, -1.5], [3, 6, 3], shin)
        if boot:
            m[f"shin_{side}"].cube([lx0, 0, -2], [3, 3, 1], boot, inflate=0.15)  # toe cap


def trail(m, bone, base, tip):
    m.bone("trail_base", bone, pivot=base)
    m.bone("trail_tip", bone, pivot=tip)


def mirror_both(m, fn):
    for side, sgn in (("r", -1), ("l", 1)):
        fn(side, sgn)


# ============================================================================ ARTHUR (Saber)
def arthur():
    m = humanoid("arthur", (160, 160), skin="#f2d2b8", seed=11)
    steel = Mat("#c8ccd6", "metal", light="#f4f6ff", dark="#6a7080", outline=0.25)
    steel_d = Mat("#9aa0ae", "metal", light="#e0e4f0", dark="#555a66")
    gold = Mat("#e8b84a", "gold", light="#fff0b0", dark="#8a5a18")
    blue = Mat("#2a4ea8", "cloth", trim="#e8b84a", trim_w=2, dark="#14285c")
    blue_plain = Mat("#2a4ea8", "cloth", dark="#14285c")
    white = Mat("#ece8e0", "cloth", dark="#a8a090")
    leather = Mat("#5a3a24", "leather")
    hair = Mat("#c89a52", "hair", light="#f0c878", dark="#7a5a2a")
    red = Mat("#b0242a", "cloth", dark="#5a0c10")
    glow_blue = Mat("#7ab8ff", "glow", glow=True, light="#e0f0ff")
    wind = Mat("#cfe6ff", "glow", glow=True, glow_alpha=120, alpha=70, light="#ffffff", outline=0)

    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhh.hhhhhhh.hh", "h.h..hh.h..h.h", "h............h"]
    f = face("#f2d2b8", "#3a6ad8", brow="#8a6a3a", fringe=fringe, hair="#c89a52")
    dragon = pixel_art([
        "....rr....",
        "...rrrr...",
        "..rr.rrr..",
        ".rrrrrrr..",
        "...rrrrrr.",
        "..rrr..rr.",
        ".rr....r..",
        "..........",
    ], {"r": "#c0262c"})
    chest_mat = Mat("#2a4ea8", "cloth", trim="#e8b84a", trim_w=1, dark="#14285c")
    body_parts(m, chest_mat, blue_plain, gold, steel, steel_d, steel, blue_plain, steel, boot=steel, face_fn=f)
    t = m["torso"]
    # breastplate over the surcoat, with the dragon crest
    t.cube([-3.5, 17, -3], [7, 5, 1], steel, faces={"front": dragon})
    t.cube([-4, 21, -2.5], [8, 1, 5], gold, inflate=0.05)  # gorget trim
    # pauldrons
    for side, sgn in (("r", -1), ("l", 1)):
        a = m[f"arm_{side}"]
        ax = sgn * m.arm_x
        a.cube([ax - 2, 19, -2], [4, 3, 4], steel, inflate=0.1)
        a.cube([ax - 2, 18.5, -2], [4, 1, 4], gold, inflate=0.15)
        fa = m[f"forearm_{side}"]
        fa.cube([ax - 1.5, 11, -1.5], [3, 3, 3], steel, inflate=0.2)  # vambrace
        fa.cube([ax - 1.5, 13.6, -1.5], [3, 1, 3], gold, inflate=0.22)
        lg = m[f"leg_{side}"]
        lg.cube([sgn * 2 - 1.5, 6, -1.6], [3, 3, 1], steel, inflate=0.1)  # knee cop
        sh = m[f"shin_{side}"]
        sh.cube([sgn * 2 - 1.5, 3, -1.5], [3, 3, 3], steel, inflate=0.2)  # greave
    # belt + surcoat skirt (front/back panels)
    m["hips"].cube([-3.5, 11, -2], [7, 1, 4], leather, inflate=0.25)
    m["hips"].cube([-1, 11, -2.4], [2, 1, 1], gold, inflate=0.1)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -2))
    sf.cube([-3, 5, -2.6], [6, 6, 1], blue, inflate=-0.1, faces={"front": stripe("#e8b84a", 0.0, 2, vertical=True)})
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 2))
    sb.cube([-3.5, 5, 1.6], [7, 6, 1], blue, inflate=-0.1)
    # cape
    cape = m.bone("cape", "torso", pivot=(0, 21.5, 2.6))
    cape.cube([-4, 4, 2.6], [8, 18, 1], Mat("#1a2f6e", "cloth", trim="#e8b84a", trim_w=2, dark="#0a1430"), inflate=-0.2)
    cape.cube([-4.5, 21, 2.2], [9, 1, 1], white, inflate=0.1)  # fur collar
    # hair + circlet
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4, 24, 1], [8, 5, 3], hair, inflate=0.05)
    h.cube([-4, 25, -4], [1, 4, 5], hair)
    h.cube([3, 25, -4], [1, 4, 5], hair)
    h.cube([-2, 30, -2], [3, 1, 3], hair, rotation=[0, 20, 10])
    h.cube([-4, 28, -4.2], [8, 1, 1], gold, inflate=-0.2)  # circlet
    h.cube([-0.5, 28.5, -4.4], [1, 1, 1], Mat("#3a7aff", "gem", glow=True))
    # ---- sword: wind sheath ("air") and the revealed holy blade
    w = m["weapon_r"]
    ax = -m.arm_x
    w.cube([ax - 0.5, 9, -1.5], [1, 3, 1], leather, inflate=0.05)       # grip (vertical in fist)
    w.cube([ax - 2, 9.5, -2.5], [4, 1, 1], gold)                        # crossguard
    w.cube([ax - 0.5, 8, -1.5], [1, 1, 1], gold, inflate=0.1)           # pommel
    blade = m.bone("sword_blade", "weapon_r", pivot=(ax, 10, -2))
    blade.cube([ax - 0.5, 9.5, -24], [1, 1, 21], Mat("#e8eef8", "metal", light="#ffffff", dark="#8a96b0"),
               inflate=0.05, faces={"up": stripe("#7ab8ff", 0.45, 1, vertical=True, glow=True)})
    blade.cube([ax - 1, 9.6, -6], [2, 1, 3], gold, inflate=-0.1)
    blade.cube([ax - 0.5, 9.55, -23], [1, 1, 19], glow_blue, inflate=-0.35)
    air = m.bone("air", "weapon_r", pivot=(ax, 10, -2))
    air.cube([ax - 1.5, 8.5, -24], [3, 3, 21], wind, inflate=-0.2)
    air.cube([ax - 1, 9, -22], [2, 2, 18], wind, inflate=0.1, rotation=[0, 0, 45])
    trail(m, "weapon_r", (ax, 10, -3), (ax, 10, -24))
    m.save()
    return m


# ============================================================================ CU CHULAINN (Lancer)
def cu():
    m = humanoid("cu_chulainn", (160, 160), skin="#e8c4a4", seed=12)
    leather = Mat("#4a2e1e", "leather", dark="#24160c")
    leather2 = Mat("#6a4428", "leather", trim="#c8902a", trim_w=1)
    bronze = Mat("#c08a3a", "gold", light="#f0c878", dark="#6a4418")
    green = Mat("#2e5a3a", "cloth", trim="#c8902a", trim_w=2, dark="#14301c")
    hair = Mat("#1e1a22", "hair", light="#4a4458", dark="#0c0a10")
    tattoo = Mat("#e8c4a4", "skin", outline=0.12, noise=0.02,
                 pattern=None)
    woad = "#3a78ff"

    def woad_fn(rgb, alpha, glow, x0, y0, pw, ph, P):
        import numpy as np
        from modeler import hexc
        col = hexc(woad)
        for yy in range(ph):
            for xx in range(pw):
                u, v = xx / pw, yy / ph
                s = abs(((u * 3 + v * 2) % 1) - 0.5) < 0.08 or abs(((u * 3 - v * 2 + 0.3) % 1) - 0.5) < 0.06
                if s:
                    rgb[y0 + yy, x0 + xx] = col
                    glow[y0 + yy, x0 + xx, :3] = col
                    glow[y0 + yy, x0 + xx, 3] = 200
    for fc in ("right", "front", "left", "back"):
        pass
    arm_skin = Mat("#e8c4a4", "skin", outline=0.12, noise=0.02)
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hh.hhhh.hhh.hh", "h...h.....h..h", "h............h"]
    f = face("#e8c4a4", "#c82a2a", brow="#1e1a22", fringe=fringe, hair="#1e1a22",
             marks=[(1, 9, "t"), (12, 9, "t")])
    body_parts(m, leather2, leather, leather, arm_skin, arm_skin, arm_skin, Mat("#3a2a1e", "leather"), leather,
               boot=leather, face_fn=f)
    for side, sgn in (("r", -1), ("l", 1)):
        a = m[f"arm_{side}"]
        ax = sgn * m.arm_x
        a.cube([ax - 1.5, 16, -1.5], [3, 6, 3], arm_skin, inflate=0.01, faces={k: woad_fn for k in ("right", "front", "left", "back")})
        a.cube([ax - 2, 19.5, -2], [4, 3, 4], bronze, inflate=-0.1)  # shoulder disc
        fa = m[f"forearm_{side}"]
        fa.cube([ax - 1.5, 11, -1.5], [3, 4, 3], leather, inflate=0.15)
        fa.cube([ax - 1.5, 14.6, -1.5], [3, 1, 3], bronze, inflate=0.17)
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 2, -1.5], [3, 4, 3], Mat("#5a3a24", "leather", trim="#c08a3a"), inflate=0.18)
    t = m["torso"]
    t.cube([-4, 16, -2.5], [8, 6, 5], leather2, inflate=0.12)
    t.cube([-2.5, 21.5, -2.9], [5, 1, 1], bronze, inflate=0.1)      # torc
    t.cube([-0.5, 20.6, -3.2], [1, 1, 1], Mat("#e03a3a", "gem", glow=True))
    # baldric strap
    t.cube([-4, 15, -2.9], [8, 1, 1], leather, inflate=-0.1, rotation=[0, 0, 35])
    m["hips"].cube([-3.5, 11, -2], [7, 1, 4], bronze, inflate=0.22)
    kilt = Mat("#3a2a1e", "leather", trim="#c08a3a", trim_w=1)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -2))
    sf.cube([-3.5, 7, -2.4], [7, 4, 1], kilt, inflate=-0.1)
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 2))
    sb.cube([-3.5, 7, 1.4], [7, 4, 1], kilt, inflate=-0.1)
    # green brat cloak pinned at left shoulder
    cape = m.bone("cape", "torso", pivot=(0, 21.5, 2.6))
    cape.cube([-4, 6, 2.6], [8, 16, 1], green, inflate=-0.2)
    cape.cube([2.5, 20.5, -3], [2, 2, 1], bronze, inflate=0.1)   # brooch
    # hair: wild, long braid
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4, 23, 0], [8, 6, 4], hair, inflate=0.05)
    h.cube([-4.2, 24, -4], [1, 5, 4], hair)
    h.cube([3.2, 24, -4], [1, 5, 4], hair)
    h.cube([-3, 30, -3], [3, 2, 3], hair, rotation=[15, 0, -20])
    h.cube([0, 30, -1], [3, 2, 3], hair, rotation=[-10, 0, 25])
    braid = m.bone("braid", "head", pivot=(0, 25, 3.8))
    braid.cube([-1, 12, 3.3], [2, 13, 2], hair, inflate=-0.1)
    braid.cube([-1, 11, 3.3], [2, 1, 2], bronze, inflate=0.05)
    # ---- the crimson spear (barbed head, long shaft), held in the right hand pointing forward
    w = m["weapon_r"]
    ax = -m.arm_x
    shaft = Mat("#8a1a22", "metal", light="#e04050", dark="#3a060a", outline=0.15)
    w.cube([ax - 0.5, 9.5, -22], [1, 1, 34], shaft, inflate=-0.05)
    head_m = Mat("#c4202c", "metal", glow=True, glow_alpha=200, light="#ff6070", dark="#5a0810")
    w.cube([ax - 0.5, 9.5, -27], [1, 1, 5], head_m, inflate=0.05)
    w.cube([ax - 1.5, 9.5, -24], [3, 1, 1], head_m, inflate=-0.1)
    w.cube([ax - 1.0, 9.5, -25.5], [2, 1, 1], head_m, inflate=-0.15)
    w.cube([ax - 0.5, 9.5, 11], [1, 1, 2], Mat("#c08a3a", "gold"), inflate=0.05)
    trail(m, "weapon_r", (ax, 10, -18), (ax, 10, -27))
    m.save()
    return m


# ============================================================================ GILGAMESH (Archer)
def gilgamesh():
    m = humanoid("gilgamesh", (176, 176), skin="#d8a882", broad=True, seed=13)
    beard_col_holder[0] = "#1a1210"
    gold = Mat("#e8b43a", "gold", light="#fff0a8", dark="#7a4e10")
    lapis = Mat("#1e3a9a", "gem", light="#5a7ae8", dark="#0c1a50", glow=False)
    white = Mat("#efe6d2", "cloth", trim="#e8b43a", trim_w=2, dark="#b8a888")
    white_p = Mat("#efe6d2", "cloth", dark="#b8a888")
    red = Mat("#9a1a1e", "cloth", trim="#e8b43a", trim_w=1, dark="#4a080a")
    hair = Mat("#1a1210", "hair", light="#4a3628", dark="#0a0606")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "h............h", "h............h"]
    beard = ["h............h", "hhh........hhh", "hhhhh.mm.hhhhh", ".hhhhhhhhhhhh.", "..hhhhhhhhhh.."]
    beard = [r.replace("m", "m") for r in beard]
    f = face("#d8a882", "#d83030", brow="#1a1210", fringe=fringe, hair="#1a1210", beard=beard, mouth="#7a3a30")
    sk = m.skin
    body_parts(m, sk, sk, white, sk, sk, sk, white_p, sk, boot=gold, face_fn=f)
    t = m["torso"]
    t.cube([-4.5, 18, -3], [9, 4, 1], gold, inflate=0.05,
           faces={"front": pixel_art(["gggggggggggggggggg", "gLLgLLgLLgLLgLLgLg", ".gLLgLLgLLgLLgLLg.", "..gggggggggggggg..",
                                      "....g...g...g.....", "....L...L...L.....", "..................", ".................."],
                                     {"g": "#ffd860", "L": "#2a4ac0"})})    # pectoral collar
    t.cube([-4.5, 13, -2.5], [9, 3, 5], white_p, inflate=0.1)
    t.cube([-4.5, 13, -2.6], [9, 1, 5], gold, inflate=0.15)  # belt
    t.cube([-4.5, 16, 2.2], [9, 6, 1], white_p, inflate=-0.1)  # robe back
    # robe draped over left shoulder (diagonal sash)
    t.cube([-1, 15, -2.8], [3, 8, 1], red, rotation=[0, 0, -30])
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"arm_{side}"].cube([ax - 1.5, 18.5, -1.5], [3, 1, 3], gold, inflate=0.25)   # armlet
        m[f"arm_{side}"].cube([ax - 1.5, 19.3, -1.5], [3, 1, 3], lapis, inflate=0.2)
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 2, 3], gold, inflate=0.25)  # bracer
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 0, -1.5], [3, 4, 3], gold, inflate=0.12)  # greaves/sandal
    # fringed kilt
    fringe_mat = Mat("#efe6d2", "cloth", trim="#e8b43a", trim_w=3, dark="#b8a888",
                     pattern=None)
    sf = m.bone("skirt_f", "hips", pivot=(0, 12, -2))
    sf.cube([-4, 3, -2.5], [8, 9, 1], fringe_mat, inflate=-0.1,
            faces={"front": stripe("#9a1a1e", 0.1, 2, vertical=True)})
    sb = m.bone("skirt_b", "hips", pivot=(0, 12, 2))
    sb.cube([-4, 3, 1.5], [8, 9, 1], fringe_mat, inflate=-0.1)
    m["hips"].cube([-4.5, 9, -2], [1, 3, 4], white_p)
    m["hips"].cube([3.5, 9, -2], [1, 3, 4], white_p)
    # red mantle
    cape = m.bone("cape", "torso", pivot=(0, 21.5, 2.8))
    cape.cube([-4.5, 3, 2.8], [9, 19, 1], Mat("#8a1418", "cloth", trim="#e8b43a", trim_w=2, dark="#3a0608"), inflate=-0.15)
    # hair, curled beard and diadem
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4, 20, 0], [8, 9, 4], hair, inflate=0.05)   # long hair down the back
    h.cube([-4.3, 23, -4], [1, 6, 4], hair)
    h.cube([3.3, 23, -4], [1, 6, 4], hair)
    bd = m.bone("beard", "head", pivot=(0, 23, -3.5))
    bd.cube([-3, 20, -4], [6, 4, 2], hair, inflate=-0.05,
            faces={"front": pixel_art(["h.h.h.h.h.h.", ".h.h.h.h.h.h", "h.h.h.h.h.h.", ".h.h.h.h.h.h"],
                                      {"h": "#3a2a20"})})
    bd.cube([-2, 19, -3.6], [4, 1, 1], gold, inflate=-0.1)
    h.cube([-4, 28, -4.3], [8, 2, 1], gold, inflate=-0.1,
           faces={"front": pixel_art(["gLgLgLgLgLgLgLgL", "gggggggggggggggg"], {"g": "#ffd860", "L": "#2a4ac0"})})
    h.cube([-1, 29.5, -4.6], [2, 2, 1], gold, faces={"front": emblem("#2a4ac0", "diamond", glow=True, size=0.7)})
    # ---- Ea: a blade of three stacked cylinder-seals, engraved with glowing script
    ea = m.bone("ea", "weapon_r", pivot=(-m.arm_x, 10, -2))
    ax = -m.arm_x
    seal_mat = Mat("#2a1a1a", "stone", light="#5a3a3a", dark="#100808",
                   outline=0.1)
    script = pixel_art(["r.rr.r.rrr.r.", ".r..rrr..r.rr", "rr.r..r.rr..r", ".rrr.r..r.rr."], {"r": "#ff3020"}, glow_keys="r")
    ea.cube([ax - 0.5, 8.5, -1.5], [1, 3, 1], gold)  # grip
    ea.cube([ax - 2, 9, -3], [4, 2, 2], gold)
    for i, (z, r) in enumerate(((-9, 3), (-15, 2), (-20, 2))):
        sb_ = m.bone(f"ea_seg{i}", "ea", pivot=(ax, 10, z + 3))
        sb_.cube([ax - r / 2 - 0.5, 10 - r / 2 - 0.5, z], [r + 1, r + 1, 6 if i == 0 else 5], seal_mat,
                 faces={k: script for k in ("right", "left", "up", "down")})
        sb_.cube([ax - 0.5, 9.5, z - 0.5], [1, 1, 1], gold, inflate=0.3)
    ea.cube([ax - 0.5, 9.5, -22], [1, 1, 2], gold)
    trail(m, "ea", (ax, 10, -4), (ax, 10, -22))
    m.save()
    return m


# ============================================================================ MEDUSA (Rider)
def medusa():
    m = humanoid("medusa", (160, 160), skin="#f0dcd0", slim=True, seed=14)
    teal = Mat("#1e4a4a", "cloth", trim="#c89a4a", trim_w=1, dark="#0a2222")
    ivory = Mat("#e8e2d4", "cloth", dark="#a8a090")
    bronze = Mat("#b07a3a", "gold", light="#e8b878", dark="#5a3a14")
    scales = Mat("#5a3a6a", "scale", dark="#2a1a34", light="#8a6aa0")
    hair = Mat("#3a2244", "hair", light="#7a5a8a", dark="#1a0c22")
    snake = Mat("#4a5a3a", "scale", dark="#2a3420", light="#7a8a5a")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhhhh.hhh.hhhh", "hh..h....h..hh", "h............h"]
    f = face("#f0dcd0", "#b070ff", brow="#3a2244", fringe=fringe, hair="#3a2244", mouth="#a04a5a", eye_glow=True)
    body_parts(m, teal, teal, bronze, m.skin, m.skin, m.skin, ivory, m.skin, boot=bronze, face_fn=f)
    t = m["torso"]
    t.cube([-3.5, 16, -2], [7, 6, 4], Mat("#1e4a4a", "cloth", trim="#c89a4a", trim_w=1, dark="#0a2222"),
              inflate=0.1)    # chiton
    t.cube([-3.5, 14, -2], [7, 1, 4], ivory, inflate=0.18)   # sash
    t.cube([-3.5, 20, -2], [7, 2, 4], scales, inflate=0.2)   # scaled mantle
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"arm_{side}"].cube([ax - 1.5, 19, -1.5], [3, 3, 3], scales, inflate=-0.1)
        m[f"forearm_{side}"].cube([ax - 1, 11, -1], [2, 3, 2], bronze, inflate=0.15)
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 0, -1.5], [3, 6, 3], Mat("#2a1a34", "leather", trim="#b07a3a"), inflate=0.08)
    m["hips"].cube([-3, 11, -1.5], [6, 1, 3], bronze, inflate=0.2)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -1.5))
    sf.cube([-3, 1, -2], [6, 10, 1], teal, inflate=-0.1, faces={"front": stripe("#c89a4a", 0.48, 1, vertical=True)})
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 1.5))
    sb.cube([-3.5, 0, 1], [7, 11, 1], teal, inflate=-0.1)
    # hair: very long with snake tendrils
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4, 23, 0], [8, 6, 4], hair, inflate=0.05)
    h.cube([-4.2, 22, -4], [1, 7, 4], hair)
    h.cube([3.2, 22, -4], [1, 7, 4], hair)
    long_h = m.bone("hair_long", "head", pivot=(0, 24, 3.5))
    long_h.cube([-3.5, 6, 2.8], [7, 18, 2], hair, inflate=-0.1)
    # snake tendrils hang from the back of the hair and sway (animated)
    snake_head = Mat("#6a5a3a", "scale", dark="#3a2a14", light="#a08a5a")
    for i, (x, y, z, rx, rz) in enumerate(((-3, 25, 3.2, 30, 25), (3, 25, 3.2, 30, -25),
                                           (-1.5, 27, 3.8, 45, 12), (1.5, 27, 3.8, 45, -12))):
        sn = m.bone(f"snake{i}", "head", pivot=(x, y, z), rotation=[rx, 0, rz])
        sn.cube([x - 0.5, y - 6, z - 0.5], [1, 6, 1], snake, inflate=-0.05)
        sn.cube([x - 0.5, y - 7, z - 1.5], [1, 1, 2], snake_head)
    # veil (the "blindfold" bone) and the petrifying eyes
    veil = m.bone("blindfold", "head", pivot=(0, 26, -3.6))
    veil.cube([-3.6, 25.5, -3.7], [7, 2, 1], Mat("#2a1a34", "cloth", dark="#100810",
                                                  pattern=None), inflate=0.05,
              faces={"front": pixel_art(["gggggggggggggg", "p.p.p.p.p.p.p.", ".p.p.p.p.p.p.p", "pppppppppppppp"],
                                        {"g": "#c89a4a", "p": "#4a2a5a"})})
    veil.cube([-3.6, 27, -3.8], [7, 1, 1], bronze, inflate=-0.2)
    eyes = m.bone("eyes_open", "head", pivot=(0, 26, -3.6))
    eyes.cube([-3, 26, -3.7], [6, 1, 1], Mat("#d080ff", "glow", glow=True, light="#ffffff"), inflate=-0.3,
              faces={"front": pixel_art(["pP......Pp", "pP......Pp"], {"p": "#c060ff", "P": "#ffffff"}, glow_keys="pP")})
    # chain-daggers
    for side, sgn in (("r", -1), ("l", 1)):
        w = m[f"weapon_{side}"]
        ax = sgn * m.arm_x
        w.cube([ax - 0.5, 9, -1.5], [1, 2, 1], Mat("#3a3a44", "metal"))
        w.cube([ax - 0.5, 9.5, -7], [1, 1, 6], Mat("#c8c8d8", "metal", light="#ffffff"), inflate=-0.05)
        w.cube([ax - 1, 9.5, -2], [2, 1, 1], bronze, inflate=-0.1)
    trail(m, "weapon_r", (-m.arm_x, 10, -2), (-m.arm_x, 10, -7))
    m.save()
    return m


# ============================================================================ MEDEA (Caster)
def medea():
    m = humanoid("medea", (160, 160), skin="#f2dccc", slim=True, seed=15)
    indigo = Mat("#2a1e5a", "cloth", trim="#d8b05a", trim_w=2, dark="#140c30")
    indigo_p = Mat("#2a1e5a", "cloth", dark="#140c30")
    violet = Mat("#5a3aa0", "cloth", trim="#d8b05a", trim_w=1, dark="#2a1a50")
    gold = Mat("#d8b05a", "gold", light="#fff0b0", dark="#7a5a18")
    hair = Mat("#7a3a22", "hair", light="#c06a3a", dark="#3a1a0c")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhh..hhhh..hhh", "hh.........hhh", "h............h"]
    f = face("#f2dccc", "#7a4ad8", brow="#5a2a18", fringe=fringe, hair="#7a3a22", mouth="#b0505a",
             marks=[(4, 11, "r"), (9, 11, "r")])
    body_parts(m, violet, indigo_p, gold, indigo_p, indigo, m.skin, indigo_p, indigo_p, face_fn=f)
    t = m["torso"]
    t.cube([-3.5, 19, -2], [7, 3, 4], indigo, inflate=0.25)  # layered collar
    t.cube([-1, 18, -2.6], [2, 2, 1], gold, faces={"front": emblem("#c0a0ff", "circle", glow=True, size=0.8)})
    # wide sleeves
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        sl = m.bone(f"sleeve_{side}", f"forearm_{side}", pivot=(ax, 16, 0))
        sl.cube([ax - 1.5, 9, -1.5], [3, 6, 3], indigo, inflate=0.2)
    # long layered skirt
    m["hips"].cube([-3, 11, -1.5], [6, 1, 3], gold, inflate=0.2)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -1.5))
    sf.cube([-3.5, 0, -2.2], [7, 11, 1], Mat("#2a1e5a", "cloth", trim="#d8b05a", trim_w=3, dark="#140c30"), inflate=-0.1)
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 1.5))
    sb.cube([-3.5, 0, 1.2], [7, 11, 1], indigo, inflate=-0.1)
    m["hips"].cube([-3.6, 0, -2], [1, 11, 4], indigo_p, inflate=-0.05)
    m["hips"].cube([2.6, 0, -2], [1, 11, 4], indigo_p, inflate=-0.05)
    cape = m.bone("cape", "torso", pivot=(0, 21.5, 2.3))
    cape.cube([-4, 1, 2.3], [8, 21, 1], Mat("#140c30", "cloth", trim="#d8b05a", trim_w=2, dark="#08041a"), inflate=-0.15)
    # braided hair, crescent diadem and veil
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4, 23, 0], [8, 6, 4], hair, inflate=0.05)
    h.cube([-4.2, 22, -4], [1, 7, 4], hair)
    h.cube([3.2, 22, -4], [1, 7, 4], hair)
    br = m.bone("braid", "head", pivot=(0, 24, 3.6))
    br.cube([-1, 9, 3], [2, 15, 2], hair, inflate=-0.05)
    br.cube([-1, 9, 3], [2, 1, 2], gold, inflate=0.1)
    h.cube([-4, 29, -4.3], [8, 1, 1], gold, inflate=-0.15)
    cres = Mat("#f0e0a0", "gold", glow=True, glow_alpha=230, light="#ffffff")
    h.cube([-2.5, 30, -4.4], [2, 2, 1], cres, rotation=[0, 0, 30])
    h.cube([0.5, 30, -4.4], [2, 2, 1], cres, rotation=[0, 0, -30])
    h.cube([-0.5, 29.8, -4.6], [1, 1, 1], Mat("#b090ff", "gem", glow=True))
    veil = m.bone("veil", "head", pivot=(0, 30, 2))
    veil.cube([-4.5, 18, 3.6], [9, 12, 1], Mat("#3a2a7a", "cloth", alpha=150, dark="#1a1040"), inflate=-0.2)
    # staff of the moon and torch
    w = m["weapon_r"]
    ax = -m.arm_x
    wood = Mat("#3a2418", "wood")
    z = -3.2  # held in front of the fist so it never sinks into the sleeve
    w.cube([ax - 0.5, -3, z], [1, 27, 1], wood, inflate=-0.05)
    w.cube([ax - 0.5, 9, z], [1, 2, 1], Mat("#5a3a2a", "leather"), inflate=0.08)
    w.cube([ax - 0.5, 14, z], [1, 1, 1], gold, inflate=0.2)
    w.cube([ax - 0.5, 23, z], [1, 1, 1], gold, inflate=0.25)
    w.cube([ax - 2.2, 24, z], [1, 3, 1], gold, rotation=[0, 0, 25])
    w.cube([ax + 1.2, 24, z], [1, 3, 1], gold, rotation=[0, 0, -25])
    w.cube([ax - 1, 25, z - 0.5], [2, 2, 2], Mat("#c090ff", "glow", glow=True, light="#ffffff"))
    trail(m, "weapon_r", (ax, 14, z + 0.5), (ax, 27, z + 0.5))
    # the contract-breaking dagger: a jagged, many-coloured blade (shown only while it is drawn)
    lx = m.arm_x
    dg = m.bone("dagger", "weapon_l", pivot=(lx, 10, 0))
    dg.cube([lx - 0.5, 9.5, -2], [1, 1, 2], Mat("#3a2a5a", "leather"), inflate=0.05)
    dg.cube([lx - 1.5, 9.5, -2.5], [3, 1, 1], gold, inflate=-0.15)
    for i, (dx, col) in enumerate(((0.0, "#ff6a8a"), (0.6, "#ffd36a"), (-0.4, "#7affa0"), (0.5, "#6ad8ff"), (0.0, "#b08aff"))):
        dg.cube([lx - 0.5 + dx, 9.5, -4 - i * 1.6], [1, 1, 2], Mat(col, "glow", glow=True, light="#ffffff"), inflate=-0.12)
    m.save()
    return m


# ============================================================================ KOJIRO (Assassin)
def kojiro():
    m = humanoid("kojiro", (160, 160), skin="#f0d6bc", seed=16)
    navy = Mat("#1c2a4a", "cloth", trim="#e8ecf4", trim_w=1, dark="#0a1226")
    crimson = Mat("#a01e24", "cloth", trim="#f0e8e0", trim_w=2, dark="#4a080c")
    crimson_p = Mat("#a01e24", "cloth", dark="#4a080c")
    white = Mat("#eeeae4", "cloth", dark="#b0aca4")
    grey = Mat("#3a3a44", "cloth", dark="#1a1a22")
    hair = Mat("#14141c", "hair", light="#3a3a50", dark="#060608")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhhh.hhhhhhhhh", "hh....h.h...hh", "h.h..........h"]
    f = face("#f0d6bc", "#5a6a9a", brow="#14141c", fringe=fringe, hair="#14141c", closed=False, mouth="#8a5050")
    body_parts(m, white, white, grey, crimson_p, crimson_p, m.skin, grey, grey, boot=Mat("#e8e4dc", "cloth"), face_fn=f)
    swallow = pixel_art([
        "w........w",
        "ww......ww",
        ".ww....ww.",
        "..wwwwww..",
        "...wwww...",
        "....ww....",
        "....w.....",
    ], {"w": "#f4f4f8"})
    t = m["torso"]
    # crimson haori over white kimono, swallow crest on the back
    t.cube([-4, 13, -2.5], [8, 9, 5], crimson, inflate=0.2, hide=["front"], faces={"back": swallow})
    t.cube([-4, 13, -2.8], [3, 9, 1], crimson_p, inflate=0.1)
    t.cube([1, 13, -2.8], [3, 9, 1], crimson_p, inflate=0.1)
    t.cube([-2, 18, -2.9], [4, 4, 1], white, inflate=-0.1, rotation=[0, 0, 0])
    t.cube([-4, 13, -2.6], [8, 1, 5], navy, inflate=0.3)  # obi
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        sl = m.bone(f"sleeve_{side}", f"arm_{side}", pivot=(ax, 21, 0))
        sl.cube([ax - 2, 13, -2], [4, 8, 4], crimson, inflate=0.05)
    # hakama
    hk = Mat("#2a2a38", "cloth", dark="#121218", trim="#3a3a50")
    sf = m.bone("skirt_f", "hips", pivot=(0, 12, -2))
    sf.cube([-4, 1, -2.6], [8, 11, 1], hk, inflate=-0.05)
    sb = m.bone("skirt_b", "hips", pivot=(0, 12, 2))
    sb.cube([-4, 1, 1.6], [8, 11, 1], hk, inflate=-0.05)
    m["hips"].cube([-4.2, 1, -2], [1, 11, 4], hk)
    m["hips"].cube([3.2, 1, -2], [1, 11, 4], hk)
    # hair: tied high, long tail
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4, 24, 0], [8, 5, 4], hair, inflate=0.05)
    h.cube([-4.2, 24, -4], [1, 5, 4], hair)
    h.cube([3.2, 24, -4], [1, 5, 4], hair)
    h.cube([-1, 29, 2], [2, 2, 2], Mat("#a01e24", "cloth"), inflate=0.05)  # tie
    tail = m.bone("ponytail", "head", pivot=(0, 30, 3.5))
    tail.cube([-1, 15, 3], [2, 15, 2], hair, inflate=-0.05)
    # the long nodachi (blade ~2 m) and scabbard on the back
    w = m["weapon_r"]
    ax = -m.arm_x
    w.cube([ax - 0.5, 8, -1.5], [1, 4, 1], Mat("#e8e4dc", "cloth", pattern=None, dark="#2a2a38"), inflate=0.05)  # wrapped grip
    w.cube([ax - 1.5, 9, -3], [3, 2, 1], Mat("#c8a050", "gold"), inflate=-0.2)  # tsuba
    steel = Mat("#e4e8f0", "metal", light="#ffffff", dark="#8a90a0")
    w.cube([ax - 0.5, 9.5, -31], [1, 1, 28], steel, inflate=-0.1,
           faces={"up": stripe("#ffffff", 0.2, 1, vertical=True, glow=True)})
    blade_edge = Mat("#f4f8ff", "glow", glow=True, glow_alpha=150, light="#ffffff")
    w.cube([ax - 0.5, 9.2, -31], [1, 1, 27], blade_edge, inflate=-0.4)
    sh = m.bone("sheath_blade", "torso", pivot=(0, 18, 3))
    sh.cube([-0.5, 4, 2.8], [1, 30, 1], Mat("#14141c", "metal", light="#3a3a50"), rotation=[0, 0, 40], pivot=[0, 18, 3])
    trail(m, "weapon_r", (ax, 10, -6), (ax, 10, -31))
    m.save()
    return m


# ============================================================================ HERACLES (Berserker)
def heracles():
    m = humanoid("heracles", (176, 176), skin="#a8724a", broad=True, seed=17)
    beard_col_holder[0] = "#3a2214"
    pelt = Mat("#b0803a", "fur", light="#e0b060", dark="#5a3a14")
    mane = Mat("#7a4a1c", "fur", light="#b07a3a", dark="#3a2008")
    bronze = Mat("#a8743a", "gold", light="#e0b070", dark="#4a2a10")
    leather = Mat("#4a2e1a", "leather")
    hair = Mat("#3a2214", "hair", light="#6a4428", dark="#1a0c06")
    veins = pixel_art(["...r......r...", "..r.r....r.r..", ".r...r..r...r.", "r.....rr.....r"], {"r": "#ff3020"}, glow_keys="r")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hh.h.hh.hh.h.h", "h............h", ".............."]
    beard = [".h..........h.", "hhh........hhh", "hhhhh.mm.hhhhh", ".hhhhhhhhhhhh.", "..hhhhhhhhhh.."]
    f = face("#a8724a", "#ff2a1a", white="#ff8a6a", brow="#2a1408", fringe=fringe, hair="#3a2214", beard=beard,
             mouth="#5a2a1a", eye_glow=True)
    sk = m.skin
    body_parts(m, sk, sk, leather, sk, sk, sk, sk, sk, boot=leather, face_fn=f, chest_size=(9, 6))
    t = m["torso"]
    t.cube([-4.5, 16, -3], [9, 6, 1], sk, inflate=0.01, faces={"front": veins})
    # lion pelt: head as hood, paws knotted on chest, cape down the back
    h = m["head"]
    h.cube([-4, 28, -4], [8, 2, 8], hair)
    h.cube([-4, 24, 0], [8, 5, 4], hair)
    hood = m.bone("lion_head", "head", pivot=(0, 28, 0))
    pelt_g = Mat("#c8923e", "fur", light="#f0c070", dark="#6a4014")
    mane_d = Mat("#5a3010", "fur", light="#8a5420", dark="#2a1404")
    tan = Mat("#d8b070", "fur", light="#f4d8a0", dark="#8a6a30")
    hood.cube([-4.5, 27, -5], [9, 5, 9], pelt_g, inflate=0.2,
              faces={"front": pixel_art(["ffffffffffffffffff", "fffddffffffffddfff", "ffdEEdffffffdEEdff", "ffdEedffffffdeEdff",
                                         "fffddffffffffddfff", "ffffffffffffffffff", "ffffffffffffffffff", "ffffffffffffffffff",
                                         "ffffffffffffffffff", "ffffffffffffffffff"],
                                        {"f": "#c8923e", "d": "#6a4014", "E": "#ffd030", "e": "#2a1a08"},
                                        glow_keys="E")})
    hood.cube([-5.5, 21, -3], [11, 11, 8], mane_d, inflate=0.1)   # mane framing the head
    hood.cube([-2.5, 27.5, -8], [5, 3, 3], tan, inflate=0.05,
              faces={"front": pixel_art(["..nnnnnn..", "...nnnn...", "....nn....", "mmmmmmmmmm", "t.t....t.t", "t.t....t.t"],
                                        {"n": "#2a1a12", "m": "#6a3a1a", "t": "#f4ecd8"})})  # muzzle
    for x in (-2, 1):
        hood.cube([x, 26, -7.8], [1, 2, 1], Mat("#f4ecd8", "bone", light="#ffffff"), inflate=-0.25)  # fangs
    for x in (-4.5, 2.5):
        hood.cube([x, 31.5, -3], [2, 2, 1], pelt_g, inflate=-0.05)  # ears
    t.cube([-3, 19, -3.6], [6, 2, 1], pelt, inflate=0.2)    # knotted paws
    cape = m.bone("cape", "torso", pivot=(0, 22, 3))
    cape.cube([-5, 6, 3], [10, 16, 1], pelt, inflate=-0.1)
    cape.cube([-4, 4, 3.2], [3, 2, 1], pelt, inflate=-0.2)
    cape.cube([1, 4, 3.2], [3, 2, 1], pelt, inflate=-0.2)
    m["hips"].cube([-4, 10, -2.5], [8, 2, 5], leather, inflate=0.25)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -2.5))
    sf.cube([-4, 6, -3], [8, 5, 1], Mat("#4a2e1a", "leather", trim="#a8743a"), inflate=-0.1)
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 2.5))
    sb.cube([-4, 6, 2], [8, 5, 1], leather, inflate=-0.1)
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"arm_{side}"].cube([ax - 1.5, 16, -1.5], [3, 6, 3], sk, inflate=0.45)     # massive biceps
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 3, 3], bronze, inflate=0.35)
        m[f"leg_{side}"].cube([sgn * 2 - 1.5, 6, -1.5], [3, 6, 3], sk, inflate=0.3)
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 0, -1.5], [3, 4, 3], leather, inflate=0.25)
    # the great olive-wood club, bronze-banded
    w = m["weapon_r"]
    ax = -m.arm_x
    wood = Mat("#6a4a2a", "wood", dark="#3a2410", light="#8a6a40")
    w.cube([ax - 1, 9, -6], [2, 2, 7], wood)
    w.cube([ax - 1.5, 8.5, -14], [3, 3, 8], wood, inflate=0.1)
    w.cube([ax - 2, 8, -22], [4, 4, 8], wood, inflate=0.2)
    for z in (-7, -13, -21):
        w.cube([ax - 2, 8, z], [4, 4, 1], bronze, inflate=0.3)
    w.cube([ax - 1.5, 11.5, -19], [1, 2, 2], wood, rotation=[20, 0, 0])
    w.cube([ax + 0.5, 6.5, -17], [1, 2, 2], wood, rotation=[-25, 0, 0])
    trail(m, "weapon_r", (ax, 10, -6), (ax, 10, -22))
    m.save()
    return m


# ============================================================================ PEGASUS
def pegasus():
    """The winged horse born of the Gorgon's blood — snow-white, golden-bridled, wings of layered feathers."""
    m = Model("pegasus", 192, 192, px=2, seed=21)
    white = Mat("#f4f2f6", "fur", light="#ffffff", dark="#b8b4c8", noise=0.03)
    belly = Mat("#dcd8e6", "fur", light="#f4f2f6", dark="#a8a4b8", noise=0.03)
    mane = Mat("#e8e0f8", "hair", light="#ffffff", dark="#a898d0")
    hoof = Mat("#d8b05a", "gold", light="#fff0b0", dark="#7a5a18")
    gold = Mat("#e0b850", "gold", light="#fff4c0", dark="#7a5a18")
    feather = Mat("#fbfaff", "cloth", light="#ffffff", dark="#c8c4e0", outline=0.35)
    covert = Mat("#f0eefa", "scale", light="#ffffff", dark="#c0bcd8", noise=0.02)
    feather_glow = Mat("#d8d0ff", "glow", glow=True, glow_alpha=110, light="#ffffff")
    root = m.bone("root", pivot=(0, 0, 0))
    body = m.bone("body", "root", pivot=(0, 15, 0))
    body.cube([-5, 11, -10], [10, 9, 20], white)
    body.cube([-4.5, 10.5, -9], [9, 2, 18], belly, inflate=0.05)       # belly
    body.cube([-4.5, 11, -13], [9, 8, 3], white, inflate=0.2)           # chest
    body.cube([-5, 12, 8], [10, 8, 4], white, inflate=0.25)             # rump
    body.cube([-5, 18, -9], [10, 1, 6], gold, inflate=0.1)              # saddle-cloth band
    body.cube([-5.2, 12, -7], [1, 6, 1], gold, inflate=-0.1)
    body.cube([4.2, 12, -7], [1, 6, 1], gold, inflate=-0.1)
    neck = m.bone("neck", "body", pivot=(0, 17, -11))
    neck.cube([-2.5, 16, -15], [5, 11, 6], white, rotation=[30, 0, 0], pivot=[0, 17, -11])
    neck.cube([-1, 18, -11], [2, 11, 3], mane, rotation=[30, 0, 0], pivot=[0, 17, -11])
    neck.cube([-1.5, 17, -10.5], [1, 9, 2], mane, rotation=[32, 0, 8], pivot=[0, 17, -11], inflate=-0.1)
    neck.cube([0.5, 17, -10.5], [1, 9, 2], mane, rotation=[32, 0, -8], pivot=[0, 17, -11], inflate=-0.1)
    head = m.bone("head", "neck", pivot=(0, 25, -16))
    eye = pixel_art(["..............", "..............", "......ww......", ".....wabw.....", ".....wbbw.....",
                     "......ww......", "..............", "..............", "..............", ".............."],
                    {"a": "#7ab0ff", "b": "#101030", "w": "#c8c4d8"}, glow_keys="a")
    head.cube([-2.5, 22, -23], [5, 5, 7], white, faces={"left": eye, "right": eye})
    head.cube([-2, 21, -27], [4, 4, 5], white,
              faces={"front": pixel_art(["........", "........", ".nn..nn.", "........", "mmmmmmmm", "........", "........", "........"],
                                        {"n": "#3a3448", "m": "#9a90a8"})})
    for x in (-2, 1):
        head.cube([x, 26.5, -18], [1, 3, 1], white, rotation=[-10, 0, 0])   # ears
    head.cube([-1, 25.5, -23.5], [2, 2, 3], mane, inflate=0.05)              # forelock
    head.cube([-0.5, 26, -21], [1, 2, 5], mane)
    # golden bridle (the bridle of Athena in the tale of the tamer)
    head.cube([-2.5, 22.5, -25], [5, 1, 1], gold, inflate=0.12)
    head.cube([-2.5, 26.5, -20], [5, 1, 1], gold, inflate=0.12)
    head.cube([-2.6, 22, -24], [1, 4, 1], gold, inflate=-0.1)
    head.cube([1.6, 22, -24], [1, 4, 1], gold, inflate=-0.1)
    head.cube([-0.5, 23, -25.4], [1, 1, 1], Mat("#8ad0ff", "gem", glow=True, light="#ffffff"))
    for side, sgn in (("r", -1), ("l", 1)):
        for part, z in (("front", -8), ("back", 8)):
            leg = m.bone(f"leg_{part}_{side}", "body", pivot=(sgn * 3.2, 12, z))
            leg.cube([sgn * 3.2 - 1.5, 5, z - 1.5], [3, 7, 3], white)
            low = m.bone(f"shin_{part}_{side}", f"leg_{part}_{side}", pivot=(sgn * 3.2, 5, z))
            low.cube([sgn * 3.2 - 1, 1, z - 1], [2, 4, 2], white)
            low.cube([sgn * 3.2 - 1.5, 1.5, z - 1.5], [3, 1, 3], mane, inflate=0.1)  # feathering
            low.cube([sgn * 3.2 - 1.5, 0, z - 1.5], [3, 1, 3], hoof)
        # ---- wing: shoulder (coverts + secondaries) and hand (primaries), raised in a slight dihedral
        x0 = sgn * 4.5
        wing = m.bone(f"wing_{side}", "body", pivot=(x0, 19.5, -6), rotation=[0, 0, -sgn * 12])
        span = 10
        wing.cube([x0 if sgn > 0 else x0 - span, 19, -8], [span, 1, 6], covert)
        wing.cube([x0 if sgn > 0 else x0 - span, 19.3, -9], [span, 1, 1], feather, inflate=-0.05)  # leading edge
        for i in range(5):
            fx = sgn * (5 + i * 2)
            wing.cube([fx if sgn > 0 else fx - 2, 18.8, -2], [2, 1, 6 + i % 2], feather, inflate=-0.12)
        x1 = sgn * (4.5 + span)
        tip = m.bone(f"wing_tip_{side}", f"wing_{side}", pivot=(x1, 19.5, -6), rotation=[0, 0, -sgn * 8])
        tip.cube([x1 if sgn > 0 else x1 - 8, 19, -8], [8, 1, 5], covert)
        tip.cube([x1 if sgn > 0 else x1 - 8, 19.3, -9], [8, 1, 1], feather, inflate=-0.05)
        for i in range(6):
            px_ = x1 + sgn * (1 + i * 1.6)
            ln = 9 + i * 1.5
            ang = sgn * (6 + i * 11)
            org = [px_ - 1 if sgn > 0 else px_ - 1, 18.9 - i * 0.05, -4]
            tip.cube(org, [2, 1, int(ln)], feather, inflate=-0.12, rotation=[0, ang, 0], pivot=[px_, 19.4, -4])
            if i >= 3:
                tip.cube(org, [2, 1, int(ln)], feather_glow, inflate=-0.3, rotation=[0, ang, 0], pivot=[px_, 19.4, -4])
    tail = m.bone("tail", "body", pivot=(0, 18, 11))
    tail.cube([-1.5, 9, 11], [3, 10, 3], mane, rotation=[-25, 0, 0], pivot=[0, 18, 11])
    tail.cube([-1, 5, 13], [2, 6, 2], mane, rotation=[-10, 0, 0], pivot=[0, 11, 14], inflate=-0.05)
    m.save()
    return m


# ============================================================================ SPARTOI
def spartoi():
    m = humanoid("spartoi", (128, 128), skin="#e8e0c8", slim=True, seed=22)
    bone = Mat("#e8e0c8", "stone", light="#fffaf0", dark="#9a9078", noise=0.06)
    bronze = Mat("#a8783a", "gold", light="#e0b070", dark="#4a2e10")
    red = Mat("#8a1e1e", "cloth", dark="#3a0808")
    skull = pixel_art(["..............", "..............", "..............", "..............", "..............",
                       "..............", "..bbb....bbb..", "..eee....eee..", "..eEe....eEe..", "..eee....eee..",
                       "......dd......", "..............", "...ttttttt....", "...t.t.t.t...."],
                      {"e": "#1a1010", "E": "#c080ff", "b": "#c8c0a8", "d": "#3a2a2a", "t": "#f8f0e0"}, glow_keys="E")
    body_parts(m, bone, bone, bone, bone, bone, bone, bone, bone, face_fn=skull, head_mat=bone)
    for bn in ("arm_r", "arm_l", "forearm_r", "forearm_l", "leg_r", "leg_l", "shin_r", "shin_l"):
        for c in m[bn].cubes:
            c.inflate = -0.55   # bare bones
    ribs = pixel_art(["rrrrrrrrrrrr", "............", "rrrrrrrrrrrr", "............", "rrrrrrrrrrrr", "....rrrr...."],
                     {"r": "#d8d0b8"})
    m["torso"].cubes[1].inflate = -0.6
    m["torso"].cube([-3, 13, -1.2], [6, 3, 2], Mat("#3a3028", "stone", noise=0.1), inflate=-0.3,
                    faces={"front": ribs})
    t = m["torso"]
    t.cube([-3.5, 16, -2], [7, 6, 4], bronze, inflate=0.2)   # bronze cuirass
    t.cube([-3, 13, -1.5], [6, 3, 3], Mat("#5a5040", "stone"), inflate=-0.1)
    m["hips"].cube([-3, 9, -1.5], [6, 3, 3], red, inflate=0.2)
    h = m["head"]
    h.cube([-3.5, 27, -3.5], [7, 3, 7], bronze, inflate=0.25)    # helmet
    h.cube([-3.5, 24, 0], [7, 3, 4], bronze, inflate=0.2)        # neck guard
    h.cube([-0.5, 29, -4], [1, 4, 9], red, inflate=0.1)          # crest
    h.cube([-3.5, 23, -3.7], [1, 4, 1], bronze, inflate=0.15)    # cheek guards
    h.cube([2.5, 23, -3.7], [1, 4, 1], bronze, inflate=0.15)
    h.cube([-0.5, 25, -3.9], [1, 2, 1], bronze, inflate=0.05)    # nasal
    w = m["weapon_r"]
    ax = -m.arm_x
    w.cube([ax - 0.5, 9, -1.5], [1, 2, 1], Mat("#4a2e1a", "leather"))
    w.cube([ax - 0.5, 9.5, -9], [1, 1, 8], Mat("#b8a070", "metal", light="#f0e0b0"), inflate=-0.05)
    w.cube([ax - 1.5, 9.5, -2.5], [3, 1, 1], bronze, inflate=-0.2)
    sh = m["weapon_l"]
    lx = m.arm_x
    sh.cube([lx + 1.0, 6, -4], [1, 8, 8], bronze, faces={"right": emblem("#8a1e1e", "circle", size=0.5),
                                                          "left": emblem("#8a1e1e", "circle", size=0.5)})
    trail(m, "weapon_r", (ax, 10, -2), (ax, 10, -9))
    m.save()
    return m


ALL = {"arthur": arthur, "cu_chulainn": cu, "gilgamesh": gilgamesh, "medusa": medusa, "medea": medea,
       "kojiro": kojiro, "heracles": heracles, "pegasus": pegasus, "spartoi": spartoi}

if __name__ == "__main__":
    names = sys.argv[1:] or list(ALL)
    for n in names:
        m = ALL[n]()
        cubes = sum(len(b.cubes) for b in m.bones)
        print(f"{n}: {len(m.bones)} bones, {cubes} cubes")
