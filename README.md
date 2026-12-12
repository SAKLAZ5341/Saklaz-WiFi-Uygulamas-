# Konum Wi-Fi

Eve veya işe varınca Wi-Fi'yi açıp mobil veriyi kapatan, çıkınca tersini yapan,
işe varınca ve işten çıkınca WhatsApp'tan otomatik mesaj gönderen Android uygulaması.

## APK nereden indirilir

Depoya her kod yüklendiğinde GitHub kendiliğinden derler.
Depo sayfasında sağdaki **Releases** bölümünden en yeni `KonumWifi-xx.apk` dosyasını indirip telefona kurun.
(Bilinmeyen kaynaklardan yüklemeye izin vermeniz istenirse izin verin. "Eski Android sürümü için yapılmış"
uyarısı normaldir, aşağıda nedeni var.)

## İlk kurulum (bir kez)

Uygulamayı açın ve sırayla:

1. **Konum izni** → İzin ver.
2. **Konum: Her zaman** → "Her zaman izin ver" seçin.
3. **Pil kısıtlaması** → İzin ver (yoksa telefon uygulamayı uyutabilir).
4. **WhatsApp otomatik gönder** → Erişilebilirlik ayarlarında "Konum Wi-Fi" hizmetini açın.
5. Evdeyken **"Şu anki konumu Ev olarak kaydet"**, işteyken **"Şu anki konumu İş olarak kaydet"**.
6. Mesajın gideceği kişiyi **Rehber** düğmesiyle seçin, mesaj metinlerini isterseniz değiştirin.
7. **Kaydet ve takibi başlat**.

Bundan sonra uygulamayı kapatabilirsiniz; arka planda çalışır, telefon yeniden başlayınca kendini tekrar kurar.

## Neler kendiliğinden olur

| Durum | Ne olur |
|---|---|
| Eve / işe varış | Wi-Fi açılır. Shizuku bağlıysa Wi-Fi'ye bağlanınca mobil veri kapanır. |
| Evden / işten çıkış | Mobil veri açılır (Shizuku ile), Wi-Fi kapanır. |
| İşe varış | WhatsApp'tan "İşe vardım" gider. |
| İşten çıkış | WhatsApp'tan "İşten çıktım" gider. |

**Hafta sonu:** "Mesajları yalnızca hafta içi gönder" açıksa Cumartesi ve Pazar günü mesaj gitmez; Wi-Fi yine değişir.

**Hızlı ayar kutucuğu:** Bildirim panelini aşağı çekin, kalem (düzenle) simgesine basın ve "Konum Wi-Fi" kutucuğunu
panele sürükleyin. Kutucuğa dokununca takip açılır ya da kapanır (ör. izindeyken).

**WhatsApp ve kilitli ekran:** Telefon kilitliyken hiçbir uygulama WhatsApp'ı açıp Gönder'e basamaz.
Bu durumda mesaj bekletilir ve kilidi açtığınız anda kendiliğinden gider. Ayrıca bildirim gelir;
dokunursanız hemen gider, "Gönderme" derseniz iptal olur. 2 saatten eski bekleyen mesaj gönderilmez.

Uygulama yalnızca WhatsApp'taki yazı kutusunda **tam olarak kendi hazırladığı mesaj** varsa Gönder'e basar.
Sizin yazdığınız başka bir mesaja asla dokunmaz.

## Mobil veriyi gerçekten kapatmak (isteğe bağlı: Shizuku)

Android, normal uygulamaların mobil veriyi kapatmasına izin vermez. Shizuku olmadan da uygulama çalışır:
Wi-Fi açıldığında telefon zaten Wi-Fi'yi kullanır, mobil veri sadece açık durur.

Gerçekten kapansın isterseniz:

1. Play Store'dan **Shizuku** uygulamasını kurun.
2. Telefonda Geliştirici seçeneklerini açın (Ayarlar > Telefon hakkında > Yapım numarasına 7 kez dokunun).
3. Geliştirici seçeneklerinde **Kablosuz hata ayıklama**'yı açın.
4. Shizuku'yu açın, "Kablosuz hata ayıklama ile başlat" adımlarını izleyin (eşleştirme kodu).
5. Konum Wi-Fi'de **Shizuku → Bağla**'ya basıp izin verin.

Not: Telefon yeniden başlayınca Shizuku'yu bir kez yeniden başlatmanız gerekir (kök/root yoksa).

## Neden targetSdk 28?

Android 10'dan beri, yeni Android sürümünü hedefleyen uygulamalar Wi-Fi'yi kendileri açıp kapatamıyor.
Bu uygulama Play Store'a değil doğrudan telefona kurulduğu için eski hedefi (Android 9) kullanıyor;
böylece Wi-Fi'yi kendisi açıp kapatabiliyor. Telefonun Android sürümü ne olursa olsun çalışır.

## Kod yapısı (geliştirmek için)

```
app/src/main/java/com/saklaz/konumwifi/
  MainActivity.kt              Ayar ekranı
  data/Place.kt                Bir yer (ev, iş, ...) ve o yere ait ayarlar
  data/Settings.kt             Tüm ayarlar; yeni yer eklemek için defaultPlaces()
  data/EventLog.kt             "Son olaylar" kaydı
  geo/GeofenceHelper.kt        Konum sınırlarını kurar (Google Play Hizmetleri)
  geo/GeofenceReceiver.kt      Giriş/çıkış olaylarını alır
  geo/BootReceiver.kt          Yeniden başlatmada takibi kurar
  core/TransitionHandler.kt    Giriş/çıkışta ne yapılacağına karar veren tek yer
  net/NetworkController.kt     Wi-Fi ve mobil veri
  net/ShizukuHelper.kt         Shizuku ile kabuk komutu
  whatsapp/WhatsAppSender.kt   Mesajı gönderir / bekletir / bildirim gösterir
  whatsapp/SendAccessibilityService.kt  Gönder'e basan erişilebilirlik hizmeti
  notify/Notifier.kt           Bildirimler
```

Yeni bir davranış eklemek (ör. evde telefonu sessizden çıkarmak) için `core/TransitionHandler.kt`,
yeni bir yer eklemek için `data/Settings.kt` içindeki `defaultPlaces()` yeterli.

## Bilgisayarda derlemek

Komut satırında `./gradlew assembleRelease`.
APK: `app/build/outputs/apk/release/app-release.apk`

İmza anahtarı (`app/signing/konumwifi.jks`) bilerek bu özel depoda: her derleme aynı imzayla çıkar,
yeni sürüm eskisini silmeden üzerine kurulur. Depoyu herkese açık yaparsanız önce bu anahtarı kaldırın.
