"""Writes en_us.json and ja_jp.json. All names, chants and lines here are original text for this mod;
heroes and weapons are named after their public-domain legends.

Run: python tools/gen_lang.py
"""
import json
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "grailwar", "lang")
EN, JA = {}, {}


def t(key, en, ja):
    EN[key] = en
    JA[key] = ja


# ------------------------------------------------------------------ general
t("itemGroup.grailwar", "Grail War: Heroic Spirits", "聖杯戦争：英霊召喚")
t("key.categories.grailwar", "Grail War", "聖杯戦争")
t("fml.menu.mods.info.description.grailwar",
  "Summon legendary Heroic Spirits, bind them with Command Seals, and unleash their Noble Phantasms.",
  "伝説の英霊を召喚し、聖約紋で従え、宝具を解き放て。")
t("entity.grailwar.phantom", "Heroic Phantom", "英霊の幻影")

# ------------------------------------------------------------------ status effects
t("effect.grailwar.thorn_curse", "Curse of the Thorned Spear", "棘槍の呪い")
t("effect.grailwar.petrified", "Petrification", "石化")
t("effect.grailwar.bound", "Bound", "拘束")
t("effect.grailwar.empowered", "Empowered", "高揚")

# ------------------------------------------------------------------ death messages (%1$s = the fallen, %2$s = the Servant, %3$s = weapon)
for mid, (en, ja, en_i, ja_i) in {
    "servant": ("%1$s was cut down by %2$s", "%1$sは%2$sに斬り伏せられた",
                "%1$s was cut down by %2$s wielding %3$s", "%1$sは%3$sを振るう%2$sに斬り伏せられた"),
    "noble_phantasm": ("%1$s was erased by the Noble Phantasm of %2$s", "%1$sは%2$sの宝具に消し飛ばされた",
                       "%1$s was erased by %2$s's %3$s", "%1$sは%2$sの%3$sに消し飛ばされた"),
    "magecraft": ("%1$s fell to the magecraft of %2$s", "%1$sは%2$sの魔術に倒れた",
                  "%1$s fell to the magecraft of %2$s and %3$s", "%1$sは%2$sの%3$sによる魔術に倒れた"),
}.items():
    t(f"death.attack.grailwar.{mid}", en, ja)
    t(f"death.attack.grailwar.{mid}.player", en, ja)
    t(f"death.attack.grailwar.{mid}.item", en_i, ja_i)
t("death.attack.grailwar.curse", "%1$s succumbed to a curse", "%1$sは呪いに蝕まれて息絶えた")
t("death.attack.grailwar.curse.player", "%1$s succumbed to a curse laid by %2$s", "%1$sは%2$sの呪いに蝕まれて息絶えた")
t("death.attack.grailwar.curse.item", "%1$s succumbed to a curse laid by %2$s with %3$s", "%1$sは%2$sが%3$sで刻んだ呪いに蝕まれて息絶えた")

# ------------------------------------------------------------------ settings screen (Mods -> Grail War -> Config)
t("grailwar.configuration.title", "Grail War Settings", "聖杯戦争の設定")
t("grailwar.configuration.section.grailwar.server.toml", "World Rules (Server)", "ワールドのルール（サーバー）")
t("grailwar.configuration.section.grailwar.server.toml.title", "Grail War - World Rules", "聖杯戦争 - ワールドのルール")
t("grailwar.configuration.section.grailwar.client.toml", "Screen Effects (Client)", "画面演出（クライアント）")
t("grailwar.configuration.section.grailwar.client.toml.title", "Grail War - Screen Effects", "聖杯戦争 - 画面演出")
for key, (en, ja, en_tip, ja_tip) in {
    "terrainDestruction": ("Noble Phantasm Terrain Destruction", "宝具による地形破壊",
        "Let Noble Phantasms blast craters and trenches into the terrain. Blocks with contents and very hard blocks are never touched; mobGriefing and claim mods can still forbid it.",
        "宝具が地面にクレーターや溝を穿つ。中身のあるブロックや非常に硬いブロックは壊さない。mobGriefingや保護系Modでも禁止できる。"),
    "terrainScale": ("Crater Size", "クレーターの大きさ",
        "Size multiplier for craters and trenches.",
        "クレーターと溝の大きさの倍率。"),
    "terrainRegrowSeconds": ("Terrain Regrowth (seconds, 0 = never)", "地形の復元（秒、0で復元しない）",
        "0 keeps blasted terrain the way a battle left it, for good. Any other number is how many seconds pass before it grows back, bottom layer first.",
        "0なら壊れた地形はずっとそのまま残る。1以上にすると、その秒数のあと下の層から元に戻る。"),
    "terrainScorch": ("Scorched Ground", "焦土の縁",
        "Leave scorched, molten, frozen or shadowed ground around craters.",
        "クレーターの周りを焦土・溶岩・氷・影の地面に変える。"),
    "terrainMaxBlocks": ("Blocks per Blast", "1回の破壊ブロック数",
        "Most blocks a single blast may remove.",
        "1回の宝具で壊せるブロックの上限。"),
    "blockDebris": ("Flying Block Debris", "ブロックの破片",
        "Show flying chunks of the real blocks when a Noble Phantasm blasts the terrain.",
        "宝具が地形を壊したとき、実際のブロックの破片が飛び散る様子を表示する。"),
    "servantDamageVsPlayers": ("Servant Damage vs Players", "プレイヤーへのサーヴァントのダメージ",
                               "Damage multiplier for servant attacks against players.", "サーヴァントの攻撃がプレイヤーに与えるダメージの倍率。"),
    "rogueHealthMultiplier": ("Rogue Servant Health", "はぐれサーヴァントの体力",
                              "Health multiplier for rogue (hostile) servants.", "はぐれ（敵対）サーヴァントの体力の倍率。"),
    "commandSealRegenTicks": ("Command Seal Regeneration (ticks)", "聖約紋の再生時間（tick）",
                              "Ticks for one Command Seal to regenerate (24000 = one Minecraft day). 0 disables regeneration.",
                              "聖約紋が一画再生するまでのtick数（24000 = マインクラフトの1日）。0で再生しない。"),
    "servantRespawnTicks": ("Servant Re-materialization (ticks)", "サーヴァントの再現界時間（tick）",
                            "Ticks before a fallen servant can re-materialize.", "倒れたサーヴァントが再び現界できるまでのtick数。"),
    "rogueSpawnChance": ("Rogue Servant Appearance Chance", "はぐれサーヴァントの出現確率",
                         "Chance per night-minute that a rogue servant appears near a Master (0 disables).",
                         "夜の間、1分ごとにマスターの近くにはぐれサーヴァントが現れる確率（0で出現しない）。"),
    "cinematicBars": ("Cinematic Bars", "シネマティックバー",
                      "Show cinematic letterbox bars during Noble Phantasms.", "宝具の発動中に映画のような上下の黒帯を表示する。"),
    "screenShake": ("Screen Shake", "画面の揺れ", "Camera shake intensity multiplier.", "カメラの揺れの強さの倍率。"),
    "flashIntensity": ("Screen Flash", "画面の閃光", "Screen flash intensity multiplier.", "画面の閃光の強さの倍率。"),
    "phantasmGrading": ("Noble Phantasm Sky and Grading", "宝具の空と色調",
                        "Recolor the sky and apply full-screen color grading, radial blur and chromatic aberration during Noble Phantasms.",
                        "宝具の発動中に空の色を変え、画面全体の色調補正・放射ブラー・色収差をかける。"),
    "impactFrames": ("Impact Frames", "インパクトフレーム",
                     "Show brief high-contrast ink frames when a Noble Phantasm lands (at most two flashes per second).",
                     "宝具の着弾時に一瞬だけ高コントラストのインク調の画面を表示する（明滅は1秒に2回まで）。"),
    "npCutIns": ("Noble Phantasm Cut-Ins", "宝具カットイン",
                 "Slide the servant across a coloured band when a Noble Phantasm begins, like a cut-in.",
                 "宝具の発動時に、色の帯の中をサーヴァントが横切るカットインを表示する。"),
}.items():
    t(f"grailwar.configuration.{key}", en, ja)
    t(f"grailwar.configuration.{key}.tooltip", en_tip, ja_tip)
