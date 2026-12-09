"""Fate/strange Fake animations (phase 2) + heroic phantoms. Run: python tools/sf_anims.py [name ...]

Timings mirror the server-side action ticks in entity/servant/*Entity.java (hit frames, leaps, NP phases).
"""
import sys

from anim_lib import (Anim, P, add, rp, re, SKIP, R, L, legs, st_neutral, st_guard, st_lunge, st_crouch, st_wide, st_kneel,
                      idle_loop, walk_loop, run_loop, make_cloth, geo_bones, write, tremble, sn, cs, ZERO)
from fsn_anims import ctx, A, EO, EI, EIO, SNAP, ACC, BACK, CUB


def hold(k, pose, t0, t1, step=3, amt=0.6, grow=0.2):
    """straining hold: tremble keys between t0 and t1."""
    for i, t in enumerate(range(t0, t1, step)):
        k.append((t, tremble(pose, i, amt + i * grow), EIO))
    return k


# ============================================================================ ENKIDU
def enkidu():
    bones, cloth = ctx("enkidu", {"hair_long": 4})
    # feral low guard: spear trailing low in the right hand, left hand open like a claw
    G = P(dict(torso=(18, 22, 0), head=(-14, -20, 0)),
          R((-30, -10, 8), (-34, 0, 0), elev=6),
          L((-44, 30, -10), (-36, 0, 0)),
          legs((26, 0, 8), 40, (-34, 0, -8), 46, hip=(0, -2.6, 0)))
    anims = [idle_loop(G, bones, cloth, amp=1.5),
             walk_loop(G, bones, cloth, carry=R((-8, 0, 8), (-26, 0, 0), elev=4), lean=10),
             run_loop(G, bones, cloth, carry=R((18, 0, 12), (-30, 0, 0), elev=10), lean=28, stride=62)]
    # attack1: thrust (t4)
    pull = P(dict(torso=(10, 36, 0), head=(-8, -32, 0)), R((30, 0, 10), (-80, 0, 0), elev=-2), L((-62, 30, 0), (-20, 0, 0)),
             legs((28, 0, 6), 40, (-36, 0, -6), 46, hip=(0, -2.8, 0.8)))
    thr = P(dict(torso=(20, -10, 0), head=(-16, 10, 0), hair_long=(30, 0, 0)), R((-90, -4, 0), (-2, 0, 0), elev=-4),
            L((-20, 10, -40), (-30, 0, 0)), st_lunge(1.1, "l", 2.8))
    anims.append(A("attack1", 10, bones, cloth, [(0, G, None), (2, pull, EO), (4, thr, SNAP), (6, thr, None), (10, G, EIO)]))
    # attack2: wide sweep, right -> left (t7)
    wind = P(dict(torso=(8, 62, 0), head=(-6, -52, 0)), R((-85, 85, 0), (0, 0, 0), w=(85, 0, 0)), L((-20, 0, -20), (-30, 0, 0)),
             st_wide(1.4, 12))
    sweep = P(dict(torso=(12, -58, 0), head=(-6, 42, 0), hair_long=(20, 0, -20)), R((-85, -70, 0), (0, 0, 0), w=(85, 0, 0)),
              L((-10, 0, -30), (-30, 0, 0)), st_wide(1.7, 14))
    anims.append(A("attack2", 14, bones, cloth, [(0, G, None), (4, wind, EO), (7, sweep, SNAP), (9, sweep, None), (14, G, EIO)]))
    # attack3: the left palm slams the earth (t8) and spikes answer
    up = P(dict(torso=(-12, -10, 0), head=(-6, 0, 0)), R((-20, 0, 24), (-40, 0, 0), elev=30), L((-172, 0, -12), (-10, 0, 0)),
           st_wide(0.8, 10))
    slam = P(dict(torso=(52, 0, 0), head=(-40, 0, 0), hair_long=(-10, 0, 0)), R((10, 0, 30), (-30, 0, 0), elev=10),
             L((-72, 0, 0), (0, 0, 0)), st_crouch(1.25, 12))
    anims.append(A("attack3", 18, bones, cloth, [(0, G, None), (5, up, EO), (8, slam, ACC), (12, slam, None), (18, G, EIO)]))
    # skill1: beast leap - crouch, spring (t5), dive, land with the spear driven down (t14)
    crouch = P(dict(torso=(42, 0, 0), head=(-32, 0, 0)), R((20, 0, 20), (-50, 0, 0), elev=20), L((20, 0, -20), (-50, 0, 0)),
               st_crouch(1.35, 10))
    air = P(dict(torso=(-12, 0, 0), head=(-10, 0, 0), hair_long=(-30, 0, 0)), R((-150, 0, 20), (-20, 0, 0), elev=60),
            L((-120, 0, -30), (-30, 0, 0)), legs((-60, 0, 4), 92, (-30, 0, -4), 72))
    dive = P(dict(torso=(42, 0, 0), head=(-30, 0, 0), hair_long=(-40, 0, 0)), R((-125, 0, 10), (-10, 0, 0), elev=-60),
             L((-60, 0, -30), (-20, 0, 0)), legs((-50, 0, 4), 60, (-20, 0, -4), 40))
    land = P(dict(torso=(48, 0, 0), head=(-34, 0, 0)), R((-62, 0, 10), (-20, 0, 0), elev=-72), L((-40, 0, -30), (-20, 0, 0)),
             st_crouch(1.35, 14))
    anims.append(A("skill1", 20, bones, cloth, [(0, G, None), (4, crouch, EO), (6, air, SNAP), (11, air, None), (13, dive, EIO),
                                                (14, land, SNAP), (17, land, None), (20, G, EIO)]))
    # skill2: earthen lances - the spear is driven into the ground (t6) and held while the line erupts
    lift = P(dict(torso=(-10, 0, 0), head=(-10, 0, 0)), R((-160, 0, 10), (-20, 0, 0), elev=-82), L((-150, 0, -10), (-20, 0, 0)),
             st_wide(0.6, 10))
    plant = P(dict(torso=(36, 0, 0), head=(-24, 0, 0)), R((-58, 0, 10), (-12, 0, 0), elev=-84), L((-58, 0, -10), (-12, 0, 0)),
              st_crouch(1.1, 12))
    k = [(0, G, None), (4, lift, EO), (6, plant, ACC)]
    hold(k, plant, 8, 21, 3, 0.8)
    k += [(26, G, EIO)]
    anims.append(A("skill2", 26, bones, cloth, k))
    # skill3: the call of the wild - a roar to the sky (t6-16)
    roar = P(dict(torso=(-22, 0, 0), head=(-36, 0, 0), hair_long=(-25, 0, 0)), R((-20, 0, 62), (-20, 0, 0), elev=30),
             L((-20, 0, -62), (-20, 0, 0)), st_wide(1.0, 14))
    k = [(0, G, None), (4, roar, BACK)]
    hold(k, roar, 6, 17, 2, 1.2, 0.1)
    k += [(24, G, EIO)]
    anims.append(A("skill3", 24, bones, cloth, k))
    # np: kneel with both palms on the earth (t0-40), rise into the air drawing up the clay (t44-70), hurl the great lance (t76)
    kneel = P(dict(torso=(40, 0, 0), head=(-22, 0, 0), hair_long=(-10, 0, 0)), R((-62, 0, 14), (-20, 0, 0), elev=-82),
              L((-64, 0, -6), (0, 0, 0)), st_kneel())
    lifted = P(dict(torso=(-14, 0, 0), head=(-26, 0, 0), hair_long=(-30, 0, 0)), R((-176, 0, 12), (0, 0, 0), elev=90),
               L((-176, 0, -12), (0, 0, 0)), legs((12, 0, 4), 24, (-12, 0, -4), 34))
    coil = P(dict(torso=(-20, 38, 0), head=(4, -36, 0), hair_long=(20, 0, 0)), R((-165, -38, 12), (-35, 0, 0), elev=-15),
             L((-100, 0, 0), (0, 0, 0)), legs((24, 0, 4), 60, (-62, 0, -4), 72))
    throw = P(dict(torso=(32, -34, 0), head=(-22, 30, 0), hair_long=(40, 0, 0)), R((-112, -10, 16), (-6, 0, 0), elev=0),
              L((25, 0, -30), (-30, 0, 0)), legs((-40, 0, 4), 40, (30, 0, -4), 50))
    landp = P(dict(torso=(30, 10, 0), head=(-24, 0, 0)), R((10, 0, 20), (-40, 0, 0), elev=6), L((-30, 0, -30), (-30, 0, 0)),
              st_crouch(1.0, 10))
    k = [(0, G, None), (5, kneel, CUB)]
    hold(k, kneel, 8, 41, 4, 0.5, 0.12)
    k += [(46, lifted, EIO)]
    hold(k, lifted, 50, 69, 3, 0.6, 0.25)
    k += [(72, coil, EIO), (76, throw, SNAP), (82, add(throw, torso=(6, 0, 0)), EO), (96, lifted, EIO), (102, landp, EO), (110, G, EIO)]
    anims.append(A("np", 110, bones, cloth, k))
    # summon: shaped from the clay - curled on the earth, unfolds, stands to the sky, twirls the spear, plants it
    curl = P(dict(torso=(70, 0, 0), head=(-10, 0, 0), root=rp(p=(0, -6, 0)), hair_long=(-30, 0, 0)), R((10, 0, 30), (-90, 0, 0), elev=-160),
             L((10, 0, -30), (-90, 0, 0)), st_crouch(1.4, 6))
    born = P(dict(torso=(-16, 0, 0), head=(-28, 0, 0), root=rp(p=(0, 0, 0))), R((-40, 0, 80), (-10, 0, 0), elev=0),
             L((-40, 0, -80), (-10, 0, 0)), st_neutral())
    plantp = P(dict(torso=(0, 10, 0), head=(-4, -14, 6)), R((-22, 0, 18), (-52, 0, 0), elev=90), L((10, 0, -12), (-70, 0, 0)),
               legs((6, 0, 5), 4, (-4, 0, -2), 6))
    k = [(0, curl, None), (8, curl, None), (16, P(curl, root=rp(p=(0, -3, 0)), torso=(40, 0, 0)), EIO), (22, born, EO), (28, born, None),
         (32, P(born, weapon_r=SKIP), EIO), (40, P(plantp, weapon_r=SKIP), EO), (44, plantp, None), (50, G, EIO)]
    a = Anim("summon", 50, bones=bones, cloth=cloth).seq(k)
    a.spin("weapon_r", 0, 30, 40, -720)
    anims.append(a)
    return write("enkidu", anims)


