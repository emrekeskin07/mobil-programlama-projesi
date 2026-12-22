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
 * Hazır veriler (proje şartı: "hazır yaratılmış kullanıcılar, mekan ve etkinlik noktaları oluşturunuz").
 *
 * Uygulama ilk açıldığında giriş ekranı seedIfNeeded() fonksiyonunu çağırır:
 *   1. Firestore'da "meta/seed_v2" belgesi var mı? Varsa veriler daha önce yüklenmiş, hiçbir şey yapma.
 *   2. Yoksa demo, ayse ve can hesaplarını Firebase Authentication'da oluştur.
 *   3. Mekanları, yorumları ve favorileri tek bir batch ile Firestore'a yaz, "meta/seed_v2" belgesini oluştur.
 *   4. Hesap oluşturmak otomatik giriş yaptırdığı için en sonda çıkış yap.
 * Böylece veriler sadece bir kez, hangi telefon önce açılırsa onun tarafından yüklenir.
 *
 * Verileri sıfırlamak için: Firebase Console > Firestore'dan "meta" koleksiyonunu silin, uygulamayı açın.
 * Mekan id'leri sabit olduğu için tekrar yüklemede aynı mekanların kopyası oluşmaz, üzerine yazılır.
 *
 * Mekan isimleri uydurma, koordinatlar İzmir'deki gerçek semtlere yakın.
 * Fotoğraflar res/drawable-nodpi klasöründe (Unsplash, ücretsiz lisans).
 * Hafta 7 - Lesson 3: Object/singleton.
 */
object SeedData {

    /** Hazır hesapların şifresi. Firebase en az 6 karakter istiyor. */
    const val PASSWORD = "123456"
    private val USERNAMES = listOf("demo", "ayse", "can")

    private const val ONE_DAY_MS = 24L * 60 * 60 * 1000
    private const val META = "meta"
    private const val SEED_DOCUMENT = "seed_v2"   // hazır veriler değişince numarayı artırın

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Ekran döndürülünce yükleme ikinci kez başlamasın diye durumu burada tutuyoruz
    private var isRunning = false
    private var isDone = false
    private val waitingCallbacks = mutableListOf<() -> Unit>()

    /** Bugünden belli bir gün sonrasının tarihi. Etkinlikler hep gelecekte görünsün diye. */
    private fun daysFromNow(days: Int): Long = System.currentTimeMillis() + days * ONE_DAY_MS

    /** Her zaman aynı UUID'yi üreten id: aynı isim -> aynı id. */
    private fun seedId(name: String): UUID = UUID.nameUUIDFromBytes("seed:$name".toByteArray())

    /** Veriler yoksa yükler, iş bitince (ya da gerek yoksa hemen) onDone'ı çağırır. */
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
            .addOnFailureListener { finish() }   // internet yoksa şimdilik geç, bir dahaki açılışta dener
    }

    /**
     * Hesapları sırayla oluşturur. Firebase'in cevabı gelmeden bir sonrakine geçemeyiz,
     * bu yüzden fonksiyon her cevap geldiğinde kendini tekrar çağırıyor (özyineleme).
     * @param userIds kullanıcı adı -> Firebase uid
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
                    // Hesap önceden oluşmuş. Giriş yapıp uid'sini alalım.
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

    private fun writeData(context: Context, userIds: Map<String, String>) {
        val demo = userIds.getValue("demo")
        val ayse = userIds.getValue("ayse")
        val can = userIds.getValue("can")

        // Uygulamanın içindeki fotoğrafı Base64 metnine çevirir (Firestore'a yazmak için)
        fun photo(@DrawableRes resId: Int): List<String> =
            listOfNotNull(PhotoUtils.encodeResourceToBase64(context, resId))

        // ---- Mekanlar ve etkinlikler ----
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
        val places = listOf(kordonKahve, kitapKafe, kampusSalon, ortakOfis, acikHavaKonser, cazGecesi, fotoSergi, resimSergi)

        // ---- Yorumlar ----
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

        // ---- Hepsini tek bir batch ile yaz: ya hepsi yazılır ya hiçbiri ----
        val batch = db.batch()
        userIds.forEach { (username, uid) ->
            batch.set(db.collection(PlaceLab.USERS).document(uid), mapOf(Fields.USERNAME to username))
        }
        places.forEach { batch.set(db.collection(PlaceLab.PLACES).document(it.id.toString()), it.toMap()) }
        reviews.forEach { batch.set(db.collection(PlaceLab.REVIEWS).document(it.id.toString()), it.toMap()) }

        // demo kullanıcısının Kaydedilenler ekranı boş görünmesin
        for (place in listOf(kordonKahve, acikHavaKonser)) {
            batch.set(
                db.collection(PlaceLab.FAVORITES).document(PlaceLab.favoriteDocumentId(demo, place.id)),
                mapOf(Fields.USER_ID to demo, Fields.PLACE_ID to place.id.toString())
            )
        }
        batch.set(db.collection(META).document(SEED_DOCUMENT), mapOf("done" to true))

        batch.commit().addOnCompleteListener { finish() }
    }

    /** Yükleme bitti (ya da yarıda kaldı): oturumu kapat ve bekleyen ekranlara haber ver. */
    private fun finish() {
        auth.signOut()
        isRunning = false
        isDone = true
        val callbacks = waitingCallbacks.toList()
        waitingCallbacks.clear()
        callbacks.forEach { it() }
    }
}
