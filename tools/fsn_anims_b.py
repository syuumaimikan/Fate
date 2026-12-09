"""Fate/stay night animations, part 2: Lancer, Archer, Rider, Caster, Assassin, Berserker, Pegasus, Spartoi."""
from anim_lib import (Anim, P, add, rp, re, SKIP, R, L, legs, st_neutral, st_guard, st_lunge, st_crouch, st_wide, st_kneel,
                      idle_loop, walk_loop, run_loop, make_cloth, geo_bones, write, tremble, sn, cs, ZERO)
from fsn_anims import ctx, A, EO, EIO, SNAP, ACC, BACK, CUB


def spin_keys(base_keys, bone, axis, plan):
    """plan: [(tick, deg)] - writes one axis of a bone into the pose keys (adds linear keys if a tick is missing)."""
    out = [[t, dict(pose), e] for t, pose, e in base_keys]
    for t, deg in plan:
        hit = [k for k in out if abs(k[0] - t) < 1e-6]
        if not hit:
            prev = max((k for k in out if k[0] < t), key=lambda k: k[0])
            out.append([t, dict(prev[1]), "linear"])
            out.sort(key=lambda k: k[0])
            hit = [k for k in out if abs(k[0] - t) < 1e-6]
        v = [0.0, 0.0, 0.0]
        v[axis] = deg
        hit[0][1][bone] = tuple(v)
    for k in out:
        k[1].setdefault(bone, ZERO)
    return out


def finish(keys, bone):
    """last key snaps the spun bone back to 0 with 'step' (it sits at a full turn, so nothing visibly jumps)."""
    keys[-1][1][bone] = re(ZERO, "step")
    return [tuple(k) for k in keys]


# ============================================================================ CU CHULAINN
def cu():
    bones, cloth = ctx("cu_chulainn", {"cape": 5, "braid": 4})
    G = P(dict(torso=(14, 18, 0), head=(-10, -18, 0)),
          R((-38, -12, 4), (-40, 0, 0), elev=22),
          L((-62, 38, 0), (-22, 0, 0)),
          legs((22, 0, 6), 30, (-30, 0, -6), 36, hip=(0, -1.8, 0)))
    anims = [idle_loop(G, bones, cloth, amp=1.2),
             walk_loop(G, bones, cloth, carry=R((-6, 0, 6), (-26, 0, 0), elev=2), lean=6),
             run_loop(G, bones, cloth, carry=R((12, 0, 10), (-32, 0, 0), elev=14), lean=20, stride=56)]
    # attack1: thrust (t4)
    pull = P(dict(torso=(8, 32, 0), head=(-6, -30, 0)), R((32, 0, 10), (-78, 0, 0), elev=-4),
             L((-70, 35, 0), (-10, 0, 0)), legs((26, 0, 6), 36, (-34, 0, -6), 44, hip=(0, -2.2, 0.8)))
    thr = P(dict(torso=(16, -8, 0), head=(-14, 8, 0), braid=(25, 0, 0)), R((-88, -6, 0), (-4, 0, 0), elev=-2),
            L((-30, 10, -30), (-30, 0, 0)), st_lunge(1.0, "l", 2.6))
    anims.append(A("attack1", 10, bones, cloth, [(0, G, None), (2, pull, EO), (4, thr, SNAP), (6, thr, None), (10, G, EIO)]))
    # attack2: spinning sweep (VFX at t7 starts behind and sweeps through the right)
    out = P(dict(torso=(10, 0, 0), head=(-6, 0, 0), braid=(30, 0, 20), cape=(30, 0, 0)),
            R((-90, 90, 0), (0, 0, 0), w=(90, 0, 0)), L((-30, 0, -40), (-40, 0, 0)), st_wide(1.6, 12))
    k = [(0, G, None), (3, out, EO), (7, out, "linear"), (9, out, "linear"), (12, out, EO), (13.9, G, EIO), (14, G, None)]
    k = spin_keys(k, "root", 1, [(0, 0), (3, 90), (5, -30), (7, -120), (9, -250), (12, -340), (13.9, -360)])
    anims.append(A("attack2", 14, bones, cloth, finish(k, "root")))
    # attack3: three rapid thrusts (t4 high, t7 mid, t10 low)
    k = [(0, G, None), (2, pull, EO)]
    for t, el in ((4, 6), (7, -4), (10, -16)):
        k.append((t, add(thr, arm_r=(-el * 0.4, 0, 0), weapon_r=(-el * 0.6, 0, 0)), SNAP))
        k.append((t + 1.5, add(pull, arm_r=(-10, 0, 0)), EO))
    k = k[:-1] + [(12, thr, None), (16, G, EIO)]
    anims.append(A("attack3", 16, bones, cloth, k))
    # skill1: dash and lunge (t7)
    dash = P(dict(torso=(30, 10, 0), head=(-26, -10, 0), cape=(55, 0, 0), braid=(55, 0, 0)),
             R((10, 0, 8), (-50, 0, 0), elev=24), L((-60, 35, 0), (-20, 0, 0)),
             legs((-55, 0, 4), 50, (40, 0, -4), 40, hip=(0, -2.6, 0)))
    anims.append(A("skill1", 12, bones, cloth, [(0, G, None), (1, dash, EO), (4, add(dash, leg_r=(40, 0, 0), leg_l=(-50, 0, 0)), EIO),
                                                (6, dash, EIO), (7, P(thr, cape=(40, 0, 0)), SNAP), (9, thr, None), (12, G, EIO)]))
    # skill2: a rune traced in the air (t2-12), released with the palm (t13)
    draw = P(dict(torso=(2, -10, 0), head=(-4, 10, 0)), R((10, 0, 10), (-30, 0, 0), elev=10),
             L((-105, 15, -10), (-15, 0, 0)), st_guard(0.6, "l"))
    k = [(0, G, None), (2, draw, EO)]
    for i, o in enumerate([(-15, 0, 20), (10, 0, -15), (-10, 0, -20), (15, 0, 15), (0, 0, 0)]):
        k.append((4 + i * 2, add(draw, arm_l=o, forearm_l=(o[0] * 0.3, 0, 0)), EIO))
    palm = P(draw, dict(torso=(12, -18, 0)), L((-92, 0, 0), (0, 0, 0)), st_lunge(0.6, "l", 1.4))
    k += [(13, palm, SNAP), (17, palm, None), (24, G, EIO)]
    anims.append(A("skill2", 24, bones, cloth, k))
    # np: the heart-piercing thrust - crouch & charge (t0-24), blink + thrust (t26), curse (t29)
    crouch = P(dict(torso=(32, 26, 0), head=(-30, -22, 0), braid=(10, 0, 0)), R((30, 15, 15), (-60, 0, 0), elev=32),
               L((-30, 32, 0), (-20, 0, 0)), legs((40, 0, 10), 75, (-62, 0, -10), 82, hip=(0, -4.6, 1)))
    stab = P(dict(torso=(18, -6, 0), head=(-14, 6, 0), cape=(45, 0, 0), braid=(45, 0, 0)), R((-90, -5, 0), (-2, 0, 0), elev=8),
             L((-20, 0, -40), (-20, 0, 0)), st_lunge(1.3, "l", 3.0))
    k = [(0, G, None), (6, crouch, CUB)]
    for i, t in enumerate(range(9, 24, 3)):
        k.append((t, tremble(crouch, i, 0.6 + i * 0.25), EIO))
    k += [(24, add(crouch, torso=(4, 4, 0), arm_r=(8, 0, 0)), EIO), (26, stab, SNAP), (29, add(stab, torso=(3, 0, 0)), EO),
          (36, stab, None), (46, G, EIO)]
    anims.append(A("np", 46, bones, cloth, k))
    # np2: leap (t3), hang in the air with the javelin drawn (t14-46), release (t48), land
    pre = P(dict(torso=(30, 10, 0), head=(-26, 0, 0)), R((30, 0, 20), (-40, 0, 0), elev=20), L((20, 0, -20), (-30, 0, 0)),
            st_crouch(1.1, 8))
    jump = P(dict(torso=(-6, 0, 0), head=(-14, 0, 0), cape=(-10, 0, 0), braid=(-20, 0, 0)),
             R((-40, 0, 40), (-30, 0, 0), elev=-20), L((-60, 0, -40), (-20, 0, 0)), legs((10, 0, 3), 10, (14, 0, -3), 20))
    aim = P(dict(torso=(-20, 38, 0), head=(4, -36, 0), cape=(20, 0, 0), braid=(25, 0, 0)),
            R((-165, -38, 12), (-35, 0, 0), elev=-15), L((-100, 0, 0), (0, 0, 0)),
            legs((24, 0, 4), 60, (-62, 0, -4), 72))
    coil = add(aim, torso=(-6, 8, 0), arm_r=(8, 0, 4), weapon_r=(-8, 0, 0), arm_l=(-6, 0, 0))
    throw = P(dict(torso=(30, -32, 0), head=(-22, 30, 0), cape=(40, 0, 0), braid=(40, 0, 0)),
              R((-112, -10, 16), (-6, 0, 0), elev=0), L((25, 0, -30), (-30, 0, 0)),
              legs((-40, 0, 4), 40, (30, 0, -4), 50))
    land = P(dict(torso=(28, 10, 0), head=(-24, 0, 0)), R((10, 0, 20), (-40, 0, 0), elev=6), L((-30, 0, -30), (-30, 0, 0)),
             st_crouch(1.0, 10))
    k = [(0, G, None), (3, pre, EO), (6, jump, EO), (14, aim, CUB)]
    for i, t in enumerate(range(18, 44, 4)):
        k.append((t, tremble(aim, i, 0.6 + i * 0.3), EIO))
    k += [(46, coil, EIO), (48, throw, SNAP), (54, add(throw, torso=(6, 0, 0)), EO), (60, jump, EIO), (64, land, EO),
          (72, G, EIO)]
    anims.append(A("np2", 72, bones, cloth, k))
    # summon: crouched hound -> springs up -> twirls the spear -> plants it with a grin
    low = P(dict(torso=(48, 0, 0), head=(-36, 0, 0)), R((10, 0, 20), (-20, 0, 0), elev=-190),
            L((-70, 0, -10), (-10, 0, 0)), st_crouch(1.3, 10))
    up = P(dict(torso=(-4, 0, 0), head=(-6, 0, 0)), R((-20, 0, 70), (-10, 0, 0), w=(0, 0, 0)), L((-10, 0, -20), (-20, 0, 0)),
           st_guard(0.4, "l"))
    plant = P(dict(torso=(0, 10, 0), head=(-4, -14, 8)), R((-22, 0, 18), (-52, 0, 0), elev=90),
              L((10, 0, -12), (-70, 0, 0)), legs((6, 0, 5), 4, (-4, 0, -2), 6))
    k = [(0, low, None), (10, low, None), (15, up, BACK), (18, up, None), (32, up, None), (37, plant, EO), (44, plant, None),
         (50, G, EIO)]
    k = [(t, (P(p, weapon_r=SKIP) if 18 < t < 32 else p), e) for t, p, e in k]
    a = Anim("summon", 50, bones=bones, cloth=cloth).seq(k)
    a.spin("weapon_r", 0, 18, 32, -720)
    anims.append(a)
    return write("cu_chulainn", anims)


