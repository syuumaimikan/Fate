"""How each Servant stands when nothing is happening: the pose every other motion starts from and returns to."""
from motion import mirrored, pose

V = (0, 0, -1)
STANCES = {}


def stance(name):
    def add(f):
        STANCES[name] = f()
        return f
    return add


@stance('knight')
def _():
    """Both hands on the hilt, the point at the foe's throat, left foot leading."""
    return pose(hp=(0, -1.9, 0.6), hr=(0, -26, 0), to=(7, -2, 0), fl=(2.6, 0, -4.2), fr=(-3.2, 0, 4.4), kr=(26,), kl=(-4,),
                hand_r=(-2.4, 15.6, -5.2), blade=(0.16, 0.52, -0.84), grip=1, al=(-50, 30, 0), el=(50,), look=(0, 0, 0))


@stance('tail')
def _():
    """The blade let down low beside the back leg, chin up: come and try."""
    return pose(hp=(0, -1.7, 0.4), hr=(0, -34, 0), to=(9, -6, 0), fl=(3.0, 0, -4.4), fr=(-3.4, 0, 4.2), kr=(28,), kl=(-6,),
                ar=(16, 0, -24), er=(26,), blade=(-0.55, -0.42, -0.36), al=(-24, 0, 16), el=(48,), look=(2, 0, 0))


@stance('fencer')
def _():
    """One hand on the blade, side-on, the free arm held back for balance."""
    return pose(hp=(0, -1.8, 0.3), hr=(0, 34, 0), to=(4, 8, 0), fr=(-1.2, 0, -5.0), fl=(2.6, 0, 4.0), kr=(2,), kl=(-40,),
                ar=(-52, 6, -4), er=(38,), blade=(0.12, 0.34, -0.93), al=(18, 0, 34), el=(62,))


@stance('nodachi')
def _():
    """Barely a stance at all: weight on one leg, the long blade hanging out to the side."""
    return pose(hp=(0.7, -0.5, 0), hr=(0, -14, 2), to=(-2, 4, -3), fl=(2.4, 0, -1.6), fr=(-2.8, 0, 1.8), kr=(20,), kl=(-10,),
                ar=(4, 0, -22), er=(16,), blade=(-0.55, -0.34, -0.76), al=(6, 0, 9), el=(22,), look=(-2, 0, 4))


@stance('iai')
def _():
    """Low over the front knee, the sword drawn back along the hip, the free hand out in front."""
    return pose(hp=(0, -3.4, 0.4), hr=(0, -44, 0), to=(20, -8, 0), fl=(2.2, 0, -5.4), fr=(-3.4, 0, 5.2), kr=(34,), kl=(-2,),
                ar=(26, 0, -14), er=(58,), blade=(-0.2, 0.06, -0.98), al=(-44, 6, 8), el=(36,))


@stance('heavy')
def _():
    """A great weight of iron carried on the shoulder."""
    return pose(hp=(0, -1.5, 0.2), hr=(0, -20, 0), to=(6, -4, -3), fl=(3.4, 0, -3.4), fr=(-3.8, 0, 3.6), kr=(26,), kl=(-14,),
                ar=(-46, -8, -26), er=(104,), blade=(-0.1, 0.5, 0.86), al=(-10, 0, 18), el=(42,), look=(4, 0, 0))


@stance('spear')
def _():
    """The shaft levelled along the hip, the leading hand well forward on it."""
    return pose(hp=(0, -2.3, 0.5), hr=(0, -42, 0), to=(9, -10, 0), fl=(2.2, 0, -5.4), fr=(-3.2, 0, 5.0), kr=(40,), kl=(-2,),
                hand_r=(-4.4, 13.8, -1.6), pole_r=(-0.5, -0.1, 1), blade=(0.3, 0.1, -0.95), grip=1, hold=(0, 0, -5.4), al=(-60, 20, 0), el=(30,))


