"""Keyframe animation DSL -> GeckoLib animation JSON.

Conventions (verified in Blockbench / GeckoLib, degrees):
  rotation X-  swings a hanging limb forward (arm raises toward the front);  X+ bends torso/head forward
  rotation Z+  raises the RIGHT arm outward (left arm: Z-)
  rotation Y+  turns a forward-pointing vector toward the entity's right
  position     x+ = entity's right, y+ = up, z+ = backward   (units: model pixels, 16 = 1 block)
A weapon held in a hand points forward (-Z) when the arm hangs; its elevation above horizontal is
-(sum of X rotations along arm -> forearm -> hand -> weapon).
Every movement loop keys the head so the additive head-look in ServantGeoModel never accumulates.
"""
import json
import math
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "grailwar")
GEO = os.path.join(ROOT, "geo", "entity")
OUT = os.path.join(ROOT, "animations", "entity")

TAU = math.pi * 2
ZERO = (0.0, 0.0, 0.0)
SKIP = "skip"   # pose value: leave this bone un-keyed at this tick (another track drives it)


def sn(p):
    return math.sin(p * TAU)


def cs(p):
    return math.cos(p * TAU)


def geo_bones(name):
    with open(os.path.join(GEO, name + ".geo.json"), encoding="utf-8") as f:
        g = json.load(f)
    return {b["name"] for b in g["minecraft:geometry"][0]["bones"]}


# ---------------------------------------------------------------------------- pose values
def norm(v):
    """bone value -> (rot, pos) ; accepts (x,y,z) | {'r':..,'p':..}"""
    if v is None or v is SKIP:
        return ZERO, None
    if isinstance(v, dict):
        return tuple(v.get("r", ZERO)), (tuple(v["p"]) if "p" in v else None)
    return tuple(v), None


def rp(r=ZERO, p=ZERO, e=None):
    d = {"r": tuple(r), "p": tuple(p)}
    if e:
        d["e"] = e
    return d


def re(r, e):
    """rotation with a per-bone easing override (e.g. 'step' to unwind a 360 spin invisibly)."""
    return {"r": tuple(r), "e": e}


def P(*poses, **kw):
    """merge poses left -> right (later wins per bone)."""
    out = {}
    for p in poses:
        out.update(p)
    out.update(kw)
    return out


def add(base, **offs):
    """componentwise sum: base pose + offsets (rotations and positions)."""
    out = dict(base)
    for b, v in offs.items():
        if out.get(b) is SKIP:
            continue
        r0, p0 = norm(out.get(b))
        r1, p1 = norm(v)
        r = tuple(a + c for a, c in zip(r0, r1))
        if p0 is None and p1 is None:
            out[b] = r
        else:
            p0 = p0 or ZERO
            p1 = p1 or ZERO
            out[b] = {"r": r, "p": tuple(a + c for a, c in zip(p0, p1))}
    return out


def scale_pose(pose, k):
    out = {}
    for b, v in pose.items():
        r, p = norm(v)
        r = tuple(x * k for x in r)
        out[b] = {"r": r, "p": tuple(x * k for x in p)} if p else r
    return out


def lerp_pose(a, b, t):
    out = {}
    for bone in set(a) | set(b):
        ra, pa = norm(a.get(bone))
        rb, pb = norm(b.get(bone))
        r = tuple(x + (y - x) * t for x, y in zip(ra, rb))
        if pa or pb:
            pa = pa or ZERO
            pb = pb or ZERO
            out[bone] = {"r": r, "p": tuple(x + (y - x) * t for x, y in zip(pa, pb))}
        else:
            out[bone] = r
    return out


def arm(side, a, f=ZERO, elev=None, h=ZERO, wy=0.0, wz=0.0, w=None):
    """Arm chain. elev: wanted weapon elevation (deg above forward horizontal) -> weapon X solved."""
    a, f, h = tuple(a), tuple(f), tuple(h)
    out = {f"arm_{side}": a, f"forearm_{side}": f, f"hand_{side}": h}
    if w is not None:
        out[f"weapon_{side}"] = tuple(w)
    elif elev is not None:
        out[f"weapon_{side}"] = (-elev - a[0] - f[0] - h[0], wy, wz)
    return out


def R(a, f=ZERO, elev=None, **kw):
    return arm("r", a, f, elev, **kw)


