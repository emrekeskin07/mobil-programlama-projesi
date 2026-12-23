package com.ege.sehirrehberi.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Place
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng

/**
 * GPS ile kullanıcının konumunu bulma ve mekanlara olan mesafeyi hesaplama işleri.
 * Harita, mekan ekleme ve liste ekranları aynı şeyleri yaptığı için hepsini burada topladık.
 */
object LocationHelper {

    /** Kullanıcıdan istediğimiz konum izinleri. AndroidManifest.xml'de de yazılı olmaları gerekiyor. */
    val PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    /** Konum alınamazsa haritayı açtığımız yer: İzmir merkez. */
    val DEFAULT_LOCATION = LatLng(38.4237, 27.1428)
    const val DEFAULT_ZOOM = 13f
    // Bundan uzak mesafeleri göstermiyoruz (kullanıcı başka şehirdeyse "520 km" yazmanın anlamı yok)
    private const val MAX_SHOWN_DISTANCE_M = 100_000f

    /**
     * En son bulduğumuz kullanıcı konumu. Mekanların yanında "1,3 km" gibi mesafeyi göstermek için saklıyoruz.
     * Henüz konum bulunmadıysa null.
     */
    var lastLocation: LatLng? = null
        private set

    /** Kullanıcı konum izni vermiş mi? Tam konum ya da yaklaşık konumdan birine izin vermesi yetiyor. */
    fun hasPermission(context: Context): Boolean = PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Telefonun konum servisi (GPS) açık mı? Konum izni vermek tek başına yetmiyor:
     * kullanıcı telefonun konumunu ayarlardan kapattıysa izin olsa bile konum bulunamıyor.
     */
    fun isLocationOn(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    /**
     * Telefonun şu anki konumunu buluyor. Konum bulmak birkaç saniye sürebildiği için sonucu hemen
     * döndüremiyoruz. Bunun yerine fonksiyona parametre olarak başka bir fonksiyon (onResult) veriyoruz,
     * konum bulununca onu çağırıyoruz.
     *
     * Konum bulunamazsa ya da izin yoksa onResult(null) çağrılıyor.
     */
    @SuppressLint("MissingPermission") // izni hemen aşağıda hasPermission ile kendimiz kontrol ediyoruz
    fun getCurrentLocation(context: Context, onResult: (LatLng?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        // FusedLocationProvider, GPS'i, Wi-Fi'ı ve baz istasyonlarını birlikte kullanıp konumu buluyor
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                val latLng = location?.let { LatLng(it.latitude, it.longitude) }
                if (latLng != null) lastLocation = latLng
                onResult(latLng)
            }
            .addOnFailureListener { onResult(null) }
    }

    /** Kullanıcının mekana kuş uçuşu uzaklığı, metre cinsinden. Kullanıcının konumu bilinmiyorsa null. */
    fun distanceTo(place: Place): Float? {
        val from = lastLocation ?: return null
        val result = FloatArray(1)
        // distanceBetween sonucu döndürmüyor, verdiğimiz diziye yazıyor
        Location.distanceBetween(from.latitude, from.longitude, place.latitude, place.longitude, result)
        return result[0]
    }

    /**
     * Mesafeyi ekranda gösterilecek yazıya çeviriyor: 350 -> "350 m", 1320 -> "1,3 km".
     * Konum bilinmiyorsa ya da mekan 100 km'den uzaksa null döndürüyoruz, o zaman mesafe hiç yazılmıyor.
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
