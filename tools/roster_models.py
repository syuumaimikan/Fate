"""Original Minecraft rigs informed by the series' character sheets. Run with optional entity IDs."""
import json
import sys
from dataclasses import dataclass, replace
from pathlib import Path
from PIL import Image, ImageDraw

import fsn_models as fate
import player_skins
import sf_models as snowfield
from modeler import Mat, Model, emblem, pixel_art

RES = Path(__file__).resolve().parents[1] / "src/main/resources/assets/grailwar"

@dataclass(frozen=True)
class Wardrobe:
    hair: str
    eyes: str
    top: str
    bottom: str
    trim: str
    silhouette: str
    hair_style: str
    gear: str = ""
    detail: str = ""
    skin: str = "#efd3be"


W = Wardrobe
WARDROBES = {
    # Fate/stay night and Heaven's Feel
    "emiya": W("#e5e6e9", "#8d9da9", "#ad273c", "#252735", "#d1c9bf", "coat", "spikes", "twin", "archer_coat", "#c88f72"),
    "cu_chulainn": W("#365dab", "#b62937", "#2e59a3", "#253a70", "#b6cce5", "suit", "tail", "spear", "lancer_lines"),
    "medusa": W("#9b77c5", "#ca7556", "#24222d", "#211b36", "#8f66a4", "split", "long", "chains", "blindfold"),
    "medea": W("#717cbb", "#5498bf", "#493269", "#2d233e", "#9485b4", "robe", "long", "dagger", "hood"),
    "kojiro": W("#394c75", "#60768b", "#746f99", "#374266", "#f0e4dc", "kimono", "tail", "katana"),
    "hassan": W("#191822", "#943c48", "#292630", "#232431", "#dedbd3", "robe", "none", "dagger", "skull", "#53404c"),
    "heracles": W("#302725", "#e4b451", "#5b423f", "#36313b", "#857265", "fur", "long", "axe", "scars", "#706269"),
    "angra_mainyu": W("#282328", "#e15c59", "#423747", "#332b3d", "#aa463d", "bare", "spikes", "twin", "lines", "#b07c68"),
    "artoria_alter": W("#e8dca9", "#c5a24b", "#302939", "#352639", "#a73049", "plate_dress", "bun", "sword", "veins"),
    "sakura_alter": W("#e7dcea", "#c94258", "#261e28", "#221a24", "#bd3345", "robe", "long", "", "veins"),
    "taiga": W("#9f662f", "#97703d", "#e1b93a", "#3f5549", "#f0e0ad", "suit", "bob", "bamboo"),
    "zouken": W("#c3c3c4", "#70685b", "#494135", "#272634", "#8e8470", "kimono", "balding", "cane", "", "#ceb49a"),
    "shinji": W("#364978", "#5c6a9d", "#b9a696", "#2b3247", "#ededeb", "suit", "waves", "book", "tie"),
    # Fate/Zero and related summon variants
    "lancelot_berserker": W("#242532", "#db435a", "#282c3a", "#222532", "#606678", "plate", "none", "greatsword", "visor"),
    "lancelot_saber": W("#60607e", "#777ea2", "#64617c", "#332d46", "#beaebf", "plate", "spikes", "sword", "crest"),
    "diarmuid": W("#2e292a", "#93764b", "#456554", "#2d4439", "#c2ab83", "suit", "waves", "two_spears", "mark"),
    "iskandar": W("#a74735", "#784141", "#af3d34", "#594235", "#c49549", "fur", "spikes", "sword", "beard", "#ce9478"),
    "gilles": W("#231e31", "#d1b79c", "#2c3145", "#262631", "#973b41", "robe", "none", "book", "collar", "#e0c7ba"),
    "kirei_assassin": W("#3d2d2d", "#594642", "#332a35", "#282632", "#d4bfa4", "coat", "short", "dagger", "cross"),
    "emiya_assassin": W("#342d34", "#605b64", "#453745", "#261f28", "#a14c61", "coat", "none", "dagger", "hood"),
    # Fate/EXTRA and Last Encore
    "nero": W("#dab968", "#589e69", "#b72c38", "#791e31", "#e1b555", "plate_dress", "bun", "greatsword", "ruff"),
    "tamamo": W("#d58d9f", "#cca653", "#365f99", "#35354d", "#ecd188", "kimono", "long", "mirror", "fox"),
    "altera": W("#e4e3ea", "#b96565", "#e7e7e5", "#454458", "#d3b571", "split", "long", "prism", "lines", "#aa7666"),
    "gawain": W("#d7b977", "#6098b3", "#c5ccd1", "#293a6b", "#ddc17f", "plate", "short", "sword", "blue_cape"),
    "robin_hood": W("#a56b4c", "#7c8159", "#506447", "#394b3a", "#b59a68", "coat", "none", "crossbow", "hood"),
    # Fate/Apocrypha
    "mordred": W("#dfbe77", "#69a176", "#bfbdc4", "#9f3140", "#ba4a54", "plate", "tail", "greatsword", "crest"),
    "jeanne": W("#d7ba70", "#7c74b8", "#aaa6b9", "#523f69", "#ddccd4", "plate_dress", "braid", "flag", "circlet"),
    "siegfried": W("#bfc8d5", "#6b7b93", "#535662", "#363743", "#a6bec9", "plate", "long", "greatsword", "lines", "#c5a397"),
    "karna": W("#e4e4e8", "#6199b3", "#302c38", "#2d2a36", "#d7a93e", "plate", "spikes", "spear", "red_cape", "#eed4c3"),
    "lord_logres": W("#d6bd7c", "#4e9ca0", "#ece6d6", "#24395f", "#e0b453", "plate_dress", "long", "sword", "knight"),
    "kawakami_gensai": W("#242533", "#b74659", "#e9e5e1", "#292b38", "#b43a53", "kimono", "tail", "katana", "sash"),
    "vlad_apocrypha": W("#dfdce0", "#9c7455", "#34303d", "#2d2731", "#d7b87e", "coat", "long", "spear", "collar"),
    "achilles": W("#737965", "#8c7d4f", "#a8abb1", "#363741", "#c58f52", "plate", "spikes", "spear", "sash", "#d6aa91"),
    "astolfo": W("#dc95aa", "#a374a5", "#eee3df", "#352c47", "#cfa869", "plate_dress", "braid", "spear", "red_cape"),
    "fran": W("#deacb1", "#d5a963", "#e9e4e9", "#b5a9c6", "#b6a477", "plate_dress", "bob", "mace", "horn"),
    "semiramis": W("#252133", "#b39253", "#292331", "#211d2b", "#b08b4a", "robe", "long", "", "crown"),
    # Grand Order and adjacent roster
    "mash": W("#c6afd6", "#ac92ca", "#3a354a", "#272d3e", "#8f73ab", "plate", "bob", "shield", "shield_knight"),
    "orion": W("#ece2dc", "#7199bf", "#e8e9e9", "#2c3a6a", "#95c3d6", "split", "long", "bow", "circlet"),
    # Tsukihime, The Garden of Sinners and Witch on the Holy Night
    "arcueid": W("#e3c887", "#b15952", "#edece3", "#334477", "#a7aaae", "split", "bob", "", "neckline"),
    "shiki_tohno": W("#292a33", "#6780a5", "#233442", "#222933", "#a6b4b7", "suit", "short", "dagger", "glasses"),
    "shiki_ryougi": W("#28252d", "#777db2", "#9c303d", "#475776", "#b5bfd5", "kimono", "bob", "dagger", "jacket"),
    "aoko": W("#8a493c", "#608cb6", "#eee8dc", "#2e5276", "#7ba9c5", "suit", "long", "", "neckline"),
    "ciel": W("#3f4e72", "#6c8abb", "#313044", "#252a40", "#daeff3", "coat", "bob", "twin", "cross"),
    "alice_kuonji": W("#2a2933", "#55556d", "#2b2837", "#242430", "#a6a2b0", "robe", "bob", "", "hat"),
    "touko_aozaki": W("#a7523b", "#706d56", "#2c5b4e", "#30313a", "#bc9c81", "suit", "tail", "", "glasses"),
    "soujuurou": W("#2d2e35", "#5b5e68", "#29303d", "#2a3b50", "#bcb9ac", "suit", "short", "", "neckline", "#d6bba8"),
    "araya_souren": W("#28242b", "#5b4b43", "#392f3a", "#322a32", "#695469", "coat", "short", "", "collar", "#ae8b7b"),
    # Fate/strange Fake
    "richard": W("#e1b866", "#74a58f", "#e9dbb9", "#8f303f", "#d6aa54", "plate", "spikes", "sword", "red_streak"),
    "alcides": W("#3c282b", "#a53e47", "#653239", "#573e3b", "#a08152", "fur", "long", "bow", "shroud", "#a74f48"),
    "hippolyta": W("#b84d3c", "#c1a45f", "#603e8b", "#30273e", "#edcf91", "split", "tail", "labrys", "white_cape"),
    "dumas": W("#85756e", "#8a6655", "#4e4247", "#332e36", "#c4a997", "coat", "waves", "quill", "beard", "#ba876f"),
    "assassin_alamut": W("#2c282f", "#8c4447", "#28242c", "#24212a", "#c6b3b2", "robe", "long", "dagger", "veil", "#c0a197"),
    "jack": W("#282527", "#b0424e", "#302c35", "#272530", "#77637b", "coat", "none", "twin", "mask", "#4c4455"),
    "prelati": W("#8b5d9f", "#786da6", "#362e4d", "#30273e", "#bd9bca", "robe", "bob", "book", "hat"),
    "hassan_true": W("#2b2830", "#98505e", "#2c2b32", "#23212b", "#b7ada0", "robe", "none", "dagger", "skull"),
    "watcher": W("#282934", "#82748a", "#36323f", "#292632", "#796978", "robe", "none", "", "mask", "#716977"),
    "tsubaki": W("#332a31", "#685266", "#e5dce2", "#958da4", "#ded0dd", "split", "bob", "", "neckline"),
    "zelretch": W("#c8c3bd", "#9b574f", "#383440", "#302d3a", "#963e57", "coat", "short", "prism", "beard"),
    # Fate/Grand Order: Lostbelt 6, the Ordeal Call chapters and the planet's last apostle
    "lilith": W("#2d2433", "#d8406e", "#2a2030", "#1b1520", "#e56aa2", "split", "long", "scissors", "bat_wings"),
    "metatron_jeanne": W("#efdc9a", "#f0c24a", "#f4f1e8", "#d9cfb4", "#e9bd4f", "plate_dress", "braid", "flag", "seraph"),
    "u_olga_marie": W("#e9e6ef", "#d9a24a", "#f2f0f6", "#2a2c3c", "#ff8a4c", "split", "long", "", "alien_horn"),
    "nemo_noah": W("#bfe3ef", "#3f8fd2", "#f3f5f7", "#20365a", "#e6c463", "coat", "waves", "trident", "captain"),
    "oberon": W("#e9ebf3", "#5a7ed8", "#eef0f6", "#1b1e38", "#c8a65a", "coat", "waves", "", "fairy_king"),
    "castoria": W("#e8c96e", "#3f9d74", "#f3f0e6", "#2c4f8c", "#64a8dc", "robe", "tail", "selection_staff", "hood_down"),
    "morgan": W("#dfe2f2", "#5b86d6", "#1e1b30", "#121024", "#8aa8e8", "robe", "long", "spear", "queen"),
}


