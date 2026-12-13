# Battle Mobs (Minecraft 1.20.1 / Forge 47)

将棋の駒 / ウェポンボール / agar.io / slither.io / arras.io をモブとして追加。

## 入手・スポーン
- クリエイティブタブ「Battle Mobs」のスポーンカード(空中右クリックでチーム切替、ブロック右クリックでスポーン)
- `/bm <family> <variant> [team] [count]` (family: shogi, weaponball, agar, slither, arras)
  - shogi team: 0=味方 1=敵 / weaponball team: 0=全敵対(同種も攻撃) 1=同種は攻撃しない / arras team: 0青 1赤 2緑 3紫

## 共通
- 他modを含む全モブと相互に敵対(羊など攻撃手段が無いモブからは敵対されないが、こちらは攻撃する)。
- agar/slither にチームは無し(agarは分裂体同士のみ味方)。

## ビルド
`./gradlew build` (JDK17) → `build/libs/battlemobs-1.0.0.jar`
