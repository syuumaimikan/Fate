"""Fate/strange Fake heroic spirits (phase 2) + heroic phantoms — original designs drawn from myth and history.

Same conventions as fsn_models.py: bedrock units (16 = 1 block), front = -Z, entity's right = -X.
Run: python tools/sf_models.py [name ...]
"""
import math
import random
import sys

import numpy as np

from modeler import Model, Mat, pixel_art, stripe, combine, emblem, hexc
import fsn_models as F
from fsn_models import humanoid, body_parts, face, trail


# ============================================================================ painters
def cracks(color, seed, n=3, glow_a=230, step=1.0):
    """wandering, branching glow cracks (kiln fissures in living clay)."""
    col = hexc(color)

    def fn(rgb, alpha, glow, x0, y0, pw, ph, P):
        rnd = random.Random(seed * 7919 + x0 * 31 + y0 * 17)
        for k in range(n):
            x, y = rnd.uniform(0, pw), rnd.uniform(0, ph)
            ang = rnd.uniform(0, math.tau)
            steps = int(rnd.uniform(0.5, 1.1) * max(pw, ph))
            for _ in range(steps):
                ix, iy = int(x), int(y)
                if 0 <= ix < pw and 0 <= iy < ph:
                    rgb[y0 + iy, x0 + ix] = col
                    glow[y0 + iy, x0 + ix, :3] = col
                    glow[y0 + iy, x0 + ix, 3] = glow_a
                ang += rnd.uniform(-0.7, 0.7)
                x += math.cos(ang) * step
                y += math.sin(ang) * step
                if rnd.random() < 0.05:
                    ang += rnd.choice((-1.2, 1.2))
    return fn


def bands(color, every=3, width=1, offset=0, glow=False):
    """horizontal wrap bands (reed bindings, straps)."""
    col = hexc(color)

    def fn(rgb, alpha, gl, x0, y0, pw, ph, P):
        for yy in range(ph):
            if (yy + offset) % (every * P) < width * P // 2 + 1:
                rgb[y0 + yy, x0:x0 + pw] = col * (0.85 + 0.15 * ((yy // P) % 2))
                if glow:
                    gl[y0 + yy, x0:x0 + pw, :3] = col
                    gl[y0 + yy, x0:x0 + pw, 3] = 200
    return fn


def mail(color="#9aa0aa", dark="#4a4e58"):
    """chain-mail rings."""
    c, d = hexc(color), hexc(dark)

    def fn(rgb, alpha, gl, x0, y0, pw, ph, P):
        for yy in range(ph):
            for xx in range(pw):
                on = ((xx + (yy // 2) % 2) % 2 == 0)
                rgb[y0 + yy, x0 + xx] = c if on else d
    return fn


def lions(n=3, w=None, h=None, bg="#b01820", fg="#ffcc3a"):
    """the royal arms: lions passant guardant in gold, stacked (scaled to whatever face it paints)."""
    lion = ["bggbbbbbbbbbgbbb", "ggggggggggggbgbb", "bgggggggggggggbb", "bbgbgbbbbbgbgbbb"]
    rows = ["b" * 16]
    for i in range(n):
        rows += lion + ["b" * 16]
    return pixel_art(rows, {"b": bg, "g": fg}, glow_keys="")


# ============================================================================ ENKIDU (Lancer)
def enkidu():
    """The wild man shaped from clay: kiln-cracked skin glowing gold, a mane of steppe grass, horned crown of the gods."""
    m = humanoid("enkidu", (160, 160), skin="#c4946a", slim=True, seed=31)
    GOLD = "#ffc848"
    clay = Mat("#c4946a", "skin", outline=0.12, noise=0.04, dark="#8a5a3a", light="#e8b88a")
    hair = Mat("#55602e", "hair", light="#8a9a4a", dark="#262e10")
    fur = Mat("#6a4a2c", "fur", light="#9a7448", dark="#3a2410")
    pale = Mat("#d8c8a0", "fur", light="#f4e8c4", dark="#9a8a62")
    reed = Mat("#b8a05a", "leather", light="#e0c880", dark="#6a5a2a", outline=0.15)
    gold = Mat("#e0b040", "gold", light="#fff0a0", dark="#7a5214")
    jade = Mat("#40d8a0", "gem", glow=True, light="#c0ffe8")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhh.hhhhhh.hhh", "hh...h..h...hh", "h............h", "h............h"]
    f = face("#c4946a", "#f0b830", white="#fff4d8", brow="#2e3414", fringe=fringe, hair="#55602e",
             marks=[(1, 10, "g"), (2, 11, "g"), (12, 9, "g"), (12, 10, "g")], eye_glow=True, mouth="#8a4a38")
    body_parts(m, clay, clay, fur, clay, clay, clay, clay, clay, face_fn=f)
    t = m["torso"]
    # living clay: glowing kiln cracks over chest, arms and legs
    t.cube([-3.5, 13, -2], [7, 9, 4], clay, inflate=0.02,
           faces={"front": cracks(GOLD, 1, 3), "back": cracks(GOLD, 2, 3), "right": cracks(GOLD, 3, 1), "left": cracks(GOLD, 4, 1)})
    # fur mantle slung over the left shoulder, knotted across the chest
    t.cube([-3.6, 15.5, -2.5], [8, 2, 5], fur, inflate=-0.05, rotation=[0, 0, -32], pivot=[0, 18, 0])
    t.cube([0.5, 19.5, -2.6], [4, 3, 5], fur, inflate=0.12)
    t.cube([-1, 17, -2.9], [2, 2, 1], gold, inflate=0.05)   # gold clasp
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        aw = m.aw
        m[f"arm_{side}"].cube([ax - aw / 2, 16, -aw / 2], [aw, 6, aw], clay, inflate=0.02,
                              faces={k: cracks(GOLD, 10 + sgn, 1) for k in ("front", "right", "left", "back")})
        fa = m[f"forearm_{side}"]
        fa.cube([ax - aw / 2, 11, -aw / 2], [aw, 4, aw], reed, inflate=0.16,
                faces={k: bands("#7a6430", 2) for k in ("front", "right", "left", "back")})
        fa.cube([ax - aw / 2, 14.6, -aw / 2], [aw, 1, aw], gold, inflate=0.2)
        lx = sgn * 2 - 1.5
        m[f"leg_{side}"].cube([lx, 6, -1.5], [3, 6, 3], clay, inflate=0.02,
                              faces={k: cracks(GOLD, 20 + sgn, 1) for k in ("front", "right", "left", "back")})
        sh = m[f"shin_{side}"]
        sh.cube([lx, 2, -1.5], [3, 4, 3], reed, inflate=0.14, faces={k: bands("#7a6430", 2) for k in ("front", "right", "left", "back")})
        sh.cube([lx, 0, -2], [3, 1, 1], clay, inflate=0.05)   # bare toes
    m["arm_l"].cube([m.arm_x - 2, 19, -2], [4, 3, 4], fur, inflate=0.1)   # mantle over the shoulder
    # loin wrap of fur with a pale pelt tail
    m["hips"].cube([-3.5, 10.5, -2], [7, 2, 4], fur, inflate=0.22)
    m["hips"].cube([-3.5, 11.6, -2], [7, 1, 4], gold, inflate=0.3)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -2))
    sf.cube([-3, 6, -2.5], [3, 5, 1], fur, inflate=-0.1, rotation=[0, 0, 4])
    sf.cube([0, 7, -2.5], [3, 4, 1], pale, inflate=-0.1, rotation=[0, 0, -5])
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 2))
    sb.cube([-3.5, 5, 1.5], [7, 6, 1], fur, inflate=-0.1)
    # mane: wild grass-green hair falling past the waist
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair)
    h.cube([-4.2, 23, -1], [8, 6, 5], hair, inflate=0.05)
    h.cube([-4.4, 20, -3.5], [1, 9, 3], hair)
    h.cube([3.4, 20, -3.5], [1, 9, 3], hair)
    hl = m.bone("hair_long", "head", pivot=(0, 27, 3.6))
    hl.cube([-4, 11, 3.2], [8, 16, 1], hair, inflate=0.1)
    hl.cube([-3, 8, 3.4], [2, 4, 1], hair, inflate=-0.05, rotation=[0, 0, 8])
    hl.cube([1, 9, 3.4], [2, 3, 1], hair, inflate=-0.05, rotation=[0, 0, -8])
    # horned crown of divinity: a gold band with three tiers of horns sweeping forward
    h.cube([-4, 28.5, -4], [8, 1, 8], gold, inflate=0.28)
    for tier, y in enumerate((29.5, 30.6, 31.7)):
        for sgn in (-1, 1):
            x = sgn * (3.6 - tier * 0.5)
            h.cube([x - 0.5, y, -3], [1, 1, 3], gold, inflate=-0.1, rotation=[-28, sgn * 12, 0], pivot=[x, y, 0])
    h.cube([-0.5, 29.2, -4.6], [1, 1, 1], jade, inflate=0.05)
    # ---- the clay spear: hardened earth with a leaf blade of fired gold, held in the right hand
    w = m["weapon_r"]
    ax = -m.arm_x
    shaft = Mat("#7a5a3a", "stone", light="#a8845a", dark="#3a2814", noise=0.08)
    w.cube([ax - 0.5, 9.5, -20], [1, 1, 32], shaft, inflate=-0.02,
           faces={k: cracks(GOLD, 40, 2) for k in ("right", "left", "up", "down")})
    blade = Mat("#f0c050", "gold", glow=True, glow_alpha=170, light="#fff6c0", dark="#8a5a14")
    w.cube([ax - 0.5, 9.5, -27], [1, 1, 7], blade, inflate=0.04)
    w.cube([ax - 1.5, 9.5, -25], [3, 1, 3], blade, inflate=-0.12)
    w.cube([ax - 1.0, 9.5, -23], [2, 1, 1], blade, inflate=-0.1)
    w.cube([ax - 0.5, 9.5, -20.5], [1, 1, 1], jade, inflate=0.15)
    w.cube([ax - 0.5, 9.5, 11], [1, 1, 2], gold, inflate=0.06)
    trail(m, "weapon_r", (ax, 10, -18), (ax, 10, -27))
    m.save()
    return m


# ============================================================================ RICHARD (Saber)
def richard():
    """The Lionheart: crusader king in mail and the red surcoat of three golden lions, a crown over his mail coif."""
    m = humanoid("richard", (176, 176), skin="#efcdb0", seed=32)
    F.beard_col_holder[0] = "#b8642a"
    mailm = Mat("#9aa0aa", "metal", light="#d8dce4", dark="#4a4e58", noise=0.06)
    red = Mat("#b01820", "cloth", trim="#ffcc3a", trim_w=1, dark="#5a080c")
    red_plain = Mat("#a8161e", "cloth", dark="#50060a")
    gold = Mat("#f0c040", "gold", light="#fff4b0", dark="#7a5210")
    leather = Mat("#4a2e1c", "leather", dark="#24140a")
    steel = Mat("#d8dce4", "metal", light="#ffffff", dark="#6a7080", outline=0.15)
    cape_m = Mat("#7a1018", "cloth", trim="#f0e8d8", trim_w=2, dark="#38040a")
    ermine = Mat("#f0ece4", "fur", light="#ffffff", dark="#b8b0a0")
    fringe = ["..............", "..............", "..............", ".............."]
    beard = ["..............", "h............h", "hh....mm....hh", "hhhhh....hhhhh", ".hhhhhhhhhhhh."]
    f = face("#efcdb0", "#4a78b8", brow="#a8582a", hair="#c8783a", beard=beard, mouth="#9a5040")
    mail_faces = {k: mail() for k in ("front", "right", "left", "back")}
    body_parts(m, mailm, mailm, leather, mailm, mailm, mailm, mailm, mailm, boot=leather, face_fn=f)
    for side in ("r", "l"):
        for bn in (f"arm_{side}", f"forearm_{side}", f"leg_{side}", f"shin_{side}"):
            for c in m[bn].cubes:
                c.faces = dict(mail_faces)
    t = m["torso"]
    # red surcoat bearing three lions passant guardant, belted in gold
    t.cube([-4, 13, -2.5], [8, 9, 5], red_plain, inflate=0.18,
           faces={"front": lions(3, 16, 18), "back": lions(3, 16, 18)})
    t.cube([-4, 13.5, -2.5], [8, 1, 5], gold, inflate=0.3)
    t.cube([-0.5, 13.3, -3.1], [1, 1, 1], Mat("#e83030", "gem", glow=True), inflate=0.05)
    sf = m.bone("skirt_f", "hips", pivot=(0, 12, -2.4))
    sf.cube([-4, 5, -2.9], [8, 7, 1], red, inflate=0.08)
    sb = m.bone("skirt_b", "hips", pivot=(0, 12, 2.4))
    sb.cube([-4, 5, 1.9], [8, 7, 1], red, inflate=0.08)
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"arm_{side}"].cube([ax - 2, 19.5, -2], [4, 3, 4], steel, inflate=-0.05)    # rounded pauldron
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 3, 3], leather, inflate=0.2)  # gauntlet cuff
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 3, -2], [3, 3, 1], steel, inflate=0.1)  # knee cop
    # mail coif framing the face, crown above it
    h = m["head"]
    coif = Mat("#9aa0aa", "metal", light="#d8dce4", dark="#4a4e58")
    h.cube([-4, 23, -0.5], [8, 8, 4.5], coif, inflate=0.18, faces={k: mail() for k in ("right", "left", "back", "up")})
    h.cube([-4, 29.5, -4], [8, 1, 4], coif, inflate=0.18, faces={"up": mail(), "front": mail()})
    h.cube([-4.2, 23, -4], [1, 7, 4], coif, inflate=0.1, faces={"right": mail(), "left": mail()})
    h.cube([3.2, 23, -4], [1, 7, 4], coif, inflate=0.1, faces={"right": mail(), "left": mail()})
    h.cube([-3, 21.5, -2], [6, 2, 5], coif, inflate=0.15, faces={k: mail() for k in ("front", "right", "left", "back")})  # aventail
    h.cube([-4, 30.2, -4], [8, 1, 8], gold, inflate=0.32)   # crown band
    for (x, z) in ((-3.5, -4.3), (-0.5, -4.6), (2.5, -4.3), (-4.6, -0.5), (3.6, -0.5)):
        h.cube([x, 31, z], [1, 2, 1], gold, inflate=-0.05)
        h.cube([x, 32.2, z], [1, 1, 1], gold, inflate=0.1)
    h.cube([-0.5, 30.6, -4.7], [1, 1, 1], Mat("#e83030", "gem", glow=True), inflate=0.05)
    # royal cape, ermine-trimmed
    cape = m.bone("cape", "torso", pivot=(0, 22, 2.6))
    cape.cube([-4.5, 5, 2.6], [9, 17, 1], cape_m, inflate=-0.15)
    cape.cube([-4.5, 20, 2.2], [9, 2, 2], ermine, inflate=0.05)
    # ---- the king's longsword: cruciform gold hilt, broad fullered blade
    w = m["weapon_r"]
    ax = -m.arm_x
    w.cube([ax - 0.5, 9, -2.5], [1, 2, 4], leather, inflate=-0.05)             # grip
    w.cube([ax - 0.5, 9.2, 1.5], [1, 1, 1], gold, inflate=0.2)                 # pommel
    w.cube([ax - 2.5, 9.5, -3.5], [5, 1, 1], gold, inflate=-0.05)              # crossguard
    w.cube([ax - 0.5, 9.5, -19], [1, 1, 15], steel, inflate=0.0,
           faces={"up": stripe("#6a7080", 0.45, 1, vertical=True), "down": stripe("#6a7080", 0.45, 1, vertical=True)})
    w.cube([ax - 0.5, 9.5, -19], [1, 1, 15], Mat("#ffe8a0", "glow", glow=True, glow_alpha=120, glow_only=True), inflate=0.08)
    w.cube([ax - 0.5, 9.5, -20], [1, 1, 1], steel, inflate=-0.2)               # point
    trail(m, "weapon_r", (ax, 10, -5), (ax, 10, -20))
    # heater shield of the three lions, gripped at its centre: it faces the foe whenever the forearm points forward
    # (face normal = hand-local -Y; its top edge is hand-local -Z)
    s = m["weapon_l"]
    lx = m.arm_x
    shield = Mat("#b01820", "cloth", dark="#5a080c")
    sy = 7.4
    s.cube([lx - 4, sy, -5], [8, 1, 7], shield, faces={"down": lions(3, 16, 14), "up": lions(3, 16, 14)})
    s.cube([lx - 3, sy, 2], [6, 1, 2], shield, inflate=-0.02)
    s.cube([lx - 2, sy, 4], [4, 1, 1.5], shield, inflate=-0.04)
    s.cube([lx - 1, sy, 5.5], [2, 1, 1], shield, inflate=-0.06)
    for x in (lx - 4.3, lx + 3.3):
        s.cube([x, sy - 0.1, -5.2], [1, 1.2, 7.4], gold, inflate=-0.2)
    s.cube([lx - 4.3, sy - 0.1, -5.6], [8.6, 1.2, 1], gold, inflate=-0.2)
    s.cube([lx - 0.5, sy - 0.3, -1.6], [1, 1, 1], gold, inflate=0.05)   # boss
    m.save()
    return m


