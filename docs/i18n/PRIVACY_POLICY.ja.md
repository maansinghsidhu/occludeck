# OccluDeck（オクルデック）— プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージ ID:** `io.appfactory.occludeck`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内処理の学習と OCR を最優先
FSRS-5 間隔反復スケジューリング、画像穴埋めマスク編集、図解の自動穴埋め、Snap-Notes 抽出、オフライン音声採点はすべて **100% お使いの端末内で実行** されます。任意でクラウド同期を有効にしない限り、図解や写真・学習履歴が端末外へ送信されることはありません。

## 2. 広告ゼロ・トラッキングゼロ
OccluDeck には **広告 SDK**、**行動解析**、**サードパーティ製トラッキングライブラリ** は一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` 版）
F-Droid・IzzyOnDroid・GitHub Releases で配布されるオープンソースの `foss` ビルドは **`INTERNET` 権限を一切宣言せず**、Apache-2.0 の **Tesseract4Android** OCR を使用します。デッキ・画像・復習履歴はすべて端末内の Room および DataStore にのみ保存されます。

## 4. 任意のクラウド同期（`play` 版）
アカウントへのサインインは完全に任意です。Google Play 版は端末内完結の **Google ML Kit Text Recognition v2** を同梱し、初期状態ではローカル保存のみで動作します。**設定 → アカウントとクラウド同期** から Google またはメールでサインインした場合に限り、バックアップされたデッキスナップショットのみが専用の隔離クラウド領域（Identity Platform テナント `occludeck-4ss37` および Firestore データベース `occludeck`）へ同期されます。**設定** からいつでもワンタップでログアウトまたはアカウントと同期データの完全削除が可能です。

## 5. データの所有権とポータビリティ
学習データは常にあなた自身の管理下にあります：
- 標準的な **Anki `.apkg`** 形式で双方向にインポート／エクスポート可能。
- **設定** から完全なローカル **JSON** バックアップのエクスポートや復元を実行可能。
- アプリ内から直接ローカルデータの消去やクラウドアカウントの完全削除が可能。
