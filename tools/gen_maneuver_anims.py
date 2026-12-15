"""Adds the shared combat maneuvers (dash, evade, leap, air_raid, bind, exchange, riposte, pursuit, standoff) to
every Servant animation file.

Every Servant model has the humanoid bones head/torso/arm_r/arm_l/leg_r/leg_l, so one set of keyframes serves all of
them. Run from the repository root:  python tools/gen_maneuver_anims.py
"""
import glob
import json
from collections import OrderedDict


def track(*frames):
    """frames: (time, x, y, z) -> a GeckoLib rotation track."""
    return OrderedDict((f"{t:g}" if "." in f"{t:g}" else f"{t:g}.0", [x, y, z]) for t, x, y, z in frames)


def anim(length, bones):
    out = OrderedDict()
    out["animation_length"] = length
    out["bones"] = OrderedDict((b, OrderedDict(rotation=track(*frames))) for b, frames in bones.items())
    return out


MANEUVERS = OrderedDict()

# a low forward burst: body pitched hard into the run, arms swept back, one leg reaching
MANEUVERS["dash"] = anim(0.6, {
    "torso": [(0, 0, 0, 0), (0.08, 12, 0, 0), (0.15, 32, 0, 0), (0.45, 28, 0, 0), (0.6, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.15, -24, 0, 0), (0.45, -20, 0, 0), (0.6, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.15, 58, 0, -22), (0.45, 50, 0, -16), (0.6, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.15, 58, 0, 22), (0.45, 50, 0, 16), (0.6, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.08, -25, 0, 0), (0.15, -48, 0, 0), (0.45, -40, 0, 0), (0.6, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.15, 42, 0, 0), (0.45, 36, 0, 0), (0.6, 0, 0, 0)],
})

# a side hop: the body leans away from the blow, arms flung out for balance
MANEUVERS["evade"] = anim(0.45, {
    "torso": [(0, 0, 0, 0), (0.05, 12, 0, -22), (0.25, 8, 0, -18), (0.45, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.05, 0, 0, 16), (0.25, 0, 0, 12), (0.45, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.05, -30, 0, -48), (0.25, -22, 0, -40), (0.45, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.05, -18, 0, 52), (0.25, -12, 0, 44), (0.45, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.05, -30, 0, -26), (0.25, -22, 0, -20), (0.45, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.05, 22, 0, 22), (0.25, 16, 0, 16), (0.45, 0, 0, 0)],
})

# crouch, spring, tuck at the top with the weapon raised, and bring it down as the feet land
MANEUVERS["leap"] = anim(1.3, {
    "torso": [(0, 0, 0, 0), (0.12, 26, 0, 0), (0.2, -16, 0, 0), (0.5, 20, 0, 0), (0.95, 10, 0, 0), (1.05, 32, 0, 0), (1.3, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.2, -18, 0, 0), (0.95, 10, 0, 0), (1.05, 18, 0, 0), (1.3, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.12, 40, 0, -15), (0.2, -150, 0, -10), (0.5, -160, 0, -5), (0.95, -172, 0, 0), (1.05, 42, 0, 0), (1.3, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.12, 40, 0, 15), (0.2, -140, 0, 10), (0.5, -150, 0, 5), (0.95, -162, 0, 0), (1.05, 32, 0, 0), (1.3, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.12, -42, 0, 0), (0.2, 20, 0, 0), (0.5, -72, 0, 0), (0.95, -30, 0, 0), (1.05, -52, 0, 0), (1.3, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.12, -40, 0, 0), (0.2, 26, 0, 0), (0.5, -60, 0, 0), (0.95, -20, 0, 0), (1.05, -46, 0, 0), (1.3, 0, 0, 0)],
})

