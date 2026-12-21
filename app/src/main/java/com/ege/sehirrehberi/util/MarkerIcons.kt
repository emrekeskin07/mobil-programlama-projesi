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
 * Haritadaki kategori pinleri.
 *
 * Google Maps'in hazır pini (defaultMarker) sadece rengi değiştirmeye izin veriyor.
 * Kategoriyi ikonla da göstermek için pini kendimiz çiziyoruz:
 *  1. Kategori renginde bir daire ve altında sivri uç (damla şekli)
 *  2. Dairenin etrafında beyaz kenarlık
 *  3. Ortada kategorinin ikonu (çiplerde kullanılan ikonların aynısı), beyaz renkte
 * Çizilen resim Bitmap'e dönüştürülüp BitmapDescriptor olarak pine veriliyor.
 */
class MarkerIcons(private val context: Context) {

    // Her kategorinin pini bir kez çizilip saklanıyor; pinler her yenilendiğinde tekrar çizmeye gerek yok
    private val cache = mutableMapOf<Category, BitmapDescriptor>()

    fun forCategory(category: Category): BitmapDescriptor =
        cache.getOrPut(category) { BitmapDescriptorFactory.fromBitmap(drawPin(category)) }

    private fun drawPin(category: Category): Bitmap {
        val density = context.resources.displayMetrics.density
        val width = (PIN_WIDTH_DP * density).toInt()
        val height = (PIN_HEIGHT_DP * density).toInt()
        val radius = width / 2f
        val border = 2.5f * density

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Damla şekli: üstte daire, altta sivri uç (ucun ucu haritadaki konumu gösteriyor)
        val tip = Path().apply {
            moveTo(radius * 0.35f, radius * 1.6f)
            lineTo(radius, height.toFloat())
            lineTo(radius * 1.65f, radius * 1.6f)
            close()
        }
        val pinShape = Path().apply {
            addCircle(radius, radius, radius, Path.Direction.CW)
            // Daire ile ucu tek şekil olarak birleştir (üst üste binen yerde boşluk kalmasın)
            op(tip, Path.Op.UNION)
        }

        // Önce beyaz kenarlık, üstüne kategori renginde biraz daha küçük şekil
        paint.color = Color.WHITE
        canvas.drawPath(pinShape, paint)

        paint.color = categoryColor(category)
        canvas.save()
        // Şekli ortadan küçültüp tekrar çizince kenarda beyaz bir çizgi kalıyor
        val scale = (radius - border) / radius
        canvas.scale(scale, scale, radius, radius)
        canvas.drawPath(pinShape, paint)
        canvas.restore()

        // Kategori ikonu: beyaza boyanıp dairenin ortasına yerleştiriliyor
        val iconSize = (ICON_SIZE_DP * density).toInt()
        val left = (radius - iconSize / 2f).toInt()
        val top = (radius - iconSize / 2f).toInt()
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
         * Kategorinin rengi. Category'deki markerHue (renk tonu) değerinden üretiliyor,
         * böylece pinler eskisiyle aynı renk ailesinde kalıyor.
         */
        fun categoryColor(category: Category): Int =
            Color.HSVToColor(floatArrayOf(category.markerHue, 0.75f, 0.85f))
    }
}
