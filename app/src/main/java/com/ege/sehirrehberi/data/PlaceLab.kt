package com.ege.sehirrehberi.data

import android.content.Context
import androidx.annotation.StringRes
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.User
import com.ege.sehirrehberi.model.UserProfile
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.text.Collator
import java.util.Locale
import java.util.UUID

/**
 * Uygulamadaki bütün veri işlerini yapan sınıf. Ekranlar Firebase'le hiç doğrudan konuşmuyor,
 * hep bu sınıfın fonksiyonlarını çağırıyor. Böylece veriyle ilgili kod tek bir yerde duruyor,
 * ekranların kodu da sadece görüntüyle ilgileniyor.
 *
 * Uygulama boyunca bu sınıftan tek bir nesne var (singleton), her yerden PlaceLab.get(context) ile ulaşıyoruz.
 * Böylece bütün ekranlar aynı listeleri görüyor.
 *
 * ---------------- VERİLER NEREDE? ----------------
 * Kullanıcılar : Firebase Authentication (kullanıcı adı + şifre)
 * Mekanlar     : Firestore "places" koleksiyonu
 * Yorumlar     : Firestore "reviews" koleksiyonu
 * Favoriler    : Firestore "favorites" koleksiyonu (her belge: hangi kullanıcı hangi mekanı favoriledi)
 * Profil       : Firestore "users/{uid}" belgesi (ad, soyad, yaş, hakkımda, fotoğraf)
 *
 * ---------------- NASIL ÇALIŞIYOR? ----------------
 * Firestore'dan veri okumak internet üzerinden olduğu için cevap hemen gelmiyor.
 * Bu yüzden kullanıcı giriş yapınca start() ile koleksiyonları "dinlemeye" başlıyoruz (addSnapshotListener).
 * Firestore her değişiklikte (biz ya da başka bir telefon bir şey eklediğinde) bize güncel listeyi gönderiyor,
 * biz de bunu aşağıdaki listelerde tutuyoruz. Ekranlar veriyi bu listelerden okuyor, beklemiyor.
 * Liste değişince ekranlara Listener ile haber veriyoruz, onlar da kendilerini yeniliyor.
 *
 * ---------------- İNTERNET YOKKEN ----------------
 * Firestore okuduğu verilerin bir kopyasını telefonda saklıyor (Android'de bu özellik varsayılan olarak açık).
 * İnternet yokken favoriler ve mekanlar bu kopyadan geliyor. İnternet yokken yapılan değişiklikler de
 * sıraya alınıyor, internet gelince sunucuya gönderiliyor.
 */
class PlaceLab private constructor() {

    /**
     * Veri değişince haber almak isteyen ekranların kullandığı arayüz.
     * "fun interface" yazdığımız için tek satırda lambda olarak oluşturulabiliyor:
     *   val listener = PlaceLab.Listener { updateUI() }
     */
    fun interface Listener {
        fun onDataChanged()
    }

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Firestore'dan gelen verilerin bellekteki kopyası
    private val places = mutableListOf<Place>()
    private val reviews = mutableListOf<Review>()
    private val favoriteIds = mutableSetOf<UUID>()   // giriş yapan kullanıcının favori mekanlarının id'leri

    /** Giriş yapan kullanıcının profil bilgileri (Profil ekranında gösterilip düzenleniyor). */
    var profile: UserProfile = UserProfile()
        private set

    private val listeners = mutableListOf<Listener>()                    // haber bekleyen ekranlar
    private val registrations = mutableListOf<ListenerRegistration>()  // Firestore dinlemelerini sonra durdurabilmek için
    private var listeningUserId: String? = null                          // şu an kimin verilerini dinliyoruz

    /** Mekan listesi Firestore'dan en az bir kere geldiyse true. Ondan önce liste boş olabilir. */
    var isLoaded: Boolean = false
        private set

    // İsimleri Türk alfabesine göre sıralamak için. Normal sıralamada Ç, Ş, İ, Ö gibi harfler en sona gidiyor.
    private val turkishCollator = Collator.getInstance(Locale("tr", "TR"))

    // ===================== CANLI VERİ DİNLEME =====================

