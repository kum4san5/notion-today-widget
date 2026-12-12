# AGENTS.md — notion-today-widget

共通ルールは `~/dev/agent-skills/AGENTS.md`（ブランチ規則 D-02 など）。ここは本案件だけの指示。目的・受け入れ条件・再開メモは [PROJECT.md](PROJECT.md)。

## コマンド
| 用途 | コマンド |
|---|---|
| ビルド（APK） | `./gradlew assembleRelease`（署名は下記。無ければdebug鍵） |
| 確認 | `./gradlew assembleDebug lint` |
| 実機/エミュレータ | `./gradlew installDebug` |

このPCにはJDK/Android SDKが無い。ビルドと確認は GitHub Actions（`.github/workflows/build.yml`）で行う。ローカルで回す場合は JDK 17 と Android SDK 35 を用意する。

## ビルドと秘密
- ビルドは GitHub Actions。`main` への push と `v*` タグで署名済みAPKを作り、GitHub Releases に置く。
- 署名鍵とトークンは GitHub Secrets（`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`）に置く。リポジトリ・ログ・チャットに入れない。`*.jks` `*.p12` はコミットしない（.gitignore済み）。
- 署名鍵は固定。変えると上書き更新できなくなるので、変更は承認を取る。
- このリポジトリは公開。コミットのメールは GitHub の noreply（`<id>+kum4san5@users.noreply.github.com`、リポジトリのローカル設定）を使い、実メール・トークン・端末情報を入れない。
- Notionのトークンはアプリの設定画面で端末に入力する。ソースにもAPKにも入れない。

## 実装の範囲
- 見た目は Jetpack Glance で表現できる範囲（`widget/TasksWidget.kt`）。Glance にない装飾（任意の角丸・グラデーション・影）は前提にしない。
- 見た目の変更は別依頼。ビルドと配布の変更で `widget/` の表示を変えない。
- 元リポジトリ（IsaacLP/notion-tasks-widget, MIT）の `LICENSE` と著作権表示は残す。