# the launcher and the air combo: rising cut, three cuts in the air, and the downward slam
MANEUVERS["air_raid"] = anim(1.5, {
    "torso": [(0, 0, 0, 0), (0.1, 22, 0, 0), (0.18, -22, 0, 0), (0.4, 10, 0, 0), (0.47, 26, 0, 16), (0.62, 26, 0, -16),
              (0.77, 22, 0, 0), (0.85, -26, 0, 0), (0.92, 36, 0, 0), (1.2, 20, 0, 0), (1.5, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.18, -26, 0, 0), (0.6, 0, 0, 0), (0.92, 20, 0, 0), (1.5, 0, 0, 0)],
    "arm_r": [(0, 20, 0, -10), (0.1, 36, 0, -22), (0.18, -160, 0, -15), (0.4, -122, 0, -60), (0.47, 32, 0, 40),
              (0.55, -130, 0, 40), (0.62, 30, 0, -50), (0.7, -100, 0, 0), (0.77, 60, 0, 0), (0.85, -175, 0, 0),
              (0.92, 62, 0, 0), (1.2, 40, 0, 0), (1.5, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 10), (0.1, 30, 0, 20), (0.18, -120, 0, 15), (0.47, -40, 0, 30), (0.62, -60, 0, 20),
              (0.85, -165, 0, 0), (0.92, 50, 0, 0), (1.2, 30, 0, 0), (1.5, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.1, -32, 0, 0), (0.3, -62, 0, 0), (0.85, -72, 0, 0), (1.05, -42, 0, 0), (1.5, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.1, 30, 0, 0), (0.3, -32, 0, 0), (0.85, -50, 0, 0), (1.05, 20, 0, 0), (1.5, 0, 0, 0)],
})


# blades locked: both arms pressed forward, the body leaning into the bind, feet braced
MANEUVERS["bind"] = anim(1.2, {
    "torso": [(0, 0, 0, 0), (0.1, 22, 0, 0), (0.6, 26, 0, 4), (1.0, 22, 0, -4), (1.2, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.1, -16, 0, 0), (1.0, -18, 0, 0), (1.2, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.1, -86, 0, 18), (0.6, -80, 0, 22), (1.0, -88, 0, 16), (1.2, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.1, -82, 0, -24), (0.6, -76, 0, -28), (1.0, -84, 0, -22), (1.2, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.1, -34, 0, 0), (1.0, -30, 0, 0), (1.2, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.1, 34, 0, 0), (1.0, 30, 0, 0), (1.2, 0, 0, 0)],
})

# an exchange of cuts: the sword arm whips from high right to low left and back, every 0.15 s, the body twisting
# into each cut and the off hand balancing against it
def _exchange():
    arm_r, arm_l, torso = [(0, 0, 0, 0), (0.05, -100, 0, -55)], [(0, 0, 0, 0), (0.05, -40, 0, 30)], [(0, 0, 0, 0), (0.05, 14, 16, 0)]
    t = 0.05
    for k in range(9):
        t += 0.15
        high = k % 2 == 1
        arm_r.append((round(t, 2), -112 if high else -58, 0, -58 if high else 48))
        arm_l.append((round(t, 2), -46 if high else -30, 0, 34 if high else 18))
        torso.append((round(t, 2), 14, 16 if high else -18, 0))
    arm_r.append((1.5, 0, 0, 0))
    arm_l.append((1.5, 0, 0, 0))
    torso.append((1.5, 0, 0, 0))
    return anim(1.5, {
        "torso": torso,
        "head": [(0, 0, 0, 0), (0.05, -10, 0, 0), (1.4, -10, 0, 0), (1.5, 0, 0, 0)],
        "arm_r": arm_r,
        "arm_l": arm_l,
        "leg_r": [(0, 0, 0, 0), (0.05, -30, 0, -6), (0.7, -24, 0, -10), (1.35, -30, 0, -6), (1.5, 0, 0, 0)],
        "leg_l": [(0, 0, 0, 0), (0.05, 28, 0, 6), (0.7, 22, 0, 10), (1.35, 28, 0, 6), (1.5, 0, 0, 0)],
    })


MANEUVERS["exchange"] = _exchange()

# the riposte: a low turn out of the slip, the blade drawn back across the body, one flat sweeping cut, recover
MANEUVERS["riposte"] = anim(0.6, {
    "torso": [(0, 0, 0, 0), (0.05, 24, -30, 0), (0.15, 18, 36, 0), (0.3, 16, 30, 0), (0.6, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.05, -16, 18, 0), (0.15, -12, -10, 0), (0.6, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.05, -78, 0, -78), (0.15, -86, 0, 62), (0.3, -70, 0, 54), (0.6, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.05, -20, 0, 40), (0.15, -10, 0, -30), (0.3, -8, 0, -24), (0.6, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.05, -48, 0, 0), (0.15, -36, 0, -10), (0.3, -30, 0, -8), (0.6, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.05, 30, 0, 0), (0.15, 34, 0, 10), (0.3, 30, 0, 8), (0.6, 0, 0, 0)],
})