# ============================================================================ GILGAMESH
def gilgamesh():
    bones, cloth = ctx("gilgamesh", {"cape": 3})
    crossed = P(R((-42, -38, -4), (-88, 0, 0)), L((-40, 40, 4), (-92, 0, 0)))
    stand = legs((-4, 0, 4), 4, (6, 0, -2), 6, hip=(0, 0, 0), hips_r=(0, 0, 3))
    G = P(dict(torso=(-4, 0, 0), head=(-7, 0, 2)), crossed, stand)
    anims = [idle_loop(G, bones, cloth, amp=0.8),
             walk_loop(G, bones, cloth, carry=crossed, lean=-2, stride=22, bob=0.4),
             run_loop(G, bones, cloth, lean=12)]
    # attack1: an open palm sweeps outward - the gates answer (t2)
    sweep = P(dict(torso=(-6, -10, 0), head=(-8, 8, 0)), R((-98, 10, 38), (-6, 0, 0)), L((-38, 38, 4), (-90, 0, 0)), stand)
    anims.append(A("attack1", 20, bones, cloth, [(0, G, None), (2, sweep, BACK), (5, add(sweep, arm_r=(-4, 0, 6)), EO),
                                                 (14, sweep, None), (20, G, EIO)]))
    # attack2: points at the offender (t2)
    point = P(dict(torso=(0, 16, 0), head=(-6, -14, 0)), R((-90, -12, 0), (-4, 0, 0)), L((-38, 38, 4), (-90, 0, 0)),
              legs((-8, 0, 3), 6, (8, 0, -3), 6))
    anims.append(A("attack2", 14, bones, cloth, [(0, G, None), (2, point, SNAP), (10, point, None), (14, G, EIO)]))
    # skill1: a hand raised to the sky (gates above, t6), then let them fall (t30)
    sky = P(dict(torso=(-10, 0, 0), head=(-28, 0, 0), cape=(2, 0, 0)), R((-176, 0, -6), (0, 0, 0)), L((10, 0, -16), (-20, 0, 0)),
            st_wide(0.4, 6))
    drop = P(dict(torso=(6, 0, 0), head=(-4, 0, 0)), R((-62, -10, 12), (-6, 0, 0)), L((10, 0, -16), (-20, 0, 0)), st_wide(0.6, 6))
    anims.append(A("skill1", 40, bones, cloth, [(0, G, None), (6, sky, CUB), (14, add(sky, arm_r=(0, 0, -4)), EIO),
                                                (26, sky, EIO), (30, drop, SNAP), (34, drop, None), (40, G, EIO)]))
    # skill2: chains - arms flung forward (t2), then a clenched pull
    fling = P(dict(torso=(8, 0, 0), head=(-10, 0, 0)), R((-92, 0, 26), (0, 0, 0)), L((-92, 0, -26), (0, 0, 0)), st_wide(0.8, 8))
    pullp = P(dict(torso=(-12, 0, 0), head=(-6, 0, 0)), R((-50, 0, 30), (-80, 0, 0)), L((-50, 0, -30), (-80, 0, 0)),
              legs((14, 0, 6), 16, (-14, 0, -6), 18, hip=(0, -1, 0.6)))
    k = [(0, G, None), (2, fling, SNAP), (6, fling, None), (9, pullp, EO)]
    for i, t in enumerate(range(12, 24, 3)):
        k.append((t, tremble(pullp, i, 1.2), EIO))
    k += [(30, G, EIO)]
    anims.append(A("skill2", 30, bones, cloth, k))
    # np: reaches into the vault (t0-8), draws the key-blade forward, the cylinders spin up, release at t76
    reach = P(dict(torso=(-8, -24, 0), head=(-6, 22, 0)), R((30, -30, 60), (-30, 0, 0), elev=0),
              L((-30, 0, -40), (-20, 0, 0)), st_wide(0.6, 8))
    hold = P(dict(torso=(-2, 6, 0), head=(-8, -6, 0), cape=(6, 0, 0)), R((-86, -4, 6), (-6, 0, 0), elev=0),
             L((-14, 0, -72), (-6, 0, 0)), st_wide(1.2, 12))
    fire = P(dict(torso=(16, 0, 0), head=(-14, 0, 0), cape=(26, 0, 0)), R((-92, 0, 4), (-2, 0, 0), elev=0),
             L((-30, 0, -82), (-4, 0, 0)), st_lunge(0.8, "r", 1.6))
    k = [(0, G, None), (6, reach, EO), (10, hold, BACK)]
    for i, t in enumerate(range(16, 70, 6)):
        k.append((t, tremble(hold, i, 0.4 + i * 0.12), EIO))
    k += [(73, add(hold, torso=(-8, 0, 0), arm_r=(6, 0, 0)), EIO), (76, fire, SNAP)]
    for i, t in enumerate(range(80, 104, 4)):
        k.append((t, tremble(fire, i, 1.4), "linear"))
    k += [(106, fire, None), (112, G, EIO)]
    a = Anim("np", 112, bones=bones, cloth=cloth).seq(k)
    for seg, sgn in (("ea_seg0", 1), ("ea_seg1", -1), ("ea_seg2", 1)):
        t0, deg = 8, 0.0
        for t1, rate in ((30, 30), (60, 50), (76, 80), (110, 110)):
            a.spin(seg, 2, t0, t1, sgn * rate * (t1 - t0), base=(0, 0, deg))
            deg += sgn * rate * (t1 - t0)
            t0 = t1
    anims.append(a)
    # summon: arrives in a rain of gold, arms open -> folds them, chin raised
    open_ = P(dict(torso=(-12, 0, 0), head=(-26, 0, 0)), R((-30, 0, 70), (-10, 0, 0)), L((-30, 0, -70), (-10, 0, 0)), st_neutral())
    anims.append(A("summon", 50, bones, cloth, [(0, open_, None), (14, add(open_, arm_r=(0, 0, 10), arm_l=(0, 0, -10)), EIO),
                                                (28, P(G, head=(-4, 0, 0)), CUB), (38, P(G, head=(-12, -10, 6)), EIO),
                                                (50, G, EIO)]))
    return write("gilgamesh", anims)