def hair_and_face(m, d, hair, edge):
    head = m["head"]
    style = d.hair_style
    if style == "none":
        return
    head.cube([-3.85, 28.5, -3.7], [8, 2, 7], hair)
    head.cube([-3.6, 25, 0.1], [7, 4, 4], hair, inflate=0.04)
    if style in ("long", "bob", "braid", "waves"):
        length = {"long": 10, "bob": 5, "braid": 8, "waves": 4}[style]
        for sign in (-1, 1):
            head.cube([sign * 3.5 - 0.6, 29 - length, -3.2], [1, length, 4], hair,
                      pivot=[sign * 3.35, 29, -3.2], rotation=[0, 0, -sign * 10], inflate=0.05)
    if style in ("long", "tail", "braid"):
        hair_back = m.bone("hair_long", "head", pivot=(0, 28.5, 3.3))
        if style == "long":
            for i, x in enumerate((-3.4, -1.6, 0.2, 2.0)):
                y = 9 + abs(i - 1) * 1.5
                hair_back.cube([x, y, 3], [2, round(28 - y), 2], hair,
                               pivot=[x, 28, 3.3], rotation=[9, 0, (i - 1) * 3])
        else:
            y = 19 if style == "tail" else 17
            for j in range(3):
                hair_back.cube([-1 + j * 0.4, y + 3 * j, 3.6], [2, 4, 2], hair, inflate=-0.07,
                               rotation=[10, 0, -8 + 9 * j], pivot=[0, y + 3 * j, 3.6])
            head.cube([-1, 27, 3.75], [2, 2, 2], edge, inflate=-0.08)
    if style in ("spikes", "waves"):
        for j, x in enumerate((-3.0, -1.1, 0.8, 2.2)):
            head.cube([x, 28.9, -3.3], [2, 2 + j % 3, 4], hair, inflate=-0.05,
                      rotation=[-18 + j * 5, 4, -24 + j * 8], pivot=[x, 29, -3.3])
    if style == "bun":
        head.cube([-1.65, 26.5, 3.1], [3, 4, 3], hair, inflate=0.16)
        head.cube([-1.8, 27, 3.45], [4, 1, 3], edge, inflate=-0.15)
        head.cube([0.3, 29, -2.9], [1, 3, 1], hair, inflate=-0.17, rotation=[8, 0, -32])


