package com.ege.sehirrehberi.data

/**
 * Veritabanı şeması. Hafta 9: Defining a Schema.
 * CriminalIntent'teki CrimeDbSchema ile aynı mantık: tablo ve sütun isimleri tek bir yerde
 * tanımlanıyor, kodun geri kalanı bu sabitleri kullanıyor. Böylece bir sütun adını yanlış
 * yazma ihtimali ortadan kalkıyor.
 *
 * 4 tablo var:
 *   users     : kullanıcılar
 *   places    : mekanlar ve etkinlikler
 *   reviews   : yorumlar ve puanlar
 *   favorites : hangi kullanıcı hangi mekanı favoriye aldı
 */
object DbSchema {

    object UserTable {
        const val NAME = "users"

        object Cols {
            const val ID = "uuid"
            const val USERNAME = "username"
            const val PASSWORD = "password"
        }
    }

    object PlaceTable {
        const val NAME = "places"

        object Cols {
            const val ID = "uuid"
            const val PLACE_NAME = "place_name"
            const val CATEGORY = "category"
            const val DESCRIPTION = "description"
            const val ADDRESS = "address"
            const val OPENING_HOURS = "opening_hours"
            const val LATITUDE = "latitude"
            const val LONGITUDE = "longitude"
            const val PHOTO_PATH = "photo_path"
            const val EVENT_DATE = "event_date"
            const val OWNER_ID = "owner_uuid"
        }
    }

    object ReviewTable {
        const val NAME = "reviews"

        object Cols {
            const val ID = "uuid"
            const val PLACE_ID = "place_uuid"
            const val USER_ID = "user_uuid"
            const val USERNAME = "username"
            const val RATING = "rating"
            const val TEXT = "review_text"
            const val DATE = "review_date"
        }
    }

    object FavoriteTable {
        const val NAME = "favorites"

        object Cols {
            const val USER_ID = "user_uuid"
            const val PLACE_ID = "place_uuid"
        }
    }
}