def L(a, f=ZERO, elev=None, **kw):
    return arm("l", a, f, elev, **kw)


def legs(r=ZERO, rs=0.0, l=ZERO, ls=0.0, hip=None, hips_r=ZERO):
    """thigh rotations + knee bend (shin X+). hip: hips position (x,y,z)."""
    out = {"leg_r": tuple(r), "shin_r": (rs, 0, 0), "leg_l": tuple(l), "shin_l": (ls, 0, 0)}
    if hip is not None:
        out["hips"] = {"r": tuple(hips_r), "p": tuple(hip)}
    else:
        out["hips"] = {"r": tuple(hips_r), "p": ZERO}
    return out


# common stances
def st_neutral(drop=0.0):
    return legs((0, 0, 1), 0, (0, 0, -1), 0, hip=(0, -drop, 0))


def st_guard(drop=0.6, lead="l"):
    if lead == "l":
        return legs((14, 0, 3), 10, (-14, 0, -3), 12, hip=(0, -drop, 0))
    return legs((-14, 0, 3), 12, (14, 0, -3), 10, hip=(0, -drop, 0))


def st_lunge(depth=1.0, lead="r", fwd=1.5):
    d = depth
    if lead == "r":
        return legs((-38 * d, 0, 4), 42 * d, (30 * d, 0, -4), 12 * d, hip=(0, -2.4 * d, -fwd))
    return legs((30 * d, 0, 4), 12 * d, (-38 * d, 0, -4), 42 * d, hip=(0, -2.4 * d, -fwd))


def st_crouch(depth=1.0, spread=8):
    d = depth
    return legs((-40 * d, 0, spread), 70 * d, (-40 * d, 0, -spread), 70 * d, hip=(0, -3.6 * d, 0.6 * d))


def st_wide(drop=1.2, spread=12):
    return legs((-6, 0, spread), 14, (-6, 0, -spread), 14, hip=(0, -drop, 0))


def st_kneel():
    """kneeling on the left knee, right foot planted forward."""
    return legs((-88, 0, 4), 88, (2, 0, -4), 88, hip=(0, -6, 0.5))


# ---------------------------------------------------------------------------- animation
class Anim:
    def __init__(self, name, ticks, loop=False, bones=None, cloth=None):
        self.name = name
        self.ticks = ticks
        self.loop = loop
        self.bones = bones  # bones present in the model (None = no filtering)
        self.cloth = cloth  # fn(pose) -> pose with secondary motion filled in
        self.ch = {}

    def key(self, bone, chan, t, v, ease=None):
        if self.bones is not None and bone not in self.bones:
            return
        self.ch.setdefault(bone, {}).setdefault(chan, {})[round(t, 3)] = (tuple(float(x) for x in v), ease)

    def seq(self, keys, extra=()):
        """keys: [(tick, pose, ease)] - every bone named anywhere gets a key at every listed tick (rest if absent)."""
        if self.cloth:
            keys = [(t, self.cloth(p), e) for t, p, e in keys]
        names = set(extra)
        pos_bones = set()
        for _, pose, _ in keys:
            for b, v in pose.items():
                names.add(b)
                if norm(v)[1] is not None:
                    pos_bones.add(b)
        for t, pose, ease in keys:
            for b in names:
                v = pose.get(b)
                if v is SKIP:
                    continue
                e = v.get("e", ease) if isinstance(v, dict) else ease
                r, p = norm(v)
                self.key(b, "rotation", t, r, e)
                if b in pos_bones:
                    self.key(b, "position", t, p or ZERO, e)
        return self

    def sample(self, fn, n, t0=0.0, t1=None, ease=None):
        """samples fn(phase 0..1) -> pose at n+1 points between ticks t0..t1 (loops: whole length)."""
        t1 = self.ticks if t1 is None else t1
        keys = []
        for i in range(n + 1):
            ph = i / n
            keys.append((t0 + (t1 - t0) * ph, fn(ph), ease))
        return self.seq(keys)

    def spin(self, bone, axis, t0, t1, deg, steps=None, ease=None, base=ZERO):
        """continuous rotation of one bone (keys every ~90 deg so interpolation never takes the short way)."""
        steps = steps or max(2, int(abs(deg) / 80) + 1)
        for i in range(steps + 1):
            k = i / steps
            v = list(base)
            v[axis] += deg * k
            self.key(bone, "rotation", t0 + (t1 - t0) * k, v, ease)
        return self

    def to_json(self):
        bones = {}
        for b, chans in self.ch.items():
            bj = {}
            for c, keys in chans.items():
                kj = {}
                for t in sorted(keys):
                    v, e = keys[t]
                    vec = [round(v[0], 2), round(v[1], 2), round(v[2], 2)]
                    tt = round(t / 20.0, 4)
                    k = f"{tt:.4f}".rstrip("0")
                    if k.endswith("."):
                        k += "0"
                    kj[k] = {"vector": vec, "easing": e} if e else {"vector": vec}
                bj[c] = kj
            bones[b] = bj
        d = {"animation_length": round(self.ticks / 20.0, 4), "bones": bones}
        if self.loop:
            d["loop"] = True
        return d


