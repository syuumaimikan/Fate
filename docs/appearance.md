# キャラクターの外見

NeoForge 1.21.1 で召喚・スポーンできる61体を対象にしている。人型59体の頭、体、腕、脚は Minecraft の Classic プレイヤーと同じ寸法で、髪や鎧は64×64のピクセル画と薄い上着レイヤーで描いた。武器は手に固定する立体モデルを使う。ペイルライダーとフンババはそれぞれ影と怪物の造形を持つ。

| 系列 | 外見に反映した要素と資料 |
|---|---|
| 『Fate/strange Fake』 | エルキドゥの長い緑髪と白い長衣、ギルガメッシュの金髪、金の肩甲と赤い外套は添付画像を参照。リチャードの髪の赤い差し色、ヒッポリュテの赤髪と紫の衣装、ペイルライダーの黒い靄を反映した。[公式キャラクター紹介](https://fatesf-anime.com/character/)・[公式ビジュアル集](https://fatesf-anime.com/visual_gallery/) |
| 『Fate/stay night』・『Heaven’s Feel』 | アーチャーの白髪・赤い外套と双剣、ライダーの長い紫髪と目隠し、セイバーオルタの黒い鎧と赤い差し色を反映した。[アニメ『Unlimited Blade Works』公式](https://www.aniplex.co.jp/lineup/fate-sn-ubw/)・[劇場版『Heaven’s Feel』キャラクター紹介](https://www.fate-sn.com/sp/story-chara/chara.html) |
| 『Fate/Zero』 | ディルムッドの二本の槍、イスカンダルの赤髪と毛皮の肩掛け、バーサーカーの暗い全身鎧を反映した。[公式キャラクター紹介](https://www.fate-zero.jp/characters/index.html) |
| 『Fate/Apocrypha』 | ジャンヌの編み髪と旗、カルナの白髪・金の鎧・赤い外套、アストルフォの桃色の編み髪、赤のセイバーの銀と赤の鎧を反映した。[公式キャラクター紹介](https://fate-apocrypha.com/character/) |
| 『Fate/EXTRA』・『Grand Order』 | ネロの赤と金、ガウェインの銀鎧、ロビンフッドの緑のフード、マシュの紫系の鎧と大盾を反映した。[『Last Encore』公式キャラクター紹介](https://fate-extra-lastencore.com/character/)・[『絶対魔獣戦線バビロニア』マシュ](https://anime.fate-go.jp/ep7-tv/tv/character/?chara=mash) |
| 『月姫』・『空の境界』・『魔法使いの夜』 | アルクェイドの金髪と白い上着、遠野志貴の眼鏡、両儀式の赤い上着と着物、久遠寺有珠の黒い衣装を反映した。[『月姫』公式](https://typemoon.com/products/tsukihime/)・[『空の境界』キャラクター紹介](https://www.asahi.co.jp/smp/anime/karano/chara.html)・[『魔法使いの夜』公式](https://www.typemoon.com/products/mahoyo/character.html) |

モデルとテクスチャは `python tools/roster_models.py` で再生成できる。対象を絞る場合は引数にIDを渡す。例は `python tools/roster_models.py enkidu gilgamesh`。絵を見比べる実機テストは `gradlew runAutotest -Ponly=roster -PautotestDir=build/roster-smoke` で起動し、5体ずつスクリーンショットを保存する。マスターNPCには未登録の実装があり、今回の61体は `ServantType` が参照するゲーム内登録分を指す。

スキンの単体PNGは `src/main/resources/assets/grailwar/textures/skin` にある。Classic スキンとして Minecraft で使える。遠目で見分けられるよう、瞳、前髪、襟、外套の色を少ないピクセルで描いた。エルキドゥの緑髪を白衣の背中まで伸ばし、ギルガメッシュの金鎧の背面には赤い外套を描いた。[NameMCのFateスキン一覧](https://ja.namemc.com/minecraft-skins/tag/fate)
