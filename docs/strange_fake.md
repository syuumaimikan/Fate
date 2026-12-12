# Fate/strange Fake

## スノーフィールド郊外

砂漠・荒野に観測所と衝突跡が生成される。管理者は `/locate structure grailwar:snowfield_outpost` で検索でき、砂漠など見通しのよい場所で `/place structure grailwar:snowfield_outpost` を使える。観測標を素手で右クリックすると、ギルガメッシュとエルキドゥの撃ち合いが約9秒間再生される。エルキドゥの足元で茎や花が育ち、金の門から撃ち下ろす剣と地面から撃ち上げる剣が交差する。ギルガメッシュが門から乖離剣を取り出すと、エルキドゥも神造の槍となり、紅い風と金の槍が衝突する。衝突跡を構造物に含めているため、残響は何度でも再生できる。[剣の撃ち合い](https://www.youtube.com/watch?v=3-XHv9VEpMg) [宝具の衝突](https://www.youtube.com/watch?v=I-ypQw7v3_4&t=98s) [FGOのエルキドゥ宝具](https://www.youtube.com/watch?v=16m18zpP58M)

原作では、スノーフィールドの偽りの聖杯は冬木の聖杯を模造したもの。ギルガメッシュが乖離剣で放つ一撃と、神造の槍になったエルキドゥの宝具は、砂漠で衝突して地形に傷を残す。観測所、観測標、残響の再生は探索と観戦のためのMod独自の仕掛け。[公式世界観](https://fatesf-anime.com/world/)・[公式キャラクター紹介](https://fatesf-anime.com/character/)

偽りの聖杯の欠片で召喚できるのは、偽アーチャー、偽ランサー、偽ライダー、偽キャスター、偽アサシン、偽バーサーカーの6騎。リチャードは専用触媒で召喚できる。

外見とテクスチャは[キャラクターの外見](appearance.md)を参照。

## 通常戦闘での掛け合いと宝具迎撃

観測所の残響に加え、通常戦闘でもギルガメッシュとエルキドゥが対峙すると会話し、互いに向けた宝具が発動段階に達すると相殺される。リチャードとエルキドゥ、カルナとジークフリート、キャスター系では蒼崎青子と有珠などにも掛け合いがある。クー・フーリンがゲイ・ボルグを使うと、準備できたエミヤはロー・アイアスを張る。[『Fate/strange Fake』キャラクター紹介](https://fatesf-anime.com/character/)・[『Unlimited Blade Works』第18話公式あらすじ](https://www.fatestaynightusa.com/ubw/sp/story/18.html)

迎撃は射程・視線・チャージ・マナを満たす場合に試みる。相殺された宝具はダメージの発生前に終了する。対応する宝具の組み合わせと会話は、Minecraft 1.21.1を起動する `gradlew runAutotest -Ponly=duel -PautotestDir=build/duel-after` で確認できる。

ギルガメッシュの「王の財宝」は、開けた場所で一度に最大24本の武器を放つ。エルキドゥの「人よ、神を繋ぎとめよう」は、大地に植物と金の穂先が生え、本人が神造兵器へ変じた後、金の鎖を引いて弧を描く。着弾点にいる敵を鎖で足止めする。[エルキドゥの宝具](https://www.youtube.com/watch?v=16m18zpP58M) [FGOの効果](https://appmedia.jp/fategrandorder/560653)

フランソワ・プレラーティの「グランド・イリュージョン」は、傾いた塔や逆さの塔が空中を巡り、色とりどりの幻が落ちる。術中の敵は姿を暴かれ、移動と攻撃が弱まる。「幻影の奇襲」は四体の短命な使い魔が標的に向かう。[『Fate/strange Fake』公式の宝具解説](https://fate-strange-fake.com/character/?characterIdx=7) [『Fate/Grand Order』コラボレーションイベント](https://www.fate-go.jp/special/2026-f_s_f_collaboration/)

## 初期の設計メモ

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
