package com.ege.sehirrehberi.data

import android.content.Context
import androidx.annotation.DrawableRes
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.util.PhotoUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

/**
 * Uygulamanın hazır verileri: 3 kullanıcı, 4 mekan, 4 etkinlik ve yorumlar.
 * Uygulamayı ilk açan kişi boş bir haritayla karşılaşmasın diye bunları baştan yüklüyoruz.
 *
 * Giriş ekranı açılınca seedIfNeeded() fonksiyonunu çağırıyor. Bu fonksiyon şunları yapıyor:
 *   1. Firestore'da "meta/seed_v2" belgesi var mı diye bakıyor. Varsa veriler daha önce yüklenmiş, hiçbir şey yapmıyor.
 *   2. Yoksa demo, ayse ve can hesaplarını Firebase Authentication'da oluşturuyor.
 *   3. Mekanları, yorumları ve favorileri tek bir batch ile Firestore'a yazıp "meta/seed_v2" belgesini oluşturuyor.
 *   4. Firebase'de hesap oluşturunca o hesapla otomatik giriş yapılıyor, bu yüzden en sonda çıkış yapıyor.
 * Böylece veriler sadece bir kere yükleniyor, hangi telefon önce açılırsa o yüklüyor.
 *
 * Verileri sıfırlamak için Firebase Console'dan "meta" koleksiyonunu silip uygulamayı açmak yetiyor.
 * Mekanların id'leri hep aynı olduğu için tekrar yüklenince kopyaları oluşmuyor, eskilerinin üzerine yazılıyor.
 *
 * Mekan isimleri uydurma, koordinatlar İzmir'deki gerçek semtlere yakın.
 * Fotoğraflar res/drawable-nodpi klasöründe (Unsplash'ten, ücretsiz lisanslı).
 */
object SeedData {

    /** Hazır hesapların ortak şifresi. Firebase şifrenin en az 6 karakter olmasını istiyor. */
    const val PASSWORD = "123456"
    private val USERNAMES = listOf("demo", "ayse", "can")

    private const val ONE_DAY_MS = 24L * 60 * 60 * 1000
    private const val META = "meta"
    private const val SEED_DOCUMENT = "seed_v2"   // hazır verileri değiştirirsek numarayı artırıyoruz ki tekrar yüklensin

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Yükleme sürerken ekran döndürülürse giriş ekranı fonksiyonu tekrar çağırıyor.
    // Yükleme iki kere başlamasın diye durumu burada tutuyoruz, bekleyenleri de listede topluyoruz.
    private var isRunning = false
    private var isDone = false
    private val waitingCallbacks = mutableListOf<() -> Unit>()

    /** Bugünden belli bir gün sonrasının tarihi. Etkinlik tarihlerini böyle veriyoruz ki hep ileride görünsünler. */
    private fun daysFromNow(days: Int): Long = System.currentTimeMillis() + days * ONE_DAY_MS

    /** İsimden UUID üretiyor. Aynı isim her seferinde aynı id'yi veriyor, böylece mekanlar tekrar yüklenince kopyalanmıyor. */
    private fun seedId(name: String): UUID = UUID.nameUUIDFromBytes("seed:$name".toByteArray())

    /** Veriler yüklenmemişse yüklüyor. İş bitince (ya da yüklemeye gerek yoksa hemen) onDone'ı çağırıyor. */
    fun seedIfNeeded(context: Context, onDone: () -> Unit) {
        if (isDone) {
            onDone()
            return
        }
        waitingCallbacks += onDone
        if (isRunning) return
        isRunning = true
        val appContext = context.applicationContext

        db.collection(META).document(SEED_DOCUMENT).get()
            .addOnSuccessListener { document ->
                if (document.exists()) finish() else createUsers(appContext, mutableMapOf())
            }
            .addOnFailureListener { finish() }   // internet yoksa şimdilik geçiyoruz, bir sonraki açılışta tekrar deneniyor
    }

    /**
     * Hesapları sırayla oluşturuyor. Firebase'den bir hesabın cevabı gelmeden diğerine geçemiyoruz,
     * bu yüzden fonksiyon her cevap gelince kendini tekrar çağırıyor. Üç hesap da bitince verileri yazmaya geçiyor.
     * @param userIds şimdiye kadar oluşturulan hesaplar: kullanıcı adı -> Firebase uid
     */
    private fun createUsers(context: Context, userIds: MutableMap<String, String>) {
        if (userIds.size == USERNAMES.size) {
            writeData(context, userIds)
            return
        }
        val username = USERNAMES[userIds.size]
        val email = PlaceLab.toEmail(username)

        auth.createUserWithEmailAndPassword(email, PASSWORD)
            .addOnSuccessListener { result ->
                userIds[username] = result.user?.uid ?: return@addOnSuccessListener finish()
                createUsers(context, userIds)
            }
            .addOnFailureListener { error ->
                if (error is FirebaseAuthUserCollisionException) {
                    // Hesap daha önce oluşturulmuş. O zaman giriş yapıp uid'sini alıyoruz.
                    auth.signInWithEmailAndPassword(email, PASSWORD)
                        .addOnSuccessListener { result ->
                            userIds[username] = result.user?.uid ?: return@addOnSuccessListener finish()
                            createUsers(context, userIds)
                        }
                        .addOnFailureListener { finish() }
                } else {
                    finish()
                }
            }
    }

