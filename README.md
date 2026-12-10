# Fate Mod - Heroic Spirit Summoning System

A comprehensive Fate series Minecraft mod featuring Holy Grail War mechanics, 60+ Servants, Master/Servant contracts, Noble Phantasms, and multiplayer war system.

## 📸 Screenshots

### Main Menu & Mod Load
![Main Menu](screenshots/main_menu.png)

### Servant Models Showcase
| Artoria Alter | EMIYA | Gilgamesh |
|:---:|:---:|:---:|
| ![Artoria Alter](screenshots/servant_artoria_alter.png) | ![EMIYA](screenshots/servant_emiya.png) | ![Gilgamesh](screenshots/servant_gilgamesh.png) |

| Cu Chulainn | Medusa | Heracles |
|:---:|:---:|:---:|
| ![Cu Chulainn](screenshots/servant_cu_chulainn.png) | ![Medusa](screenshots/servant_medusa.png) | ![Heracles](screenshots/servant_heracles.png) |

### Holy Grail War Gameplay
| War Phase | Grail Spawn | NP Clash |
|:---:|:---:|:---:|
| ![War Phase](screenshots/war_phase.png) | ![Grail Spawn](screenshots/grail_spawn.png) | ![NP Clash](screenshots/np_clash.png) |

### Master/Servant System
| Contract UI | Command Seals | Servant Summon |
|:---:|:---:|:---:|
| ![Contract](screenshots/contract_ui.png) | ![Command Seals](screenshots/command_seals.png) | ![Summon](screenshots/servant_summon.png) |

### Combat & VFX
| Attack Animation | Skill Effect | Noble Phantasm |
|:---:|:---:|:---:|
| ![Attack](screenshots/attack_anim.png) | ![Skill](screenshots/skill_effect.png) | ![NP](screenshots/noble_phantasm.png) |

> **Note**: Run the mod with `./gradlew runClient` to generate actual screenshots. Place them in the `screenshots/` folder with the filenames above.

## 🎯 Current Status (as of 2026-12-10)

### ✅ Latest Updates
- **All 60+ Servant Models Complete**: Every Servant now has a base Blockbench model with 20+ bone hierarchy
- **High-Quality Models & Textures for Major Servants**: Artoria Alter, EMIYA, Gilgamesh, Cu Chulainn, Medusa, Heracles (512x512 + glowmasks)
- **All 68 Sound Events Complete**: All sound files generated and registered in sounds.json (commit bcaae7d)
- **Clean Build**: Mod compiles successfully with no errors

### ✅ Completed Systems
- **Core Mod Framework**: NeoForge 1.20.x with GeckoLib animation support
- **Servant Entity System**: 60+ Servants with unique action states (attack1-3, skill1-4, NP)
- **Master Entity System**: 30+ Masters with Command Seals, mana management, Servant contracts
- **Holy Grail War Manager**: Multiplayer war phases (Waiting → Preparation → War → Finished)
- **Noble Phantasm System**: Cinematic NPs with charge/release, rank-based damage
- **NP Clash System**: Rank-based NP collision resolution (E to EX+), perfect clash mechanics
- **Servant Dialogue System**: Configurable triggers, conditions, weighted random selection
- **Combat Enhancements**: Critical hits, dodge/block callbacks, health threshold triggers
- **VFX System**: 26 particle effect types with color coding per servant class
- **Sound System**: 68 registered sound events (~70 .ogg files)
- **Structure Generation**: Holy Grail, Church, Castle structures (basic implementations exist; needs integration with GrailWarManager)

### 📊 Asset Audit Summary