def outfit(m, d, top, dark, edge):
    torso, hips = m["torso"], m["hips"]
    style = d.silhouette
    if style.startswith("plate"):
        steel = Mat(d.top, "metal", trim=d.trim, trim_w=1)
        torso.cube([-m.cx, 16.5, -3.05], [round(m.cx * 2), 5, 2], steel, inflate=-0.05,
                   faces={"front": emblem(d.trim, "diamond", size=0.42)})
        for side, sign in (("r", -1), ("l", 1)):
            x = sign * m.arm_x
            m[f"arm_{side}"].cube([x - 2, 18.6, -2.3], [4, 3, 5], steel, inflate=-0.12,
                                  rotation=[0, 0, -sign * 18], pivot=[x, 21, 0])
            m[f"forearm_{side}"].cube([x - 1.5, 11.2, -1.7], [3, 4, 3], steel, inflate=-0.08)
            m[f"shin_{side}"].cube([sign * 2 - 1.55, 0.4, -1.9], [3, 5, 3], steel, inflate=-0.03)
    if style in ("robe", "plate_dress", "split", "kimono", "coat", "fur"):
        length = {"robe": 11, "plate_dress": 9, "split": 8, "kimono": 10, "coat": 8, "fur": 6}[style]
        textile = top if style in ("coat", "robe", "kimono") else dark
        for side, sign in (("r", -1), ("l", 1)):
            x = sign * 2.15
            skirt = m.bone(f"skirt_{side}", "hips", pivot=(x, 12, 0))
            z = 0.2 if style == "coat" else -2.25
            skirt.cube([x - 1.95, 12 - length, z], [4, length, 2], textile, inflate=-0.06,
                       rotation=[-5, sign * 5, sign * 10], pivot=[x, 12, z])
            if style in ("robe", "plate_dress", "kimono"):
                skirt.cube([x - 1.8, 12 - length, z - 0.2], [4, 1, 2], edge, inflate=-0.11)
    if style == "fur":
        fur = Mat(d.bottom, "fur", trim=d.trim, trim_w=1)
        for sign in (-1, 1):
            torso.cube([sign * 3.4 - 2.1, 19, 0.15], [4, 3, 5], fur, inflate=0.22)
    if style in ("kimono", "robe"):
        torso.cube([-0.7, 14.2, -2.65], [1, 7, 1], edge, inflate=-0.3,
                   rotation=[0, 0, -29], pivot=[-0.35, 20, -2.5])
    if style not in ("bare", "suit"):
        hips.cube([-m.cx + 0.5, 11.15, -2.3], [round(m.cx * 2 - 1), 1, 5], edge, inflate=-0.16)


def embellish(m, d, top, dark, edge):
    h, t = m["head"], m["torso"]
    mark = d.detail
    if mark in ("hood", "mask", "skull", "veil", "visor"):
        hood = Mat(d.top, "cloth", dark=d.bottom)
        h.cube([-4.2, 29.5, -3.75], [8, 2, 8], hood, inflate=0.11)
        h.cube([-4.1, 22.5, -4.1], [1, 8, 8], hood, inflate=0.05)
        h.cube([3.0, 22.5, -4.1], [1, 8, 8], hood, inflate=0.05)
        if mark in ("visor", "mask", "skull", "veil"):
            material = edge if mark == "skull" else dark
            decoration = pixel_art(["..........", "..s....s..", ".s......s.", "....ss....", "..s.ss.s.."],
                                   {"s": "#24232b" if mark == "skull" else d.eyes}, glow_keys="s" if mark == "visor" else "")
            h.cube([-3.35, 23.4 if mark != "veil" else 23.0, -4.05], [7, 6 if mark != "veil" else 3, 1],
                   material, inflate=-0.11, faces={"front": decoration})
    if mark in ("red_cape", "blue_cape", "white_cape") or d.silhouette == "fur" and d.gear == "sword":
        color = {"red_cape": "#a93642", "blue_cape": "#4d5c94", "white_cape": "#e5e1df"}.get(mark, "#a83a33")
        cape = m.bone("cape", "torso", pivot=(0, 21, 2.65))
        cape.cube([-4.3, 4, 2.7], [9, 17, 1], Mat(color, "cloth", trim=d.trim, trim_w=1),
                  rotation=[13, 0, 0], pivot=[0, 21, 2.7])
    if mark in ("tie", "cross", "jacket", "neckline", "harness", "sash", "shroud", "lines", "veins", "ruff", "collar", "crest"):
        t.cube([-1, 17.35, -2.65], [2, 4, 1], edge, inflate=-0.25,
               rotation=[0, 0, -27 if mark in ("sash", "harness", "jacket") else 0], pivot=[0, 20, -2.7])
        if mark in ("cross", "jacket", "neckline", "harness", "ruff", "collar", "shroud"):
            t.cube([-2.55, 20.3, -2.6], [5, 1, 1], edge, inflate=-0.12)
        if mark in ("lines", "veins"):
            for sign, side in ((-1, "r"), (1, "l")):
                m[f"forearm_{side}"].cube([sign * m.arm_x - 0.5, 11.7, -2], [1, 3, 1], edge, inflate=-0.19)
    if mark in ("glasses", "blindfold"):
        blind = m.bone("blindfold", "head", pivot=(0, 26, -3.6)) if mark == "blindfold" else h
        if mark == "blindfold":
            blind.cube([-3.55, 25.5, -3.95], [7, 2, 1], dark, inflate=-0.06)
            eyes = m.bone("eyes_open", "head", pivot=(0, 26, -3.6))
            for x in (-1.95, 0.95):
                eyes.cube([x, 25.8, -3.78], [1, 1, 1], Mat(d.eyes, "glow", glow=True), inflate=-0.26)
        else:
            for x in (-2.25, 0.25):
                h.cube([x, 25.25, -3.65], [2, 2, 1], dark, inflate=-0.15,
                       faces={"front": pixel_art(["ffff", "f__f", "f__f", "ffff"], {"f": "#353845"})})
            h.cube([-0.55, 26.15, -3.8], [1, 1, 1], dark, inflate=-0.34)
    if mark in ("crown", "circlet", "horn", "fox", "hat"):
        h.cube([-4, 29.2 if mark != "circlet" else 28, -3.7], [8, 1, 7], edge, inflate=-0.08)
        if mark == "hat":
            h.cube([-5, 30.1, -4.6], [10, 1, 9], dark)
            h.cube([-3, 30.8, -3], [6, 3, 6], top, inflate=-0.11, rotation=[0, 0, -12])
        elif mark in ("crown", "fox"):
            for sign in (-1, 1):
                h.cube([sign * 2.9 - 0.6, 30.2, -1.1], [2, 4, 2], edge,
                       rotation=[0, 0, -sign * 24], pivot=[sign * 3, 30.2, -1])
        elif mark == "horn":
            h.cube([-1, 29.7, -3.25], [2, 4, 2], edge, rotation=[-22, 0, 0], pivot=[0, 30, -3.2])
    if mark == "fox":
        tail = m.bone("tail", "hips", pivot=(0, 12, 2.5))
        tail.cube([-2.15, 7.8, 3.1], [4, 5, 9], edge, rotation=[21, -14, 0], pivot=[0, 11, 3])
    if mark == "beard":
        h.cube([-2.6, 22.75, -4.0], [5, 2, 2], Mat(d.hair, "hair"), inflate=-0.18)
    if mark == "red_streak":
        h.cube([0.6, 29.1, -3.4], [1, 3, 3], Mat("#a23d42", "hair"), inflate=-0.12,
               rotation=[-10, 0, -10], pivot=[0.75, 29.2, -3.4])
    if mark == "archer_coat":
        t.cube([-2.6, 14.0, -2.75], [5, 8, 1], dark, inflate=-0.12,
               faces={"front": pixel_art(["........", "l......l", ".l....l.", "..l..l..", "...ll...", "..l..l..", "........"],
                                         {"l": d.trim})})
        for side, sign in (("r", -1), ("l", 1)):
            arm = m[f"forearm_{side}"]
            arm.cube([sign * m.arm_x - 1.45, 11.05, -1.75], [3, 3, 3], top, inflate=0.17)
            m[f"hand_{side}"].cube([sign * m.arm_x - 1.4, 9.1, -1.6], [3, 2, 3], dark, inflate=-0.04)
    if mark == "lancer_lines":
        t.cube([-3.65, 15.2, -2.8], [7, 7, 1], top, inflate=-0.10,
               faces={"front": pixel_art(["l.........l", ".l.......l.", "..l.....l..", "l..l...l..l", ".l..l.l..l.", "..l.....l.."],
                                         {"l": d.trim})})
        for side, sign in (("r", -1), ("l", 1)):
            arm = m[f"forearm_{side}"]
            arm.cube([sign * m.arm_x - 1.48, 12.0, -1.7], [3, 4, 3], edge, inflate=0.03)
            m[f"shin_{side}"].cube([sign * 2 - 1.25, 1.5, -2.02], [2, 4, 1], top, inflate=-0.22)
    if mark == "shield_knight":
        t.cube([-2.55, 16.2, -3.2], [5, 5, 1], dark, inflate=-0.06,
               faces={"front": emblem(d.trim, "diamond", size=0.55)})
        h.cube([-1.55, 25.6, -3.82], [2, 5, 1], Mat(d.hair, "hair"), inflate=-0.13,
               rotation=[0, 0, -21], pivot=[-0.2, 29, -3.8])