t("key.grailwar.np", "Order: Noble Phantasm", "指示：宝具解放")
t("key.grailwar.attack", "Order: Attack Target", "指示：標的を攻撃")
t("key.grailwar.stance", "Cycle Servant Stance", "サーヴァントの方針切替")
t("key.grailwar.spirit", "Toggle Spirit Form", "霊体化／実体化")
t("key.grailwar.seals", "Covenant Seals", "聖約紋")
t("key.grailwar.possess", "Possess Servant", "英霊憑依")
for i in (1, 2, 3):
    t(f"key.grailwar.skill{i}", f"Order: Skill {i}", f"指示：スキル{i}")

# ------------------------------------------------------------------ blocks / items / entities
t("block.grailwar.summoning_circle", "Summoning Circle", "召喚陣")

t("item.grailwar.mercury_chalk", "Mercury Chalk", "水銀のチョーク")
t("item.grailwar.mercury_chalk.desc", "Use on solid floor to draw a summoning circle.", "床に使うと召喚陣を描く。")
t("item.grailwar.spirit_origin", "Spirit Remnant", "英霊の残滓")
t("item.grailwar.grail_fragment", "Grail Fragment", "聖杯の欠片")
t("item.grailwar.grail_fragment.desc", "Still warm with the wishes of the fallen.", "斃れた者たちの願いが、まだ温もりとして残っている。")
t("item.grailwar.counterfeit_grail_shard", "Counterfeit Grail Shard", "偽りの聖杯の欠片")
t("item.grailwar.counterfeit_grail_shard.desc", "Gilt over something red. Place it in a summoning circle: a hero of the false war will answer, chosen by no one.",
  "赤い何かの上に施された金箔。召喚陣に置けば、偽りの戦争の英霊が応える――誰が選んだわけでもなく。")
t("item.grailwar.holy_grail", "Holy Grail", "聖杯")
t("item.grailwar.holy_grail.desc", "It will grant one wish to whoever holds it.", "手にした者の願いを、ひとつだけ叶える。")
t("item.grailwar.master_grimoire", "Master's Grimoire", "マスターの魔導書")
t("item.grailwar.master_grimoire.desc", "Records your Servant, your seals and your prana.", "契約したサーヴァント、聖約紋、魔力を記す書。")
t("item.grailwar.seal_ink", "Seal Ink", "聖約のインク")
t("item.grailwar.seal_ink.desc", "Restores one Covenant Seal.", "聖約紋をひとつ回復する。")

CATALYSTS = {
    "arthur": ("Scabbard Fragment", "黄金の鞘の欠片",
               "A sliver of gold that once sheathed a king's blade.", "かつて王の剣を納めた黄金の、ひとかけら。"),
    "cu_chulainn": ("Barbed Bone Tip", "棘骨の穂先",
                    "Carved from the bone of a sea beast. It still thirsts.", "海獣の骨から削り出された穂先。今なお血を求めている。"),
    "gilgamesh": ("Shed Serpent Skin", "蛇の抜け殻",
                  "Left behind by the serpent that stole the herb of youth.", "若返りの草を盗んだ蛇が、残していった殻。"),
    "medusa": ("Bronze Mirror Shard", "青銅鏡の破片",
               "The polished edge of a shield that once reflected a gorgon.", "かつてゴルゴンを映した、磨かれた盾の縁。"),
    "medea": ("Golden Fleece Tuft", "金羊毛の房",
              "A curl of the fleece a princess betrayed her homeland for.", "王女が故郷を裏切ってまで手にした羊毛の、ひと房。"),
    "kojiro": ("Swallow Feather", "燕の羽根",
               "Cut cleanly in mid-flight, by a blade no one saw.", "誰にも見えぬ一太刀で、宙にて断たれた羽根。"),
    "heracles": ("Lion Claw", "獅子の爪",
                 "From the beast of Nemea, whose hide no blade could pierce.", "いかなる刃も通さなかったネメアの獣の爪。"),
    "enkidu": ("Tablet of Moist Clay", "湿り気の残る粘土板",
               "Shaped from the riverbank clay the gods once kneaded into a wild man.", "神々がかつて野人を捏ね上げた、川辺の粘土で作られた板。"),
    "richard": ("Lion-Stamped Seal", "獅子の印章",
                "A king's wax seal, three lions pressed into it. It smells of the sea and of incense.", "三頭の獅子が刻まれた王の封蝋。潮と乳香の匂いがする。"),
    "alcides": ("Blackened Arrowhead", "黒ずんだ鏃",
                "Bronze gone dark and pitted, as if eaten by something. Do not touch the point.", "何かに蝕まれたように黒く朽ちた青銅。切っ先には触れるな。"),
    "hippolyta": ("Girdle Buckle", "帯の留め金",
                  "A red-gold buckle, warm to the touch, stamped with a spear and a crescent shield.", "赤みを帯びた黄金の留め金。触れると温かく、槍と三日月の盾が刻まれている。"),
    "dumas": ("Ink-Stained Quill", "インクに染まった羽根ペン",
              "A goose quill, the nib worn down by a hundred thousand pages. It still itches to write.", "十万の頁に擦り減った鵞ペン。今なお書きたくてうずうずしている。"),
    "assassin_alamut": ("Eagle Feather of Alamut", "アラムートの鷲の羽根",
                        "A white feather bound with a strip of red cloth, found in the ruins of a mountain fortress.", "赤い布切れを巻いた白い羽根。山上の城塞の廃墟で見つかった。"),
    "jack": ("Fogged Scalpel", "霧に曇ったメス",
             "A surgeon's blade from a London long gone. Its edge never quite dries.", "遠い昔のロンドンの外科用メス。その刃はいつまでも乾ききらない。"),
    "pale_rider": ("Pale Horseshoe", "蒼白の蹄鉄",
                   "Cold as a grave even in summer. Grass withers where it is laid down.", "真夏でも墓石のように冷たい。置いた場所の草が枯れていく。"),
}
for sid, (en, ja, den, dja) in CATALYSTS.items():
    t(f"item.grailwar.catalyst_{sid}", en, ja)
    t(f"item.grailwar.catalyst_{sid}.desc", den, dja)
t("grailwar.tip.catalyst_class", "Resonates with: %s", "呼応するクラス：%s")
t("grailwar.tip.catalyst_use", "Place it in a summoning circle to call this hero.", "召喚陣に置くと、この英霊を呼び寄せる。")

for item, en, ja in (("gate_sword", "Treasury Sword", "宝物庫の剣"), ("gate_spear", "Treasury Spear", "宝物庫の槍"),
                     ("gate_axe", "Treasury Axe", "宝物庫の斧"), ("gate_greatsword", "Treasury Greatsword", "宝物庫の大剣"),
                     ("gate_dagger", "Treasury Dagger", "宝物庫の短剣"), ("crimson_spear", "Crimson Spear", "紅の呪槍")):
    t(f"item.grailwar.{item}", en, ja)

