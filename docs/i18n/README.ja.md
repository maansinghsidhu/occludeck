<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="OccluDeck アイコン" />
</p>

# OccluDeck（オクルデック）

> **ワンタップ図解自動穴埋め＆ノートスナップ対応 FSRS-5 暗記カードスタジオ — 100% オフライン・広告ゼロ・オープンソース。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**パッケージ ID:** `io.appfactory.occludeck` · **バージョン:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **技術構成:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck フィーチャーグラフィック" />
</p>

---

## ビジュアル設計とサーフェス

OccluDeck は **触覚的なインデックスカード・デスク**（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）を軸に設計され、**Young Serif**・**IBM Plex Sans**・**IBM Plex Mono**（すべて SIL OFL ライセンスでオフライン同梱）を組み合わせています：

| ライトモード — 温かなアラバスターデスク | ダークモード — 濃墨グラファイトデスク | 触覚マイクロインタラクション |
| :--- | :--- | :--- |
| 落ち着いた下敷き（`#EFE9DB`）上の温かなアラバスターカード（`#FAF7F0`）、アーカイブインク（`#1E3A5F`）、深紅のマージン罫線（`#C81E3A`）。 | マットな黒板（`#0D0F12`）上の深墨グラファイトカード（`#14161A`）、発色良いインク（`#9DB9E0`）、ハイライト深紅（`#FF6B81`）。 | スプリング物理の 3D カード反転、深紅マスクのめくり演出、FSRS 評価ボタン（`もう一度`・`難しい`・`普通`・`簡単`）の明瞭な触覚フィードバック。 |

### Android ネイティブ連携
- **対話型 Glance 復習ウィジェット (`ReviewWidgetReceiver`)**: ホーム画面から直接、期限カードの枚数確認・カード反転・FSRS 評価が可能。
- **Android 共有ターゲット (`ACTION_SEND image/*`)**: ギャラリーやブラウザ、メッセージアプリから画像や図解をそのまま穴埋めスタジオへ送信。
- **静的アプリショートカット (`shortcuts.xml`)**: アイコン長押しで「期限カードを学習」または「新しい図解」へ即時ジャンプ。
- **CameraX 撮影＆オフライン音声リコール**: 歪み補正付き撮影と端末内音声認識によるハンズフリー学習に対応。

---

## 無料機能 vs Pro 機能

FSRS-5 スケジューリング、手動画像穴埋め、Markdown/LaTeX、`.apkg` 入出力、Glance ウィジェットはすべて無料です。**プラン・定期購入** または **設定 → 開発者・プレビュー** からすべての Pro 機能をローカルで試用できます。

| 機能 | 無料 | Pro（100% 端末内処理） |
| :--- | :---: | :---: |
| FSRS-5 間隔反復スケジューラ、保持曲線、84 日間ヒートマップ | 対応 | 対応 |
| CameraX 撮影＋手動穴埋めスタジオ（ピンチズーム、すべて／1 つ隠す） | 対応 | 対応 |
| フル Markdown＋オフラインインライン LaTeX 数式描画 | 対応 | 対応 |
| Anki `.apkg` 双方向入出力＆ローカル JSON バックアップ | 対応 | 対応 |
| Glance ホームウィジェット、共有ターゲット（`image/*`）、ショートカット | 対応 | 対応 |
| システム／ライト／ダークテーマ＋Material You 動的アクセント | 対応 | 対応 |
| ワンタップ図解自動穴埋め（テキストラベル自動検出） | — | 対応 |
| ノートスナップ→一問一答カード変換（Q&A・Cloze 自動生成） | — | 対応 |
| 複数ページ一括デッキ作成（1〜20 枚・重複カード検出付き） | — | 対応 |
| オフライン音声リコール採点（端末内音声認識＆意味類似度） | — | 対応 |

---

## プライバシー保証（`foss` 版 vs `play` 版）

| 項目 | `foss` 版（F-Droid / IzzyOnDroid / GitHub） | `play` 版（Google Play） |
| :--- | :--- | :--- |
| **ネットワーク** | **`INTERNET` 権限ゼロ** — マニフェストレベルで完全オフライン | **オフラインファースト** — 学習・OCR・FSRS はネット不要で動作 |
| **OCR エンジン** | **100% オープンソース** Apache-2.0 **Tesseract4Android** (`4.9.0`) | 端末内完結の **Google ML Kit Text Recognition v2** |
| **アカウント** | **アカウント不要・ログイン壁なし**（完全ローカル） | **登録強制なし** — 設定から任意で Google／メール連携可能 |
| **クラウド分離** | なし — Firebase／Google Play 開発者サービス非同梱 | 隔離テナント（`occludeck-4ss37`）＆ Firestore（`occludeck`）＋完全削除 |
| **広告・追跡** | **広告ゼロ・SDK ゼロ・解析ゼロ** | **広告ゼロ・SDK ゼロ・解析ゼロ** |
| **データ主権** | デッキ・マスク・学習ログはローカルの Room＆DataStore に保存 | ローカル保存優先＋`.apkg`/JSON エクスポート＆任意同期 |

---

## デュアルフレーバー構成（`foss` vs `play`）

配布先ごとの依存関係は [`app/build.gradle.kts`](../../app/build.gradle.kts) のフレーバー次元で厳格に分離されています：

- **`foss` (`app/src/foss/`)**: **F-Droid**・**IzzyOnDroid**・**GitHub Releases** 向けの再現可能な Apache-2.0 ビルド（`Tesseract4Android 4.9.0` 使用、Firebase 非同梱、`android:allowBackup="false"`）。
- **`play` (`app/src/play/`)**: `src/main/` インターフェースの背後に **ML Kit Text Recognition v2**・**Credential Manager**・**Firebase Auth**・**Cloud Firestore** を実装し、`google-services.json` 不在時は自動でローカルプレビューにフォールバックします。

---

## ソースからのビルド

**JDK 17** と **Android SDK 35**（`compileSdk = 35`、`minSdk = 26`）が必要です。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