def equipment(m, d, edge, dark):
    steel = Mat("#b9bac5", "metal", light="#f8f4ed", dark="#555866")
    gear = d.gear
    if not gear:
        return
    if gear in ("sword", "greatsword", "katana", "spear", "two_spears", "twin", "chains", "bamboo", "cane", "prism"):
        sides = ("r", "l") if gear in ("two_spears", "twin", "chains") else ("r",)
        length = {"sword": 15, "greatsword": 19, "katana": 24, "spear": 30, "two_spears": 25,
                  "twin": 8, "chains": 6, "bamboo": 18, "cane": 11, "prism": 17}[gear]
        for side in sides:
            x = m.arm_x * (-1 if side == "r" else 1)
            w = m[f"weapon_{side}"]
            w.cube([x - 0.5, 9.45, -3], [1, 1, 6], dark, inflate=0.05)
            spear = gear in ("spear", "two_spears")
            if spear:
                w.cube([x - 0.5, 9.55, -length + 4], [1, 1, length + 8], dark, inflate=-0.17)
                point = Mat("#922739" if side == "r" and d.top == "#294692" else d.trim, "metal")
                w.cube([x - 0.6, 9.48, -length], [1, 1, 5], point, inflate=0.06)
                w.cube([x - 1.15, 9.5, -length + 2], [2, 1, 2], point, inflate=-0.1)
            else:
                width = 3 if gear == "greatsword" else 2 if gear in ("sword", "prism") else 1
                blade = Mat(d.trim, "gem", glow=True) if gear == "prism" else edge if gear in ("bamboo", "cane") else steel
                w.cube([x - width / 2, 9.5, -length], [width, 1, length - 2], blade, inflate=-0.09)
                w.cube([x - 1.45, 9.5, -2.6], [3, 1, 1], edge, inflate=-0.08)
            if side == "r":
                fate.trail(m, "weapon_r", (x, 10, -4), (x, 10, -length))
        return

    x = -m.arm_x
    w = m["weapon_r"]
    if gear == "scissors":
        # a pair of shears taller than she is: two blades on one pivot, ring handles at the hand
        blade = Mat("#d9d6df", "metal", light="#fbf6ff", dark="#5c5866", trim="#e56aa2", trim_w=1)
        grip = Mat("#e56aa2", "metal", dark="#7a2448")
        w.cube([x - 0.5, 9.4, -3], [1, 1, 6], grip, inflate=0.05)
        for k, sign in enumerate((-1, 1)):
            w.cube([x - 0.75, 9.5, -22], [2, 1, 20], blade, inflate=-0.12, rotation=[0, sign * 6, 0], pivot=[x, 10, -2.5])
            w.cube([x - 1.6 + k * 1.7, 9.2, -1.0], [2, 2, 2], grip, inflate=-0.25)
        w.cube([x - 0.5, 9.3, -3.1], [1, 2, 1], Mat("#f6c0dc", "gem", glow=True), inflate=-0.1)
        fate.trail(m, "weapon_r", (x, 10, -4), (x, 10, -22))
        return
    if gear == "trident":
        shaft = Mat("#e8ecf2", "metal", dark="#6c7890")
        gold = Mat(d.trim, "metal")
        w.cube([x - 0.5, 9.45, -3], [1, 1, 6], dark, inflate=0.05)
        w.cube([x - 0.5, 9.55, -24], [1, 1, 32], shaft, inflate=-0.17)
        w.cube([x - 2.0, 9.5, -25], [4, 1, 1], gold, inflate=-0.1)
        for px_ in (-1.6, -0.5, 0.6):
            w.cube([x + px_, 9.5, -30], [1, 1, 5], Mat("#9fe3ff", "gem", glow=True), inflate=-0.18)
        fate.trail(m, "weapon_r", (x, 10, -4), (x, 10, -30))
        return
    if gear == "selection_staff":
        # the staff that chose her: long, white and gold, a ring at the head holding a blue star
        shaft = Mat("#f1ece0", "wood", dark="#9d8f73")
        gold = Mat("#e8c45a", "metal")
        w.cube([x - 0.5, 9.45, -3], [1, 1, 6], dark, inflate=0.05)
        w.cube([x - 0.5, 9.55, -25], [1, 1, 33], shaft, inflate=-0.15)
        w.cube([x - 1.5, 9.4, -30], [3, 1, 1], gold, inflate=-0.05)
        w.cube([x - 1.5, 9.4, -27], [3, 1, 1], gold, inflate=-0.05)
        w.cube([x - 2.0, 9.4, -29.5], [1, 1, 3], gold, inflate=-0.05)
        w.cube([x + 1.0, 9.4, -29.5], [1, 1, 3], gold, inflate=-0.05)
        w.cube([x - 0.5, 9.3, -29], [1, 1, 1], Mat("#6fc8ff", "gem", glow=True), inflate=0.15)
        fate.trail(m, "weapon_r", (x, 10, -4), (x, 10, -30))
        return
    if gear in ("dagger", "mace", "quill", "labrys", "flag"):
        length = {"dagger": 7, "mace": 15, "quill": 12, "labrys": 17, "flag": 19}[gear]
        w.cube([x - 0.5, 9.5, -length], [1, 1, length + 3], edge, inflate=-0.06)
        if gear == "flag":
            banner = m.bone("banner", "weapon_r", pivot=(x, 10, -length))
            banner.cube([x, 9.5, -length], [7, 1, 10], Mat("#ede7da", "cloth", trim="#7968a2", trim_w=1))
        else:
            width = 5 if gear in ("labrys", "mace") else 2
            w.cube([x - width / 2, 9, -length], [width, 2, 4], steel if gear != "quill" else edge, inflate=-0.13)
        fate.trail(m, "weapon_r", (x, 10, -4), (x, 10, -length))
    if gear in ("bow", "crossbow"):
        bow = m["weapon_l"]
        x = m.arm_x
        bow.cube([x - 0.55, 3.5, -2.8], [1, 14, 1], dark, inflate=-0.04)
        for sign in (-1, 1):
            y = 10 + sign * 6
            bow.cube([x - 0.65, y - 1.5, -3.8], [1, 3, 2], edge,
                     pivot=[x, y, -3.1], rotation=[sign * 21, 0, 0], inflate=-0.08)
        string = Mat("#d6c4a3", "cloth")
        bow.cube([x - 0.5, 3.5, -0.7], [1, 14, 1], string, inflate=-0.42)
        arrow = m.bone("arrow", "weapon_l", pivot=(x, 10, -1))
        arrow.cube([x - 0.5, 9.5, -9], [1, 1, 13], steel, inflate=-0.27)
    if gear in ("book", "mirror", "shield"):
        hand = m["weapon_l"]
        x = m.arm_x
        width, height = {"book": (4, 4), "mirror": (5, 5), "shield": (10, 14)}[gear]
        hand.cube([x - width / 2, 10 - height / 2, -3.15], [width, height, 2], edge, inflate=-0.02)
        hand.cube([x - width / 2 + 0.55, 10 - height / 2 + 0.55, -3.85],
                  [width - 1, height - 1, 1], dark, inflate=-0.06,
                  faces={"front": emblem(d.trim, "diamond", size=0.62)})
        if gear == "shield":
            hand.cube([x - 1.5, 0, -3.5], [3, 23, 1], edge, inflate=-0.08)
            hand.cube([x - 7, 8.6, -3.6], [14, 3, 1], edge, inflate=-0.08)


