"""Replaces the one shared basic-attack template with combos that suit how each Servant fights.

Sixty Servants used the same three arm swings for attack1-3. Each now gets a three-hit string in one of six styles
(sword, spear, fists, knives, magecraft, bow), timed to the length of its own action so the blow lands on the
frame the hit does. A Servant with hand-made attacks is left alone. Run from the repository root:

    python tools/gen_combo_anims.py

Conventions (GeckoLib, as the files are written): arm X negative raises the arm forward, arm Z negative swings the
right arm out (positive the left), torso X positive leans forward, leg X negative steps forward, torso Y negative
draws the right shoulder back.
"""
import glob
import json
import math
import os
import re
from collections import OrderedDict

from gen_maneuver_anims import dump_like

ROOT = os.path.join(os.path.dirname(__file__), "..")
ANIMS = os.path.join(ROOT, "src", "main", "resources", "assets", "grailwar", "animations", "entity")
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "grailwar", "entity", "servant")

WIND, SNAP, HOLD, BACK = "easeoutsine", "easeoutexpo", "easeoutquad", "easeinoutsine"

# A move is {bone: [(t, x, y, z), ...]} with t in 0..1 of the action. Frame 0 and 1 are rest. The easing of each
# frame follows its role in the swing: the wind-up eases out, the blow snaps, the follow-through settles, the
# recovery eases both ways.
EASE = {0.2: WIND, 0.3: WIND, 0.38: WIND, 0.4: WIND, 0.45: SNAP, 0.5: SNAP, 0.62: HOLD, 0.72: HOLD, 1.0: BACK}


def mirror(move):
    """The same move led with the other side."""
    swap = {"arm_r": "arm_l", "arm_l": "arm_r", "leg_r": "leg_l", "leg_l": "leg_r"}
    return {swap.get(b, b): [(t, x, -y, -z) for t, x, y, z in frames] for b, frames in move.items()}


SWORD = {
    # a diagonal cut from high on the right down across the body, stepping in
    "attack1": {
        "torso": [(0.3, -6, -28, 0), (0.45, 18, 30, 0), (0.62, 14, 26, 0)],
        "head": [(0.3, 4, 18, 0), (0.45, -14, -22, 0), (0.62, -10, -18, 0)],
        "arm_r": [(0, -20, 0, -8), (0.3, -165, -10, -35), (0.45, 5, 40, 15), (0.62, 10, 45, 15)],
        "arm_l": [(0.3, -40, 0, 30), (0.45, 15, 0, 25), (0.62, 10, 0, 20)],
        "leg_r": [(0.3, 10, 0, 0), (0.45, -38, 0, 0), (0.62, -34, 0, 0)],
        "leg_l": [(0.3, -8, 0, 0), (0.45, 26, 0, 0), (0.62, 22, 0, 0)],
    },
    # the blade comes back up from low on the left, the body unwinding the other way
    "attack2": {
        "torso": [(0.3, 12, 30, 0), (0.45, -10, -32, 0), (0.62, -8, -28, 0)],
        "head": [(0.3, -8, -20, 0), (0.45, 8, 22, 0), (0.62, 6, 18, 0)],
        "arm_r": [(0, -20, 0, -8), (0.3, 20, 50, 20), (0.45, -150, -30, -45), (0.62, -160, -35, -40)],
        "arm_l": [(0.3, -50, 0, 20), (0.45, 20, 0, 35), (0.62, 15, 0, 30)],
        "leg_r": [(0.3, -20, 0, 0), (0.45, 18, 0, -8), (0.62, 15, 0, -6)],
        "leg_l": [(0.3, 15, 0, 0), (0.45, -30, 0, 6), (0.62, -26, 0, 5)],
    },
    # crouch, rise with the sword in both hands over the head, and cleave straight down
    "attack3": {
        "torso": [(0.2, 22, 0, 0), (0.38, -18, 0, 0), (0.5, 38, 0, 0), (0.72, 32, 0, 0)],
        "head": [(0.2, -12, 0, 0), (0.38, -16, 0, 0), (0.5, -24, 0, 0), (0.72, -20, 0, 0)],
        "arm_r": [(0.2, 30, 0, -15), (0.38, -175, 0, -12), (0.5, -5, 0, 8), (0.72, 0, 0, 6)],
        "arm_l": [(0.2, 30, 0, 15), (0.38, -175, 0, 12), (0.5, -5, 0, -8), (0.72, 0, 0, -6)],
        "leg_r": [(0.2, -30, 0, 0), (0.38, -45, 0, 0), (0.5, -50, 0, 0), (0.72, -44, 0, 0)],
        "leg_l": [(0.2, -26, 0, 0), (0.38, 10, 0, 0), (0.5, 34, 0, 0), (0.72, 30, 0, 0)],
    },
}

