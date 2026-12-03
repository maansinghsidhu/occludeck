<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="أيقونة OccluDeck" />
</p>

# OccluDeck (أوكلوديك)

> **استوديو بطاقات FSRS-5 مع الإخفاء التلقائي للرسوم بنقرة واحدة وSnap-Notes — 100% دون اتصال، بلا إعلانات، مفتوح المصدر.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**معرّف الحزمة:** `io.appfactory.occludeck` · **الإصدار:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **التقنيات:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="صورة OccluDeck التعريفية" />
</p>

---

## الهوية البصرية والأسطح

صُمم OccluDeck حول نظام **مكتب بطاقات الفهرسة اللمسي** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) بالجمع بين خطوط **Young Serif** و **IBM Plex Sans** و **IBM Plex Mono** (مدمجة دون اتصال برخصة SIL OFL):

| الوضع الفاتح — مكتب المرمر الدافئ | الوضع الداكن — مكتب حبر الغرافيت | التفاعلات الدقيقة اللمسية |
| :--- | :--- | :--- |
| بطاقات مرمر دافئة (`#FAF7F0`) فوق نشّاف مكتب (`#EFE9DB`)، وحبر أرشيفي (`#1E3A5F`)، وسطور بهامش قرمزي (`#C81E3A`). | بطاقات غرافيت عميق (`#14161A`) على لوح مطفي (`#0D0F12`) مع حبر مضيء (`#9DB9E0`) وقناع قرمزي (`#FF6B81`). | انقلاب ثلاثي الأبعاد بفيزياء نابضية، وكشف الأقنعة القرمزية، واهتزاز لمسي واضح لأزرار FSRS (`مجدداً`، `صعب`، `جيد`، `سهل`). |

### قدرات أندرويد الأصيلة
- **أداة Glance التفاعلية (`ReviewWidgetReceiver`)**: راجع عدد البطاقات المستحقة واقلبها وقيّمها وفق FSRS مباشرة من الشاشة الرئيسية.
- **هدف المشاركة في أندرويد (`ACTION_SEND image/*`)**: شارك أي صورة كتاب أو رسم توضيحي أو لقطة شاشة مباشرة إلى استوديو إخفاء الصور.
- **اختصارات التطبيق الثابتة (`shortcuts.xml`)**: اضغط مطولاً على الأيقونة للانتقال فوراً إلى *دراسة المستحق* أو *رسم جديد*.
- **التقاط CameraX والاستذكار الصوتي دون اتصال**: التقط رسوماً بتصحيح المنظور وتدرّب على التسميع الشفهي محلياً.

---

## المزايا المجانية مقابل Pro

جدولة FSRS-5 وإخفاء الصور اليدوي وMarkdown/LaTeX واستيراد وتصدير `.apkg` وأداة Glance كلها مجانية بالكامل. يمكنك تجربة جميع مزايا Pro محلياً عبر **الاشتراك والخطة** أو **الإعدادات ← المطور والمعاينة**.

| الميزة | مجاني | Pro (100% على الجهاز) |
| :--- | :---: | :---: |
| مجدول التكرار المتباعد FSRS-5 ومنحنيات الحفظ وخرائط السلسلة | نعم | نعم |
| التقاط CameraX + استوديو الإخفاء اليدوي (تكبير سلس، إخفاء الكل / واحد) | نعم | نعم |
| دعم Markdown كامل + معادلات LaTeX المضمنة دون اتصال | نعم | نعم |
| استيراد وتصدير Anki `.apkg` ثنائي الاتجاه ونسخ JSON محلي | نعم | نعم |
| أداة Glance الرئيسية وهدف المشاركة (`image/*`) واختصارات التطبيق | نعم | نعم |
| مظهر النظام / فاتح / داكن + لون Material You التفاعلي الاختياري | نعم | نعم |
| إخفاء تلقائي للرسوم بنقرة واحدة (اكتشاف التسميات النصية تلقائياً) | — | نعم |
| تحويل الملاحظات المصورة إلى بطاقات ذرية (Q&A وملء الفراغات) | — | نعم |
| منشئ الرزم الدفعي المتعدد الصفحات (1–20 صفحة مع كشف التكرار) | — | نعم |
| تقييم الاستذكار الصوتي دون اتصال (التعرف المحلي وحساب التشابه) | — | نعم |

---

## ضمان الخصوصية (`foss` مقابل `play`)

| الضمان | نسخة `foss` (F-Droid / IzzyOnDroid / GitHub) | نسخة `play` (Google Play) |
| :--- | :--- | :--- |
| **الوصول للشبكة** | **صفر إذن `INTERNET`** — دون اتصال صارم عبر البيان | **دون اتصال أولاً** — الدراسة وOCR وFSRS تعمل محلياً بلا إنترنت |
| **محرك OCR والرؤية** | **100% مفتوح المصدر** Apache-2.0 **Tesseract4Android** (`4.9.0`) | **Google ML Kit Text Recognition v2** مدمج على الجهاز |
| **الحساب والتسجيل** | **لا حساب ولا تسجيل** (`PlatformAccountAuthRepository`) | **لا تسجيل إجباري** — تسجيل اختياري عبر Google أو البريد في الإعدادات |
| **عزل السحابة** | لا يوجد — خالٍ من Firebase وخدمات Google Play | مستأجر معزول (`occludeck-4ss37`) وFirestore (`occludeck`) مع **حذف الحساب** |
| **الإعلانات والتتبع** | **لا إعلانات، لا حزم تتبع، لا تحليلات** | **لا إعلانات، لا حزم تتبع، لا تحليلات** |
| **ملكية البيانات** | الرزم والأقنعة والسجلات في Room وDataStore المحليين | تخزين محلي أولاً مع تصدير `.apkg`/JSON ومزامنة اختيارية |

---

## بنية النكهتين (`foss` مقابل `play`)

المكتبات الخاصة بكل متجر معزولة بدقة في نكهات Gradle ضمن [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: بناء قابل لإعادة الإنتاج برخصة Apache-2.0 لـ **F-Droid** و **IzzyOnDroid** و **GitHub Releases** (`Tesseract4Android 4.9.0`، بدون Firebase، `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: يضيف **ML Kit Text Recognition v2** و **Credential Manager** و **Firebase Auth** و **Cloud Firestore** خلف واجهات `src/main/`، مع الرجوع تلقائياً إلى المعاينة المحلية عند غياب `google-services.json`.

---

## البناء من المصدر

يتطلب **JDK 17** و **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
