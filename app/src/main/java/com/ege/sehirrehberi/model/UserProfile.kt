package com.ege.sehirrehberi.model

/**
 * Kullanıcının Profil ekranından düzenleyebildiği bilgiler.
 *
 * Firestore'da "users/{uid}" belgesinde, kullanıcı adıyla aynı belgede duruyor.
 * Alanların hepsi isteğe bağlı. Kullanıcı hiçbirini doldurmasa da uygulama kullanıcı adıyla çalışıyor.
 *
 * photo: profil fotoğrafı. Mekan fotoğrafları gibi küçültüp Base64 metni olarak saklıyoruz (bkz. PhotoUtils).
 */
data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val age: Int? = null,
    val bio: String = "",
    val photo: String? = null
) {
    /** Ad ve soyadı birleştiriyor ("Ali Emre Bulut"). İkisi de boşsa boş metin dönüyor. */
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")

    /** Kullanıcı profiline hiçbir şey girmemişse true. Profil ekranında "profilini tamamla" yazısını buna göre gösteriyoruz. */
    val isEmpty: Boolean
        get() = fullName.isEmpty() && age == null && bio.isBlank() && photo == null
}
