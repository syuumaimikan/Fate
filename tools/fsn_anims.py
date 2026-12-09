"""Fate/stay night servant animations (GeckoLib). Run: python fsn_anims.py [name ...]

Timings mirror the server-side action ticks (hit frames, dashes, NP phases) in entity/servant/*Entity.java.
"""
import sys

from anim_lib import (Anim, P, add, rp, R, L, legs, st_neutral, st_guard, st_lunge, st_crouch, st_wide, st_kneel,
                      idle_loop, walk_loop, run_loop, make_cloth, geo_bones, write, tremble, sn, cs, lerp_pose, ZERO)

EO = "easeoutsine"
EI = "easeinsine"
EIO = "easeinoutsine"
SNAP = "easeoutexpo"     # very fast start, settles: strikes
ACC = "easeinquad"       # accelerating into contact
BACK = "easeoutback"
CUB = "easeinoutcubic"


def ctx(name, base=None):
    bones = geo_bones(name)
    return bones, make_cloth(bones, base)


def A(name, ticks, bones, cloth, keys, loop=False):
    return Anim(name, ticks, loop=loop, bones=bones, cloth=cloth).seq(keys)


# ============================================================================ ARTHUR
def arthur():
    bones, cloth = ctx("arthur", {"cape": 4})
    G = P(dict(torso=(5, -10, 0), head=(-5, 10, 0)),
          R((-30, -10, 0), (-32, 0, 0), elev=38),
          L((-44, 42, 0), (-40, 0, 0)),
          st_guard(0.7, "l"))
    anims = [idle_loop(G, bones, cloth),
             walk_loop(G, bones, cloth, carry=R((-8, 0, 6), (-22, 0, 0), elev=-25)),
             run_loop(G, bones, cloth, carry=R((28, 0, 10), (-25, 0, 0), elev=-35))]

    # attack1: horizontal cut, right -> left (slash VFX at t5 starts on the right)
    wind = P(dict(torso=(2, 38, 0), head=(0, -30, 0)), R((-70, 75, 20), (-25, 0, 0), elev=6),
             L((-30, 40, 0), (-50, 0, 0)), st_guard(1.0, "l"))
    hit = P(dict(torso=(10, 0, 0), head=(0, 0, 0)), R((-82, 0, 8), (-10, 0, 0), elev=0),
            L((-55, 10, -10), (-30, 0, 0)), st_lunge(0.6, "r", 1.2))
    fol = P(dict(torso=(14, -40, 0), head=(-4, 30, 0)), R((-72, -80, 0), (-12, 0, 0), elev=-8),
            L((-20, -10, -25), (-40, 0, 0)), st_lunge(0.8, "r", 1.6))
    anims.append(A("attack1", 13, bones, cloth, [(0, G, None), (3, wind, EO), (5, hit, ACC), (7, fol, EO),
                                                 (9, fol, None), (13, G, EIO)]))
    # attack2: rising backhand, lower-left -> upper-right
    wind = P(dict(torso=(16, -42, 0), head=(-6, 32, 0)), R((-35, -70, -10), (-20, 0, 0), elev=-35),
             L((-15, 0, -20), (-45, 0, 0)), st_guard(1.4, "l"))
    hit = P(dict(torso=(6, 0, 0)), R((-95, 0, 10), (-10, 0, 0), elev=20), L((-30, 0, -30), (-40, 0, 0)),
            st_lunge(0.5, "r", 1.0))
    fol = P(dict(torso=(-6, 42, 0), head=(4, -30, 0)), R((-150, 60, 30), (-10, 0, 0), elev=70),
            L((10, 0, -35), (-30, 0, 0)), st_lunge(0.5, "r", 1.2))
    anims.append(A("attack2", 13, bones, cloth, [(0, G, None), (3, wind, EO), (5, hit, ACC), (7, fol, EO),
                                                 (9, fol, None), (13, G, EIO)]))
    # attack3: leaping overhead cleave (jump at t2, slash at t10)
    crouch = P(dict(torso=(25, 0, 0), head=(-20, 0, 0)), R((30, 20, 20), (-30, 0, 0), elev=-20),
               L((25, -20, -20), (-30, 0, 0)), st_crouch(0.8))
    air = P(dict(torso=(-14, 0, 0), head=(-10, 0, 0)), R((-168, 0, 12), (-8, 0, 0), elev=150),
            L((-165, 0, -12), (-8, 0, 0)), legs((-30, 0, 4), 50, (10, 0, -4), 60, hip=(0, 1, 0)))
    top = add(air, torso=(-6, 0, 0), arm_r=(-6, 0, 0), arm_l=(-6, 0, 0))
    hit = P(dict(torso=(30, 0, 0), head=(-18, 0, 0)), R((-78, 0, 6), (-8, 0, 0), elev=12),
            L((-75, 0, -6), (-8, 0, 0)), st_lunge(1.0, "r", 1.0))
    fol = P(dict(torso=(38, 0, 0), head=(-22, 0, 0)), R((-48, 0, 6), (-6, 0, 0), elev=-4),
            L((-46, 0, -6), (-6, 0, 0)), st_lunge(1.1, "r", 1.2))
    anims.append(A("attack3", 22, bones, cloth, [(0, G, None), (2, crouch, EO), (5, air, EO), (8, top, EIO),
                                                 (10, hit, ACC), (12, fol, EO), (15, fol, None), (22, G, EIO)]))
    # skill1: Mana Burst dash -> rising cut at t10
    dash = P(dict(torso=(34, 18, 0), head=(-28, -14, 0), cape=(55, 0, 0)), R((45, 25, 28), (-20, 0, 0), elev=-188),
             L((-40, 20, -10), (-40, 0, 0)), legs((-50, 0, 4), 40, (40, 0, -4), 30, hip=(0, -2.5, 0)))
    dash2 = add(dash, torso=(3, 0, 0), leg_r=(10, 0, 0), leg_l=(-10, 0, 0))
    hit = P(dict(torso=(10, -10, 0), cape=(30, 0, 0)), R((-90, -10, 10), (-10, 0, 0), elev=60),
            L((-20, 0, -30), (-30, 0, 0)), st_lunge(0.8, "r", 1.4))
    fol = P(dict(torso=(-8, -30, 0), cape=(20, 0, 0)), R((-160, -30, -5), (-8, 0, 0), elev=120),
            L((10, 0, -35), (-20, 0, 0)), st_lunge(0.6, "r", 1.4))
    anims.append(A("skill1", 16, bones, cloth, [(0, G, None), (2, dash, EO), (6, dash2, EIO), (8, dash, EIO),
                                                (10, hit, ACC), (12, fol, EO), (16, G, EIO)]))
    # skill2: gale release - wind gathered at the blade (t0-15), thrust at t16
    draw = P(dict(torso=(4, 38, 0), head=(-2, -34, 0)), R((22, 0, 18), (-82, 0, 0), elev=0),
             L((-82, 30, 0), (-8, 0, 0)), legs((18, 0, 6), 22, (-28, 0, -6), 30, hip=(0, -1.6, 0.5)))
    thrust = P(dict(torso=(16, -16, 0), head=(-12, 14, 0), cape=(30, 0, 0)), R((-86, -6, 0), (-4, 0, 0), elev=0),
               L((-15, 0, -35), (-30, 0, 0)), st_lunge(1.0, "r", 2.4))
    k = [(0, G, None), (5, draw, EO)]
    for i, t in enumerate(range(7, 15, 2)):
        k.append((t, tremble(draw, i, 0.8), EIO))
    k += [(14, add(draw, torso=(0, 6, 0), arm_r=(8, 0, 0)), EIO), (17, thrust, SNAP), (22, thrust, None), (28, G, EIO)]
    anims.append(A("skill2", 28, bones, cloth, k))
    # skill3: Avalon - the blade planted before the king, head bowed
    plant = P(dict(torso=(6, 0, 0), head=(14, 0, 0)), R((-38, 14, -8), (-28, 0, 0), elev=-90),
              L((-38, -16, 8), (-28, 0, 0)), st_wide(0.6, 5))
    rise = add(plant, head=(-22, 0, 0), torso=(-6, 0, 0))
    anims.append(A("skill3", 30, bones, cloth, [(0, G, None), (6, plant, CUB), (20, plant, None), (24, rise, EIO),
                                                (30, G, EIO)]))
    # np: Excalibur - raise (t4-12), hold the gathering light (to t54), downswing t56-58, beam to t90
    present = P(dict(torso=(0, 0, 0), head=(-6, 0, 0)), R((-48, 6, -12), (-62, 0, 0), elev=90),
                L((-50, -6, 12), (-58, 0, 0)), st_wide(0.8, 8))
    high = P(dict(torso=(-8, 0, 0), head=(-18, 0, 0), cape=(12, 0, 0)), R((-172, 0, 12), (-4, 0, 0), elev=90),
             L((-172, 0, -12), (-4, 0, 0)), st_wide(1.2, 10))
    coil = P(dict(torso=(-14, 0, 0), head=(-12, 0, 0), cape=(18, 0, 0)), R((-188, 0, 10), (-6, 0, 0), elev=96),
             L((-188, 0, -10), (-6, 0, 0)), legs((8, 0, 10), 22, (-14, 0, -10), 24, hip=(0, -1.8, 0.6)))
    swing = P(dict(torso=(24, 0, 0), head=(-24, 0, 0), cape=(45, 0, 0)), R((-92, 0, 8), (-8, 0, 0), elev=-6),
              L((-90, 0, -8), (-8, 0, 0)), st_lunge(1.1, "r", 2.0))
    k = [(0, G, None), (4, present, EIO), (12, high, CUB)]
    for i, t in enumerate(range(18, 50, 6)):
        k.append((t, tremble(add(high, torso=(-1 * (i % 2), 0, 0)), i, 0.6), EIO))
    k += [(53, coil, EIO), (56, lerp_pose(coil, swing, 0.55), ACC), (58, swing, SNAP)]
    for i, t in enumerate(range(62, 91, 4)):
        k.append((t, tremble(swing, i, 0.9), "linear"))
    k += [(94, add(swing, torso=(-10, 0, 0)), EIO), (100, G, EIO)]
    anims.append(A("np", 100, bones, cloth, k))
    # summon: kneeling knight with planted blade -> rises -> salutes -> guard
    kneel = P(dict(torso=(14, 0, 0), head=(28, 0, 0), cape=(-4, 0, 0)), R((-62, 4, -10), (-40, 0, 0), elev=-90),
              L((-60, -18, 10), (-40, 0, 0)), st_kneel())
    lift = add(kneel, head=(-28, 0, 0))
    stand = P(dict(torso=(0, 0, 0), head=(-4, 0, 0)), R((-36, 8, -10), (-30, 0, 0), elev=-90),
              L((-36, -14, 10), (-30, 0, 0)), st_neutral())
    salute = P(dict(torso=(-2, 0, 0), head=(-4, 0, 0)), R((-48, 4, -18), (-80, 0, 0), elev=90),
               L((2, 0, -6), (-10, 0, 0)), st_neutral())
    flourish = P(dict(torso=(4, 20, 0)), R((-30, 40, 38), (-10, 0, 0), elev=-28), L((-10, 0, -10), (-20, 0, 0)),
                 st_guard(0.4, "l"))
    anims.append(A("summon", 50, bones, cloth, [(0, kneel, None), (12, kneel, None), (16, lift, EIO), (26, stand, CUB),
                                                (33, salute, BACK), (39, salute, None), (43, flourish, EO), (50, G, EIO)]))
    return write("arthur", anims)


ALL = {"arthur": arthur}

if __name__ == "__main__":
    import fsn_anims_b
    ALL.update(fsn_anims_b.ALL)
    for n in sys.argv[1:] or list(ALL):
        print(n, "->", ALL[n]())
