# OccluDeck（遮卡记忆）— 隐私政策

**最后更新:** 2026-12-03 · **应用包名:** `io.appfactory.occludeck`

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 本地设备学习与 OCR 优先
FSRS-5 间隔重复调度、图像遮挡遮罩编辑、图表自动遮挡、Snap-Notes 提取及离线语音评分均 **100% 在你的设备上运行**。除非你主动开启可选的云端同步，否则图表、照片、遮罩和学习记录绝不会离开你的手机。

## 2. 零广告与零追踪
OccluDeck 不包含**任何广告 SDK**、**行为分析**或**第三方追踪库**。

## 3. 开源离线模式（`foss` 变体）
开源 `foss` 构建版本（发布于 F-Droid、IzzyOnDroid 和 GitHub Releases）**不声明任何 `INTERNET` 网络权限**，并使用 Apache-2.0 协议的 **Tesseract4Android** OCR。牌组、媒体文件和复习日志仅保存在本地 Room 与 DataStore 中。

## 4. 可选云端同步（`play` 变体）
账号登录完全可选。Google Play 版本内置设备端 **ML Kit Text Recognition v2**，默认仅本地存储。仅当你在 **设置 → 账号与云端同步** 选择使用 Google 或邮箱登录时，备份的牌组快照才会同步到你隔离的 OccluDeck 云工作区（Identity Platform 租户 `occludeck-4ss37` 与 Firestore 数据库 `occludeck`）。你随时可在**设置**中一键退出登录或永久删除云端账号及同步数据。

## 5. 数据所有权与可迁移性
你始终对自己的学习资料拥有完全控制权：
- 随时双向导入和导出标准 **Anki `.apkg`** 牌组，无任何锁定。
- 直接在**设置**中导出或恢复完整的本地 **JSON** 备份。
- 直接在应用内清除本地数据或永久删除云端账号。
