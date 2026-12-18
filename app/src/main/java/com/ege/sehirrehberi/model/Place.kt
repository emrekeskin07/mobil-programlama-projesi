package com.ege.sehirrehberi.model

import java.util.UUID

/**
 * Haritada gösterilen mekan ya da etkinlik. Hafta 2'deki MVC yapısında "Model" katmanı.
 * CriminalIntent'teki Crime sınıfının bu projedeki karşılığı.
 *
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
    var photoPath: String? = null,  // telefondaki fotoğraf dosyasının yolu, yoksa null
    var eventDate: Long? = null,    // sadece konser/sergi için, milisaniye cinsinden tarih
    var ownerId: UUID? = null       // mekanı ekleyen kullanıcının id'si
)
