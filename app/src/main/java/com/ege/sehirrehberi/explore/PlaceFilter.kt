package com.ege.sehirrehberi.explore

import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.util.LocationHelper

/**
 * Filtre panelinde (FilterSheetFragment) seçilen ayarlar.
 *
 * maxDistanceKm: en fazla kaç km uzaktaki mekanlar gösterilsin (null ise sınır yok)
 * minRating    : ortalama puanı en az kaç olsun (0 ise hepsi)
 * onlyOpen     : sadece şu an açık olan mekanlar gösterilsin mi
 */
data class PlaceFilter(
    val maxDistanceKm: Int? = null,
    val minRating: Float = 0f,
    val onlyOpen: Boolean = false
) {
    /** Herhangi bir filtre seçilmiş mi? Seçildiyse arama çubuğundaki filtre ikonunu renkli gösteriyoruz. */
    val isActive: Boolean
        get() = maxDistanceKm != null || minRating > 0f || onlyOpen

    /** Mekan bu filtrelere uyuyor mu? averageRating'i çağıran yer PlaceLab.getRatingSummary'den alıp veriyor. */
    fun matches(place: Place, averageRating: Float): Boolean {
        if (averageRating < minRating) return false
        // isOpenNow null da dönebiliyor (saat bilinmiyor), onları da açık saymıyoruz
        if (onlyOpen && place.isOpenNow() != true) return false
        if (maxDistanceKm != null) {
            // Kullanıcının konumu bilinmiyorsa mesafeye bakamıyoruz, bu durumda mekanı gizlemiyoruz
            val meters = LocationHelper.distanceTo(place)
            if (meters != null && meters > maxDistanceKm * 1000) return false
        }
        return true
    }
}