SPEAR = {
    # the shaft drawn back along the right side, then driven out with the whole body in a long lunge
    "attack1": {
        "torso": [(0.3, -10, -25, 0), (0.45, 24, 8, 0), (0.62, 20, 6, 0)],
        "head": [(0.3, 8, 20, 0), (0.45, -20, -6, 0), (0.62, -16, -5, 0)],
        "arm_r": [(0, -10, 0, -5), (0.3, 15, 25, -10), (0.45, -18, -8, 0), (0.62, -15, -6, 0)],
        "arm_l": [(0, -30, 0, 10), (0.3, -35, 30, 10), (0.45, -55, -15, 0), (0.62, -50, -12, 0)],
        "leg_r": [(0.3, 12, 0, 0), (0.45, 24, 0, 0), (0.62, 20, 0, 0)],
        "leg_l": [(0.3, -10, 0, 0), (0.45, -44, 0, 0), (0.62, -40, 0, 0)],
    },
    # a wide sweep at waist height, both hands on the shaft
    "attack2": {
        "torso": [(0.3, 4, -38, 0), (0.45, 12, 38, 0), (0.62, 10, 34, 0)],
        "head": [(0.3, 0, 26, 0), (0.45, -8, -26, 0), (0.62, -6, -22, 0)],
        "arm_r": [(0.3, -25, -70, -10), (0.45, -20, 60, 5), (0.62, -18, 55, 5)],
        "arm_l": [(0.3, -40, -55, 10), (0.45, -35, 70, -5), (0.62, -32, 65, -5)],
        "leg_r": [(0.3, 18, 0, -6), (0.45, -20, 0, -8), (0.62, -18, 0, -6)],
        "leg_l": [(0.3, -18, 0, 6), (0.45, 20, 0, 8), (0.62, 18, 0, 6)],
    },
    # crouched with the point low, then a rising thrust on the deepest lunge
    "attack3": {
        "torso": [(0.2, 24, -20, 0), (0.38, 28, -26, 0), (0.5, -6, 10, 0), (0.72, -4, 8, 0)],
        "head": [(0.2, -16, 14, 0), (0.38, -18, 18, 0), (0.5, 4, -8, 0), (0.72, 2, -6, 0)],
        "arm_r": [(0.2, 30, 20, -10), (0.38, 38, 26, -12), (0.5, -40, -6, 0), (0.72, -36, -5, 0)],
        "arm_l": [(0.2, -20, 20, 10), (0.38, -15, 24, 12), (0.5, -70, -12, 0), (0.72, -65, -10, 0)],
        "leg_r": [(0.2, -30, 0, 0), (0.38, -34, 0, 0), (0.5, 30, 0, 0), (0.72, 26, 0, 0)],
        "leg_l": [(0.2, -20, 0, 0), (0.38, -24, 0, 0), (0.5, -55, 0, 0), (0.72, -50, 0, 0)],
    },
}