def write(name, anims):
    os.makedirs(OUT, exist_ok=True)
    data = {"format_version": "1.8.0", "animations": {a.name: a.to_json() for a in anims}, "geckolib_format_version": 2}
    path = os.path.join(OUT, name + ".animation.json")
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, separators=(",", ":"))
    return path


# ---------------------------------------------------------------------------- secondary motion
def make_cloth(bones, base=None):
    """Fills cape / skirts / hair / sleeves from the body pose unless the pose sets them explicitly."""
    base = base or {}

    def rx(pose, b):
        return norm(pose.get(b))[0][0]

    def fn(pose):
        out = dict(pose)
        torso = rx(pose, "torso")
        head = rx(pose, "head")
        hips_r = rx(pose, "hips")
        lr, ll = rx(pose, "leg_r"), rx(pose, "leg_l")
        hz = norm(pose.get("hips"))[1]
        drop = -(hz[1]) if hz else 0.0
        hz = hz if hz else None
        if "skirt_f" in bones and "skirt_f" not in pose:
            out["skirt_f"] = (min(0.0, min(lr, ll)) * 0.75 + base.get("skirt_f", 0), 0, 0)
        if "skirt_b" in bones and "skirt_b" not in pose:
            out["skirt_b"] = (max(0.0, max(lr, ll)) * 0.75 + base.get("skirt_b", 0) + drop * 2.0, 0, 0)
        if "cape" in bones and "cape" not in pose:
            out["cape"] = (max(-torso * 0.85 - hips_r, -6) + base.get("cape", 4), 0, 0)
        for hb in ("braid", "ponytail", "hair_long", "veil"):
            if hb in bones and hb not in pose:
                hang = -(torso + head + hips_r) * 0.8 + base.get(hb, 3)
                out[hb] = (max(hang, -8), 0, 0)
        for s in ("r", "l"):
            sl = f"sleeve_{s}"
            if sl in bones and sl not in pose:
                a = rx(pose, f"arm_{s}")
                if "forearm" in base.get("sleeve_parent", "arm"):
                    a += rx(pose, f"forearm_{s}")
                out[sl] = (max(min(-a * 0.25, 20), -10), 0, 0)
        return out

    return fn


# ---------------------------------------------------------------------------- locomotion
def idle_loop(guard, bones, cloth, ticks=60, amp=1.0, extra=None):
    def fn(ph):
        b = sn(ph)
        lag = sn(ph - 0.18)
        o = dict(torso=(1.3 * b * amp, 0, 0), head=(-0.9 * b * amp, 0, 0.4 * sn(ph * 0.5)),
                 arm_r=(0.8 * b * amp, 0, 1.4 * b * amp), arm_l=(0.8 * b * amp, 0, -1.4 * b * amp),
                 forearm_r=(-1.0 * b * amp, 0, 0), forearm_l=(-1.0 * b * amp, 0, 0))
        p = add(guard, **o)
        p = cloth(p)
        sway = dict(cape=(2.2 * lag, 0, 0.6 * sn(ph * 0.5)), braid=(2.5 * lag, 0, 1.5 * sn(ph * 0.5 + 0.2)),
                    ponytail=(2.5 * lag, 0, 1.5 * sn(ph * 0.5 + 0.2)), hair_long=(1.8 * lag, 0, 0.8 * sn(ph * 0.5)),
                    veil=(1.5 * lag, 0, 0), skirt_f=(-0.8 * lag, 0, 0), skirt_b=(0.8 * lag, 0, 0))
        p = add(p, **{k: v for k, v in sway.items() if k in p})
        if extra:
            p = extra(p, ph)
        return p

    a = Anim("idle", ticks, loop=True, bones=bones)
    return a.sample(fn, 12)