# ------------------------------------------------------------------ classes / stances / params
for cid, en, ja in (("saber", "Saber", "セイバー"), ("archer", "Archer", "アーチャー"), ("lancer", "Lancer", "ランサー"),
                    ("rider", "Rider", "ライダー"), ("caster", "Caster", "キャスター"), ("assassin", "Assassin", "アサシン"),
                    ("berserker", "Berserker", "バーサーカー")):
    t(f"grailwar.class.{cid}", en, ja)
for sid, en, ja in (("guard", "Guard", "護衛"), ("aggressive", "Aggressive", "攻勢"), ("hold", "Hold Position", "待機"),
                    ("passive", "Passive", "不戦")):
    t(f"grailwar.stance.{sid}", en, ja)
for pid, en, ja in (("str", "Strength", "筋力"), ("end", "Endurance", "耐久"), ("agi", "Agility", "敏捷"),
                    ("mana", "Mana", "魔力"), ("luck", "Luck", "幸運"), ("np", "Noble Phantasm", "宝具")):
    t(f"grailwar.param.{pid}", en, ja)

# ------------------------------------------------------------------ servants
SERVANTS = {
    "arthur": ("Arthur Pendragon", "アーサー・ペンドラゴン", "King of the Round Table", "円卓の王"),
    "cu_chulainn": ("Cú Chulainn", "クー・フーリン", "Hound of Ulster", "アルスターの猛犬"),
    "gilgamesh": ("Gilgamesh", "ギルガメッシュ", "King of Uruk", "ウルクの王"),
    "medusa": ("Medusa", "メドゥーサ", "The Last Gorgon", "末妹のゴルゴン"),
    "medea": ("Medea", "メディア", "Witch of Colchis", "コルキスの魔女"),
    "kojiro": ("Sasaki Kojirō", "佐々木小次郎", "Swordsman of Ganryū Isle", "巌流の剣客"),
    "heracles": ("Heracles", "ヘラクレス", "Son of the Thunder God", "雷神の子"),
    "enkidu": ("Enkidu", "エンキドゥ", "Clay of the Gods", "神々の粘土"),
    "richard": ("Richard I", "リチャード一世", "The Lionheart", "獅子心王"),
    "alcides": ("Alcides", "アルケイデス", "The Hero Who Cast Off the Gods", "神を棄てし英雄"),
    "hippolyta": ("Hippolyta", "ヒッポリュテ", "Queen of the Amazons", "アマゾネスの女王"),
    "dumas": ("Alexandre Dumas", "アレクサンドル・デュマ", "The Inexhaustible Pen", "尽きぬ筆"),
    "assassin_alamut": ("Assassin of Alamut", "アラムートの暗殺者", "Devotee of the Eagle's Nest", "鷲の巣の信徒"),
    "jack": ("Jack the Ripper", "切り裂きジャック", "Phantom of Whitechapel", "ホワイトチャペルの怪人"),
    "pale_rider": ("The Pale Rider", "ペイルライダー", "The Fourth Horseman", "第四の騎士"),
}
for sid, (en, ja, epen, epja) in SERVANTS.items():
    t(f"grailwar.servant.{sid}", en, ja)
    t(f"grailwar.servant.{sid}.epithet", epen, epja)
    t(f"entity.grailwar.{sid}", en, ja)
    t(f"item.grailwar.rogue_{sid}_spawn_egg", f"Rogue {en} Spawn Egg", f"はぐれ{ja}のスポーンエッグ")
t("grailwar.servant.display", "%2$s [%1$s]", "%2$s【%1$s】")
t("entity.grailwar.pegasus", "Pegasus", "ペガサス")
t("entity.grailwar.spartoi", "Dragon-Tooth Warrior", "竜牙兵")
t("entity.grailwar.gate_weapon", "Treasury Weapon", "宝物")
t("entity.grailwar.thrown_spear", "Thrown Spear", "投擲された槍")
t("entity.grailwar.magic_bolt", "Magic Bolt", "魔弾")
t("grailwar.boss.rogue", "Rogue %s", "はぐれ%s")
t("grailwar.boss.false", "False %s", "偽りの%s")

# ------------------------------------------------------------------ noble phantasms
t("grailwar.np.arthur", "Excalibur", "エクスカリバー")
t("grailwar.np.arthur.sub", "The Light Granted by the Lake", "湖より授かりし光")
t("grailwar.np.arthur.desc",
  "Raises the holy sword until it blazes, then brings it down as a river of light that scours the ground in a long line.",
  "聖剣を天に掲げて光を極限まで束ね、振り下ろすと共に大地を一直線に焼き払う光の奔流を放つ。")
t("grailwar.np.cu_chulainn", "Gáe Bolg", "ゲイ・ボルグ")
t("grailwar.np.cu_chulainn.sub", "The Barb That Finds the Heart First", "先に心臓へ届く呪いの棘")
t("grailwar.np.cu_chulainn.desc",
  "Up close, a cursed thrust whose wound is decided before the spear moves. At range, he leaps and hurls it to burst into thirty barbs.",
  "近距離では、槍が動く前に結果が決まる呪いの刺突。遠距離では跳躍して投げ放ち、三十の棘となって炸裂させる。")
t("grailwar.np.cu_chulainn.throw", "Gáe Bolg: Thirty Barbs", "ゲイ・ボルグ・三十棘")
t("grailwar.np.gilgamesh", "Enuma Elish", "エヌマ・エリシュ")
t("grailwar.np.gilgamesh.sub", "Hymn of the First Creation", "原初の創世を謳う星")
t("grailwar.np.gilgamesh.desc",
  "The key-sword's three segments spin into a storm of red wind, and a primordial blast tears the world in front of him apart.",
  "鍵剣の三つの円筒が回転して赤き暴風を生み、前方の世界そのものを引き裂く原初の一撃を放つ。")
t("grailwar.np.medusa", "Bridle of Athena", "アテナの黄金轡")
t("grailwar.np.medusa.sub", "The Winged Steed Falls as a Star", "流星と化す天馬")
t("grailwar.np.medusa.desc",
  "She calls the winged horse, mounts it and climbs into the sky, then dives with the golden bridle to strike like a falling star.",
  "天馬を呼び寄せて騎乗し空高く舞い上がり、黄金の手綱で導いて流星のごとく急降下する。")
t("grailwar.np.medea", "Witch's Firmament", "魔女の天蓋")
t("grailwar.np.medea.sub", "A Sky Written in Circles", "陣にて描かれし空")
t("grailwar.np.medea.desc",
  "She rises into the air and covers the sky with magic circles that rain violet light. Against a bound Servant, she draws the Unbinding Blade instead.",
  "宙に浮かび空一面に魔法陣を展開し、紫の光を降り注がせる。契約下のサーヴァントが相手なら、破約の刃で契約そのものを断つ。")
t("grailwar.np.medea.rule_breaker", "Unbinding Blade", "破約の刃")
t("grailwar.np.kojiro", "Tsubame Gaeshi", "燕返し")
t("grailwar.np.kojiro.sub", "Three Cuts in a Single Instant", "一瞬に重なる三つの太刀")
t("grailwar.np.kojiro.desc",
  "A technique perfected on swallows in flight: three cuts from three directions land in the same instant, leaving nowhere to escape.",
  "飛ぶ燕を斬るために磨き上げた剣技。三方向からの斬撃が同時に到達し、逃げ場を残さない。")