    /** Kullanıcı giriş yapınca çağrılıyor. Üç koleksiyonu ve kullanıcının profil belgesini dinlemeye başlıyor. */
    fun start(userId: String) {
        if (listeningUserId == userId) return    // bu kullanıcıyı zaten dinliyoruz, tekrar başlatmaya gerek yok
        stop()                                   // başka bir kullanıcının dinlemesi açık kaldıysa kapat
        listeningUserId = userId

        // 1) Mekanlar
        registrations += db.collection(PLACES).addSnapshotListener { snapshot, _ ->
            if (snapshot == null) return@addSnapshotListener   // hata olduysa elimizdeki listeyle devam ediyoruz
            places.clear()
            // Her belgeyi Place'e çeviriyoruz, bozuk belgeler (null dönenler) listeye girmiyor
            snapshot.documents.mapNotNullTo(places) { it.toPlace() }
            places.sortWith { a, b -> turkishCollator.compare(a.name, b.name) }
            isLoaded = true
            notifyListeners()
        }

        // 2) Yorumlar, en yenisi en üstte olacak şekilde
        registrations += db.collection(REVIEWS).addSnapshotListener { snapshot, _ ->
            if (snapshot == null) return@addSnapshotListener
            reviews.clear()
            snapshot.documents.mapNotNullTo(reviews) { it.toReview() }
            reviews.sortByDescending { it.date }
            notifyListeners()
        }

        // 3) Favoriler. Herkesin favorisini değil, sadece bu kullanıcınınkileri istiyoruz (whereEqualTo).
        registrations += db.collection(FAVORITES)
            .whereEqualTo(Fields.USER_ID, userId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                favoriteIds.clear()
                for (document in snapshot.documents) {
                    document.getString(Fields.PLACE_ID)?.let { favoriteIds += UUID.fromString(it) }
                }
                notifyListeners()
            }

        // 4) Kullanıcının profil belgesi. Tek bir belgeyi de koleksiyon gibi dinleyebiliyoruz.
        registrations += db.collection(USERS).document(userId).addSnapshotListener { snapshot, _ ->
            if (snapshot == null) return@addSnapshotListener
            profile = snapshot.toUserProfile()
            notifyListeners()
        }
    }

    /** Çıkış yapılınca dinlemeleri durdurup bellekteki bütün verileri temizliyor. */
    fun stop() {
        registrations.forEach { it.remove() }
        registrations.clear()
        places.clear()
        reviews.clear()
        favoriteIds.clear()
        profile = UserProfile()
        isLoaded = false
        listeningUserId = null
    }

    fun addListener(listener: Listener) {
        listeners += listener
    }

    fun removeListener(listener: Listener) {
        listeners -= listener
    }

    /** Veri değişti, kayıtlı bütün ekranlara haber ver. */
    private fun notifyListeners() {
        // Listenin bir kopyası üzerinde dönüyoruz. Bir ekran haber alınca kendini listeden çıkarırsa
        // asıl liste dönerken değişmiş olur ve hata verir.
        listeners.toList().forEach { it.onDataChanged() }
    }

    // ===================== GİRİŞ / KAYIT (Firebase Authentication) =====================

    /**
     * Giriş yapıyor. Firebase'in cevabı internetten geldiği için sonucu return ile hemen döndüremiyoruz.
     * Onun yerine cevap gelince onResult fonksiyonunu çağırıyoruz (callback).
     * Giriş başarılıysa user dolu ve errorMessage null geliyor, başarısızsa tam tersi.
     */
    fun login(username: String, password: String, onResult: (user: User?, errorMessage: Int?) -> Unit) {
        auth.signInWithEmailAndPassword(toEmail(username), password)
            .addOnSuccessListener { result -> onResult(result.user?.toAppUser(), null) }
            .addOnFailureListener { error -> onResult(null, errorMessageFor(error)) }
    }

    /** Yeni hesap açıyor. Kullanıcı adı başkası tarafından alınmışsa Firebase hata veriyor. */
    fun register(username: String, password: String, onResult: (user: User?, errorMessage: Int?) -> Unit) {
        auth.createUserWithEmailAndPassword(toEmail(username), password)
            .addOnSuccessListener { result ->
                val user = result.user?.toAppUser()
                // Kullanıcı adını Firestore'a da yazıyoruz, users/{uid} belgesi bu şekilde oluşuyor
                user?.let { db.collection(USERS).document(it.id).set(mapOf(Fields.USERNAME to it.username)) }
                onResult(user, null)
            }
            .addOnFailureListener { error -> onResult(null, errorMessageFor(error)) }
    }