# ============================================================================ MEDUSA
def medusa():
    bones, cloth = ctx("medusa", {"hair_long": 6})
    G = P(dict(torso=(20, 0, 0), head=(-18, 0, 0)),
          R((-26, 10, 28), (-55, 0, 0), elev=-24), L((-26, -10, -28), (-55, 0, 0), elev=-24),
          legs((-26, 0, 12), 52, (6, 0, -12), 42, hip=(0, -2.4, 0)))

    def snake_track(p, ph):
        q = dict(p)
        for i in range(4):
            q[f"snake{i}"] = (8 * sn(ph * 2 + i * 0.25), 6 * sn(ph * 2 + i * 0.3 + 0.1), 10 * sn(ph * 2 + i * 0.2))
        return q

    def wr(keys, rate=0.1):
        return [(t, snake_track(p, t * rate), e) for t, p, e in keys]

    anims = [idle_loop(G, bones, cloth, extra=snake_track),
             walk_loop(G, bones, cloth, carry=P(R((-20, 10, 20), (-45, 0, 0), elev=-30), L((-20, -10, -20), (-45, 0, 0), elev=-30)),
                       lean=14, stride=24, extra=snake_track),
             run_loop(G, bones, cloth, carry=P(R((50, 0, 14), (-10, 0, 0), elev=-170), L((50, 0, -14), (-10, 0, 0), elev=-170)),
                      lean=30, stride=58, extra=snake_track)]
    # attack1: crossing dagger cuts (t3 right, t6 left)
    rw = P(G, dict(torso=(14, 28, 0)), R((-125, 40, 40), (-20, 0, 0), elev=20))
    rs = P(G, dict(torso=(22, -24, 0)), R((-62, -50, 0), (-10, 0, 0), elev=-10), st_lunge(0.6, "r", 1.0))
    lw = P(rs, L((-125, -40, -40), (-20, 0, 0), elev=20), dict(torso=(16, -30, 0)))
    ls = P(lw, dict(torso=(22, 24, 0)), L((-62, 50, 0), (-10, 0, 0), elev=-10), st_lunge(0.6, "l", 1.2))
    anims.append(A("attack1", 10, bones, cloth, wr([(0, G, None), (2, rw, EO), (3, rs, SNAP), (5, lw, EO), (6, ls, SNAP),
                                                    (8, ls, None), (10, G, EIO)])))
    # attack2: spinning kick (VFX at t6 starts behind and sweeps through the right)
    chamber = P(dict(torso=(10, 0, 0), head=(-8, 0, 0), hair_long=(30, 0, 0)),
                R((-40, 0, 50), (-40, 0, 0), elev=-20), L((-40, 0, -50), (-40, 0, 0), elev=-20),
                legs((-60, 0, 20), 90, (-10, 0, -6), 40, hip=(0, -1.6, 0)))
    kick = P(dict(torso=(-14, 0, -18), head=(-4, 0, 14), hair_long=(50, 0, 30)),
             R((-30, 0, 60), (-20, 0, 0), elev=-20), L((-30, 0, -40), (-30, 0, 0), elev=-20),
             legs((-12, 0, 82), 4, (8, 0, -4), 12, hip=(0, 0.6, 0)))
    k = [(0, G, None), (2, chamber, EO), (4, kick, EO), (6, kick, "linear"), (8, kick, "linear"), (10, chamber, EO),
         (11.9, G, EIO), (12, G, None)]
    k = spin_keys(k, "root", 1, [(0, 0), (2, 90), (4, 10), (6, -80), (8, -250), (10, -330), (11.9, -360)])
    anims.append(A("attack2", 12, bones, cloth, wr(finish(k, "root"))))
    # skill1: chain-dagger throw (t3), hit (t5), yank (t8)
    wind = P(G, dict(torso=(6, 30, 0), head=(-10, -26, 0)), R((-150, 10, 30), (-30, 0, 0), elev=60))
    cast = P(G, dict(torso=(22, -10, 0), head=(-18, 10, 0)), R((-86, -6, 4), (-4, 0, 0), elev=0), st_lunge(0.7, "r", 1.4))
    yank = P(G, dict(torso=(-6, 26, 0), head=(-10, -22, 0), hair_long=(-6, 0, 0)), R((28, 0, 22), (-95, 0, 0), elev=0),
             legs((24, 0, 10), 30, (-30, 0, -10), 40, hip=(0, -1.6, 1)))
    anims.append(A("skill1", 18, bones, cloth, wr([(0, G, None), (2, wind, EO), (3, cast, SNAP), (6, cast, None), (8, yank, SNAP),
                                                   (12, yank, None), (18, G, EIO)])))
    # skill2: vault over the foe (t2) with a forward flip, downward double stab (t7)
    tuck = P(dict(torso=(30, 0, 0), head=(-10, 0, 0), hair_long=(40, 0, 0)),
             R((-60, 0, 30), (-60, 0, 0), elev=12), L((-60, 0, -30), (-60, 0, 0), elev=12), st_crouch(1.2, 6))
    stab = P(dict(torso=(40, 0, 0), head=(-30, 0, 0), hair_long=(-10, 0, 0)),
             R((-52, 0, 20), (-10, 0, 0), elev=-80), L((-52, 0, -20), (-10, 0, 0), elev=-80), st_crouch(1.0, 12))
    k = [(0, G, None), (2, tuck, EO), (4.5, tuck, "linear"), (7, stab, "linear"), (10, stab, None), (15.9, G, EIO), (16, G, None)]
    k = spin_keys(k, "root", 0, [(0, 0), (2, 0), (4.5, 180), (7, 360), (10, 360), (15.9, 360)])
    anims.append(A("skill2", 16, bones, cloth, wr(finish(k, "root"))))
    # skill3: the veil comes off - petrifying gaze (t2-28)
    hands = P(G, dict(torso=(10, 0, 0), head=(4, 0, 0)), R((-135, -30, -20), (-75, 0, 0), elev=0),
              L((-135, 30, 20), (-75, 0, 0), elev=0))
    glare = P(dict(torso=(-10, 0, 0), head=(-6, 0, 0), hair_long=(45, 0, 0)),
              R((-20, 0, 72), (-20, 0, 0), elev=-40), L((-20, 0, -72), (-20, 0, 0), elev=-40), st_wide(1.4, 12))
    k = [(0, G, None), (2, hands, EO), (4, glare, SNAP)]
    for i, t in enumerate(range(8, 24, 4)):
        k.append((t, tremble(glare, i, 0.8), EIO))
    k += [(26, hands, EIO), (30, G, EIO)]
    anims.append(A("skill3", 30, bones, cloth, wr(k, 0.25)))
    # skill4: blood temple - daggers driven into the ground (t4)
    drive = P(dict(torso=(52, 0, 0), head=(-40, 0, 0), hair_long=(-20, 0, 0)),
              R((-50, 0, 16), (-10, 0, 0), elev=-85), L((-50, 0, -16), (-10, 0, 0), elev=-85), st_crouch(1.3, 10))
    k = [(0, G, None), (3, tuck, EO), (4, drive, SNAP)]
    for i, t in enumerate(range(8, 32, 6)):
        k.append((t, tremble(drive, i, 0.5), EIO))
    k += [(40, G, EIO)]
    anims.append(A("skill4", 40, bones, cloth, wr(k, 0.2)))
    # np: calls the winged horse (t0-10), mounts (t12), rides the climb, hovers, dives (t97), impact (t112)
    call = P(dict(torso=(-6, 0, 0), head=(-26, 0, 0), hair_long=(10, 0, 0)), R((-172, 0, -6), (0, 0, 0), elev=0),
             L((-20, 0, -30), (-30, 0, 0), elev=-30), st_wide(0.6, 6))
    seat = legs((-72, 0, 26), 64, (-72, 0, -26), 64, hip=(0, -9.5, 0.5))
    ride = P(dict(torso=(20, 0, 0), head=(-18, 0, 0), hair_long=(30, 0, 0)),
             R((-58, -16, -4), (-34, 0, 0), elev=-20), L((-58, 16, 4), (-34, 0, 0), elev=-20), seat)
    command = P(ride, dict(torso=(4, 0, 0), head=(-10, 0, 0)), R((-118, 0, 12), (-4, 0, 0), elev=0))
    dive = P(ride, dict(torso=(40, 0, 0), head=(-36, 0, 0), hair_long=(70, 0, 0)),
             R((-70, -10, -4), (-20, 0, 0), elev=10), L((-70, 10, 4), (-20, 0, 0), elev=10))
    hop = P(ride, legs((-20, 0, 6), 30, (-20, 0, -6), 30, hip=(0, 2, 0)))
    land = P(dict(torso=(30, 0, 0), head=(-20, 0, 0)), R((-30, 0, 30), (-40, 0, 0), elev=-30),
             L((-30, 0, -30), (-40, 0, 0), elev=-30), st_crouch(1.1, 12))
    k = [(0, G, None), (6, call, CUB), (10, call, None), (12, ride, EO)]
    for i, t in enumerate(range(20, 76, 8)):
        k.append((t, add(ride, torso=(3 * sn(i / 4), 0, 4 * sn(i / 3)), hips=rp(p=(0, 0.8 * sn(i / 2), 0))), EIO))
    k += [(80, command, EIO), (94, command, None), (97, dive, SNAP)]
    for i, t in enumerate(range(100, 112, 3)):
        k.append((t, tremble(dive, i, 1.0), "linear"))
    k += [(112, add(dive, torso=(10, 0, 0)), EO), (117, ride, EIO), (121, hop, EO), (125, land, EO), (132, G, EIO)]
    anims.append(A("np", 132, bones, cloth, wr(k, 0.15)))
    # summon: a coiled predator rising from all fours
    prowl = P(dict(torso=(72, 0, 0), head=(-60, 0, 0), hair_long=(-30, 0, 0)),
              R((-70, 0, 14), (-10, 0, 0), elev=-20), L((-70, 0, -14), (-10, 0, 0), elev=-20), st_crouch(1.4, 12))
    k = [(0, prowl, None), (12, prowl, None), (26, P(G, torso=(36, 0, 0), head=(-30, 0, 0)), CUB), (34, G, EIO),
         (42, add(G, head=(0, 0, 10)), EIO), (50, G, EIO)]
    anims.append(A("summon", 50, bones, cloth, wr(k, 0.08)))
    return write("medusa", anims)