t("grailwar.np.heracles", "Nine-Headed Rampage", "九頭の猛撃")
t("grailwar.np.heracles.sub", "The Fury of the Hydra Slayer", "水蛇殺しの怒り")
t("grailwar.np.heracles.desc",
  "Nine blows at the speed of a god, one for each head of the Hydra, end in a crater-making strike.",
  "ヒュドラの九つの首を落とした神速の九連撃。最後の一撃は大地を陥没させる。")
t("grailwar.np.enkidu", "Primordial Clay", "始原の粘土")
t("grailwar.np.enkidu.sub", "The Earth Remembers Its Shaping", "大地はその造形を憶えている")
t("grailwar.np.enkidu.desc",
  "Rings of stone spears tear up from the ground around him. Then he rises on the earth's own breath, shapes a lance of clay as long as a tower, and hurls it in a line that splits the land.",
  "周囲の大地から石の槍が幾重にも突き出す。続けて大地の息吹に乗って浮かび上がり、塔ほどもある粘土の槍を形作って一直線に投げ放ち、大地を裂く。")
t("grailwar.np.richard", "Charge at Jaffa", "ヤッファの突撃")
t("grailwar.np.richard.sub", "A Handful of Knights Breaks an Army", "一握りの騎士が軍勢を破る")
t("grailwar.np.richard.desc",
  "A war horn sounds and phantom knights ride out in a wedge behind their king, trampling everything in the way, before he ends the charge with a sweeping golden cut. Against a distant foe, he hurls the Gifted Sword instead.",
  "角笛が響き、幻の騎士たちが王の背後に楔形の陣を組んで駆け出し、行く手のすべてを蹂躙する。突撃の締めくくりに王が黄金の大斬撃を放つ。遠くの敵には、代わりに贈られし聖剣を投げ放つ。")
t("grailwar.np.richard.sword", "The Gifted Sword", "贈られし聖剣")
t("grailwar.np.alcides", "Venom of Lerna", "レルネーの毒")
t("grailwar.np.alcides.sub", "Nine Heads Fall from Heaven", "天より墜ちる九つの首")
t("grailwar.np.alcides.desc",
  "He draws the great bow at the sky and looses one arrow steeped in hydra blood. It splits into nine serpent heads that come down on the foe one after another, and the ground where they strike becomes a lake of poison.",
  "大弓を天へと引き絞り、ヒュドラの血に浸した一矢を放つ。矢は九つの蛇の首に分かれて次々と敵に降り注ぎ、着弾した大地は毒の沼と化す。")
t("grailwar.np.hippolyta", "Girdle of the War God", "軍神の帯")
t("grailwar.np.hippolyta.sub", "The Riders Circle, the Queen Descends", "騎兵は巡り、女王は降る")
t("grailwar.np.hippolyta.desc",
  "The war god's girdle blazes. Phantom Amazon riders circle the foe and loose arrows at the gallop, then wheel inward, and the queen leaps high to bring her axe down in a pillar of red fire.",
  "軍神の帯が燃え上がる。幻のアマゾネス騎兵が敵を囲んで駆け巡りながら矢を放ち、やがて一斉に内へ雪崩れ込む。女王は高く跳び上がり、紅蓮の火柱と共に戦斧を振り下ろす。")
t("grailwar.np.dumas", "All for One", "一人は皆のために")
t("grailwar.np.dumas.sub", "Four Blades, One Stroke", "四つの刃、ただ一撃")
t("grailwar.np.dumas.desc",
  "He writes his four dearest friends onto the field. Phantom swordsmen surround the foe and duel it while he conducts them like an orchestra, and at the last page all four blades cross in the same instant.",
  "最愛の四人の友を戦場に書き記す。幻の剣士たちが敵を取り囲み、作家が指揮者のように導く中で斬り結ぶ。最後の頁で、四本の刃が同じ一瞬に交差する。")
t("grailwar.np.assassin_alamut", "Eagle's Nest", "鷲の巣")
t("grailwar.np.assassin_alamut.sub", "The Fortress Falls Upon You", "城塞は汝の上に墜ちる")
t("grailwar.np.assassin_alamut.desc",
  "The mountain fortress rises around the foe in towers of pale light. Nine devotees strike from every side in turn, and then she falls from on high like a stooping eagle.",
  "淡い光の塔となって山上の城塞が敵を囲む。九人の信徒が四方から次々と斬りかかり、最後に彼女が急降下する鷲のごとく天より墜ちる。")
t("grailwar.np.jack", "Fog of Whitechapel", "ホワイトチャペルの霧")
t("grailwar.np.jack.sub", "The Knife Comes from Everywhere", "刃はあらゆる方向から")
t("grailwar.np.jack.desc",
  "A city of fog closes over the foe. Within it the phantom is nowhere and everywhere, cutting from a new direction with every heartbeat, until it rises behind its prey for the final crossing cut.",
  "霧の街が敵を呑み込む。その中で怪人はどこにもおらず、どこにでもいる。鼓動のたびに新たな方向から斬りつけ、最後に獲物の背後に立ち、交差する一太刀で終わらせる。")
t("grailwar.np.pale_rider", "The Fourth Seal", "第四の封印")
t("grailwar.np.pale_rider.sub", "And Hell Followed with Him", "冥府、これに随う")
t("grailwar.np.pale_rider.desc",
  "A seal opens in the heavens and shatters. Pale light rains down as the horseman rides through the foe three times, and then death passes over the land, withering everything nearby.",
  "天に封印が現れ、砕け散る。蒼白の光が降り注ぐ中、騎士は三度敵を駆け抜ける。そして死が大地の上を過ぎ、周囲のすべてを枯らしていく。")