# ============================================================================ HORSE (for phantom riders)
def horse(m, coat, mane, hoof, cloth=None, trim=None, armor=None):
    root = m.bone("root", pivot=(0, 0, 0))
    body = m.bone("body", "root", pivot=(0, 15, 0))
    body.cube([-5, 11, -10], [10, 9, 20], coat)
    body.cube([-4.5, 10.5, -9], [9, 2, 18], coat, inflate=0.05)
    body.cube([-4.5, 11, -13], [9, 8, 3], coat, inflate=0.2)
    body.cube([-5, 12, 8], [10, 8, 4], coat, inflate=0.25)
    if cloth is not None:
        # caparison: a long trapper over the body, falling to the knees
        body.cube([-5.5, 7, -11], [11, 13, 22], cloth, inflate=0.15, hide=["up"])
        body.cube([-5.5, 19.5, -9], [11, 1, 14], trim or cloth, inflate=0.2)
    neck = m.bone("neck", "body", pivot=(0, 17, -11))
    neck.cube([-2.5, 16, -15], [5, 11, 6], coat, rotation=[30, 0, 0], pivot=[0, 17, -11])
    neck.cube([-1, 18, -11], [2, 11, 3], mane, rotation=[30, 0, 0], pivot=[0, 17, -11])
    if armor is not None:
        neck.cube([-2.5, 18, -15.5], [5, 9, 2], armor, rotation=[30, 0, 0], pivot=[0, 17, -11], inflate=0.25)  # crinet
    head = m.bone("head", "neck", pivot=(0, 25, -16))
    head.cube([-2.5, 22, -23], [5, 5, 7], coat)
    head.cube([-2, 21, -27], [4, 4, 5], coat)
    if armor is not None:
        head.cube([-2.5, 22.5, -27.2], [5, 4, 9], armor, inflate=0.15, hide=["down"])   # chanfron
        head.cube([-0.5, 26.4, -24], [1, 3, 1], armor, rotation=[-30, 0, 0])            # spike
    for x in (-2, 1):
        head.cube([x, 26.5, -18], [1, 3, 1], coat, rotation=[-10, 0, 0])
    head.cube([-1, 25.5, -23.5], [2, 2, 3], mane, inflate=0.05)
    for side, sgn in (("r", -1), ("l", 1)):
        for part, z in (("front", -8), ("back", 8)):
            leg = m.bone(f"leg_{part}_{side}", "body", pivot=(sgn * 3.2, 12, z))
            leg.cube([sgn * 3.2 - 1.5, 5, z - 1.5], [3, 7, 3], coat)
            low = m.bone(f"shin_{part}_{side}", f"leg_{part}_{side}", pivot=(sgn * 3.2, 5, z))
            low.cube([sgn * 3.2 - 1, 1, z - 1], [2, 4, 2], coat)
            low.cube([sgn * 3.2 - 1.5, 1.5, z - 1.5], [3, 1, 3], mane, inflate=0.1)
            low.cube([sgn * 3.2 - 1.5, 0, z - 1.5], [3, 1, 3], hoof)
    tail = m.bone("tail", "body", pivot=(0, 18, 11))
    tail.cube([-1.5, 9, 11], [3, 10, 3], mane, rotation=[-25, 0, 0], pivot=[0, 18, 11])
    tail.cube([-1, 5, 13], [2, 6, 2], mane, rotation=[-10, 0, 0], pivot=[0, 11, 14], inflate=-0.05)
    return body


