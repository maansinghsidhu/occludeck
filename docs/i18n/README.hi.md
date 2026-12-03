<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="OccluDeck आइकन" />
</p>

# OccluDeck (ऑक्लूडेक)

> **वन-टैप विज़न आरेख ऑटो-ऑक्लूजन और स्नैप-नोट्स FSRS-5 फ़्लैशकार्ड स्टूडियो — 100% ऑफ़लाइन, शून्य विज्ञापन, ओपन सोर्स।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**पैकेज ID:** `io.appfactory.occludeck` · **संस्करण:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **स्टैक:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck फ़ीचर ग्राफ़िक" />
</p>

---

## दृश्य पहचान और सतहें

OccluDeck एक **स्पर्शनीय इंडेक्स-कार्ड डेस्क** डिज़ाइन प्रणाली ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) पर आधारित है, जिसमें **Young Serif**, **IBM Plex Sans** और **IBM Plex Mono** (SIL OFL के तहत ऑफ़लाइन बंडल) का उपयोग किया गया है:

| लाइट मोड — वार्म एलाबैस्टर डेस्क | डार्क मोड — ग्रेफाइट-इंक डेस्क | स्पर्शनीय सूक्ष्म-अंतःक्रियाएँ |
| :--- | :--- | :--- |
| डेस्क ब्लॉटर (`#EFE9DB`) पर गर्म एलाबैस्टर इंडेक्स कार्ड (`#FAF7F0`), अभिलेखीय स्याही (`#1E3A5F`) और क्रिमसन मार्जिन लाइन (`#C81E3A`)। | मैट ब्लैकबोर्ड (`#0D0F12`) पर गहरे ग्रेफाइट कार्ड (`#14161A`), चमकदार स्याही (`#9DB9E0`) और हाइलाइटर क्रिमसन (`#FF6B81`)। | स्प्रिंग-भौतिकी 3D कार्ड फ़्लिप, क्रिमसन मास्क रिीवल और FSRS ग्रेडिंग बटन (`फिर से`, `कठिन`, `अच्छा`, `आसान`) पर सटीक हैप्टिक फीडबैक। |

### Android नेटिव सुपरपावर
- **इंटरैक्टिव Glance समीक्षा विजेट (`ReviewWidgetReceiver`)**: सीधे होम स्क्रीन से देय कार्ड देखें, पलटें और FSRS ग्रेड दें।
- **Android शेयर टारगेट (`ACTION_SEND image/*`)**: गैलरी, ब्राउज़र या मैसेजिंग से कोई भी आरेख या स्क्रीनशॉट सीधे इमेज ऑक्लूजन स्टूडियो में भेजें।
- **स्टैटिक ऐप शॉर्टकट (`shortcuts.xml`)**: लॉन्चर आइकन दबाकर सीधे *देय कार्ड पढ़ें* या *नया आरेख* खोलें।
- **CameraX कैप्चर और ऑफ़लाइन वॉइस रिकॉल**: परिप्रेक्ष्य-सुधारित फ़ोटो लें और स्थानीय वाक् पहचान के साथ बोलकर अभ्यास करें।

---

## मुफ़्त बनाम Pro सुविधाएँ

FSRS-5 शेड्यूलिंग, मैनुअल इमेज ऑक्लूजन, Markdown/LaTeX, `.apkg` आयात/निर्यात और Glance होम विजेट पूरी तरह मुफ़्त हैं। आप **सदस्यता और प्लान** या **सेटिंग्स → डेवलपर और पूर्वावलोकन** से सभी Pro सुविधाओं का स्थानीय रूप से परीक्षण कर सकते हैं।

