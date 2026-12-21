package com.ege.sehirrehberi.data

import android.content.Context
import com.ege.sehirrehberi.model.User

/**
 * Giriş yapmış kullanıcıyı bellekte tutar. Hafta 7 - Lesson 3: Object/singleton.
 *
 * Firebase Authentication oturumu telefonda hatırlar. Uygulama kapanıp açılsa bile
 * restore() ile kullanıcı tekrar şifre girmeden içeri alınır.
 */
object Session {

    var currentUser: User? = null
        private set

    /** Giriş/kayıt başarılı olunca çağrılır: kullanıcıyı kaydeder ve verileri dinlemeye başlar. */
    fun start(context: Context, user: User) {
        currentUser = user
        PlaceLab.get(context).start(user.id)
    }

    /**
     * Bellekte kullanıcı yoksa Firebase'in hatırladığı oturuma bakar.
     * Giriş yapılmış durumdaysa true, değilse false döner.
     */
    fun restore(context: Context): Boolean {
        if (currentUser != null) return true
        val user = PlaceLab.get(context).getSignedInUser() ?: return false
        start(context, user)
        return true
    }

    /** Çıkış: Firebase oturumunu kapatır, dinlemeyi durdurur. */
    fun end(context: Context) {
        PlaceLab.get(context).logout()
        currentUser = null
    }
}
