package com.ege.sehirrehberi.model

/**
 * Uygulamaya giriş yapmış kullanıcı. Hafta 7 - Lesson 3: Data class.
 *
 * id      : Firebase Authentication'ın kullanıcıya verdiği benzersiz kimlik (uid)
 * username: ekranda görünen kullanıcı adı
 *
 * Şifre burada tutulmuyor. Şifreyi Firebase Authentication güvenli şekilde (hash'leyerek) saklıyor,
 * biz şifreyi hiçbir zaman kendi veritabanımıza yazmıyoruz.
 */
data class User(
    val id: String,
    val username: String
)
