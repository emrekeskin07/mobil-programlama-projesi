package com.ege.sehirrehberi.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.content.ContextCompat
import com.ege.sehirrehberi.model.Category
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory

/**
 * Haritadaki kategori pinlerini çizen sınıf.
 *
 * Google Maps'in hazır pininde sadece rengi değiştirebiliyoruz. Biz kategoriyi ikonla da göstermek
 * istedik, o yüzden pini Canvas üzerine kendimiz çiziyoruz:
 *  1. Kategori renginde bir daire ve altında sivri bir uç (damla şekli)
 *  2. Dairenin etrafında beyaz bir kenarlık
 *  3. Ortada kategorinin ikonu (çiplerde kullandığımız ikonların aynısı), beyaz renkte
 * Çizdiğimiz resmi Bitmap olarak Google Maps'e veriyoruz.
 */
class MarkerIcons(private val context: Context) {

    // Her kategorinin pinini bir kere çizip burada saklıyoruz.
    // Harita her yenilendiğinde aynı pini tekrar tekrar çizmeye gerek kalmıyor.
    private val cache = mutableMapOf<Category, BitmapDescriptor>()

    /** Kategorinin pinini döndürüyor. Daha önce çizilmediyse çizip cache'e koyuyor. */
    fun forCategory(category: Category): BitmapDescriptor =
        cache.getOrPut(category) { BitmapDescriptorFactory.fromBitmap(drawPin(category)) }

    private fun drawPin(category: Category): Bitmap {
        // dp değerlerini piksele çeviriyoruz ki pin her ekranda aynı büyüklükte görünsün
        val density = context.resources.displayMetrics.density
        val width = (PIN_WIDTH_DP * density).toInt()
        val height = (PIN_HEIGHT_DP * density).toInt()
        val radius = width / 2f
        val border = 2.5f * density

        // Boş, saydam bir resim oluşturup üzerine Canvas ile çiziyoruz
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)   // kenarlar tırtıklı görünmesin diye

        // Pinin alttaki sivri ucu: üçgen. En alttaki nokta haritada mekanın tam yerini gösteriyor.
        val tip = Path().apply {
            moveTo(radius * 0.35f, radius * 1.6f)
            lineTo(radius, height.toFloat())
            lineTo(radius * 1.65f, radius * 1.6f)
            close()
        }
        val pinShape = Path().apply {
            addCircle(radius, radius, radius, Path.Direction.CW)
            // Daireyle üçgeni tek bir şekil olarak birleştiriyoruz, birleştikleri yerde çizgi kalmasın
            op(tip, Path.Op.UNION)
        }

        // Önce şeklin tamamını beyaz çiziyoruz
        paint.color = Color.WHITE
        canvas.drawPath(pinShape, paint)

        // Sonra aynı şekli biraz küçültüp kategori renginde üstüne çiziyoruz.
        // Böylece kenarda ince bir beyaz çizgi kalıyor, kenarlık gibi görünüyor.
        paint.color = categoryColor(category)
        canvas.save()
        val scale = (radius - border) / radius
        canvas.scale(scale, scale, radius, radius)
        canvas.drawPath(pinShape, paint)
        canvas.restore()

        // Kategori ikonunu beyaza boyayıp dairenin tam ortasına koyuyoruz
        val iconSize = (ICON_SIZE_DP * density).toInt()
        val left = (radius - iconSize / 2f).toInt()
        val top = (radius - iconSize / 2f).toInt()
        // mutate(): ikonun rengini değiştirince uygulamanın başka yerlerindeki aynı ikon da beyaz olmasın diye
        ContextCompat.getDrawable(context, category.iconRes)?.mutate()?.apply {
            setTint(Color.WHITE)
            setBounds(left, top, left + iconSize, top + iconSize)
            draw(canvas)
        }
        return bitmap
    }

    companion object {
        private const val PIN_WIDTH_DP = 36f
        private const val PIN_HEIGHT_DP = 48f
        private const val ICON_SIZE_DP = 20f

        /**
         * Kategorinin rengi. Category'deki markerHue (renk tonu) değerini HSV renk sistemiyle
         * gerçek bir renge çeviriyoruz. Doygunluk ve parlaklığı sabit tuttuk ki bütün pinler uyumlu görünsün.
         */
        fun categoryColor(category: Category): Int =
            Color.HSVToColor(floatArrayOf(category.markerHue, 0.75f, 0.85f))
    }
}