# ============================================================================ RICHARD
def richard():
    bones, cloth = ctx("richard", {"cape": 4})
    # knightly guard: sword high, shield forward
    G = P(dict(torso=(6, 14, 0), head=(-6, -12, 0)), R((-50, -10, 10), (-32, 0, 0), elev=42), L((-52, 34, -8), (-48, 0, 0)),
          st_guard(0.8, "l"))
    anims = [idle_loop(G, bones, cloth),
             walk_loop(G, bones, cloth, carry=P(R((-10, 0, 6), (-24, 0, 0), elev=-30), L((-40, 30, -6), (-44, 0, 0)))),
             run_loop(G, bones, cloth, carry=P(R((24, 0, 10), (-25, 0, 0), elev=-35), L((-50, 30, -6), (-50, 0, 0))), lean=16)]
    # attack1: falling diagonal cut, upper-right -> lower-left (t5)
    wind = P(dict(torso=(-4, 34, 0), head=(0, -28, 0)), R((-160, 40, 20), (-20, 0, 0), elev=120), L((-40, 30, -8), (-50, 0, 0)),
             st_guard(0.9, "l"))
    cut = P(dict(torso=(22, -30, 0), head=(-10, 24, 0)), R((-60, -40, 0), (-10, 0, 0), elev=-30), L((-30, 10, -20), (-40, 0, 0)),
            st_lunge(0.8, "r", 1.6))
    anims.append(A("attack1", 12, bones, cloth, [(0, G, None), (3, wind, EO), (5, cut, ACC), (7, cut, None), (12, G, EIO)]))
    # attack2: horizontal sweep, right -> left (t6)
    wind = P(dict(torso=(4, 44, 0), head=(0, -34, 0)), R((-72, 80, 20), (-25, 0, 0), elev=6), L((-30, 40, 0), (-50, 0, 0)),
             st_guard(1.0, "l"))
    hit = P(dict(torso=(10, -36, 0), head=(-4, 28, 0)), R((-80, -70, 0), (-10, 0, 0), elev=-4), L((-20, -10, -25), (-40, 0, 0)),
            st_lunge(0.8, "r", 1.6))
    anims.append(A("attack2", 14, bones, cloth, [(0, G, None), (4, wind, EO), (6, hit, ACC), (8, hit, None), (14, G, EIO)]))
    # attack3: shield bash (t5), then an overhead chop (t12)
    bash = P(dict(torso=(14, -26, 0), head=(-8, 20, 0)), R((-20, 0, 20), (-40, 0, 0), elev=10), L((-82, -10, -10), (-16, 0, 0)),
             st_lunge(0.9, "l", 2.0))
    raise_ = P(dict(torso=(-10, 10, 0), head=(-4, -6, 0)), R((-170, 0, 10), (-10, 0, 0), elev=130), L((-40, 30, -8), (-50, 0, 0)),
               st_guard(0.6, "l"))
    chop = P(dict(torso=(30, -4, 0), head=(-16, 0, 0)), R((-64, 0, 4), (-10, 0, 0), elev=-34), L((-30, 20, -10), (-50, 0, 0)),
             st_lunge(1.0, "r", 1.8))
    anims.append(A("attack3", 20, bones, cloth, [(0, G, None), (3, P(G, torso=(4, 30, 0)), EO), (5, bash, SNAP), (7, bash, None),
                                                 (10, raise_, EIO), (12, chop, ACC), (14, chop, None), (20, G, EIO)]))
    # skill1: the lion's roar - sword raised high (t8-20)
    roar = P(dict(torso=(-14, 0, 0), head=(-26, 0, 0), cape=(20, 0, 0)), R((-172, 0, 14), (0, 0, 0), elev=96),
             L((-30, 20, -30), (-50, 0, 0)), st_wide(1.0, 12))
    k = [(0, G, None), (6, roar, BACK)]
    hold(k, roar, 8, 21, 3, 0.8, 0.15)
    k += [(30, G, EIO)]
    anims.append(A("skill1", 30, bones, cloth, k))
    # skill2: the troubadour's lay - hand on heart, sword lowered, singing (t4-36)
    sing = P(dict(torso=(-4, 8, 0), head=(-14, -6, 4)), R((-10, 0, 14), (-10, 0, 0), elev=-70), L((-40, -50, 0), (-90, 0, 0)),
             st_neutral(0.2))

    def song(ph):
        s = sn(ph * 4)
        return add(sing, head=(-3 * s, 6 * sn(ph * 2), 4 * s), torso=(1.5 * s, 3 * sn(ph * 2), 0), arm_l=(4 * s, 0, 0))
    k = [(0, G, None), (4, sing, EIO)] + [(4 + i * 4, song(i / 8), EIO) for i in range(1, 9)] + [(40, G, EIO)]
    anims.append(A("skill2", 40, bones, cloth, k))
    # skill3: crusader's resolve - shield braced forward (t2-14)
    brace = P(dict(torso=(16, -20, 0), head=(-10, 14, 0)), R((-40, -20, 20), (-50, 0, 0), elev=50), L((-86, -20, -6), (-20, 0, 0)),
              st_guard(1.4, "l"))
    k = [(0, G, None), (2, brace, SNAP)]
    hold(k, brace, 4, 14, 3, 0.4)
    k += [(16, G, EIO)]
    anims.append(A("skill3", 16, bones, cloth, k))
    # np: the charge at Jaffa - rally with the raised sword (t0-20), charge with the sword forward (t22-50), the great cut (t52)
    rally = P(dict(torso=(-12, 0, 0), head=(-22, 0, 0), cape=(16, 0, 0)), R((-176, 0, 8), (0, 0, 0), elev=100),
              L((-50, 34, -8), (-48, 0, 0)), st_wide(0.9, 10))
    point = P(dict(torso=(8, 0, 0), head=(-8, 0, 0)), R((-92, 0, 4), (0, 0, 0), elev=6), L((-52, 34, -8), (-48, 0, 0)),
              st_guard(1.0, "l"))
    big_w = P(dict(torso=(-6, 50, 0), head=(0, -40, 0), cape=(40, 0, 0)), R((-160, 70, 20), (-20, 0, 0), elev=80),
              L((-40, 30, -8), (-50, 0, 0)), st_lunge(0.6, "r", 1.0))
    big = P(dict(torso=(26, -44, 0), head=(-12, 34, 0), cape=(50, 0, 0)), R((-70, -70, 0), (-10, 0, 0), elev=-20),
            L((-20, -10, -30), (-40, 0, 0)), st_lunge(1.2, "r", 2.4))
    k = [(0, G, None), (6, rally, BACK)]
    hold(k, rally, 8, 21, 3, 0.6)
    k += [(24, point, EIO), (48, point, None), (50, big_w, EO), (52, big, ACC), (58, big, None), (66, rally, EIO), (78, rally, None),
          (90, G, EIO)]
    anims.append(A("np", 90, bones, cloth, k))
    # np2: the gifted sword - the blade gathers light (t0-24), is hurled (t28), returns to his hand (t48)
    gather = P(dict(torso=(-6, 10, 0), head=(-14, -8, 0)), R((-150, 10, 10), (-10, 0, 0), elev=100), L((-40, 30, -8), (-50, 0, 0)),
               st_wide(0.9, 10))
    coil = P(dict(torso=(-16, 40, 0), head=(4, -36, 0), cape=(20, 0, 0)), R((-170, -30, 12), (-40, 0, 0), elev=20),
             L((-80, 0, 0), (-10, 0, 0)), legs((24, 0, 4), 30, (-40, 0, -4), 46, hip=(0, -1.6, 0)))
    hurl = P(dict(torso=(30, -34, 0), head=(-22, 30, 0), cape=(40, 0, 0)), R((-100, -10, 16), (-6, 0, 0), elev=0),
             L((25, 0, -30), (-30, 0, 0)), st_lunge(1.0, "l", 2.0))
    catch = P(dict(torso=(6, 0, 0), head=(-10, 0, 0)), R((-120, 0, 10), (-20, 0, 0), elev=60), L((-52, 34, -8), (-48, 0, 0)),
              st_guard(1.0, "l"))
    k = [(0, G, None), (6, gather, EIO)]
    hold(k, gather, 8, 23, 3, 0.4, 0.2)
    k += [(26, coil, EIO), (28, hurl, SNAP), (34, add(hurl, torso=(6, 0, 0)), EO), (46, add(catch, arm_r=(-20, 0, 0)), EIO), (48, catch, SNAP),
          (60, G, EIO)]
    anims.append(A("np2", 60, bones, cloth, k))
    # summon: kneeling with the sword planted, rises, lifts it to the heavens
    kn = P(dict(torso=(10, 0, 0), head=(14, 0, 0)), R((-50, 0, 10), (-40, 0, 0), elev=-88), L((-40, 0, -10), (-60, 0, 0)), st_kneel())
    rise = P(dict(torso=(0, 0, 0), head=(-6, 0, 0)), R((-40, 0, 10), (-30, 0, 0), elev=-60), L((-50, 34, -8), (-48, 0, 0)), st_neutral())
    hail = P(dict(torso=(-10, 0, 0), head=(-24, 0, 0), cape=(14, 0, 0)), R((-178, 0, 6), (0, 0, 0), elev=96), L((-30, 20, -20), (-50, 0, 0)),
             st_neutral())
    anims.append(A("summon", 50, bones, cloth, [(0, kn, None), (12, kn, None), (20, rise, EIO), (28, hail, BACK), (40, hail, None),
                                                (50, G, EIO)]))
    return write("richard", anims)