# ============================================================================ MEDEA
def medea():
    bones, cloth = ctx("medea", {"cape": 3, "veil": 4, "braid": 3, "sleeve_parent": "forearm"})
    staff = R((-18, 0, 10), (-48, 0, 0), elev=0)
    G = P(dict(torso=(-2, -8, 0), head=(-4, 8, 0)), staff, L((-28, 32, -4), (-70, 0, 0)),
          legs((-4, 0, 2), 6, (6, 0, -2), 8))
    anims = [idle_loop(G, bones, cloth, amp=0.8),
             walk_loop(G, bones, cloth, carry=staff, stride=18, lean=0, bob=0.3),
             run_loop(G, bones, cloth, carry=staff, lean=10, stride=40)]

    def hover(ph):
        b = sn(ph)
        p = P(dict(torso=(-3 + 1.5 * b, -6, 0), head=(-4 - b, 6, 0), root=rp(p=(0, 1.2 * b, 0))),
              R((-16 + 2 * b, 0, 12), (-46, 0, 0), elev=0), L((-22, 10, -34 - 6 * b), (-40, 0, 0)),
              legs((12 + 3 * b, 0, 3), 26, (18 + 3 * sn(ph + 0.1), 0, -3), 32))
        p = cloth(p)
        flow = dict(skirt_f=(-4, 0, 0), skirt_b=(14 + 4 * sn(ph - 0.2), 0, 0), cape=(14 + 5 * sn(ph - 0.2), 0, 2 * sn(ph * 2)),
                    veil=(10 + 4 * sn(ph - 0.25), 0, 0), braid=(10 + 4 * sn(ph - 0.3), 0, 0))
        return add(p, **{k: v for k, v in flow.items() if k in bones})
    anims.append(Anim("fly", 40, loop=True, bones=bones).sample(hover, 12))
    # attack1: left palm extended, bolts at t6/8/10
    cast = P(G, dict(torso=(4, -16, 0), head=(-6, 14, 0)), L((-90, 10, 0), (-6, 0, 0)), R((-40, 0, 22), (-30, 0, 0), elev=0))
    k = [(0, G, None), (2, cast, BACK)]
    for t in (6, 8, 10):
        k += [(t, add(cast, arm_l=(-8, 0, 0), torso=(-3, 0, 0)), SNAP), (t + 1, cast, EO)]
    k += [(16, G, EIO)]
    anims.append(A("attack1", 16, bones, cloth, k))
    # skill1: staff held high, palm sweeping the field (bolts every 3 ticks from t12)
    high = P(dict(torso=(-6, 0, 0), head=(-12, 0, 0)), R((-166, 0, -8), (-8, 0, 0), elev=0), L((-86, 0, -10), (-6, 0, 0)),
             st_wide(0.2, 4))
    k = [(0, G, None), (4, high, CUB)]
    for i, t in enumerate(range(12, 37, 3)):
        k.append((t, add(high, arm_l=(-6 * (i % 2), 22 * sn(i / 6), 0), torso=(0, -8 * sn(i / 6), 0)), EIO))
    k += [(42, G, EIO)]
    anims.append(A("skill1", 42, bones, cloth, k))
    # skill2: dragon's teeth scattered (t4), staff strikes the earth (t10)
    scatter0 = P(G, L((-130, 20, -20), (-20, 0, 0)), dict(torso=(-6, 0, 0)))
    scatter1 = P(G, L((-30, 0, -40), (-10, 0, 0)), dict(torso=(12, 0, 0)))
    strike = P(dict(torso=(26, 0, 0), head=(-20, 0, 0)), R((-62, 0, 4), (-22, 0, 0), elev=0), L((-30, 0, -40), (-10, 0, 0)),
               st_crouch(0.6, 6))
    lift = P(strike, dict(torso=(-4, 0, 0)), R((-120, 0, 4), (-22, 0, 0), elev=0))
    anims.append(A("skill2", 30, bones, cloth, [(0, G, None), (3, scatter0, EO), (5, scatter1, SNAP), (8, lift, EO),
                                                (10, strike, ACC), (14, strike, None), (30, G, EIO)]))
    # skill3: cloak wrap, vanish (t1), unfold with a twirl
    wrap = P(dict(torso=(10, 0, 0), head=(10, 0, 0), cape=(-10, 0, 0)), R((-60, -30, 0), (-50, 0, 0), elev=0),
             L((-70, 40, 0), (-60, 0, 0)), legs((-6, 0, 0), 20, (-6, 0, 0), 20, hip=(0, -1, 0)))
    k = [(0, G, None), (1, wrap, SNAP), (3, wrap, None), (6, P(G, cape=(30, 0, 0)), EO), (9.9, G, EIO), (10, G, None)]
    k = spin_keys(k, "root", 1, [(0, 0), (1, 120), (3, 180), (6, 330), (9.9, 360)])
    anims.append(A("skill3", 10, bones, cloth, finish(k, "root")))
    # np: Witch's Firmament - rises, arms spread to the sky (t14), conducts the barrage (t30-92), finale (t98)
    rise = P(dict(torso=(-12, 0, 0), head=(-26, 0, 0), cape=(20, 0, 0), veil=(20, 0, 0)),
             R((-20, 0, 120), (-10, 0, 0), elev=0), L((-20, 0, -120), (-10, 0, 0)), legs((14, 0, 2), 22, (20, 0, -2), 26))
    conduct = P(dict(torso=(2, 0, 0), head=(-12, 0, 0), cape=(16, 0, 0)), R((-112, 0, 30), (-8, 0, 0), elev=0),
                L((-108, 0, -30), (-8, 0, 0)), legs((14, 0, 2), 22, (20, 0, -2), 26))
    finale_up = P(conduct, R((-170, 0, -10), (0, 0, 0), elev=0), L((-170, 0, 10), (0, 0, 0)), dict(head=(-24, 0, 0), torso=(-8, 0, 0)))
    finale = P(dict(torso=(18, 0, 0), head=(-20, 0, 0), cape=(40, 0, 0), veil=(36, 0, 0), skirt_b=(30, 0, 0)),
               R((-58, 0, 10), (-6, 0, 0), elev=0), L((-58, 0, -10), (-6, 0, 0)), legs((20, 0, 2), 30, (26, 0, -2), 34))
    k = [(0, G, None), (14, rise, CUB), (22, rise, None), (30, conduct, EIO)]
    for i, t in enumerate(range(36, 92, 7)):
        k.append((t, add(conduct, arm_l=(12 * sn(i / 4), 26 * sn(i / 4 + 0.1), 0), arm_r=(-10 * sn(i / 4 + 0.5), 0, 0),
                         torso=(2 * sn(i / 3), 8 * sn(i / 4), 0)), EIO))
    k += [(94, finale_up, EIO), (98, finale, SNAP), (104, finale, None), (120, G, EIO)]
    anims.append(A("np", 120, bones, cloth, k))
    # np2: the contract-breaking dagger - drawn (t0), blink (t14), stab (t18)
    drawn = P(G, dict(torso=(4, 10, 0), head=(-6, -8, 0)), L((10, 0, -12), (-96, 0, 0), elev=8))
    back = P(drawn, L((34, 0, -20), (-100, 0, 0), elev=0), dict(torso=(0, -10, 0)))
    stab = P(dict(torso=(18, 16, 0), head=(-14, -14, 0), cape=(28, 0, 0), veil=(24, 0, 0)), R((-20, 0, 26), (-40, 0, 0), elev=0),
             L((-88, -10, 0), (-4, 0, 0), elev=-5), st_lunge(0.9, "l", 2.0))
    k = [(0, G, None), (3, drawn, EO)]
    for i, t in enumerate(range(6, 14, 3)):
        k.append((t, tremble(drawn, i, 0.6), EIO))
    k += [(16, back, EO), (18, stab, SNAP), (24, stab, None), (32, G, EIO)]
    anims.append(A("np2", 32, bones, cloth, k))
    # summon: the cloak parts, staff raised, a courtly bow
    hidden = P(wrap, dict(head=(22, 0, 0)))
    spread = P(dict(torso=(-8, 0, 0), head=(-12, 0, 0), cape=(24, 0, 0)), R((-30, 0, 70), (-10, 0, 0), elev=0),
               L((-30, 0, -70), (-10, 0, 0)), st_neutral())
    raised = P(spread, R((-124, 0, 10), (-6, 0, 0), elev=0), L((-30, 40, 0), (-90, 0, 0)))
    bow = P(dict(torso=(26, 0, 0), head=(16, 0, 0)), R((-30, 0, 16), (-40, 0, 0), elev=0), L((-30, 40, 0), (-90, 0, 0)),
            legs((-10, 0, 2), 24, (20, 0, -2), 30, hip=(0, -1.2, 0)))
    anims.append(A("summon", 50, bones, cloth, [(0, hidden, None), (10, hidden, None), (16, spread, BACK), (26, raised, CUB),
                                                (34, bow, EIO), (42, bow, None), (50, G, EIO)]))
    return write("medea", anims)