def extras(m, d):
    """The new FGO heroes' signature parts: wings, halo, horn, caps, crowns and the hood at rest.

    Authored in player-rig space (head 24-32, torso 12-24 with its back at z=2), because these heroes wear the
    player rig and only these accessory bones keep their own cubes (see player_skins.ACCESSORY_BONES)."""
    import math
    mark = d.detail
    if mark not in ("bat_wings", "seraph", "alien_horn", "captain", "fairy_king", "hood_down", "queen"):
        return
    hw = m.bone("headwear", "head", pivot=(0, 24, 0))
    if mark == "bat_wings":
        wings = m.bone("wings", "torso", pivot=(0, 21, 2.2))
        membrane = Mat("#2a1f2e", "leather", trim="#e56aa2", trim_w=1)
        spar = Mat("#3a2b3f", "leather")
        for sign in (-1, 1):
            x0 = sign * 0.5 - (6 if sign < 0 else 0)
            wings.cube([x0, 15, 2.3], [6, 6, 1], membrane, inflate=-0.3, rotation=[0, sign * 28, sign * -14], pivot=[sign * 0.5, 21, 2.3])
            wings.cube([sign * 0.5 - (7 if sign < 0 else 0), 20.5, 2.2], [7, 1, 1], spar, inflate=-0.2,
                       rotation=[0, sign * 28, sign * -14], pivot=[sign * 0.5, 21, 2.3])
        hw.cube([1.8, 31.2, -2.2], [3, 2, 2], Mat("#e56aa2", "cloth"), inflate=-0.1, rotation=[0, 0, 18], pivot=[2.8, 32, -1])
    if mark == "seraph":
        gold = Mat("#ffe08a", "gem", glow=True)
        halo = m.bone("halo", "head", pivot=(0, 34.5, 0))
        for i in range(12):
            a = i * math.pi / 6
            halo.cube([math.cos(a) * 4.2 - 0.5, 34.2, math.sin(a) * 4.2 - 0.5], [1, 1, 1], gold, inflate=-0.1)
        wings = m.bone("wings", "torso", pivot=(0, 21, 2.3))
        plume = Mat("#fbf7ec", "cloth", glow=True, trim="#f0c24a", trim_w=1)
        eye = pixel_art(["....", ".ee.", "....", "....", ".ee.", "...."], {"e": "#f0c24a"}, glow_keys="e")
        for sign in (-1, 1):
            for tilt, length in ((58, 14), (28, 17), (-4, 12)):
                wings.cube([sign * 0.8 - 1, 21, 2.3], [2, length, 1], plume, inflate=-0.08,
                           rotation=[16, sign * 22, sign * -tilt], pivot=[sign * 0.8, 21, 2.5], faces={"back": eye})
    if mark == "alien_horn":
        hw.cube([1.0, 31.6, -4.2], [1, 3, 1], Mat("#f4ecff", "gem", glow=True), inflate=-0.02,
                rotation=[-28, 0, -16], pivot=[1.5, 31.6, -3.8])
        orbit = m.bone("orbit", "torso", pivot=(0, 18, 5))
        for i in range(12):
            a = i * math.pi / 6
            col = ("#ff8a4c", "#62c3ff", "#9a7bff", "#7be09a")[i % 4]
            orbit.cube([math.cos(a) * 6.5 - 0.5, 18 + math.sin(a) * 6.5 - 0.5, 4.6], [1, 1, 1], Mat(col, "gem", glow=True))
    if mark == "captain":
        hw.cube([-4.6, 31.8, -4.6], [9, 2, 9], Mat("#20365a", "cloth", trim="#e6c463", trim_w=1), inflate=0.05)
        hw.cube([-4.75, 31.6, -4.75], [9, 1, 9], Mat("#f3f5f7", "cloth"), inflate=0.12)
        hw.cube([-4.0, 31.3, -6.2], [8, 1, 2], Mat("#141c2c", "leather"), inflate=-0.1)
        hw.cube([-0.5, 32.2, -5.1], [1, 1, 1], Mat("#e6c463", "gem", glow=True), inflate=0.05)
        cape = m.bone("cape", "torso", pivot=(0, 23, 2.3))
        cape.cube([-4.4, 6, 2.3], [9, 17, 1], Mat("#20365a", "cloth", trim="#e6c463", trim_w=1), rotation=[10, 0, 0], pivot=[0, 23, 2.3])
    if mark == "fairy_king":
        gold = Mat("#d8b862", "metal")
        hw.cube([-4.6, 32.1, -4.6], [9, 1, 9], gold, inflate=-0.05)
        for sign in (-1, 0, 1):
            hw.cube([sign * 2.8 - 0.5, 32.8, -4.6], [1, 2, 1], gold, inflate=-0.1, rotation=[0, 0, -sign * 12], pivot=[sign * 2.8, 33, -4.6])
        wings = m.bone("wings", "torso", pivot=(0, 21, 2.3))
        film = Mat("#cfe6ff", "glow", glow=True, glow_alpha=170, trim="#7fb2ff", trim_w=1)
        for sign in (-1, 1):
            for tilt, length in ((42, 13), (-12, 10)):
                wings.cube([sign * 0.6 - 1.5, 21, 2.6], [3, length, 1], film, inflate=-0.35,
                           rotation=[12, sign * 30, sign * -tilt], pivot=[sign * 0.6, 21, 2.7])
        cape = m.bone("cape", "torso", pivot=(0, 23, 2.3))
        cape.cube([-4.4, 3, 2.3], [9, 20, 1], Mat("#1b1e38", "cloth", trim="#c8a65a", trim_w=1), rotation=[12, 0, 0], pivot=[0, 23, 2.3])
    if mark == "hood_down":
        hw.cube([-4.6, 22.4, 1.4], [9, 3, 4], Mat("#f3f0e6", "cloth", trim="#64a8dc", trim_w=1), inflate=0.08)
        hw.cube([-0.5, 32.3, -1.4], [1, 3, 1], Mat(d.hair, "hair"), inflate=-0.15, rotation=[-22, 0, 25], pivot=[0, 32.3, -1])
        cape = m.bone("cape", "torso", pivot=(0, 23, 2.3))
        cape.cube([-4.4, 5, 2.3], [9, 18, 1], Mat("#f3f0e6", "cloth", trim="#2c4f8c", trim_w=1), rotation=[11, 0, 0], pivot=[0, 23, 2.3])
    if mark == "queen":
        silver = Mat("#c9cfe6", "metal")
        hw.cube([-4.6, 32.1, -4.6], [9, 1, 9], silver, inflate=-0.05)
        for sign in (-1, 1):
            hw.cube([sign * 2.6 - 0.5, 32.8, -4.5], [1, 4, 1], silver, inflate=-0.1, rotation=[0, 0, -sign * 18], pivot=[sign * 2.6, 33, -4.5])
        hw.cube([-0.5, 32.8, -4.7], [1, 3, 1], Mat("#8aa8e8", "gem", glow=True), inflate=-0.02)
        veil = m.bone("veil", "head", pivot=(0, 32, 4.4))
        veil.cube([-4.6, 17, 4.4], [9, 15, 1], Mat("#121024", "cloth", trim="#8aa8e8", trim_w=1), rotation=[8, 0, 0], pivot=[0, 32, 4.4])
        cape = m.bone("cape", "torso", pivot=(0, 23, 2.3))
        cape.cube([-4.8, 1, 2.4], [10, 22, 1], Mat("#1e1b30", "cloth", trim="#8aa8e8", trim_w=1), rotation=[9, 0, 0], pivot=[0, 23, 2.4])