# ============================================================================ ALCIDES
def alcides():
    bones, cloth = ctx("alcides", {"cape": 4, "hair_long": 4})
    # the bow carried low and vertical in the left hand, the right hand loose near the quiver
    G = P(dict(torso=(4, 12, 0), head=(-6, -10, 0)), R((-12, 0, 8), (-24, 0, 0)), L((-16, 0, -8), (-22, 0, 0), elev=90),
          st_guard(0.5, "l"))
    carry = P(L((-18, 0, -6), (-24, 0, 0), elev=90), R((-10, 0, 8), (-20, 0, 0)))
    anims = [idle_loop(G, bones, cloth, amp=0.8),
             walk_loop(G, bones, cloth, carry=carry, lean=4),
             run_loop(G, bones, cloth, carry=P(L((-30, 0, -10), (-30, 0, 0), elev=80), R((20, 0, 10), (-30, 0, 0))), lean=16)]
    # archer's stance: left shoulder to the foe, bow arm straight, the right hand at the string
    def aim(up=0.0, draw=0.0):
        a = -90 - up
        return P(dict(torso=(-up * 0.25, 30, 0), head=(-up * 0.6 - 4, -28, 0)),
                 L((a, -28, -4), (0, 0, 0), elev=90 + up),
                 R((a + 6 - 10 * draw, -18 + 70 * draw, 0), (-12 * draw, 0, 0)),
                 legs((10, 0, 8), 6, (-10, 0, -10), 8, hip=(0, -0.6, 0)))

    def loose_(up=0.0):
        return P(aim(up, 1.0), R((-70 - up, 88, 12), (0, 0, 0)), torso=(-up * 0.25 - 4, 34, 0))
    # attack1: draw (t2-7), loose (t8)
    anims.append(A("attack1", 14, bones, cloth, [(0, G, None), (2, aim(0, 0), EO), (7, aim(0, 1), EIO), (8, loose_(), SNAP),
                                                 (10, loose_(), None), (14, G, EIO)]))
    # attack2: a three-arrow volley (t10)
    anims.append(A("attack2", 18, bones, cloth, [(0, G, None), (3, aim(4, 0), EO), (9, aim(4, 1), EIO), (10, loose_(4), SNAP),
                                                 (13, loose_(4), None), (18, G, EIO)]))
    # attack3: a heel to the chest (t6), then a bound back (t9)
    chamber = P(dict(torso=(-10, 6, 0), head=(4, 0, 0)), R((-40, 0, 30), (-40, 0, 0)), L((-30, 0, -40), (-20, 0, 0), elev=90),
                legs((-80, 0, 4), 100, (8, 0, -4), 14, hip=(0, -0.4, 0)))
    kickp = P(dict(torso=(-22, 0, 0), head=(14, 0, 0), cape=(30, 0, 0)), R((-30, 0, 50), (-20, 0, 0)), L((-20, 0, -50), (-20, 0, 0), elev=90),
              legs((-96, 0, 2), 0, (10, 0, -4), 16, hip=(0, -0.6, 1.2)))
    hop = P(G, legs((-30, 0, 6), 50, (-20, 0, -6), 40, hip=(0, 0.6, 0)), torso=(10, 12, 0))
    anims.append(A("attack3", 14, bones, cloth, [(0, G, None), (4, chamber, EO), (6, kickp, SNAP), (8, kickp, None), (10, hop, EIO), (14, G, EIO)]))
    # skill1: venom rain - aim to the sky (draw t2-9, loose t10), watch it fall
    watch = P(aim(30, 0.4), dict(head=(-10, -24, 0)), R((-30, 40, 20), (-30, 0, 0)))
    anims.append(A("skill1", 32, bones, cloth, [(0, G, None), (2, aim(55, 0), EO), (9, aim(55, 1), EIO), (10, loose_(55), SNAP),
                                                (14, loose_(55), None), (20, watch, EIO), (28, watch, None), (32, G, EIO)]))
    # skill2: hunter's leap - crouch (t3), spring back (t4), draw in the air (t8-12), loose (t13), land (t18)
    crouch = P(G, st_crouch(1.2, 10), torso=(30, 10, 0))
    air = P(aim(-10, 0), legs((-60, 0, 6), 90, (-40, 0, -6), 80), torso=(-16, 30, 0))
    landp = P(aim(-6, 0.2), st_crouch(1.1, 12), torso=(22, 28, 0))
    anims.append(A("skill2", 24, bones, cloth, [(0, G, None), (3, crouch, EO), (5, air, SNAP), (8, air, None),
                                                (12, P(air, aim(-10, 1)), EIO), (13, P(air, loose_(-10)), SNAP), (16, P(air, loose_(-10)), None),
                                                (18, landp, ACC), (24, G, EIO)]))
    # skill3: the black pelt - hunched, arms flung wide, a roar
    hunch = P(dict(torso=(28, 0, 0), head=(-34, 0, 0), cape=(-10, 0, 0)), R((-34, 0, 46), (-50, 0, 0)), L((-34, 0, -46), (-50, 0, 0), elev=90),
              st_wide(1.3, 14))
    k = [(0, G, None), (3, hunch, BACK)]
    hold(k, hunch, 5, 14, 2, 1.0, 0.1)
    k += [(16, G, EIO)]
    anims.append(A("skill3", 16, bones, cloth, k))
    # np: venom of Lerna - planted wide, the great draw at the sky (t4-40), the loose (t44), watching the heads fall, the impact (t74)
    plant = P(aim(48, 0), legs((16, 0, 12), 10, (-16, 0, -12), 12, hip=(0, -1.2, 0)))
    full = P(aim(48, 1.1), legs((16, 0, 12), 10, (-16, 0, -12), 12, hip=(0, -1.2, 0)))
    after = P(loose_(48), legs((16, 0, 12), 10, (-16, 0, -12), 12, hip=(0, -1.2, 0)))
    look = P(aim(10, 0.2), dict(torso=(10, 22, 0), head=(4, -20, 0)), R((-20, 40, 20), (-30, 0, 0)), st_guard(0.8, "l"))
    k = [(0, G, None), (4, plant, EO)]
    k += [(8, P(plant, aim(48, 0.3)), EIO), (16, P(plant, aim(48, 0.7)), EIO)]
    hold(k, full, 20, 41, 3, 0.4, 0.15)
    k += [(44, after, SNAP), (48, after, None), (60, P(after, head=(-30, -20, 0)), EIO), (72, P(after, head=(-10, -24, 0)), EIO),
          (76, look, EO), (90, look, None), (100, G, EIO)]
    anims.append(A("np", 100, bones, cloth, k))
    # summon: kneeling over the bow, rises, lifts it to the sky
    kn = P(dict(torso=(16, 0, 0), head=(16, 0, 0)), R((-30, 0, 10), (-40, 0, 0)), L((-50, 0, -6), (-30, 0, 0), elev=90), st_kneel())
    rise = P(dict(torso=(0, 0, 0), head=(-8, 0, 0)), R((-10, 0, 10), (-20, 0, 0)), L((-30, 0, -10), (-20, 0, 0), elev=90), st_neutral())
    hail = P(dict(torso=(-10, 0, 0), head=(-26, 0, 0), cape=(10, 0, 0)), R((-20, 0, 30), (-30, 0, 0)), L((-176, 0, -6), (0, 0, 0), elev=180),
             st_neutral())
    anims.append(A("summon", 50, bones, cloth, [(0, kn, None), (12, kn, None), (22, rise, EIO), (30, hail, BACK), (40, hail, None),
                                                (50, G, EIO)]))
    return write("alcides", anims)