_JAB = {
    "torso": [(0.3, 6, -30, 0), (0.45, 16, 34, 0), (0.62, 12, 30, 0)],
    "head": [(0.3, -4, 22, 0), (0.45, -14, -26, 0), (0.62, -10, -22, 0)],
    "arm_r": [(0, -40, 0, -10), (0.3, 20, 0, -25), (0.45, -95, 15, 0), (0.62, -92, 12, 0)],
    "arm_l": [(0, -70, 0, 20), (0.3, -80, 10, 15), (0.45, -50, -10, 25), (0.62, -55, -8, 22)],
    "leg_r": [(0.3, 14, 0, 0), (0.45, 20, 0, 0), (0.62, 18, 0, 0)],
    "leg_l": [(0.3, -14, 0, 0), (0.45, -34, 0, 0), (0.62, -30, 0, 0)],
}
FISTS = {
    # a straight right from a guard
    "attack1": _JAB,
    # the left follows from the other side
    "attack2": mirror(_JAB),
    # both fists raised together and brought down like a hammer, feet planted wide
    "attack3": {
        "torso": [(0.2, 10, 0, 0), (0.38, -22, 0, 0), (0.5, 44, 0, 0), (0.72, 38, 0, 0)],
        "head": [(0.2, -6, 0, 0), (0.38, -14, 0, 0), (0.5, -30, 0, 0), (0.72, -26, 0, 0)],
        "arm_r": [(0.2, 25, 0, -20), (0.38, -170, 0, 15), (0.5, -20, 0, -10), (0.72, -14, 0, -10)],
        "arm_l": [(0.2, 25, 0, 20), (0.38, -170, 0, -15), (0.5, -20, 0, 10), (0.72, -14, 0, 10)],
        "leg_r": [(0.2, -14, 0, -10), (0.38, -20, 0, -14), (0.5, -28, 0, -16), (0.72, -24, 0, -14)],
        "leg_l": [(0.2, 14, 0, 10), (0.38, 20, 0, 14), (0.5, 24, 0, 16), (0.72, 20, 0, 14)],
    },
}

KNIVES = {
    # low and quick: a backhand cut across the body
    "attack1": {
        "torso": [(0.3, 22, -24, 0), (0.45, 26, 28, 0), (0.62, 24, 24, 0)],
        "head": [(0.3, -16, 18, 0), (0.45, -20, -20, 0), (0.62, -18, -18, 0)],
        "arm_r": [(0, -30, 0, -10), (0.3, -100, -60, -20), (0.45, -30, 60, 20), (0.62, -25, 55, 18)],
        "arm_l": [(0, -30, 0, 10), (0.3, -40, 20, 30), (0.45, 20, 0, 40), (0.62, 15, 0, 35)],
        "leg_r": [(0.3, -28, 0, -6), (0.45, -40, 0, -8), (0.62, -36, 0, -6)],
        "leg_l": [(0.3, 24, 0, 6), (0.45, 30, 0, 8), (0.62, 26, 0, 6)],
    },
    # both blades raised wide and crossed down in an X
    "attack2": {
        "torso": [(0.3, 10, 0, 0), (0.45, 30, 0, 0), (0.62, 26, 0, 0)],
        "head": [(0.3, -6, 0, 0), (0.45, -22, 0, 0), (0.62, -18, 0, 0)],
        "arm_r": [(0.3, -150, 0, -50), (0.45, -10, 30, 45), (0.62, -5, 25, 40)],
        "arm_l": [(0.3, -150, 0, 50), (0.45, -10, -30, -45), (0.62, -5, -25, -40)],
        "leg_r": [(0.3, -10, 0, -10), (0.45, -36, 0, -12), (0.62, -32, 0, -10)],
        "leg_l": [(0.3, 10, 0, 10), (0.45, 30, 0, 12), (0.62, 26, 0, 10)],
    },
    # crouched almost to the ground, then a lunge with both points forward
    "attack3": {
        "torso": [(0.2, 30, -20, 0), (0.38, 10, -30, 0), (0.5, 40, 15, 0), (0.72, 36, 12, 0)],
        "head": [(0.2, -20, 12, 0), (0.38, -8, 20, 0), (0.5, -32, -10, 0), (0.72, -28, -8, 0)],
        "arm_r": [(0.2, 30, 0, -30), (0.38, 40, 0, -40), (0.5, -15, 10, 0), (0.72, -12, 8, 0)],
        "arm_l": [(0.2, 30, 0, 30), (0.38, 40, 0, 40), (0.5, -15, -10, 0), (0.72, -12, -8, 0)],
        "leg_r": [(0.2, -40, 0, 0), (0.38, -55, 0, 0), (0.5, -60, 0, 0), (0.72, -55, 0, 0)],
        "leg_l": [(0.2, 20, 0, 0), (0.38, 30, 0, 0), (0.5, 45, 0, 0), (0.72, 40, 0, 0)],
    },
}