#### 3D Models (Blockbench/GeckoLib)
| Status | Count | Details |
|--------|-------|---------|
| **High-Quality (512x512 + Glowmasks)** | 6 | **Artoria Alter** (Excalibur Morgan, ornate armor), **EMIYA** (Kanshou & Bakuya, circuits, UBW), **Gilgamesh** (Full gold armor, Crown, Ea, Enkidu chains, Gate portals), **Cu Chulainn** (Gae Bolg, rune tattoos), **Medusa** (Blindfold, nail guns, chains), **Heracles** (God Hand 12 lives, Axe-sword, Nemean Lion pelt) |
| **Complete with Textures** | 17 | Alcides, Arthur, Cu Chulainn, Dumas, Enkidu, Gilgamesh, Heracles, Hippolyta, Jack, Kojiro, Medea, Medusa, Pale Rider, Pegasus, Phantom (Amazon/Knight/Lion/Wraith), Richard, Spartoi |
| **Model Only (Base Texture)** | 37 | Aoko, Alteria, Angra Mainyu, Arcuid, Artoria, Artoria Alter, Astolfo, Ciel, Diarmuid, EMIYA, EMIYA Assassin, Fran, Gawain, Gilles, Hassan, Hassan True, Humbaba, Iskandar, Jeanne, Karna, Kirei Assassin, Lancelot (Berserker/Saber), Mash, Mordred, Nero, Orion, Phantom Swordsman, Prelati, Robin Hood, Sakura Alter, Semiramis, Shiki Ryougi, Shiki Tohno, Shinji, Siegfried, Taiga, Tamamo, Vlad Apocrypha, Watcher, Zouken |
| **Missing Entirely** | 0 | All 60+ Servants now have base models! |

#### Sound Assets (GWSounds.java - 68 events)
| Status | Count |
|--------|-------|
| **Files Exist** | **68 events** - All sound files present! |
| **Missing Files** | 0 |
| **Not in sounds.json** | 0 - All 68 events have entries in sounds.json |

#### VFX System
- **26 VfxKind enum values** covering all major effect types
- Color-coded per servant class (Saber=Blue, Archer=Red/Yellow, Lancer=Red/Blue, etc.)
- Particle textures: 23 base + 20 glowmasks (320x320 to 384x384)

#### Servant Classes Implemented
- **Base 7**: Saber, Archer, Lancer, Rider, Caster, Assassin, Berserker
- **Extra 3**: Shielder, Ruler, Executor

### 🏆 High-Quality Servant Details (512x512 + Glowmasks)

#### Artoria Alter (Salter) - Saber
- **Model**: Excalibur Morgan (detailed blade with gold veins), ornate silver/blue armor, ahoge, flowing cape, mana burst effect
- **Texture**: Blue/gold/white palette, metallic armor shading, Excalibur Morgan glowmask
- **Key Features**: Crown-less regal design, armored skirt, gauntlets, Excalibur Morgan NP

#### EMIYA (Archer) - Archer
- **Model**: Kanshou & Bakuya (married swords with distinct guards/handles), projection circuits on forearms, hooded red coat, UBW floating blades
- **Texture**: Red/black/white/gold palette, circuit glowmask, UBW blade glowmask, projection circle glow
- **Key Features**: Dual-wield married swords, Crane Wing stance, UBW Reality Marble blades

#### Gilgamesh (Archer) - Archer
- **Model**: Full golden armor set (pauldrons, chest, waist, greaves), ornate crown, Ea (Sword of Rupture - 3 rotating segments), Enkidu chains, Gate of Babylon portals (4), Sha Naqba Imuru eye
- **Texture**: Gold/crimson/white palette, pure gold armor glowmask, Ea tri-color rotation glow, Gate portal glow, all-seeing eye glow
- **Key Features**: Maximum regal design, 4 floating Gate portals, Ea with rotating segments, Enkidu chain bind

#### Cu Chulainn (Lancer) - Lancer
- **Model**: Gae Bolg (cursed spear with red curse), blue bodysuit, gold bracers/greaves, spiky blue hair, earrings
- **Texture**: Blue/red/gold palette, rune tattoo glowmask (chest, arms, back, legs), Gae Bolg curse glow, fierce orange eyes
- **Key Features**: Rune-covered body, Protection from Arrows stance, Gae Bolg thrown NP