def rider(m, body, torso_m, arm_m, leg_m, head_fn, y=20.0):
    """seated rider bones: rider (hips on the saddle), rider_torso, rider_head, rider_arm_r/l (+weapon bones)."""
    r = m.bone("rider", "body", pivot=(0, y, -1))
    r.cube([-3.5, y, -3], [7, 2, 5], leg_m)
    for sgn in (-1, 1):
        r.cube([sgn * 4.5 - 1.5, y - 6, -4], [3, 3, 6], leg_m, rotation=[0, 0, 0])      # thigh along the flank
        r.cube([sgn * 5 - 1.5, y - 11, -2.5], [3, 6, 3], leg_m)                          # shin hanging down
    tor = m.bone("rider_torso", "rider", pivot=(0, y + 2, -1))
    tor.cube([-4, y + 2, -3], [8, 8, 5], torso_m)
    hd = m.bone("rider_head", "rider_torso", pivot=(0, y + 10, -1))
    head_fn(hd, y + 10)
    for side, sgn in (("r", -1), ("l", 1)):
        a = m.bone(f"rider_arm_{side}", "rider_torso", pivot=(sgn * 5.5, y + 9, -1))
        a.cube([sgn * 5.5 - 1.5, y + 1, -2.5], [3, 9, 3], arm_m)
        m.bone(f"rider_weapon_{side}", f"rider_arm_{side}", pivot=(sgn * 5.5, y + 1.5, -1))
    return r


def phantom_knight():
    """A knight of the Lionheart's host: barded warhorse, great helm, couched lance and lion shield."""
    m = Model("phantom_knight", 192, 192, px=2, seed=41)
    coat = Mat("#e8e4dc", "fur", light="#ffffff", dark="#a8a498")
    mane = Mat("#c8c0b0", "hair", light="#ffffff", dark="#8a8070")
    hoof = Mat("#8a8a90", "metal")
    cloth = Mat("#c01c24", "cloth", trim="#ffcc3a", trim_w=2, dark="#60080c")
    steel = Mat("#d8dce4", "metal", light="#ffffff", dark="#6a7080")
    gold = Mat("#f0c040", "gold", light="#fff4b0", dark="#7a5210")
    body = horse(m, coat, mane, hoof, cloth=cloth, trim=gold, armor=steel)
    body.cubes[4].faces = {"right": lions(2, 44, 26), "left": lions(2, 44, 26)}

    def helm(hd, y):
        hd.cube([-3, y, -4], [6, 7, 6], steel, faces={"front": pixel_art(["............", "............", "............",
                                                                             "............", "xxxxxxxxxxxx", "............",
                                                                             "......xx....", "......xx....", "............",
                                                                             "............", "............", "............",
                                                                             "............", ".............."[:12]],
                                                                            {"x": "#1a1c22"})})
        hd.cube([-0.5, y + 7, -3], [1, 2, 5], Mat("#c01c24", "cloth"), inflate=0.1)   # crest
        hd.cube([-3, y + 6, -4], [6, 1, 6], gold, inflate=0.12)
    rider(m, body, Mat("#c01c24", "cloth", trim="#ffcc3a"), steel, steel, helm)
    lance = m["rider_weapon_r"]
    lance.cube([-6, 21, -30], [1, 1, 36], Mat("#f0ece4", "wood", light="#ffffff"), inflate=0.1)
    lance.cube([-6.5, 20.5, -8], [2, 2, 3], steel, inflate=0.1)       # vamplate
    lance.cube([-6, 21, -33], [1, 1, 3], steel, inflate=-0.05)
    lance.cube([-6.2, 22, -29], [1, 3, 5], cloth, inflate=-0.2)       # pennon
    sh = m["rider_weapon_l"]
    sh.cube([6.5, 18, -5], [1, 7, 6], Mat("#c01c24", "cloth"), faces={"left": lions(3, 12, 14), "right": lions(3, 12, 14)})
    m.save()
    return m


def phantom_wraith():
    """One of the dead who ride behind the Pale Rider: a starved grey horse, a rider in a rotted shroud with a rusted spear."""
    m = Model("phantom_wraith", 192, 192, px=2, seed=45)
    coat = Mat("#8a9480", "fur", light="#b8c2ae", dark="#3a4234", noise=0.1)
    mane = Mat("#c8ffd0", "glow", glow=True, glow_alpha=120, light="#ffffff")
    hoof = Mat("#2a2a26", "stone")
    rag = Mat("#4a5048", "cloth", dark="#1a1e18", light="#6a7266")
    body = horse(m, coat, mane, hoof)
    body.cubes[0].faces = {"right": bands("#4a5244", 2, 1), "left": bands("#4a5244", 2, 1)}
    body.cube([-5.4, 13, -6], [10.8, 6, 9], rag, inflate=0.1, hide=["up"])
    bone = Mat("#d8d4c4", "bone", light="#ffffff", dark="#7a7666")

    def skull(hd, y):
        face_ = pixel_art(["bbbbbb", "bbbbbb", "bEbbEb", "bbbbbb", "bb.bbb", "btttbb"], {"b": "#d8d4c4", "E": "#a8ffb8", "t": "#3a3628"},
                          glow_keys="E")
        hd.cube([-2.5, y, -3.5], [5, 6, 5], bone, faces={"front": face_})
        hd.cube([-3.3, y - 0.5, -3.6], [6.6, 7.5, 6.6], rag, inflate=0.1, hide=["front", "down"])
    rider(m, body, rag, rag, rag, skull)
    spear = m["rider_weapon_r"]
    spear.cube([-6, 21, -26], [1, 1, 32], Mat("#3a3026", "wood", dark="#16120c"), inflate=0.05)
    spear.cube([-6.3, 20.7, -30], [1.6, 1.6, 4], Mat("#7a5a3a", "metal", light="#a8845a", dark="#3a2a1a"), inflate=-0.1)
    spear.cube([-6.2, 22, -25], [1, 4, 4], rag, inflate=-0.25)                          # tattered pennon
    m.save()
    return m


def phantom_lion():
    """A lion of the steppe, called to the wild man's side."""
    m = Model("phantom_lion", 128, 128, px=2, seed=42)
    coat = Mat("#d8a858", "fur", light="#f4d090", dark="#8a6024")
    mane = Mat("#8a5222", "fur", light="#c07a3a", dark="#3a1c08")
    pale = Mat("#f0dcb0", "fur", light="#fff4d8", dark="#b09a6a")
    root = m.bone("root", pivot=(0, 0, 0))
    body = m.bone("body", "root", pivot=(0, 10, 0))
    body.cube([-3.5, 7, -8], [7, 7, 16], coat)
    body.cube([-3, 6.5, -7], [6, 2, 14], pale, inflate=-0.05)
    body.cube([-4.5, 7, -10], [9, 9, 5], mane, inflate=0.2)            # mane over the shoulders
    head = m.bone("head", "body", pivot=(0, 13, -10))
    eyes = pixel_art(["..........", "..........", ".ee....ee.", ".eE....Ee.", "..........", "...nnnn...", "....nn....",
                      "..mmmmmm..", "..........", ".........."], {"e": "#1a1008", "E": "#ffd040", "n": "#3a2010", "m": "#6a3a18"},
                     glow_keys="E")
    head.cube([-3, 10, -15], [6, 6, 5], coat, faces={"front": eyes})
    head.cube([-2, 10, -17], [4, 3, 2], pale)
    head.cube([-4.5, 9, -13], [9, 9, 4], mane, inflate=0.3)
    for x in (-3, 2):
        head.cube([x, 16, -13], [1, 1, 1], coat)
    for side, sgn in (("r", -1), ("l", 1)):
        for part, z in (("front", -6), ("back", 6)):
            leg = m.bone(f"leg_{part}_{side}", "body", pivot=(sgn * 2.4, 8, z))
            leg.cube([sgn * 2.4 - 1.5, 3, z - 1.5], [3, 5, 3], coat)
            low = m.bone(f"shin_{part}_{side}", f"leg_{part}_{side}", pivot=(sgn * 2.4, 3, z))
            low.cube([sgn * 2.4 - 1, 0, z - 1.5], [2, 3, 3], coat)
    tail = m.bone("tail", "body", pivot=(0, 13, 8))
    tail.cube([-0.5, 12.5, 8], [1, 1, 10], coat, rotation=[30, 0, 0], pivot=[0, 13, 8])
    tail.cube([-1, 12, 16.5], [2, 2, 2], mane, rotation=[30, 0, 0], pivot=[0, 13, 8])
    m.save()
    return m

