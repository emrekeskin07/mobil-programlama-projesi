package com.ege.sehirrehberi.model

/**
 * Uygulamaya giriş yapmış kullanıcı.
 *
 * id      : Firebase Authentication'ın her kullanıcıya verdiği benzersiz kimlik (uid)
 * username: ekranda gösterdiğimiz kullanıcı adı
 *
 * Şifreyi burada tutmuyoruz. Şifreyi Firebase Authentication kendisi güvenli şekilde saklıyor,
 * biz hiçbir yere şifre yazmıyoruz.
 */
data class User(
    val id: String,
    val username: String
)