# ============================================================================ KOJIRO
def kojiro():
    bones, cloth = ctx("kojiro", {"ponytail": 4})
    G = P(dict(torso=(2, 12, 0), head=(-3, -12, 0)),
          R((-30, -14, 0), (-28, 0, 0), elev=-14), L((-42, 42, 0), (-32, 0, 0)),
          st_guard(0.6, "r"))
    anims = [idle_loop(G, bones, cloth, amp=0.7),
             walk_loop(G, bones, cloth, carry=R((-10, 0, 6), (-20, 0, 0), elev=-18), lean=2),
             run_loop(G, bones, cloth, carry=R((40, 0, 15), (-10, 0, 0), elev=-160), lean=22)]
    # attack1: right -> left horizontal (t4)
    w1 = P(dict(torso=(0, 36, 0), head=(0, -32, 0)), R((-76, 80, 16), (-20, 0, 0), elev=8), L((-40, 30, 0), (-50, 0, 0)),
           st_guard(0.9, "r"))
    h1 = P(dict(torso=(8, 0, 0)), R((-86, 0, 8), (-8, 0, 0), elev=0), L((-50, 0, -20), (-30, 0, 0)), st_lunge(0.7, "r", 1.5))
    f1 = P(dict(torso=(10, -42, 0), head=(0, 36, 0), ponytail=(20, 0, -20)), R((-70, -86, 0), (-10, 0, 0), elev=-6),
           L((-20, 0, -40), (-30, 0, 0)), st_lunge(0.8, "r", 1.8))
    anims.append(A("attack1", 10, bones, cloth, [(0, G, None), (2, w1, EO), (4, h1, ACC), (6, f1, EO), (7, f1, None), (10, G, EIO)]))
    # attack2: rising, lower-left -> upper-right (t4)
    w2 = P(dict(torso=(14, -36, 0), head=(-6, 30, 0)), R((-32, -66, -10), (-20, 0, 0), elev=-40), L((-30, 20, 0), (-50, 0, 0)),
           st_guard(1.2, "r"))
    h2 = P(dict(torso=(6, 0, 0)), R((-96, 0, 8), (-8, 0, 0), elev=20), L((-30, 0, -30), (-30, 0, 0)), st_lunge(0.6, "r", 1.4))
    f2 = P(dict(torso=(-6, 36, 0), head=(4, -30, 0), ponytail=(10, 0, 20)), R((-156, 56, 26), (-8, 0, 0), elev=76),
           L((0, 0, -40), (-30, 0, 0)), st_lunge(0.6, "r", 1.6))
    anims.append(A("attack2", 10, bones, cloth, [(0, G, None), (2, w2, EO), (4, h2, ACC), (6, f2, EO), (7, f2, None), (10, G, EIO)]))
    # attack3: two whirling cuts - t3 (from behind through the right), t9 (from behind through the left)
    out = P(dict(torso=(8, 0, 0), head=(-4, 0, 0), ponytail=(35, 0, 0)),
            R((-90, 90, 0), (0, 0, 0), w=(90, 0, 0)), L((-30, 0, -50), (-40, 0, 0)), st_wide(1.4, 12))
    k = [(0, G, None), (1, out, EO), (3, out, "linear"), (5, out, "linear"), (7, out, EO), (9, out, "linear"), (11, out, "linear"),
         (16, G, EIO)]
    k = spin_keys(k, "root", 1, [(0, 0), (1, 90), (3, -60), (5, -270), (7, -270), (9, -120), (11, 90), (16, 0)])
    anims.append(A("attack3", 16, bones, cloth, [tuple(x) for x in k]))
    # skill1: glide (t1-6) and a passing cut (t7)
    glide = P(dict(torso=(30, 14, 0), head=(-26, -12, 0), ponytail=(50, 0, 0)), R((36, 10, 16), (-10, 0, 0), elev=-160),
              L((-30, 30, 0), (-40, 0, 0)), st_lunge(0.9, "r", 0.5))
    anims.append(A("skill1", 12, bones, cloth, [(0, G, None), (1, glide, EO), (5, add(glide, torso=(2, 0, 0)), EIO), (6, w1, EO),
                                                (7, h1, ACC), (9, f1, EO), (12, G, EIO)]))
    # dodge: a light hop out of reach
    hop = P(dict(torso=(-14, 0, 0), head=(6, 0, 0), ponytail=(-10, 0, 0)), R((-60, 0, 10), (-40, 0, 0), elev=50),
            L((-40, 30, 0), (-40, 0, 0)), legs((-30, 0, 4), 50, (-20, 0, -4), 60, hip=(0, 1.2, 0)))
    anims.append(A("dodge", 8, bones, cloth, [(0, G, None), (2, hop, SNAP), (5, P(hop, st_crouch(0.6, 6)), EO), (8, G, EIO)]))
    # np: Swallow Reversal - stance (t4-24, stillness), three cuts at once (t26-28), zanshin, chiburi
    stance = P(dict(torso=(4, 26, 0), head=(-6, -26, 0)), R((-150, 10, 20), (-30, 0, 0), elev=14),
               L((-150, -10, -20), (-30, 0, 0)), st_lunge(0.6, "r", 0))
    c1 = P(dict(torso=(26, 0, 0), head=(-20, 0, 0)), R((-70, 0, 5), (-5, 0, 0), elev=0), L((-66, 0, -5), (-5, 0, 0)),
           st_lunge(1.0, "r", 1.8))
    c2 = P(dict(torso=(-4, 30, 0), head=(-4, -26, 0)), R((-150, 50, 30), (-5, 0, 0), elev=60), L((-40, 0, -40), (-20, 0, 0)),
           st_lunge(1.0, "r", 1.8))
    c3 = P(dict(torso=(10, -40, 0), head=(-6, 36, 0), ponytail=(30, 0, -30)), R((-80, -86, 0), (-8, 0, 0), elev=0),
           L((-20, 0, -50), (-20, 0, 0)), st_lunge(1.1, "r", 2.0))
    zan = P(dict(torso=(16, -30, 0), head=(-14, 28, 0)), R((-40, -60, 0), (-10, 0, 0), elev=-30), L((-10, 0, -40), (-20, 0, 0)),
            st_lunge(1.1, "r", 2.0))
    flick = P(zan, R((-30, 40, 34), (-10, 0, 0), elev=-18), dict(torso=(6, 10, 0)))
    k = [(0, G, None), (6, stance, CUB), (14, add(stance, torso=(0.6, 0, 0)), EIO), (22, stance, EIO),
         (25, add(stance, arm_r=(-8, 0, 0), arm_l=(-8, 0, 0)), EIO), (26, c1, SNAP), (27, c2, "linear"), (28, c3, SNAP),
         (32, zan, EO), (44, zan, None), (46, flick, SNAP), (50, flick, None), (60, G, EIO)]
    anims.append(A("np", 60, bones, cloth, k))
    # summon: still as water, blade upright - then a slow turn and a level point at the summoner
    still = P(dict(torso=(0, 0, 0), head=(10, 0, 0)), R((-40, -20, -8), (-46, 0, 0), elev=90),
              L((-40, 30, 8), (-48, 0, 0)), st_neutral())
    turn = P(dict(torso=(6, 30, 0), head=(-6, -20, 0), ponytail=(20, 0, 10)), R((-60, 60, 30), (-10, 0, 0), elev=-10),
             L((-10, 0, -20), (-20, 0, 0)), st_guard(0.4, "r"))
    point = P(dict(torso=(0, 10, 0), head=(-4, -10, 0)), R((-86, -6, 0), (-4, 0, 0), elev=0), L((-10, 0, -14), (-20, 0, 0)),
              st_guard(0.4, "r"))
    anims.append(A("summon", 50, bones, cloth, [(0, still, None), (16, still, None), (26, turn, EIO), (34, point, CUB),
                                                (42, point, None), (50, G, EIO)]))
    return write("kojiro", anims)


