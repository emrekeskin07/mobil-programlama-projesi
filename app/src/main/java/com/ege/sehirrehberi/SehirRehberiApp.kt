package com.ege.sehirrehberi

import android.app.Application
import com.ege.sehirrehberi.util.ThemeSettings

// Uygulama açılırken herhangi bir ekrandan önce çalışan sınıf.
// Temayı burada uyguluyoruz ki hangi ekran açılırsa açılsın kullanıcının seçtiği tema ile gelsin.
class SehirRehberiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeSettings.apply(this)
    }
}
