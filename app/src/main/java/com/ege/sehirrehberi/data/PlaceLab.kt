package com.ege.sehirrehberi.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.ege.sehirrehberi.data.DbSchema.FavoriteTable
import com.ege.sehirrehberi.data.DbSchema.PlaceTable
import com.ege.sehirrehberi.data.DbSchema.ReviewTable
import com.ege.sehirrehberi.data.DbSchema.UserTable
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.User
import java.io.File
import java.util.UUID

/**
 * Uygulamadaki bütün verilere tek giriş noktası. CriminalIntent'teki CrimeLab'in karşılığı.
 *
 * Hafta 4: Singleton. Uygulama boyunca bu sınıftan tek bir nesne var, ona PlaceLab.get(context) ile ulaşılır.
 * Hafta 9: Veriler SQLite veritabanında. Ekranlar veritabanını hiç bilmez, sadece bu sınıfın
 * fonksiyonlarını çağırır (MVC'de Model katmanı, Hafta 2).
 *
 * Proje dokümanı verileri bir ArrayList'te tutmaya da izin veriyor. SQLite seçmemizin sebebi:
 * favorilerin internet yokken ve uygulama kapanıp açılınca da kaybolmaması.
 */
class PlaceLab private constructor(context: Context) {

    private val appContext: Context = context.applicationContext
    private val database: SQLiteDatabase = AppDbHelper(appContext).writableDatabase

    // ===================== KULLANICILAR =====================

    /** Yeni kullanıcı ekler. Kullanıcı adı alınmışsa false döner. */
    fun addUser(user: User): Boolean {
        if (findUserByName(user.username) != null) return false
        database.insert(UserTable.NAME, null, user.toContentValues())
        return true
    }

    /** Kullanıcı adı ve şifre doğruysa kullanıcıyı, yanlışsa null döner. */
    fun login(username: String, password: String): User? {
        val cursor = UserCursorWrapper(
            database.query(
                UserTable.NAME, null,
                "${UserTable.Cols.USERNAME} = ? AND ${UserTable.Cols.PASSWORD} = ?",
                arrayOf(username, password),
                null, null, null
            )
        )
        // use { } işi bitince cursor'ı kapatır (CriminalIntent'teki try/finally ile aynı iş)
        cursor.use { return if (it.moveToFirst()) it.getUser() else null }
    }

    private fun findUserByName(username: String): User? {
        val cursor = UserCursorWrapper(
            database.query(
                UserTable.NAME, null,
                "${UserTable.Cols.USERNAME} = ?", arrayOf(username),
                null, null, null
            )
        )
        cursor.use { return if (it.moveToFirst()) it.getUser() else null }
    }

    // ===================== MEKANLAR =====================

    /**
     * Haritada gösterilecek mekanlar.
     * @param category null ise bütün kategoriler gelir
     * @param query    arama çubuğuna yazılan metin, boşsa filtrelenmez
     */
    fun getPlaces(category: Category? = null, query: String = ""): List<Place> {
        val places = if (category == null) {
            queryPlaces(null, null)
        } else {
            queryPlaces("${PlaceTable.Cols.CATEGORY} = ?", arrayOf(category.name))
        }
        // Arama filtresini Kotlin tarafında yapıyoruz (Hafta 7 - Lesson 2: List filters).
        // SQLite'ın LIKE komutu Türkçe harflerde (Ç, Ş, İ) büyük-küçük harf ayrımını doğru yapmıyor.
        val text = query.trim()
        if (text.isEmpty()) return places
        return places.filter { it.name.contains(text, ignoreCase = true) }
    }

    fun getPlace(id: UUID): Place? =
        queryPlaces("${PlaceTable.Cols.ID} = ?", arrayOf(id.toString())).firstOrNull()

    /** Kullanıcının kendi eklediği mekanlar (Kaydedilenler ekranındaki "Eklediklerim" listesi). */
    fun getPlacesByOwner(userId: UUID): List<Place> =
        queryPlaces("${PlaceTable.Cols.OWNER_ID} = ?", arrayOf(userId.toString()))

    /** Kullanıcının favoriye aldığı mekanlar. */
    fun getFavoritePlaces(userId: UUID): List<Place> =
        queryPlaces(
            "${PlaceTable.Cols.ID} IN (SELECT ${FavoriteTable.Cols.PLACE_ID} FROM ${FavoriteTable.NAME} " +
                "WHERE ${FavoriteTable.Cols.USER_ID} = ?)",
            arrayOf(userId.toString())
        )

    fun addPlace(place: Place) {
        database.insert(PlaceTable.NAME, null, place.toContentValues())
    }