| क्षमता | मुफ़्त | Pro (100% डिवाइस पर) |
| :--- | :---: | :---: |
| FSRS-5 स्पेस्ड रिपीटिशन शेड्यूलर, प्रतिधारण वक्र और हीटमैप | हाँ | हाँ |
| CameraX कैप्चर + मैनुअल ऑक्लूजन स्टूडियो (पिंच-ज़ूम, सभी / एक छिपाएँ) | हाँ | हाँ |
| पूर्ण Markdown + ऑफ़लाइन इनलाइन LaTeX गणित रेंडरिंग | हाँ | हाँ |
| द्विदिश Anki `.apkg` आयात/निर्यात और स्थानीय JSON बैकअप | हाँ | हाँ |
| Glance होम विजेट, शेयर टारगेट (`image/*`) और ऐप शॉर्टकट | हाँ | हाँ |
| सिस्टम / लाइट / डार्क थीम + वैकल्पिक Material You एक्सेंट | हाँ | हाँ |
| वन-टैप विज़न आरेख ऑटो-ऑक्लूजन (टेक्स्ट लेबल पहचान) | — | हाँ |
| स्नैप-नोट्स से एटॉमिक कार्ड (कॉपियाँ/बोर्ड से Q&A और Cloze) | — | हाँ |
| बैच मल्टी-पेज डेक बिल्डर (डुप्लिकेट पहचान के साथ 1–20 पृष्ठ) | — | हाँ |
| हैंड्स-फ़्री ऑफ़लाइन वॉइस-रिकॉल ग्रेडिंग (स्थानीय वाक् पहचान) | — | हाँ |

---

## गोपनीयता गारंटी (`foss` बनाम `play`)

| गारंटी | `foss` संस्करण (F-Droid / IzzyOnDroid / GitHub) | `play` संस्करण (Google Play) |
| :--- | :--- | :--- |
| **नेटवर्क एक्सेस** | **शून्य `INTERNET` अनुमति** — मेनिफ़ेस्ट द्वारा पूर्ण ऑफ़लाइन | **ऑफ़लाइन-प्रथम** — अध्ययन, OCR और शेड्यूलिंग बिना नेटवर्क के चलते हैं |
| **OCR व विज़न इंजन** | **100% ओपन-सोर्स** Apache-2.0 **Tesseract4Android** (`4.9.0`) | ऑन-डिवाइस बंडल **Google ML Kit Text Recognition v2** |
| **खाता व लॉगिन** | **शून्य खाता / कोई साइन-अप नहीं** (`PlatformAccountAuthRepository`) | **कोई अनिवार्य साइन-अप नहीं** — सेटिंग्स में वैकल्पिक Google / ईमेल |
| **क्लाउड अलगाव** | कोई नहीं — Firebase या Play Services नहीं | पृथक टेनेंट (`occludeck-4ss37`) व Firestore (`occludeck`), **खाता हटाएँ** सहित |
| **विज्ञापन और ट्रैकर** | **शून्य विज्ञापन, शून्य SDK, शून्य एनालिटिक्स** | **शून्य विज्ञापन, शून्य SDK, शून्य एनालिटिक्स** |
| **डेटा स्वामित्व** | डेक, मास्क और लॉग स्थानीय Room व DataStore में रहते हैं | स्थानीय-प्रथम स्टोरेज, `.apkg`/JSON निर्यात और वैकल्पिक सिंक |

---

## दोहरे फ़्लेवर की संरचना (`foss` बनाम `play`)

वितरण-विशिष्ट निर्भरताएँ [`app/build.gradle.kts`](../../app/build.gradle.kts) में अलग-अलग फ़्लेवर में पृथक हैं:

- **`foss` (`app/src/foss/`)**: **F-Droid**, **IzzyOnDroid** और **GitHub Releases** के लिए पुनरुत्पादनीय Apache-2.0 बिल्ड (`Tesseract4Android 4.9.0`, Firebase रहित, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: `src/main/` इंटरफ़ेस के पीछे **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** और **Cloud Firestore** जोड़ता है (`google-services.json` न होने पर स्वतः लोकल प्रीव्यू)।

---

## स्रोत से बिल्ड करें

**JDK 17** और **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`) आवश्यक हैं।

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
