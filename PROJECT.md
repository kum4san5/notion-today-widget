# notion-today-widget（今日の3つ）— 開発コンテキスト

> 2026-12-09｜フォーク済み。ビルド→署名付きAPKのRelease配布まで完了。見た目は未着手。

## 再開メモ（上書き更新・30行以内）
- 目的：Notion「今日の3つ」をAndroidホーム画面に出し、端末だけで完了にできる。今回は「ビルドが通り、APKをダウンロードできる」まで。
- 現在地：署名付きAPKが `latest` に公開済み（診断ログ入り）。公開コミットの実メールをnoreplyへ書き換え済み（2026-12-12、承認済み）。端末側の更新反映は未確認。
- 決定と承認範囲：pushは承認済み。履歴書き換えは今回のみ承認。鍵の変更は要承認。Notionトークンは扱わない（端末の設定画面に入力）。
- 検証：Actions成功。APKにDiagLog含有を確認。完了ボタンの「No connection」は原因未特定（ログ待ち）。
- セキュリティ点検：allowBackup無効、外部公開はMain+ウィジェットのみ、通信はHTTPSのみ、ログにトークン・題名なし。トークンは端末内の非公開領域に平文保存（暗号化は未対応）。
- 次の行動：①端末で「Diagnostic log」を確認しCopy logを共有 ②原因を直す ③旧SHA経由の旧メール露出はGitHubサポートに削除依頼するか判断 ④見た目（D案）は別依頼。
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