@stance('lancer')
def _():
    """Crouched like a hound about to spring, the spear's head low and forward."""
    return pose(hp=(0, -4.6, 0.8), hr=(0, -40, 0), to=(28, -10, 0), fl=(3.0, 0, -6.6), fr=(-4.0, 0, 6.2), kr=(46,), kl=(-10,),
                ar=(34, -4, -20), er=(64,), blade=(0.26, -0.28, -0.92), al=(-46, 10, 18), el=(44,), look=(2, 0, 0))


@stance('twinspear')
def _():
    """A spear in either hand: the long one level, the short one lifted behind."""
    return pose(hp=(0, -2.6, 0.2), hr=(0, 30, 0), to=(10, 8, 0), fr=(-2.6, 0, -5.4), fl=(3.2, 0, 4.8), kr=(6,), kl=(-38,),
                ar=(-50, 6, -10), er=(30,), blade=(0.14, 0.02, -0.99), al=(22, 0, 34), el=(60,), blade_l=(0.34, 0.42, -0.84))


@stance('banner')
def _():
    """The standard upright beside her, held high on the staff."""
    return pose(hp=(0.4, -0.5, 0), hr=(0, -8, 1), to=(-2, 2, -1), fl=(2.2, 0, -1.6), fr=(-2.6, 0, 1.4), kr=(18,), kl=(-10,),
                ar=(-52, -6, -24), er=(54,), blade=(0.02, 1, -0.04), roll=160, al=(2, 0, 10), el=(24,), look=(-2, 0, 0))


@stance('staff')
def _():
    """The staff upright in one hand, the other at rest: unhurried."""
    return pose(hp=(0.5, -0.5, 0), hr=(0, -10, 1), to=(-1, 4, -1), fl=(2.0, 0, -1.8), fr=(-2.4, 0, 1.4), kr=(16,), kl=(-8,),
                ar=(-40, -4, -16), er=(52,), blade=(0.0, 0.99, -0.12), al=(-16, 10, 10), el=(58,), look=(0, 0, -2))


@stance('twin')
def _():
    """A blade in each hand, one forward and one back, loose at the elbows."""
    return pose(hp=(0, -2.0, 0.2), hr=(0, -24, 0), to=(9, -4, 0), fl=(2.8, 0, -4.4), fr=(-3.2, 0, 4.2), kr=(28,), kl=(-6,),
                ar=(8, 0, -20), er=(46,), blade=(-0.12, 0.16, -0.97), al=(-34, 6, 12), el=(52,), blade_l=(-0.34, 0.5, -0.8))


@stance('prowl')
def _():
    """Bent almost to the ground, the blades held out and back."""
    return pose(hp=(0, -4.8, 0.4), hr=(6, -16, 0), to=(38, -6, 0), fl=(3.6, 0, -5.6), fr=(-4.0, 0, 5.0), kr=(40,), kl=(-20,),
                ar=(10, 0, -40), er=(40,), blade=(-0.3, 0.0, -0.95), al=(-16, 0, 34), el=(50,), blade_l=(0.1, 0.16, -0.98), look=(0, 0, 4))


@stance('knife')
def _():
    """Side-on and quiet, the knife close to the body and the empty hand in front of it."""
    return pose(hp=(0, -2.2, 0.3), hr=(0, -34, 0), to=(13, -6, 0), fl=(2.6, 0, -4.2), fr=(-3.0, 0, 4.4), kr=(34,), kl=(-6,),
                ar=(8, 4, -10), er=(84,), blade=(0.5, 0.2, -0.84), al=(-46, 16, 6), el=(64,))


@stance('still')
def _():
    """Standing in plain sight with nothing showing but the edge of a blade."""
    return pose(hp=(0.5, -0.6, 0), hr=(0, -16, 1), to=(3, 4, -1), fl=(2.0, 0, -2.0), fr=(-2.4, 0, 1.8), kr=(20,), kl=(-6,),
                ar=(2, 0, -10), er=(18,), blade=(0.1, -0.4, -0.9), al=(2, 0, 6), el=(16,), look=(2, 0, -2))


