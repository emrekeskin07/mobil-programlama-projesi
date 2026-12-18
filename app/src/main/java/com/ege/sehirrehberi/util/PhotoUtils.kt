package com.ege.sehirrehberi.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import java.io.File

/**
 * Fotoğrafla ilgili yardımcı fonksiyonlar.
 */
object PhotoUtils {

    /**
     * Galeriden seçilen fotoğrafı (content:// adresi) uygulamanın kendi klasörüne kopyalar.
     * Kopyalamamızın sebebi: galeri adresine verilen okuma izni geçicidir, uygulama kapanınca
     * fotoğraf açılmayabilir. Kendi klasörümüzdeki dosya ise hep bizimdir.
     */
    fun copyToFile(context: Context, source: Uri, destination: File): Boolean = try {
        val input = context.contentResolver.openInputStream(source)
        if (input == null) {
            false
        } else {
            input.use { inStream -> destination.outputStream().use { outStream -> inStream.copyTo(outStream) } }
            true
        }
    } catch (e: Exception) {   // dosya okunamazsa ya da izin yoksa
        false
    }

    /**
     * Büyük fotoğrafı küçülterek açar. Telefon kamerasının fotoğrafları çok büyük olabilir,
     * olduğu gibi açarsak bellek yetmez ve uygulama çöker.
     */
    fun getScaledBitmap(path: String, maxSize: Int): Bitmap? {
        // 1. Önce sadece fotoğrafın boyutunu oku, kendisini belleğe alma
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        // 2. Kaç kat küçültmemiz gerektiğini hesapla (inSampleSize = 2 ise boyut yarıya iner)
        var sampleSize = 1
        while (options.outWidth / sampleSize > maxSize || options.outHeight / sampleSize > maxSize) {
            sampleSize *= 2
        }

        // 3. Küçültülmüş haliyle aç
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    }

    /**
     * Fotoğraf varsa ImageView'da gösterir, yoksa yer tutucu (placeholder) resmi koyar.
     */
    fun showPhoto(imageView: ImageView, path: String?) {
        val bitmap = path?.let { if (File(it).exists()) getScaledBitmap(it, 1000) else null }
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap)
        } else {
            // Hafta 6: System icons. Kendi görselinizi res/drawable'a koyup burayı değiştirebilirsiniz.
            imageView.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }
}