# ============================================================================ HERACLES
def heracles():
    bones, cloth = ctx("heracles", {"cape": 2})
    G = P(dict(torso=(22, 0, 0), head=(-18, 0, 0)),
          R((-10, 0, 15), (-25, 0, 0), elev=-4), L((-5, 0, -22), (-35, 0, 0)),
          legs((-12, 0, 10), 22, (8, 0, -10), 18, hip=(0, -1.5, 0)))
    anims = [idle_loop(G, bones, cloth, amp=2.2, ticks=50),
             walk_loop(G, bones, cloth, carry=R((-5, 0, 12), (-20, 0, 0), elev=-14), lean=16, stride=22, bob=1.0, ticks=24),
             run_loop(G, bones, cloth, carry=R((40, 0, 15), (-10, 0, 0), elev=-140), lean=26, ticks=14)]

    def overhead(k=1.0):
        return P(dict(torso=(-15 * k, 0, 0), head=(-10, 0, 0)), R((-170, 0, 10), (-10, 0, 0), elev=150),
                 L((-165, 0, -10), (-10, 0, 0)), st_wide(1.0, 10))

    def smash(depth=1.0):
        return P(dict(torso=(38 * depth, 0, 0), head=(-30, 0, 0), cape=(20, 0, 0)), R((-62, 0, 6), (-8, 0, 0), elev=6),
                 L((-60, 0, -6), (-8, 0, 0)), st_lunge(depth, "r", 1.0))

    hw = P(dict(torso=(5, 60, 0), head=(0, -50, 0)), R((-80, 100, 20), (-10, 0, 0), elev=0), L((-40, 60, 0), (-40, 0, 0)),
           st_wide(1.4, 12))
    hh = P(dict(torso=(10, -10, 0), head=(-8, 10, 0)), R((-85, -15, 10), (-8, 0, 0), elev=0), L((-20, 0, -30), (-30, 0, 0)),
           st_lunge(0.8, "r", 1.4))
    hf = P(dict(torso=(12, -55, 0), head=(-8, 46, 0)), R((-75, -90, 0), (-8, 0, 0), elev=-5), L((-10, 0, -40), (-30, 0, 0)),
           st_lunge(0.9, "r", 1.6))
    bw = P(dict(torso=(10, -55, 0), head=(-6, 46, 0)), R((-70, -95, -10), (-20, 0, 0), elev=-6), L((-30, 0, -30), (-40, 0, 0)),
           st_wide(1.4, 12))
    bh = P(dict(torso=(8, 10, 0)), R((-88, 10, 10), (-8, 0, 0), elev=4), L((-10, 0, -40), (-30, 0, 0)), st_lunge(0.8, "l", 1.4))
    bf = P(dict(torso=(6, 55, 0), head=(-4, -46, 0)), R((-80, 95, 25), (-8, 0, 0), elev=10), L((0, 0, -40), (-30, 0, 0)),
           st_lunge(0.9, "l", 1.6))
    # attack1: two-handed overhead smash (t10)
    anims.append(A("attack1", 20, bones, cloth, [(0, G, None), (5, overhead(), EO), (8, overhead(1.3), EIO), (10, smash(), ACC),
                                                 (13, smash(1.1), EO), (20, G, EIO)]))
    # attack2: horizontal sweep right -> left (t8)
    anims.append(A("attack2", 18, bones, cloth, [(0, G, None), (3, hw, EO), (6, add(hw, torso=(0, 8, 0)), EIO), (8, hh, ACC),
                                                 (10, hf, EO), (12, hf, None), (18, G, EIO)]))
    # skill1: leap (t6) and a crashing landing
    crouch = P(dict(torso=(40, 0, 0), head=(-30, 0, 0)), R((50, 0, 20), (-20, 0, 0), elev=-195), L((50, 0, -20), (-20, 0, 0)),
               st_crouch(1.2, 10))
    launch = P(overhead(1.2), legs((30, 0, 4), 10, (20, 0, -4), 20))
    air = P(overhead(1.0), legs((-60, 0, 8), 90, (-50, 0, -8), 90, hip=(0, 2, 0)))
    crash = P(smash(1.2), st_crouch(1.1, 12))
    anims.append(A("skill1", 30, bones, cloth, [(0, G, None), (5, crouch, EO), (7, launch, SNAP), (12, air, EO),
                                                (18, tremble(air, 1, 1.5), EIO), (22, crash, ACC), (26, crash, None), (30, G, EIO)]))
    # skill2: war-cry (t8), held with shaking fury
    inhale = P(dict(torso=(-18, 0, 0), head=(-30, 0, 0)), R((10, 0, 35), (-30, 0, 0), elev=-60), L((10, 0, -35), (-30, 0, 0)),
               st_wide(0.8, 10))
    roar = P(dict(torso=(28, 0, 0), head=(-36, 0, 0), cape=(24, 0, 0)), R((-30, 0, 70), (-100, 0, 0), elev=-30),
             L((-30, 0, -70), (-100, 0, 0)), st_wide(1.6, 14))
    k = [(0, G, None), (6, inhale, EIO), (8, roar, SNAP)]
    for i, t in enumerate(range(10, 35, 2)):
        k.append((t, tremble(roar, i, 2.4), "linear"))
    k += [(40, G, EIO)]
    anims.append(A("skill2", 40, bones, cloth, k))
    # revive: God Hand - collapsed, a twitch, the fist hits the earth, he rises roaring
    down = P(dict(torso=(56, 0, 0), head=(40, 0, 0), cape=(-10, 0, 0)), R((25, 0, 10), (0, 0, 0), elev=20),
             L((25, 0, -10), (0, 0, 0)), st_kneel())
    fist = P(down, dict(torso=(45, 0, 0), head=(10, 0, 0)), L((-60, 0, -10), (-20, 0, 0)))
    risen = P(dict(torso=(20, 0, 0), head=(-14, 0, 0)), R((-10, 0, 20), (-25, 0, 0), elev=-6), L((-10, 0, -20), (-35, 0, 0)),
              st_wide(1.0, 10))
    arch = P(dict(torso=(-22, 0, 0), head=(-40, 0, 0)), R((-20, 0, 75), (-100, 0, 0), elev=-30), L((-20, 0, -75), (-100, 0, 0)),
             st_wide(1.4, 14))
    k = [(0, down, None), (16, down, None), (19, add(down, torso=(-6, 0, 0), arm_l=(-15, 0, 0)), SNAP), (22, down, EO),
         (28, fist, EO), (36, risen, CUB), (44, arch, EIO)]
    for i, t in enumerate(range(46, 55, 2)):
        k.append((t, tremble(arch, i, 2.6), "linear"))
    k += [(60, G, EIO)]
    anims.append(A("revive", 60, bones, cloth, k))
    # np: nine blows (t10 + 6i) from every side, then the final crushing smash (t72)
    k = [(0, G, None), (5, roar, EO)]
    pats = [(overhead(1.1), smash(1.0), smash(1.1)), (hw, hh, hf), (bw, bh, bf)]
    for i in range(9):
        T = 10 + 6 * i
        w, h, f = pats[i % 3]
        k += [(T - 3, w, EO), (T, h, ACC), (T + 2, f, EO)]
    big = P(dict(torso=(-26, 0, 0), head=(-20, 0, 0), cape=(10, 0, 0)), R((-178, 0, 8), (-10, 0, 0), elev=165),
            L((-176, 0, -8), (-10, 0, 0)), st_wide(1.4, 12))
    final = P(smash(1.3), st_crouch(1.0, 12))
    k += [(66, big, CUB), (70, tremble(big, 2, 1.8), EIO), (72, final, ACC), (78, final, None), (84, G, EIO)]
    anims.append(A("np", 84, bones, cloth, k))
    # summon: rises from a crouch, beats the air with a roar
    anims.append(A("summon", 50, bones, cloth, [(0, down, None), (12, down, None), (22, fist, EO), (32, risen, CUB), (38, arch, EIO),
                                                (40, tremble(arch, 1, 2.0), "linear"), (42, tremble(arch, 2, 2.0), "linear"),
                                                (44, tremble(arch, 3, 2.0), "linear"), (50, G, EIO)]))
    return write("heracles", anims)


