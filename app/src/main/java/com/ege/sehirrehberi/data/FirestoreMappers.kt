package com.ege.sehirrehberi.data

import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.UserProfile
import com.google.firebase.firestore.DocumentSnapshot
import java.util.UUID

/*
 * Kotlin nesnelerimizi Firestore belgesine, Firestore belgelerini de tekrar nesneye çeviren fonksiyonlar.
 *
 * Firestore bir belgeyi "alan adı -> değer" şeklinde bir Map olarak saklıyor.
 * Kaydederken nesneyi Map'e çeviriyoruz (toMap), okurken de belgeden alanları tek tek alıp nesne oluşturuyoruz.
 * Bu fonksiyonları extension function olarak yazdık, bu sayede place.toMap() ya da document.toPlace()
 * diye sanki o sınıfın kendi fonksiyonuymuş gibi çağırabiliyoruz.
 */

// Firestore'daki alan adları. Her yerde aynı ismi kullanmak ve yazım hatası yapmamak için sabit olarak tuttuk.
object Fields {
    const val NAME = "name"
    const val CATEGORY = "category"
    const val DESCRIPTION = "description"
    const val ADDRESS = "address"
    const val OPENING_HOURS = "openingHours"
    const val LATITUDE = "latitude"
    const val LONGITUDE = "longitude"
    const val PHOTO = "photo"     // profil fotoğrafı, eski mekan belgelerinde de tek fotoğraf bu alandaydı
    const val PHOTOS = "photos"   // mekan fotoğraflarının listesi
    const val EVENT_DATE = "eventDate"
    const val OWNER_ID = "ownerId"

    const val PLACE_ID = "placeId"
    const val USER_ID = "userId"
    const val USERNAME = "username"
    const val RATING = "rating"
    const val TEXT = "text"
    const val DATE = "date"

    // users/{uid} belgesindeki profil alanları
    const val FIRST_NAME = "firstName"
    const val LAST_NAME = "lastName"
    const val AGE = "age"
    const val BIO = "bio"
}

// ---------------------------- PROFİL ----------------------------

/** Profili Firestore'a yazılacak hale getiriyor. */
fun UserProfile.toMap(): Map<String, Any?> = mapOf(
    Fields.FIRST_NAME to firstName,
    Fields.LAST_NAME to lastName,
    Fields.AGE to age,                  // Firestore tam sayıları Long olarak saklıyor, okurken Int'e çeviriyoruz
    Fields.BIO to bio,
    Fields.PHOTO to photo
)

/** users/{uid} belgesinden profili oluşturuyor. Kullanıcı profilini hiç düzenlemediyse alanlar boş geliyor. */
fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
    firstName = getString(Fields.FIRST_NAME).orEmpty(),
    lastName = getString(Fields.LAST_NAME).orEmpty(),
    age = getLong(Fields.AGE)?.toInt(),
    bio = getString(Fields.BIO).orEmpty(),
    photo = getString(Fields.PHOTO)
)

// ---------------------------- MEKAN ----------------------------

/** Mekanı Firestore'a yazılacak hale getiriyor. Id'yi buraya koymuyoruz çünkü belgenin adı zaten id. */
fun Place.toMap(): Map<String, Any?> = mapOf(
    Fields.NAME to name,
    Fields.CATEGORY to category.name,   // enum'u adıyla saklıyoruz: "KAFE", "KONSER" gibi
    Fields.DESCRIPTION to description,
    Fields.ADDRESS to address,
    Fields.OPENING_HOURS to openingHours,
    Fields.LATITUDE to latitude,
    Fields.LONGITUDE to longitude,
    Fields.PHOTOS to photos,            // liste Firestore'da "array" olarak duruyor
    Fields.EVENT_DATE to eventDate,
    Fields.OWNER_ID to ownerId
)

/**
 * Belgeden mekanı oluşturuyor. Belge bozuksa (ör. konsoldan elle yanlış bir şey girildiyse)
 * uygulama çökmesin diye null döndürüyoruz, o mekan listede görünmüyor.
 */
fun DocumentSnapshot.toPlace(): Place? = try {
    Place(
        id = UUID.fromString(id),       // belgenin adı mekanın id'si
        name = getString(Fields.NAME).orEmpty(),
        category = Category.valueOf(getString(Fields.CATEGORY) ?: Category.KAFE.name),
        description = getString(Fields.DESCRIPTION).orEmpty(),
        address = getString(Fields.ADDRESS).orEmpty(),
        openingHours = getString(Fields.OPENING_HOURS).orEmpty(),
        latitude = getDouble(Fields.LATITUDE) ?: 0.0,
        longitude = getDouble(Fields.LONGITUDE) ?: 0.0,
        photos = readPhotos(),
        eventDate = getLong(Fields.EVENT_DATE),
        ownerId = getString(Fields.OWNER_ID)
    )
} catch (e: IllegalArgumentException) {   // id UUID değilse ya da kategori adı tanınmıyorsa buraya düşüyor
    null
}

/**
 * Mekanın fotoğraflarını okuyor. Galeriyi eklemeden önce her mekanda tek fotoğraf vardı ve "photo" alanında
 * duruyordu. Hazır mekanlar hâlâ öyle kayıtlı. "photos" listesi yoksa o eski alanı okuyup
 * tek elemanlı bir liste yapıyoruz. Mekan bir kere düzenlenince yeni şekilde (liste olarak) kaydediliyor.
 */
private fun DocumentSnapshot.readPhotos(): List<String> {
    val list = get(Fields.PHOTOS) as? List<*>
    return list?.filterIsInstance<String>() ?: listOfNotNull(getString(Fields.PHOTO))
}

// ---------------------------- YORUM ----------------------------

/** Yorumu Firestore'a yazılacak hale getiriyor. */
fun Review.toMap(): Map<String, Any?> = mapOf(
    Fields.PLACE_ID to placeId.toString(),
    Fields.USER_ID to userId,
    Fields.USERNAME to username,
    Fields.RATING to rating.toDouble(),     // Firestore ondalıklı sayıları Double olarak saklıyor
    Fields.TEXT to text,
    Fields.DATE to date
)

/** Belgeden yorumu oluşturuyor. Belge bozuksa null döndürüyor, o yorum listede görünmüyor. */
fun DocumentSnapshot.toReview(): Review? = try {
    Review(
        id = UUID.fromString(id),
        placeId = UUID.fromString(getString(Fields.PLACE_ID)),
        userId = getString(Fields.USER_ID).orEmpty(),
        username = getString(Fields.USERNAME).orEmpty(),
        rating = getDouble(Fields.RATING)?.toFloat() ?: 0f,
        text = getString(Fields.TEXT).orEmpty(),
        date = getLong(Fields.DATE) ?: 0L
    )
} catch (e: Exception) {
    null
}
