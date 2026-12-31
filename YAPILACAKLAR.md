# KöşeBucak: Durum ve Yapılacaklar

Son güncelleme: 22 Aralık 2026 · Teslim: **28 Aralık 2026** (ders saatinde, bilgisayar başında kontrol)

## Çalıştırma notları

- Demo hesap: `demo / 123456` (diğer hazır kullanıcılar: `ayse`, `can`, şifre aynı)
- Google Maps anahtarı `local.properties` içinde: `MAPS_API_KEY=...`
  Bu dosya `.gitignore`'da olduğu için GitHub'a gitmez. Projeyi başka bilgisayarda açan kişi anahtarı kendi `local.properties` dosyasına eklemeli, yoksa harita boş görünür.
- Firebase ayarı `app/google-services.json` dosyasında (proje: `mobileprogramming-be4d8`).
  Bu dosya da `.gitignore`'da; içinde API anahtarı olduğu için GitHub'a gönderilmez.
  Projeyi yeni açan kişi dosyayı Firebase Console → Proje ayarları → Android uygulaması → `google-services.json` indir yoluyla almalı.
- **21.12.2026 olayı:** `google-services.json` yanlışlıkla açık depoya gönderildi, sonra git geçmişinden silindi.
  Sızan Firebase anahtarı Google Cloud Console'da yenilenmeli veya kısıtlanmalı (aşağıdaki listede).
- Emülatör konumu İzmir'e ayarlanmalı: `adb emu geo fix 27.1428 38.4237`

## PDF gereksinim kontrolü