# ============================================================================ PEGASUS
def pegasus():
    bones = geo_bones("pegasus")

    def fly(ph):
        s = sn(ph)
        lag = sn(ph - 0.15)
        p = dict(body=rp((0, 0, 0), (0, -1.6 * s, 0)), neck=(4 + 3 * s, 0, 0), head=(-6 - 3 * s, 0, 0),
                 wing_r=(0, 10 * cs(ph), 6 + 46 * s), wing_l=(0, -10 * cs(ph), -6 - 46 * s),
                 wing_tip_r=(0, 0, 22 * lag), wing_tip_l=(0, 0, -22 * lag),
                 tail=(18 + 6 * sn(ph - 0.3), 0, 4 * sn(ph * 0.5)))
        for side in ("r", "l"):
            p[f"leg_front_{side}"] = (-44 + 4 * s, 0, 0)
            p[f"shin_front_{side}"] = (84, 0, 0)
            p[f"leg_back_{side}"] = (34 + 3 * s, 0, 0)
            p[f"shin_back_{side}"] = (14, 0, 0)
        return p

    def dive(ph):
        s = sn(ph)
        p = dict(body=rp((0, 0, 0), (0, 0, 0)), neck=(20, 0, 0), head=(-16, 0, 0),
                 wing_r=(0, 58, 6 + 2 * s), wing_l=(0, -58, -6 - 2 * s), wing_tip_r=(0, 24, 2 * s), wing_tip_l=(0, -24, -2 * s),
                 tail=(32 + 3 * s, 0, 0))
        for side in ("r", "l"):
            p[f"leg_front_{side}"] = (-70, 0, 0)
            p[f"shin_front_{side}"] = (12, 0, 0)
            p[f"leg_back_{side}"] = (56, 0, 0)
            p[f"shin_back_{side}"] = (10, 0, 0)
        return p

    anims = [Anim("fly", 20, loop=True, bones=bones).sample(fly, 16), Anim("dive", 10, loop=True, bones=bones).sample(dive, 8)]
    rear = dict(body=rp((-32, 0, 0), (0, 2, 0)), neck=(-18, 0, 0), head=(10, 0, 0), tail=(30, 0, 0),
                wing_r=(0, 0, 62), wing_l=(0, 0, -62), wing_tip_r=(0, 0, 20), wing_tip_l=(0, 0, -20),
                leg_front_r=(-82, 0, 0), shin_front_r=(60, 0, 0), leg_front_l=(-58, 0, 0), shin_front_l=(84, 0, 0),
                leg_back_r=(20, 0, 0), shin_back_r=(-6, 0, 0), leg_back_l=(24, 0, 0), shin_back_l=(-6, 0, 0))
    kick = dict(rear, leg_front_r=(-58, 0, 0), shin_front_r=(84, 0, 0), leg_front_l=(-82, 0, 0), shin_front_l=(60, 0, 0))
    down = dict(fly(0.75), body=rp((-8, 0, 0), (0, 3, 0)))
    up = dict(fly(0.25), body=rp((0, 0, 0), (0, 1, 0)))
    anims.append(Anim("summon", 30, bones=bones).seq([(0, rear, None), (4, kick, EIO), (8, rear, EIO), (12, down, SNAP),
                                                      (18, up, EIO), (24, down, SNAP), (30, fly(0.0), EIO)]))
    return write("pegasus", anims)