def wardrobe_model(character, d):
    broad = character in ("heracles", "iskandar", "alcides", "lancelot_berserker", "araya_souren")
    slim = d.silhouette in ("robe", "split", "plate_dress", "kimono") and not broad
    m = fate.humanoid(character, (224, 224), skin=d.skin, broad=broad, slim=slim, seed=sum(map(ord, character)))
    top = Mat(d.top, "cloth", trim=d.trim, trim_w=1)
    dark = Mat(d.bottom, "cloth")
    edge = Mat(d.trim, "metal" if d.silhouette.startswith("plate") else "cloth", glow=d.detail == "veins")
    hair = Mat(d.hair, "hair")
    fringe = None if d.hair_style in ("none", "balding") else [
        "hhhhhhhhhhhhhh", "hhhhhhhhhhhhhh", "hhhhhh..hhhhhh", "hhhhh....hhhhh", "hhh.........hh",
    ]
    face = fate.face(d.skin, d.eyes, brow=d.hair, hair=d.hair, fringe=fringe,
                     marks=[(11, 9, "B")] if d.detail == "mark" else None)
    chest = m.skin if d.silhouette in ("bare", "fur") else top
    underarm = m.skin if d.silhouette in ("bare", "fur") else top
    fate.body_parts(m, chest, chest, dark, underarm, top, m.skin, dark, dark, boot=dark, face_fn=face)
    hair_and_face(m, d, hair, edge)
    outfit(m, d, top, dark, edge)
    embellish(m, d, top, dark, edge)
    equipment(m, d, edge, dark)
    extras(m, d)
    m.save()


def pale_rider():
    m = Model("pale_rider", 192, 192, px=2, seed=113)
    root = m.bone("root", pivot=(0, 10, 0))
    ash = Mat("#201d2a", "cloth", dark="#13101a", light="#413849", noise=0.13)
    haze = Mat("#373145", "cloth", dark="#1a1725", light="#65556e", noise=0.15)
    core = m.bone("torso", "root", pivot=(0, 15, 0))
    core.cube([-3, 7, -2.75], [6, 13, 6], ash, rotation=[-6, 13, 4], pivot=[0, 18, 0])
    head = m.bone("head", "torso", pivot=(0, 20, 0))
    head.cube([-3.1, 19, -3.2], [6, 6, 6], ash, rotation=[-12, 12, 0], pivot=[0, 22, 0])
    for index in range(9):
        sign = -1 if index % 2 else 1
        x, y, z = sign * (2 + index % 4), 5 + index % 5 * 2, (index % 3 - 1) * 3
        wisp = m.bone(f"wisp_{index}", "root", pivot=(x, y + 7, z))
        wisp.cube([x - 0.5, y, z], [2 + index % 3, 6 + index % 4, 2], haze if index % 3 == 0 else ash,
                  rotation=[-14 + index * 4, sign * 24, sign * (15 + index * 2)], pivot=[x, y + 7, z])
    root.cube([-2, 3, 0], [4, 4, 5], ash, rotation=[25, 0, 0])
    m.save()


def humbaba():
    m = Model("humbaba", 256, 256, px=2, seed=37)
    m.bone("root", pivot=(0, 0, 0))
    body = m.bone("torso", "root", pivot=(0, 16, 0))
    head = m.bone("head", "torso", pivot=(0, 19, -6))
    dark = Mat("#383238", "metal", light="#61554f", dark="#1a1d24")
    bronze = Mat("#8b5a41", "metal", light="#c49165", dark="#563930")
    green = Mat("#545a3e", "scale", light="#818461", dark="#30392d")
    eyes = Mat("#d5b25e", "gem", glow=True, light="#ffed9e")
    body.cube([-6, 13, -6], [12, 7, 13], dark)
    body.cube([-5.5, 18.8, -3.5], [11, 3, 10], bronze)
    body.cube([-2.8, 21, -1], [6, 2, 7], green, inflate=-0.1)
    head.cube([-4.35, 15, -9], [9, 8, 4], bronze)
    head.cube([-3.45, 16.1, -10], [7, 6, 1], dark)
    for x, y in ((-2.55, 18.2), (-0.55, 20.25), (1.5, 18.2)):
        head.cube([x, y, -10.15], [1, 1, 1], eyes)
    for side, sign in (("r", -1), ("l", 1)):
        for index, z in enumerate((-4, 0, 4)):
            name = (f"arm_{side}", f"leg_{side}", f"leg_{side}_{index}")[index]
            leg = m.bone(name, "torso", pivot=(sign * 5.8, 16, z))
            leg.cube([min(sign * 13, sign * 5.2), 13, z - 1.7], [8, 3, 3], bronze,
                     rotation=[0, sign * (index - 1) * 16, sign * 23], pivot=[sign * 5.8, 16, z])
            leg.cube([sign * 12.8 - 1.6, 2, z - 1.7], [3, 10, 3], dark,
                     rotation=[8 * (index - 1), 0, -sign * 12], pivot=[sign * 12.8, 12, z])
            leg.cube([sign * 14 - 1.1, 1.75, z - 2.75], [2, 2, 4], bronze, inflate=-0.08)
    m.save()


