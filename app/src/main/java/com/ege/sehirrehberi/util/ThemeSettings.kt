package com.ege.sehirrehberi.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

// Kullanıcının seçtiği temayı (sistem / açık / koyu) telefonda saklayıp uygulayan yardımcı nesne.
// Seçim SharedPreferences'ta duruyor, uygulama her açıldığında SehirRehberiApp içinden apply() çağrılıyor.
object ThemeSettings {

    private const val PREFS = "theme_settings"
    private const val KEY_MODE = "night_mode"

    // Diyalogdaki sırayla aynı: 0 sistem, 1 açık, 2 koyu
    val modes = intArrayOf(
        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        AppCompatDelegate.MODE_NIGHT_NO,
        AppCompatDelegate.MODE_NIGHT_YES
    )

    fun getMode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    // Seçimi kaydedip hemen uyguluyoruz, açık olan ekranlar kendiliğinden yeniden çiziliyor
    fun setMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_MODE, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun apply(context: Context) {
        AppCompatDelegate.setDefaultNightMode(getMode(context))
    }
}
