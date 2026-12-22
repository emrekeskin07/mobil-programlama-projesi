package com.ege.sehirrehberi.data

import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.UserProfile
import com.google.firebase.firestore.DocumentSnapshot
import java.util.UUID

/*
 * Kotlin nesnelerini Firestore belgelerine, Firestore belgelerini Kotlin nesnelerine çeviren fonksiyonlar.
 *
 * SQLite'taki ContentValues (nesne -> satır) ve CursorWrapper (satır -> nesne) sınıflarının
 * Firestore'daki karşılığı. Firestore bir belgeyi "alan adı -> değer" şeklinde bir Map olarak saklar.
 *
 * Hafta 7 - Lesson 3: Extension functions. Place sınıfına toMap() fonksiyonu eklemiş gibi kullanıyoruz.
 */

// ---------- Firestore'daki alan adları (SQLite'taki sütun adlarının karşılığı) ----------
object Fields {
    const val NAME = "name"
    const val CATEGORY = "category"
    const val DESCRIPTION = "description"
    const val ADDRESS = "address"
    const val OPENING_HOURS = "openingHours"
    const val LATITUDE = "latitude"
    const val LONGITUDE = "longitude"
    const val PHOTO = "photo"     // eski belgelerdeki tek fotoğraf (profilde hâlâ kullanılıyor)
    const val PHOTOS = "photos"   // mekan fotoğrafları listesi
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

fun UserProfile.toMap(): Map<String, Any?> = mapOf(
    Fields.FIRST_NAME to firstName,
    Fields.LAST_NAME to lastName,
    Fields.AGE to age,                  // Firestore tam sayıları Long olarak saklar
    Fields.BIO to bio,
    Fields.PHOTO to photo
)

/** users/{uid} belgesinden profil. Alan yoksa (profil hiç düzenlenmemişse) boş değerler gelir. */
fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
    firstName = getString(Fields.FIRST_NAME).orEmpty(),
    lastName = getString(Fields.LAST_NAME).orEmpty(),
    age = getLong(Fields.AGE)?.toInt(),
    bio = getString(Fields.BIO).orEmpty(),
    photo = getString(Fields.PHOTO)
)

// ---------------------------- MEKAN ----------------------------

fun Place.toMap(): Map<String, Any?> = mapOf(
    Fields.NAME to name,
    Fields.CATEGORY to category.name,   // enum'u ismiyle saklıyoruz: "KAFE", "KONSER" ...
    Fields.DESCRIPTION to description,
    Fields.ADDRESS to address,
    Fields.OPENING_HOURS to openingHours,
    Fields.LATITUDE to latitude,
    Fields.LONGITUDE to longitude,
    Fields.PHOTOS to photos,            // Firestore listeleri "array" olarak saklar
    Fields.EVENT_DATE to eventDate,
    Fields.OWNER_ID to ownerId
)

/** Belge bozuksa (ör. elle yanlış girilmiş) null döner, uygulama çökmez. */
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
} catch (e: IllegalArgumentException) {   // id UUID değilse ya da kategori adı tanınmıyorsa
    null
}

/**
 * Mekanın fotoğrafları. Galeri eklenmeden önce kaydedilen belgelerde liste yok, tek bir "photo" alanı var;
 * onları da tek fotoğraflı liste olarak okuyoruz. Mekan bir kez düzenlenince yeni biçimde kaydedilir.
 */
private fun DocumentSnapshot.readPhotos(): List<String> {
    val list = get(Fields.PHOTOS) as? List<*>
    return list?.filterIsInstance<String>() ?: listOfNotNull(getString(Fields.PHOTO))
}

// ---------------------------- YORUM ----------------------------

fun Review.toMap(): Map<String, Any?> = mapOf(
    Fields.PLACE_ID to placeId.toString(),
    Fields.USER_ID to userId,
    Fields.USERNAME to username,
    Fields.RATING to rating.toDouble(),     // Firestore ondalıklı sayıları Double olarak saklar
    Fields.TEXT to text,
    Fields.DATE to date
)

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
