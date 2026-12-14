# Grail War

Minecraftで聖杯戦争と型月作品の戦闘を楽しむNeoForge向けModです。サーヴァントの召喚、契約、令呪、スキル、宝具、魔術、霊脈の争奪を実装しています。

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

冬木市は640×576ブロック（ほぼ1ブロック＝1m）の街で、管理者権限のコマンドで建設します。90枚のタイルを1ティックずつ置くので、完成まで数十秒かかります。座標を省くと、自分の立ち位置が冬木大橋の西詰めになるように配置されます。完成後は名所へ移動できます。スノーフィールドの地区はテンプレートとして配置できます。

```mcfunction
/grailwar district fuyuki
/grailwar district fuyuki <北西角のx y z>
/grailwar district goto fuyuki emiya_residence
/place template grailwar:snowfield_city ~ ~-5 ~
/place template grailwar:ryuudou_temple ~ ~-3 ~
```

遊園地の標識やスノーフィールドの観測標から、専用のイベントを開始できます。建物、演出、魔術の一部はMinecraftのゲームプレイに合わせた縮尺・挙動です。

詳しくは[冬木市・三咲の遊園地と魔術](docs/worlds_mahoyo.md)と[スノーフィールド](docs/strange_fake.md)を参照してください。

## 開発

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
.\gradlew.bat runServer
```

実機でのアクション確認には `.\gradlew.bat runAutotest -Ponly=audit -PautotestDir=build/audit` を使えます。地区の構造物データは `python tools/gen_locations.py`、柳洞寺は `python tools/gen_ryuudou.py` で生成できます。

## ライセンスとクレジット

このリポジトリには現在ライセンスファイルがありません。原作とキャラクターはTYPE-MOONおよび各権利者に帰属します。Minecraft、NeoForge、GeckoLibの各プロジェクトに感謝します。
