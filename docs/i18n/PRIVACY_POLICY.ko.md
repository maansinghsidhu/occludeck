# OccluDeck (오클루덱) — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.occludeck`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 온디바이스 학습 및 OCR 우선
FSRS-5 간격 반복 스케줄링, 이미지 가리기 마스크 편집, 도해 자동 가리기, Snap-Notes 추출 및 오프라인 음성 채점은 **100% 기기 내에서 실행**됩니다. 선택적 클라우드 동기화를 켜지 않는 한 도해, 사진, 마스크 및 학습 기록은 기기 밖으로 나가지 않습니다.

## 2. 광고 없음 및 추적기 없음
OccluDeck에는 **광고 SDK**, **행동 분석**, **서드파티 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈 소스 오프라인 모드 (`foss` 변형)
오픈 소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한을 전혀 선언하지 않으며** Apache-2.0 **Tesseract4Android** OCR을 사용합니다. 덱, 미디어, 학습 기록은 로컬 Room 및 DataStore에만 저장됩니다.

## 4. 선택적 클라우드 동기화 (`play` 변형)
계정 로그인은 완전히 선택 사항입니다. Google Play 빌드는 기기 내 **ML Kit Text Recognition v2**를 탑재하며 기본으로 로컬에 저장합니다. **설정 → 계정 및 클라우드 동기화**에서 Google 또는 이메일로 로그인한 경우에만 백업된 덱 스냅샷이 전용 격리 공간(`occludeck-4ss37` / Firestore `occludeck`)과 동기화됩니다. **설정**에서 언제든지 로그아웃하거나 계정과 동기화 데이터를 영구 삭제할 수 있습니다.

## 5. 데이터 소유권 및 이동성
언제든 학습 자료에 대한 완전한 소유권을 유지합니다:
- 표준 **Anki `.apkg`** 덱을 양방향으로 자유롭게 가져오기/내보내기할 수 있습니다.
- **설정**에서 전체 로컬 **JSON** 백업을 바로 내보내거나 복원할 수 있습니다.
- 앱 내부에서 직접 로컬 데이터를 지우거나 클라우드 계정을 영구 삭제할 수 있습니다.
