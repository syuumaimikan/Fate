# Fate/Grail War Mod - Reference Images

This directory contains reference images for all 58 Heroic Spirits implemented in the mod. These images are used for modeling, texturing, and animating the servants to match their official Fate series appearances.

## Sources
- **TYPE-MOON Wiki** (typemoon.fandom.com) - Official character profiles, artwork
- **Fate/Grand Order Wiki** (fategrandorder.fandom.com) - Ascension art, battle sprites, skill icons, NP animations
- **Official Type-Moon Artbooks** - Character materials, concept art
- **Fandom Wiki Pages** - Supplementary artwork

## Directory Structure

```
reference-images/
├── by-servant/
│   ├── arthur/          # Artoria Pendragon (Saber)
│   ├── emiya/           # Emiya (Archer)
│   ├── cu_chulainn/     # Cu Chulainn (Lancer)
│   ├── medusa/          # Medusa (Rider)
│   ├── medea/           # Medea (Caster)
│   ├── kojiro/          # Sasaki Kojiro (Assassin)
│   ├── hassan/          # Hassan-i-Sabbah (Assassin)
│   ├── heracles/        # Heracles (Berserker)
│   ├── gilgamesh/       # Gilgamesh (Archer)
│   ├── angra_mainyu/    # Angra Mainyu (Avenger)
│   ├── enkidu/          # Enkidu (Lancer)
│   ├── richard/         # Richard I (Saber)
│   ├── alcides/         # Alcides (Archer)
│   ├── hippolyta/       # Hippolyta (Rider)
│   ├── dumas/           # Alexandre Dumas (Caster)
│   ├── assassin_alamut/ # Assassin of the Alamut
│   ├── jack/            # Jack the Ripper (Berserker)
│   ├── pale_rider/      # Pale Rider (Rider)
│   ├── prelati/         # Prelati (Caster)
│   ├── hassan_true/     # True Hassan (Assassin)
│   ├── humbaba/         # Humbaba (Berserker)
│   ├── watcher/         # Watcher (Assassin)
│   ├── artoria_alter/   # Artoria Pendragon Alter (Salter)
│   ├── lancelot_berserker/ # Lancelot (Berserker)
│   ├── diarmuid/        # Diarmuid Ua Duibhne (Lancer)
│   ├── iskandar/        # Iskandar (Rider)
│   ├── gilles/          # Gilles de Rais (Caster)
│   ├── kirei_assassin/  # Kirei Kotomine (Assassin)
│   ├── lancelot_saber/  # Lancelot (Saber)
│   ├── emiya_assassin/  # Emiya (Assassin)
│   ├── sakura_alter/    # Sakura Matou Alter
│   ├── taiga/           # Taiga Fujimura (Lancer)
│   ├── zouken/          # Zouken Matou (Caster)
│   ├── shinji/          # Shinji Matou (Assassin)
│   ├── nero/            # Nero Claudius (Saber)
│   ├── tamamo/          # Tamamo-no-Mae (Caster)
│   ├── altera/          # Altera/Sephyr (Saber)
│   ├── gawain/          # Gawain (Saber)
│   ├── robin_hood/      # Robin Hood (Archer)
│   ├── mordred/         # Mordred (Saber)
│   ├── jeanne/          # Jeanne d'Arc (Ruler)
│   ├── siegfried/       # Siegfried (Saber)
│   ├── karna/           # Karna (Lancer)
│   ├── vlad_apocrypha/  # Vlad III (Lancer)
│   ├── achilles/        # Achilles (Rider)
│   ├── astolfo/         # Astolfo (Rider)
│   ├── fran/            # Frankenstein (Berserker)
│   ├── semiramis/       # Semiramis (Assassin)
│   ├── mash/            # Mash Kyrielight (Shielder)
│   ├── orion/           # Orion (Archer)
│   ├── arcueid/         # Arcueid Brunestud (Berserker)
│   ├── shiki_tohno/     # Shiki Tohno (Assassin)
│   ├── shiki_ryougi/    # Shiki Ryougi (Assassin)
│   ├── aoko/            # Aoko Aozaki (Caster)
│   └── ciel/            # Ciel (Executor)
│
└── by-type/
    ├── character/       # All character portraits
    ├── ascension/       # All ascension artwork
    ├── skills/          # All skill/NP icons
    ├── noble-phantasm/  # All NP references
    ├── battle-sprites/  # All battle sprites
    └── class-cards/     # All class cards
```

## Per-Servant Structure

Each servant folder contains:
- `character/` - 3-5 high-quality official artwork (front, side, full body, battle pose)
- `ascension/` - FGO ascension 1-4 artwork (critical for modeling progression)
- `skills/` - 3 skill icons + NP icon
- `noble-phantasm/` - NP animation frames, card art, effect references
- `battle-sprites/` - FGO battle sprite sheets (idle, attack, skill, NP, damaged, victory)
- `class-card/` - FGO class card artwork
- `palette.txt` - Hex color codes for armor, hair, eyes, weapons, effects

## Usage

These references are used for:
1. **Blockbench modeling** - Creating accurate 3D models matching official designs
2. **Texture creation** - UV mapping and painting textures from references
3. **Animation reference** - Matching attack timings, poses, effect triggers
4. **VFX color matching** - Particle effects matching official color schemes

## Legal Notice

All images are copyrighted by TYPE-MOON and respective artists. These references are for development purposes only within this mod project. Do not redistribute.

## Generation

Run the reference gathering workflow:
```bash
# Via workflow system (automated search + download)
```

Last updated: 2026-12-10