package com.ege.sehirrehberi.data

import android.database.Cursor
import android.database.CursorWrapper
import com.ege.sehirrehberi.data.DbSchema.PlaceTable
import com.ege.sehirrehberi.data.DbSchema.ReviewTable
import com.ege.sehirrehberi.data.DbSchema.UserTable
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.model.User
import java.util.UUID

/*
 * Hafta 9: Using a CursorWrapper.
 * Veritabanı sorgusu bize satır satır ham veri veren bir Cursor döndürür.
 * CursorWrapper sınıfları o satırı okuyup tekrar bir Kotlin nesnesine (User, Place, Review) çevirir.
 * CriminalIntent'teki CrimeCursorWrapper.getCrime() ile aynı mantık.
 */

class UserCursorWrapper(cursor: Cursor) : CursorWrapper(cursor) {
    fun getUser(): User = User(
        id = UUID.fromString(getString(getColumnIndexOrThrow(UserTable.Cols.ID))),
        username = getString(getColumnIndexOrThrow(UserTable.Cols.USERNAME)),
        password = getString(getColumnIndexOrThrow(UserTable.Cols.PASSWORD))
    )
}

class PlaceCursorWrapper(cursor: Cursor) : CursorWrapper(cursor) {
    fun getPlace(): Place {
        // Boş (null) olabilen sütunlar için önce isNull ile kontrol ediyoruz
        val photoIndex = getColumnIndexOrThrow(PlaceTable.Cols.PHOTO_PATH)
        val eventIndex = getColumnIndexOrThrow(PlaceTable.Cols.EVENT_DATE)
        val ownerIndex = getColumnIndexOrThrow(PlaceTable.Cols.OWNER_ID)

        return Place(
            id = UUID.fromString(getString(getColumnIndexOrThrow(PlaceTable.Cols.ID))),
            name = getString(getColumnIndexOrThrow(PlaceTable.Cols.PLACE_NAME)),
            category = Category.valueOf(getString(getColumnIndexOrThrow(PlaceTable.Cols.CATEGORY))),
            description = getString(getColumnIndexOrThrow(PlaceTable.Cols.DESCRIPTION)) ?: "",
            address = getString(getColumnIndexOrThrow(PlaceTable.Cols.ADDRESS)) ?: "",
            openingHours = getString(getColumnIndexOrThrow(PlaceTable.Cols.OPENING_HOURS)) ?: "",
            latitude = getDouble(getColumnIndexOrThrow(PlaceTable.Cols.LATITUDE)),
            longitude = getDouble(getColumnIndexOrThrow(PlaceTable.Cols.LONGITUDE)),
            photoPath = if (isNull(photoIndex)) null else getString(photoIndex),
            eventDate = if (isNull(eventIndex)) null else getLong(eventIndex),
            ownerId = if (isNull(ownerIndex)) null else UUID.fromString(getString(ownerIndex))
        )
    }
}

class ReviewCursorWrapper(cursor: Cursor) : CursorWrapper(cursor) {
    fun getReview(): Review = Review(
        id = UUID.fromString(getString(getColumnIndexOrThrow(ReviewTable.Cols.ID))),
        placeId = UUID.fromString(getString(getColumnIndexOrThrow(ReviewTable.Cols.PLACE_ID))),
        userId = UUID.fromString(getString(getColumnIndexOrThrow(ReviewTable.Cols.USER_ID))),
        username = getString(getColumnIndexOrThrow(ReviewTable.Cols.USERNAME)),
        rating = getFloat(getColumnIndexOrThrow(ReviewTable.Cols.RATING)),
        text = getString(getColumnIndexOrThrow(ReviewTable.Cols.TEXT)) ?: "",
        date = getLong(getColumnIndexOrThrow(ReviewTable.Cols.DATE))
    )
}
