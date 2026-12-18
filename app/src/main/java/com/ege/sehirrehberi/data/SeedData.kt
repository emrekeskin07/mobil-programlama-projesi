package com.ege.sehirrehberi.data

import android.database.sqlite.SQLiteDatabase
import com.ege.sehirrehberi.data.DbSchema.FavoriteTable
import com.ege.sehirrehberi.data.DbSchema.PlaceTable
import com.ege.sehirrehberi.data.DbSchema.ReviewTable
import com.ege.sehirrehberi.data.DbSchema.UserTable
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.User

/**
 * Hazır veriler (proje şartı: "uygulama açıldığında birkaç hazır kullanıcı, mekan ve etkinlik olsun").
 * Veritabanı ilk oluşturulduğunda AppDbHelper.onCreate içinden bir kez çağrılır.
 *
 * Mekan isimleri uydurma, koordinatlar İzmir'deki gerçek semtlere yakın.
 * Kendi mekanlarınızı eklemek için listeye yeni Place(...) satırları ekleyin,
 * sonra uygulamayı telefondan silip tekrar kurun (ya da AppDbHelper'daki VERSION'ı artırın).
 *
 * Hafta 7 - Lesson 3: Object/singleton. Bu sınıftan tek bir tane var, nesne oluşturmaya gerek yok.
 */
object SeedData {

    private const val ONE_DAY_MS = 24L * 60 * 60 * 1000

    /** Bugünden belli bir gün sonrasının tarihi. Etkinlikler hep gelecekte görünsün diye. */
    private fun daysFromNow(days: Int): Long = System.currentTimeMillis() + days * ONE_DAY_MS

    fun insertAll(db: SQLiteDatabase) {
        // ---- Kullanıcılar (hepsinin şifresi 1234) ----
        val demo = User(username = "demo", password = "1234")
        val ayse = User(username = "ayse", password = "1234")
        val can = User(username = "can", password = "1234")
        listOf(demo, ayse, can).forEach { db.insert(UserTable.NAME, null, it.toContentValues()) }

        // ---- Mekanlar ve etkinlikler ----
        val kordonKahve = Place(
            name = "Kordon Köşe Kahve",
            category = Category.KAFE,
            description = "Deniz manzaralı, sakin bir kahveci. Akşamüstü gün batımı için ideal.",
            address = "Alsancak, Konak / İzmir",
            openingHours = "08:00 - 23:00",
            latitude = 38.4389, longitude = 27.1418,
            ownerId = ayse.id
        )
        val kitapKafe = Place(
            name = "Bornova Kitap Kafe",
            category = Category.KAFE,
            description = "Raflarındaki kitapları okuyabileceğin, öğrenci dostu bir kafe.",
            address = "Bornova Merkez, İzmir",
            openingHours = "09:00 - 00:00",
            latitude = 38.4665, longitude = 27.2180,
            ownerId = demo.id
        )
        val kampusSalon = Place(
            name = "Kampüs Çalışma Salonu",
            category = Category.CALISMA_ALANI,
            description = "Sessiz çalışma alanı, priz ve wifi var. Sınav haftası kalabalık olur.",
            address = "Ege Üniversitesi Kampüsü, Bornova / İzmir",
            openingHours = "07:00 - 23:00",
            latitude = 38.4557, longitude = 27.2265,
            ownerId = demo.id
        )
        val ortakOfis = Place(
            name = "Alsancak Ortak Ofis",
            category = Category.CALISMA_ALANI,
            description = "Günlük ücretle masa kiralanabilen ortak çalışma alanı.",
            address = "Alsancak, Konak / İzmir",
            openingHours = "09:00 - 20:00",
            latitude = 38.4340, longitude = 27.1450,
            ownerId = can.id
        )
        val acikHavaKonser = Place(
            name = "Kültürpark Açık Hava Konseri",
            category = Category.KONSER,
            description = "Yerel grupların sahne aldığı ücretsiz açık hava konseri.",
            address = "Kültürpark, Konak / İzmir",
            openingHours = "20:00",
            latitude = 38.4290, longitude = 27.1450,
            eventDate = daysFromNow(5),
            ownerId = ayse.id
        )
        val cazGecesi = Place(
            name = "Karşıyaka Sahil Caz Gecesi",
            category = Category.KONSER,
            description = "Sahilde caz dinletisi.",
            address = "Karşıyaka Sahili, İzmir",
            openingHours = "21:00",
            latitude = 38.4560, longitude = 27.1040,
            eventDate = daysFromNow(12),
            ownerId = can.id
        )
        val fotoSergi = Place(
            name = "Konak Fotoğraf Sergisi",
            category = Category.SERGI,
            description = "Eski İzmir fotoğraflarından oluşan sergi.",
            address = "Konak Meydanı, İzmir",
            openingHours = "10:00 - 18:00",
            latitude = 38.4189, longitude = 27.1287,
            eventDate = daysFromNow(3),
            ownerId = ayse.id
        )
        val resimSergi = Place(
            name = "Bornova Resim Sergisi",
            category = Category.SERGI,
            description = "Genç ressamların karma sergisi.",
            address = "Bornova, İzmir",
            openingHours = "11:00 - 19:00",
            latitude = 38.4630, longitude = 27.2150,
            eventDate = daysFromNow(20),
            ownerId = can.id
        )
        val places = listOf(kordonKahve, kitapKafe, kampusSalon, ortakOfis, acikHavaKonser, cazGecesi, fotoSergi, resimSergi)
        places.forEach { db.insert(PlaceTable.NAME, null, it.toContentValues()) }

        // ---- Yorumlar ----
        val reviews = listOf(
            Review(placeId = kordonKahve.id, userId = demo.id, username = demo.username, rating = 5f,
                text = "Manzara çok güzel, kahvesi de iyi.", date = daysFromNow(-10)),
            Review(placeId = kordonKahve.id, userId = can.id, username = can.username, rating = 4f,
                text = "Hafta sonu biraz kalabalık.", date = daysFromNow(-4)),
            Review(placeId = kampusSalon.id, userId = ayse.id, username = ayse.username, rating = 4f,
                text = "Sessiz ama sınav haftasında yer bulmak zor.", date = daysFromNow(-7)),
            Review(placeId = kitapKafe.id, userId = ayse.id, username = ayse.username, rating = 5f,
                text = "Ders çalışmak için en sevdiğim yer.", date = daysFromNow(-2)),
            Review(placeId = fotoSergi.id, userId = demo.id, username = demo.username, rating = 3f,
                text = "Fotoğraflar güzel ama alan küçük.", date = daysFromNow(-1))
        )
        reviews.forEach { db.insert(ReviewTable.NAME, null, it.toContentValues()) }

        // ---- Favoriler (demo kullanıcısının Kaydedilenler ekranı boş görünmesin) ----
        db.insert(FavoriteTable.NAME, null, favoriteContentValues(demo.id, kordonKahve.id))
        db.insert(FavoriteTable.NAME, null, favoriteContentValues(demo.id, acikHavaKonser.id))
    }
}
