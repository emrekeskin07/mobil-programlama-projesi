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
 * Fotoğrafla ilgili yardımcı fonksiyonlar.
 *
 * Fotoğrafları nerede saklıyoruz?
 * Firebase Storage ücretli plana geçmeyi gerektirdiği için fotoğrafı küçültüp JPEG olarak sıkıştırıyor,
 * sonra Base64 ile metne çevirip mekan belgesinin içine ("photo" alanı) yazıyoruz.
 * Firestore'da bir belge en fazla 1 MB olabilir; 800 piksele küçültülmüş bir fotoğraf ~100 KB tutar
 * (Base64 metni ~130 KB). Bu yüzden bir mekana en fazla 4 fotoğraf eklenebiliyor (MAX_PLACE_PHOTOS).
 */
object PhotoUtils {

    private const val MAX_PHOTO_SIZE = 800   // piksel, uzun kenar
    private const val JPEG_QUALITY = 70      // 0-100, düştükçe dosya küçülür

    /**
     * Galeriden seçilen fotoğrafı (content:// adresi) geçici bir dosyaya kopyalar.
     * Kopyalamamızın sebebi: galeri adresine verilen okuma izni geçicidir, ekran döndürülünce
     * ya da uygulama arka plana gidince fotoğraf açılmayabilir. Kendi klasörümüzdeki dosya ise hep bizimdir.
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
     * Dosyadaki fotoğrafı küçültür, JPEG olarak sıkıştırır ve Base64 metnine çevirir.
     * Fotoğraf zaten yeterince küçük bir JPEG ise (ör. düzenlenen mekanın daha önce kaydedilmiş fotoğrafı)
     * tekrar sıkıştırmadan olduğu gibi çeviriyoruz. Yoksa her düzenlemede kalite biraz daha düşerdi.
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
     * Kayıtlı (Base64) fotoğrafı dosyaya yazar. Mekan düzenlenirken eski fotoğraflar da yeni seçilenler gibi
     * dosya olarak tutuluyor; böylece ekran dönünce sadece dosya yollarını saklamak yetiyor.
     */
    fun writeBase64ToFile(photo: String, destination: File): Boolean = try {
        destination.writeBytes(Base64.decode(photo, Base64.NO_WRAP))
        true
    } catch (e: Exception) {   // metin bozuksa ya da dosya yazılamazsa
        false
    }

    /** Uygulamanın içindeki bir resmi (res/drawable-nodpi) Base64'e çevirir. Hazır veriler için. */
    fun encodeResourceToBase64(context: Context, @DrawableRes resId: Int): String? {
        val bitmap = BitmapFactory.decodeResource(context.resources, resId) ?: return null
        return encodeBitmap(bitmap)
    }

    private fun encodeBitmap(bitmap: Bitmap): String {
        val bytes = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, bytes)
        return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    }

    /** Base64 metnini tekrar resme çevirir. Metin bozuksa null döner. */
    fun decodeBase64(photo: String): Bitmap? = try {
        val bytes = Base64.decode(photo, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: IllegalArgumentException) {
        null
    }

    /**
     * Mekanın fotoğrafını (Base64) gösterir.
     * Fotoğraf yoksa açık renkli zemin üstünde kategorinin ikonunu (kahve fincanı, nota...) gösterir.
     */
    fun showPhoto(imageView: ImageView, photo: String?, category: Category) {
        showBitmap(imageView, photo?.let { decodeBase64(it) }, category.iconRes)
    }

    /** Henüz kaydedilmemiş, telefondaki dosyada duran fotoğrafı gösterir (mekan ekleme ekranı). */
    fun showPhotoFile(imageView: ImageView, path: String?) {
        val bitmap = path?.let { if (File(it).exists()) getScaledBitmap(it, MAX_PHOTO_SIZE) else null }
        showBitmap(imageView, bitmap, null)
    }

    /** Önceden çözülmüş resmi gösterir, resim yoksa kategorinin ikonunu (detaydaki galeri için). */
    fun showBitmap(imageView: ImageView, bitmap: Bitmap?, category: Category) {
        showBitmap(imageView, bitmap, category.iconRes)
    }

    private fun showBitmap(imageView: ImageView, bitmap: Bitmap?, @DrawableRes placeholderRes: Int?) {
        val context = imageView.context
        if (bitmap != null) {
            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
            imageView.setImageBitmap(bitmap)
            imageView.imageTintList = null
            imageView.background = null
        } else if (placeholderRes != null) {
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