#### Medusa (Rider) - Rider
- **Model**: Blindfold (mystic eyes), dual nail guns with chains, long straight purple hair with snake accents, silver bracers/greaves
- **Texture**: Purple/black/gold/silver palette, mystic eye glow through blindfold, nail gun/chains glow, back magic circle glow
- **Key Features**: Blood Fort Andromeda, Bellerophon reins, petrifying mystic eyes

#### Heracles (Berserker) - Berserker
- **Model**: Massive build (wider), God Hand (12 life counter on chest), massive axe-sword (stone/axe hybrid), Nemean Lion pelt (shoulder + back), broken chains on arms
- **Texture**: Red/black/gold/bronze palette, God Hand lives glow, axe-sword gold veins, chain breaking glow, madness red eyes
- **Key Features**: Nine Lives multi-hit, God Hand resurrection, Axe-sword shockwaves

## 🎨 Asset Pipeline Standards (Planned)

### 3D Model Standards (Blockbench)
```
Target Poly Counts:
├── Humanoid Servants: 1,500-3,000 triangles
├── Large Servants (Heracles, Humbaba): 3,000-5,000 triangles
├── Mounts (Pegasus): 2,000-4,000 triangles
└── Weapons/Accessories: 200-800 triangles each

Bone Hierarchy (GeckoLib):
root
├── hips
│   ├── thigh_L / thigh_R
│   │   ├── leg_L / leg_R
│   │   │   └── foot_L / foot_R
├── spine
│   ├── chest
│   │   ├── shoulder_L / shoulder_R
│   │   │   ├── arm_L / arm_R
│   │   │   │   └── hand_L / hand_R
│   │   │   │       └── fingers
│   │   └── neck
│   │       └── head
└── weapon bones (parented to hand_R)
```

**UV Standards**: 512x512 base, 1024x1024 for NP effects, 4px padding, mirrored halves
**Texture Resolution**: 512x512 standard, 1024x1024 for major NPs
**PBR Maps**: Albedo, Normal, Roughness, Emissive (for NP glows/circuits)
**Animations Required**: idle, walk, run, attack1-3, skill1-4, NP, hurt, death, materialize, dematerialize

### Texture Style Guide (Fate Anime Aesthetic)
- **Cel-shaded** with subtle gradients (3-tone: base/shadow/highlight)
- **Line work**: 2px equivalent at 512px
- **Class Palettes**:
  - Saber: Blue/Gold/White
  - Archer: Red/Black/Gold
  - Lancer: Red/Blue/Silver
  - Rider: Purple/Pink/Gold
  - Caster: Purple/Blue/Gold
  - Assassin: Dark Blue/Gray/Red
  - Berserker: Red/Black/Orange
  - Shielder: Blue/White/Silver
  - Ruler: Gold/White/Blue
  - Executor: Red/Black/White

### Sound Design Specification
- **Format**: 48kHz/24-bit WAV source → 44.1kHz OGG Vorbis for game
- **Categories**:
  - Combat: swing, hit, clash, thrust, sheath
  - Magic: cast, bolt, laser, teleport, shatter, rune
  - NP: charge, release, beam, holy, rupture
  - UI: seal, chant, menu, notifications
  - Ambient: wind, thunder, gallop, lute, war horn
- **Loudness**: -16 LUFS (SFX), -14 LUFS (music)
- **Dynamic Layering**: Base + class variant per servant

### Music Composition Guide
- **Format**: OGG Vorbis, 44.1kHz, stereo
- **Required Tracks**:
  - Main Menu (2-3 min loop)
  - Peaceful/Exploration (3-4 min loop)
  - Battle - per class variant (2-3 min loop, 2 intensity layers)
  - NP Activation - per major servant (30-60s cinematic)
  - Victory/Defeat (15-30s)
  - Grail War Phase transitions (5-10s stingers)
- **Leitmotif System**: 5-10s motif per major Servant (Gilgamesh, Artoria, EMIYA, Cu Chulainn, Medusa, Medea, Iskandar, etc.)

### VFX/Particle Standards
- **Atlas**: 512x512 with 32x32 cells = 256 particles
- **Categories**: Magic, Combat, Elemental, UI, Servant-specific
- **Performance Budget**: Max 100 particles per effect, LOD at distance

