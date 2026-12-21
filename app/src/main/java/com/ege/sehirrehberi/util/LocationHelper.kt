package com.ege.sehirrehberi.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Place
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng

/**
 * GPS ile konum bulma ve mesafe hesaplama. Proje şartı, slaytlarda yok.
 * Harita, mekan ekleme ve kaydedilenler ekranları aynı kodu kullansın diye tek bir yerde topladık.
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
    private const val MAX_SHOWN_DISTANCE_M = 100_000f

    /**
     * En son bulunan kullanıcı konumu. Mesafeleri ("1,3 km uzaklıkta") hesaplamak için saklıyoruz.
     * Henüz konum bulunmadıysa null.
     */
    var lastLocation: LatLng? = null
        private set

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
                val latLng = location?.let { LatLng(it.latitude, it.longitude) }
                if (latLng != null) lastLocation = latLng
                onResult(latLng)
            }
            .addOnFailureListener { onResult(null) }
    }

    /** Kullanıcının mekana kuş uçuşu uzaklığı (metre). Konum bilinmiyorsa null. */
    fun distanceTo(place: Place): Float? {
        val from = lastLocation ?: return null
        val result = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, place.latitude, place.longitude, result)
        return result[0]
    }

    /**
     * 350 -> "350 m", 1320 -> "1,3 km".
     * Konum bilinmiyorsa ya da kullanıcı başka bir şehirdeyse (100 km+) null: anlamsız mesafe gösterme.
     */
    fun formatDistance(context: Context, place: Place): String? {
        val meters = distanceTo(place) ?: return null
        if (meters > MAX_SHOWN_DISTANCE_M) return null
        return if (meters < 1000) {
            context.getString(R.string.distance_m_format, meters.toInt())
        } else {
            context.getString(R.string.distance_km_format, meters / 1000)
        }
    }
}