    /** Üç hesabın uid'si belli olunca mekanları, yorumları ve favorileri hazırlayıp Firestore'a yazıyor. */
    private fun writeData(context: Context, userIds: Map<String, String>) {
        val demo = userIds.getValue("demo")
        val ayse = userIds.getValue("ayse")
        val can = userIds.getValue("can")

        // Uygulamanın içindeki fotoğrafı Firestore'a yazabilmek için Base64 metnine çeviriyor
        fun photo(@DrawableRes resId: Int): List<String> =
            listOfNotNull(PhotoUtils.encodeResourceToBase64(context, resId))

        // ---- Mekanlar ve etkinlikler ----
        // Her mekanın sahibi (ownerId) hazır hesaplardan biri, böylece o hesapla girince mekanı düzenleyebiliyor
        val kordonKahve = Place(
            id = seedId("kordon_kahve"),
            name = "Kordon Köşe Kahve",
            category = Category.KAFE,
            description = "Deniz manzaralı, sakin bir kahveci. Akşamüstü gün batımını izlerken " +
                "üçüncü dalga kahvelerini denemek için ideal.",
            address = "Alsancak, Konak / İzmir",
            openingHours = "08:00 - 23:00",
            latitude = 38.4389, longitude = 27.1418,
            photos = photo(R.drawable.seed_kordon_kahve),
            ownerId = ayse
        )
        val kitapKafe = Place(
            id = seedId("kitap_kafe"),
            name = "Bornova Kitap Kafe",
            category = Category.KAFE,
            description = "Raflarındaki kitapları okuyabileceğin, öğrenci dostu bir kafe. Uzun masalar ve bol priz var.",
            address = "Bornova Merkez, İzmir",
            openingHours = "09:00 - 00:00",
            latitude = 38.4665, longitude = 27.2180,
            photos = photo(R.drawable.seed_kitap_kafe),
            ownerId = demo
        )
        val kampusSalon = Place(
            id = seedId("kampus_salon"),
            name = "Kampüs Çalışma Salonu",
            category = Category.CALISMA_ALANI,
            description = "Sessiz çalışma alanı, priz ve wifi var. Sınav haftası kalabalık olur, erken gelmekte fayda var.",
            address = "Ege Üniversitesi Kampüsü, Bornova / İzmir",
            openingHours = "07:00 - 23:00",
            latitude = 38.4557, longitude = 27.2265,
            photos = photo(R.drawable.seed_calisma_salonu),
            ownerId = demo
        )
        val ortakOfis = Place(
            id = seedId("ortak_ofis"),
            name = "Alsancak Ortak Ofis",
            category = Category.CALISMA_ALANI,
            description = "Günlük ücretle masa kiralanabilen ortak çalışma alanı. Toplantı odası ve mutfak var.",
            address = "Alsancak, Konak / İzmir",
            openingHours = "09:00 - 20:00",
            latitude = 38.4340, longitude = 27.1450,
            photos = photo(R.drawable.seed_ortak_ofis),
            ownerId = can
        )
        val acikHavaKonser = Place(
            id = seedId("acik_hava_konser"),
            name = "Kültürpark Açık Hava Konseri",
            category = Category.KONSER,
            description = "Yerel grupların sahne aldığı ücretsiz açık hava konseri.",
            address = "Kültürpark, Konak / İzmir",
            openingHours = "20:00",
            latitude = 38.4290, longitude = 27.1450,
            photos = photo(R.drawable.seed_acik_hava_konser),
            eventDate = daysFromNow(5),
            ownerId = ayse
        )
        val cazGecesi = Place(
            id = seedId("caz_gecesi"),
            name = "Karşıyaka Sahil Caz Gecesi",
            category = Category.KONSER,
            description = "Sahilde, deniz kenarında caz dinletisi.",
            address = "Karşıyaka Sahili, İzmir",
            openingHours = "21:00",
            latitude = 38.4560, longitude = 27.1040,
            photos = photo(R.drawable.seed_caz_gecesi),
            eventDate = daysFromNow(12),
            ownerId = can
        )
        val fotoSergi = Place(
            id = seedId("foto_sergi"),
            name = "Konak Fotoğraf Sergisi",
            category = Category.SERGI,
            description = "Eski İzmir fotoğraflarından oluşan sergi.",
            address = "Konak Meydanı, İzmir",
            openingHours = "10:00 - 18:00",
            latitude = 38.4189, longitude = 27.1287,
            photos = photo(R.drawable.seed_foto_sergi),
            eventDate = daysFromNow(3),
            ownerId = ayse
        )
        val resimSergi = Place(
            id = seedId("resim_sergi"),
            name = "Bornova Resim Sergisi",
            category = Category.SERGI,
            description = "Genç ressamların karma sergisi.",
            address = "Bornova, İzmir",
            openingHours = "11:00 - 19:00",
            latitude = 38.4630, longitude = 27.2150,
            photos = photo(R.drawable.seed_resim_sergi),
            eventDate = daysFromNow(20),
            ownerId = can
        )
        // Hepsini tek bir listede topluyoruz ki aşağıda döngüyle yazabilelim
        val places = listOf(kordonKahve, kitapKafe, kampusSalon, ortakOfis, acikHavaKonser, cazGecesi, fotoSergi, resimSergi)

        // ---- Yorumlar ----
        // Kısa yazabilmek için küçük bir yardımcı fonksiyon. daysAgo: yorum kaç gün önce yazılmış gibi görünsün.
        fun review(key: String, place: Place, userId: String, username: String, rating: Float, text: String, daysAgo: Int) =
            Review(seedId("review_$key"), place.id, userId, username, rating, text, daysFromNow(-daysAgo))

        val reviews = listOf(
            review("1", kordonKahve, demo, "demo", 5f, "Manzara çok güzel, kahvesi de iyi.", 10),
            review("2", kordonKahve, can, "can", 4f, "Hafta sonu biraz kalabalık.", 4),
            review("3", kampusSalon, ayse, "ayse", 4f, "Sessiz ama sınav haftasında yer bulmak zor.", 7),
            review("4", kampusSalon, can, "can", 5f, "Kampüste ders çalışmak için en iyi yer.", 3),
            review("5", kitapKafe, ayse, "ayse", 5f, "Ders çalışmak için en sevdiğim yer.", 2),
            review("6", kitapKafe, can, "can", 4f, "Kitap seçkisi güzel, tatlıları biraz pahalı.", 6),
            review("7", ortakOfis, demo, "demo", 4f, "İnternet hızlı, kahve ücretsiz.", 8),
            review("8", acikHavaKonser, demo, "demo", 5f, "Geçen yılki konser harikaydı!", 30),
            review("9", cazGecesi, ayse, "ayse", 5f, "Deniz kenarında caz, daha ne olsun.", 12),
            review("10", fotoSergi, demo, "demo", 3f, "Fotoğraflar güzel ama alan küçük.", 1),
            review("11", resimSergi, ayse, "ayse", 4f, "Genç sanatçıları desteklemek için gidin.", 5)
        )

        // ---- Hepsini tek bir batch ile yazıyoruz: ya hepsi yazılıyor ya hiçbiri, yarım kalmıyor ----
        val batch = db.batch()
        userIds.forEach { (username, uid) ->
            batch.set(db.collection(PlaceLab.USERS).document(uid), mapOf(Fields.USERNAME to username))
        }
        places.forEach { batch.set(db.collection(PlaceLab.PLACES).document(it.id.toString()), it.toMap()) }
        reviews.forEach { batch.set(db.collection(PlaceLab.REVIEWS).document(it.id.toString()), it.toMap()) }

        // demo hesabının Kaydedilenler ekranı boş görünmesin diye iki favori ekliyoruz
        for (place in listOf(kordonKahve, acikHavaKonser)) {
            batch.set(
                db.collection(PlaceLab.FAVORITES).document(PlaceLab.favoriteDocumentId(demo, place.id)),
                mapOf(Fields.USER_ID to demo, Fields.PLACE_ID to place.id.toString())
            )
        }
        batch.set(db.collection(META).document(SEED_DOCUMENT), mapOf("done" to true))

        batch.commit().addOnCompleteListener { finish() }
    }

    /** Yükleme bitti (ya da yarıda kaldı): oturumu kapatıp bekleyen ekranlara haber veriyor. */
    private fun finish() {
        auth.signOut()
        isRunning = false
        isDone = true
        val callbacks = waitingCallbacks.toList()
        waitingCallbacks.clear()
        callbacks.forEach { it() }
    }
}
