# Grail War

Minecraftで聖杯戦争と型月作品の戦闘を楽しむNeoForge向けModです。サーヴァントの召喚、契約、令呪、スキル、宝具、魔術、霊脈の争奪を実装しています。

![カルナの宝具が地面をえぐる](docs/images/hero_vasavi_shakti.jpg)

## 動作環境

- Minecraft 1.21.1
- NeoForge 21.1.268
- GeckoLib 4.9.6
- Java 21

ビルド後のModは `build/libs/grailwar-0.1.0.jar` に出力されます。GeckoLibも導入してください。

## 遊び方

召喚陣と触媒を使ってサーヴァントを召喚し、契約後に攻撃やスキルを指示できます。宝具の発動にはNPと魔力が必要です。サーヴァント同士が対応する宝具を同時に使うと衝突することがあります。

| 初期キー | 操作 |
| --- | --- |
| Z | 攻撃指示 |
| Alt + 1 / 2 / 3 | スキル指示 |
| V | 宝具・チャージ技 |
| G | 行動方針の切り替え |
| B | 実体化・霊体化 |
| R | 令呪の画面 |
| H | 憑依・解除 |

憑依中は左クリックで通常攻撃、右クリックで回避、数字キー1〜3でスキルを使用します。前進または横移動しながら攻撃すると、踏み込みや回り込みにつながります。キーはゲームの設定で変更できます。

## キャラクターと演出

63種類の召喚可能なキャラクターに、通常攻撃・スキル・チャージ技や宝具を用意しています。ゲーム向けに効果を調整した技もあります。

- ギルガメッシュとエルキドゥの剣の撃ち合い、乖離剣、植物の成長、宝具の衝突
- メドゥーサのペガサス、クー・フーリンの投槍、呪腕のハサンの妄想心音
- エミヤの投影、カラドボルグ、ロー・アイアス、無限の剣製
- 衛宮士郎の投影開始と二振りの剣（`/summon grailwar:shirou` で出現）
- ロード・ログレスの聖剣と味方支援、河上彦斎の納刀からの「抜刀・神威」
- 青子の魔術、有珠のプロイとワンダースナッチ、橙子の人形とルーン
- マシュの城門、アルテラの虹色の剣、セミラミスの空中庭園

有珠はしゃがみながらスキル1・2または宝具を発動すると、別のプロイを使用できます。

宝具を発動すると、空と霧の色がその宝具の色に変わり、カットインが入ります。カットインでは一本の光の線から暗い帯が開き、右にサーヴァントの目元のアップ、左にクラス・真名・二つ名が流れ込みます。カットインが出るのは、そのサーヴァントのマスターと、28ブロック以内にいるプレイヤーだけです。解放の瞬間には集中線、画面を走る斬撃、視野の伸縮が入り、着弾時には一瞬だけインク調の画面になります。明滅が苦手な場合は、Modの設定で「宝具の空と色調」「インパクトフレーム」「宝具カットイン」をそれぞれオフにできます。インク調の画面は1秒に2回までに制限しています。

| | |
| --- | --- |
| ![宝具カットイン](docs/images/cutin.jpg) | ![空中庭園](docs/images/np_semiramis.jpg) |
| ![無限の剣製](docs/images/np_ubw.jpg) | ![エクスカリバーの溝](docs/images/terrain_excalibur.jpg) |

### 魔法使いの夜

蒼崎青子、久遠寺有珠、蒼崎橙子の魔術は原作の描写をもとにしています。

- 青子：魔術を使うたびに右腕の魔術刻印が光ります。スナップは青い曳光弾の3連射、ドローは回転するルーンをまとった重い一発です。スターマインは空で本物の花火のように弾け、地面に残った罠も踏まれると花火として打ち上がります。マジックブローは4重に圧縮した一撃で、着弾点が溶けたクレーターになります。宝具を使うと背後に巨大な時計が開き、針が逆回りしてから白い花畑が吹き抜け、スーパー青子に変わります。アースライト・スターボウは射線上の地面をガラス化した溝に変えます。
- 有珠：通常攻撃では童謡の黒つぐみを2〜4羽放ちます。ディドル・ディドルは青いガラスの猫鈴を宙に鳴らし、夜を深くします。月の油フラット・スナークは空を緑の月光に染め、ワンダースナッチは白い霧で空を覆って赤い爪で引き裂きます。
- 橙子：太陽のルーンを地面一面に刻み、柱と日輪を立てます。宝具では、倒した魔術師から奪った魔術刻印が蝶の羽と花の形で背後に開きます。

| | |
| --- | --- |
| ![スターマイン](docs/images/aoko_starmine.jpg) | ![第五魔法](docs/images/aoko_fifth_magic.jpg) |
| ![アースライト・スターボウ](docs/images/aoko_starbow.jpg) | ![ディドル・ディドル](docs/images/alice_diddle.jpg) |
| ![橙子の魔術刻印](docs/images/touko_crests.jpg) | |

## 地形破壊

強力な宝具は地面にクレーターや溝を作ります。エクスカリバーは射線に沿ってガラス化した溝を、カルナは溶岩の縁がついたクレーターを、ギルガメッシュは影の焼け跡を残します。飛び散るブロックは本物のブロックの見た目で描画されます。