| Gereksinim | Durum |
|---|---|
| Giriş / Kayıt (kullanıcı adı + şifre) | ✅ |
| Harita, GPS konumunu merkez alıyor | ✅ |
| Kategoriye göre farklı pinler | ✅ Her kategoriye kendi renginde ve ikonunda pin (22.12) |
| Üstte kategori çipleri + arama, altta özet kart | ✅ |
| Detay: ortalama puan, saatler, adres, yorumlar | ✅ |
| Detay: "Mekan fotoğrafları" | ✅ Kaydırmalı galeri (ViewPager2), mekan başına en fazla 4 fotoğraf (22.12) |
| "Yol Tarifi Al" ile Google Maps uygulamasını açma | ✅ |
| Yorum ve 1–5 yıldız ekleme | ✅ |
| Ekleme: + butonu, haritadan nokta veya "Mevcut Konumumu Kullan" | ✅ |
| Ekleme: fotoğraf, kategori, açıklama | ✅ Çoklu fotoğraf seçme, kapak seçme, kaldırma emülatörde gerçek resimlerle denendi (22.12) |
| Favoriler çevrimdışı görüntüleniyor | ✅ |
| Kendi eklediği mekânları yönetme (düzenle / sil) | ✅ |
| Basit back-end | ✅ Firebase Auth + Firestore. Güvenlik kuralları `firestore.rules`'ta hazır, **Console'da yayınlanması gerekiyor** |
| Hazır kullanıcı, mekân ve etkinlik | ✅ 3 kullanıcı, 4 mekân, 4 etkinlik, 11 yorum |
| Ekstra özellik | ✅ Filtre paneli (mesafe, puan, "şu an açık"), mesafe gösterimi, açık/kapalı durumu, Keşfet'te harita/liste görünümü (22.12) |
| En az 5 ekran | ✅ Auth, Keşfet, Detay, Mekan Ekle, Kaydedilenler, Profil + 3 diyalog |
| Ekran döndürme | ✅ Veri kaybolmuyor, harita ekranı yatayda düzenlendi (22.12) |
| RecyclerView | ✅ Yorumlar, Kaydedilenler, Profil, Keşfet listesi |
| Örtülü intent ile paylaşım | ✅ `ACTION_SEND` (Paylaş) + `ACTION_VIEW` (Yol tarifi) |
| Kaynak kodda detaylı yorumlar | ✅ |
| Rapor (özellikler, kod, ekran görüntüleri) | ❌ Yapılmadı |
| Zip (`ogrNo1_ogrNo2_ogrNo3.zip`, EgeDers'e) | ❌ Yapılmadı |

## Emülatör test sonuçları (21.12.2026)

Hiçbir adımda çökme olmadı.

- ✅ Kategori çipi filtresi, arama ve filtre paneli (4+ puan)
- ✅ Pine dokununca özet kart açılıyor, "Detaylar" ile detay ekranına gidiliyor
- ✅ Yorum ekleme: ortalama 4.5'ten 4.3'e doğru güncellendi
- ✅ Kendi yorumunu silme (22.12): yoruma uzun basınca onaylı silme; başkasının yorumunda çıkmıyor; ortalama 4.3'ten 4.5'e döndü
- ✅ Profil düzenleme (22.12): fotoğraf (galeriden, 400 px Base64), ad, soyad, yaş (13-120 kontrolü), hakkımda; `users/{uid}` belgesine merge ile yazılıyor
- ✅ Profil sekmeleri (22.12): "Eklediğim Mekanlar" (Mekanı düzenle / Sil, açıklama yazısıyla) ve "Yorumlarım" (dokununca mekan, basılı tutunca yorum silme); Mekan/Yorum kartları sekmeye, Favori kartı Kaydedilenler'e götürüyor
- ✅ Keşfet kartı (22.12): kapalıyken açıklama/adres/saat görünmüyor, yukarı çekildikçe beliriyor; kapalı kart yüksekliği yerleşim dinleyicisiyle hesaplanıyor
- ✅ Ekran testleri (22.12): 1080x2400 / 420dpi (S20 FE ile aynı, 411dp), küçük ekran 360x640dp, yazı boyutu %130, yatay
- ✅ Favori ekleme / çıkarma, Kaydedilenler listesi anında güncelleniyor
- ✅ Paylaş (seçici menü) ve Yol Tarifi Al (Google Maps uygulaması açılıyor)
- ✅ Mekan ekleme (GPS konumu ve mini harita), Profil'de görünme, düzenleme, silme (onaylı)
- ✅ Kategori menüsü; Konser/Sergi seçilince etkinlik tarihi seçici çıkıyor
- ✅ Uçak modunda, uygulama kapatılıp açılınca bile favoriler görünüyor
- ✅ Çıkış (onaylı), yanlış şifre uyarısı, "Şifreler aynı değil" uyarısı, demo ile giriş
- ✅ Döndürme: form alanları, seçili kart ve detay ekranı korunuyor

## Bulunan sorunlar

1. ~~Harita ekranı yatayda kötü görünüyor.~~ ✅ **22.12 çözüldü:** yatayda arama ve çipler sol üstte, butonlar sol altta, mekan kartı sağda kaydırılabilir yan panel. Emülatörde denendi.
2. ~~Pinler sadece renkle ayrılıyor.~~ ✅ **22.12 çözüldü:** kategori ikonlu pinler (`MarkerIcons.kt`). Emülatörde denendi.
3. ~~Detayda tek fotoğraf var.~~ ✅ **22.12 çözüldü:** detayda ViewPager2 galerisi ve "1 / 3" sayacı; ekleme ekranında yatay fotoğraf şeridi (çoklu seçim, uzun basınca kapak, çarpıyla kaldırma, döndürmede korunuyor). Eski tek fotoğraflı belgeler de okunuyor. Emülatörde denendi.
4. ~~Filtre panelindeki "Uygula" butonunun arka planı dolu değil.~~ ✅ **22.12 çözüldü:** `Widget.Material3.Button` stili verildi. Emülatörde denendi.
5. ~~Aramada sonuç bulununca harita o mekâna gitmiyor.~~ ✅ **22.12 çözüldü:** tek sonuçta mekâna yakınlaşıyor, birden fazlada hepsini ekrana sığdırıyor; klavyedeki Ara tuşu tek sonucun kartını açıyor. Emülatörde denendi.
6. ~~Hiç yorumu olmayan mekân "0.0" ve boş yıldızlarla görünüyor.~~ ✅ **22.12 çözüldü:** harita kartı, liste ve detayda "Henüz puan yok" yazıyor, yıldızlar gizli. Derleniyor; yorumsuz mekân olmadığı için emülatörde görülmedi.
7. "Cancel" ve "Dec 17" gibi yazılar emülatör İngilizce olduğu için çıkıyor. Türkçe telefonda sorun yok; istenirse sabit Türkçe metin ve tarih biçimi kullanılabilir.
8. ~~Profil kartlarında Düzenle/Sil satırının altında fazla boşluk var.~~ ✅ **22.12 çözüldü:** butonlar 40dp ve inset'siz, satır kartın kenarına negatif margin ile yaklaştırıldı. Emülatörde denendi, Kaydedilenler etkilenmedi.
9. ~~Dikey ekranda kapalı kartın butonları alt menüye çok yakın, uzun isimlerde arkasına giriyor.~~ ✅ **22.12 çözüldü:** kapalı kart yüksekliği butonların altına 24dp boşluk kalacak şekilde koddan hesaplanıyor. Ayrıca kart kapanırken başka mekan seçilince açılmama hatası giderildi. Emülatörde denendi.

## Test sırasında kalan veriler

- ~~Firestore'da Kordon Köşe Kahve'ye demo hesabıyla eklenmiş **"Test yorumu - emulator"** duruyor.~~ ✅ **22.12 silindi** (yeni "kendi yorumunu sil" özelliğiyle). Kordon Köşe Kahve yine 4.5 (2 değerlendirme).
- Test mekânı silindi, favoriler eski haline döndü.

## Kalan plan

| Gün | İş |
|---|---|
| 22 Aralık | Sorun 1 (yatay harita), 2 (ikonlu pinler), 4–6 (küçük düzeltmeler) |
| 22 Aralık | ✅ Fotoğraf galerisi, `firestore.rules` hazırlandı, README güncellendi |
| 23 Aralık | Kuralları Firebase Console'da yayınlama ve uygulamada deneme (giriş, yorum, favori, mekan ekle/düzenle/sil, profil) |
| 25 Aralık | Rapor: özellikler, kaynak kod, ekran görüntüleri |
| 26 Aralık | Sunum hazırlığı: ekranları 3 kişiye bölme, olası sorular ve cevaplar |
| 27 Aralık | Prova, zip hazırlama, EgeDers'e yükleme |