def dump_like(raw, data):
    """Writes data in the same layout the file already uses (newline, indent, trailing newline)."""
    nl = "\r\n" if "\r\n" in raw else "\n"
    lines = raw.split(nl)
    if len(lines) < 3:
        return json.dumps(data, ensure_ascii=False, separators=(",", ":")) + (nl if raw.endswith(nl) else "")
    indent = len(lines[1]) - len(lines[1].lstrip(" "))
    return json.dumps(data, ensure_ascii=False, indent=indent).replace("\n", nl) + (nl if raw.endswith(nl) else "")


# the chase: crouched and pitched into a flash step, then a two-handed cut brought down from over the head
MANEUVERS["pursuit"] = anim(0.9, {
    "torso": [(0, 0, 0, 0), (0.1, 34, 0, 0), (0.4, 30, 0, 0), (0.5, -10, 0, 0), (0.6, 40, 0, 0), (0.75, 30, 0, 0), (0.9, 0, 0, 0)],
    "head": [(0, 0, 0, 0), (0.1, -28, 0, 0), (0.5, -10, 0, 0), (0.6, -20, 0, 0), (0.9, 0, 0, 0)],
    "arm_r": [(0, 0, 0, 0), (0.1, 50, 0, -20), (0.4, 46, 0, -14), (0.5, -175, 0, -8), (0.6, 30, 0, -4), (0.75, 24, 0, 0), (0.9, 0, 0, 0)],
    "arm_l": [(0, 0, 0, 0), (0.1, 50, 0, 20), (0.4, 46, 0, 14), (0.5, -165, 0, 8), (0.6, 24, 0, 4), (0.75, 18, 0, 0), (0.9, 0, 0, 0)],
    "leg_r": [(0, 0, 0, 0), (0.1, -50, 0, 0), (0.4, -44, 0, 0), (0.5, -20, 0, 0), (0.6, -56, 0, 0), (0.9, 0, 0, 0)],
    "leg_l": [(0, 0, 0, 0), (0.1, 40, 0, 0), (0.4, 34, 0, 0), (0.5, 10, 0, 0), (0.6, 36, 0, 0), (0.9, 0, 0, 0)],
})


def _standoff():
    """Low guard with the weapon held out towards the foe, knees bent, feet crossing and uncrossing as the body
    steps sideways; the torso stays square to the enemy."""
    length, step = 1.6, 0.4
    times = [round(i * step / 2, 2) for i in range(int(length / (step / 2)) + 1)]
    legs_r, legs_l = [], []
    for i, t in enumerate(times):
        out = 14 if i % 2 else -6
        legs_r.append((t, -24, 0, -out))
        legs_l.append((t, -18, 0, out))
    return anim(length, {
        "torso": [(0, 0, 0, 0), (0.2, 14, -14, 0), (0.8, 12, -10, 0), (1.4, 14, -14, 0), (1.6, 0, 0, 0)],
        "head": [(0, 0, 0, 0), (0.2, -10, 14, 0), (1.4, -8, 12, 0), (1.6, 0, 0, 0)],
        "arm_r": [(0, 0, 0, 0), (0.2, -58, 0, -6), (0.8, -54, 0, -10), (1.4, -58, 0, -6), (1.6, 0, 0, 0)],
        "arm_l": [(0, 0, 0, 0), (0.2, -42, 0, 18), (0.8, -38, 0, 22), (1.4, -42, 0, 18), (1.6, 0, 0, 0)],
        "leg_r": legs_r,
        "leg_l": legs_l,
    })


MANEUVERS["standoff"] = _standoff()


def main():
    changed = 0
    for path in sorted(glob.glob("src/main/resources/assets/grailwar/animations/entity/*.animation.json")):
        with open(path, "rb") as f:
            raw = f.read().decode("utf-8")
        data = json.loads(raw, object_pairs_hook=OrderedDict)
        anims = data.get("animations", {})
        if "attack_flank" not in anims:
            continue  # not a Servant
        for name, body in MANEUVERS.items():
            anims[name] = body
        with open(path, "wb") as f:
            f.write(dump_like(raw, data).encode("utf-8"))
        changed += 1
    print(f"maneuvers written to {changed} animation files")


if __name__ == "__main__":
    main()