def update_animation(character):
    geo_path = RES / f"geo/entity/{character}.geo.json"
    geometry = json.loads(geo_path.read_text(encoding="utf-8"))
    model_bones = geometry["minecraft:geometry"][0]["bones"]
    head_index = next((i for i, bone in enumerate(model_bones) if bone["name"] == "head"), None)
    if head_index is not None:
        head = model_bones[head_index]
        if head.get("parent") != "head_tracking":
            tracking = {"name": "head_tracking", "pivot": head["pivot"]}
            if "parent" in head:
                tracking["parent"] = head["parent"]
            head["parent"] = tracking["name"]
            model_bones.insert(head_index, tracking)
            geo_path.write_text(json.dumps(geometry, indent=1), encoding="utf-8")
    bone_names = {bone["name"] for bone in model_bones}
    path = RES / f"animations/entity/{character}.animation.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    clips = data["animations"]
    if character in PLAYER_SKINS:
        # Rest like a vanilla player. Keep the authored rotations for walk,
        # combat and casting so held equipment still shows the action direction.
        idle = clips["idle"].get("bones", {})
        for arm in ("arm_r", "arm_l"):
            if arm in idle:
                idle[arm]["rotation"] = {"0.0": [0, 0, 0], "1.0": [-2, 0, 0], "2.0": [0, 0, 0]}
    if character == "pale_rider":
        # Locomotion and gestures travel through the edges of the shadow.
        for clip in clips.values():
            bones = clip.get("bones", {})
            for limb, wisp in (("arm_r", "wisp_1"), ("arm_l", "wisp_2"), ("leg_r", "wisp_5"), ("leg_l", "wisp_6")):
                if limb in bones:
                    bones[wisp] = bones.pop(limb)
    if character == "emiya":
        clips["counter_aias"] = {"animation_length": 1.9, "bones": {
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.4": [-86, 0, 9], "1.5": [-86, 0, 9], "1.9": [0, 0, 0]}},
            "forearm_l": {"rotation": {"0.0": [0, 0, 0], "0.4": [-18, 0, 0], "1.5": [-18, 0, 0], "1.9": [0, 0, 0]}},
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.4": [10, 7, 0], "1.5": [10, 7, 0], "1.9": [0, 0, 0]}},
        }}
        clips["skill2"] = {"animation_length": 1.6, "bones": {
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.43": [-94, 0, 2], "0.88": [-95, 0, 3], "1.6": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.43": [-75, 29, -6], "0.83": [-61, 54, -9],
                                   "0.93": [-39, 67, -12], "1.6": [0, 0, 0]}},
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.43": [1, 26, 0], "0.93": [4, 17, 0], "1.6": [0, 0, 0]}},
        }}
        clips["np"] = {"animation_length": 7.25, "bones": {
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.55": [-42, 0, -17], "1.8": [-78, 0, -35],
                                   "2.3": [-86, 0, -11], "6.6": [-77, 0, -13], "7.25": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "1.8": [-59, 0, 31], "2.4": [-14, 0, 19], "7.25": [0, 0, 0]}},
        }}
    if character == "cu_chulainn":
        clips["np"] = {"animation_length": 2.2, "bones": {
            "root": {"position": {"0.0": [0, 0, 0], "0.23": [0, -2, 0], "0.84": [0, 11, 0],
                                  "1.0": [0, 8, 0], "1.5": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.84": [-162, -11, -18],
                                   "1.0": [-94, 0, -7], "1.12": [-48, -15, -4], "1.7": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.84": [-91, 0, 14], "1.0": [-39, 0, 17], "1.7": [0, 0, 0]}},
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.84": [-12, 19, 0], "1.0": [17, -9, 0], "1.7": [0, 0, 0]}},
        }}
    if character == "hassan":
        clips["np"] = {"animation_length": 3.15, "bones": {
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.52": [-86, 0, -9], "1.05": [-90, 0, -7],
                                   "1.66": [-71, 13, -19], "2.0": [-67, 19, -26], "2.9": [0, 0, 0]}},
            "forearm_r": {"rotation": {"0.0": [0, 0, 0], "1.05": [0, 0, 0], "1.66": [-24, 0, -7],
                                       "2.0": [-38, 0, 0], "2.9": [0, 0, 0]}},
        }}
    if character == "medusa":
        clips["np"] = {"animation_length": 2.8, "bones": {
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.72": [5, 0, 0], "1.3": [20, 0, 0],
                                   "2.25": [29, 0, 0], "2.7": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.72": [-54, 0, -6],
                                   "1.35": [-66, 0, -11], "2.25": [-81, 0, -13], "2.7": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.72": [-55, 0, 6],
                                   "1.35": [-66, 0, 10], "2.25": [-81, 0, 13], "2.7": [0, 0, 0]}},
            "leg_l": {"rotation": {"0.0": [0, 0, 0], "0.72": [-47, 0, 12], "2.25": [-47, 0, 12], "2.7": [0, 0, 0]}},
            "leg_r": {"rotation": {"0.0": [0, 0, 0], "0.72": [-47, 0, -12], "2.25": [-47, 0, -12], "2.7": [0, 0, 0]}},
        }}
    if character == "aoko":
        raised = {"0.0": [0, 0, 0], "0.6": [-133, 0, -8],
                  "5.7": [-133, 0, -8], "6.5": [0, 0, 0]}
        clips["park_shot"] = {"animation_length": 6.5, "bones": {
            "arm_r": {"rotation": raised},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.6": [-26, 0, 7], "5.7": [-26, 0, 7], "6.5": [0, 0, 0]}},
            "head": {"rotation": {"0.0": [0, 0, 0], "0.6": [-28, 0, 0], "5.7": [-28, 0, 0], "6.5": [0, 0, 0]}},
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.6": [-5, 0, 0], "5.7": [-5, 0, 0], "6.5": [0, 0, 0]}},
        }}
        # Blue gathers just in front of the extended right hand. The left
        # remains close to the torso, leaving the casting silhouette readable.
        for name, release, end in (("skill1", 0.6, 1.25), ("skill3", 1.2, 1.5), ("np", 1.4, 2.8)):
            cast = clips[name]["bones"]
            cast["arm_r"]["rotation"] = {
                "0.0": [0, 0, 0], "0.24": [-72, 0, -4],
                str(release): [-90, 0, -4], str(end): [0, 0, 0],
            }
            cast["arm_l"]["rotation"] = {
                "0.0": [0, 0, 0], "0.24": [-24, 0, 9],
                str(release): [-41, 0, 7], str(end): [0, 0, 0],
            }
            cast["torso"]["rotation"] = {
                "0.0": [0, 0, 0], "0.24": [2, -10, 0],
                str(release): [5, 6, 0], str(end): [0, 0, 0],
            }
        clips["np"] = {"animation_length": 3.0, "bones": {
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.7": [-35, 0, -45], "1.4": [-75, 0, -60], "2.8": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.7": [-35, 0, 45], "1.4": [-75, 0, 60], "2.8": [0, 0, 0]}},
            "head": {"rotation": {"0.0": [0, 0, 0], "1.2": [-15, 0, 0], "2.8": [0, 0, 0]}},
        }}
        clips["np_starbow"] = {"animation_length": 3.9, "bones": {
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.5": [-75, 0, -10], "2.3": [-90, 0, -4], "3.6": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.5": [-50, 0, 12], "2.3": [-83, 0, 6], "3.6": [0, 0, 0]}},
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.5": [2, -8, 0], "2.3": [7, 0, 0], "3.6": [0, 0, 0]}},
        }}
    if character == "kawakami_gensai":
        clips["np"] = {"animation_length": 2.9, "bones": {
            "root": {"position": {"0.0": [0, 0, 0], "0.5": [0, -3, 0], "1.1": [0, -3, 0], "1.35": [0, 0, 0], "2.7": [0, 0, 0]}},
            "torso": {"rotation": {"0.0": [0, 0, 0], "0.5": [18, -20, 0], "1.05": [18, -20, 0], "1.2": [-5, 24, 0], "2.7": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.5": [-40, 30, -50], "1.05": [-40, 30, -50], "1.2": [-110, 0, -55], "2.7": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.5": [-30, 0, 30], "1.4": [-30, 0, 30], "2.7": [0, 0, 0]}},
            "leg_r": {"rotation": {"0.0": [0, 0, 0], "0.5": [-30, 0, -10], "1.3": [0, 0, 0]}},
            "leg_l": {"rotation": {"0.0": [0, 0, 0], "0.5": [24, 0, 10], "1.3": [0, 0, 0]}},
        }}
    if character == "alice_kuonji":
        clips["np"] = {"animation_length": 5.5, "bones": {
            "root": {"position": {"0.0": [0, 0, 0], "0.8": [0, 6, 0], "1.8": [0, 9, 0],
                                  "3.65": [0, 8, 0], "4.6": [0, 0, 0]}},
            "head": {"rotation": {"0.0": [4, 0, 0], "1.25": [-18, 0, 0], "3.1": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.0": [-55, -4, -8], "0.9": [-7, 0, -13],
                                  "2.5": [-12, 0, -17], "4.6": [0, 0, 0]}},
            "arm_l": {"rotation": {"0.0": [-19, 5, 8], "1.0": [-7, 0, 13],
                                  "2.5": [-12, 0, 17], "4.6": [0, 0, 0]}},
        }}
        clips["np_wandersnatch"] = {"animation_length": 5.0, "bones": {
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.8": [-44, 0, 21],
                                   "2.0": [-71, 0, 28], "4.4": [-59, 0, 19], "5.0": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.8": [-48, 0, -20],
                                   "2.0": [-62, 0, -28], "4.4": [-53, 0, -17], "5.0": [0, 0, 0]}},
            "head": {"rotation": {"0.0": [0, 0, 0], "0.8": [8, 0, 0], "2.0": [-12, 0, 0], "5.0": [0, 0, 0]}},
        }}
        clips["skill4"] = {"animation_length": 1.6, "bones": {
            "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.3": [-71, 0, -10],
                                   "0.58": [-118, 0, -44], "1.6": [0, 0, 0]}},
            "head": {"rotation": {"0.0": [0, 0, 0], "0.58": [-15, 0, 0], "1.6": [0, 0, 0]}},
        }}
        clips["skill5"] = {"animation_length": 4.3, "bones": {
            "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.45": [-78, 0, 10],
                                   "1.2": [-58, 0, 8], "4.0": [-58, 0, 8], "4.3": [0, 0, 0]}},
            "head": {"rotation": {"0.0": [0, 0, 0], "0.45": [-9, 0, -6], "4.3": [0, 0, 0]}},
        }}

    for name, amplitude in (("idle", 3), ("walk", 7), ("run", 13)):
        clip = clips[name]
        end = float(clip.get("animation_length", 1))
        bones = clip.setdefault("bones", {})
        for bone, sign in (("hair_long", 1), ("cape", -1), ("skirt_r", -1), ("skirt_l", 1)):
            if bone in bone_names:
                bones.setdefault(bone, {"rotation": {"0.0": [0, 0, 0],
                                                     str(end / 4): [amplitude * sign, 0, 1],
                                                     str(end * 0.75): [-amplitude * sign, 0, -1],
                                                     str(end): [0, 0, 0]}})
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


