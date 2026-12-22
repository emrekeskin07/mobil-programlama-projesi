package com.ege.sehirrehberi.model

import java.util.UUID

/**
 * Bir mekana yazılan yorum ve 1 ile 5 arası yıldız puanı. Firestore'da "reviews" koleksiyonunda duruyor.
 *
 * Kullanıcı adını (username) da yorumun içine yazdık. Böylece yorum listesini gösterirken
 * her yorum için kullanıcıyı ayrıca aramamıza gerek kalmıyor.
 * date: yorumun yazıldığı an, milisaniye cinsinden.
 */
data class Review(
    val id: UUID = UUID.randomUUID(),
    val placeId: UUID,
    val userId: String,
    val username: String,
    val rating: Float,
    val text: String,
    val date: Long = System.currentTimeMillis()
)
