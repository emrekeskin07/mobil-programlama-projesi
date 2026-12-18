# Şehir Rehberi (Mobil Programlama dönem projesi)

Konuma göre çalışan şehir rehberi. Haritada kafe, çalışma alanı, konser ve sergileri gösteriyor. Kullanıcılar puan verip yorum yazabiliyor, mekan ekleyebiliyor, favorilerini internet yokken de görebiliyor.

Bu klasör sadece **iskelet**. Bütün ekranlar çalışacak şekilde kuruldu, ama renkler, ikonlar, yerleşim ve görünüm sizin kararınız.

Dil: Kotlin. Yapı: derste gösterilen Activity + Fragment + RecyclerView + SQLite yapısı (CriminalIntent mantığı).

---

## 1. Projeyi açma

1. Android Studio'da **File > Open** deyip `SehirRehberi` klasörünü seçin. Gradle sync bitene kadar bekleyin.

2. **Google Maps API anahtarı alın.** Anahtar olmadan uygulama açılır ama harita gri kalır.
   - console.cloud.google.com adresinde yeni bir proje açın.
   - "Maps SDK for Android" servisini etkinleştirin.
   - Credentials kısmından bir API key oluşturun.
   - Proje klasöründeki `local.properties` dosyasının en altına şu satırı ekleyin:
     `MAPS_API_KEY=buraya_anahtar`
   - Örnek dosya: `local.properties.ornek`. Bu dosya GitHub'a ve zip'e gitmesin, anahtar gizli kalsın.

3. **Emülatör seçimi.** "Google Play" ya da "Google APIs" yazan bir sistem imajı kullanın. Düz Android imajında harita ve konum çalışmaz.

4. **Emülatör konumu.** Emülatör varsayılan olarak Amerika'da açılır, hazır mekanlar ise İzmir'de. Emülatörün yanındaki **... > Location** kısmından İzmir'de bir nokta seçip **Set Location** deyin.

---

## 2. Hazır hesaplar

Bütün şifreler `1234`.

1. `demo`: 2 favorisi ve 2 eklediği mekan var. Hocaya gösterirken bunu kullanın.
2. `ayse`
3. `can`

Hazır veriler `data/SeedData.kt` dosyasında. Uygulama ilk açıldığında bir kez yükleniyor. Veriyi değiştirdikten sonra uygulamayı telefondan silip tekrar kurun.

---

## 3. Klasör yapısı

```
app/src/main/java/com/ege/sehirrehberi/
  SingleFragmentActivity.kt   Bütün ekranların ortak Activity sınıfı (Hafta 4)
  model/                      Category, User, Place, Review (veri sınıfları)
  data/                       SQLite ve veriye erişim
    DbSchema.kt               Tablo ve sütun isimleri
    AppDbHelper.kt            Tabloları oluşturan SQLiteOpenHelper
    CursorWrappers.kt         Veritabanı satırını nesneye çeviren sınıflar
    ContentValuesExt.kt       Nesneyi veritabanına yazılacak hale getiren fonksiyonlar
    PlaceLab.kt               Bütün veri işlemleri (CriminalIntent'teki CrimeLab)
    SeedData.kt               Hazır kullanıcılar, mekanlar, yorumlar
    Session.kt                Giriş yapmış kullanıcı
  auth/                       1. ekran: Giriş / Kayıt
  explore/                    2. ekran: Keşfet (harita)
  detail/                     3. ekran: Mekan detay + yorum diyaloğu
  addplace/                   4. ekran: Mekan ekleme / düzenleme + tarih diyaloğu
  saved/                      5. ekran: Kaydedilenler ve Profil
  util/                       Toast, konum ve fotoğraf yardımcıları
```

Her ekran iki dosyadan oluşuyor: bir `...Activity` ve bir `...Fragment`. Activity sadece fragment'ı taşıyor, ekranın bütün işi fragment'ta.

---

## 4. Proje şartları nerede karşılanıyor