# ------------------------------------------------------------------ skills
SKILLS = {
    "arthur": [("Prana Surge", "魔力噴射", "A jet of blue prana launches him forward into a rising cut.", "青い魔力の噴射で一気に踏み込み、斬り上げる。"),
               ("Wind Sheath Release", "風鞘解放", "Releases the wind wrapped around the blade as a hammer of air.", "刃を包む風を解き放ち、空気の鉄槌として叩きつける。"),
               ("Avalon", "アヴァロン", "The sheath of the far isle heals him and turns aside most harm for a few seconds.", "遥かなる島の鞘が傷を癒やし、数秒間ほとんどの攻撃を退ける。")],
    "cu_chulainn": [("Hound's Pounce", "猛犬の跳躍", "Closes distance in a single bound and spears the foe.", "一足で間合いを詰め、槍を突き込む。"),
                    ("Ansuz", "アンサズ", "Traces a fire rune in the air and sends it at the enemy.", "宙に炎のルーンを刻み、敵へ放つ。"),
                    ("Unyielding", "不屈", "Survives a lethal blow once and fights on with regeneration.", "致命の一撃を一度だけ耐え、再生しながら戦い続ける。")],
    "gilgamesh": [("Treasury of the King", "王の宝庫", "Golden ripples open behind him and fire treasures in volleys.", "背後に黄金の波紋が開き、宝物を次々と射出する。"),
                  ("Rain of Treasures", "宝物の雨", "Opens the treasury in the sky and rains weapons down on an area.", "上空に宝庫を開き、一帯に武具を降り注がせる。"),
                  ("Chains of Heaven", "天の鎖", "Binds the target in chains. Servants are held far more tightly.", "標的を鎖で縛り上げる。サーヴァントほど強く拘束する。")],
    "medusa": [("Chain Dagger", "鎖短剣", "Harpoons the target with a chained nail and drags it in.", "鎖付きの短剣で標的を捕らえ、引き寄せる。"),
               ("Gorgon's Gaze", "石化の魔眼", "Removes her veil. Everything that meets her eyes slows and stiffens to stone.", "眼帯を外す。その瞳を見た者は鈍り、石へと変わってゆく。"),
               ("Blood Temple", "血の神殿", "Raises a crimson barrier that slowly dissolves everyone inside it.", "内側の者をじわじわと溶かす紅の結界を張る。")],
    "medea": [("Arcane Barrage", "魔弾の連陣", "Opens a fan of circles that fire beams one after another.", "扇状に魔法陣を展開し、順に光線を放つ。"),
              ("Dragon-Tooth Warriors", "竜牙兵", "Sows dragon teeth that rise from the earth as skeleton soldiers.", "竜の牙を撒き、大地から骸骨の兵を呼び起こす。"),
              ("Spatial Transfer", "空間転移", "Vanishes and reappears out of danger.", "姿を消し、危険の外へと転移する。")],
    "kojiro": [("Transient Step", "縮地", "Glides in so fast that only an afterimage remains.", "残像だけを残す速さで間合いへ滑り込む。"),
               ("Mind's Eye", "心眼", "Reads the incoming blow and sidesteps it.", "迫る攻撃を見切り、紙一重でかわす。")],
    "heracles": [("Crater Leap", "大地砕き", "Leaps high and lands hard enough to leave a crater.", "高く跳び上がり、着地の衝撃で地面を陥没させる。"),
                 ("Roar of the Mad Hero", "狂戦士の咆哮", "A roar that knocks back and weakens everyone nearby.", "周囲の者を吹き飛ばし、竦ませる咆哮。"),
                 ("Twelve Labors", "十二の功業", "Rises again after death, up to twelve times. Weak blows cannot wound him.", "死してなお、最大十二度まで蘇る。生半可な攻撃は通じない。")],
    "enkidu": [("Wild Bound", "野の跳躍", "Leaps like a beast of the steppe and lands in a ring of stone spears.", "草原の獣のように跳び、石の槍の輪の中へ着地する。"),
               ("Earthen Lances", "大地の槍列", "Drives his spear into the ground; stone spears burst up in a line toward the foe.", "槍を大地に突き立てると、石の槍が敵へ向かって一列に突き出す。"),
               ("Call of the Wild", "野の呼び声", "Calls the lions he once ran with. Spectral lions charge through the enemy.", "かつて共に駆けた獅子を呼ぶ。幻の獅子が敵陣を駆け抜ける。")],
    "richard": [("Lion's Roar", "獅子の咆哮", "A war cry that empowers him and his master, and weakens and drives back nearby foes.", "自身とマスターを奮い立たせ、周囲の敵を怯ませて押し返す鬨の声。"),
                ("Troubadour's Lay", "吟遊の歌", "Sings a song of his own making. Heals himself and grants regeneration to his master.", "自作の歌を歌う。自身を癒やし、マスターに再生を与える。"),
                ("Crusader's Resolve", "十字軍の不屈", "Sets his shield. For a few seconds he takes far less damage. Near death, his lion's heart flares up once.", "盾を構え、数秒間受けるダメージを大きく減らす。瀕死の際には一度だけ獅子の心が燃え上がる。")],
    "alcides": [("Venom Rain", "毒の雨", "Looses a volley into the sky that falls as poisoned shafts and leaves a pool of venom.", "天へ放った矢の群れが毒矢の雨となって降り注ぎ、毒の沼を残す。"),
                ("Hunter's Leap", "狩人の跳躍", "Springs back out of reach and, in mid-air, looses an arrow that pierces everything in its path.", "後方へ跳んで間合いを外し、空中から射線上のすべてを貫く一矢を放つ。"),
                ("Black Pelt", "黒き獅子皮", "The venom-darkened lion hide closes over him, halving the damage he takes for a time.", "毒に黒ずんだ獅子の皮が身を覆い、しばらくの間受けるダメージを半減する。")],
    "hippolyta": [("Javelin of Themiscyra", "テミスキュラの投槍", "Hurls a javelin of war-god fire that bursts on impact and sets the foe alight.", "軍神の炎の投槍を放つ。着弾と共に炸裂し、敵を炎上させる。"),
                  ("War God's Girdle", "軍神の帯", "The girdle blazes: greater strength, speed and resilience for a time.", "帯が燃え上がり、しばらくの間、力と速さと守りが増す。"),
                  ("Amazon Charge", "アマゾネスの突撃", "Charges shield-first straight through the enemy line.", "盾を前に突き出し、敵陣を一直線に突き抜ける。")],
    "dumas": [("Château d'If", "シャトー・ディフ", "Walls of stone rise around a foe and hold it prisoner for a moment.", "石の壁が敵の周囲にせり上がり、しばしの間閉じ込める。"),
              ("Grand Dictionary of Cuisine", "料理大事典", "Conjures a feast that heals him and feeds and restores his master.", "宴を呼び出し、自身を癒やし、マスターの空腹と体力を回復する。"),
              ("The Iron Mask", "鉄仮面", "Locks the foe's face behind iron: blinded, weakened and slowed.", "敵の顔を鉄の仮面に閉じ込め、盲目・弱体・鈍化を与える。")],
    "assassin_alamut": [("Eagle's Dive", "鷲の急降下", "Springs onto the wind and stoops on the foe from above.", "風に乗って跳び上がり、上空から敵へ急降下する。"),
                        ("Vanish", "消失", "Disappears in smoke and reappears behind the foe. The first blow from hiding cuts far deeper.", "煙と共に消え、敵の背後に現れる。潜伏からの初撃は深く斬り裂く。"),
                        ("Smoke of Alamut", "アラムートの煙", "A smoke bomb blinds and slows nearby foes as she springs clear.", "煙玉で周囲の敵を盲目・鈍化させ、その隙に跳び退く。")],
    "jack": [("London Fog", "ロンドンの霧", "Rolls out a fog that blinds and slows the foes within. Inside it he cannot be seen, and his knives cut deeper.", "霧を広げ、中の敵を盲目・鈍化させる。霧の中では姿が見えず、刃はより深く斬る。"),
             ("Gaslight Step", "ガス灯の歩み", "Steps out of sight and reappears behind the foe with a deep cut.", "視界から消え、敵の背後に現れて深く斬りつける。"),
             ("Night Terror", "夜の恐怖", "A shriek that plunges nearby foes into darkness and weakness. Blows sometimes pass through him as if through fog.", "金切り声で周囲の敵を暗闇と弱体に陥れる。攻撃は時に霧を斬るようにすり抜ける。")],
    "pale_rider": [("Pestilence", "疫病", "The bony hand points, and a cloud of sickness settles there, poisoning all within.", "骨の指が差した先に疫病の雲が降り、中の者すべてを蝕む。"),
                   ("Famine", "飢饉", "Drains strength and hunger from everything nearby and heals itself for each.", "周囲のすべてから力と満腹を奪い、その数だけ自身を癒やす。"),
                   ("Hades Follows", "冥府随行", "Pale riders of the dead charge out at its side.", "死者の蒼白の騎兵たちが傍らから突撃する。")],
}
for sid, skills in SKILLS.items():
    for i, (en, ja, den, dja) in enumerate(skills, 1):
        t(f"grailwar.skill.{sid}.{i}", en, ja)
        t(f"grailwar.skill.{sid}.{i}.desc", den, dja)

