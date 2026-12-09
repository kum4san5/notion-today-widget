# notion-today-widget（今日の3つ）— 開発コンテキスト

> 2026-12-09｜フォーク済み。ビルド→署名付きAPKのRelease配布まで完了。見た目は未着手。

## 再開メモ（上書き更新・30行以内）
- 目的：Notion「今日の3つ」をAndroidホーム画面に出し、端末だけで完了にできる。今回は「ビルドが通り、APKをダウンロードできる」まで。
- 現在地：フォーク・署名設定・Actions・AGENTS/CLAUDE/フックを main に反映済み。Actions成功（2026-12-09）、Releases `latest` にAPK公開。署名鍵はPC（リポジトリ外）に作成、Secrets登録済み（有効期限2056年）。
- 決定と承認範囲：pushは承認済み。鍵の変更は要承認。Notionトークンは扱わない（アプリ設定で端末に入力）。
- 検証：Actions成功・APK(約4.4MB)の配信は確認。署名の検証と実機インストール・上書き更新は未確認。
- 次の行動：①実機で導入し上書き更新を確認 ②Notion DB「今日の3つ」の接続確認 ③見た目（D案）は別依頼。
- 阻害要因：なし。
- 参照：[AGENTS.md](AGENTS.md)／[build.yml](.github/workflows/build.yml)／元：https://github.com/IsaacLP/notion-tasks-widget

## 目的・対象
- 使う人：自分（PO兼利用者）。1日の最重要3件をホーム画面で見て、その場で完了にする。
- 読むNotion DB：**「今日の3つ」**
  | 用途 | プロパティ名 |
  |---|---|
  | 日付 | 日付 |
  | ステータス | ステータス |
  | 完了の値 | 完了 |
- 範囲外（今回）：見た目の変更、Play Store公開、複数DB、iOS。

## デザイン方針
- まず **D案（B案とC案の中間）** で作る。
- B・Cは後から**設定画面で切り替え**できる構造にする（見た目は設定値で分岐。今は未実装）。
- 見た目は Glance で表現できる範囲に限る（AGENTS.md参照）。

## 受け入れ条件（今回）
| ID | 条件 | 確認方法 |
|---|---|---|
| AC-1 | main へのpush（またはタグ）でActionsが成功し、署名済みAPKが生成される | Actionsの結果 |
| AC-2 | GitHub ReleasesからAPKをダウンロードできる（URLが固定） | Release URLを開く |
| AC-3 | 署名が固定鍵で、2回目以降のビルドを上書きインストールできる（versionCodeが増える） | `apksigner verify` と端末での上書き |
| AC-4 | 失敗例：Secrets未設定ならビルドが明確なエラーで止まる | Actionsログ |
| AC-5 | 鍵・トークンがリポジトリとログに無い | 差分・ログ確認 |
| AC-6 | 元のLICENSE（MIT）と著作権表示が残っている | LICENSEの確認 |

## 構成・技術
- Kotlin + Jetpack Glance（AppWidget）、DataStore、WorkManager、OkHttp。minSdk 26 / compileSdk 35 / Gradle 8.11 / AGP 8.7.3。
- 署名：固定のPKCS12鍵（alias=`release`）。Secrets `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` からCIで復元。鍵が無いローカルはdebug鍵。
- 配布：`main` push → 先行リリース `latest`、`v*` タグ → そのタグのRelease。versionCode＝Actionsの実行番号。
- applicationId は元のまま `com.notionwidget`（変更は別途判断。変えると既存インストールと別アプリ扱い）。

## ブランチ・リスク
- 経路：feature-* → dev → test → main（D-02）。mainへのpushで自動的にAPKが公開される。
- 鍵を失う／変えると上書き更新不可。鍵のバックアップはユーザー管理（リポジトリに置かない）。
- 元アプリのRelease APKとは署名が違うため入れ替え時はアンインストールが必要。
- 未確認：Actionsの初回実行、実機への導入。
