package com.ege.sehirrehberi.model

/**
 * Kullanıcının Profil ekranında düzenleyebildiği bilgileri. Hafta 7 - Lesson 3: Data class.
 *
 * Firestore'da "users/{uid}" belgesinde, kullanıcı adının yanında saklanıyor.
 * Hepsi isteğe bağlı: kullanıcı hiçbirini doldurmasa da uygulama kullanıcı adıyla çalışır.
 *
 * photo: profil fotoğrafı, mekan fotoğrafları gibi küçültülüp Base64 metni olarak saklanıyor (bkz. PhotoUtils)
 */
data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val age: Int? = null,
    val bio: String = "",
    val photo: String? = null
) {
    /** "Ali Emre Bulut" gibi. Ad ve soyad boşsa boş metin döner. */
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")

    /** Kullanıcı profiline hiçbir şey girmediyse true (Profil'de "profilini tamamla" yazısı için). */
    val isEmpty: Boolean
        get() = fullName.isEmpty() && age == null && bio.isBlank() && photo == null
}
