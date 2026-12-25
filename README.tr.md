<div align="center">

<img src="docs/icon.png" alt="Tizemi ve Kovaru" width="120">

# Tizemi & Kovaru

**Wear OS saatinin kadranında ve Android telefonunun ekranında yaşayan iki karakter.**

Taşı, fırlat, başını okşa, oyuncak için yarıştır, müziğinle dans etmelerini izle. Root gerekmez.

[English](README.md)

</div>

| Saat, ikisi | Saat, Kovaru | Ayarlar, Tizemi | Ayarlar, Kovaru |
| :---: | :---: | :---: | :---: |
| <img src="docs/watch-duo.png" alt="Kadranda iki karakter" width="200"> | <img src="docs/watch-kovaru.png" alt="Kulaklıklı Kovaru" width="200"> | <img src="docs/settings-tizemi.png" alt="Tizemi renklerinde ayarlar" width="200"> | <img src="docs/settings-kovaru.png" alt="Kovaru renklerinde ayarlar" width="200"> |

<p align="center"><img src="docs/phone.webp" alt="Telefonda: ikisi büyük boyda, %150 Kovaru, 3D mini ikili ve 3D model Kovaru" width="820"></p>

## Karakterler

- **Tizemi** hızlı ve hareketli. Sahne mikrofonunu atar, aksesuar olarak kulaklığına kedi kulağı takar.
- **Kovaru** sakin, daha az numara yapar. Plak atar, aksesuar olarak kulaklık takar.
- **İkisi** birlikte ekrana gelir: yanına yürür, el sallar, beşlik çakar, yan yana dans eder, oyunlarda tezahürat yapar ve attığın her oyuncak için yarışırlar. Skor ayarlar ekranında durur.

Her birinin beş kıyafeti (Sahne, Gece, Gündüz, Neon, Altın Encore) ve kıyafet başına 16 çizimi var. Ayarlar ekranı, hareketli saat, konuşma balonları, saat kutucuğu ve efektler seçilen karakterin ve kıyafetin renklerini alır.

## Neler yaparlar

- **Boyut:** küçük bir yol arkadaşından, telefonun eninden daha uzun bir karaktere kadar. Beş hazır boy var, aradaki her şey için de kaydırma çubuğu. Telefonda ikisi birlikteyken her biri ekranın eni kadar olabilir.
- **2D veya 3D:** çizimler ya da kendi 3D modelleri. **3D mini** çizimlerdeki büyük başlı hâlleri, **3D model** gerçek oranları. Ceket, palto, etek ve saç hareketle birlikte sallanır. Telefon her kareyi canlı çizer; saat hareketleri bir kez çekip kısa döngüler olarak oynatır, bu pili korur. 3D açılamazsa çizimler gösterilir.
- **Dokunma:** dokun dürt, çift dokun kalpler, başını ov okşa, sürükle taşı, fırlat uçur. Basılı tutarsan oyuncağını atar.
- **Saat:** 6 tasarım ve 5 yazı tipli hareketli saat; iterler, çalarlar, üstüne otururlar. Sen de sürükleyebilirsin.
- **Oyunlar:** Oyuncak Yağmuru, Saklambaç, Potaya Atış, Ritim Dokunuşu; rekorlar saklanır.
- **Müzik:** saatte veya eşli telefonda müzik çalarken dans ederler.
- **Dahası:** konser, odak sayacı, numaralar, şans çekme, saat başı mini gösteri, adım kutlamaları, 11:11 gibi ikiz saatler, yılbaşı ve Dünya Müzik Günü.

## Kapatma

Ayarların en üstündeki **Ekranda Göster** her şeyi kapatır; ekran uyansa da, uygulama kapansa da, cihaz yeniden başlasa da kapalı kalır. Kapalıyken pencere, animasyon, sensör ve olay dinleme yoktur; yalnızca boşta bekleyen erişilebilirlik servisi kalır.

Kısa yollar: saatte kutucuk veya uygulama listesindeki "T & K Aç/Kapat", telefonda Hızlı Ayarlar kutucuğu veya uygulama simgesine basılı tutmak.

## Kurulum

Wear OS 3 veya üstü (API 30) ya da Android 11 veya üstü gerekir.

1. APK'yı [Releases](../../releases) sayfasından al veya kendin derle (aşağıda).
2. Telefonda dosyayı aç. Saat için: `adb install -r Tizemi-Kovaru-1.2.0.apk`. Bundan önce saatin Geliştirici seçeneklerinden Kablosuz hata ayıklamayı aç, sonra `adb pair` ve `adb connect` ile bağlan.
3. Uygulamayı aç ve Erişilebilirlik altından **Tizemi & Kovaru Katmanı**nı aç.

Yayınlanan sürümler aynı anahtarla imzalanır, yenisi eskisinin üzerine kurulur. Kendi derlediğin APK'nın ve 1.0.0 deneme sürümünün imzası farklıdır; önce onu kaldır.

Uygulamanın internet izni yok, yani gördüğü hiçbir şey cihazdan çıkamaz. Erişilebilirlik servisi, diğer uygulamaların üstüne çizmek ve kadranın ya da ana ekranın açık olduğunu anlamak için kullanılır.

## Derleme

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

JDK 17 ve Android SDK 34 gerekir. `.github/scripts/smoke-test.sh` APK'yı sanal telefona ve saate kurar, açıp kapatır, karakter değiştirir ve oyunları oynar; Actions sayfasından **Run workflow** ile başlatılır.

### Sürüm hazırlama

[Release](../../actions/workflows/release.yml), `app/build.gradle.kts` içindeki sürümü derler, test eder, imzalar ve notlarını `docs/releases` klasöründen alan bir taslak hazırlar. Dört depo gizli değeri gerekir: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. Bunlar yoksa taslakta APK olmaz. APK öncekilerden farklı bir anahtarla imzalanırsa da durur.

İmza sertifikasının SHA-256 özeti; indirdiğin dosyayı `apksigner verify --print-certs` ile karşılaştırabilirsin:

```
8ac2e3ff7d0bd6a46bb6d8202f93df7ad222209a420513dcdd10b355de642e61
```

## Emeği geçenler ve lisanslar

- **Kod:** [MIT](LICENSE), © 2026 Çağan Turgut (CaYaDev). Aynı kişinin aynı lisanslı [MikuWatch](https://github.com/CaYatur/MikuWatch) projesinden türedi; o proje ayrıdır ve hiçbir görseli burada yoktur.
- **Karakterler:** çizimler, 3D modeller ve uygulama simgesi MIT lisansında değildir, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) lisanslıdır. Kullanırken şöyle belirt:
  - Kovaru, Çağan Turgut, CC BY 4.0, https://github.com/CaYatur/Kovaru
  - Tizemi, Çağan Turgut, CC BY 4.0, https://github.com/CaYatur/Tizemi

  Buradaki çizimler o modellerden üretildi; `app/src/main/assets/3d` içindeki 3D modeller de onların hafifletilmiş kopyalarıdır (yaklaşık 78.000 ve 71.000 üçgen). Beden, kıyafet, yüz ve hareketler aynı kişinindir. Sahibi, ikisi de yetişkin sahne sanatçısı olan karakterlerin cinsel veya nefret içerikli işlerde kullanılmamasını ve onun adına konuşuyormuş gibi gösterilmemesini rica eder.
- **Yazı tipleri:** CaYa Font, Çağan Turgut; Pixelify Sans, [SIL Open Font License 1.1](https://scripts.sil.org/OFL).