# ============================================================================ ALCIDES (Archer)
def scales(color, dark, glow=False):
    """overlapping serpent scales (hydra hide)."""
    c, d = hexc(color), hexc(dark)

    def fn(rgb, alpha, gl, x0, y0, pw, ph, P):
        for yy in range(ph):
            for xx in range(pw):
                u = (xx + (yy // 3) % 2 * 2) % 4
                v = yy % 3
                edge = v == 2 or (u == 0 and v > 0)
                rgb[y0 + yy, x0 + xx] = d if edge else c
                if glow and edge:
                    gl[y0 + yy, x0 + xx, :3] = c
                    gl[y0 + yy, x0 + xx, 3] = 120
    return fn


def alcides():
    """The hero under his birth name, divinity cast away: ash-dark skin threaded with hydra venom, a lion pelt
    blackened by poison, and the great bow whose arrows are dipped in the Lernaean blood."""
    m = humanoid("alcides", (192, 192), skin="#6a5248", broad=True, seed=51)
    F.beard_col_holder[0] = "#141014"
    VEN = "#b050ff"
    sk = m.skin
    hair = Mat("#18141c", "hair", light="#3a3044", dark="#08060a")
    pelt = Mat("#2a2230", "fur", light="#4a3e58", dark="#0e0a12")
    mane = Mat("#140e1a", "fur", light="#2e2238", dark="#060408")
    bronze = Mat("#5a4a3a", "metal", light="#8a7a62", dark="#2a2018", noise=0.08)
    wrap = Mat("#8a8078", "cloth", light="#b0a89e", dark="#4a443e")
    venom = Mat("#b050ff", "glow", glow=True, light="#f0c8ff")
    vein_fn = cracks(VEN, 5, 2, 200, 1.0)
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhh.hhhh.hh.hh", "h.h.......h..h", ".............."]
    beard = ["..............", "h............h", "hh....mm....hh", ".hhhhhhhhhhhh."]
    f = face("#6a5248", "#ff3040", white="#3a1018", brow="#0a0608", fringe=fringe, hair="#18141c", beard=beard,
             mouth="#3a1a1a", eye_glow=True)
    body_parts(m, sk, sk, bronze, sk, wrap, sk, sk, wrap, boot=bronze, face_fn=combine(f, pixel_art(
        ["." * 14] * 9 + [".v..........v.", "..v........v..", "." * 14, "." * 14, "." * 14], {"v": VEN}, glow_keys="v")),
        chest_size=(9, 6))
    t = m["torso"]
    t.cube([-4.5, 13, -3], [9, 9, 6], sk, inflate=0.02, faces={"front": vein_fn, "back": cracks(VEN, 6, 2, 200)})
    # a bronze breastplate over the left breast only, held by a strap across the chest
    t.cube([0.5, 17, -3.4], [4, 5, 1], bronze, inflate=0.1)
    t.cube([-4.5, 14, -3.3], [9, 1, 1], Mat("#2a1e16", "leather"), inflate=0.15, rotation=[0, 0, 38], pivot=[0, 17.5, -3])
    # the black lion: pelt hood with violet-lit eyes, cape of the hide down the back
    h = m["head"]
    h.cube([-4, 28, -4], [8, 2, 8], hair)
    h.cube([-4.2, 22, 0], [8, 7, 4], hair, inflate=0.1)
    hl = m.bone("hair_long", "head", pivot=(0, 25, 3.8))
    hl.cube([-2, 13, 3.5], [4, 12, 1], hair, inflate=0.05)
    hl.cube([-1, 11, 3.6], [2, 2, 1], Mat("#7a6a50", "gold"), inflate=0.1)
    hood = m.bone("lion_head", "head", pivot=(0, 28, 0))
    hood.cube([-4.5, 27, -5], [9, 5, 9], pelt, inflate=0.22,
              faces={"front": pixel_art(["ffffffffffffffffff", "fffddffffffffddfff", "ffdEEdffffffdEEdff", "ffdEedffffffdeEdff",
                                         "fffddffffffffddfff", "ffffffffffffffffff", "fffffvffffffvfffff", "ffffffvffffvffffff",
                                         "ffffffffffffffffff", "ffffffffffffffffff"],
                                        {"f": "#2a2230", "d": "#0e0a12", "E": VEN, "e": "#140818", "v": VEN},
                                        glow_keys="Ev")})
    hood.cube([-5.5, 21, -3], [11, 11, 8], mane, inflate=0.12)
    hood.cube([-2.5, 27.5, -8], [5, 3, 3], pelt, inflate=0.05,
              faces={"front": pixel_art(["..nnnnnn..", "...nnnn...", "....nn....", "mmmmmmmmmm", "t.t....t.t", "t.t....t.t"],
                                        {"n": "#060408", "m": "#3a1030", "t": "#e8dcf0"})})
    for x in (-2, 1):
        hood.cube([x, 26, -7.8], [1, 2, 1], Mat("#e8dcf0", "bone", light="#ffffff"), inflate=-0.25)
    for x in (-4.5, 2.5):
        hood.cube([x, 31.5, -3], [2, 2, 1], pelt, inflate=-0.05)
    t.cube([-3, 19.5, -3.7], [6, 2, 1], pelt, inflate=0.2)    # knotted paws
    cape = m.bone("cape", "torso", pivot=(0, 22, 3.2))
    cape.cube([-5, 4, 3.2], [10, 18, 1], pelt, inflate=-0.1, faces={"back": cracks(VEN, 9, 2, 140)})
    cape.cube([-4, 2, 3.4], [3, 2, 1], pelt, inflate=-0.2)
    cape.cube([1, 2, 3.4], [3, 2, 1], pelt, inflate=-0.2)
    # quiver of hydra-hide across the back, fletchings glowing with venom
    q = m.bone("quiver", "torso", pivot=(1, 18, 4))
    q.cube([0, 11, 3.8], [3, 9, 3], Mat("#3a2c3e", "scale"), rotation=[0, 0, -18], pivot=[1.5, 15, 5],
           faces={k: scales("#4a3a50", "#1e1424") for k in ("right", "left", "back", "front")})
    for i, (x, z) in enumerate(((0.4, 4.4), (1.4, 5.2), (2.2, 4.4))):
        q.cube([x, 20, z], [1, 3, 1], venom, inflate=-0.15, rotation=[0, 0, -18], pivot=[1.5, 15, 5])
    # war kilt of bronze-studded straps
    m["hips"].cube([-4.5, 10, -2.5], [9, 2, 5], bronze, inflate=0.25)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11, -2.6))
    sf.cube([-4, 5, -3.1], [8, 6, 1], Mat("#241a20", "leather", trim="#5a4a3a"), inflate=-0.1)
    sb = m.bone("skirt_b", "hips", pivot=(0, 11, 2.6))
    sb.cube([-4, 5, 2.1], [8, 6, 1], Mat("#241a20", "leather"), inflate=-0.1)
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"arm_{side}"].cube([ax - 1.5, 16, -1.5], [3, 6, 3], sk, inflate=0.4,
                              faces={k: cracks(VEN, 30 + sgn, 1, 180) for k in ("front", "right", "left", "back")})
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 4, 3], wrap, inflate=0.32, faces={k: bands("#4a443e", 2) for k in ("front", "right", "left", "back")})
        m[f"leg_{side}"].cube([sgn * 2 - 1.5, 6, -1.5], [3, 6, 3], sk, inflate=0.28)
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 1, -2], [3, 4, 1], bronze, inflate=0.25)   # greave
    m["arm_r"].cube([-m.arm_x - 2, 19.5, -2], [4, 3, 4], bronze, inflate=0.05)   # drawing-arm pauldron
    # ---- the great bow: black horn and hydra hide, string of venom-lit sinew (limbs along Z, string toward the archer)
    w = m["weapon_l"]
    lx = m.arm_x
    horn = Mat("#1e1822", "wood", light="#3e3448", dark="#08060a", outline=0.18)
    w.cube([lx - 0.6, 8.6, -1.5], [1.2, 2.4, 3], Mat("#4a3a50", "leather"), inflate=0.1,
           faces={k: scales("#4a3a50", "#1e1424") for k in ("right", "left", "up", "down")})
    for sgn in (-1, 1):
        for (z0, z1, y) in ((1.5, 6, 9.4), (6, 10, 10.2), (10, 13, 11.2), (13, 15, 12.4)):
            za, zb = (z0, z1) if sgn > 0 else (-z1, -z0)
            w.cube([lx - 0.5, y, za], [1, 1, zb - za], horn, inflate=0.05 if z0 < 10 else -0.05,
                   faces={k: scales("#2e2436", "#0c080e") for k in ("right", "left")})
        tz = 15 if sgn > 0 else -16
        w.cube([lx - 0.5, 12.6, tz], [1, 1.6, 1], Mat("#d8d0e0", "bone", light="#ffffff"), inflate=-0.1)   # horn nocks
    w.cube([lx - 0.5, 13.2, -15], [1, 1, 30], Mat(VEN, "glow", glow=True, glow_alpha=220), inflate=-0.42)   # string
    w.cube([lx - 0.5, 9.2, -6], [1, 1, 3], venom, inflate=-0.3)
    w.cube([lx - 0.5, 9.2, 3], [1, 1, 3], venom, inflate=-0.3)
    # nocked arrow (scaled to zero by the animations unless he is drawing)
    ar = m.bone("arrow", "weapon_l", pivot=(lx, 10, 0))
    ar.cube([lx - 0.5, 4, -0.5], [1, 18, 1], Mat("#2a2230", "wood"), inflate=-0.35)
    ar.cube([lx - 0.5, 2, -0.5], [1, 3, 1], venom, inflate=-0.2)
    ar.cube([lx - 0.5, 19, -1], [1, 3, 2], venom, inflate=-0.3)
    trail(m, "weapon_l", (lx, 10, -13), (lx, 10, 13))
    m.save()
    return m


# ============================================================================ HIPPOLYTA (Rider)
def leopard(bg="#d8a050", spot="#3a2410"):
    c, d = hexc(bg), hexc(spot)

    def fn(rgb, alpha, gl, x0, y0, pw, ph, P):
        rnd = random.Random(x0 * 13 + y0 * 7)
        rgb[y0:y0 + ph, x0:x0 + pw] = c
        for _ in range(max(2, pw * ph // 14)):
            x, y = rnd.randrange(pw), rnd.randrange(ph)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0)):
                if 0 <= x + dx < pw and 0 <= y + dy < ph and rnd.random() < 0.8:
                    rgb[y0 + y + dy, x0 + x + dx] = d
    return fn


