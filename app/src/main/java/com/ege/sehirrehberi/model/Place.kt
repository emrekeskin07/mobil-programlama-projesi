package com.ege.sehirrehberi.model

import java.util.Calendar
import java.util.UUID

// Bir mekana eklenebilecek en fazla fotoğraf. Fotoğraflar belgenin içinde durduğu için
// Firestore'un 1 MB belge sınırını aşmamak gerekiyor (bkz. PhotoUtils). firestore.rules'ta da aynı sınır var.
const val MAX_PLACE_PHOTOS = 4

/**
 * Haritada gösterilen mekan ya da etkinlik. Hafta 2'deki MVC yapısında "Model" katmanı.
 * CriminalIntent'teki Crime sınıfının bu projedeki karşılığı.
 *
 * Firestore'da "places" koleksiyonunda, belge adı id olacak şekilde saklanır.
 * Ortalama puan burada tutulmuyor, yorumlardan hesaplanıyor (PlaceLab.getRatingSummary).
 */
data class Place(
    val id: UUID = UUID.randomUUID(),
    var name: String = "",
    var category: Category = Category.KAFE,
    var description: String = "",
    var address: String = "",
    var openingHours: String = "",
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var photos: List<String> = emptyList(),  // küçültülmüş fotoğrafların Base64 metinleri, ilki kapak (bkz. PhotoUtils)
    var eventDate: Long? = null,    // sadece konser/sergi için, milisaniye cinsinden tarih
    var ownerId: String? = null     // mekanı ekleyen kullanıcının id'si (Firebase uid)
) {

    /** Kapak fotoğrafı: listelerde, haritadaki kartta ve küçük resimlerde gösterilen ilk fotoğraf. */
    val photo: String?
        get() = photos.firstOrNull()

    /**
     * Mekan şu an açık mı? Çalışma saatleri "09:00 - 22:00" biçiminde olmalı.
     * Etkinliklerin saati tek olduğu için ("20:00") ya da biçim tanınmazsa null döner (bilinmiyor).
     * Gece yarısını geçen saatler de doğru hesaplanır: "18:00 - 02:00" gibi.
     */
    fun isOpenNow(now: Calendar = Calendar.getInstance()): Boolean? {
        val parts = openingHours.split("-").map { it.trim() }
        if (parts.size != 2) return null
        val open = toMinutes(parts[0]) ?: return null
        val close = toMinutes(parts[1]) ?: return null
        val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        return if (close > open) {
            current in open until close                 // örn. 09:00 - 22:00
        } else {
            current >= open || current < close          // örn. 18:00 - 02:00 ya da 09:00 - 00:00
        }
    }

    /** "09:30" -> 570 (gece yarısından beri geçen dakika). Biçim yanlışsa null. */
    private fun toMinutes(time: String): Int? {
        val pieces = time.split(":")
        if (pieces.size != 2) return null
        val hour = pieces[0].toIntOrNull() ?: return null
        val minute = pieces[1].toIntOrNull() ?: return null
        if (hour !in 0..24 || minute !in 0..59) return null
        return hour * 60 + minute
    }
}