# ------------------------------------------------------------------ speech
t("grailwar.speech.format", "%1$s: \"%2$s\"", "%1$s「%2$s」")
SPEECH = {
    "arthur.avalon": ("Sheath of the far isle, shelter us.", "遥かなる島の鞘よ、我らを護れ。"),
    "arthur.np1": ("Light of the lake, gather in my blade...", "湖の光よ、我が刃に集え……"),
    "arthur.np2": ("Excalibur!", "エクスカリバー！"),
    "cu_chulainn.endure": ("Not yet! I've survived worse than this!", "まだだ！　この程度で倒れてたまるか！"),
    "cu_chulainn.np1": ("This barb has already found you.", "この棘は、もうお前を捉えている。"),
    "cu_chulainn.np2": ("Gáe Bolg!", "ゲイ・ボルグ！"),
    "cu_chulainn.np3": ("Thirty barbs, one oath. Fly!", "三十の棘よ、誓いと共に翔べ！"),
    "cu_chulainn.np4": ("Gáe Bolg!!", "ゲイ・ボルグ——！"),
    "gilgamesh.rain": ("Kneel beneath the king's treasury.", "王の宝庫の下に跪け。"),
    "gilgamesh.np1": ("Wake, star of the first dawn.", "目覚めよ、始原の星。"),
    "gilgamesh.np2": ("Enuma Elish!", "エヌマ・エリシュ！"),
    "kojiro.np1": ("Watch closely. You will see it only once.", "よく見ておけ。一度きりだ。"),
    "kojiro.np2": ("Tsubame Gaeshi.", "燕返し。"),
    "medea.barrage": ("Circles, open. Burn.", "陣よ開け。焼き払え。"),
    "medea.spartoi": ("Rise, teeth of the dragon.", "起きなさい、竜の牙。"),
    "medea.np1": ("This sky is mine to write upon.", "この空は、私が描く天蓋。"),
    "medea.np2": ("Fall, stars of the witch!", "降り注げ、魔女の星々よ！"),
    "medea.rule_breaker": ("Every vow comes undone at this edge.", "この刃の前に、あらゆる誓いは解ける。"),
    "medusa.eyes": ("Look at me... and be still.", "私を見なさい……そして、止まりなさい。"),
    "medusa.temple": ("This shrine will drink you dry.", "この神殿が、あなたたちを飲み干す。"),
    "medusa.np1": ("Come, child of the storm.", "来なさい、嵐の仔。"),
    "medusa.np2": ("Golden bridle, fall as a star!", "黄金の手綱よ、星と成りて墜ちなさい！"),
    "enkidu.np1": ("Earth, remember the hands that shaped you.", "大地よ、汝を捏ねた手を思い出せ。"),
    "enkidu.np2": ("I am the clay of the gods. Primordial Clay!", "我は神々の粘土。始原の粘土！"),
    "richard.np1": ("Sound the horn! To me, my knights!", "角笛を鳴らせ！　我が騎士たちよ、集え！"),
    "richard.np2": ("Charge at Jaffa! Ride with your king!", "ヤッファの突撃！　王と共に駆けよ！"),
    "richard.np3": ("I gave this blade away once. Return to me, gifted sword!", "一度は手放した刃よ。贈られし聖剣、今こそ我が手に！"),
    "alcides.np1": ("Gods, watch. This is the poison you made of me.", "神々よ、見るがいい。これが貴様らの造った毒だ。"),
    "alcides.np2": ("Nine heads, devour. Venom of Lerna!", "九つの首よ、喰らい尽くせ。レルネーの毒！"),
    "hippolyta.np1": ("Daughters of Themiscyra, ride! Circle them!", "テミスキュラの娘たちよ、駆けよ！　取り囲め！"),
    "hippolyta.np2": ("By my father's girdle, fall! Girdle of the War God!", "父より賜りしこの帯にかけて、墜ちよ！　軍神の帯！"),
    "dumas.np1": ("Now, the chapter everyone has been waiting for! Enter, my four friends!", "さあ、皆が待ちわびた章の始まりだ！　登場せよ、我が四人の友よ！"),
    "dumas.np2": ("One for all, and all for one! The end - All for One!", "一人は皆のために、皆は一人のために！　完――オール・フォー・ワン！"),
    "assassin_alamut.np1": ("The mountain remembers. Brothers, descend.", "山は覚えている。同胞よ、降りよ。"),
    "assassin_alamut.np2": ("From the nest, the eagle falls. Eagle's Nest.", "巣より、鷲は墜ちる。鷲の巣。"),
    "jack.np1": ("Can you see me? ...No? Then this is London.", "見えるかい？　……見えない？　なら、ここはロンドンだ。"),
    "jack.np2": ("Nobody ever found me. Fog of Whitechapel.", "誰も僕を見つけられなかった。ホワイトチャペルの霧。"),
    "pale_rider.np1": ("And I looked, and behold, a pale horse.", "我は見たり。見よ、蒼ざめたる馬を。"),
    "pale_rider.np2": ("The fourth seal is broken. Hell follows.", "第四の封印は解かれた。冥府、これに随う。"),
}
for k, (en, ja) in SPEECH.items():
    t(f"grailwar.speech.{k}", en, ja)

# ------------------------------------------------------------------ summoning chant (shown line by line over the circle)
CHANT = [
    ("By quicksilver drawn, by seven points bound,", "水銀にて描き、七つの点にて結ぶ。"),
    ("I call across the shore where legends sleep.", "伝説の眠る岸辺へ、我は呼びかける。"),
    ("Let the wind turn. Let the circle burn.", "風よ巡れ。陣よ燃えよ。"),
    ("My blood shall be the anchor of your blade.", "我が血を、汝が刃の錨とせん。"),
    ("If you would fight for a wish, answer me!", "願いの為に戦う者よ、応えよ！"),
    ("Heroic spirit, step through!", "英霊よ、此処に来たれ！"),
]
for i, (en, ja) in enumerate(CHANT):
    t(f"grailwar.chant.{i}", en, ja)
t("grailwar.title.summoned", "%s Answers the Call", "%s、召喚に応ず")

# ------------------------------------------------------------------ seals
t("grailwar.seal.title", "Covenant Seals", "聖約紋")
t("grailwar.seal.remaining", "Seals remaining: %s", "残り聖約紋：%s")
t("grailwar.seal.chant", "%1$s: \"By my %2$s seal: %3$s!\"", "%1$s「%2$s聖約紋をもって命ず——%3$s！」")
for i, (en, ja) in {0: ("last", "最後の"), 1: ("last", "最後の"), 2: ("second", "第二の"), 3: ("first", "第一の")}.items():
    t(f"grailwar.seal.ordinal.{i}", en, ja)
ORDERS = {  # key: (short name, short name ja, spoken line, spoken line ja, description, description ja)
    "come": ("Recall", "招来", "Come to my side", "我が元へ来い",
             "Your Servant is instantly brought to you, wherever it is.", "サーヴァントを、どこにいても即座に手元へ呼び戻す。"),
    "unleash": ("Unleash", "宝具解放", "Unleash your Noble Phantasm", "宝具を解き放て",
                "Your Servant releases its Noble Phantasm at once, at full power, toward where you are looking.", "視線の先へ向けて、サーヴァントに宝具を即座に全力で解放させる。"),
    "empower": ("Empower", "強化", "Surpass your limits", "限界を超えよ",
                "For 90 seconds your Servant gains great strength, speed and resilience.", "90秒間、サーヴァントの力・速さ・耐久を大きく高める。"),
    "restore": ("Restore", "再起", "Rise once more", "再び立て",
                "Fully heals your Servant, or re-forms it at once if it has fallen.", "サーヴァントを全快させる。倒れていれば即座に再構成する。"),
}
for k, (en, ja, len_, lja, den, dja) in ORDERS.items():
    t(f"grailwar.seal.order.{k}", en, ja)
    t(f"grailwar.seal.order.{k}.line", len_, lja)
    t(f"grailwar.seal.order.{k}.desc", den, dja)

