# KöşeBucak (Mobil Programlama dönem projesi)

İzmir'deki kafeleri, çalışma alanlarını, konserleri ve sergileri harita üzerinde gösteren bir keşif uygulaması.
Kullanıcılar mekanlara puan verip yorum yazabiliyor, kendi mekanlarını fotoğraflarıyla ekleyebiliyor,
favorilerini internet yokken de görebiliyor.

- Dil: Kotlin
- Yapı: Activity + Fragment + RecyclerView. Veri işleri tek bir sınıfta (`PlaceLab`) toplanıyor.
- Veri: Firebase Authentication (giriş/kayıt) ve Cloud Firestore (mekanlar, yorumlar, favoriler, profiller)
- Harita: Google Maps SDK ve Fused Location (GPS)
- Proje raporu: [rapor/KoseBucak_Rapor.pdf](rapor/KoseBucak_Rapor.pdf)
- Ekip: 3 kişilik ders projesi. Firebase tarafını ve ekranların çoğunu bir ekip arkadaşım yazdı. Görev dağılımı raporun 9. bölümünde.

---

## 1. Projeyi açma

1. Android Studio'da **File > Open** deyip proje klasörünü seçin. Gradle sync bitene kadar bekleyin.

2. **Firebase ayar dosyası.** `app/google-services.json` dosyası olmadan proje derlenmez.
   Bu dosya API anahtarı içerdiği için GitHub'a gönderilmiyor (`.gitignore`'da).
   Firebase Console > Proje ayarları > Android uygulaması kısmından indirip `app/` klasörüne koyun.

3. **Google Maps API anahtarı.** Anahtar olmadan uygulama açılır ama harita gri kalır.
   Proje klasöründeki `local.properties` dosyasının en altına şu satırı ekleyin:
   `MAPS_API_KEY=buraya_anahtar`
   Örnek dosya: `local.properties.ornek`. `local.properties` de GitHub'a gönderilmiyor.

4. **Emülatör.** "Google Play" ya da "Google APIs" yazan bir sistem imajı kullanın, düz Android imajında harita çalışmaz.
   Emülatör varsayılan olarak Amerika'da açılır, hazır mekanlar ise İzmir'de. Konumu İzmir'e almak için:
   emülatörün yanındaki **... > Location** kısmından İzmir'de bir nokta seçip **Set Location** deyin
   ya da terminalde `adb emu geo fix 27.1428 38.4237` yazın.

---

## 2. Hazır hesaplar

Bütün şifreler `123456` (Firebase en az 6 karakter istiyor).

1. `demo`: favorileri ve eklediği mekanlar var. Sunumda bunu kullanın.
2. `ayse`
3. `can`

Hazır veriler `data/SeedData.kt` dosyasında: 3 kullanıcı, 4 mekan, 4 etkinlik, 11 yorum.
Uygulama ilk açıldığında Firestore'da `meta/seed_v2` belgesi var mı diye bakıyor, yoksa verileri bir kez yüklüyor.
Veriler zaten yüklü olduğu için normalde bu adım hiç çalışmıyor.

---

## 3. Klasör yapısı

```
app/src/main/java/com/ege/sehirrehberi/
  SingleFragmentActivity.kt   Tek fragment taşıyan ekranların ortak Activity sınıfı
  MainActivity.kt             Alt menülü ana ekran: Keşfet, Kaydedilenler, Profil sekmeleri
  model/                      Category, Place, Review, User, UserProfile (veri sınıfları)
  data/
    PlaceLab.kt               Bütün veri işlemleri tek yerde (singleton). Firestore'u canlı dinler.
    FirestoreMappers.kt       Nesne <-> Firestore belgesi çevirisi
    SeedData.kt               Hazır kullanıcılar, mekanlar, yorumlar
    Session.kt                Giriş yapmış kullanıcı
  auth/                       Giriş / Kayıt
  explore/                    Keşfet: harita ya da liste, arama, kategori çipleri, filtre paneli, alt kart
  detail/                     Mekan detay (fotoğraf galerisi, yorumlar) + yorum diyaloğu
  addplace/                   Mekan ekleme / düzenleme + tarih diyaloğu
  saved/                      Kaydedilenler (favoriler) ve ortak liste Adapter'ı
  profile/                    Profil (eklediğim mekanlar, yorumlarım) ve profil düzenleme
  util/                       Konum, fotoğraf, harita pinleri, örtülü intent'ler, toast
firestore.rules               Firestore güvenlik kuralları (Firebase Console'a yapıştırılıyor)
```