# ============================================================================ SPARTOI
def spartoi():
    bones = geo_bones("spartoi")
    cloth = make_cloth(bones)
    G = P(dict(torso=(10, 0, 0), head=(-6, 0, 8)), R((-30, 0, 8), (-30, 0, 0), elev=20), L((-50, 30, -6), (-40, 0, 0)),
          st_guard(0.8, "l"))

    def jitter(p, ph):
        return add(p, head=(4 * sn(ph * 3), 6 * sn(ph * 2 + 0.3), 3 * sn(ph * 5)))
    anims = [idle_loop(G, bones, cloth, amp=1.4, ticks=40, extra=jitter),
             walk_loop(G, bones, cloth, carry=P(R((-20, 0, 8), (-30, 0, 0), elev=10), L((-40, 30, -6), (-40, 0, 0))),
                       stride=22, knee=24, lean=8, ticks=18, extra=jitter)]
    claw = P(dict(torso=(-10, 0, 0), head=(-20, 0, 10), root=rp(p=(0, -30, 0))), R((-170, 0, -10), (-20, 0, 0), elev=100),
             L((-160, 0, 10), (-30, 0, 0)), st_neutral())
    half = P(dict(torso=(30, 0, 0), head=(-10, 0, -8), root=rp(p=(0, -12, 0))), R((-80, 0, 10), (-30, 0, 0), elev=0),
             L((-60, 0, -10), (-30, 0, 0)), st_crouch(1.0, 8))
    anims.append(Anim("rise", 20, bones=bones, cloth=cloth).seq([(0, claw, None), (6, add(claw, root=rp(p=(0, 10, 0))), EO),
                                                                 (12, half, EIO), (15, add(half, torso=(-10, 0, 10)), SNAP),
                                                                 (20, P(G, root=rp(p=(0, 0, 0))), EIO)]))
    chop_w = P(G, dict(torso=(-6, 10, 0)), R((-165, 0, 10), (-10, 0, 0), elev=120))
    chop = P(G, dict(torso=(24, -6, 0)), R((-62, 0, 4), (-10, 0, 0), elev=-30), st_lunge(0.6, "r", 1.0))
    anims.append(Anim("attack", 10, bones=bones, cloth=cloth).seq([(0, G, None), (3, chop_w, EO), (5, chop, ACC), (7, chop, None),
                                                                   (10, G, EIO)]))
    return write("spartoi", anims)


ALL = {"cu_chulainn": cu, "gilgamesh": gilgamesh, "medusa": medusa, "medea": medea,
       "kojiro": kojiro, "heracles": heracles, "pegasus": pegasus, "spartoi": spartoi}