# ------------------------------------------------------------------ grail
t("grailwar.grail.title", "The Holy Grail", "聖杯")
t("grailwar.grail.prompt", "Speak your wish.", "汝の願いを告げよ。")
WISHES = [
    ("Renewed Covenant", "聖約の再誓", "Restores all of your seals.", "聖約紋をすべて回復する。",
     "The Grail answers. Your seals burn anew.", "聖杯は応えた。聖約紋が再び灼きつく。"),
    ("Boundless Prana", "無尽の魔力", "Permanently raises your maximum prana by 100 and fills it.", "最大魔力を永続的に100上げ、全回復する。",
     "The Grail answers. Prana floods your circuits.", "聖杯は応えた。魔力が全身を満たす。"),
    ("Incarnation", "受肉", "Gives your Servant a body of flesh: it no longer needs prana to stay.", "サーヴァントに肉体を与え、現界に魔力を必要としなくする。",
     "The Grail answers. Your Servant draws its first breath of flesh.", "聖杯は応えた。サーヴァントは肉の身で最初の息を吸う。"),
    ("Riches of the World", "世界の財宝", "Grants netherite, diamonds and enchanted golden apples.", "ネザライト、ダイヤモンド、エンチャントされた金のリンゴを授かる。",
     "The Grail answers. Treasure spills into your hands.", "聖杯は応えた。財宝が両手から溢れる。"),
]
for i, (en, ja, den, dja, gen, gja) in enumerate(WISHES):
    t(f"grailwar.wish.{i}", en, ja)
    t(f"grailwar.wish.{i}.desc", den, dja)
    t(f"grailwar.wish.granted.{i}", gen, gja)

# ------------------------------------------------------------------ grimoire
t("grailwar.grimoire.unbound", "You have no Servant yet.", "まだサーヴァントと契約していない。")
t("grailwar.grimoire.bond", "Bond Lv. %s", "絆レベル %s")
t("grailwar.grimoire.seals", "Seals: %s", "聖約紋：%s")
t("grailwar.grimoire.mana", "Prana: %s / %s", "魔力：%s / %s")
t("grailwar.grimoire.np", "Noble Phantasm", "宝具")
t("grailwar.grimoire.skills", "Skills", "スキル")
t("grailwar.grimoire.keys", "[%s] Noble Phantasm   [%s] Attack   [%s] Stance   [%s] Spirit Form   [%s] Seals",
  "[%s] 宝具   [%s] 攻撃指示   [%s] 方針   [%s] 霊体化   [%s] 聖約紋")
HOWTO = [
    ("Craft Mercury Chalk and use it on the floor to draw a summoning circle.", "水銀のチョークを作り、床に使って召喚陣を描く。"),
    ("Put a catalyst in the circle to call a chosen hero, or leave it empty for whoever answers.", "触媒を陣に置けば望む英霊を、空のままなら応えた者を呼ぶ。"),
    ("Right-click the circle with an empty hand and stay close for the ten-second ritual.", "素手で陣を右クリックし、十秒の儀式が終わるまで近くに留まる。"),
    ("Your Servant runs on your prana. Noble Phantasms charge in battle and cost prana to release.", "サーヴァントはあなたの魔力で動く。宝具は戦闘で溜まり、解放には魔力を要する。"),
    ("Rogue Servants hunt Masters at night. Defeat them for Spirit Remnants and Grail Fragments.", "夜には、はぐれサーヴァントがマスターを狙う。倒すと英霊の残滓と聖杯の欠片が手に入る。"),
    ("Seven Grail Fragments, a gold block and a nether star form the Holy Grail.", "聖杯の欠片七つ、金ブロック、ネザースターで聖杯が完成する。"),
]
for i, (en, ja) in enumerate(HOWTO):
    t(f"grailwar.grimoire.howto.{i}", en, ja)

# ------------------------------------------------------------------ hud
t("grailwar.hud.no_servant", "No Servant", "サーヴァント未契約")
t("grailwar.hud.np_ready", "NP READY [%s]", "宝具解放可能 [%s]")
t("grailwar.grimoire.keys2", "[%s / %s / %s] Order Skills   [%s] Possess (fight as your Servant)",
  "[%s / %s / %s] スキル指示   [%s] 英霊憑依（自らサーヴァントとして戦う）")
t("grailwar.hud.attack", "Attack", "通常攻撃")
t("grailwar.hud.dash", "[%s] Dash", "[%s] 回避")
t("grailwar.hud.np", "Noble Phantasm", "宝具")
t("grailwar.hud.release", "[%s] / [%s] Release", "[%s] / [%s] 憑依解除")
t("grailwar.msg.possess", "You merge with %s.  [%s] / [%s] to step out", "%sに憑依した。  [%s] / [%s] で解除")
t("grailwar.msg.unpossess", "You step out of %s.", "%sから離れた。")
t("grailwar.msg.possess_far", "Your Servant is too far away to possess.", "サーヴァントが遠すぎて憑依できない。")
t("grailwar.msg.skill_order", "Order: %s!", "指示：「%s」！")
t("grailwar.msg.skill_queued", "Order: %s — after this move.", "指示：「%s」——この動作の後に。")
t("grailwar.msg.skill_cooldown", "%s is recharging (%ss).", "「%s」は再使用まで%s秒。")
t("grailwar.msg.skill_no_target", "%s needs a target.", "「%s」には標的が必要だ。")
t("grailwar.msg.skill_none", "Your Servant has no active skill there.", "その枠に使えるスキルはない。")
t("grailwar.msg.skill_busy", "Your Servant is unleashing a Noble Phantasm.", "サーヴァントは宝具を解放中だ。")
t("grailwar.hud.reforming", "Re-forming... %ss", "霊基再構成中…%s秒")
t("grailwar.hud.spirit", "Spirit Form", "霊体化中")