    /** Daha önce giriş yapılmışsa (Firebase oturumu hatırlıyor) o kullanıcıyı, yapılmamışsa null döndürüyor. */
    fun getSignedInUser(): User? = auth.currentUser?.toAppUser()

    fun logout() {
        auth.signOut()
        stop()
    }

    /** Firebase'in verdiği hatanın türüne bakıp kullanıcıya gösterilecek Türkçe mesajı seçiyor. */
    @StringRes
    private fun errorMessageFor(error: Exception): Int = when (error) {
        is FirebaseAuthUserCollisionException -> R.string.auth_username_taken
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> R.string.auth_wrong_credentials
        is FirebaseNetworkException -> R.string.auth_network_error
        else -> R.string.auth_error_generic
    }

    // Firebase'in kullanıcısını bizim User sınıfımıza çeviriyor. Kullanıcı adı e-postanın @'ten önceki kısmı.
    private fun FirebaseUser.toAppUser() = User(id = uid, username = email.orEmpty().substringBefore("@"))

    // ===================== PROFİL =====================

    /**
     * Profili kaydediyor. SetOptions.merge() kullanınca belgedeki diğer alanlara (kullanıcı adı) dokunulmuyor,
     * sadece verdiğimiz alanlar güncelleniyor. merge olmasaydı set() bütün belgeyi değiştirip kullanıcı adını silerdi.
     */
    fun updateProfile(userId: String, newProfile: UserProfile) {
        db.collection(USERS).document(userId).set(newProfile.toMap(), SetOptions.merge())
    }

    // ===================== MEKANLAR =====================

    /**
     * Haritada gösterilecek mekanlar.
     * @param category null ise bütün kategoriler geliyor
     * @param query    arama çubuğuna yazılan metin, boşsa isme göre filtrelemiyoruz
     */
    fun getPlaces(category: Category? = null, query: String = ""): List<Place> {
        val text = query.trim()
        // filter ile sadece iki koşula da uyan mekanları alıyoruz. Aramada büyük/küçük harf fark etmiyor.
        return places.filter { place ->
            (category == null || place.category == category) &&
                (text.isEmpty() || place.name.contains(text, ignoreCase = true))
        }
    }

    /** Id'si verilen mekan. Bulunamazsa (ör. silinmişse) null. */
    fun getPlace(id: UUID): Place? = places.find { it.id == id }

    /** Kullanıcının kendi eklediği mekanlar (Profil ekranındaki "Eklediğim Mekanlar" listesi). */
    fun getPlacesByOwner(userId: String): List<Place> = places.filter { it.ownerId == userId }

    /** Giriş yapan kullanıcının favoriye aldığı mekanlar. */
    fun getFavoritePlaces(): List<Place> = places.filter { it.id in favoriteIds }

    /**
     * Mekanı ekliyor ya da aynı id'yle tekrar çağrılırsa güncelliyor. set() belge yoksa oluşturuyor, varsa üzerine yazıyor.
     * Firestore yazma işlemini önce telefondaki kopyaya yapıyor, bu yüzden dinleyiciler hemen haber alıyor
     * ve ekran internetten cevap beklemeden güncelleniyor.
     */
    fun addPlace(place: Place) {
        db.collection(PLACES).document(place.id.toString()).set(place.toMap())
    }

    fun updatePlace(place: Place) = addPlace(place)