MAGECRAFT = {
    # a palm thrust out toward the foe, the other hand drawn to the chest
    "attack1": {
        "torso": [(0.3, -6, -20, 0), (0.45, 10, 18, 0), (0.62, 8, 14, 0)],
        "head": [(0.3, 4, 14, 0), (0.45, -8, -14, 0), (0.62, -6, -10, 0)],
        "arm_r": [(0, -20, 0, -6), (0.3, -40, -20, -35), (0.45, -100, 6, -4), (0.62, -96, 6, -4)],
        "arm_l": [(0, -10, 0, 6), (0.3, -50, 0, -20), (0.45, -20, 0, 25), (0.62, -18, 0, 22)],
        "leg_r": [(0.3, 8, 0, 0), (0.45, 14, 0, 0), (0.62, 12, 0, 0)],
        "leg_l": [(0.3, -8, 0, 0), (0.45, -22, 0, 0), (0.62, -20, 0, 0)],
    },
    # the left hand traces an arc across the front and releases at its end
    "attack2": {
        "torso": [(0.3, -4, 24, 0), (0.45, 8, -26, 0), (0.62, 6, -22, 0)],
        "head": [(0.3, 2, -16, 0), (0.45, -6, 18, 0), (0.62, -4, 14, 0)],
        "arm_l": [(0, -10, 0, 6), (0.3, -110, 40, 30), (0.45, -85, -50, 10), (0.62, -80, -45, 8)],
        "arm_r": [(0, -20, 0, -6), (0.3, -30, 0, -15), (0.45, -10, 0, -35), (0.62, -8, 0, -30)],
        "leg_r": [(0.3, -6, 0, 0), (0.45, 14, 0, 0), (0.62, 12, 0, 0)],
        "leg_l": [(0.3, 6, 0, 0), (0.45, -20, 0, 0), (0.62, -18, 0, 0)],
    },
    # both hands lifted high to gather, then thrust out together
    "attack3": {
        "torso": [(0.2, -14, 0, 0), (0.38, -18, 0, 0), (0.5, 16, 0, 0), (0.72, 12, 0, 0)],
        "head": [(0.2, -12, 0, 0), (0.38, -16, 0, 0), (0.5, -10, 0, 0), (0.72, -8, 0, 0)],
        "arm_r": [(0.2, -150, 0, -35), (0.38, -170, 0, -25), (0.5, -95, 0, -8), (0.72, -92, 0, -8)],
        "arm_l": [(0.2, -150, 0, 35), (0.38, -170, 0, 25), (0.5, -95, 0, 8), (0.72, -92, 0, 8)],
        "leg_r": [(0.38, 6, 0, 0), (0.5, 16, 0, 0), (0.72, 14, 0, 0)],
        "leg_l": [(0.38, -6, 0, 0), (0.5, -26, 0, 0), (0.72, -22, 0, 0)],
    },
}

BOW = {
    # side-on, bow arm out, the string hand snaps back as the arrow goes
    "attack1": {
        "torso": [(0.3, 0, -40, 0), (0.45, 0, -40, 0), (0.62, -4, -36, 0)],
        "head": [(0.3, 0, 36, 0), (0.45, 0, 36, 0), (0.62, 0, 32, 0)],
        "arm_l": [(0, -20, 0, 0), (0.3, -92, 38, 0), (0.45, -92, 38, 0), (0.62, -90, 34, 0)],
        "arm_r": [(0.3, -92, 55, 0), (0.4, -92, 40, 0), (0.45, -75, -15, -35), (0.62, -70, -12, -32)],
        "leg_r": [(0.3, 16, 0, -6), (0.45, 16, 0, -6), (0.62, 14, 0, -6)],
        "leg_l": [(0.3, -16, 0, 6), (0.45, -16, 0, 6), (0.62, -14, 0, 6)],
    },
    # aimed high, loosed on a step back
    "attack2": {
        "torso": [(0.3, -12, -40, 0), (0.45, -14, -38, 0), (0.62, -10, -34, 0)],
        "head": [(0.3, -6, 36, 0), (0.45, -8, 34, 0), (0.62, -6, 30, 0)],
        "arm_l": [(0, -20, 0, 0), (0.3, -118, 38, 0), (0.45, -118, 38, 0), (0.62, -112, 34, 0)],
        "arm_r": [(0.3, -118, 55, 0), (0.4, -118, 40, 0), (0.45, -100, -15, -35), (0.62, -95, -12, -32)],
        "leg_r": [(0.3, 24, 0, -6), (0.45, 30, 0, -6), (0.62, 26, 0, -6)],
        "leg_l": [(0.3, -8, 0, 6), (0.45, -4, 0, 6), (0.62, -4, 0, 6)],
    },
    # a long full draw held, and a heavy loose that rocks the archer back
    "attack3": {
        "torso": [(0.2, 0, -44, 0), (0.38, -4, -46, 0), (0.5, -14, -30, 0), (0.72, -10, -28, 0)],
        "head": [(0.2, 0, 40, 0), (0.38, 0, 42, 0), (0.5, -6, 28, 0), (0.72, -4, 26, 0)],
        "arm_l": [(0.2, -92, 42, 0), (0.38, -92, 44, 0), (0.5, -100, 30, 0), (0.72, -96, 28, 0)],
        "arm_r": [(0.2, -92, 60, 0), (0.38, -92, 30, -6), (0.5, -60, -25, -45), (0.72, -55, -20, -40)],
        "leg_r": [(0.2, 18, 0, -8), (0.38, 20, 0, -8), (0.5, 30, 0, -8), (0.72, 26, 0, -8)],
        "leg_l": [(0.2, -18, 0, 8), (0.38, -20, 0, 8), (0.5, -10, 0, 8), (0.72, -10, 0, 8)],
    },
}

