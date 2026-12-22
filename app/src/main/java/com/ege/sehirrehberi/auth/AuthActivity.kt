package com.ege.sehirrehberi.auth

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity

/** Giriş / Kayıt ekranı. Uygulama açılınca ilk bu ekran açılıyor (Manifest'te LAUNCHER olarak tanımlı). */
class AuthActivity : SingleFragmentActivity() {

    override val requiresLogin: Boolean = false   // giriş ekranını açmak için giriş yapmış olmak gerekmiyor
    override val showToolbar: Boolean = false     // bu ekranda üst çubuk yok, onun yerine logo var

    override fun createFragment(): Fragment = AuthFragment()

    companion object {
        /**
         * Giriş ekranını açan Intent. Çıkış yapınca da bu ekrana dönüyoruz.
         * İki flag ile önceki bütün ekranları kapatıyoruz. Yoksa kullanıcı çıkış yaptıktan sonra
         * geri tuşuna basınca giriş yapmadan eski ekranlara dönebilirdi.
         */
        fun newIntent(context: Context): Intent =
            Intent(context, AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
    }
}