# ============================================================================ HIPPOLYTA
def hippolyta():
    bones, cloth = ctx("hippolyta", {"cape": 4, "hair_long": 4})
    # axe cocked at the shoulder, pelta forward
    G = P(dict(torso=(8, 16, 0), head=(-8, -14, 0)), R((-36, -10, 14), (-52, 0, 0), elev=64), L((-52, 30, -8), (-46, 0, 0)),
          st_guard(0.8, "l"))
    anims = [idle_loop(G, bones, cloth),
             walk_loop(G, bones, cloth, carry=P(R((-14, 0, 8), (-30, 0, 0), elev=50), L((-40, 30, -6), (-44, 0, 0)))),
             run_loop(G, bones, cloth, carry=P(R((20, 0, 10), (-30, 0, 0), elev=40), L((-50, 30, -6), (-50, 0, 0))), lean=18)]
    # attack1: falling diagonal cleave (t5)
    wind = P(dict(torso=(-4, 34, 0), head=(0, -28, 0)), R((-160, 40, 20), (-20, 0, 0), elev=120), L((-40, 30, -8), (-50, 0, 0)),
             st_guard(0.9, "l"))
    cut = P(dict(torso=(24, -30, 0), head=(-10, 24, 0), hair_long=(20, 0, 0)), R((-60, -40, 0), (-10, 0, 0), elev=-34),
            L((-30, 10, -20), (-40, 0, 0)), st_lunge(0.9, "r", 1.8))
    anims.append(A("attack1", 12, bones, cloth, [(0, G, None), (3, wind, EO), (5, cut, ACC), (7, cut, None), (12, G, EIO)]))
    # attack2: a whirling turn with the axe at arm's length (t5-10, hit t8)
    out = P(dict(torso=(6, 20, 0), head=(-4, -10, 0), hair_long=(10, 0, 30)), R((-85, 80, 0), (0, 0, 0), w=(85, 0, 0)),
            L((-40, -10, -30), (-40, 0, 0)), st_wide(1.4, 12))
    k = [(0, G, None), (4, out, EO), (11, out, None), (16, G, EIO)]
    a = A("attack2", 16, bones, cloth, k)
    a.spin("root", 1, 5, 11, -360)
    anims.append(a)
    # attack3: pelta bash (t5) then the axe from on high (t12)
    bash = P(dict(torso=(14, -26, 0), head=(-8, 20, 0)), R((-30, 0, 20), (-50, 0, 0), elev=50), L((-84, -12, -10), (-14, 0, 0)),
             st_lunge(0.9, "l", 2.0))
    raise_ = P(dict(torso=(-12, 8, 0), head=(-4, -6, 0)), R((-172, 0, 10), (-10, 0, 0), elev=135), L((-40, 30, -8), (-50, 0, 0)),
               st_guard(0.6, "l"))
    chop = P(dict(torso=(32, -4, 0), head=(-16, 0, 0), hair_long=(-20, 0, 0)), R((-62, 0, 4), (-10, 0, 0), elev=-40),
             L((-30, 20, -10), (-50, 0, 0)), st_lunge(1.1, "r", 1.9))
    anims.append(A("attack3", 20, bones, cloth, [(0, G, None), (3, P(G, torso=(4, 30, 0)), EO), (5, bash, SNAP), (7, bash, None),
                                                 (10, raise_, EIO), (12, chop, ACC), (14, chop, None), (20, G, EIO)]))
    # skill1: the javelin - axe raised behind (t2-9), hurled forward (t10)
    coil = P(dict(torso=(-14, 36, 0), head=(4, -32, 0)), R((-168, -20, 14), (-30, 0, 0), elev=40), L((-70, 0, 0), (-20, 0, 0)),
             legs((20, 0, 4), 24, (-36, 0, -4), 40, hip=(0, -1.2, 0)))
    hurl = P(dict(torso=(28, -30, 0), head=(-20, 26, 0), hair_long=(30, 0, 0)), R((-96, -10, 14), (-6, 0, 0), elev=0),
             L((20, 0, -30), (-30, 0, 0)), st_lunge(1.0, "l", 2.0))
    anims.append(A("skill1", 22, bones, cloth, [(0, G, None), (4, coil, EO), (9, coil, None), (10, hurl, SNAP), (14, hurl, None), (22, G, EIO)]))
    # skill2: the girdle - arms flung wide, chest to the sky
    wide = P(dict(torso=(-18, 0, 0), head=(-30, 0, 0), cape=(20, 0, 0), hair_long=(-20, 0, 0)), R((-26, 0, 56), (-20, 0, 0), elev=60),
             L((-26, 0, -56), (-20, 0, 0)), st_wide(1.0, 12))
    k = [(0, G, None), (6, wide, BACK)]
    hold(k, wide, 8, 21, 3, 0.8, 0.1)
    k += [(26, G, EIO)]
    anims.append(A("skill2", 26, bones, cloth, k))
    # skill3: shield-first charge (t4-12)
    def stride(ph):
        s = sn(ph)
        return P(dict(torso=(26, -10, 0), head=(-18, 8, 0), cape=(40, 0, 0), hair_long=(40, 0, 0)), R((-24, 0, 20), (-50, 0, 0), elev=40),
                 L((-86, -10, -6), (-14, 0, 0)), legs((-50 * s - 10, 0, 4), 40 + 30 * max(0.0, s), (50 * s - 10, 0, -4), 40 + 30 * max(0.0, -s),
                                                     hip=(0, -0.4 + 0.4 * abs(s), 0)))
    k = [(0, G, None), (3, stride(0.75), EO)] + [(4 + i, stride(i / 4.0), None) for i in range(1, 9)] + [(14, P(G, torso=(14, 0, 0)), EO), (18, G, EIO)]
    anims.append(A("skill3", 18, bones, cloth, k))
    # np: war cry with the axe raised (t0-10), the girdle burns while the riders circle (t10-60), the leap (t64-80), the fall (t80)
    cry = P(dict(torso=(-14, 0, 0), head=(-28, 0, 0), cape=(20, 0, 0)), R((-176, 0, 8), (0, 0, 0), elev=100), L((-30, 20, -30), (-50, 0, 0)),
            st_wide(1.0, 12))
    ready_ = P(dict(torso=(30, 0, 0), head=(-24, 0, 0)), R((-150, 0, 10), (-20, 0, 0), elev=100), L((-60, 20, -10), (-40, 0, 0)), st_crouch(1.3, 10))
    leapp = P(dict(torso=(-20, 0, 0), head=(-10, 0, 0), cape=(-30, 0, 0), hair_long=(-40, 0, 0)), R((-178, 0, 6), (-10, 0, 0), elev=140),
              L((-150, 0, -20), (-20, 0, 0)), legs((-60, 0, 4), 90, (-30, 0, -4), 70))
    fall = P(dict(torso=(30, 0, 0), head=(-24, 0, 0), cape=(-40, 0, 0), hair_long=(-50, 0, 0)), R((-150, 0, 6), (-10, 0, 0), elev=60),
             L((-90, 0, -20), (-10, 0, 0)), legs((-40, 0, 4), 50, (-10, 0, -4), 30))
    smash = P(dict(torso=(48, 0, 0), head=(-36, 0, 0), cape=(30, 0, 0), hair_long=(30, 0, 0)), R((-62, 0, 8), (-10, 0, 0), elev=-82),
              L((-40, 0, -30), (-20, 0, 0)), st_crouch(1.4, 14))
    k = [(0, G, None), (6, cry, BACK)]
    hold(k, cry, 8, 59, 4, 0.5, 0.05)
    k += [(62, ready_, EIO), (64, leapp, SNAP), (74, leapp, None), (78, fall, EIO), (80, smash, ACC), (90, smash, None), (100, cry, EIO),
          (110, G, EIO)]
    anims.append(A("np", 110, bones, cloth, k))
    # summon: kneeling behind the pelta, rises, axe to the sky
    kn = P(dict(torso=(12, 0, 0), head=(14, 0, 0)), R((-50, 0, 10), (-40, 0, 0), elev=-86), L((-60, 20, -10), (-40, 0, 0)), st_kneel())
    rise = P(dict(head=(-6, 0, 0)), R((-40, 0, 10), (-30, 0, 0), elev=-50), L((-52, 30, -8), (-46, 0, 0)), st_neutral())
    hail = P(dict(torso=(-10, 0, 0), head=(-24, 0, 0), cape=(14, 0, 0)), R((-178, 0, 6), (0, 0, 0), elev=100), L((-40, 20, -20), (-50, 0, 0)),
             st_neutral())
    anims.append(A("summon", 50, bones, cloth, [(0, kn, None), (12, kn, None), (20, rise, EIO), (28, hail, BACK), (40, hail, None),
                                                (50, G, EIO)]))
    return write("hippolyta", anims)


# ============================================================================ PHANTOMS
def gallop_pose(ph, body_bone="body", stride=1.0):
    s, c = sn(ph), cs(ph)
    p = {body_bone: rp((4 * s, 0, 0), (0, 1.4 * abs(c) - 0.6, 0)), "neck": (6 - 8 * s, 0, 0), "head": (-4 + 6 * s, 0, 0),
         "tail": (34 + 10 * sn(ph - 0.25), 0, 6 * sn(ph * 0.5))}
    for side, off in (("r", 0.0), ("l", 0.12)):
        f = sn(ph + off)
        b = sn(ph + 0.5 + off)
        p[f"leg_front_{side}"] = (-50 * f * stride - 10, 0, 0)
        p[f"shin_front_{side}"] = (40 + 40 * max(0.0, f), 0, 0)
        p[f"leg_back_{side}"] = (46 * b * stride + 6, 0, 0)
        p[f"shin_back_{side}"] = (-30 * max(0.0, -b) - 4, 0, 0)
    return p


def phantom_knight():
    bones = geo_bones("phantom_knight")

    def run(ph):
        p = gallop_pose(ph)
        s = sn(ph)
        p.update(rider=(-4 * s - 4, 0, 0), rider_torso=(10 + 3 * s, 0, 0), rider_head=(-8 - 3 * s, 0, 0),
                 rider_arm_r=(-62 + 3 * s, 0, 4), rider_weapon_r=(52, 0, 0), rider_arm_l=(-40, -20, -10), rider_weapon_l=(0, 0, 0))
        return p

    def idle(ph):
        s = sn(ph)
        p = {"body": rp((0, 0, 0), (0, 0.2 * s, 0)), "neck": (-4 + 2 * s, 0, 0), "head": (6 - 2 * s, 0, 0), "tail": (18 + 3 * s, 0, 2 * s),
             "rider_torso": (2 * s, 0, 0), "rider_arm_r": (-20, 0, 6), "rider_weapon_r": (-70, 0, 0), "rider_arm_l": (-30, -20, -10)}
        return p
    anims = [Anim("run", 12, loop=True, bones=bones).sample(run, 12), Anim("idle", 40, loop=True, bones=bones).sample(idle, 8)]
    return write("phantom_knight", anims)