def hippolyta():
    """Queen of the Amazons: bronze and leopard skin, a horsehair-crested helm pushed back, the double axe and the
    crescent shield, and about her waist the War God's girdle burning red-gold."""
    m = humanoid("hippolyta", (176, 176), skin="#d8a478", slim=True, seed=52)
    RED = "#ff3828"
    hair = Mat("#3a2014", "hair", light="#6a4028", dark="#1a0c06")
    bronze = Mat("#c08a3a", "gold", light="#f0c878", dark="#5a3a12")
    leather = Mat("#5a3420", "leather", dark="#2a160a")
    chiton = Mat("#a01c1c", "cloth", trim="#f0c060", trim_w=1, dark="#4a0808")
    leo = Mat("#d8a050", "fur")
    girdle = Mat("#ffc040", "gold", glow=True, glow_alpha=200, light="#fff4b0", dark="#8a4a10")
    ruby = Mat(RED, "gem", glow=True, light="#ffc0b0")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhhhh....hhhhh", "hh..........hh", "h............h"]
    f = face("#d8a478", "#c87a28", brow="#2a140a", fringe=fringe, hair="#3a2014", mouth="#b0584a",
             marks=[(1, 11, "r"), (12, 11, "r")])
    body_parts(m, bronze, bronze, chiton, m.skin, m.skin, m.skin, m.skin, leather, boot=leather, face_fn=f)
    t = m["torso"]
    # muscled bronze cuirass
    t.cube([-3.5, 13, -2], [7, 9, 4], bronze, inflate=0.15,
           faces={"front": pixel_art(["........", "..d..d..", ".d....d.", "........", "...dd...", "...dd...", "........", "...dd...", "........"],
                                     {"d": "#7a5018"})})
    # the War God's girdle
    t.cube([-3.5, 12.6, -2], [7, 1.4, 4], girdle, inflate=0.32)
    t.cube([-0.7, 12.4, -2.7], [1.4, 1.6, 1], ruby, inflate=0.1)
    for x in (-3.2, 2.2):
        t.cube([x, 12.4, -2.6], [1, 1.6, 1], girdle, inflate=0.05)
    # leopard pelt over one shoulder
    t.cube([-3.6, 16, -2.4], [7.2, 2, 4.8], leo, inflate=0.05, rotation=[0, 0, 30], pivot=[0, 18, 0],
           faces={k: leopard() for k in ("front", "back", "up", "right", "left")})
    cape = m.bone("cape", "torso", pivot=(0, 22, 2.4))
    cape.cube([-4, 7, 2.4], [8, 15, 1], leo, inflate=-0.1, faces={"back": leopard(), "front": leopard("#c08a40")})
    cape.cube([-4, 5, 2.6], [3, 2, 1], leo, inflate=-0.2, faces={"back": leopard()})
    # pleated chiton skirt
    sf = m.bone("skirt_f", "hips", pivot=(0, 11.5, -2))
    sf.cube([-3.5, 6, -2.5], [7, 5.5, 1], chiton, inflate=0.05, faces={"front": stripe("#5a0a0a", 0.33, 1, vertical=True)})
    sb = m.bone("skirt_b", "hips", pivot=(0, 11.5, 2))
    sb.cube([-3.5, 6, 1.5], [7, 5.5, 1], chiton, inflate=0.05)
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"arm_{side}"].cube([ax - 1.5, 19, -1.5], [3, 3, 3], bronze, inflate=0.05)     # shoulder guard
        m[f"forearm_{side}"].cube([ax - 1, 11, -1], [2, 3.5, 2], bronze, inflate=0.18)  # vambrace
        sh = m[f"shin_{side}"]
        sh.cube([sgn * 2 - 1.5, 1.5, -1.7], [3, 4.5, 1], bronze, inflate=0.18)          # greave
    # helm pushed back on the head: bronze cap, cheek guards, a tall red horsehair crest
    h = m["head"]
    h.cube([-4, 27, -4], [8, 3, 8], hair)
    h.cube([-4.2, 22, -0.5], [8, 6, 4.5], hair, inflate=0.05)
    braid = m.bone("hair_long", "head", pivot=(0, 24, 3.8))
    braid.cube([-1, 10, 3.5], [2, 14, 2], hair, inflate=0.05, faces={k: bands("#1a0c06", 2) for k in ("front", "back", "right", "left")})
    braid.cube([-1, 9, 3.5], [2, 1, 2], bronze, inflate=0.1)
    h.cube([-4, 29, -3], [8, 2.5, 8], bronze, inflate=0.3)
    h.cube([-4.4, 24, -3], [1, 5, 4], bronze, inflate=0.05)
    h.cube([3.4, 24, -3], [1, 5, 4], bronze, inflate=0.05)
    crest = Mat("#c81e1e", "hair", light="#ff5a3a", dark="#600808")
    h.cube([-0.75, 31.3, -3], [1.5, 1, 8], bronze, inflate=0.05)
    h.cube([-0.75, 32, -3.5], [1.5, 3, 8], crest, inflate=0.1)
    h.cube([-0.75, 26, 4.5], [1.5, 6, 2], crest, inflate=0.0)
    # ---- the labrys: long haft, twin crescent blades edged in war-god red (blades in the swing plane, along Y)
    w = m["weapon_r"]
    ax = -m.arm_x
    w.cube([ax - 0.5, 9.5, -20], [1, 1, 25], Mat("#5a3a20", "wood", dark="#2a1a0a"), inflate=0.02,
           faces={k: bands("#c08a3a", 6) for k in ("right", "left", "up", "down")})
    w.cube([ax - 0.5, 9.5, 5], [1, 1, 1], bronze, inflate=0.18)
    w.cube([ax - 0.5, 9.0, -19], [1, 2, 4], bronze, inflate=0.15)
    w.cube([ax - 0.5, 9.5, -22], [1, 1, 2], bronze, inflate=-0.05)                    # finial past the head
    blade = Mat("#e0c890", "metal", light="#fff4d8", dark="#7a6438", outline=0.15)
    edge = Mat(RED, "glow", glow=True, glow_alpha=210, light="#ffd0c0")
    # twin crescent blades flaring out from the haft (butterfly profile), each edge lit war-god red
    for sgn in (-1, 1):
        def yb(lo, hi):   # y-range [lo, hi] measured outward from the haft centre (y=10)
            return (10 + lo, hi - lo) if sgn > 0 else (10 - hi, hi - lo)
        for (lo, hi, z0, zw) in ((0.5, 2.0, -18.5, 2), (2.0, 3.4, -19.5, 4), (3.4, 4.8, -20.8, 6.6), (4.8, 5.8, -21.4, 7.8)):
            y, hgt = yb(lo, hi)
            w.cube([ax - 0.5, y, z0], [1, hgt, zw], blade, inflate=-0.04 if lo > 3 else 0.0)
        y, hgt = yb(5.8, 6.5)
        w.cube([ax - 0.5, y, -21.8], [1, hgt, 8.6], edge, inflate=-0.06)
        for zc in (-22.4, -13.8):                                                         # crescent horns
            y, hgt = yb(5.4, 7.2)
            w.cube([ax - 0.5, y, zc], [1, hgt, 0.9], edge, inflate=-0.08)
    trail(m, "weapon_r", (ax, 10, -6), (ax, 10, -22))
    # ---- the pelta: a crescent shield on the left forearm
    s = m["weapon_l"]
    lx = m.arm_x
    pelta = ["____oooooo____", "__oooooooooo__", "_oogggggggggoo", "oogggrrrrgggoo", "ooggrrrrrrggoo", "oogggrrrrgggoo",
             "oogggggggggggo", "oogggggggggggo", "_oogggggggggoo", "__oogggggggoo_", "o__oogggggoo__o", "oo__oooooo__oo",
             "goo________oog", "_oo________oo_"]
    pal = {"_": "#000000", "o": "#7a5018", "g": "#c08a3a", "r": RED}
    # centre-gripped like the king's shield: faces the foe whenever the forearm points forward (normal = hand-local -Y)
    s.cube([lx - 4.5, 7.4, -5], [9, 1, 9], Mat("#c08a3a", "gold", light="#f0c878", dark="#5a3a12"),
           faces={"down": pixel_art(pelta, pal, glow_keys="r"), "up": pixel_art(pelta, pal, glow_keys="r", flip=True),
                  "left": pixel_art(["_"], pal), "right": pixel_art(["_"], pal), "front": pixel_art(["_"], pal), "back": pixel_art(["_"], pal)})
    m.save()
    return m


def phantom_amazon():
    """An Amazon horse-archer of the queen's host: bay mare, Phrygian cap, bow drawn at the gallop."""
    m = Model("phantom_amazon", 160, 160, px=2, seed=43)
    coat = Mat("#8a4a24", "fur", light="#b87040", dark="#40200c")
    mane = Mat("#1e120a", "hair", light="#3a2414", dark="#0a0604")
    hoof = Mat("#3a3030", "stone")
    cloth = Mat("#a01c1c", "cloth", trim="#f0c060", trim_w=2, dark="#4a0808")
    bronze = Mat("#c08a3a", "gold", light="#f0c878", dark="#5a3a12")
    body = horse(m, coat, mane, hoof)
    body.cube([-5.2, 14, -5], [10.4, 7, 9], Mat("#d8a050", "fur"), inflate=0.12, hide=["up"],
              faces={k: leopard() for k in ("right", "left", "front", "back")})   # leopard saddle-cloth

    def cap(hd, y):
        skin = Mat("#d8a478", "skin")
        hd.cube([-3, y, -4], [6, 6, 6], skin, faces={"front": pixel_art(["......", "......", ".e..e.", "......", "..mm..", "......"],
                                                                         {"e": "#2a1408", "m": "#a0504a"})})
        hd.cube([-3, y + 4.5, -4], [6, 2, 6], cloth, inflate=0.25)
        hd.cube([-2, y + 6, -3.5], [4, 2, 4], cloth, inflate=0.1, rotation=[-25, 0, 0], pivot=[0, y + 6, -1])
        hd.cube([-1, y - 1, 1.5], [2, 6, 1.5], Mat("#3a2014", "hair"))
    rider(m, body, Mat("#a01c1c", "cloth", trim="#f0c060"), Mat("#d8a478", "skin"), Mat("#d8a478", "skin"), cap)
    m["rider_torso"].cube([-4, 21, -3], [8, 1, 5], Mat("#ffc040", "gold"), inflate=0.15)
    bow = m["rider_weapon_l"]
    horn = Mat("#3a2414", "wood", light="#6a4428")
    for (z0, z1, y) in ((-1, 3, 20.5), (3, 6, 21.2), (6, 8, 22)):
        bow.cube([6.5, y, z0], [1, 1, z1 - z0], horn)
        bow.cube([6.5, y, -z1 - 2], [1, 1, z1 - z0], horn)
    bow.cube([6.5, 22.6, -10], [1, 1, 18], Mat("#ffe0a0", "glow", glow=True, glow_alpha=180), inflate=-0.42)
    bow.cube([6.5, 20, -4], [1, 1, 8], bronze, inflate=-0.25)
    m.save()
    return m