@stance('fists')
def _():
    """Hands up, side-on, light on the feet."""
    return pose(hp=(0, -2.1, 0.2), hr=(0, -34, 0), to=(9, -4, 0), fl=(2.2, 0, -4.2), fr=(-3.0, 0, 4.2), kr=(32,), kl=(-4,),
                hand_r=(-1.8, 17.4, -4.4), pole_r=(-0.8, -1, 0.1), hand_l=(1.6, 18.2, -7.2), pole_l=(0.7, -1, 0))


@stance('master')
def _():
    """An old fighter's stance: one palm offered, one at the waist."""
    return pose(hp=(0, -2.6, 0.4), hr=(0, -36, 0), to=(3, -6, 0), fl=(2.4, 0, -4.8), fr=(-3.2, 0, 4.4), kr=(40,), kl=(-2,),
                ar=(14, 6, -8), er=(96,), hand_l=(1.4, 17.4, -8.4), pole_l=(0.5, -1, 0))


@stance('claws')
def _():
    """Standing easily, hands open at the sides, weight forward on the toes."""
    return pose(hp=(0.4, -1.0, -0.3), hr=(0, -12, 1), to=(6, 4, -1), fl=(2.6, 0, -2.6), fr=(-2.8, 0, 2.6), kr=(22,), kl=(-10,),
                ar=(2, 0, -20), er=(30,), al=(-6, 0, 18), el=(34,), look=(-2, 0, 3))


@stance('brute')
def _():
    """A wall of muscle hunched over its own fists."""
    return pose(hp=(0, -3.0, 0.2), hr=(0, -8, 0), to=(26, -4, 0), fl=(4.4, 0, -3.0), fr=(-4.4, 0, 2.6), kr=(38,), kl=(-30,),
                ar=(-22, 4, -26), er=(42,), al=(-26, -4, 26), el=(46,), look=(2, 0, 0))


@stance('mage')
def _():
    """At ease, one hand half raised with a spell not yet decided on."""
    return pose(hp=(0.6, -0.5, 0), hr=(0, -10, 2), to=(-2, 6, -2), fl=(1.8, 0, -2.0), fr=(-2.2, 0, 1.2), kr=(14,), kl=(-8,),
                ar=(6, 0, -9), er=(16,), al=(-26, 16, 8), el=(78,), look=(0, 0, -3))


@stance('poise')
def _():
    """A hand on the hip, the weight on one leg, not greatly impressed."""
    return pose(hp=(-0.8, -0.5, 0), hr=(0, 8, -3), to=(-3, -2, 4), fl=(2.6, 0, -2.2), fr=(-1.8, 0, 0.8), kr=(10,), kl=(-16,),
                ar=(30, 24, -36), er=(96,), al=(-4, 0, 9), el=(26,), look=(-3, 4, 4))


@stance('open')
def _():
    """Both hands low and a little open, palms to the foe, as if the dark were already doing the work."""
    return pose(hp=(0, -0.5, 0), hr=(0, 0, 0), to=(5, 0, 0), fl=(1.8, 0, -1.0), fr=(-1.8, 0, 0.8), kr=(8,), kl=(-8,),
                ar=(-10, 0, -17), er=(26,), al=(-10, 0, 17), el=(26,), look=(6, 0, 5))


@stance('book')
def _():
    """The book open on the left palm, the right hand resting above its pages."""
    return pose(hp=(0.4, -0.6, 0), hr=(0, 8, 1), to=(7, 2, 0), fl=(2.0, 0, -1.4), fr=(-2.4, 0, 1.2), kr=(14,), kl=(-10,),
                ar=(-18, 18, -6), er=(88,), hand_l=(3.2, 15.4, -5.4), look=(5, 0, 2))


