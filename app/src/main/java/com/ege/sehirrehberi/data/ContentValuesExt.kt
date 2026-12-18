package com.ege.sehirrehberi.data

import android.content.ContentValues
import com.ege.sehirrehberi.data.DbSchema.FavoriteTable
import com.ege.sehirrehberi.data.DbSchema.PlaceTable
import com.ege.sehirrehberi.data.DbSchema.ReviewTable
import com.ege.sehirrehberi.data.DbSchema.UserTable
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.User
import java.util.UUID

/*
 * Hafta 9: Using ContentValues.
 * Veritabanına yazmak ya da güncellemek için nesneyi ContentValues'a (anahtar-değer çiftleri) çeviriyoruz.
 * CriminalIntent'te bu iş CrimeLab.getContentValues(crime) ile yapılıyordu.
 * Burada aynı işi Kotlin'in extension function özelliğiyle yazdık (Hafta 7 - Lesson 3):
 * böylece place.toContentValues() şeklinde çağırabiliyoruz.
 */

fun User.toContentValues(): ContentValues = ContentValues().apply {
    put(UserTable.Cols.ID, id.toString())
    put(UserTable.Cols.USERNAME, username)
    put(UserTable.Cols.PASSWORD, password)
}

fun Place.toContentValues(): ContentValues = ContentValues().apply {
    put(PlaceTable.Cols.ID, id.toString())
    put(PlaceTable.Cols.PLACE_NAME, name)
    put(PlaceTable.Cols.CATEGORY, category.name)   // enum'ı ismiyle saklıyoruz: "KAFE", "SERGI" gibi
    put(PlaceTable.Cols.DESCRIPTION, description)
    put(PlaceTable.Cols.ADDRESS, address)
    put(PlaceTable.Cols.OPENING_HOURS, openingHours)
    put(PlaceTable.Cols.LATITUDE, latitude)
    put(PlaceTable.Cols.LONGITUDE, longitude)
    put(PlaceTable.Cols.PHOTO_PATH, photoPath)
    put(PlaceTable.Cols.EVENT_DATE, eventDate)
    put(PlaceTable.Cols.OWNER_ID, ownerId?.toString())
}

fun Review.toContentValues(): ContentValues = ContentValues().apply {
    put(ReviewTable.Cols.ID, id.toString())
    put(ReviewTable.Cols.PLACE_ID, placeId.toString())
    put(ReviewTable.Cols.USER_ID, userId.toString())
    put(ReviewTable.Cols.USERNAME, username)
    put(ReviewTable.Cols.RATING, rating)
    put(ReviewTable.Cols.TEXT, text)
    put(ReviewTable.Cols.DATE, date)
}

fun favoriteContentValues(userId: UUID, placeId: UUID): ContentValues = ContentValues().apply {
    put(FavoriteTable.Cols.USER_ID, userId.toString())
    put(FavoriteTable.Cols.PLACE_ID, placeId.toString())
}