def phantom_wraith():
    # the dead ride like the knights, spear couched, but lower over the neck
    bones = geo_bones("phantom_wraith")

    def run(ph):
        p = gallop_pose(ph, stride=1.15)
        s = sn(ph)
        p.update(rider=(-6 * s - 10, 0, 0), rider_torso=(18 + 3 * s, 0, 0), rider_head=(-14 - 3 * s, 0, 0),
                 rider_arm_r=(-66 + 3 * s, 0, 4), rider_weapon_r=(60, 0, 0), rider_arm_l=(-50, -20, -10))
        return p

    def idle(ph):
        s = sn(ph)
        return {"body": rp((0, 0, 0), (0, 0.2 * s, 0)), "neck": (10 + 2 * s, 0, 0), "head": (10 - 2 * s, 0, 0), "tail": (8 + 3 * s, 0, 2 * s),
                "rider_torso": (14 + 2 * s, 0, 0), "rider_head": (-6, 0, 0), "rider_arm_r": (-20, 0, 6), "rider_weapon_r": (-70, 0, 0),
                "rider_arm_l": (-20, -10, -10)}
    anims = [Anim("run", 12, loop=True, bones=bones).sample(run, 12), Anim("idle", 40, loop=True, bones=bones).sample(idle, 8)]
    return write("phantom_wraith", anims)


def phantom_lion():
    bones = geo_bones("phantom_lion")

    def run(ph):
        s, c = sn(ph), cs(ph)
        p = {"body": rp((8 * s, 0, 0), (0, 1.6 * abs(c) - 0.4, 0)), "head": (-8 * s, 0, 0), "tail": (10 + 20 * sn(ph - 0.3), 0, 8 * sn(ph * 0.5))}
        for side, off in (("r", 0.0), ("l", 0.08)):
            f, b = sn(ph + off), sn(ph + 0.5 + off)
            p[f"leg_front_{side}"] = (-60 * f, 0, 0)
            p[f"shin_front_{side}"] = (30 * max(0.0, f), 0, 0)
            p[f"leg_back_{side}"] = (60 * b, 0, 0)
            p[f"shin_back_{side}"] = (-30 * max(0.0, -b), 0, 0)
        return p

    def idle(ph):
        s = sn(ph)
        return {"body": rp((0, 0, 0), (0, 0.15 * s, 0)), "head": (3 * s, 6 * sn(ph * 0.5), 0), "tail": (20 + 6 * s, 0, 10 * sn(ph * 0.5))}
    anims = [Anim("run", 10, loop=True, bones=bones).sample(run, 10), Anim("idle", 40, loop=True, bones=bones).sample(idle, 8)]
    return write("phantom_lion", anims)


def phantom_amazon():
    bones = geo_bones("phantom_amazon")

    def run(ph):
        p = gallop_pose(ph, stride=1.1)
        s = sn(ph)
        # turned in the saddle to loose at the foe inside the circle
        p.update(rider=(-4 * s - 4, 0, 0), rider_torso=(4 + 2 * s, -50, 0), rider_head=(-4, 10, 0),
                 rider_arm_l=(-90, 10, 0), rider_weapon_l=(0, 0, 0), rider_arm_r=(-84, 40, 0))
        return p

    def idle(ph):
        s = sn(ph)
        return {"body": rp((0, 0, 0), (0, 0.2 * s, 0)), "neck": (-4 + 2 * s, 0, 0), "head": (6 - 2 * s, 0, 0), "tail": (18 + 3 * s, 0, 2 * s),
                "rider_torso": (2 * s, 0, 0), "rider_arm_l": (-30, 0, -10), "rider_arm_r": (-10, 0, 6)}
    anims = [Anim("run", 12, loop=True, bones=bones).sample(run, 12), Anim("idle", 40, loop=True, bones=bones).sample(idle, 8)]
    return write("phantom_amazon", anims)


# ============================================================================ DUMAS (Caster)
def dumas():
    bones, cloth = ctx("dumas", {"skirt_b": 4})
    # the manuscript open in the left hand, the great quill poised in the right
    G = P(dict(torso=(4, 0, 0), head=(8, -6, 0)), R((-40, -14, 8), (-44, 0, 0), elev=6), L((-46, 28, -6), (-36, 0, 0), elev=-4),
          st_neutral(0.2))
    anims = [idle_loop(G, bones, cloth, amp=1.2),
             walk_loop(G, bones, cloth, carry=P(R((-20, -6, 8), (-30, 0, 0), elev=10), L((-46, 28, -6), (-36, 0, 0), elev=-4))),
             run_loop(G, bones, cloth, carry=P(R((10, 0, 10), (-30, 0, 0), elev=-20), L((-50, 30, -6), (-40, 0, 0), elev=-4)), lean=12)]

    def write_(i, base, amp=1.0):
        s = sn(i * 0.37 + 0.1)
        return add(base, arm_r=(6 * s * amp, 14 * cs(i * 0.29) * amp, 0), forearm_r=(-8 * s * amp, 0, 0), torso=(0, 4 * s * amp, 0))
    # attack1: a flick of the quill, a line of ink flung at the foe (t6)
    wind = P(dict(torso=(-4, 26, 0), head=(4, -20, 0)), R((-130, 34, 10), (-30, 0, 0), elev=70), L((-46, 28, -6), (-36, 0, 0), elev=-4),
             st_neutral(0.3))
    flick = P(dict(torso=(10, -20, 0), head=(0, 16, 0)), R((-86, -24, 0), (-6, 0, 0), elev=-6), L((-40, 30, -10), (-36, 0, 0), elev=-4),
              st_lunge(0.4, "r", 1.0))
    anims.append(A("attack1", 14, bones, cloth, [(0, G, None), (3, wind, EO), (6, flick, ACC), (8, flick, None), (14, G, EIO)]))
    # attack2: three letters written in the air (t3-12), then flung outward (t14)
    sign = P(dict(torso=(2, 0, 0), head=(-2, 0, 0)), R((-96, 0, 4), (-14, 0, 0), elev=24), L((-50, 30, -6), (-36, 0, 0), elev=-4),
             st_neutral(0.3))
    fling = P(dict(torso=(8, -26, 0), head=(-4, 18, 0)), R((-100, -44, -6), (0, 0, 0), elev=6), L((-46, 20, -12), (-30, 0, 0), elev=-4),
              st_lunge(0.5, "r", 1.2))
    k = [(0, G, None), (3, sign, EIO)] + [(4 + i, write_(i, sign, 1.4), EIO) for i in range(0, 9, 2)] + [(13, add(sign, arm_r=(0, 20, 0)), EO),
                                                                                                      (14, fling, ACC), (16, fling, None), (20, G, EIO)]
    anims.append(A("attack2", 20, bones, cloth, k))
    # attack3: the quill thrust like a rapier (t4)
    coil = P(dict(torso=(-4, 30, 0), head=(2, -26, 0)), R((-50, 24, 14), (-84, 0, 0), elev=0), L((-30, -10, -30), (-30, 0, 0), elev=-20),
             st_guard(0.8, "r"))
    thrust = P(dict(torso=(12, -10, 0), head=(-8, 8, 0)), R((-90, 0, 0), (0, 0, 0), elev=0), L((-10, -10, -50), (-20, 0, 0), elev=-20),
               st_lunge(1.0, "r", 2.0))
    anims.append(A("attack3", 12, bones, cloth, [(0, G, None), (2, coil, EO), (4, thrust, SNAP), (6, thrust, None), (12, G, EIO)]))
    # skill1: the Château d'If - a circle written (t4-10), the quill stabbed down to raise the walls (t12)
    rise = P(dict(torso=(-6, 0, 0), head=(-10, 0, 0)), R((-140, -10, 10), (-20, 0, 0), elev=70), L((-110, 20, -6), (-10, 0, 0), elev=56),
             st_wide(0.6, 8))
    stab = P(dict(torso=(20, -6, 0), head=(-4, 4, 0)), R((-64, 0, 4), (-6, 0, 0), elev=-44), L((-100, 24, -6), (-10, 0, 0), elev=50),
             st_lunge(0.9, "r", 1.6))
    k = [(0, G, None), (4, rise, EIO)] + [(5 + i, write_(i, rise, 1.6), EIO) for i in range(0, 6, 2)] + [(12, stab, SNAP)]
    hold(k, stab, 14, 21, 3, 0.3)
    k += [(28, G, EIO)]
    anims.append(A("skill1", 28, bones, cloth, k))
    # skill2: the Grand Dictionary of Cuisine - arms flung wide, a toast to the feast
    wide = P(dict(torso=(-10, 0, 0), head=(-18, 0, 0)), R((-60, -40, 50), (-20, 0, 0), elev=40), L((-60, 40, -50), (-20, 0, 0), elev=10),
             st_neutral(0.1))
    toast = P(dict(torso=(-6, 6, 0), head=(-14, -6, 0)), R((-150, 0, 16), (-34, 0, 0), elev=80), L((-50, 30, -10), (-36, 0, 0), elev=-4),
              st_neutral(0.2))

    def jolly(i, base):
        s = sn(i * 0.25)
        return add(base, torso=(2 * s, 6 * sn(i * 0.125), 0), head=(-4 * s, 0, 3 * s))
    k = [(0, G, None), (4, wide, BACK)] + [(4 + i * 3, jolly(i, wide), EIO) for i in range(1, 5)] + [(18, toast, EIO)] + \
        [(18 + i * 3, jolly(i, toast), EIO) for i in range(1, 5)] + [(36, G, EIO)]
    anims.append(A("skill2", 36, bones, cloth, k))
    # skill3: the Iron Mask - the quill raised (t4), then pointed at the foe like a sentence passed (t10)
    raise_ = P(dict(torso=(-6, 10, 0), head=(-8, -6, 0)), R((-150, 10, 10), (-20, 0, 0), elev=84), L((-46, 28, -6), (-36, 0, 0), elev=-4),
               st_neutral(0.2))
    point = P(dict(torso=(8, -10, 0), head=(-6, 8, 0)), R((-92, 0, 0), (0, 0, 0), elev=2), L((-40, 30, -10), (-36, 0, 0), elev=-4),
              st_guard(0.6, "r"))
    k = [(0, G, None), (4, raise_, EIO), (10, point, SNAP)]
    hold(k, point, 12, 16, 2, 0.3)
    k += [(20, G, EIO)]
    anims.append(A("skill3", 20, bones, cloth, k))
    # np: All for One - he proclaims (t0-4), writes furiously (t4-24), flings the page (t26), conducts the duel like an
    # orchestra (t28-88), lifts the quill (t90) and brings it down with the four blades (t96)
    proclaim = P(dict(torso=(-10, 0, 0), head=(-16, 0, 0)), R((-160, 0, 20), (-20, 0, 0), elev=90), L((-90, 30, -20), (-20, 0, 0), elev=30),
                 st_wide(0.6, 8))
    scribe = P(dict(torso=(6, 0, 0), head=(4, 0, 0)), R((-90, 0, 6), (-20, 0, 0), elev=16), L((-70, 30, -6), (-30, 0, 0), elev=10),
               st_neutral(0.4))
    conduct = P(dict(torso=(-4, 0, 0), head=(-8, 0, 0)), R((-110, -10, 20), (-30, 0, 0), elev=50), L((-50, 30, -10), (-36, 0, 0), elev=-4),
                st_wide(0.5, 8))

    def baton(i):
        s = sn(i / 4)
        return add(conduct, arm_r=(-14 * s, 20 * cs(i / 4), 0), forearm_r=(10 * s, 0, 0), torso=(0, 5 * cs(i / 4), 0), head=(3 * s, 0, 0))
    fin_w = P(dict(torso=(-12, 30, 0), head=(-6, -24, 0)), R((-176, 30, 10), (-10, 0, 0), elev=110), L((-60, 20, -30), (-20, 0, 0), elev=0),
              st_wide(0.6, 10))
    fin = P(dict(torso=(26, -24, 0), head=(-14, 20, 0)), R((-60, -30, 0), (-6, 0, 0), elev=-40), L((-30, 10, -30), (-30, 0, 0), elev=-10),
            st_lunge(1.1, "r", 2.0))
    k = [(0, G, None), (4, proclaim, BACK), (6, scribe, EIO)] + [(7 + i, write_(i, scribe, 2.0), EIO) for i in range(0, 17, 2)] + \
        [(25, add(scribe, arm_r=(0, 20, 0)), EO), (26, fling, ACC), (30, conduct, EIO)] + [(30 + i * 4, baton(i), EIO) for i in range(1, 15)] + \
        [(92, fin_w, EIO), (96, fin, ACC), (104, fin, None), (120, G, EIO)]
    anims.append(A("np", 120, bones, cloth, k))
    # summon: a deep courtly bow, then the quill flourished overhead
    bow = P(dict(torso=(40, 0, 0), head=(10, 0, 0)), R((-30, -30, 30), (-50, 0, 0), elev=-10), L((-20, 40, -10), (-40, 0, 0), elev=-30),
            legs((-10, 0, 0), 10, (20, 0, 0), 6))
    flour = P(dict(torso=(-8, 0, 0), head=(-16, 0, 0)), R((-170, 0, 20), (-10, 0, 0), elev=96), L((-46, 28, -6), (-36, 0, 0), elev=-4),
              st_neutral())
    anims.append(A("summon", 50, bones, cloth, [(0, bow, None), (14, bow, None), (24, flour, BACK), (38, flour, None), (50, G, EIO)]))
    return write("dumas", anims)