# ============================================================================ DUMAS (Caster)
def dumas():
    """The novelist as magus: a big, laughing man in a claret frock coat, quill in one hand and manuscript in the other."""
    m = humanoid("dumas", (176, 176), skin="#8a5a3c", broad=True, seed=61)
    F.beard_col_holder[0] = "#1a120c"
    hair = Mat("#1a120c", "hair", light="#3a2a1c", dark="#080402")
    coat = Mat("#6a1424", "cloth", trim="#e0b048", trim_w=1, dark="#300810", light="#9a2a3a")
    vest = Mat("#2a5a3a", "cloth", trim="#e0b048", dark="#10281a")
    linen = Mat("#f0ece0", "cloth", light="#ffffff", dark="#b8b0a0")
    trou = Mat("#d8ccb0", "cloth", dark="#8a7a60")
    boot = Mat("#1a1210", "leather", light="#3a2a20", dark="#080404")
    gold = Mat("#e0b048", "gold", light="#fff0a0", dark="#7a5214")
    ink = Mat("#3a6aff", "glow", glow=True, light="#c0d8ff")
    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hh.h......h.hh", "h............h"]
    beard = ["..............", "..............", "...hhhhhhhh...", "..hh..mm..hh..", ".............."]
    f = face("#8a5a3c", "#5a3a1a", brow="#1a120c", fringe=fringe, hair="#1a120c", beard=beard, mouth="#6a2a24")
    body_parts(m, coat, vest, trou, coat, coat, m.skin, trou, trou, boot=boot, face_fn=f, chest_size=(9, 6))
    t = m["torso"]
    t.cube([-4.5, 13, -3], [9, 9, 6], coat, inflate=0.12, hide=["front"])
    t.cube([-2.5, 13, -3.15], [5, 8, 1], vest, inflate=0.02, faces={"front": pixel_art(["..g..", ".....", "..g..", ".....", "..g..", ".....", "..g..", "....."], {"g": "#e0b048"})})
    t.cube([-1.5, 19.5, -3.4], [3, 2.5, 1], linen, inflate=0.15)        # cravat
    t.cube([-0.5, 18.6, -3.6], [1, 1, 1], Mat("#e04040", "gem", glow=True), inflate=-0.1)   # tie-pin
    for x in (-4.6, 2.6):
        t.cube([x, 15, -3.3], [2, 7, 1], coat, inflate=0.05)            # lapels
        t.cube([x + 0.5, 14, -3.4], [1, 1, 1], gold, inflate=-0.1)
    m["hips"].cube([-4, 10.5, -2.6], [8, 2, 5.2], coat, inflate=0.2)
    sb = m.bone("skirt_b", "hips", pivot=(0, 12, 2.8))
    sb.cube([-4.4, 2, 2.4], [8.8, 10, 1], coat, inflate=0.0)           # long tails
    sf = m.bone("skirt_f", "hips", pivot=(0, 12, -2.8))
    sf.cube([-4.4, 7, -3.4], [3, 5, 1], coat)
    sf.cube([1.4, 7, -3.4], [3, 5, 1], coat)
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 1.5, 3], linen, inflate=0.25)   # lace cuffs
        m[f"forearm_{side}"].cube([ax - 1.5, 12.4, -1.5], [3, 1, 3], coat, inflate=0.3,
                                  faces={k: stripe("#e0b048", 0.5, 1) for k in ("front", "back", "right", "left")})
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 0, -1.5], [3, 4, 3], boot, inflate=0.18)
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], hair, inflate=0.3)
    h.cube([-4.4, 23, -1], [8.8, 6, 5], hair, inflate=0.3)
    for x, z in ((-4.6, -3), (3.6, -3), (-4, 3), (3, 3), (-1, 3.6)):
        h.cube([x, 26 + (x > 0), z], [1, 2, 1], hair, inflate=0.5)      # curls
    # ---- the quill: a great white plume with a gold nib that writes in light
    w = m["weapon_r"]
    ax = -m.arm_x
    plume = Mat("#f4f0e8", "fur", light="#ffffff", dark="#b8b0a0", outline=0.1)
    w.cube([ax - 0.5, 9.5, -3], [1, 1, 6], Mat("#d8d0c0", "bone"), inflate=-0.1)
    w.cube([ax - 0.5, 9.5, -4.5], [1, 1, 1.5], gold, inflate=0.05)
    w.cube([ax - 0.5, 9.5, -6], [1, 1, 1.5], ink, inflate=-0.15)
    w.cube([ax - 0.5, 8.5, 2], [1, 3, 6], plume, inflate=-0.2)
    w.cube([ax - 0.5, 8, 7], [1, 4, 5], plume, inflate=-0.1)
    w.cube([ax - 0.5, 8.5, 11.5], [1, 3, 3], plume, inflate=-0.25)
    trail(m, "weapon_r", (ax, 10, -3), (ax, 10, -7))
    # ---- the manuscript, open in the left hand, lines of ink glowing on the page
    b = m["weapon_l"]
    lx = m.arm_x
    page = pixel_art(["........", ".iiiii..", "........", ".iiii...", "........", ".iiiiii.", "........", ".iii...."], {"i": "#3a6aff"}, glow_keys="i")
    b.cube([lx - 2.5, 8.2, -4], [5, 1, 6], Mat("#f0e8d0", "cloth", light="#fffaf0"), faces={"down": page, "up": page})
    b.cube([lx - 2.8, 8.9, -4.3], [5.6, 0.6, 6.6], Mat("#4a1a10", "leather", trim="#e0b048"), inflate=0.0)
    m.save()
    return m


def phantom_swordsman():
    """One of the four friends of the novelist's best-loved tale: plumed hat, blue tabard with the silver cross, rapier."""
    m = humanoid("phantom_swordsman", (128, 128), skin="#e8c8a8", seed=44)
    F.beard_col_holder[0] = "#4a2a14"
    tab = Mat("#2a4ab0", "cloth", trim="#f0f0f0", trim_w=1, dark="#101e50")
    cross = pixel_art(["...ww...", "...ww...", "wwwwwwww", "...ww...", "...ww...", "...ww...", "........"], {"w": "#f4f4f4"})
    leather = Mat("#6a4424", "leather", dark="#2a1a0a")
    boot = Mat("#3a2414", "leather", dark="#1a0c04")
    beard = ["..............", "..............", "...hh....hh...", "....hhmmhh....", "......hh......"]
    f = face("#e8c8a8", "#3a5a8a", brow="#4a2a14", hair="#4a2a14", beard=beard,
             fringe=["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hh..........hh", "h............h"])
    body_parts(m, tab, tab, leather, leather, leather, m.skin, Mat("#5a4a3a", "cloth"), boot, boot=boot, face_fn=f)
    m["torso"].cube([-4, 13, -2.5], [8, 9, 5], tab, inflate=0.1, faces={"front": cross, "back": cross})
    m["torso"].cube([-4, 13.2, -2.5], [8, 1, 5], leather, inflate=0.22)
    m["torso"].cube([-4, 20.5, -2.5], [8, 1.5, 5], Mat("#f0f0f0", "cloth"), inflate=0.3)     # falling collar
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 2, 3], leather, inflate=0.45)    # gauntlet cuffs
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 3.5, -1.5], [3, 2.5, 3], boot, inflate=0.4)   # boot tops
    sf = m.bone("skirt_f", "hips", pivot=(0, 12, -2.4))
    sf.cube([-4, 7, -2.9], [8, 5, 1], tab, inflate=0.05)
    sb = m.bone("skirt_b", "hips", pivot=(0, 12, 2.4))
    sb.cube([-4, 7, 1.9], [8, 5, 1], tab, inflate=0.05)
    h = m["head"]
    h.cube([-4, 23, -1], [8, 6, 5], Mat("#4a2a14", "hair"), inflate=0.15)
    felt = Mat("#2a2224", "cloth", dark="#100c0c")
    h.cube([-6, 29.6, -6], [12, 1, 12], felt, inflate=0.0)                                  # broad brim
    h.cube([-3.6, 30.4, -3.6], [7.2, 3, 7.2], felt, inflate=0.1)
    h.cube([2.5, 31, -2], [1, 5, 4], Mat("#f4f4f4", "fur", light="#ffffff"), inflate=0.1, rotation=[0, 0, -30], pivot=[3, 31, 0])  # plume
    w = m["weapon_r"]
    ax = -m.arm_x
    steel = Mat("#e0e4ec", "metal", light="#ffffff", dark="#7a8090")
    w.cube([ax - 1.5, 8.5, -3], [3, 3, 1], Mat("#d8b040", "gold"), inflate=-0.1)            # cup hilt
    w.cube([ax - 0.5, 9.5, -2], [1, 1, 3], leather, inflate=-0.05)
    w.cube([ax - 0.5, 9.5, -17], [1, 1, 14], steel, inflate=-0.3)
    trail(m, "weapon_r", (ax, 10, -4), (ax, 10, -17))
    m.save()
    return m


