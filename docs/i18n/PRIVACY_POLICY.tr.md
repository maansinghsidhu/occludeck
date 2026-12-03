# OccluDeck — Gizlilik Politikası

**Son Güncelleme:** 2026-12-03 · **Paket Kimliği:** `io.appfactory.occludeck`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Önce Cihaz Üzerinde Çalışma ve OCR
FSRS-5 aralıklı tekrar zamanlaması, Görsel Gizleme maskesi düzenleme, otomatik diyagram gizleme, Snap-Notes çıkarımı ve çevrimdışı sesli değerlendirme **%100 cihazınızda çalışır**. İsteğe bağlı bulut senkronizasyonunu özellikle etkinleştirmediğiniz sürece diyagramlarınız, fotoğraflarınız, maskeleriniz ve çalışma günlükleriniz telefonunuzdan çıkmaz.

## 2. Sıfır Reklam ve Sıfır İzleyici
OccluDeck **hiçbir reklam SDK'sı**, **davranışsal analitik** veya **üçüncü taraf izleme kütüphanesi** içermez.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Sürümü)
Açık kaynak `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases) **sıfır `INTERNET` izni** bildirir ve Apache-2.0 **Tesseract4Android** OCR kullanır. Desteler, medya ve çalışma geçmişi yalnızca yerel Room ve DataStore depolamasında kalır.

## 4. İsteğe Bağlı Bulut Senkronizasyonu (`play` Sürümü)
Hesap girişi tamamen isteğe bağlıdır. Google Play sürümü cihaz içi **Google ML Kit Text Recognition v2** kullanır ve varsayılan olarak yerel çevrimdışı çalışır. **Ayarlar → Hesap ve Bulut Senkronizasyonu** bölümünden Google veya E-posta ile giriş yaparsanız yalnızca yedeklenen deste anlık görüntüleri yalıtılmış alanınıza (`occludeck-4ss37` / Firestore `occludeck`) senkronize edilir. **Ayarlar** içinden tek dokunuşla çıkış yapabilir veya hesabınızı ve verilerinizi kalıcı olarak silebilirsiniz.

## 5. Veri Sahipliği ve Taşınabilirlik
Çalışma materyallerinizin kontrolü her zaman sizdedir:
- Standart **Anki `.apkg`** destelerini kilitlenme olmadan çift yönlü içe/dışa aktarın.
- Doğrudan **Ayarlar** içinden eksiksiz yerel **JSON** yedekleri dışa aktarın veya geri yükleyin.
- Yerel verileri temizleyin veya bulut hesabınızı doğrudan uygulama içinden kalıcı olarak silin.
