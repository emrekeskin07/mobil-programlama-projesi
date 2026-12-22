package com.ege.sehirrehberi.util

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.model.Category
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Fotoğraflarla ilgili bütün yardımcı fonksiyonlar.
 *
 * Fotoğrafları nerede saklıyoruz?
 * Firebase Storage kullanmak için ücretli plana geçmek gerekiyordu. Biz de fotoğrafı küçültüp JPEG olarak
 * sıkıştırıyoruz, sonra Base64 ile metne çevirip doğrudan mekan belgesinin içine yazıyoruz.
 * Firestore'da bir belge en fazla 1 MB olabiliyor. 800 piksele küçültülmüş bir fotoğraf yaklaşık 100 KB,
 * Base64 metni de yaklaşık 130 KB tutuyor. Bu yüzden bir mekana en fazla 4 fotoğraf eklenebiliyor (MAX_PLACE_PHOTOS).
 */
object PhotoUtils {

    private const val MAX_PHOTO_SIZE = 800   // fotoğrafın uzun kenarı en fazla kaç piksel olsun
    private const val JPEG_QUALITY = 70      // 0-100 arası, düştükçe dosya küçülüyor ama kalite de düşüyor

    /**
     * Galeriden seçilen fotoğrafı (content:// adresi) uygulamanın kendi klasöründeki bir dosyaya kopyalıyor.
     * Neden kopyalıyoruz? Galerinin bize verdiği okuma izni geçici. Ekran döndürülünce ya da uygulama
     * arka plana gidince o adresi tekrar açamayabiliyoruz. Kendi klasörümüzdeki dosyayı ise istediğimiz zaman açabiliyoruz.
     */
    fun copyToFile(context: Context, source: Uri, destination: File): Boolean = try {
        val input = context.contentResolver.openInputStream(source)
        if (input == null) {
            false
        } else {
            // use{} işi bitince dosyaları kendisi kapatıyor
            input.use { inStream -> destination.outputStream().use { outStream -> inStream.copyTo(outStream) } }
            true
        }
    } catch (e: Exception) {   // dosya okunamazsa ya da izin yoksa
        false
    }

    /**
     * Büyük bir fotoğrafı küçülterek açıyor. Telefon kamerasının fotoğrafları çok büyük olabiliyor,
     * olduğu gibi belleğe alırsak bellek yetmeyip uygulama çökebiliyor.
     */
    fun getScaledBitmap(path: String, maxSize: Int): Bitmap? {
        // 1. Önce fotoğrafın kendisini değil sadece boyutunu okuyoruz (inJustDecodeBounds)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        // 2. Kaç kat küçültmemiz gerektiğini buluyoruz. inSampleSize 2 olursa en ve boy yarıya iniyor.
        var sampleSize = 1
        while (options.outWidth / sampleSize > maxSize || options.outHeight / sampleSize > maxSize) {
            sampleSize *= 2
        }

        // 3. Şimdi fotoğrafı küçültülmüş haliyle açıyoruz
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    }

    /**
     * Dosyadaki fotoğrafı küçültüp JPEG olarak sıkıştırıyor ve Base64 metnine çeviriyor.
     * Fotoğraf zaten yeterince küçük bir JPEG ise (mesela düzenlenen mekanın daha önce kaydedilmiş fotoğrafı)
     * tekrar sıkıştırmadan olduğu gibi çeviriyoruz. Yoksa mekan her düzenlendiğinde fotoğrafın kalitesi biraz daha düşerdi.
     */
    fun encodeToBase64(path: String, maxSize: Int = MAX_PHOTO_SIZE): String? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        val alreadySmall = options.outWidth in 1..maxSize && options.outHeight in 1..maxSize
        if (alreadySmall && options.outMimeType == "image/jpeg") {
            return try {
                Base64.encodeToString(File(path).readBytes(), Base64.NO_WRAP)
            } catch (e: Exception) {
                null
            }
        }
        val bitmap = getScaledBitmap(path, maxSize) ?: return null
        return encodeBitmap(bitmap)
    }

    /**
     * Kayıtlı (Base64) bir fotoğrafı dosyaya yazıyor. Mekan düzenlenirken eski fotoğrafları da yeni seçilenler
     * gibi dosya olarak tutuyoruz. Böylece ekran dönünce sadece dosya yollarını saklamamız yetiyor.
     */
    fun writeBase64ToFile(photo: String, destination: File): Boolean = try {
        destination.writeBytes(Base64.decode(photo, Base64.NO_WRAP))
        true
    } catch (e: Exception) {   // metin bozuksa ya da dosya yazılamazsa
        false
    }

    /** Uygulamanın içindeki bir resmi (res/drawable-nodpi) Base64'e çeviriyor. Hazır mekanların fotoğrafları için. */
    fun encodeResourceToBase64(context: Context, @DrawableRes resId: Int): String? {
        val bitmap = BitmapFactory.decodeResource(context.resources, resId) ?: return null
        return encodeBitmap(bitmap)
    }

    /** Resmi JPEG olarak sıkıştırıp çıkan baytları Base64 metnine çeviriyor. */
    private fun encodeBitmap(bitmap: Bitmap): String {
        val bytes = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, bytes)
        return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    }

    /** Base64 metnini tekrar resme çeviriyor. Metin bozuksa null döndürüyor. */
    fun decodeBase64(photo: String): Bitmap? = try {
        val bytes = Base64.decode(photo, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: IllegalArgumentException) {
        null
    }

    /**
     * Mekanın fotoğrafını ImageView'da gösteriyor.
     * Fotoğraf yoksa boş bırakmak yerine açık renkli bir zemin üstünde kategorinin ikonunu
     * (kahve fincanı, nota gibi) gösteriyoruz.
     */
    fun showPhoto(imageView: ImageView, photo: String?, category: Category) {
        showBitmap(imageView, photo?.let { decodeBase64(it) }, category.iconRes)
    }

    /** Henüz kaydedilmemiş, telefondaki bir dosyada duran fotoğrafı gösteriyor. */
    fun showPhotoFile(imageView: ImageView, path: String?) {
        val bitmap = path?.let { if (File(it).exists()) getScaledBitmap(it, MAX_PHOTO_SIZE) else null }
        showBitmap(imageView, bitmap, null)
    }

    /** Daha önce çözülmüş bir resmi gösteriyor, resim yoksa kategorinin ikonunu. Detaydaki galeri bunu kullanıyor. */
    fun showBitmap(imageView: ImageView, bitmap: Bitmap?, category: Category) {
        showBitmap(imageView, bitmap, category.iconRes)
    }

    /** Yukarıdaki fonksiyonların hepsinin kullandığı asıl gösterme kodu. */
    private fun showBitmap(imageView: ImageView, bitmap: Bitmap?, @DrawableRes placeholderRes: Int?) {
        val context = imageView.context
        if (bitmap != null) {
            // Fotoğraf var: alanı tamamen doldursun, taşan kısımları kırpılsın
            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
            imageView.setImageBitmap(bitmap)
            imageView.imageTintList = null
            imageView.background = null
        } else if (placeholderRes != null) {
            // Fotoğraf yok: kategori ikonunu ortada, temanın renkleriyle gösteriyoruz
            imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
            imageView.setImageResource(placeholderRes)
            imageView.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary))
            imageView.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_container))
        } else {
            imageView.setImageDrawable(null)
            imageView.background = null
        }
    }
}
