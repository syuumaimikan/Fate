# 冬木・スノーフィールド・三咲

NeoForge 1.21.1 の空き地に、管理者権限で以下のテンプレートを配置できる。地点はテンプレートの北西角。地面を含む範囲にブロックを置くので、建築済みのワールドでは対象範囲を確認する。

冬木市（64×64のタイル90枚）とスノーフィールド（110枚）はタイルに分かれた地区で、`/grailwar district fuyuki` や `/grailwar district snowfield` がサーバーティックごとに1タイルずつ処理する。地表から上を空にして地面の下の穴を埋め、テンプレートを置き、最後にフェンス・板ガラス・塀・階段の接続を整える。川底や湖底の深さのため、地表は北西角の高さ（ワールドの下限より11ブロック以上上）になる。座標を省くと、実行者の位置が冬木では冬木大橋の西詰め、スノーフィールドでは中央大通りと大通りの交差点になる。完成した位置はディメンションごとに保存され、`/grailwar district goto <地区> <名所>` で移動できる。冬木の名所は `spawn`、`fuyuki_bridge`、`emiya_residence`、`tohsaka_residence`、`matou_residence`、`homurahara_academy`、`miyama_shopping_street`、`ryuudou_temple`、`shinto_station`、`shinto_towers`、`shinto_mall`、`central_park`、`fuyuki_church`、`fuyuki_port`、`fuyuki_hospital` など。スノーフィールドの名所は `snowfield_downtown`、`grand_hotel`、`city_hall`、`police_hq`、`snowfield_hospital`、`casino_strip`、`city_church`、`high_school`、`snowfield_lake`、`forest_lodge`、`northern_canyon`、`desert_motel`、`desert_scar` など。地区は `tools/gen_cities.py <fuyuki|snowfield>` で生成する（`--preview <png>` で上面図を出力）。

| 場所 | 配置コマンド | 平面の大きさ |
|---|---|---|
| 冬木市 | `/grailwar district fuyuki [北西角]` | 640×576 |
| スノーフィールド | `/grailwar district snowfield [北西角]` | 704×640 |
| 三咲の遊園地とミラーハウス | `/place template grailwar:misaki_amusement_park ~ ~-3 ~` | 116×118 |
| 橙子の工房 | `/place template grailwar:misaki_puppet_workshop ~ ~-3 ~` | 46×38 |

新規チャンクの平原・ヒマワリ平原・草地には、遊園地か工房が生成される場合がある。`/locate structure grailwar:misaki_amusement_park` と `/locate structure grailwar:misaki_puppet_workshop` で探せる。

## 街と戦闘