    fun updatePlace(place: Place) {
        database.update(
            PlaceTable.NAME, place.toContentValues(),
            "${PlaceTable.Cols.ID} = ?", arrayOf(place.id.toString())
        )
    }

    /** Mekanı, ona ait yorumları, favori kayıtlarını ve fotoğraf dosyasını siler. */
    fun deletePlace(placeId: UUID) {
        val args = arrayOf(placeId.toString())
        database.delete(ReviewTable.NAME, "${ReviewTable.Cols.PLACE_ID} = ?", args)
        database.delete(FavoriteTable.NAME, "${FavoriteTable.Cols.PLACE_ID} = ?", args)
        database.delete(PlaceTable.NAME, "${PlaceTable.Cols.ID} = ?", args)
        getPhotoFile(placeId).delete()
    }

    /** Mekan fotoğrafının telefonda kaydedileceği dosya (uygulamanın kendi klasöründe). */
    fun getPhotoFile(placeId: UUID): File = File(appContext.filesDir, "IMG_$placeId.jpg")

    private fun queryPlaces(whereClause: String?, whereArgs: Array<String>?): List<Place> {
        val cursor = PlaceCursorWrapper(
            database.query(
                PlaceTable.NAME, null, whereClause, whereArgs,
                null, null, "${PlaceTable.Cols.PLACE_NAME} COLLATE NOCASE"
            )
        )
        val places = mutableListOf<Place>()
        cursor.use {
            it.moveToFirst()
            while (!it.isAfterLast) {
                places.add(it.getPlace())
                it.moveToNext()
            }
        }
        return places
    }

    // ===================== YORUMLAR =====================

    /** Bir mekanın yorumları, en yenisi en üstte. */
    fun getReviews(placeId: UUID): List<Review> {
        val cursor = ReviewCursorWrapper(
            database.query(
                ReviewTable.NAME, null,
                "${ReviewTable.Cols.PLACE_ID} = ?", arrayOf(placeId.toString()),
                null, null, "${ReviewTable.Cols.DATE} DESC"
            )
        )
        val reviews = mutableListOf<Review>()
        cursor.use {
            it.moveToFirst()
            while (!it.isAfterLast) {
                reviews.add(it.getReview())
                it.moveToNext()
            }
        }
        return reviews
    }

    fun addReview(review: Review) {
        database.insert(ReviewTable.NAME, null, review.toContentValues())
    }

    /**
     * Ortalama puan ve yorum sayısı. Hafta 7 - Lesson 3: Pair.
     * Kullanımı: val (ortalama, sayi) = placeLab.getRatingSummary(id)
     */
    fun getRatingSummary(placeId: UUID): Pair<Float, Int> {
        val cursor = database.rawQuery(
            "SELECT AVG(${ReviewTable.Cols.RATING}), COUNT(*) FROM ${ReviewTable.NAME} " +
                "WHERE ${ReviewTable.Cols.PLACE_ID} = ?",
            arrayOf(placeId.toString())
        )
        cursor.use {
            if (!it.moveToFirst()) return Pair(0f, 0)
            val average = if (it.isNull(0)) 0f else it.getFloat(0)
            return Pair(average, it.getInt(1))
        }
    }

    // ===================== FAVORİLER =====================

    fun isFavorite(userId: UUID, placeId: UUID): Boolean {
        val cursor = database.query(
            FavoriteTable.NAME, null,
            "${FavoriteTable.Cols.USER_ID} = ? AND ${FavoriteTable.Cols.PLACE_ID} = ?",
            arrayOf(userId.toString(), placeId.toString()),
            null, null, null
        )
        cursor.use { return it.count > 0 }
    }

    fun setFavorite(userId: UUID, placeId: UUID, favorite: Boolean) {
        if (favorite) {
            if (!isFavorite(userId, placeId)) {
                database.insert(FavoriteTable.NAME, null, favoriteContentValues(userId, placeId))
            }
        } else {
            database.delete(
                FavoriteTable.NAME,
                "${FavoriteTable.Cols.USER_ID} = ? AND ${FavoriteTable.Cols.PLACE_ID} = ?",
                arrayOf(userId.toString(), placeId.toString())
            )
        }
    }

    // Hafta 7 - Lesson 3: Companion object. Java'daki static get() metodunun Kotlin karşılığı.
    companion object {
        private var instance: PlaceLab? = null

        fun get(context: Context): PlaceLab {
            if (instance == null) {
                instance = PlaceLab(context)
            }
            return instance!!
        }
    }
}
