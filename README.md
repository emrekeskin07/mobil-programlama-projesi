# KöşeBucak (Mobil Programlama dönem projesi)

İzmir'deki kafeleri, çalışma alanlarını, konserleri ve sergileri harita üzerinde gösteren bir keşif uygulaması.
Kullanıcılar mekanlara puan verip yorum yazabiliyor, kendi mekanlarını fotoğraflarıyla ekleyebiliyor,
favorilerini internet yokken de görebiliyor.

- Dil: Kotlin
- Yapı: derste gösterilen Activity + Fragment + RecyclerView yapısı (CriminalIntent mantığı)
- Veri: Firebase Authentication (giriş/kayıt) ve Cloud Firestore (mekanlar, yorumlar, favoriler, profiller)
- Harita: Google Maps SDK ve Fused Location (GPS)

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
  SingleFragmentActivity.kt   Tek fragment taşıyan ekranların ortak Activity sınıfı (Hafta 4)
  MainActivity.kt             Alt menülü ana ekran: Keşfet, Kaydedilenler, Profil sekmeleri
  model/                      Category, Place, Review, User, UserProfile (veri sınıfları)
  data/
    PlaceLab.kt               Bütün veri işlemleri (CriminalIntent'teki CrimeLab). Firestore'u canlı dinler.
    FirestoreMappers.kt       Nesne <-> Firestore belgesi çevirisi (SQLite'taki ContentValues/CursorWrapper karşılığı)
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

| Şart | Nerede | Ders |
|---|---|---|
| En az 5 ekran | Giriş, Keşfet, Detay, Mekan Ekle, Kaydedilenler, Profil, Profil Düzenle + 3 diyalog | Hafta 4 |
| Kullanıcı adı ve şifreyle giriş/kayıt | `AuthFragment.kt`, `PlaceLab.login()` / `register()` | Hafta 1, 7 |
| Google Maps ve GPS | `ExploreMapFragment.kt`, `LocationHelper.kt` | Proje dokümanı |
| Kategoriye göre farklı pin | `MarkerIcons.kt` (her kategoriye kendi renk ve ikonunda pin) | |
| Arama ve kategori filtresi | `ExploreMapFragment.kt` (TextWatcher, ChipGroup), `FilterSheetFragment.kt` | Hafta 4 |
| Pine basınca alt kart | `showPlaceCard()` (BottomSheet) | |
| Detay: puan, saatler, adres, yorumlar | `PlaceDetailFragment.kt` | Hafta 4, 5 |
| Detay: mekan fotoğrafları | Kaydırmalı galeri, ViewPager2 (`PhotoPagerAdapter`), mekan başına en fazla 4 fotoğraf | Hafta 5 |
| 1-5 yıldız ve yorum | `ReviewDialogFragment.kt` (DialogFragment + target fragment) | Hafta 6 |
| Yol Tarifi Al (Google Maps'i açar) | `openDirections()`, örtülü intent `ACTION_VIEW` | Hafta 9 |
| Paylaş (WhatsApp vb.) | `sharePlace()`, `ACTION_SEND` + chooser | Hafta 9 |
| Mekan ekleme: haritadan nokta ya da mevcut konum | `AddPlaceFragment.kt` | |
| Fotoğraf yükleme | `pickPhoto()`, `ACTION_GET_CONTENT` + startActivityForResult, birden fazla seçilebilir | Hafta 9 |
| Konser/sergi tarihi | `DatePickerFragment.kt` | Hafta 6 |
| Favoriler internetsiz görünsün | Firestore'un telefondaki kopyası (offline persistence) | |
| Kendi mekanlarını düzenleme/silme | `ProfileFragment.kt` (Eklediğim Mekanlar), detaydaki Düzenle menüsü | Hafta 4, 6 |
| Basit back-end | Firebase Authentication + Cloud Firestore, `firestore.rules` | |
| RecyclerView | Yorumlar, Kaydedilenler, Profil listeleri, Keşfet liste görünümü, fotoğraf şeridi | Hafta 4 |
| Ekran dönünce veri kaybolmasın | `onSaveInstanceState`, id'li view'lar, DialogFragment; Keşfet'in ayrı yatay düzeni | Hafta 2 |
| Hazır veri | `SeedData.kt` | |
| Detaylı yorum satırları | Bütün dosyalarda | |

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

## 6. Slaytların dışına çıkılan yerler

Mümkün olduğunca derste gösterilen yapılar kullanıldı. Şu kısımlar proje şartları yüzünden eklendi:

1. **Google Maps ve konum kütüphaneleri** (`play-services-maps`, `play-services-location`). Proje dokümanı harita ve GPS'i zorunlu tutuyor.
2. **Firebase** (`firebase-auth`, `firebase-firestore`). Proje "basit bir back-end" istiyor.
3. **Konum izni isteme** (`registerForActivityResult`). Android 6'dan beri konum izni uygulama çalışırken sorulmak zorunda.
4. **ViewPager2.** Derste ViewPager anlatıldı; ViewPager2 onun yenisi, içi RecyclerView olduğu için Adapter ve ViewHolder ile çalışıyor.

Android Studio bazı fonksiyonların üstünü çizecek (deprecated): `setHasOptionsMenu`, `onActivityResult`,
`startActivityForResult`, `setTargetFragment`. Bunlar derste anlatılan yapılar ve çalışıyorlar. Hoca sorarsa:
"Derste gösterilen yapıyı kullandık. Yeni Android sürümlerinde bunların yerine Activity Result API ve Fragment Result API var."

---

## 7. Hocanın sorabileceği sorular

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
