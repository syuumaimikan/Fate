# Phase 2 — Fate/strange Fake roster (design)

Same IP rules as stay night: the Grail War *systems* are reproduced; every Servant is a figure of myth, legend or
history with an original look, original NP names and original lines. No Fate-original characters, no Masters.
Gilgamesh (already in) is shared with this war.

| id | Class | Hero | Look (original) | Signature |
|---|---|---|---|---|
| `enkidu` | Lancer | Enkidu — the clay-born wild man | clay-tan skin with glowing kiln cracks, olive mane, fur & reed wraps, horned crown | earth spears, wild beasts, NP **Primordial Clay** (始原の粘土): the ground turns to clay, a forest of spears rises and fuses into one great lance |
| `richard` | Saber | Richard I, the Lionheart | red surcoat with three gold lions, mail, crowned helm | troubadour song buffs, NP **Charge at Jaffa** (ヤッファの突撃): spectral knights charge with him; NP2 **The Gifted Sword** (贈られし聖剣): the hurled blade |
| `alcides` | Archer | Alcides — the hero before his name | dark bronze, black Nemean pelt hood, crimson wraps, great bow | hydra-venom arrows, Stymphalian rain, NP **Venom of Lerna** (レルネーの毒): nine serpent bolts hunt their prey |
| `hippolyta` | Rider | Hippolyta, queen of the Amazons | Phrygian cap, zigzag-patterned trousers, bronze scale, crescent shield, golden girdle | horseback archery, NP **Girdle of the War God** (軍神の帯): Ares' power + spectral Amazon cavalry |
| `dumas` | Caster | Alexandre Dumas | 19th-c. frock coat, cravat, curls, giant quill & book | ink magic, the Dictionary feast, NP **All for One** (一人は皆のために): four phantom swordsmen |
| `assassin_alamut` | Assassin | The Nameless Devotee of Alamut | white hooded robes, red sash, veil, twin knives | stealth, garden illusion, NP **Eagle's Nest** (鷲の巣): vanish, then dive from the sky |
| `jack` | Berserker | The Whitechapel Phantom | faceless figure in greatcoat & top hat dissolving into fog | fog, knives from every side, NP **Fog of Whitechapel** (霧の都の殺人鬼) |
| `pale_rider` | Rider | The Pale Rider — the Fourth Horseman | shrouded rider fused with a pale spectral horse, Hades' shadow behind | plague aura, wither, NP **The Fourth Seal** (第四の封印): a pale wave of pestilence |

Shared tech added for this phase: `PhantomEntity` (translucent scripted summons — knights, Amazons, musketeers,
beasts), per-type model scale, mounted (horse-fused) models.

Systems: **False Grail War** — a Counterfeit Grail Shard lets the summoning circle answer *without* a catalyst,
calling a random Strange Fake hero ("False" contract), and rogue False Servants roam the world.

## False Grail War — implemented

- **Counterfeit Grail Shard** (`counterfeit_grail_shard`, 偽りの聖杯の欠片): crafted from a Grail Fragment ringed with
  gold nuggets and redstone, or dropped by False Servants. Placed in a summoning circle in place of a catalyst, the
  ritual turns red-gold, the circle cracks, and a random Strange Fake hero not already bound answers.
- **False contract**: a hero called by the shard is flagged `F_FALSE` (saved, carried through the snapshot): +12%
  damage, flakes of red-gold gilt drift off it, and the contract message notes the counterfeit light.
- **False Servants**: every rogue of a Strange Fake type spawns as a False Servant — a red-gold gate circle and ground
  crack mark its arrival, its boss bar reads "False <Class>", and on defeat it drops 1–2 Counterfeit Grail Shards on
  top of the usual rogue loot. Hunting False Servants is how the false war feeds itself.
