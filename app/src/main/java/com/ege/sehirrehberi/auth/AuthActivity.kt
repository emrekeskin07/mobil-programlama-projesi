package com.ege.sehirrehberi.auth

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity

/** 1. ekran: Giriş / Kayıt. Uygulamanın açılış ekranı (Manifest'te LAUNCHER). */
class AuthActivity : SingleFragmentActivity() {

    override val requiresLogin: Boolean = false
    override val showToolbar: Boolean = false   // giriş ekranında üst çubuk yok, logo var

    override fun createFragment(): Fragment = AuthFragment()

    companion object {
        /**
         * Hafta 3: Explicit intent. Çıkış yapınca geri tuşuyla eski ekranlara dönülmesin diye
         * önceki bütün ekranları temizliyoruz (Hafta 10: tasks and the back stack).
         */
        fun newIntent(context: Context): Intent =
            Intent(context, AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
    }
}
