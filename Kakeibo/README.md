# Kakeibo – Android bütçe defteri

Japon Kakeibo yöntemiyle çalışan, tamamen çevrimdışı bir bütçe uygulaması (Kotlin + Jetpack Compose).

## Ekranlar
- **Giriş:** ilk açılışta hesap oluşturma (ad, e-posta, şifre, ana para birimi). Sonra her açılışta şifre ya da parmak izi / yüz tanıma.
- **Profil ve ayarlar** (İşlemler'de sağ üstteki profil simgesi): profil fotoğrafı/emoji, şifre değiştirme, karanlık mod, ana para birimi, döviz kurları, biyometrik giriş, otomatik kilit, hesabı silme.
- **Varlık:** net varlık, zaman içindeki değişim grafiği, hedefler / nakit dağılımı, bu ayın özeti.
- **Hedefler:** fotoğraflı ya da renkli hedef kartları, yüzde, biriken / kalan.
- **İşlemler:** toplam bakiye, kartlar ve nakit cüzdanları (her biri birden fazla dövizde bakiye tutabilir), gider / gelir, hedefe aktarma, işlem listesi.
- **Bütçe:** halka grafik, kategori limitleri; takvim görünümünde kişiselleştirilebilen abonelikler (tarih küçük bir takvimden seçilir).
- **Kakeibo:** dört sütun ve ay sonu dört soru.

Notlar:
- Hesap ve tüm veriler sadece telefonda saklanır; şifrenin kendisi değil, güvenli bir özeti (PBKDF2) tutulur.
- Döviz kurları elle girilebilir ya da open.er-api.com üzerinden internetten güncellenebilir.

## Kurulum
1. [Android Studio](https://developer.android.com/studio)'yu kur.
2. **File → Open** ile bu `Kakeibo` klasörünü aç; Gradle senkronizasyonunun bitmesini bekle (ilk seferde birkaç dakika sürebilir).
3. Telefonda **Geliştirici seçenekleri → USB hata ayıklama**'yı aç, telefonu USB ile bağla ve ▶ **Run**'a bas.
   - Ya da **Build → Build APK(s)** ile `app/build/outputs/apk/debug/app-debug.apk` dosyasını oluşturup telefona at ve kur.

Android Studio "AGP'yi güncelle" derse kabul etmen sorun olmaz.

## Kod yapısı
```
app/src/main/java/com/kakeibo/app/
├── MainActivity.kt
├── data/Models.kt              # Category, Transaction, Subscription, Goal…
├── data/Ledger.kt              # bakiye, aylık toplamlar, net varlık serisi
├── data/KakeiboRepository.kt   # JSON dosyasına kaydet/yükle
└── ui/
    ├── KakeiboApp.kt           # alt menü + ekran geçişleri
    ├── WealthScreen.kt / GoalsScreen.kt / ActivityScreen.kt
    ├── BudgetScreen.kt / KakeiboScreen.kt
    ├── Dialogs.kt / Common.kt
    ├── KakeiboViewModel.kt
    └── theme/Theme.kt
```
Para birimi varsayılanı `KM`; İşlemler ekranındaki ayar simgesinden değiştirebilirsin.
