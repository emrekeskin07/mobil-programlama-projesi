package com.ege.sehirrehberi.model

import java.util.Calendar
import java.util.UUID

// Bir mekana en fazla kaç fotoğraf eklenebileceği. Fotoğrafları mekan belgesinin içine yazdığımız için
// Firestore'un "bir belge en fazla 1 MB olabilir" sınırını aşmamamız gerekiyor. 4 fotoğraf bu sınırın
// rahatça altında kalıyor. Aynı sınırı firestore.rules dosyasında sunucu tarafında da kontrol ediyoruz.
const val MAX_PLACE_PHOTOS = 4

/**
 * Haritada gösterdiğimiz bir mekan ya da etkinlik.
 *
 * Firestore'da "places" koleksiyonunda duruyor, belgenin adı mekanın id'si.
 * Ortalama puanı burada tutmuyoruz. Puanı her seferinde yorumlardan hesaplıyoruz
 * (PlaceLab.getRatingSummary), böylece yorum eklenince ya da silinince ayrıca güncellemek gerekmiyor.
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
    var photos: List<String> = emptyList(),  // fotoğrafların Base64 metinleri, listedeki ilk fotoğraf kapak fotoğrafı
    var eventDate: Long? = null,    // sadece konser ve sergide var, milisaniye cinsinden tarih
    var ownerId: String? = null     // mekanı ekleyen kullanıcının Firebase uid'si
) {

    /** Kapak fotoğrafı. Listelerde, haritadaki kartta ve küçük resimlerde sadece bunu gösteriyoruz. */
    val photo: String?
        get() = photos.firstOrNull()

    /**
     * Mekan şu an açık mı diye bakıyor. Çalışma saatlerinin "09:00 - 22:00" gibi yazılmış olması lazım.
     * Etkinliklerde tek bir saat yazıyor ("20:00"), saat anlaşılmıyorsa da null döndürüyoruz,
     * yani "bilmiyoruz" demek. Ekranda null gelince açık/kapalı yazısını hiç göstermiyoruz.
     */
    fun isOpenNow(now: Calendar = Calendar.getInstance()): Boolean? {
        val parts = openingHours.split("-").map { it.trim() }
        if (parts.size != 2) return null
        val open = toMinutes(parts[0]) ?: return null
        val close = toMinutes(parts[1]) ?: return null
        // Şu anki saati de dakikaya çeviriyoruz ki üç sayıyı kolayca karşılaştırabilelim
        val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        return if (close > open) {
            // Normal durum, aynı gün içinde açılıp kapanıyor (09:00 - 22:00)
            current in open until close
        } else {
            // Kapanış saati açılıştan küçükse gece yarısını geçiyor demektir (18:00 - 02:00).
            // O zaman açılıştan sonra ya da kapanıştan önceyse açık sayıyoruz.
            current >= open || current < close
        }
    }

    /** "09:30" gibi bir saati gece yarısından itibaren geçen dakikaya çeviriyor (570). Yanlış yazılmışsa null. */
    private fun toMinutes(time: String): Int? {
        val pieces = time.split(":")
        if (pieces.size != 2) return null
        val hour = pieces[0].toIntOrNull() ?: return null
        val minute = pieces[1].toIntOrNull() ?: return null
        if (hour !in 0..24 || minute !in 0..59) return null
        return hour * 60 + minute
    }
}