# ============================================================================ ASSASSIN OF ALAMUT
def assassin_alamut():
    """A nameless devotee of the mountain fortress: white hood and robe, bone mask with a single line of gold, twin
    curved daggers, knives in a bandolier."""
    m = humanoid("assassin_alamut", (160, 160), skin="#b08a6a", slim=True, seed=62)
    robe = Mat("#ece6d8", "cloth", trim="#d0a040", trim_w=1, dark="#9a9282", light="#ffffff")
    wrap = Mat("#3a3634", "cloth", light="#5a5452", dark="#181614")
    sash = Mat("#a01c1c", "cloth", dark="#4a0808")
    leather = Mat("#4a3020", "leather", dark="#24160c")
    # the face sits in the hood's shadow: a bone half-mask over the eyes, a dark veil over the mouth
    mask = pixel_art(["ssssssssssssss", "ssssssssssssss", "sssbbbgbbbbsss", "ssbbbbgbbbbbss", "sbbbbbgbbbbbbs", "sbbbbbgbbbbbbs",
                      "sbxxxbgbbxxxbs", "sbxExbgbbxExbs", "sbbbbbgbbbbbbs", "swwwwwwwwwwwws", "swwvwwwwwwvwws", "swwwwwwwwwwwws",
                      "sswwwwwwwwwwss", "ssswwwwwwwwsss"],
                     {"b": "#d8ccb4", "g": "#e0a830", "x": "#100c0a", "E": "#ffd060", "s": "#1a1614", "w": "#3a3634", "v": "#2a2624"},
                     glow_keys="E")
    body_parts(m, robe, robe, sash, wrap, wrap, wrap, wrap, wrap, boot=leather, face_fn=mask)
    t = m["torso"]
    t.cube([-3.5, 13, -2], [7, 9, 4], robe, inflate=0.15)
    t.cube([-3.5, 13, -2], [7, 1.5, 4], sash, inflate=0.3)
    t.cube([-3.6, 14, -2.3], [7.2, 1, 4.6], leather, inflate=0.2, rotation=[0, 0, -40], pivot=[0, 17.5, 0])   # bandolier
    for i in range(4):
        t.cube([-2.4 + i * 1.3, 15.2 + i * 1.1, -2.9], [1, 2, 1], Mat("#d0d4dc", "metal"), inflate=-0.25)
    sf = m.bone("skirt_f", "hips", pivot=(0, 11.5, -2))
    sf.cube([-3.5, 3, -2.5], [7, 8.5, 1], robe, inflate=0.0)
    sb = m.bone("skirt_b", "hips", pivot=(0, 11.5, 2))
    sb.cube([-3.5, 3, 1.5], [7, 8.5, 1], robe, inflate=0.0)
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        sl = m.bone(f"sleeve_{side}", f"arm_{side}", pivot=(ax, 21, 0))
        sl.cube([ax - 1.5, 15, -1.5], [3, 7, 3], robe, inflate=0.1)
        m[f"forearm_{side}"].cube([ax - 1, 11, -1], [2, 4, 2], leather, inflate=0.15, faces={k: bands("#24160c", 2) for k in ("front", "back", "right", "left")})
    h = m["head"]
    hood = Mat("#ece6d8", "cloth", trim="#d0a040", trim_w=1, dark="#9a9282", light="#ffffff")
    h.cube([-4, 29.5, -4.4], [8, 1.5, 8.4], hood, inflate=0.25)
    h.cube([-4.2, 22.5, -4.4], [1, 7.5, 8.4], hood, inflate=0.2)
    h.cube([3.2, 22.5, -4.4], [1, 7.5, 8.4], hood, inflate=0.2)
    h.cube([-4, 22.5, 3.2], [8, 7.5, 1], hood, inflate=0.2)
    h.cube([-3.5, 29.5, -5.4], [7, 1.2, 1.5], hood, inflate=0.1)       # hood peak over the brow
    tail = m.bone("cape", "torso", pivot=(0, 22, 2.4))
    tail.cube([-2.5, 13, 2.4], [5, 9, 1], hood, inflate=-0.1)           # hood tail down the back
    # twin curved daggers (jambiya), the blades bent upward at the tip
    steel = Mat("#d8dce4", "metal", light="#ffffff", dark="#6a7080")
    gold = Mat("#d8a838", "gold")
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        w = m[f"weapon_{side}"]
        w.cube([ax - 0.5, 9.5, -1.5], [1, 1, 3], gold, inflate=0.05)
        w.cube([ax - 1.5, 9.5, -2], [3, 1, 1], gold, inflate=-0.1)
        w.cube([ax - 0.5, 9.5, -6], [1, 1, 4], steel, inflate=0.0)
        w.cube([ax - 0.5, 10.3, -8.6], [1, 1, 3], steel, inflate=-0.1, rotation=[24, 0, 0], pivot=[ax, 10, -6])
        if side == "r":
            trail(m, "weapon_r", (ax, 10, -2), (ax, 10.6, -8.8))
    m.save()
    return m


# ============================================================================ JACK (Berserker)
def jack():
    """The Whitechapel phantom: a shape of fog in a tattered greatcoat and tall hat, no face but two ember eyes and a
    pale grin, surgeon's knives for fingers."""
    m = humanoid("jack", (176, 176), skin="#1a1820", slim=True, seed=63)
    coat = Mat("#16141a", "cloth", light="#2e2a34", dark="#060508", trim="#3a0a10", trim_w=1)
    lining = Mat("#5a0a14", "cloth", dark="#2a0408")
    fog = Mat("#c8ccd8", "glow", glow=True, glow_alpha=90, glow_only=True)
    void = pixel_art(["vvvvvvvvvvvvvv"] * 5 + ["vvvvvvvvvvvvvv", "vvEEvvvvvvEEvv", "vvEEvvvvvvEEvv", "vvvvvvvvvvvvvv", "vvvvvvvvvvvvvv",
                                                "vvwvwvwvwvwvvv", "vvvwvwvwvwvvvv", "vvvvvvvvvvvvvv", "vvvvvvvvvvvvvv"],
                     {"v": "#0a080c", "E": "#ff3020", "w": "#d8d4cc"}, glow_keys="Ew")
    body_parts(m, coat, coat, coat, coat, coat, Mat("#0a080c", "flat"), coat, coat, boot=Mat("#0a080a", "leather"), face_fn=void,
               head_mat=Mat("#0a080c", "flat"))
    t = m["torso"]
    t.cube([-3.6, 13, -2.2], [7.2, 9, 4.4], coat, inflate=0.18)
    t.cube([-3.8, 20, -2.6], [7.6, 3, 5.2], coat, inflate=0.3, hide=["down"])        # high collar
    t.cube([-1, 14, -2.5], [2, 7, 1], lining, inflate=0.1)
    cape = m.bone("cape", "torso", pivot=(0, 22, 2.6))
    cape.cube([-4.5, 9, 2.6], [9, 13, 1], coat, inflate=-0.05)
    cape.cube([-4.5, 4, 2.8], [3, 5, 1], coat, inflate=-0.15)
    cape.cube([1.5, 3, 2.8], [3, 6, 1], coat, inflate=-0.2)
    sb = m.bone("skirt_b", "hips", pivot=(0, 12, 2.2))
    sb.cube([-3.8, 0, 1.8], [7.6, 12, 1], coat, inflate=0.0)                          # greatcoat to the ankle
    sf = m.bone("skirt_f", "hips", pivot=(0, 12, -2.2))
    sf.cube([-3.8, 1, -2.8], [3.4, 11, 1], coat)
    sf.cube([0.4, 1, -2.8], [3.4, 11, 1], coat)
    for side, sgn in (("r", -1), ("l", 1)):
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 0, -1.5], [3, 2, 3], fog, inflate=0.8)   # fog pooling at the feet
    h = m["head"]
    hat = Mat("#0e0c10", "cloth", light="#2a2630", dark="#040304")
    h.cube([-5, 29.8, -5], [10, 0.8, 10], hat)
    h.cube([-3.5, 30.4, -3.5], [7, 6, 7], hat, inflate=0.05)
    h.cube([-3.5, 30.6, -3.5], [7, 1, 7], Mat("#5a0a14", "cloth"), inflate=0.12)
    h.cube([-3.5, 23, -3.5], [7, 7, 7], fog, inflate=0.6)                              # the face dissolving into fog
    # surgeon's knives: three slender blades fanned from each fist
    steel = Mat("#e8ecf4", "metal", light="#ffffff", dark="#7a8090")
    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        w = m[f"weapon_{side}"]
        for i, (dx, rot) in enumerate(((-0.6, -12), (0, 0), (0.6, 12))):
            w.cube([ax - 0.5 + dx, 9.5, -8], [1, 1, 7], steel, inflate=-0.36, rotation=[0, rot * sgn, 0], pivot=[ax, 10, -1])
        w.cube([ax - 1, 9, -1.6], [2, 2, 1.4], Mat("#3a3436", "metal"), inflate=-0.1)
    trail(m, "weapon_r", (-m.arm_x, 10, -2), (-m.arm_x, 10, -8.5))
    m.save()
    return m