| Şart | Nerede | Derste hangi hafta |
|---|---|---|
| En az 5 ekran | auth, explore, detail, addplace, saved | Hafta 4 |
| Kullanıcı adı ve şifreyle giriş/kayıt | `AuthFragment.kt` | Hafta 1, 7 |
| Google Maps ve GPS | `ExploreMapFragment.kt`, `LocationHelper.kt` | Slaytlarda yok, doküman istiyor |
| Kategoriye göre farklı pin | `Category.kt` (markerHue), `refreshMarkers()` | |
| Arama ve kategori filtresi | `ExploreMapFragment.kt` (TextWatcher, RadioGroup) | Hafta 4 |
| Pine basınca alt kart | `showPlaceCard()` | |
| Detay: puan, saatler, adres, yorumlar | `PlaceDetailFragment.kt` | Hafta 4, 5 |
| 1-5 yıldız ve yorum | `ReviewDialogFragment.kt` | Hafta 6 |
| Yol Tarifi Al (Google Maps'i açar) | `openDirections()`, örtülü intent | Hafta 9 |
| Paylaş (WhatsApp vb.) | `sharePlace()`, ACTION_SEND + chooser | Hafta 9 |
| Mekan ekleme: haritadan nokta ya da mevcut konum | `AddPlaceFragment.kt` | |
| Fotoğraf yükleme | `pickPhoto()`, örtülü intent + startActivityForResult | Hafta 9 |
| Konser/sergi tarihi | `DatePickerFragment.kt` | Hafta 6 |
| Favoriler internetsiz görünsün | SQLite (`PlaceLab.kt`) | Hafta 9 |
| Kendi mekanlarını düzenleme/silme | `SavedPlacesFragment.kt` | Hafta 4, 6 |
| RecyclerView | Yorum listesi ve kaydedilenler listesi | Hafta 4 |
| Ekran dönünce veri kaybolmasın | `onSaveInstanceState`, id'li view'lar, DialogFragment | Hafta 2 |
| Hazır veri | `SeedData.kt` | |
| Detaylı yorum satırları | Bütün dosyalarda | |

---

## 5. Slaytların dışına çıkılan yerler

Mümkün olduğunca derste gösterilen yapılar kullanıldı. Şu kısımlar zorunlu olduğu için eklendi:

1. **Google Maps ve konum kütüphaneleri** (`play-services-maps`, `play-services-location`). Proje dokümanı harita ve GPS'i zorunlu tutuyor, slaytlarda yok.

2. **Konum izni isteme** (`registerForActivityResult`). Android 6'dan beri konum izni uygulama çalışırken kullanıcıya sorulmak zorunda.

3. **Galeriden seçilen fotoğrafı kopyalama** (`PhotoUtils.kt`). Örtülü intent ve startActivityForResult derste var. Fotoğrafı uygulamanın kendi klasörüne kopyalamak küçük bir ek.

Android Studio bazı fonksiyonların üstünü çizecek (deprecated): `setHasOptionsMenu`, `onActivityResult`, `startActivityForResult`, `setTargetFragment`. Bunlar derste anlatılan yapılar ve çalışıyorlar. Hoca sorarsa: "Derste gösterilen yapıyı kullandık. Yeni Android sürümlerinde bunların yerine Activity Result API ve Fragment Result API var."

---

## 6. Tasarımda sizin karar vereceğiniz yerler

1. Renkler ve tema: `res/values/colors.xml`, `themes.xml`
2. Uygulama ikonu (şimdilik Android'in hazır harita ikonu)
3. Kategori filtreleri şimdilik RadioButton. Chip'e çevrilebilir.
4. Haritadaki alt kart şimdilik düz bir LinearLayout. CardView ya da BottomSheet olabilir.
5. Pinler şimdilik renkli standart pinler. Her kategori için kendi ikonunuzu koyabilirsiniz.
6. `+` butonu şimdilik ImageButton. FloatingActionButton olabilir.
7. Giriş ekranına logo ya da görsel

Hoca "farklı widget kullanmayı" önemsediğini yazmış. 3, 4 ve 6. maddeler bunun için iyi fırsat.

---

## 7. Artı puan için öneriler (derste görülen yapılarla)

1. **Yatay ekran için ayrı layout** (`layout-land`, Hafta 2). Özellikle detay ekranında fotoğraf solda, bilgiler sağda.
2. **Birden çok fotoğraf** ve kaydırmalı galeri (ViewPager, Hafta 5).
3. **Etkinliği takvime ekle** butonu. Örtülü intent ile telefonun takvim uygulamasını açar (Hafta 9 mantığı).
4. **Mekanı ara** butonu. Mekana telefon numarası alanı ekleyip ACTION_DIAL ile arama ekranını açmak (örtülü intent).
5. Kaydedilenler ekranında **sıralama menüsü**: puana göre, isme göre (Hafta 6 menü).
6. **Erişilebilirlik**: bütün resim ve butonlara contentDescription (Hafta 7, Lesson 4).

---

## 8. Hocanın sorabileceği sorular

Hoca ikinize ayrı ayrı soru soracak. Her ikiniz de şunları anlatabilmeli:

1. **Ekran dönünce yazılar neden silinmiyor?**
   Activity yeniden oluşuyor. Id'si olan EditText, Spinner ve RadioGroup gibi view'ları Android kendisi saklıyor. Bizim tuttuğumuz değişkenleri (seçili konum, tarih, fotoğraf) `onSaveInstanceState` ile Bundle'a koyup geri alıyoruz.

2. **Konumu nasıl alıyorsunuz?**
   Önce izin var mı diye bakıyoruz, yoksa kullanıcıya soruyoruz. İzin varsa `FusedLocationProviderClient` ile anlık konumu alıp haritayı oraya götürüyoruz.

3. **Favoriler internet yokken nasıl görünüyor?**
   Bütün veriler telefondaki SQLite veritabanında duruyor. İnternet sadece harita görüntüsü için lazım.

4. **Örtülü intent nerede?**
   Yol Tarifi Al (ACTION_VIEW), Paylaş (ACTION_SEND + chooser), fotoğraf seçme (ACTION_GET_CONTENT).

5. **RecyclerView nasıl çalışıyor?**
   Adapter listeyi tutuyor, ViewHolder tek bir satırın view'larını tutuyor. Ekranda görünmeyen satırların view'ları yeni satırlar için tekrar kullanılıyor.

6. **Yorum diyaloğundaki puan detay ekranına nasıl geliyor?**
   Diyaloğa `setTargetFragment` ile detay fragment'ını hedef olarak veriyoruz. Tamam'a basılınca puan ve yorum bir Intent'e konup hedef fragment'ın `onActivityResult` fonksiyonuna gönderiliyor.

---

## 9. Teslim

Proje klasörü ve rapor tek bir zip'e: `ÖĞRENCİNO1_ÖĞRENCİNO2.zip`. Zip'lemeden önce `local.properties` dosyasını ve `build` klasörlerini çıkarın (Android Studio: **Build > Clean Project**).
