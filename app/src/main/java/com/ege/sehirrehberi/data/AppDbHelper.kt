package com.ege.sehirrehberi.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.ege.sehirrehberi.data.DbSchema.FavoriteTable
import com.ege.sehirrehberi.data.DbSchema.PlaceTable
import com.ege.sehirrehberi.data.DbSchema.ReviewTable
import com.ege.sehirrehberi.data.DbSchema.UserTable

/**
 * Hafta 9: Building Your Initial Database (SQLiteOpenHelper).
 * CriminalIntent'teki CrimeBaseHelper'ın karşılığı.
 *
 * Veritabanı dosyası yoksa onCreate çalışır: tabloları oluşturur ve hazır verileri ekler.
 * Dosya varsa onCreate tekrar çalışmaz, mevcut veriler kullanılır.
 * Bütün veriler telefonda tutulduğu için kaydedilen mekanlar internet yokken de görünür (proje şartı).
 */
class AppDbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE ${UserTable.NAME} (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "${UserTable.Cols.ID} TEXT, " +
                "${UserTable.Cols.USERNAME} TEXT UNIQUE, " +
                "${UserTable.Cols.PASSWORD} TEXT)"
        )

        db.execSQL(
            "CREATE TABLE ${PlaceTable.NAME} (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "${PlaceTable.Cols.ID} TEXT, " +
                "${PlaceTable.Cols.PLACE_NAME} TEXT, " +
                "${PlaceTable.Cols.CATEGORY} TEXT, " +
                "${PlaceTable.Cols.DESCRIPTION} TEXT, " +
                "${PlaceTable.Cols.ADDRESS} TEXT, " +
                "${PlaceTable.Cols.OPENING_HOURS} TEXT, " +
                "${PlaceTable.Cols.LATITUDE} REAL, " +
                "${PlaceTable.Cols.LONGITUDE} REAL, " +
                "${PlaceTable.Cols.PHOTO_PATH} TEXT, " +
                "${PlaceTable.Cols.EVENT_DATE} INTEGER, " +
                "${PlaceTable.Cols.OWNER_ID} TEXT)"
        )

        db.execSQL(
            "CREATE TABLE ${ReviewTable.NAME} (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "${ReviewTable.Cols.ID} TEXT, " +
                "${ReviewTable.Cols.PLACE_ID} TEXT, " +
                "${ReviewTable.Cols.USER_ID} TEXT, " +
                "${ReviewTable.Cols.USERNAME} TEXT, " +
                "${ReviewTable.Cols.RATING} REAL, " +
                "${ReviewTable.Cols.TEXT} TEXT, " +
                "${ReviewTable.Cols.DATE} INTEGER)"
        )

        db.execSQL(
            "CREATE TABLE ${FavoriteTable.NAME} (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "${FavoriteTable.Cols.USER_ID} TEXT, " +
                "${FavoriteTable.Cols.PLACE_ID} TEXT)"
        )

        // Hoca kontrolde sıfırdan veri girmek zorunda kalmasın diye hazır veriler (proje şartı)
        SeedData.insertAll(db)
    }

    /**
     * Şema değişirse (VERSION artırılırsa) çalışır. Geliştirme aşamasında en basit yol:
     * tabloları silip baştan oluşturmak. Hazır veriler de yeniden eklenir.
     * Tablo yapısını değiştirdiğinizde VERSION'ı 1 artırmayı unutmayın, yoksa eski tablo kalır ve uygulama çöker.
     */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS ${FavoriteTable.NAME}")
        db.execSQL("DROP TABLE IF EXISTS ${ReviewTable.NAME}")
        db.execSQL("DROP TABLE IF EXISTS ${PlaceTable.NAME}")
        db.execSQL("DROP TABLE IF EXISTS ${UserTable.NAME}")
        onCreate(db)
    }

    companion object {
        private const val VERSION = 1
        private const val DATABASE_NAME = "sehirRehberi.db"
    }
}
