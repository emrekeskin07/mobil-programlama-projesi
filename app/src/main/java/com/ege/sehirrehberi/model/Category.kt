package com.ege.sehirrehberi.model

/**
 * Mekan kategorileri. Hafta 7 - Lesson 3: Enum class.
 *
 * label      : ekranda görünen isim
 * markerHue  : haritadaki pinin rengi (0-360 arası renk tonu). Her kategorinin pini farklı renkte olur.
 *              Özel ikon kullanmak isterseniz ExploreMapFragment.refreshMarkers() içinde değiştirin.
 * isEvent    : konser ve sergi birer etkinlik, bu yüzden tarihleri var
 */
enum class Category(val label: String, val markerHue: Float, val isEvent: Boolean) {
    KAFE("Kafe", 30f, false),                    // turuncu pin
    CALISMA_ALANI("Çalışma Alanı", 210f, false), // mavi pin
    KONSER("Konser", 270f, true),                // mor pin
    SERGI("Sergi", 120f, true)                   // yeşil pin
}