def phantom_swordsman():
    bones, cloth = ctx("phantom_swordsman", {"skirt_b": 4})
    # the fencer's guard: rapier extended, the off hand raised behind
    G = P(dict(torso=(4, 30, 0), head=(-4, -28, 0)), R((-80, -10, 0), (-10, 0, 0), elev=10), L((-130, 20, -50), (-60, 0, 0)),
          st_guard(0.9, "r"))
    run = run_loop(G, bones, cloth, carry=P(R((-70, 0, 6), (-10, 0, 0), elev=0), L((-30, 20, -20), (-50, 0, 0))), lean=16)
    lunge = P(dict(torso=(16, 10, 0), head=(-10, -8, 0)), R((-92, 0, 0), (0, 0, 0), elev=0), L((-20, 10, -60), (-10, 0, 0)),
              st_lunge(1.2, "r", 2.4))
    anims = [idle_loop(G, bones, cloth), run,
             A("attack", 10, bones, cloth, [(0, G, None), (2, add(G, arm_r=(10, 10, 0)), EO), (3, lunge, SNAP), (5, lunge, None), (10, G, EIO)])]
    return write("phantom_swordsman", anims)


# ============================================================================ ASSASSIN OF ALAMUT
def assassin_alamut():
    bones, cloth = ctx("assassin_alamut", {"cape": 6})
    # low and coiled, both blades forward
    G = P(dict(torso=(16, 10, 0), head=(-14, -8, 0)), R((-54, -10, 12), (-40, 0, 0), elev=6), L((-64, 22, -10), (-30, 0, 0), elev=10),
          st_crouch(0.8, 12))
    anims = [idle_loop(G, bones, cloth, amp=0.7),
             walk_loop(G, bones, cloth, carry=P(R((-20, 0, 10), (-40, 0, 0), elev=-20), L((-24, 0, -10), (-40, 0, 0), elev=-20))),
             run_loop(G, bones, cloth, carry=P(R((50, 0, 14), (-10, 0, 0), elev=-60), L((50, 0, -14), (-10, 0, 0), elev=-60)), lean=30)]
    cutR = P(dict(torso=(20, -30, 0), head=(-12, 24, 0)), R((-70, -50, 0), (-6, 0, 0), elev=-20), L((-40, 30, -20), (-40, 0, 0), elev=0),
             st_lunge(0.9, "r", 1.8))
    windR = P(dict(torso=(10, 34, 0), head=(-6, -28, 0)), R((-130, 40, 30), (-30, 0, 0), elev=60), L((-60, 20, -10), (-30, 0, 0), elev=10),
              st_crouch(0.9, 12))
    cutL = P(dict(torso=(20, 30, 0), head=(-12, -24, 0)), R((-40, -30, 20), (-40, 0, 0), elev=0), L((-70, 50, 0), (-6, 0, 0), elev=-20),
             st_lunge(0.9, "l", 1.8))
    anims.append(A("attack1", 10, bones, cloth, [(0, G, None), (2, windR, EO), (4, cutR, ACC), (6, cutR, None), (10, G, EIO)]))
    anims.append(A("attack2", 12, bones, cloth, [(0, G, None), (2, windR, EO), (4, cutR, ACC), (5, cutR, None), (7, cutL, ACC), (8, cutL, None),
                                                 (12, G, EIO)]))
    # attack3: three knives flung side-arm (t7)
    draw = P(dict(torso=(6, 40, 0), head=(-4, -34, 0)), R((-40, 60, 40), (-60, 0, 0), elev=0), L((-70, 10, -10), (-30, 0, 0), elev=10),
             st_crouch(0.8, 14))
    throw = P(dict(torso=(14, -34, 0), head=(-10, 28, 0)), R((-90, -40, 0), (0, 0, 0), elev=0), L((-30, 20, -30), (-40, 0, 0), elev=0),
              st_lunge(0.7, "r", 1.4))
    anims.append(A("attack3", 14, bones, cloth, [(0, G, None), (5, draw, EO), (7, throw, ACC), (9, throw, None), (14, G, EIO)]))
    # skill1: the eagle's dive - a spring (t0-4), wings of the robe spread on high (t4-11), the stoop (t12-16), the strike (t16)
    spring = P(dict(torso=(30, 0, 0), head=(-20, 0, 0)), R((30, 0, 20), (-10, 0, 0), elev=-60), L((30, 0, -20), (-10, 0, 0), elev=-60),
               st_crouch(1.6, 14))
    spread = P(dict(torso=(-6, 0, 0), head=(10, 0, 0), cape=(50, 0, 0)), R((-40, 0, 80), (-10, 0, 0), elev=0), L((-40, 0, -80), (-10, 0, 0), elev=0),
               legs((-30, 0, 0), 60, (10, 0, 0), 40))
    stoop = P(dict(torso=(60, 0, 0), head=(-40, 0, 0), cape=(70, 0, 0)), R((-170, 0, 10), (0, 0, 0), elev=-70), L((-170, 0, -10), (0, 0, 0), elev=-70),
              legs((20, 0, 0), 30, (30, 0, 0), 20))
    land = P(dict(torso=(40, 0, 0), head=(-30, 0, 0), cape=(20, 0, 0)), R((-70, -30, 30), (0, 0, 0), elev=-50), L((-70, 30, -30), (0, 0, 0), elev=-50),
             st_kneel())
    anims.append(A("skill1", 26, bones, cloth, [(0, G, None), (3, spring, EO), (5, spread, EO), (11, add(spread, torso=(10, 0, 0)), EIO),
                                                (13, stoop, EI), (16, land, SNAP), (20, land, None), (26, G, EIO)]))
    # skill2: vanish - a whirl into smoke (t4) and out behind the foe, blade already raised
    whirl = P(dict(torso=(20, 0, 0), head=(-10, 0, 0), cape=(40, 0, 30)), R((-30, 0, 70), (-20, 0, 0), elev=0), L((-30, 0, -70), (-20, 0, 0), elev=0),
              st_crouch(1.0, 10))
    poised = P(dict(torso=(10, 30, 0), head=(-8, -26, 0)), R((-160, 20, 20), (-20, 0, 0), elev=100), L((-60, 20, -10), (-30, 0, 0), elev=10),
               st_crouch(0.8, 12))
    a = A("skill2", 16, bones, cloth, [(0, G, None), (3, whirl, EO), (5, poised, SNAP), (12, poised, None), (16, G, EIO)])
    anims.append(a)
    # skill3: smoke bomb dashed at the feet (t4), a back-spring out of the cloud (t6-14)
    dash_ = P(dict(torso=(30, 0, 0), head=(-20, 0, 0)), R((-20, 0, 20), (-10, 0, 0), elev=-80), L((-60, 20, -10), (-30, 0, 0), elev=10),
              st_crouch(1.2, 10))
    flip = P(dict(torso=(-30, 0, 0), head=(-10, 0, 0), cape=(60, 0, 0)), R((-140, 0, 40), (-10, 0, 0), elev=40), L((-140, 0, -40), (-10, 0, 0), elev=40),
             legs((-60, 0, 0), 80, (-40, 0, 0), 70))
    anims.append(A("skill3", 14, bones, cloth, [(0, G, None), (3, dash_, EO), (4, dash_, None), (6, flip, BACK), (11, flip, None), (14, G, EIO)]))
    # np: Eagle's Nest - the call (t0-12), nine blink-cuts every 5 ticks (t14-54), aloft (t58-67), the great stoop (t68-72)
    call = P(dict(torso=(-10, 0, 0), head=(-20, 0, 0), cape=(30, 0, 0)), R((-60, 0, 70), (-10, 0, 0), elev=20), L((-60, 0, -70), (-10, 0, 0), elev=20),
             st_wide(0.8, 10))
    k = [(0, G, None), (4, call, BACK), (12, call, None)]
    for i in range(9):
        t = 14 + i * 5
        hit = cutR if i % 2 == 0 else cutL
        k += [(t, hit, SNAP), (t + 3, add(hit, torso=(10, 0, 0)), None), (t + 4, G, EO)]
    k += [(58, spread, SNAP), (66, add(spread, torso=(14, 0, 0)), EIO), (69, stoop, EI), (72, land, SNAP), (84, land, None), (100, G, EIO)]
    anims.append(A("np", 100, bones, cloth, k))
    # summon: kneeling with blades crossed, rises into the guard
    kn = P(dict(torso=(20, 0, 0), head=(20, 0, 0)), R((-60, -40, 0), (-60, 0, 0), elev=60), L((-60, 40, 0), (-60, 0, 0), elev=60), st_kneel())
    anims.append(A("summon", 50, bones, cloth, [(0, kn, None), (18, kn, None), (30, spread, BACK), (40, G, EIO), (50, G, None)]))
    return write("assassin_alamut", anims)


