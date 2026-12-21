package com.ege.sehirrehberi.model

import java.util.UUID

/**
 * Bir mekana yazılan yorum ve 1-5 arası yıldız puanı. Firestore'da "reviews" koleksiyonunda saklanır.
 * username burada da tutuluyor ki yorum listesini gösterirken kullanıcıyı tekrar aramayalım.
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