# ============================================================================ PALE RIDER (Rider)
def pale_rider():
    """The fourth horseman, rider and steed one creature: a gaunt pale horse with ribs showing and a mane of grave-light,
    and on it a hooded thing of bone in a rotted shroud, a long sickle-blade in its hand."""
    m = Model("pale_rider", 192, 192, px=2, seed=64)
    PALE = "#a8ffb8"
    coat = Mat("#b8c2ae", "fur", light="#dce4d2", dark="#5a6450", noise=0.08)
    mane = Mat(PALE, "glow", glow=True, glow_alpha=150, light="#e8fff0")
    hoof = Mat("#2a2a26", "stone")
    ribs = bands("#6a7462", 2, 1)
    body = horse(m, coat, mane, hoof)
    body.cubes[0].faces = {"right": ribs, "left": ribs}
    body.cube([-4.6, 11.5, -6], [9.2, 1, 12], Mat("#4a3e36", "leather"), inflate=0.3)          # rotted girth
    body.cube([-5.6, 13, -6], [11.2, 7, 9], Mat("#3a3a36", "cloth", dark="#141412"), inflate=0.1, hide=["up"])  # shroud over the back
    eyes = pixel_art(["......", "......", "E....E", "......"], {"E": PALE}, glow_keys="E")
    m["head"].cube([-2.5, 22, -23], [5, 5, 7], coat, faces={"right": eyes, "left": eyes}, inflate=0.02)
    shroud = Mat("#3a3a36", "cloth", dark="#121210", light="#5a5a54")
    bone = Mat("#e8e4d4", "bone", light="#ffffff", dark="#8a8674")

    def skull(hd, y):
        face_ = pixel_art(["bbbbbb", "bbbbbb", "bEbbEb", "bbbbbb", "bb.bbb", "btttbb"], {"b": "#e8e4d4", "E": PALE, "t": "#4a4636"},
                          glow_keys="E")
        hd.cube([-2.5, y, -3.5], [5, 6, 5], bone, faces={"front": face_})
        hd.cube([-3.5, y - 0.5, -3.8], [7, 8, 7], shroud, inflate=0.1, hide=["front", "down"])     # hood
        hd.cube([-3.5, y + 6.5, -4.8], [7, 1, 2], shroud, inflate=0.05)
    rider(m, body, shroud, shroud, shroud, skull, y=20)
    m["rider_torso"].cube([-4.5, 13, 1.5], [9, 9, 1], shroud, inflate=-0.05)                    # tatters down the flank
    tat = m.bone("cape", "rider_torso", pivot=(0, 30, 2.4))
    tat.cube([-4, 16, 2.4], [8, 14, 1], shroud, inflate=-0.1,
             faces={"back": pixel_art(["ssssssss"] * 11 + ["s.ss.s.s", "..s...s.", "........"], {"s": "#3a3a36"})})
    for sgn in (-1, 1):
        m[f"rider_arm_{'l' if sgn > 0 else 'r'}"].cube([sgn * 5.5 - 1, 20.5, -2], [2, 2, 2], bone, inflate=-0.1)   # bone hands
    # the sickle-blade of the harvest
    w = m["rider_weapon_r"]
    wood = Mat("#3a3026", "wood", dark="#16120c")
    w.cube([-6, 20.5, -16], [1, 1, 22], wood)
    blade = Mat("#c8d4c8", "metal", light="#ffffff", dark="#5a6458")
    w.cube([-6, 21.5, -17], [1, 6, 2], blade)
    w.cube([-6, 26.5, -15.5], [1, 2, 4], blade, inflate=-0.05)
    w.cube([-6, 27.5, -12], [1, 1.5, 3], blade, inflate=-0.15)
    w.cube([-6, 21.5, -17.2], [1, 6, 1], Mat(PALE, "glow", glow=True, glow_alpha=170), inflate=-0.1)
    trail(m, "rider_weapon_r", (-5.5, 21, -15), (-5.5, 28, -12))
    m.save()
    return m


# ============================================================================ ACHILLES (Rider)
def achilles():
    """The greatest of the Achaeans: bronze panoply of Mycenaean design, the world-shield Akhilleus Kosmos on his arm,
    and the Pelian ash spear. His heel is his only vulnerability."""
    m = humanoid("achilles", (192, 192), skin="#d8b88a", broad=True, seed=71)
    F.beard_col_holder[0] = "#c8a078"
    BRONZE = Mat("#c89048", "metal", light="#f0c880", dark="#6a4a18", outline=0.25)
    BRONZE_D = Mat("#a87838", "metal", light="#e0b070", dark="#5a3a14")
    GOLD = Mat("#f0c848", "gold", light="#fff4b0", dark="#8a6a18")
    RED = Mat("#c02a2a", "cloth", trim="#f0c848", trim_w=2, dark="#600808")
    RED_PLAIN = Mat("#a01a1a", "cloth", dark="#4a0606")
    LEATHER = Mat("#5a3a2a", "leather", dark="#2a1a0c")
    HAIR = Mat("#b88a4a", "hair", light="#e0c080", dark="#6a4a1a")
    CLOAK = Mat("#8a1a1a", "cloth", trim="#c89048", trim_w=1, dark="#3a0606")
    SHIELD = Mat("#c8d0d8", "metal", light="#ffffff", dark="#6a7a8a", outline=0.2)
    SHIELD_GLOW = Mat("#40ffd0", "glow", glow=True, glow_alpha=200, light="#c0fff8")
    SPEAR = Mat("#8a6a3a", "wood", dark="#4a3a1a", light="#b89a6a")

    fringe = ["hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhh.hhhhhh.hhh", "hh...h..h...hh", "h............h"]
    beard = ["..............", "h............h", "hh....mm....hh", "hhhhh....hhhhh", ".hhhhhhhhhhhh."]
    f = face("#d8b88a", "#4a9ad8", white="#d8e8ff", brow="#8a6a3a", fringe=fringe, hair="#b88a4a", beard=beard,
             mouth="#8a5040", marks=[(1, 10, "g"), (12, 9, "g")])

    body_parts(m, BRONZE, BRONZE_D, LEATHER, m.skin, m.skin, m.skin, BRONZE_D, BRONZE_D, boot=BRONZE, face_fn=f)

    t = m["torso"]
    # Bronze cuirass with anatomical muscle definition
    t.cube([-4.5, 13, -3], [9, 9, 6], BRONZE, inflate=0.15,
           faces={"front": pixel_art(["..gg..", "..gg..", ".gggg.", "gggggg", "gggggg", ".gggg.", "..gg..", "..gg.."],
                                     {"g": "#e0b070"})})
    # Pteruges (leather skirt strips)
    for i, x in enumerate([-4, -2, 0, 2]):
        t.cube([x, 10, -3.2], [2, 3, 1], LEATHER, inflate=0.1, rotation=[0, 0, -5 + i * 2])
    # Red cloak pinned at right shoulder
    t.cube([-4.5, 13, -3.2], [9, 1, 1], GOLD, inflate=0.2)  # fibula
    cape = m.bone("cape", "torso", pivot=(0, 21.5, 2.8))
    cape.cube([-5, 5, 2.8], [10, 18, 1], CLOAK, inflate=-0.15)
    cape.cube([-5, 22, 2.4], [10, 1, 1], LEATHER, inflate=0.1)  # fur trim

    for side, sgn in (("r", -1), ("l", 1)):
        ax = sgn * m.arm_x
        # Bronze pauldrons
        m[f"arm_{side}"].cube([ax - 2.5, 19, -2.5], [5, 3, 5], BRONZE, inflate=0.1)
        m[f"arm_{side}"].cube([ax - 2, 19.5, -2], [4, 1, 4], GOLD, inflate=0.15)
        # Vambraces
        m[f"forearm_{side}"].cube([ax - 1.5, 11, -1.5], [3, 4, 3], BRONZE, inflate=0.2)
        m[f"forearm_{side}"].cube([ax - 1.5, 14.6, -1.5], [3, 1, 3], GOLD, inflate=0.22)
        # Greaves
        m[f"leg_{side}"].cube([sgn * 2 - 1.5, 6, -1.6], [3, 3, 1], BRONZE, inflate=0.1)  # knee cop
        m[f"shin_{side}"].cube([sgn * 2 - 1.5, 1, -2], [3, 5, 1], BRONZE, inflate=0.15)

    # ---- Akhilleus Kosmos: the world-shield on the left arm
    shield_bone = m.bone("shield", "forearm_l", pivot=(m.arm_x, 10, -2))
    shield_bone.cube([m.arm_x - 5, 6, -2], [10, 12, 1], SHIELD,
                     faces={"front": pixel_art(["........", "..cccc..", ".cccccc.", "cccccccc", "cccccccc", ".cccccc.", "..cccc..", "........"],
                                               {"c": "#6a8aa0"})})
    shield_bone.cube([m.arm_x - 5, 6, -2], [10, 12, 1], SHIELD, inflate=0.01,
                     faces={"front": pixel_art(["........", "........", "...gg...", "..gggg..", "..gggg..", "...gg...", "........", "........"],
                                               {"g": "#40ffd0"}, glow_keys="g")})
    shield_bone.cube([m.arm_x - 5.5, 6, -2.5], [11, 12, 1], GOLD, inflate=0.05)  # gold rim
    shield_bone.cube([m.arm_x - 1, 0, -2.5], [2, 6, 1], BRONZE, inflate=0.1)  # central boss
    shield_bone.cube([m.arm_x - 0.5, -0.5, -2.5], [1, 1, 1], SHIELD_GLOW, inflate=0.2)  # center glow

    # ---- Pelian ash spear in right hand
    w = m["weapon_r"]
    ax = -m.arm_x
    w.cube([ax - 0.5, 9.5, -22], [1, 1, 30], SPEAR, inflate=-0.02)
    w.cube([ax - 0.5, 9.5, -27], [1, 1, 5], BRONZE, inflate=0.04)  # spearhead
    w.cube([ax - 1.5, 9.5, -25], [3, 1, 3], BRONZE, inflate=-0.12)  # leaf blade
    w.cube([ax - 1.0, 9.5, -23], [2, 1, 1], BRONZE, inflate=-0.1)
    w.cube([ax - 0.5, 9.5, 8], [1, 1, 1], GOLD, inflate=0.05)  # butt spike
    trail(m, "weapon_r", (ax, 10, -18), (ax, 10, -27))

    # Hair: golden-blonde, medium length swept back
    h = m["head"]
    h.cube([-4, 28, -4], [8, 3, 8], HAIR)
    h.cube([-4, 23, 0], [8, 6, 4], HAIR, inflate=0.05)
    h.cube([-4.2, 22, -4], [1, 7, 4], HAIR)
    h.cube([3.2, 22, -4], [1, 7, 4], HAIR)
    h.cube([-1.5, 29, -4.5], [3, 4, 1], HAIR, rotation=[-15, 0, 0])  # swept bang

    # Chariot attachment points (for NP visual)
    chariot_base = m.bone("chariot_base", "hips", pivot=(0, 11, -4))
    chariot_base.cube([-3, 5, -6], [6, 4, 2], BRONZE_D, inflate=-0.1)

    m.save()
    return m


ALL = {"enkidu": enkidu, "richard": richard, "phantom_knight": phantom_knight, "phantom_lion": phantom_lion,
       "alcides": alcides, "hippolyta": hippolyta, "phantom_amazon": phantom_amazon,
       "dumas": dumas, "phantom_swordsman": phantom_swordsman, "assassin_alamut": assassin_alamut, "jack": jack,
       "pale_rider": pale_rider, "phantom_wraith": phantom_wraith, "achilles": achilles}

if __name__ == "__main__":
    names = sys.argv[1:] or list(ALL)
    for n in names:
        m = ALL[n]()
        cubes = sum(len(b.cubes) for b in m.bones)
        print(f"{n}: {len(m.bones)} bones, {cubes} cubes")
