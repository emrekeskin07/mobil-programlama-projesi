package com.ege.sehirrehberi.model

import androidx.annotation.DrawableRes
import com.ege.sehirrehberi.R

/**
 * Mekan kategorileri. Hafta 7 - Lesson 3: Enum class.
 *
 * label      : ekranda görünen isim
 * markerHue  : haritadaki pinin rengi (0-360 arası renk tonu). Her kategorinin pini farklı renkte olur.
 * isEvent    : konser ve sergi birer etkinlik, bu yüzden tarihleri var
 * iconRes    : çiplerde ve fotoğrafı olmayan mekanlarda gösterilen ikon
 */
enum class Category(
    val label: String,
    val markerHue: Float,
    val isEvent: Boolean,
    @DrawableRes val iconRes: Int
) {
    KAFE("Kafe", 30f, false, R.drawable.ic_cafe),                       // turuncu pin
    CALISMA_ALANI("Çalışma Alanı", 210f, false, R.drawable.ic_work),    // mavi pin
    KONSER("Konser", 270f, true, R.drawable.ic_music),                  // mor pin
    SERGI("Sergi", 120f, true, R.drawable.ic_palette)                   // yeşil pin
}