# a chambered front kick, arms flung out for balance
KICK = {
    "torso": [(0.2, -6, -14, 0), (0.38, -10, -20, 0), (0.5, -22, 10, 0), (0.72, -18, 8, 0)],
    "head": [(0.2, 4, 10, 0), (0.38, 6, 14, 0), (0.5, 14, -8, 0), (0.72, 12, -6, 0)],
    "arm_r": [(0.2, -30, 0, -20), (0.38, -40, 0, -30), (0.5, 20, 0, -40), (0.72, 15, 0, -35)],
    "arm_l": [(0.2, -50, 0, 25), (0.38, -60, 0, 35), (0.5, -40, 0, 45), (0.72, -35, 0, 40)],
    "leg_r": [(0.2, -20, 0, 0), (0.38, 30, 0, 0), (0.5, -100, 0, 0), (0.72, -92, 0, 0)],
    "leg_l": [(0.2, 4, 0, 0), (0.38, 6, 0, 0), (0.5, 12, 0, 0), (0.72, 10, 0, 0)],
}

STYLES = {"sword": SWORD, "spear": SPEAR, "fists": FISTS, "knives": KNIVES, "magecraft": MAGECRAFT, "bow": BOW}

FIGHTERS = {
    "sword": ["altera", "arthur", "artoria_alter", "gawain", "lancelot_saber", "lord_logres", "mordred", "nero",
              "richard", "siegfried", "iskandar", "lancelot_berserker", "taiga", "metatron_jeanne", "hippolyta",
              "fran", "lilith"],
    "spear": ["achilles", "astolfo", "diarmuid", "karna", "vlad_apocrypha", "jeanne", "enkidu", "nemo_noah", "morgan"],
    "fists": ["araya_souren", "arcueid", "soujuurou", "mash"],
    "knives": ["angra_mainyu", "assassin_alamut", "ciel", "emiya_assassin", "hassan_true", "jack", "kirei_assassin",
               "shiki_ryougi", "shiki_tohno", "watcher"],
    "magecraft": ["alice_kuonji", "aoko", "dumas", "gilles", "gilgamesh", "oberon", "prelati", "sakura_alter",
                  "semiramis", "shinji", "tamamo", "touko_aozaki", "tsubaki", "u_olga_marie", "zelretch", "zouken"],
    "bow": ["alcides", "orion", "robin_hood"],
}
# moves that differ from the Servant's style
SPECIAL = {("alcides", "attack3"): KICK}

DEFAULT_TICKS = {"attack1": 12, "attack2": 12, "attack3": 16}
# Servants whose basic attacks are built by a helper rather than act(...)
TICKS = {"alice_kuonji": (10, 12, 16), "touko_aozaki": (9, 12, 17)}


def snake(name):
    return re.sub(r"(?<!^)([A-Z])", r"_\1", name).lower()