def walk_loop(guard, bones, cloth, carry=None, ticks=20, stride=26, arm_swing=20, lean=3, extra=None, name="walk",
              bob=0.6, knee=34):
    """carry: pose for the weapon arm(s) while walking; arms not in carry swing freely."""
    carry = carry or {}

    def fn(ph):
        s, c = sn(ph), cs(ph)
        p = {}
        p.update(dict(torso=(lean, 5 * s, 0), head=(-lean * 0.7, -4 * s, 0)))
        p.update(legs((-stride * s, 0, 1), 6 + knee * max(0.0, c), (stride * s, 0, -1), 6 + knee * max(0.0, -c),
                      hip=(0, (c * c) * bob - bob, 0), hips_r=(0, -4 * s, 0)))
        p["arm_r"] = (arm_swing * s, 0, 4)
        p["forearm_r"] = (-12 - 8 * max(0.0, -s), 0, 0)
        p["arm_l"] = (-arm_swing * s, 0, -4)
        p["forearm_l"] = (-12 - 8 * max(0.0, s), 0, 0)
        for b, v in carry.items():
            r, _ = norm(v)
            if b.startswith("arm_"):
                sw = s if b == "arm_r" else -s
                r = (r[0] + sw * arm_swing * 0.25, r[1], r[2])
            p[b] = r
        p = cloth(p)
        flap = dict(cape=(5 + 2 * sn(ph * 2), 0, 0), braid=(4 + 3 * sn(ph * 2 - 0.1), 0, 2 * s),
                    ponytail=(4 + 3 * sn(ph * 2 - 0.1), 0, 2 * s), hair_long=(3 + 2 * sn(ph * 2), 0, 0))
        p = add(p, **{k: v for k, v in flap.items() if k in p})
        if extra:
            p = extra(p, ph)
        return p

    a = Anim(name, ticks, loop=True, bones=bones)
    return a.sample(fn, 16)


def run_loop(guard, bones, cloth, carry=None, ticks=12, stride=50, lean=14, extra=None, arm_swing=42):
    carry = carry or {}

    def fn(ph):
        s, c = sn(ph), cs(ph)
        p = {}
        p.update(dict(torso=(lean, 8 * s, 0), head=(-lean * 0.8, -6 * s, 0)))
        p.update(legs((-stride * s - 8, 0, 2), 12 + 85 * max(0.0, c), (stride * s - 8, 0, -2), 12 + 85 * max(0.0, -c),
                      hip=(0, (c * c) * 1.2 - 1.0, 0), hips_r=(0, -6 * s, 0)))
        p["arm_r"] = (arm_swing * s, 0, 6)
        p["forearm_r"] = (-55, 0, 0)
        p["arm_l"] = (-arm_swing * s, 0, -6)
        p["forearm_l"] = (-55, 0, 0)
        for b, v in carry.items():
            r, _ = norm(v)
            if b.startswith("arm_"):
                sw = s if b == "arm_r" else -s
                r = (r[0] + sw * arm_swing * 0.2, r[1], r[2])
            p[b] = r
        p = cloth(p)
        flare = dict(cape=(28 + 6 * sn(ph * 2), 0, 2 * s), braid=(30 + 6 * sn(ph * 2 - 0.1), 0, 4 * s),
                     ponytail=(32 + 6 * sn(ph * 2 - 0.1), 0, 4 * s), hair_long=(18 + 4 * sn(ph * 2), 0, 0),
                     veil=(20, 0, 0), skirt_b=(10, 0, 0))
        p = add(p, **{k: v for k, v in flare.items() if k in p})
        if extra:
            p = extra(p, ph)
        return p

    a = Anim("run", ticks, loop=True, bones=bones)
    return a.sample(fn, 12)


def tremble(pose, i, amt=1.0, bones=("torso", "arm_r", "arm_l")):
    """small deterministic jitter for 'straining' holds."""
    o = {}
    for j, b in enumerate(bones):
        k = math.sin(i * 2.3 + j * 1.7) * amt
        o[b] = (k, k * 0.5, -k * 0.6)
    return add(pose, **o)
