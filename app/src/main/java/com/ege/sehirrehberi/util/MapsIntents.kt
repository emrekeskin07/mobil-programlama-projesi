package com.ege.sehirrehberi.util

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Place

/*
 * Başka uygulamaları açan örtülü (implicit) intent'ler: yol tarifi ve paylaşma.
 * Örtülü intent'te hangi uygulamanın açılacağını biz söylemiyoruz, "şunu yapmak istiyorum" diyoruz,
 * Android bu işi yapabilen uygulamayı buluyor.
 * Hem haritadaki kart hem detay ekranı bu fonksiyonları kullandığı için ortak bir dosyaya koyduk.
 */

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

/** Mekana yol tarifinin Google Maps internet linki. Paylaşırken ve telefonda Maps yoksa bunu kullanıyoruz. */
fun mapsWebLink(place: Place): String =
    "https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}"

/**
 * "Yol Tarifi Al" butonu: telefondaki Google Maps uygulamasını mekana navigasyon başlatacak şekilde açıyor.
 * ACTION_VIEW ile "bu adresi göster" diyoruz, setPackage ile de bunu Google Maps'in açmasını istiyoruz.
 */
fun Fragment.openDirections(place: Place) {
    val navigationUri = Uri.parse("google.navigation:q=${place.latitude},${place.longitude}")
    val mapsIntent = Intent(Intent.ACTION_VIEW, navigationUri).setPackage(GOOGLE_MAPS_PACKAGE)
    try {
        startActivity(mapsIntent)
    } catch (e: ActivityNotFoundException) {
        // Telefonda Google Maps yüklü değilse aynı yol tarifini tarayıcıda açıyoruz
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsWebLink(place))))
        } catch (e2: ActivityNotFoundException) {
            // Tarayıcı da yoksa yapacak bir şey kalmıyor, kullanıcıya haber veriyoruz
            toast(R.string.no_app_found)
        }
    }
}

/**
 * "Paylaş" butonu: mekanın adını, kategorisini, adresini ve harita linkini metin olarak
 * WhatsApp, e-posta gibi başka bir uygulamayla göndermeyi sağlıyor.
 * ACTION_SEND ile "bu metni gönder" diyoruz.
 */
fun Fragment.sharePlace(place: Place) {
    val text = getString(R.string.share_text_format, place.name, place.category.label, place.address, mapsWebLink(place))
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, place.name)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    // createChooser ile her seferinde uygulama seçme listesi çıkıyor,
    // kullanıcı bir kere seçince hep o uygulama açılmıyor
    startActivity(Intent.createChooser(sendIntent, getString(R.string.share_chooser_title)))
}