def action_ticks():
    """Servant id -> {attack: duration in ticks}, read from the entity classes."""
    out = {}
    for path in glob.glob(os.path.join(JAVA, "**", "*Entity.java"), recursive=True):
        with open(path, encoding="utf-8") as f:
            src = f.read()
        sid = snake(os.path.basename(path)[:-len("Entity.java")])
        ticks = {}
        for k in DEFAULT_TICKS:
            m = re.search(r'act\("' + k + r'",\s*(\d+)\)', src)
            if m:
                ticks[k] = int(m.group(1))
        out[sid] = ticks
    for sid, (a, b, c) in TICKS.items():
        out[sid] = {"attack1": a, "attack2": b, "attack3": c}
    return out


def at(frames, t):
    """The (x, y, z) of a track at time t, linearly between its frames."""
    pts = ([(0, 0, 0, 0)] if frames[0][0] != 0 else []) + list(frames) + [(1.0, 0, 0, 0)]
    for (t0, *a), (t1, *b) in zip(pts, pts[1:]):
        if t0 <= t <= t1:
            f = 0 if t1 == t0 else (t - t0) / (t1 - t0)
            return [p + (q - p) * f for p, q in zip(a, b)]
    return [0, 0, 0]


def hip_drop(move, leg=12.0):
    """Straight legs swung out of plumb lift the feet off the ground: lower the hips so the nearer foot stays down."""
    legs = [move[b] for b in ("leg_r", "leg_l") if b in move]
    if not legs:
        return []
    times = sorted({f[0] for track in legs for f in track if 0 < f[0] < 1})
    out = []
    for t in times:
        reach = max(math.cos(math.radians(x)) * math.cos(math.radians(z)) for x, _, z in (at(track, t) for track in legs))
        out.append((t, 0, -round(leg * (1 - reach), 2), 0))
    return out


def track_frames(frames, length):
    keyed = OrderedDict()
    if frames[0][0] != 0:
        frames = [(0, 0, 0, 0)] + list(frames)
    for t, x, y, z in list(frames) + [(1.0, 0, 0, 0)]:
        stamp = f"{round(t * length, 3):g}"
        key = stamp if "." in stamp else stamp + ".0"
        assert key not in keyed, (key, frames)
        frame = OrderedDict(vector=[x, y, z])
        if t in EASE:
            frame["easing"] = EASE[t]
        keyed[key] = frame
    return keyed


def build(move, ticks):
    """A GeckoLib animation for the move, stretched to the action's length."""
    length = round(ticks / 20, 3)
    bones = OrderedDict()
    drop = hip_drop(move)
    if drop:
        bones["hips"] = OrderedDict(position=track_frames(drop, length))
    for bone in ("torso", "head", "arm_r", "arm_l", "leg_r", "leg_l"):
        frames = move.get(bone)
        if frames:
            bones[bone] = OrderedDict(rotation=track_frames(frames, length))
    anim = OrderedDict()
    anim["animation_length"] = length
    anim["bones"] = bones
    return anim


def main():
    with open(os.path.join(ANIMS, "arthur.animation.json"), encoding="utf-8") as f:
        template = json.load(f)["animations"]
    shared = {k: template[k] for k in DEFAULT_TICKS}
    durations = action_ticks()
    styled = {sid: style for style, ids in FIGHTERS.items() for sid in ids}
    changed = []
    for path in sorted(glob.glob(os.path.join(ANIMS, "*.animation.json"))):
        sid = os.path.basename(path).replace(".animation.json", "")
        style = styled.get(sid)
        if not style:
            continue
        with open(path, "rb") as f:
            raw = f.read().decode("utf-8")
        data = json.loads(raw, object_pairs_hook=OrderedDict)
        anims = data["animations"]
        # only the shared template is replaced; once styled, a rerun rebuilds the styled moves
        if anims.get("attack1") != shared["attack1"] and anims.get("attack1", {}).get("animation_length") is None:
            print(f"{sid}: hand-made attacks kept")
            continue
        for k in DEFAULT_TICKS:
            move = SPECIAL.get((sid, k), STYLES[style][k])
            anims[k] = build(move, durations.get(sid, {}).get(k, DEFAULT_TICKS[k]))
        with open(path, "wb") as f:
            f.write(dump_like(raw, data).encode("utf-8"))
        changed.append(sid)
    print(f"{len(changed)} Servants given styled combos")
    missing = sorted(set(styled) - set(changed))
    if missing:
        print("not found:", missing)


if __name__ == "__main__":
    main()