Ekranların çoğu iki dosyadan oluşuyor: bir `...Activity` ve bir `...Fragment`. Activity sadece fragment'ı taşıyor,
ekranın bütün işi fragment'ta.

---

## 4. Proje şartları nerede karşılanıyor

| Şart | Nerede |
|---|---|
| En az 5 ekran | Giriş, Keşfet, Detay, Mekan Ekle, Kaydedilenler, Profil, Profil Düzenle + 3 diyalog |
| Kullanıcı adı ve şifreyle giriş/kayıt | `AuthFragment.kt`, `PlaceLab.login()` / `register()` |
| Google Maps ve GPS | `ExploreMapFragment.kt`, `LocationHelper.kt` |
| Kategoriye göre farklı pin | `MarkerIcons.kt` (her kategoriye kendi renk ve ikonunda pin) |
| Arama ve kategori filtresi | `ExploreMapFragment.kt` (TextWatcher, ChipGroup), `FilterSheetFragment.kt` |
| Pine basınca alt kart | `showPlaceCard()` (BottomSheet) |
| Detay: puan, saatler, adres, yorumlar | `PlaceDetailFragment.kt` |
| Detay: mekan fotoğrafları | Kaydırmalı galeri, ViewPager2 (`PhotoPagerAdapter`), mekan başına en fazla 4 fotoğraf |
| 1-5 yıldız ve yorum | `ReviewDialogFragment.kt` (DialogFragment + target fragment) |
| Yol Tarifi Al (Google Maps'i açar) | `openDirections()`, örtülü intent `ACTION_VIEW` |
| Paylaş (WhatsApp vb.) | `sharePlace()`, `ACTION_SEND` + chooser |
| Mekan ekleme: haritadan nokta ya da mevcut konum | `AddPlaceFragment.kt` |
| Fotoğraf yükleme | `pickPhoto()`, `ACTION_GET_CONTENT` + startActivityForResult, birden fazla seçilebilir |
| Konser/sergi tarihi | `DatePickerFragment.kt` |
| Favoriler internetsiz görünsün | Firestore'un telefondaki kopyası (offline persistence) |
| Kendi mekanlarını düzenleme/silme | `ProfileFragment.kt` (Eklediğim Mekanlar), detaydaki Düzenle menüsü |
| Basit back-end | Firebase Authentication + Cloud Firestore, `firestore.rules` |
| RecyclerView | Yorumlar, Kaydedilenler, Profil listeleri, Keşfet liste görünümü, fotoğraf şeridi |
| Ekran dönünce veri kaybolmasın | `onSaveInstanceState`, id'li view'lar, DialogFragment; Keşfet'in ayrı yatay düzeni |
| Hazır veri | `SeedData.kt` |
| Detaylı yorum satırları | Bütün dosyalarda |

**Ekstra özellikler:** filtre paneli (mesafe, en az puan, "şu an açık"), mekana uzaklık, açık/kapalı durumu,
Keşfet'te harita/liste görünümü, profil fotoğrafı ve bilgileri, kendi yorumunu silme, mekan başına çoklu fotoğraf.

---

## 5. Veriler nerede duruyor?

| Firestore koleksiyonu | İçeriği |
|---|---|
| `places` | Mekanlar ve etkinlikler. Belge adı mekanın id'si. `ownerId`: mekanı ekleyen kullanıcı. |
| `reviews` | Yorumlar ve puanlar. Ortalama puan ayrıca saklanmıyor, yorumlardan hesaplanıyor. |
| `favorites` | Kim hangi mekanı favoriledi. Belge adı `kullaniciId_mekanId`, aynı mekan iki kez favorilenemiyor. |
| `users` | Kullanıcı adı ve profil bilgileri (ad, soyad, yaş, hakkımda, fotoğraf). |
| `meta` | Hazır verilerin yüklendiğini gösteren `seed_v2` belgesi. |

Kullanıcılar Firebase Authentication'da duruyor. Firebase e-posta istediği için kullanıcı adı arka planda
`kullaniciadi@sehirrehberi.app` biçiminde bir e-postaya çevriliyor (`PlaceLab.toEmail()`).

**Fotoğraflar:** Firebase Storage ücretli plan istediği için fotoğraflar 800 piksele küçültülüp JPEG olarak sıkıştırılıyor,
Base64 ile metne çevrilip mekan belgesinin içindeki `photos` listesine yazılıyor (`PhotoUtils.kt`).
Firestore'da bir belge en fazla 1 MB olabildiği için mekan başına en fazla 4 fotoğraf eklenebiliyor.

**Güvenlik kuralları** (`firestore.rules`): giriş yapmayan kimse veri okuyamıyor. Mekanı sadece ekleyen kişi düzenleyip
silebiliyor, yorumu yazan kişi (ya da mekanın sahibi, mekanı silerken) silebiliyor, favori ve profili sadece sahibi
değiştirebiliyor. Kurallar değişirse dosyanın tamamı Firebase Console > Firestore Database > Rules'a yapıştırılıp yayınlanmalı.

---

## 6. Kullanılan kütüphaneler

1. **AndroidX ve Material Design 3:** Fragment, RecyclerView, ViewPager2 ve Material widget'ları (çipler, kartlar, alt menü, BottomSheet).
2. **Google Maps ve konum** (`play-services-maps`, `play-services-location`): harita ve GPS ile konum bulma.
3. **Firebase** (`firebase-auth`, `firebase-firestore`): giriş/kayıt ve veritabanı.

Konum izni `registerForActivityResult` ile isteniyor, çünkü Android 6'dan beri konum izni uygulama çalışırken
kullanıcıya sorulmak zorunda.

Android Studio bazı fonksiyonların üstünü çiziyor (deprecated): `setHasOptionsMenu`, `onActivityResult`,
`startActivityForResult`, `setTargetFragment`. Bunlar hâlâ çalışıyor. Yeni Android sürümlerinde bunların yerine
Activity Result API ve Fragment Result API kullanılabiliyor.

---

## 7. Uygulama nasıl çalışıyor? (kısa sorular)

1. **Ekran dönünce yazılar neden silinmiyor?**
   Activity yeniden oluşuyor. Id'si olan EditText gibi view'ları Android kendisi saklıyor. Bizim tuttuğumuz
   değişkenleri (seçili konum, tarih, seçilen fotoğrafların dosya yolları) `onSaveInstanceState` ile Bundle'a koyup geri alıyoruz.

2. **Konumu nasıl alıyorsunuz?**
   Önce izin var mı diye bakıyoruz, yoksa kullanıcıya soruyoruz. İzin varsa `FusedLocationProviderClient` ile
   anlık konumu alıp haritayı oraya götürüyoruz.

3. **Favoriler internet yokken nasıl görünüyor?**
   Firestore okuduğu verilerin bir kopyasını telefonda saklıyor (offline persistence, Android'de varsayılan açık).
   İnternet yokken veriler bu kopyadan geliyor. İnternet yokken yapılan değişiklikler sıraya alınıyor, internet gelince gönderiliyor.

4. **Veriler değişince ekran nasıl güncelleniyor?**
   `PlaceLab`, giriş yapılınca koleksiyonları `addSnapshotListener` ile dinlemeye başlıyor. Biri yorum ya da mekan
   eklediğinde Firestore güncel listeyi gönderiyor, `PlaceLab` de ekranlara `Listener` arayüzüyle haber veriyor.

5. **Örtülü intent nerede?**
   Yol Tarifi Al (`ACTION_VIEW`), Paylaş (`ACTION_SEND` + chooser), fotoğraf seçme (`ACTION_GET_CONTENT`).

6. **RecyclerView nasıl çalışıyor?**
   Adapter listeyi tutuyor, ViewHolder tek bir satırın view'larını tutuyor. Ekrandan çıkan satırların view'ları
   yeni satırlar için tekrar kullanılıyor. Detaydaki fotoğraf galerisi (ViewPager2) de aynı Adapter yapısıyla çalışıyor.

7. **Yorum diyaloğundaki puan detay ekranına nasıl geliyor?**
   Diyaloğa `setTargetFragment` ile detay fragment'ını hedef olarak veriyoruz. Gönder'e basılınca puan ve yorum
   bir Intent'e konup hedef fragment'ın `onActivityResult` fonksiyonuna gönderiliyor.

8. **Başkası benim mekanımı silebilir mi?**
   Hayır. Uygulama Düzenle/Sil butonlarını sadece sahibine gösteriyor, ama asıl kontrol sunucuda:
   `firestore.rules` mekanı sadece `ownerId`'si giriş yapan kullanıcıyla aynıysa değiştirmeye izin veriyor.

---

## 8. Teslim

Proje klasörü ve rapor tek bir zip'e: `ogrNo1_ogrNo2_ogrNo3.zip`, EgeDers'e yüklenecek.
Zip'lemeden önce **Build > Clean Project** ile `build` klasörlerini temizleyin.
`local.properties` ve `google-services.json` dosyalarını zip'e koyup koymamaya karar verin: hoca projeyi kendi
bilgisayarında çalıştıracaksa ikisi de gerekli, ama içlerinde API anahtarları var.