# heroes whose clips are borrowed from a hero with the same build and weapon
ANIMATION_SOURCE = {
    "lord_logres": "arthur", "kawakami_gensai": "kojiro",
    "lilith": "mordred", "metatron_jeanne": "jeanne", "u_olga_marie": "aoko", "nemo_noah": "achilles",
    "oberon": "zelretch", "castoria": "medea", "morgan": "vlad_apocrypha",
}

# extra clips a hero's own moves need, copied from one of its borrowed clips
CLIP_ALIASES = {"lilith": {"apple": "attack2"}}

SPECIALIZED = {
    "gilgamesh": fate.gilgamesh, "enkidu": snowfield.enkidu, "arthur": fate.arthur,
    "pale_rider": pale_rider, "humbaba": humbaba,
}

PLAYER_SKINS = WARDROBES | {
    "arthur": W("#dbb865", "#567aac", "#b8c5d3", "#35599b", "#d4ab4d", "plate_dress", "short", detail="knight"),
    "gilgamesh": W("#eabf51", "#bb3e42", "#c88b27", "#642632", "#f3c45c", "plate", "spikes", detail="golden_king"),
    "enkidu": W("#769d54", "#8f8754", "#f1eee8", "#343447", "#a7aec9", "robe", "long", detail="clay_robe"),
}

def aoko_variants():
    tex = RES / "textures/entity"
    fifth = replace(PLAYER_SKINS["aoko"], hair="#b44632", eyes="#46a9e8", top="#f5efe6", bottom="#314b69")
    player_skins.draw_skin(fifth).save(tex / "aoko_fifth.png")
    for name in ("aoko", "aoko_fifth"):
        with Image.open(tex / f"{name}.png") as source:
            crest = source.convert("RGBA")
        mask = Image.new("RGBA", crest.size)
        for u, v, _, _ in list(player_skins.faces((40, 16), (4, 12, 4)).values())[:4]:
            points = [(u + 2, v + 1), (u + 2, v + 4), (u + 1, v + 5), (u + 1, v + 9), (u + 2, v + 10)]
            ImageDraw.Draw(crest).line(points, fill="#67dffb")
            ImageDraw.Draw(mask).line(points, fill="#41b9ff")
        crest.save(tex / f"{name}_crest.png")
        mask.save(tex / f"{name}_crest_glowmask.png")


def karna_variants():
    unarmored = replace(PLAYER_SKINS["karna"], silhouette="bare", top="#772b29", trim="#a84b36")
    player_skins.draw_skin(unarmored).save(RES / "textures/entity/karna_unarmored.png")


def mordred_variants():
    """Add a removable silver/red helmet on the outer layer of the player head."""
    with Image.open(RES / "textures/entity/mordred.png") as source:
        helmet = source.convert("RGBA")
    draw = ImageDraw.Draw(helmet)
    draw.rectangle((32, 0, 63, 15), fill=(0, 0, 0, 0))
    for face in ("front", "back", "left", "right", "top"):
        u, v, w, h = player_skins.faces((32, 0), (8, 8, 8))[face]
        draw.rectangle((u, v, u + w - 1, v + h - 1), fill="#a9a9b1")
        draw.line((u, v + 1, u + w - 1, v + 1), fill="#d8d5dc")
        if face != "top":
            draw.line((u, v + 6, u + w - 1, v + 6), fill="#75747e")
    u, v, _, _ = player_skins.faces((32, 0), (8, 8, 8))["front"]
    draw.line((u + 3, v, u + 3, v + 7), fill="#b03441")
    draw.line((u + 4, v, u + 4, v + 7), fill="#b03441")
    draw.line((u + 1, v + 3, u + 2, v + 4), fill="#34313b")
    draw.line((u + 5, v + 4, u + 6, v + 3), fill="#34313b")
    helmet.save(RES / "textures/entity/mordred_helmet.png")


if __name__ == "__main__":
    for character in sys.argv[1:] or sorted(WARDROBES.keys() | SPECIALIZED.keys()):
        if character in SPECIALIZED:
            SPECIALIZED[character]()
        else:
            wardrobe_model(character, WARDROBES[character])
        if character in PLAYER_SKINS:
            player_skins.use_player_rig(RES, character, PLAYER_SKINS[character])
        if character == "aoko":
            aoko_variants()
        if character == "karna":
            karna_variants()
        if character == "mordred":
            mordred_variants()
        if character in ANIMATION_SOURCE:
            animation = RES / f"animations/entity/{character}.animation.json"
            if not animation.exists():
                source = ANIMATION_SOURCE[character]
                animation.write_text((RES / f"animations/entity/{source}.animation.json").read_text(encoding="utf-8"), encoding="utf-8")
        if character in CLIP_ALIASES:
            animation = RES / f"animations/entity/{character}.animation.json"
            clips = json.loads(animation.read_text(encoding="utf-8"))
            for alias, source in CLIP_ALIASES[character].items():
                clips["animations"][alias] = clips["animations"][source]
            animation.write_text(json.dumps(clips, indent=2) + "\n", encoding="utf-8")
        update_animation(character)