@stance('mirror')
def _():
    """One hand lifted under the floating mirror, the other sleeve across the waist."""
    return pose(hp=(-0.6, -0.5, 0), hr=(0, 10, -2), to=(-1, -4, 2), fl=(2.2, 0, -1.8), fr=(-1.8, 0, 1.0), kr=(10,), kl=(-12,),
                ar=(-20, 26, -4), er=(80,), hand_l=(4.6, 17.6, -6.0), look=(-2, 0, 5))


@stance('king')
def _():
    """Arms folded. There is nothing here worth unfolding them for."""
    return pose(hp=(0.3, -0.4, 0), hr=(0, -6, 1), to=(-5, 2, 0), fl=(2.6, 0, -1.4), fr=(-2.6, 0, 1.0), kr=(16,), kl=(-14,),
                hand_r=(1.2, 18.0, -4.0), pole_r=(-1, -0.5, -0.3), hand_l=(-1.4, 17.0, -4.6), pole_l=(1, -0.5, -0.2), blade=(1, -0.1, -0.1), look=(5, 0, 3))


@stance('cane')
def _():
    """An old man's weight on an old man's stick."""
    return pose(hp=(0, -1.6, 0.6), hr=(8, -4, 0), to=(26, 0, 0), fl=(1.8, 0, -1.6), fr=(-2.2, 0, 1.4), kr=(16,), kl=(-10,),
                ar=(-46, 2, -8), er=(30,), blade=(0.0, -0.98, -0.2), al=(14, -10, 4), el=(34,), look=(6, 0, 0))


@stance('bow')
def _():
    """The bow low in the left hand, the right near the string."""
    return pose(hp=(0, -1.2, 0.2), hr=(0, -38, 0), to=(4, -8, 0), fl=(2.2, 0, -3.4), fr=(-2.8, 0, 3.4), kr=(34,), kl=(-2,),
                al=(-30, 6, 8), el=(30,), blade_l=(0.05, -0.45, -0.9), ar=(-12, 16, -10), er=(66,))


@stance('shield')
def _():
    """Behind the great shield, knees bent, the free hand braced on its rim."""
    return pose(hp=(0, -2.4, 0.6), hr=(0, -22, 0), to=(10, -2, 0), fl=(2.8, 0, -4.6), fr=(-3.4, 0, 4.6), kr=(30,), kl=(-8,),
                al=(-54, 16, 2), el=(56,), wl=(0, 0, 0), blade_l=(0, 0.02, -1), hand_r=(-2.6, 16.4, -5.4))


OF = {
    'knight': 'arthur gawain lancelot_saber siegfried lord_logres taiga',
    'tail': 'mordred artoria_alter lancelot_berserker richard',
    'heavy': 'iskandar fran hippolyta',
    'fencer': 'nero altera lilith zelretch',
    'nodachi': 'kojiro',
    'iai': 'kawakami_gensai',
    'spear': 'achilles karna vlad_apocrypha astolfo enkidu',
    'lancer': 'cu_chulainn',
    'twinspear': 'diarmuid',
    'banner': 'jeanne metatron_jeanne',
    'staff': 'castoria morgan nemo_noah',
    'twin': 'emiya ciel',
    'prowl': 'medusa jack angra_mainyu',
    'knife': 'hassan assassin_alamut emiya_assassin kirei_assassin',
    'still': 'shiki_ryougi shiki_tohno hassan_true medea',
    'fists': 'soujuurou',
    'master': 'araya_souren',
    'claws': 'arcueid watcher',
    'brute': 'heracles',
    'mage': 'alice_kuonji dumas tsubaki',
    'poise': 'touko_aozaki aoko oberon semiramis u_olga_marie',
    'open': 'sakura_alter',
    'book': 'gilles prelati shinji',
    'mirror': 'tamamo',
    'king': 'gilgamesh',
    'cane': 'zouken',
    'bow': 'alcides orion robin_hood',
    'shield': 'mash',
}
STYLE = {sid: s for s, ids in OF.items() for sid in ids.split()}


def stance_of(sid):
    return STANCES[STYLE[sid]]
