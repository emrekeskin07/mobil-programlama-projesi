package com.ege.sehirrehberi.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng

/**
 * GPS ile konum bulma. Proje şartı, slaytlarda yok.
 * Harita ekranı ve mekan ekleme ekranı aynı kodu kullansın diye tek bir yerde topladık.
 */
object LocationHelper {

    /** Kullanıcıdan istenen konum izinleri (AndroidManifest.xml'de de yazılı olmalı). */
    val PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    /** Konum alınamazsa haritanın açılacağı yer: İzmir merkez. */
    val DEFAULT_LOCATION = LatLng(38.4237, 27.1428)
    const val DEFAULT_ZOOM = 13f

    /** Kullanıcı konum iznini vermiş mi? (Tam ya da yaklaşık konumdan biri yeterli.) */
    fun hasPermission(context: Context): Boolean = PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Telefonun şu anki konumunu bulur. Konum bulmak birkaç saniye sürebilir, bu yüzden
     * sonucu hemen döndürmek yerine işi bitince onResult fonksiyonunu çağırır.
     * Hafta 7 - Lesson 2: Higher-order function (parametre olarak fonksiyon alan fonksiyon).
     *
     * Konum bulunamazsa ya da izin yoksa onResult(null) çağrılır.
     */
    @SuppressLint("MissingPermission") // izni hasPermission ile kendimiz kontrol ediyoruz
    fun getCurrentLocation(context: Context, onResult: (LatLng?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                onResult(location?.let { LatLng(it.latitude, it.longitude) })
            }
            .addOnFailureListener { onResult(null) }
    }
}
