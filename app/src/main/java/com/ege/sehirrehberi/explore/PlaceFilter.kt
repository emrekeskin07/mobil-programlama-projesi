package com.ege.sehirrehberi.explore

import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.util.LocationHelper

/**
 * Filtre panelinde (FilterSheetFragment) seçilen ayarlar. Hafta 7 - Lesson 3: Data class.
 *
 * maxDistanceKm: en fazla kaç km uzaktaki mekanlar gösterilsin (null = sınırsız)
 * minRating    : en az kaç ortalama puan (0 = hepsi)
 * onlyOpen     : sadece şu an açık olanlar
 */
data class PlaceFilter(
    val maxDistanceKm: Int? = null,
    val minRating: Float = 0f,
    val onlyOpen: Boolean = false
) {
    /** Herhangi bir filtre seçili mi? (Filtre ikonunu renklendirmek için) */
    val isActive: Boolean
        get() = maxDistanceKm != null || minRating > 0f || onlyOpen

    /** Mekan bu filtrelere uyuyor mu? averageRating PlaceLab.getRatingSummary'den gelir. */
    fun matches(place: Place, averageRating: Float): Boolean {
        if (averageRating < minRating) return false
        if (onlyOpen && place.isOpenNow() != true) return false
        if (maxDistanceKm != null) {
            // Kullanıcının konumu bilinmiyorsa mesafe filtresini uygulayamayız, mekanı gösteriyoruz
            val meters = LocationHelper.distanceTo(place)
            if (meters != null && meters > maxDistanceKm * 1000) return false
        }
        return true
    }
}
