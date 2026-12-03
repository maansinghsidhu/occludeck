<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="OccluDeck 图标" />
</p>

# OccluDeck（遮卡记忆）

> **一键视觉图表自动遮挡与拍笔记生成 FSRS-5 记忆卡工作室 — 100% 离线、零广告、开源。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**应用包名:** `io.appfactory.occludeck` · **版本:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **技术栈:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck 宣传图" />
</p>

---

## 视觉设计与界面体验

OccluDeck 围绕 **触感索引卡桌面** 设计系统（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）打造，离线内置 **Young Serif**、**IBM Plex Sans** 与 **IBM Plex Mono**（均采用 SIL OFL 开源字体协议）：

| 浅色模式 — 暖雪花石桌面 | 深色模式 — 石墨墨水桌面 | 触感微交互 |
| :--- | :--- | :--- |
| 桌面垫板（`#EFE9DB`）上的暖雪花石卡片（`#FAF7F0`）、档案墨水（`#1E3A5F`）与带朱红页边线（`#C81E3A`）的横线纸张。 | 哑光黑板（`#0D0F12`）上的深石墨卡片（`#14161A`）、明亮墨水（`#9DB9E0`）与高光朱红遮罩（`#FF6B81`）。 | 弹簧物理 3D 翻卡动效、朱红遮罩揭开手势，以及 FSRS 评分按钮（`重来`、`困难`、`良好`、`简单`）的清脆震动反馈。 |

### Android 原生特色能力
- **交互式 Glance 桌面复习微件 (`ReviewWidgetReceiver`)**：直接在主屏幕查看待复习数量、翻面并完成 FSRS 评分。
- **Android 系统分享目标 (`ACTION_SEND image/*`)**：从相册、浏览器或聊天软件直接将教材照片或截图分享至图像遮挡工作室。
- **静态应用快捷方式 (`shortcuts.xml`)**：长按桌面图标直达「学习到期卡片」或「新建图表遮挡」。
- **CameraX 拍摄与离线语音回忆**：支持透视矫正拍照与基于本地语音识别的免提口述复习。

---

## 免费功能 vs Pro 进阶功能

FSRS-5 调度算法、手动图像遮挡、Markdown/LaTeX、`.apkg` 导入导出以及 Glance 桌面微件全部免费。你可随时通过 **订阅与方案** 或 **设置 → 开发者与预览** 在本地体验全部 Pro 能力。

| 功能 | 免费版 | Pro（100% 本地设备运行） |
| :--- | :---: | :---: |
| FSRS-5 间隔重复调度、记忆保留曲线与 84 天连续学习热力图 | 支持 | 支持 |
| CameraX 拍摄 + 手动图像遮挡工作室（双指缩放、全部隐藏 / 仅隐藏一个） | 支持 | 支持 |
| 完整 Markdown + 离线行内 LaTeX 数学公式渲染 | 支持 | 支持 |
| 双向 Anki `.apkg` 导入导出与本地 JSON 备份（零锁定） | 支持 | 支持 |
| Glance 桌面复习微件、分享目标（`image/*`）与桌面快捷方式 | 支持 | 支持 |
| 跟随系统 / 浅色 / 深色主题 + 可选 Material You 动态取色 | 支持 | 支持 |
| 一键视觉图表自动遮挡（自动识别文字标签与边界框） | — | 支持 |
| 拍笔记生成原子卡片（将笔记本/白板转为精炼 Q&A 与 Cloze 填空卡） | — | 支持 |
| 多页批量制卡构建器（后台处理 1–20 页并自动去重） | — | 支持 |
| 免提离线语音回忆评分（本地语音识别与语义相似度打分） | — | 支持 |

---

## 隐私保障（`foss` vs `play`）

| 保障维度 | `foss` 开源版 (F-Droid / IzzyOnDroid / GitHub) | `play` 商店版 (Google Play) |
| :--- | :--- | :--- |
| **网络权限** | **零 `INTERNET` 权限** — 清单层面严格强制离线 | **离线优先** — 核心学习、OCR 与调度无需网络 |
| **OCR 与视觉引擎** | **100% 开源** Apache-2.0 **Tesseract4Android** (`4.9.0`) | 内置设备端 **Google ML Kit Text Recognition v2** |
| **账号与登录** | **零账号 / 无登录墙**（纯离线 `PlatformAccountAuthRepository`） | **无强制注册** — 设置中可选 Google 或邮箱登录 |
| **云端隔离** | 无 — 不链接任何 Firebase 或 Google Play 服务 | 独立租户（`occludeck-4ss37`）与 Firestore（`occludeck`），支持一键删除账号 |
| **广告与追踪** | **零广告、零广告 SDK、零分析遥测** | **零广告、零广告 SDK、零分析遥测** |
| **数据所有权** | 牌组、遮罩、媒体与日志仅存本地 Room 与 DataStore | 本地存储优先，支持 `.apkg`/JSON 导出与可选云同步 |

---

## 双风味架构（`foss` vs `play`）

不同分发渠道的依赖在 [`app/build.gradle.kts`](../../app/build.gradle.kts) 中按 `distribution` 维度严格隔离：

- **`foss` (`app/src/foss/`)**：面向 **F-Droid**、**IzzyOnDroid** 与 **GitHub Releases** 的可重现 Apache-2.0 构建（`Tesseract4Android 4.9.0`，不含 Firebase/Play 服务，`android:allowBackup="false"`）。
- **`play` (`app/src/play/`)**：在 `src/main/` 接口背后集成 **ML Kit Text Recognition v2**、**Credential Manager**、**Firebase Auth** 与 **Cloud Firestore**；缺少 `google-services.json` 时自动回退为本地预览模式。

---

## 从源码构建

需要 **JDK 17** 与 **Android SDK 35**（`compileSdk = 35`、`minSdk = 26`）。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