# ------------------------------------------------------------------ messages
MSG = {
    "already_contracted": ("You are already bound to a Servant.", "すでにサーヴァントと契約している。"),
    "attack_order": ("Order: strike down %s!", "指示：%sを討て！"),
    "contract_disrupted": ("Your contract has been severed!", "契約が断ち切られた！"),
    "contract_released": ("You released your Servant from the contract.", "サーヴァントとの契約を解いた。"),
    "god_hand": ("Twelve Labors: %s lives remain.", "十二の功業――残り%s。"),
    "god_hand_block": ("Your blow is too weak to wound him.", "この程度の攻撃では、傷ひとつ付かない。"),
    "grail_rejects": ("The Grail does not answer you.", "聖杯は応えない。"),
    "materialized": ("Your Servant takes form.", "サーヴァントが実体化した。"),
    "no_mana": ("Not enough prana for the ritual.", "儀式に必要な魔力が足りない。"),
    "no_mana_materialize": ("Not enough prana to materialize your Servant.", "実体化させるだけの魔力が足りない。"),
    "no_seals": ("You have no seals left.", "聖約紋が残っていない。"),
    "no_servant": ("You have no Servant.", "サーヴァントがいない。"),
    "no_spirit_answers": ("No heroic spirit answers your call.", "呼びかけに応える英霊はいない。"),
    "not_materialized": ("Your Servant is in spirit form.", "サーヴァントは霊体化している。"),
    "np_no_mana": ("Releasing the Noble Phantasm needs %s prana.", "宝具の解放には魔力が%s必要だ。"),
    "np_no_target": ("There is no target for the Noble Phantasm.", "宝具を向ける標的がいない。"),
    "np_not_ready": ("Noble Phantasm charging... %s%%", "宝具充填中…%s%%"),
    "np_order": ("Release it: %s!", "解き放て――%s！"),
    "respawn_wait": ("Your Servant is re-forming (%ss).", "サーヴァントは霊基を再構成中（%s秒）。"),
    "ritual_failed": ("The ritual collapsed.", "儀式は崩れ去った。"),
    "rogue_appears": ("A rogue %s stalks the night...", "はぐれ%sが夜を彷徨っている…"),
    "false_rogue_appears": ("The sky cracks like gilt - a False %s has been called by a counterfeit Grail!", "空が金箔のようにひび割れる――偽りの聖杯に呼ばれた偽りの%sが現れた！"),
    "false_ritual": ("The shard forces the circle open. Someone - anyone - will answer.", "欠片が陣を無理やりこじ開ける。誰かが――誰であれ――応えるだろう。"),
    "false_contract": ("A False contract is sealed in counterfeit light. The Grail is fake; the hero is not.", "偽りの光の中で偽りの契約が結ばれた。聖杯は偽物でも、英霊は本物だ。"),
    "rogue_defeated": ("The rogue %s has fallen.", "はぐれ%sは消滅した。"),
    "seal_regen": ("A seal re-forms on the back of your hand.", "手の甲に聖約紋がひとつ戻った。"),
    "seal_restored": ("The ink sinks into your skin. A seal is restored.", "インクが肌に沁み込み、聖約紋が蘇った。"),
    "seals_full": ("Your seals are already complete.", "聖約紋はすでに揃っている。"),
    "seals_granted": ("Three seals burn onto the back of your hand.", "手の甲に三画の聖約紋が灼きついた。"),
    "servant_fallen": ("Your %s has fallen. It will re-form in %s seconds.", "あなたの%sが倒れた。%s秒後に再構成される。"),
    "servant_ready": ("Your %s is ready to fight once more.", "%sは再び戦える。"),
    "spirit_form": ("Your Servant dissolves into spirit form.", "サーヴァントが霊体化した。"),
    "stance": ("Stance: %s", "方針：%s"),
    "war_begins": ("The Grail War has begun.", "聖杯戦争が始まった。"),
}
for k, (en, ja) in MSG.items():
    t(f"grailwar.msg.{k}", en, ja)

t("grailwar.cmd.not_master", "You are not a Master.", "あなたはマスターではない。")
t("grailwar.cmd.unknown_servant", "Unknown servant: %s", "不明なサーヴァント：%s")
t("grailwar.cmd.status", "Seals %s | Prana %s/%s | Servant %s | Bond %s", "聖約紋 %s ｜ 魔力 %s/%s ｜ サーヴァント %s ｜ 絆 %s")

# ------------------------------------------------------------------ deaths
DEATHS = {
    "servant": ("%1$s was cut down by %2$s", "%1$sは%2$sに斬り伏せられた"),
    "noble_phantasm": ("%1$s was erased by %2$s's Noble Phantasm", "%1$sは%2$sの宝具に消し飛ばされた"),
    "magecraft": ("%1$s was undone by %2$s's magecraft", "%1$sは%2$sの魔術に倒れた"),
    "curse": ("%1$s succumbed to %2$s's curse", "%1$sは%2$sの呪いに蝕まれた"),
}
for k, (en, ja) in DEATHS.items():
    t(f"death.attack.grailwar.{k}", en, ja)
    t(f"death.attack.grailwar.{k}.player", en, ja)
    t(f"death.attack.grailwar.{k}.item", en + " using %3$s", ja.replace("%2$s", "%2$s", 1) + "（%3$s）")

# ------------------------------------------------------------------ subtitles
SUBS = {
    "summon_chant": ("Ritual chant", "詠唱"), "summon_burst": ("Heroic spirit descends", "英霊降臨"),
    "summon_draw": ("Chalk scrapes", "チョークの描線"), "seal_use": ("Seal burns", "聖約紋が灼ける"),
    "materialize": ("Servant materializes", "実体化"), "dematerialize": ("Servant fades", "霊体化"),
    "np_charge": ("Noble Phantasm gathers", "宝具の充填"), "np_release": ("Noble Phantasm released", "宝具解放"),
    "np_beam": ("Torrent of light", "光の奔流"), "np_holy": ("Holy choir", "聖なる合唱"),
    "swing": ("Blade swings", "刃の一閃"), "swing_heavy": ("Heavy swing", "重い一撃"),
    "hit": ("Strike lands", "打撃"), "clang": ("Blades clash", "剣戟"), "sheath": ("Blade sheathed", "納刀"),
    "shing": ("Blade rings", "刃鳴り"), "wind": ("Wind bursts", "突風"), "thrust": ("Spear thrusts", "刺突"),
    "curse": ("Curse awakens", "呪いの胎動"), "gate_open": ("Treasury opens", "宝庫の開門"),
    "gate_fire": ("Treasure fired", "宝物の射出"), "impact": ("Impact", "衝撃"), "impact_big": ("Cataclysm", "大破壊"),
    "chain": ("Chains rattle", "鎖の音"), "rupture": ("Space tears", "空間の断裂"), "petrify": ("Flesh turns to stone", "石化"),
    "wings": ("Wings beat", "羽ばたき"), "dive": ("Steep dive", "急降下"), "magic_cast": ("Spell cast", "魔術詠唱"),
    "magic_bolt": ("Magic bolt", "魔弾"), "magic_laser": ("Magic beam", "魔力光線"), "teleport": ("Spatial transfer", "空間転移"),
    "shatter": ("Magic shatters", "魔術の崩壊"), "rune": ("Rune glows", "ルーンの輝き"), "roar": ("Mad roar", "咆哮"),
    "slam": ("Ground slam", "地面への叩きつけ"), "heartbeat": ("Heartbeat", "心音"), "barrier": ("Barrier hums", "結界の唸り"),
    "whoosh": ("Whoosh", "風切り音"), "thunder": ("Thunder", "雷鳴"),
    "lute": ("Lute plays", "リュートの調べ"), "war_horn": ("War horn sounds", "角笛が鳴り響く"),
    "gallop": ("Horses gallop", "蹄の轟き"), "earth_rise": ("Stone erupts", "岩が突き出す"),
}
for k, (en, ja) in SUBS.items():
    t(f"subtitles.grailwar.{k}", en, ja)

# ------------------------------------------------------------------ districts (tools/gen_cities.py)
t("grailwar.district.name.misaki_park", "Misaki Amusement Park", "三咲の遊園地")
t("grailwar.district.name.fuyuki", "Fuyuki City", "冬木市")
t("grailwar.district.name.snowfield", "Snowfield", "スノーフィールド")
t("grailwar.district.start", "Building %s: %s tiles, %s x %s blocks, corner %s %s %s", "%sを建設中：%s タイル、%s×%s ブロック、角 %s %s %s")
t("grailwar.district.progress", "%s: %s%% placed", "%s：%s%% 完了")
t("grailwar.district.done", "%s is complete. Travel with /grailwar district goto %s <landmark>", "%sの建設が完了した。/grailwar district goto %s <名所> で移動できる")
t("grailwar.district.busy", "Another district is still being built.", "別の街を建設中だ。")
t("grailwar.district.unknown", "Unknown district: %s", "不明な街：%s")
t("grailwar.district.not_placed", "%s has not been built in this dimension.", "%sはこのディメンションにまだ建設されていない。")
t("grailwar.district.unknown_landmark", "Unknown landmark: %s", "不明な名所：%s")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    assert EN.keys() == JA.keys()
    for name, d in (("en_us", EN), ("ja_jp", JA)):
        with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(dict(sorted(d.items())), f, ensure_ascii=False, indent=2)
    print(len(EN), "keys")