壊れた地形は既定では45秒後に下から元に戻り、ワールドを保存して閉じても復元の予定は残ります。チェストなどのブロックエンティティ、岩盤、黒曜石ほど硬いブロック、水や溶岩の源は壊しません。ゲームルール `mobGriefing` がオフのワールドや、他のModがモブによる破壊を止めている場合も地形は壊れません。

## 設定とマルチプレイ

設定はModの設定画面から変更できます。サーバーの設定はワールドごとに `serverconfig/grailwar-server.toml` に保存され、マルチプレイでは全員に同じ値が適用されます。画面演出の設定はプレイヤーごとに `config/grailwar-client.toml` に保存されます。以前の `grailwar-common.toml` は使われなくなりました。

| 種類 | 項目 |
| --- | --- |
| サーバー（ワールドごと） | 宝具による地形破壊、クレーターの大きさ、地形の復元（秒、0で復元しない）、焦土の縁、1回の破壊ブロック数、プレイヤーへのサーヴァントのダメージ、はぐれサーヴァントの体力と出現確率、令呪の再生時間、サーヴァントの再現界時間 |
| クライアント（プレイヤーごと） | シネマティックバー、画面の揺れ、画面の閃光、宝具の空と色調、インパクトフレーム、宝具カットイン、ブロックの破片 |

専用サーバーでも動作します。地形破壊はサーバーで処理されて全員に同じ形で見え、破片や画面演出は各プレイヤーの設定に従います。

## 場所と構造物

新しいチャンクには遊園地、人形工房、霊脈観測所、柳洞寺、砂漠の教会やスノーフィールドの観測所が生成されます。コマンドを使える環境では場所を検索できます。

```mcfunction
/locate structure grailwar:misaki_amusement_park
/locate structure grailwar:misaki_puppet_workshop
/locate structure grailwar:fuyuki_observatory
/locate structure grailwar:ryuudou_temple
/locate structure grailwar:snowfield_church
/locate structure grailwar:snowfield_outpost
```

冬木市は640×576ブロック（ほぼ1ブロック＝1m）の街で、管理者権限のコマンドで建設します。90枚のタイルを1ティックずつ置くので、完成まで数十秒かかります。座標を省くと、自分の立ち位置が冬木大橋の西詰めになるように配置されます。スノーフィールドも同じ仕組みの704×640ブロックの街で、座標を省くと中心街の交差点に立つ位置で配置されます。完成後は名所へ移動できます。

```mcfunction
/grailwar district fuyuki
/grailwar district fuyuki <北西角のx y z>
/grailwar district goto fuyuki emiya_residence
/grailwar district snowfield
/grailwar district goto snowfield desert_scar
/grailwar district misaki_park
/grailwar district goto misaki_park ferris_wheel
/place template grailwar:ryuudou_temple ~ ~-3 ~
```

三咲の遊園地は256×256ブロックの廃遊園地です。城門、日輪のルーンを刻んだレンガ広場と時計塔、高さ約56mの観覧車、宙返りとらせんのあるコースター、メリーゴーラウンド、コーヒーカップ、フリーフォール、お化け屋敷、ガラスの迷路のミラーハウスがあります。名所は `spawn`、`plaza`、`ferris_wheel`、`roller_coaster`、`carousel`、`teacups`、`drop_tower`、`haunted_house`、`mirror_house`、`park_echo`、`mirror_echo` です。

| | |
| --- | --- |
| ![三咲の遊園地](docs/images/misaki_park.jpg) | ![夜の観覧車](docs/images/misaki_night.jpg) |
| ![冬木市](docs/images/fuyuki.jpg) | |

遊園地の標識やスノーフィールドの観測標から、専用のイベントを開始できます。建物、演出、魔術の一部はMinecraftのゲームプレイに合わせた縮尺・挙動です。

詳しくは[冬木市・三咲の遊園地と魔術](docs/worlds_mahoyo.md)と[スノーフィールド](docs/strange_fake.md)を参照してください。

## 開発

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
.\gradlew.bat runServer
```

`.\gradlew.bat runGameTestServer` は、全サーヴァントの全アクションを試験用の闘技場で自動実行し、例外が出ないことと標的にダメージが入ることを確かめます。実機でのアクション確認には `.\gradlew.bat runAutotest -Ponly=audit -PautotestDir=build/audit` を使えます。`cutin-review`（カットイン）、`terrain-review`（地形破壊と復元）、`mahoyo-magic`（青子と有珠の魔術）、`misaki-park`（遊園地）なども同じ方法で撮影できます。宝具の演出を1体ずつ撮影するには `-Ponly=np-gallery`（一部だけなら `-Ponly=np-gallery:arthur,karna`）を使います。地区の構造物データは `python tools/gen_locations.py`、柳洞寺は `python tools/gen_ryuudou.py` で生成できます。

## ライセンスとクレジット

このリポジトリには現在ライセンスファイルがありません。原作とキャラクターはTYPE-MOONおよび各権利者に帰属します。Minecraft、NeoForge、GeckoLibの各プロジェクトに感謝します。