## 📁 Resource Pack Structure
```
assets/grailwar/
├── animations/entity/*.animation.json (27 files)
├── blockstates/summoning_circle.json
├── geo/entity/*.geo.json (30 files)
├── lang/en_us.json, ja_jp.json
├── models/block/summoning_circle.json
├── models/item/*.json (40+ catalyst/spawn egg files)
├── sounds.json
├── sounds/ (subdirs: blade/, combat/, earth/, gate/, impact/, magic/, music/, np/, seal/, servant/, spear/, summon/, war/, wind/)
├── textures/block/summoning_circle.png
├── textures/entity/*.png (23 base + 20 glowmasks)
├── textures/gui/screen_crack.png, seal_0-2.png, seal_base.png
└── textures/item/*.png (catalyst icons)
```

## 🔧 Development Commands

### Build
```bash
./gradlew build
```

### Run Client
```bash
./gradlew runClient
```

### Run Server
```bash
./gradlew runServer
```

### Generate Sounds (Procedural)
```bash
python tools/gen_sounds.py
```

### Blockbench Model Editing
1. Open `.bbmodel` files in Blockbench
2. Export as GeoJSON to `src/main/resources/assets/grailwar/geo/entity/`
3. Export animations to `src/main/resources/assets/grailwar/animations/entity/`

## 🎮 Gameplay Features

### Holy Grail War
- 7 Masters per war (configurable)
- Phases: Waiting → Preparation → War → Finished
- Win condition: Claim the Holy Grail
- Rogue Servant encounters and contracting
- Multiple Servant contracts per Master
- Command Seal system (3 seals, regeneration over time)

### Combat System
- Action state machine per Servant
- Critical hit cinematics
- Dodge/block mechanics
- Health threshold dialogue triggers
- NP clash/cancellation system

### Master/Servant Contract
- Catalyst-based summoning
- Command Seal usage (heal, empower, teleport, NP force)
- Servant materialization/dematerialization
- Possession system (Master rides Servant)
- Mana/NP gauge management

## 📋 TODO / Known Issues

### High Priority
- [x] Create Blockbench models for all 60+ Servants ✅
- [x] **Generate missing sound files** - All 68 sound events now have .ogg files! ✅
- [x] **Add sounds.json entries** - All 68 events have entries in sounds.json! ✅
- [ ] Add textures for 42 Servants needing them
- [ ] Fix structure generation API compatibility
- [ ] Implement NP clash visual/audio feedback

### Medium Priority
- [ ] Create Blockbench template with standard bone hierarchy
- [ ] Design particle texture atlas (512x512)
- [ ] Compose leitmotifs for 15+ major Servants
- [ ] Create Battle music tracks (7 class variants × 2 layers)
- [ ] Add PBR normal/roughness/emissive maps
- [ ] Implement adaptive music system

### Low Priority
- [ ] Add more Servant-specific dialogue lines
- [ ] Create custom catalyst models
- [ ] Design Holy Grail War HUD/UI
- [ ] Add configuration GUI for dialogue system
- [ ] Implement Servant skin variants (ascension stages)

## 🤝 Contributing

1. Fork the repository
2. Create Blockbench models following the standards above
3. Export as `.geo.json` and `.animation.json`
4. Create textures at 512x512 following class palette
5. Submit PR with model + texture + animations

## 📄 License

MIT License - See LICENSE file for details

## 🙏 Credits

- **Fate Series**: TYPE-MOON
- **Minecraft Modding**: NeoForge Team, GeckoLib
- **Procedural Audio**: Custom Python synthesis tools
- **Asset Pipeline**: Blockbench, custom workflows

---

*Last Updated: 2026-12-10 | Mod Version: 1.0.0-dev | Minecraft: 1.20.x | NeoForge: 21.1.x*

> **Note**: The sound system is now complete with all 68 events having .ogg files and sounds.json entries. Structure generation requires integration with GrailWarManager (see TODO).