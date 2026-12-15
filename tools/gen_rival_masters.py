"""Original classic-layout skins for the rival Masters who walk the night with their Servants."""
from dataclasses import dataclass
from pathlib import Path

from PIL import Image

from player_skins import draw_skin

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/grailwar/textures/entity/rival_master"


@dataclass(frozen=True)
class Look:
    hair: str
    eyes: str
    top: str
    bottom: str
    trim: str
    silhouette: str
    hair_style: str
    detail: str = ""
    skin: str = "#f2d8c6"


LOOKS = {
    # the Tohsaka heiress: black twin tails, a red sweater, a black skirt and black stockings
    "rin": Look("#2b2327", "#4f86c6", "#b8283a", "#1f1e26", "#ecebe6", "suit", "tail"),
    # the Einzbern girl: long silver hair, red eyes, a purple winter coat edged in white
    "illya": Look("#ece9f0", "#c8283c", "#6b4f86", "#584370", "#f2eef6", "coat", "long", "", "#f6e6e0"),
    # the priest: a black cassock with gold edging and the cross at his chest
    "kirei": Look("#3a2a24", "#4a3430", "#26232c", "#1e1c24", "#c8b07a", "coat", "short", "cross", "#e2c2a8"),
    # the Matou daughter: long violet hair, the school's white blouse with its red ribbon, a brown skirt
    "sakura": Look("#5d4a80", "#7c5ca8", "#ece6dc", "#5a3a36", "#c83048", "suit", "long", "tie"),
    # the young magus from the Clock Tower: dark hair to the shoulders, white shirt and a dark tie
    "waver": Look("#2c2a33", "#4d5d6a", "#e9e7e2", "#3b3631", "#2f3f6a", "suit", "bob", "tie"),
    # the quiet teacher: short black hair, glasses, a dark olive suit
    "kuzuki": Look("#25252a", "#3a3a40", "#434b3a", "#2e3428", "#b8b8a8", "suit", "short", "glasses", "#e6cdb8"),
    # the lord of the Clock Tower: swept-back blond hair, a long navy coat edged in pale gold
    "kayneth": Look("#d8c07a", "#5a7aa8", "#2c3a6a", "#24283a", "#d8d0b0", "coat", "short", "", "#f0d8c8"),
}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    sheet = Image.new("RGBA", (64 * len(LOOKS), 64))
    for i, (name, look) in enumerate(LOOKS.items()):
        skin = draw_skin(look)
        skin.save(OUT / f"{name}.png")
        sheet.paste(skin, (64 * i, 0))
    print(f"{len(LOOKS)} rival Masters drawn")
    # the Association's travelling broker: grey hair, spectacles, a long burgundy coat edged in brass
    broker = draw_skin(Look("#8c8a8e", "#5a4a3a", "#4a2a30", "#2a2628", "#c8a860", "coat", "short", "glasses", "#ecd2bc"))
    broker.save(OUT.parent / "magus_broker.png")
    return sheet


if __name__ == "__main__":
    main().resize((64 * len(LOOKS) * 4, 256), Image.NEAREST).save(Path(__file__).resolve().parents[1] / "build/rival_skins.png")
