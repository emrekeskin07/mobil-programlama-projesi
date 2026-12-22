package com.ege.sehirrehberi.model

import androidx.annotation.DrawableRes
import com.ege.sehirrehberi.R

/**
 * Uygulamadaki mekan kategorileri. Sabit dört seçenek olduğu için enum class kullandık,
 * böylece kategoriyi yanlış yazma ihtimali kalmıyor (ör. "kafe" ile "Kafe" karışmıyor).
 *
 * Her kategorinin yanında ihtiyaç duyduğumuz bilgileri de tuttuk:
 * label     : ekranda görünen Türkçe isim
 * markerHue : haritadaki pinin renk tonu (0-360 arası bir değer)
 * isEvent   : konser ve sergi birer etkinlik, onların bir tarihi oluyor, kafe ve çalışma alanının olmuyor
 * iconRes   : kategori çiplerinde, pinlerde ve fotoğrafı olmayan mekanlarda gösterdiğimiz ikon
 */
enum class Category(
    val label: String,
    val markerHue: Float,
    val isEvent: Boolean,
    @DrawableRes val iconRes: Int
) {
    KAFE("Kafe", 30f, false, R.drawable.ic_cafe),                       // turuncu
    CALISMA_ALANI("Çalışma Alanı", 210f, false, R.drawable.ic_work),    // mavi
    KONSER("Konser", 270f, true, R.drawable.ic_music),                  // mor
    SERGI("Sergi", 120f, true, R.drawable.ic_palette)                   // yeşil
}
