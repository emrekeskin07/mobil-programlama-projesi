package com.ege.sehirrehberi.model

import java.util.UUID

/**
 * Uygulamaya kayıt olan kullanıcı. Hafta 7 - Lesson 3: Data class.
 *
 * Not: Şifre şimdilik düz metin olarak saklanıyor. Ders projesi için yeterli,
 * gerçek bir uygulamada şifre hash'lenerek saklanır.
 */
data class User(
    val id: UUID = UUID.randomUUID(),
    val username: String,
    val password: String
)