- **冬木市**。幅72ブロックの未遠川が街を分け、西の深山町には円蔵山の山門・本堂・五重塔を持つ柳洞寺、武家屋敷の衛宮邸（道場・土蔵・池）、高台の遠坂邸、蔦に覆われた間桐邸、4階建て校舎と時計塔・体育館・弓道場・プールのある穂群原学園、ガラス屋根の商店街、住宅街・アパート・神社・コンビニがある。赤いアーチの冬木大橋を渡ると新都で、高架線の新都駅と駅前ロータリー、高層ビル街、ショッピングセンター、中央公園、丘の上の教会と墓地、総合病院、団地、コンテナヤードとガントリークレーン・貨物船・灯台の冬木港が並ぶ。建物はほぼ1ブロック＝1mの縮尺で、地理は資料に沿っているが、個々の建物は原作の背景美術を写したものではなくオリジナルのデザイン。日本語と英語の看板がある。[劇場版『Heaven’s Feel』公式](https://www.fate-sn.com/1st/story-chara/) [冬木市の地理資料](https://www.tmdict.com/ja/fu.fuyuki-city) [冬木市の地名と区画](https://typemoon.wiki.cre.jp/wiki/%E5%86%AC%E6%9C%A8%E5%B8%82)
- **スノーフィールド**。砂漠と森に囲まれた米国西部の新興都市。中央大通りとスノーフィールド大通りが交わる中心街に高層ビル群とグランドホテル、市庁舎、市警察本部、中央病院があり、南のカジノ街にはネオンのカジノとリゾートタワーが並ぶ。周囲には住宅街（板張りの家と日干し煉瓦風の家）、伝道所風の教会と墓地、高校とフットボール場、ショッピングプラザ、倉庫と給水塔、貨物線がある。北は赤い岩の渓谷、西は針葉樹の森（ロッジ、ストーンサークル、火の見櫓）、東は湖と湿地（マリーナ、木道）、南は砂漠（ガソリンスタンド、ダイナー、モーテル、岩山）。建物はほぼ1ブロック＝1mで、地理は資料に沿っているが、個々の建物はオリジナルのデザイン。霊脈の支点は警察本部、病院、カジノ、森のストーンサークルの4か所。南の砂漠の傷跡にある観測標を右クリックするとギルガメッシュとエルキドゥの戦闘の残響を再生する。二つの光が衝突し、金色の柱、空の輪、地面の衝撃が順に出る。[原作小説の地理描写](https://dengekibunko.jp/novecomi/novel/16818622171253245777/16818622171253670848.html) [『Whispers of Dawn』公式映像](https://www.youtube.com/watch?v=EpLKseoUV6Q&t=364s) [衝突の映像](https://www.youtube.com/watch?v=I-ypQw7v3_4&t=98s)
- **遊園地戦**。広場の緑の「遊園地の残響」を素手で右クリックすると、青子が月を見破る。魔弾を止めた氷が、霧を集める層と魔力を砲身に戻す層の働きで徐々に削られ、最後の魔弾が月を貫く。残った人形の攻撃と、砕けた月から落ちる緑色の油を避ける。油が落ちる場所は地面の術式で確認できる。広場から東へ進むとコースター、振り子塔、バンパーカー棟がある。[原作ゲームの遊園地戦 21:05](https://www.youtube.com/watch?v=6PSfF8X0J00&t=1265s) [原作第5章の場面](https://tri-hermes.org/Novels/Mahoyo/Chapter5-II.html) [劇場版最終予告 1:06](https://www.youtube.com/watch?v=k1jyM2kSBzA&t=66s)
- **青子人形戦と工房戦**。遊園地南側のミラーハウスで、青い「鏡の間の残響」を調べると青子人形と戦う。工房では茶色の「工房の残響」を調べ、人形二体、ルーン石三つ、黄金のベオウルフの順に倒す。工房の床が発光したら離れる。[青子人形戦 2:44](https://www.youtube.com/watch?v=2q6PZ4kcsgk&t=164s) [橙子戦 3:07](https://www.youtube.com/watch?v=VVxOMH2RRis&t=187s) [原作ゲームの章別資料](https://tsukikan.com/mahoyo/story)
- **霊地・結界**。支点を素手で右クリックし、支点の近くに約5秒留まると掌握できる。敵対プレイヤーが近くにいると進行が戻る。所有者側がアメジストの欠片を使うと、60秒の侵入検知結界が張られる。敵対者は支点にハサミを3回使うと切断できる。所有者は1回で解除できる。掌握中のマスターには近くにいる間、魔力回復が加わる。支点はアメジストの欠片、銅インゴット、磨かれた深層岩で作れる。

## 魔術と宝具

| 術者 | 実装した作用と演出 |
|---|---|
| 蒼崎青子 | 魔弾スナップ、圧縮弾ドロウ、足元に残るスターマイン、四小節のマジック・ブロウ。宝具「逆行銀河・赤方偏移」は攻撃せずスーパー青子へ変身し、次の宝具は「アースライト・スターボゥ」に変わる。星空と白い花、六つの魔法陣、光線を表現し、光線は地形に遮られる。変身後も既存スキルは変化しない。 |
| 久遠寺有珠 | ディドルディドル、午睡の鏡、おしゃべり双子、テムズトロル、ロスト・ロビン・ロンドに加え、24羽の黒鶫とスクラッチ・ダンプティを使える。黒鶫は敵を発光で知らせる。ダンプティの卵は標的が目をそらすと落ち、凝視していても制限時間が来ると割れる。「薔薇の猟犬」は白い霧と暗い影を召喚し、影の顔を捉えられない敵を攻撃する。 |
| 蒼崎橙子 | 炎のルーン、戦う自動人形、視線を合わせた相手への積重魔眼、有珠の夜の饗宴を消す太陽のルーン、黄金のベオウルフの召喚。致命傷から一度立て直す自画像の効果には再使用時間がある。 |

有珠の追加プロイはしゃがみながらスキル1・2を使う。通常時は既定の `Alt+1`／`Alt+2`、憑依中は `1`／`2` が対応する。しゃがみながら宝具キーの `V` を押すとワンダースナッチ、通常の `V` はフラットスナークを発動する。[有珠のプロイ資料](https://typemoon.m.wiki.cre.jp/wiki/%E4%B9%85%E9%81%A0%E5%AF%BA%E6%9C%89%E7%8F%A0) [FGOのワンダースナッチ](https://www.youtube.com/watch?v=vaN-aFMy65I&t=135s)

青子の右腕は劇場版最終予告の0:57、姉妹戦の時の扱いは原作映像で確認した。有珠の宝具は指定のFGO映像で、0:11の点灯、0:14前後の空、0:38以降の落下を照合した。[劇場版最終予告](https://www.youtube.com/watch?v=k1jyM2kSBzA&t=57s) [青子と橙子の決戦](https://www.youtube.com/watch?v=VVxOMH2RRis) [FGOの月の油](https://www.youtube.com/watch?v=vaN-aFMy65I) [公式ゲームのキャラクター資料・画像](https://mahoyo-en.com/character/)

青子の変身と宝具の切り替えは[FGO公式の説明](https://news.fate-go.jp/2024/mahoyo_after_night_pu/)と[二つの宝具の映像](https://www.youtube.com/watch?v=Mr8Q3I1K9Ok)を参照。FGOの最大HP変化や変身後専用スキルは未実装。

街は資料で確認した主要施設を歩ける縮尺と配置にした。魔術はMinecraftの戦闘、召喚、結界に対応する形で実装した。青子の他者蘇生、有珠の個別プロイ全種、橙子の個別ルーン全種、街全域の路地や建物内部には未実装の範囲がある。[青子の術式資料](https://typemoon.wiki.cre.jp/wiki/%E8%92%BC%E5%B4%8E%E9%9D%92%E5%AD%90) [有珠のプロイ資料](https://typemoon.m.wiki.cre.jp/wiki/%E4%B9%85%E9%81%A0%E5%AF%BA%E6%9C%89%E7%8F%A0) [橙子の人形・ルーン資料](https://typemoon.wiki.cre.jp/wiki/%E8%92%BC%E5%B4%8E%E6%A9%99%E5%AD%90)

## 実機確認

`gradlew runAutotest -Ponly=locations -PautotestDir=build/location-release` はテスト用ワールドでテンプレートと冬木市の地区を配置する。遊園地戦の開始と完了、有珠の月の油とワンダースナッチの命中、冬木市の3つの霊脈支点・川・橋・海、スノーフィールドの4つの霊脈支点・湖・砂漠の傷跡と各地区の空撮、人形戦と工房戦の進行、霊地の掌握と結界の構築・解除を確認し、`screenshots/gwtest` に画像を保存する。

`-Ponly=fuyuki-expansion` にすると冬木市、`-Ponly=snowfield-district` にするとスノーフィールドの建設と撮影だけを行う。テンプレートの生成元は `tools/gen_locations.py`（冬木市とスノーフィールドは `tools/gen_cities.py`）、使い魔とマーカーの生成元は `tools/gen_mahoyo_assets.py`。

## 投擲と騎乗の宝具

- メドゥーサの「騎英の手綱」はペガサスに騎乗して上昇し、白青の光と羽根をまとって急降下する。青白い衝撃と破片は、劇場版の突撃を参考にした。[『Heaven’s Feel III』ライダー対セイバーオルタの映像](https://rutube.ru/video/398d94a65db56da147160ed07e86f41f/)
- クー・フーリンの宝具キーは投擲版の「突き穿つ死翔の槍」を発動する。飛翔する槍は着弾点から棘に分かれ、エミヤのロー・アイアスが間に合うと盾の位置で止まる。[アニメ『Unlimited Blade Works』第18話](https://www.fatestaynightusa.com/ubw/story/18.html) [ゲイ・ボルクの資料](https://typemoon.wiki.cre.jp/wiki/%E3%82%AF%E3%83%BC%E3%83%BB%E3%83%95%E3%83%BC%E3%83%AA%E3%83%B3)
- 呪腕のハサンの「妄想心音」は、右腕を標的へ伸ばして擬似心臓を掴み、手元に引き戻してから握り潰す。判定は射程と視線が通る標的1体に発生する。[妄想心音の設定](https://typemoon.fandom.com/wiki/Element)
- エミヤのスキル2は、投影したカラドボルグⅡを弓で放つ。飛翔した剣は着弾時に爆発する。[カラドボルグⅡと壊れた幻想](https://typemoon.wiki.cre.jp/wiki/%E3%82%A8%E3%83%9F%E3%83%A4)
- シエルの宝具は、FGO第1・第2再臨の[第七聖典・断罪死の映像](https://www.youtube.com/watch?v=ImSHpqz13EQ)を参考に、大型弩弓の展開と単体への一射を表現している。ゲーム内では通常の地形に遮られる。FGOの特攻・即死・防御無視などは未再現。
- アストルフォの[魔笛](https://www.youtube.com/watch?v=MHKxNyUybdQ)は音で敵を混乱させる宝具として表現し、魔術への対抗は別の[破却宣言](https://fate-apocrypha.com/sp/character/?chara=black_rider)に分けている。ゲーム内の書物は対象の有利な状態効果を解除し、キャスターの宝具を中断する簡略化された挙動。
- ジャンヌの[聖旗の宝具](https://www.youtube.com/watch?v=Vy4oXmNMK0o)は旗と光を掲げ、周囲の味方と本人に耐性を付与する。耐性を無視する特殊なダメージは防げない。
- モードレッドの[クラレント・ブラッドアーサー](https://www.tmdict.com/en/ki.clarent-clarent-blood-arthur)は兜を解除して赤い雷を放つ。兜の状態は保存され、雷は地形に遮られる。スキルによる兜の解除は弱体解除、防御強化、NP増加を伴う。
- カルナの[日輪よ、死に随え](https://www.youtube.com/watch?v=bj63nXyHPyk&t=133s)は黄金の鎧を捧げ、雷をまとった神槍を放つ。鎧が残る間は通常ダメージを10分の1に抑えるが、槍の顕現後は鎧と宝具を再使用できない。地面の熱と破片は演出であり、ブロック自体は変化しない。神性を持つ相手への特別な判定は未実装。
- [ロード・ログレス](https://www.youtube.com/watch?v=xyB0cX0GI0w)のエクスカリバー・エクセルススは前方へ光を放ち、近くの味方を回復・強化する。[河上彦斎](https://www.youtube.com/watch?v=GK8gqGRzvaQ)の抜刀・神威は月と草を背景に標的一体を斬り、納刀体勢では威力が上がる。FGOの特攻や無敵貫通、スキルの全効果は未再現。
- 両儀式の[唯識・直死の魔眼](https://www.youtube.com/watch?v=7zegWAE69YE)は対象に死の線を描き、短刀で一度だけ斬る。防御力とダメージ耐性を無視するが、FGOの確率即死・防御力低下は未実装。
