package com.ege.sehirrehberi.data

import android.content.Context
import com.ege.sehirrehberi.model.User

/**
 * Giriş yapmış kullanıcıyı bellekte tutan nesne.
 *
 * "object" olarak yazdık, yani uygulamada bundan sadece bir tane var ve her ekran aynı kullanıcıyı görüyor.
 * Firebase Authentication oturumu telefonda hatırladığı için uygulama kapanıp açılsa bile
 * restore() ile kullanıcı tekrar şifre girmeden içeri alınabiliyor.
 */
object Session {

    // Dışarıdan okunabilsin ama sadece bu nesnenin içinden değiştirilebilsin diye set'i private yaptık
    var currentUser: User? = null
        private set

    /** Giriş ya da kayıt başarılı olunca çağrılıyor: kullanıcıyı kaydedip verileri dinlemeye başlıyor. */
    fun start(context: Context, user: User) {
        currentUser = user
        PlaceLab.get(context).start(user.id)
    }

    /**
     * Bellekte kullanıcı yoksa Firebase'in hatırladığı oturuma bakıyor.
     * Kullanıcı giriş yapmış durumdaysa true, yapmamışsa false döndürüyor.
     */
    fun restore(context: Context): Boolean {
        if (currentUser != null) return true
        val user = PlaceLab.get(context).getSignedInUser() ?: return false
        start(context, user)
        return true
    }

    /** Çıkış yaparken çağrılıyor: Firebase oturumunu kapatıp verileri dinlemeyi bırakıyor. */
    fun end(context: Context) {
        PlaceLab.get(context).logout()
        currentUser = null
    }
}