# ============================================================================ JACK (Berserker)
def jack():
    bones, cloth = ctx("jack", {"cape": 6, "skirt_b": 6})
    # hunched, arms low and loose, knives trailing
    G = P(dict(torso=(22, 0, 0), head=(-18, 0, 6)), R((-24, 0, 16), (-30, 0, 0), elev=-40), L((-24, 0, -16), (-30, 0, 0), elev=-40),
          st_crouch(0.7, 10))

    def sway(p, ph):
        s = sn(ph)
        return add(p, head=(2 * s, 0, 6 * sn(ph * 0.5)), torso=(1.5 * s, 0, 0))
    anims = [idle_loop(G, bones, cloth, amp=1.4, extra=sway),
             walk_loop(G, bones, cloth, carry=P(R((-10, 0, 20), (-20, 0, 0), elev=-50), L((-10, 0, -20), (-20, 0, 0), elev=-50)), lean=8),
             run_loop(G, bones, cloth, carry=P(R((60, 0, 20), (-10, 0, 0), elev=-70), L((60, 0, -20), (-10, 0, 0), elev=-70)), lean=34)]
    rR = P(dict(torso=(26, -30, 0), head=(-20, 24, 0)), R((-80, -60, 0), (-6, 0, 0), elev=-24), L((-30, 20, -20), (-30, 0, 0), elev=-40),
           st_lunge(0.9, "r", 1.6))
    rL = P(dict(torso=(26, 30, 0), head=(-20, -24, 0)), R((-30, -20, 20), (-30, 0, 0), elev=-40), L((-80, 60, 0), (-6, 0, 0), elev=-24),
           st_lunge(0.9, "l", 1.6))
    wR = P(dict(torso=(20, 34, 0), head=(-16, -28, 0)), R((-140, 50, 30), (-20, 0, 0), elev=70), L((-30, 0, -20), (-30, 0, 0), elev=-40),
           st_crouch(0.9, 10))
    anims.append(A("attack1", 10, bones, cloth, [(0, G, None), (2, wR, EO), (3, rR, ACC), (5, rR, None), (6, rL, ACC), (7, rL, None), (10, G, EIO)]))
    k = [(0, G, None), (2, wR, EO)]
    for i, t in enumerate((3, 5, 7, 9)):
        k.append((t, add(rR if i % 2 == 0 else rL, torso=(0, 0, 8 * (1 if i % 2 else -1))), ACC))
    k += [(11, rL, None), (16, G, EIO)]
    anims.append(A("attack2", 16, bones, cloth, k))
    # attack3: lunge low (t5), the X-cut at the end (t7)
    low = P(dict(torso=(40, 0, 0), head=(-34, 0, 0)), R((-20, 20, 40), (-20, 0, 0), elev=-20), L((-20, -20, -40), (-20, 0, 0), elev=-20),
            st_lunge(1.4, "r", 2.4))
    cross = P(dict(torso=(30, 0, 0), head=(-24, 0, 0)), R((-90, -60, 0), (0, 0, 0), elev=-20), L((-90, 60, 0), (0, 0, 0), elev=-20),
              st_lunge(1.2, "r", 2.4))
    anims.append(A("attack3", 14, bones, cloth, [(0, G, None), (4, low, EO), (6, low, None), (7, cross, SNAP), (9, cross, None), (14, G, EIO)]))
    # skill1: London Fog - arms spread, the fog breathed out (t4)
    exhale = P(dict(torso=(-14, 0, 0), head=(-30, 0, 0), cape=(40, 0, 0)), R((-50, 0, 70), (-20, 0, 0), elev=-10), L((-50, 0, -70), (-20, 0, 0), elev=-10),
               st_wide(0.8, 12))
    k = [(0, G, None), (4, exhale, BACK)]
    hold(k, exhale, 6, 16, 3, 0.6)
    k += [(24, G, EIO)]
    anims.append(A("skill1", 24, bones, cloth, k))
    # skill2: gaslight step - gone (t3), there behind you, the cut (t6)
    anims.append(A("skill2", 14, bones, cloth, [(0, G, None), (2, P(G, torso=(40, 0, 0)), EO), (4, wR, SNAP), (6, rR, ACC), (8, rR, None),
                                                (14, G, EIO)]))
    # skill3: night terror - the shriek (t5-14)
    shriek = P(dict(torso=(-20, 0, 0), head=(-34, 0, 0), cape=(50, 0, 0)), R((-120, -20, 60), (-40, 0, 0), elev=40),
               L((-120, 20, -60), (-40, 0, 0), elev=40), st_wide(1.0, 14))
    k = [(0, G, None), (3, P(G, torso=(40, 0, 0)), EO), (5, shriek, SNAP)]
    hold(k, shriek, 7, 15, 2, 1.2, 0.1)
    k += [(20, G, EIO)]
    anims.append(A("skill3", 20, bones, cloth, k))
    # np: Fog of Whitechapel - breathes the city of fog (t0-12), cuts from the fog every 6 ticks (t16-76),
    # rises behind the foe (t82) and makes the final X (t90)
    k = [(0, G, None), (4, exhale, BACK), (12, exhale, None)]
    for i in range(11):
        t = 16 + i * 6
        hit = rR if i % 2 == 0 else rL
        k += [(t - 1, wR, EO), (t, hit, ACC), (t + 2, hit, None), (t + 4, G, EO)]
    rise = P(dict(torso=(-6, 0, 0), head=(-10, 0, 0), cape=(20, 0, 0)), R((-170, 30, 30), (-20, 0, 0), elev=110),
             L((-170, -30, -30), (-20, 0, 0), elev=110), st_neutral(0.2))
    k += [(82, rise, BACK), (88, add(rise, torso=(-6, 0, 0)), EIO), (90, cross, ACC), (98, cross, None), (110, G, EIO)]
    anims.append(A("np", 110, bones, cloth, k))
    # summon: an unfolding out of the fog, from a crouch to a slow, tilted stare
    curl = P(dict(torso=(60, 0, 0), head=(20, 0, 0)), R((-10, 0, 30), (-60, 0, 0), elev=-80), L((-10, 0, -30), (-60, 0, 0), elev=-80), st_crouch(2.0, 6))
    tilt = P(G, head=(-10, 0, 24))
    anims.append(A("summon", 50, bones, cloth, [(0, curl, None), (16, curl, None), (32, exhale, EIO), (42, tilt, EIO), (50, G, EIO)]))
    return write("jack", anims)