    /** Mekanı, o mekana yazılmış yorumları ve o mekanın favori kayıtlarını siliyor. */
    fun deletePlace(placeId: UUID) {
        // Batch: birden fazla işlemi tek seferde yapıyor. Ya hepsi oluyor ya hiçbiri, yarım kalmıyor.
        val batch = db.batch()
        batch.delete(db.collection(PLACES).document(placeId.toString()))
        reviews.filter { it.placeId == placeId }.forEach {
            batch.delete(db.collection(REVIEWS).document(it.id.toString()))
        }
        batch.commit()

        // Bu mekanı favorisine eklemiş bütün kullanıcıların favori kayıtlarını bulup siliyoruz.
        // Başkalarının favorilerini bellekte tutmadığımız için önce Firestore'dan arıyoruz.
        db.collection(FAVORITES).whereEqualTo(Fields.PLACE_ID, placeId.toString()).get()
            .addOnSuccessListener { snapshot -> snapshot.documents.forEach { it.reference.delete() } }
    }

    // ===================== YORUMLAR =====================

    /** Bir mekanın yorumları, en yenisi en üstte. */
    fun getReviews(placeId: UUID): List<Review> = reviews.filter { it.placeId == placeId }

    /** Kullanıcının yazdığı bütün yorumlar (Profil ekranındaki "Yorumlarım" sekmesi ve yorum sayısı için). */
    fun getReviewsByUser(userId: String): List<Review> = reviews.filter { it.userId == userId }

    fun addReview(review: Review) {
        db.collection(REVIEWS).document(review.id.toString()).set(review.toMap())
    }

    /** Yorumu siliyor. Ortalama puanı her seferinde yorumlardan hesapladığımız için ayrıca güncellemiyoruz. */
    fun deleteReview(reviewId: UUID) {
        db.collection(REVIEWS).document(reviewId.toString()).delete()
    }

    /**
     * Mekanın ortalama puanı ve yorum sayısı. İki değeri birlikte döndürmek için Pair kullandık.
     * Çağıran yer ikisini tek satırda ayırabiliyor: val (ortalama, sayi) = placeLab.getRatingSummary(id)
     */
    fun getRatingSummary(placeId: UUID): Pair<Float, Int> {
        val placeReviews = getReviews(placeId)
        if (placeReviews.isEmpty()) return Pair(0f, 0)
        return Pair(placeReviews.map { it.rating }.average().toFloat(), placeReviews.size)
    }

    // ===================== FAVORİLER =====================

    fun isFavorite(placeId: UUID): Boolean = placeId in favoriteIds

    /** Mekanı favorilere ekliyor (favorite = true) ya da favorilerden çıkarıyor (false). */
    fun setFavorite(userId: String, placeId: UUID, favorite: Boolean) {
        // Belgenin adı "kullanıcıId_mekanId". Böylece aynı kullanıcı aynı mekanı iki kere favorileyemiyor,
        // silerken de belgeyi aramadan adından bulabiliyoruz.
        val document = db.collection(FAVORITES).document(favoriteDocumentId(userId, placeId))
        if (favorite) {
            document.set(mapOf(Fields.USER_ID to userId, Fields.PLACE_ID to placeId.toString()))
        } else {
            document.delete()
        }
    }

    // companion object içindekiler sınıfa ait, nesne oluşturmadan PlaceLab.toEmail(...) gibi çağrılabiliyor
    companion object {
        // Firestore koleksiyonlarının adları
        const val USERS = "users"
        const val PLACES = "places"
        const val REVIEWS = "reviews"
        const val FAVORITES = "favorites"

        /**
         * Firebase Authentication e-posta ve şifreyle çalışıyor, bizim uygulamamız ise kullanıcı adı istiyor.
         * Bu yüzden kullanıcı adını arka planda e-posta gibi bir şeye çeviriyoruz: demo -> demo@sehirrehberi.app
         * Kullanıcı bunu hiç görmüyor.
         */
        fun toEmail(username: String): String = "${username.lowercase()}@sehirrehberi.app"

        fun favoriteDocumentId(userId: String, placeId: UUID): String = "${userId}_$placeId"

        private var instance: PlaceLab? = null

        /**
         * Tek PlaceLab nesnesini döndürüyor, ilk çağrıldığında oluşturuyor.
         * context parametresini aslında kullanmıyoruz ama ekranlardaki bütün çağrılar
         * PlaceLab.get(context) şeklinde olduğu için parametreyi bıraktık.
         */
        @Suppress("UNUSED_PARAMETER")
        fun get(context: Context): PlaceLab {
            if (instance == null) {
                instance = PlaceLab()
            }
            return instance!!
        }
    }
}
