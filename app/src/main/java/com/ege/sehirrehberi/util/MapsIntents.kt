package com.ege.sehirrehberi.util

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Place

/*
 * Başka uygulamaları açan örtülü intent'ler (Hafta 9: Implicit intents).
 * Harita ekranındaki kart ve detay ekranı aynı kodu kullandığı için burada.
 */

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

/** Mekanın Google Maps'te yol tarifi linki. Paylaşırken ve Maps yüklü değilse kullanılır. */
fun mapsWebLink(place: Place): String =
    "https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}"

/**
 * "Yol Tarifi Al": telefondaki Google Maps uygulamasını navigasyon modunda açar.
 * ACTION_VIEW ile "şu adresi göster" diyoruz, hangi uygulamanın açılacağına Android karar veriyor.
 */
fun Fragment.openDirections(place: Place) {
    val navigationUri = Uri.parse("google.navigation:q=${place.latitude},${place.longitude}")
    val mapsIntent = Intent(Intent.ACTION_VIEW, navigationUri).setPackage(GOOGLE_MAPS_PACKAGE)
    try {
        startActivity(mapsIntent)
    } catch (e: ActivityNotFoundException) {
        // Google Maps yüklü değilse aynı yol tarifini tarayıcıda aç
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsWebLink(place))))
        } catch (e2: ActivityNotFoundException) {
            toast(R.string.no_app_found)
        }
    }
}

/**
 * "Paylaş": mekanı WhatsApp, e-posta gibi başka bir uygulamaya metin olarak gönderir.
 * Hafta 9: ACTION_SEND ve createChooser. CriminalIntent'teki "suç raporu gönder" ile aynı yapı.
 */
fun Fragment.sharePlace(place: Place) {
    val text = getString(R.string.share_text_format, place.name, place.category.label, place.address, mapsWebLink(place))
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, place.name)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    // Chooser: kullanıcı her seferinde hangi uygulamayla paylaşacağını seçebilsin
    startActivity(Intent.createChooser(sendIntent, getString(R.string.share_chooser_title)))
}
