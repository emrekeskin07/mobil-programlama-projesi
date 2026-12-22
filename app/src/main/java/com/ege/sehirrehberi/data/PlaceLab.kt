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
 * Uygulamadaki bütün verilere tek giriş noktası. CriminalIntent'teki CrimeLab'in karşılığı.
 *
 * Hafta 4: Singleton. Uygulama boyunca bu sınıftan tek bir nesne var, ona PlaceLab.get(context) ile ulaşılır.
 * Hafta 2 (MVC): Ekranlar Firebase'i hiç bilmez, sadece bu sınıfın fonksiyonlarını çağırır.
 *
 * ---------------- VERİLER NEREDE? ----------------
 * Kullanıcılar : Firebase Authentication (kullanıcı adı + şifre)
 * Mekanlar     : Firestore "places" koleksiyonu
 * Yorumlar     : Firestore "reviews" koleksiyonu
 * Favoriler    : Firestore "favorites" koleksiyonu (her belge: hangi kullanıcı hangi mekanı favoriledi)
 * Profil       : Firestore "users/{uid}" belgesi (ad, soyad, yaş, hakkımda, fotoğraf)
 *
 * ---------------- NASIL ÇALIŞIYOR? ----------------
 * Firestore'dan veri okumak internet gerektirdiği için cevap hemen gelmez (asenkron).
 * Bu yüzden giriş yapılınca start() ile koleksiyonları "dinlemeye" başlıyoruz (addSnapshotListener).
 * Firestore her değişiklikte (biz ya da başka bir telefon veri eklediğinde) bize güncel listeyi gönderir,
 * biz de onu aşağıdaki ArrayList'lerde tutarız. Ekranlar okurken bu listelerden okur, beklemez.
 * Liste değişince ekranlara Listener ile haber veririz, onlar da kendilerini yeniler.
 *
 * ---------------- İNTERNET YOKKEN ----------------
 * Firestore, okuduğu verilerin bir kopyasını telefonda saklar (offline persistence, Android'de varsayılan açık).
 * İnternet yokken favoriler ve mekanlar bu kopyadan gelir. İnternet yokken yapılan eklemeler de
 * sıraya alınır, internet gelince sunucuya gönderilir.
 */
class PlaceLab private constructor() {

    /**
     * Veri değişince haberdar olmak isteyen ekranların uygulayacağı interface.
     * Hafta 7 - Lesson 3: Interface. "fun interface" sayesinde lambda olarak yazılabiliyor:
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

    /** Giriş yapan kullanıcının profil bilgileri (Profil ekranında düzenleniyor). */
    var profile: UserProfile = UserProfile()
        private set

    private val listeners = mutableListOf<Listener>()
    private val registrations = mutableListOf<ListenerRegistration>()  // dinlemeyi durdurmak için
    private var listeningUserId: String? = null

    /** Mekan listesi Firestore'dan en az bir kez geldiyse true. */
    var isLoaded: Boolean = false
        private set

    // Türkçe alfabeye göre sıralama (Ç, Ş, İ, Ö doğru yere gelsin diye)
    private val turkishCollator = Collator.getInstance(Locale("tr", "TR"))

    // ===================== DİNLEME (canlı veri) =====================

    /** Giriş yapılınca çağrılır. Üç koleksiyonu ve kullanıcının profil belgesini dinlemeye başlar. */
    fun start(userId: String) {
        if (listeningUserId == userId) return    // zaten bu kullanıcı için dinliyoruz
        stop()
        listeningUserId = userId

        // 1) Mekanlar
        registrations += db.collection(PLACES).addSnapshotListener { snapshot, _ ->
            if (snapshot == null) return@addSnapshotListener   // hata olduysa eldeki listeyle devam
            places.clear()
            snapshot.documents.mapNotNullTo(places) { it.toPlace() }
            places.sortWith { a, b -> turkishCollator.compare(a.name, b.name) }
            isLoaded = true
            notifyListeners()
        }

        // 2) Yorumlar (en yeni en üstte)
        registrations += db.collection(REVIEWS).addSnapshotListener { snapshot, _ ->
            if (snapshot == null) return@addSnapshotListener
            reviews.clear()
            snapshot.documents.mapNotNullTo(reviews) { it.toReview() }
            reviews.sortByDescending { it.date }
            notifyListeners()
        }

        // 3) Sadece bu kullanıcının favorileri (whereEqualTo = SQL'deki WHERE)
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

        // 4) Bu kullanıcının profil belgesi (tek bir belgeyi de koleksiyon gibi dinleyebiliyoruz)
        registrations += db.collection(USERS).document(userId).addSnapshotListener { snapshot, _ ->
            if (snapshot == null) return@addSnapshotListener
            profile = snapshot.toUserProfile()
            notifyListeners()
        }
    }

    /** Çıkış yapılınca dinlemeyi durdurur ve bellekteki verileri temizler. */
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

    private fun notifyListeners() {
        // Kopya üzerinde dönüyoruz: bir ekran bu sırada kendini listeden çıkarırsa hata olmasın
        listeners.toList().forEach { it.onDataChanged() }
    }

    // ===================== KULLANICILAR (Firebase Authentication) =====================

    /**
     * Giriş. Firebase'in cevabı internetten geldiği için sonucu hemen döndüremiyoruz,
     * cevap gelince onResult fonksiyonunu çağırıyoruz (callback).
     * Başarılıysa user dolu errorMessage null, başarısızsa tersi.
     */
    fun login(username: String, password: String, onResult: (user: User?, errorMessage: Int?) -> Unit) {
        auth.signInWithEmailAndPassword(toEmail(username), password)
            .addOnSuccessListener { result -> onResult(result.user?.toAppUser(), null) }
            .addOnFailureListener { error -> onResult(null, errorMessageFor(error)) }
    }

    /** Kayıt. Kullanıcı adı alınmışsa Firebase FirebaseAuthUserCollisionException hatası verir. */
    fun register(username: String, password: String, onResult: (user: User?, errorMessage: Int?) -> Unit) {
        auth.createUserWithEmailAndPassword(toEmail(username), password)
            .addOnSuccessListener { result ->
                val user = result.user?.toAppUser()
                // Kullanıcı adını Firestore'a da yazıyoruz ki konsolda kullanıcılar görünsün
                user?.let { db.collection(USERS).document(it.id).set(mapOf(Fields.USERNAME to it.username)) }
                onResult(user, null)
            }
            .addOnFailureListener { error -> onResult(null, errorMessageFor(error)) }
    }

    /** Daha önce giriş yapılmışsa (Firebase oturumu hatırlar) o kullanıcıyı, yoksa null döner. */
    fun getSignedInUser(): User? = auth.currentUser?.toAppUser()

    fun logout() {
        auth.signOut()
        stop()
    }

    /** Firebase'in hata türüne göre kullanıcıya gösterilecek mesaj. */
    @StringRes
    private fun errorMessageFor(error: Exception): Int = when (error) {
        is FirebaseAuthUserCollisionException -> R.string.auth_username_taken
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> R.string.auth_wrong_credentials
        is FirebaseNetworkException -> R.string.auth_network_error
        else -> R.string.auth_error_generic
    }

    private fun FirebaseUser.toAppUser() = User(id = uid, username = email.orEmpty().substringBefore("@"))

    // ===================== PROFİL =====================

    /**
     * Profili kaydeder. SetOptions.merge(): belgedeki diğer alanlara (kullanıcı adı) dokunmadan
     * sadece verdiğimiz alanları günceller. merge olmasaydı set() kullanıcı adını silerdi.
     */
    fun updateProfile(userId: String, newProfile: UserProfile) {
        db.collection(USERS).document(userId).set(newProfile.toMap(), SetOptions.merge())
    }

    // ===================== MEKANLAR =====================

    /**
     * Haritada gösterilecek mekanlar.
     * @param category null ise bütün kategoriler gelir
     * @param query    arama çubuğuna yazılan metin, boşsa filtrelenmez
     */
    fun getPlaces(category: Category? = null, query: String = ""): List<Place> {
        val text = query.trim()
        // Hafta 7 - Lesson 2: List filters
        return places.filter { place ->
            (category == null || place.category == category) &&
                (text.isEmpty() || place.name.contains(text, ignoreCase = true))
        }
    }

    fun getPlace(id: UUID): Place? = places.find { it.id == id }

    /** Kullanıcının kendi eklediği mekanlar (Kaydedilenler ekranındaki "Eklediklerim" listesi). */
    fun getPlacesByOwner(userId: String): List<Place> = places.filter { it.ownerId == userId }

    /** Giriş yapan kullanıcının favoriye aldığı mekanlar. */
    fun getFavoritePlaces(): List<Place> = places.filter { it.id in favoriteIds }

    /**
     * Mekanı ekler ya da (aynı id ile) günceller. set() belge yoksa oluşturur, varsa üzerine yazar.
     * Firestore yazmayı önce telefondaki kopyaya yapar, bu yüzden dinleyiciler hemen haber alır
     * ve ekran internetten cevap beklemeden güncellenir.
     */
    fun addPlace(place: Place) {
        db.collection(PLACES).document(place.id.toString()).set(place.toMap())
    }

    fun updatePlace(place: Place) = addPlace(place)

    /** Mekanı, ona ait yorumları ve favori kayıtlarını siler. */
    fun deletePlace(placeId: UUID) {
        // Batch: birden fazla silme işlemini tek seferde, hep birlikte yapar
        val batch = db.batch()
        batch.delete(db.collection(PLACES).document(placeId.toString()))
        reviews.filter { it.placeId == placeId }.forEach {
            batch.delete(db.collection(REVIEWS).document(it.id.toString()))
        }
        batch.commit()

        // Bu mekanı favorileyen bütün kullanıcıların favori kayıtları
        db.collection(FAVORITES).whereEqualTo(Fields.PLACE_ID, placeId.toString()).get()
            .addOnSuccessListener { snapshot -> snapshot.documents.forEach { it.reference.delete() } }
    }

    // ===================== YORUMLAR =====================

    /** Bir mekanın yorumları, en yenisi en üstte. */
    fun getReviews(placeId: UUID): List<Review> = reviews.filter { it.placeId == placeId }

    /** Kullanıcının yazdığı yorumlar (Profil ekranındaki sayı için). */
    fun getReviewsByUser(userId: String): List<Review> = reviews.filter { it.userId == userId }

    fun addReview(review: Review) {
        db.collection(REVIEWS).document(review.id.toString()).set(review.toMap())
    }

    /** Yorumu siler. Ortalama puan yorumlardan hesaplandığı için ayrıca güncellemeye gerek yok. */
    fun deleteReview(reviewId: UUID) {
        db.collection(REVIEWS).document(reviewId.toString()).delete()
    }

    /**
     * Ortalama puan ve yorum sayısı. Hafta 7 - Lesson 3: Pair.
     * Kullanımı: val (ortalama, sayi) = placeLab.getRatingSummary(id)
     */
    fun getRatingSummary(placeId: UUID): Pair<Float, Int> {
        val placeReviews = getReviews(placeId)
        if (placeReviews.isEmpty()) return Pair(0f, 0)
        return Pair(placeReviews.map { it.rating }.average().toFloat(), placeReviews.size)
    }

    // ===================== FAVORİLER =====================

    fun isFavorite(placeId: UUID): Boolean = placeId in favoriteIds

    fun setFavorite(userId: String, placeId: UUID, favorite: Boolean) {
        // Belge adı "kullanıcı_mekan" olduğu için aynı mekan iki kez favorilenemez
        val document = db.collection(FAVORITES).document(favoriteDocumentId(userId, placeId))
        if (favorite) {
            document.set(mapOf(Fields.USER_ID to userId, Fields.PLACE_ID to placeId.toString()))
        } else {
            document.delete()
        }
    }

    // Hafta 7 - Lesson 3: Companion object. Java'daki static alanların ve get() metodunun Kotlin karşılığı.
    companion object {
        // Firestore koleksiyon adları (SQLite'taki tablo adlarının karşılığı)
        const val USERS = "users"
        const val PLACES = "places"
        const val REVIEWS = "reviews"
        const val FAVORITES = "favorites"

        /**
         * Firebase Authentication e-posta ile çalışıyor, uygulamamız ise kullanıcı adı istiyor.
         * Bu yüzden kullanıcı adını arka planda sahte bir e-postaya çeviriyoruz: demo -> demo@sehirrehberi.app
         */
        fun toEmail(username: String): String = "${username.lowercase()}@sehirrehberi.app"

        fun favoriteDocumentId(userId: String, placeId: UUID): String = "${userId}_$placeId"

        private var instance: PlaceLab? = null

        /** context artık kullanılmıyor, ama ekranlardaki çağrılar SQLite zamanındaki gibi kalsın diye duruyor. */
        @Suppress("UNUSED_PARAMETER")
        fun get(context: Context): PlaceLab {
            if (instance == null) {
                instance = PlaceLab()
            }
            return instance!!
        }
    }
}
