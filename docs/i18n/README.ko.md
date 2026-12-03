<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="OccluDeck 아이콘" />
</p>

# OccluDeck (오클루덱)

> **원탭 비전 도해 자동 가리기 & 스냅 노트 FSRS-5 플래시카드 스튜디오 — 100% 오프라인, 광고 없음, 오픈 소스.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**패키지 ID:** `io.appfactory.occludeck` · **버전:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **스택:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck 대표 그래픽" />
</p>

---

## 시각적 정체성 및 서피스

OccluDeck은 **촉각적 인덱스 카드 데스크** 디자인 시스템([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md))을 기반으로 **Young Serif**, **IBM Plex Sans**, **IBM Plex Mono** 서체(모두 SIL OFL로 오프라인 내장)를 조합합니다:

| 라이트 모드 — 따뜻한 알라바스터 데스크 | 다크 모드 — 흑연 잉크 데스크 | 촉각적 마이크로 인터랙션 |
| :--- | :--- | :--- |
| 데스크 패드(`#EFE9DB`) 위의 따뜻한 알라바스터 카드(`#FAF7F0`), 아카이브 잉크(`#1E3A5F`), 진홍 여백선(`#C81E3A`)의 줄노트 질감. | 무광 칠판(`#0D0F12`) 위의 깊은 흑연 잉크 카드(`#14161A`), 선명한 잉크(`#9DB9E0`) 및 형광 진홍 마스크(`#FF6B81`). | 스프링 물리 3D 카드 뒤집기, 진홍 가리기 마스크 벗기기 애니메이션, FSRS 평가 버튼(`다시`, `어려움`, `좋음`, `쉬움`)의 경쾌한 햅틱. |

### 네이티브 Android 편의 기능
- **대화형 Glance 복습 위젯 (`ReviewWidgetReceiver`)**: 홈 화면에서 바로 예정 카드 수 확인, 카드 뒤집기 및 FSRS 평가 가능.
- **Android 공유 대상 (`ACTION_SEND image/*`)**: 갤러리, 브라우저, 메신저에서 교재 사진이나 스크린샷을 바로 이미지 가리기 스튜디오로 공유.
- **정적 앱 바로가기 (`shortcuts.xml`)**: 런처 아이콘을 길게 눌러 *예정 카드 학습* 또는 *새 도해 가리기*로 즉시 이동.
- **CameraX 촬영 및 오프라인 음성 회상**: 원근 보정 촬영과 로컬 음성 인식을 통한 핸즈프리 말하기 복습 지원.

---

## 무료 vs Pro 기능

FSRS-5 스케줄링, 수동 이미지 가리기, Markdown/LaTeX, `.apkg` 가져오기/내보내기 및 Glance 위젯은 완전 무료입니다. **구독 및 요금제** 또는 **설정 → 개발자 및 미리보기**에서 모든 Pro 기능을 로컬로 직접 체험할 수 있습니다.

| 기능 | 무료 | Pro (100% 온디바이스) |
| :--- | :---: | :---: |
| FSRS-5 간격 반복 스케줄러, 기억 유지 곡선 및 84일 히트맵 | 지원 | 지원 |
| CameraX 촬영 + 수동 가리기 스튜디오 (핀치 줌, 모두 / 하나 숨기기) | 지원 | 지원 |
| 전체 Markdown + 오프라인 인라인 LaTeX 수식 렌더링 | 지원 | 지원 |
| Anki `.apkg` 양방향 가져오기/내보내기 및 로컬 JSON 백업 | 지원 | 지원 |
| Glance 홈 위젯, 공유 대상(`image/*`) 및 앱 바로가기 | 지원 | 지원 |
| 시스템 / 라이트 / 다크 테마 + 선택적 Material You 동적 강조색 | 지원 | 지원 |
| 원탭 비전 도해 자동 가리기 (텍스트 라벨 및 박스 자동 감지) | — | 지원 |
| 스냅 노트 → 원자형 카드 변환 (공책/칠판을 Q&A 및 Cloze 카드로) | — | 지원 |
| 다중 페이지 일괄 덱 빌더 (1~20페이지 일괄 처리, 중복 감지) | — | 지원 |
| 핸즈프리 오프라인 음성 회상 채점 (로컬 음성 인식 & 유사도 점수) | — | 지원 |

---

## 개인정보 보호 보장 (`foss` vs `play`)

| 보장 항목 | `foss` 변형 (F-Droid / IzzyOnDroid / GitHub) | `play` 변형 (Google Play) |
| :--- | :--- | :--- |
| **네트워크 접근** | **`INTERNET` 권한 0개** — 매니페스트 수준에서 완전 오프라인 | **오프라인 우선** — 학습, OCR 및 FSRS가 네트워크 없이 작동 |
| **OCR 엔진** | **100% 오픈 소스** Apache-2.0 **Tesseract4Android** (`4.9.0`) | 기기 내장 **Google ML Kit Text Recognition v2** |
| **계정 및 로그인** | **계정 없음 / 가입 벽 없음** (`PlatformAccountAuthRepository`) | **강제 가입 없음** — 설정에서 Google 또는 이메일 선택 연동 |
| **클라우드 격리** | 없음 — Firebase 및 Google Play 서비스 미포함 | 격리 테넌트(`occludeck-4ss37`) & Firestore(`occludeck`) + **계정 삭제** |
| **광고 및 추적기** | **광고 없음, 추적 SDK 없음, 분석 없음** | **광고 없음, 추적 SDK 없음, 분석 없음** |
| **데이터 소유권** | 덱, 마스크, 학습 로그는 로컬 Room 및 DataStore에 보관 | 로컬 우선 저장 + `.apkg`/JSON 내보내기 및 선택적 클라우드 동기화 |

---

## 이중 플레이버 아키텍처 (`foss` vs `play`)

배포판별 의존성은 [`app/build.gradle.kts`](../../app/build.gradle.kts)의 `distribution` 플레이버에 의해 엄격히 분리됩니다:

- **`foss` (`app/src/foss/`)**: **F-Droid**, **IzzyOnDroid**, **GitHub Releases**용 재현 가능 Apache-2.0 빌드 (`Tesseract4Android 4.9.0`, Firebase 미포함, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: `src/main/` 인터페이스 뒤에서 **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth**, **Cloud Firestore**를 제공하며 `google-services.json`이 없을 때는 자동으로 로컬 미리보기로 전환됩니다.

---

## 소스에서 빌드하기

**JDK 17** 및 **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`)가 필요합니다.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