# ============================================================================ PALE RIDER (Rider)
def pale_rider():
    bones = geo_bones("pale_rider")
    cloth = make_cloth(bones, {"cape": 8})

    def rider_hold(s=0.0, elev=74):
        arm = (-24 + 3 * s, 0, 8)
        return {"rider": (2 * s, 0, 0), "rider_torso": (4 + 2 * s, 0, 0), "rider_head": (-4 - 2 * s, 0, 0), "rider_arm_r": arm,
                "rider_weapon_r": (-elev - arm[0], 0, 0), "rider_arm_l": (-30, -10, -10), "rider_weapon_l": (0, 0, 0)}

    def stand(ph=0.0):
        s = sn(ph)
        p = {"body": rp((0, 0, 0), (0, 0.2 * s, 0)), "neck": (-4 + 2 * s, 0, 0), "head": (8 - 2 * s, 0, 0), "tail": (14 + 3 * s, 0, 3 * s)}
        p.update(rider_hold(s))
        return p

    def gallop(ph, stride=1.0, rider=None):
        p = gallop_pose(ph, stride=stride)
        s = sn(ph)
        p.update(rider_hold(s, 60))
        p.update({"rider": (-4 * s - 6, 0, 0), "cape": (40 + 10 * s, 0, 0)})
        if rider:
            p.update(rider)
        return p

    def rear(k=1.0):
        return {"body": rp((-34 * k, 0, 0), (0, 3 * k, 2 * k)), "neck": (-20 * k, 0, 0), "head": (20 * k, 0, 0),
                "leg_front_r": (-70 * k, 0, 0), "shin_front_r": (90 * k, 0, 0), "leg_front_l": (-50 * k, 0, 0), "shin_front_l": (100 * k, 0, 0),
                "leg_back_r": (30 * k, 0, 0), "shin_back_r": (-10 * k, 0, 0), "leg_back_l": (40 * k, 0, 0), "shin_back_l": (-20 * k, 0, 0),
                "tail": (40 * k, 0, 0), "rider": (30 * k, 0, 0)}

    def stomp():
        return {"body": rp((10, 0, 0), (0, -1, -1)), "neck": (14, 0, 0), "head": (-6, 0, 0), "leg_front_r": (-20, 0, 0), "shin_front_r": (0, 0, 0),
                "leg_front_l": (-30, 0, 0), "shin_front_l": (10, 0, 0), "leg_back_r": (-6, 0, 0), "leg_back_l": (0, 0, 0), "tail": (20, 0, 0),
                "rider": (-8, 0, 0)}

    def A2(name, ticks, keys):
        return Anim(name, ticks, bones=bones, cloth=cloth).seq(keys)

    G = stand()
    anims = [Anim("idle", 60, loop=True, bones=bones, cloth=cloth).sample(stand, 8),
             Anim("walk", 20, loop=True, bones=bones, cloth=cloth).sample(lambda ph: gallop(ph, 0.45, {"cape": (16, 0, 0), "rider": (-2, 0, 0)}), 10),
             Anim("run", 12, loop=True, bones=bones, cloth=cloth).sample(lambda ph: gallop(ph, 1.1), 12)]
    # attack1: rear (t0-5) and the hooves come down (t7)
    raised = P(G, rear(), rider_hold(0, 80))
    down = P(G, stomp(), {"rider_arm_r": (-40, 0, 10), "rider_weapon_r": (-30, 0, 0)})
    anims.append(A2("attack1", 14, [(0, G, None), (5, raised, EO), (7, down, ACC), (9, down, None), (14, G, EIO)]))
    # attack2: the harvest-blade swept low from the saddle, right to left (t8)
    wind = P(G, {"rider_torso": (-6, 50, 0), "rider_head": (0, -30, 0), "rider_arm_r": (-130, 70, 20), "rider_weapon_r": (130 - 10, 0, 0),
                 "rider_arm_l": (-40, -20, -30), "neck": (0, 10, 0)})
    reap = P(G, {"rider_torso": (14, -50, 0), "rider_head": (-6, 30, 0), "rider_arm_r": (-80, -70, 0), "rider_weapon_r": (80 + 14, 0, 0),
                 "rider_arm_l": (-20, 20, -40), "neck": (6, -14, 0), "head": (6, -10, 0), "body": rp((0, -8, 0), (0, -0.4, 0))})
    anims.append(A2("attack2", 16, [(0, G, None), (5, wind, EO), (8, reap, ACC), (10, reap, None), (16, G, EIO)]))
    # attack3: rear and ride them down (gallop t4-14)
    k = [(0, G, None), (3, P(G, rear(0.7)), EO)]
    for i in range(11):
        k.append((4 + i, gallop((i % 6) / 6, 1.2, {"rider_arm_r": (-70, 30, 10), "rider_weapon_r": (70 + 10, 0, 0)}), None))
    k += [(16, P(G, rear(0.3)), EIO), (20, G, EIO)]
    anims.append(A2("attack3", 20, k))
    # skill1: pestilence - the bony hand points and the sickness goes where it points (t10)
    reach = P(G, {"rider_arm_l": (-100, -10, -10), "rider_torso": (8, 20, 0), "rider_head": (-10, -14, 0), "neck": (-10, 0, 0), "head": (10, 0, 0)})
    k = [(0, G, None), (6, P(reach, {"rider_arm_l": (-130, -10, -20)}), EIO), (10, reach, SNAP)]
    hold(k, reach, 12, 18, 2, 0.4)
    k += [(24, G, EIO)]
    anims.append(A2("skill1", 24, k))
    # skill2: famine - arms spread, the hunger drawn in (t6)
    drink = P(G, {"rider_torso": (-14, 0, 0), "rider_head": (-24, 0, 0), "rider_arm_r": (-60, 0, 60), "rider_weapon_r": (60 - 20, 0, 0),
                  "rider_arm_l": (-60, 0, -60), "neck": (-14, 0, 0), "head": (-10, 0, 0)}, rear(0.25))
    k = [(0, G, None), (6, drink, BACK)]
    hold(k, drink, 8, 15, 2, 0.6)
    k += [(20, G, EIO)]
    anims.append(A2("skill2", 20, k))
    # skill3: Hades follows - the sickle raised (t6), the rearing call (t12)
    hail = P(G, {"rider_torso": (-10, 0, 0), "rider_head": (-20, 0, 0), "rider_arm_r": (-170, 0, 10), "rider_weapon_r": (170 - 100, 0, 0)})
    k = [(0, G, None), (6, hail, EIO), (12, P(hail, rear()), BACK)]
    hold(k, P(hail, rear()), 14, 20, 2, 0.5)
    k += [(26, G, EIO)]
    anims.append(A2("skill3", 26, k))
    # np: the Fourth Seal - the sickle lifted to the heavens (t0-29), the seal breaks (t30), three passes (t34-78), the end (t96)
    seal = P(hail, rear(0.9))
    flinch = P(hail, rear(0.6), {"rider_torso": (-24, 0, 0), "rider_head": (-34, 0, 0)})
    k = [(0, G, None), (6, hail, EIO), (10, seal, BACK)]
    hold(k, seal, 12, 28, 3, 0.4)
    k += [(30, flinch, SNAP), (33, P(G, rear(0.4)), EIO)]
    reap_out = {"rider_arm_r": (-80, -40, 30), "rider_weapon_r": (80 + 6, 0, 0), "rider_torso": (14, -20, 0), "rider_arm_l": (-40, 0, -30)}
    for pi in range(3):
        st = 34 + pi * 16
        for i in range(0, 13, 2):
            k.append((st + 1 + i, gallop((i % 6) / 6, 1.3, reap_out), None))
        k.append((st + 14, P(G, rear(0.35)), EIO))
    lift = P(G, rear(0.8), {"rider_torso": (-14, 20, 0), "rider_arm_r": (-176, 20, 10), "rider_weapon_r": (176 - 120, 0, 0)})
    crash = P(G, stomp(), {"rider_torso": (24, -10, 0), "rider_head": (-10, 0, 0), "rider_arm_r": (-70, -10, 10), "rider_weapon_r": (70 + 40, 0, 0)})
    k += [(86, G, EIO), (92, lift, BACK), (96, crash, ACC), (104, crash, None), (120, G, EIO)]
    anims.append(A2("np", 120, k))
    # summon: rising out of the earth rearing, the sickle lifted
    low = P(G, {"body": rp((10, 0, 0), (0, -6, 0)), "neck": (30, 0, 0), "head": (20, 0, 0), "rider": (30, 0, 0), "rider_head": (30, 0, 0)})
    anims.append(A2("summon", 60, [(0, low, None), (14, low, None), (28, P(hail, rear()), BACK), (44, P(hail, rear()), None), (60, G, EIO)]))
    return write("pale_rider", anims)


ALL = {"enkidu": enkidu, "richard": richard, "phantom_knight": phantom_knight, "phantom_lion": phantom_lion,
       "alcides": alcides, "hippolyta": hippolyta, "phantom_amazon": phantom_amazon, "dumas": dumas,
       "phantom_swordsman": phantom_swordsman, "assassin_alamut": assassin_alamut, "jack": jack, "pale_rider": pale_rider, "phantom_wraith": phantom_wraith}

if __name__ == "__main__":
    for n in (sys.argv[1:] or list(ALL)):
        print(ALL[n]())
