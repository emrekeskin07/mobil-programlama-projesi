package com.ege.sehirrehberi

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.auth.AuthActivity
import com.ege.sehirrehberi.data.Session

/**
 * Hafta 4: An abstract Activity class (SingleFragmentActivity).
 *
 * Projedeki her ekran aynı yapıda: bir Activity, içinde tek bir Fragment.
 * Fragment'ı FragmentManager'a ekleme kodu her Activity'de aynı olduğu için bu ortak sınıfa taşındı.
 * Alt sınıflar sadece createFragment() ile hangi fragment'ı göstereceğini söyler.
 */
abstract class SingleFragmentActivity : AppCompatActivity() {

    /** Bu Activity'nin göstereceği fragment. */
    protected abstract fun createFragment(): Fragment

    /** Giriş yapmadan açılabilen ekranlar (sadece AuthActivity) bunu false yapar. */
    protected open val requiresLogin: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Uygulama arka planda kapatılıp tekrar açılırsa Session boşalır. O durumda giriş ekranına dön.
        if (requiresLogin && Session.currentUser == null) {
            startActivity(AuthActivity.newIntent(this))
            finish()
            return
        }

        setContentView(R.layout.activity_fragment)

        // Ekran döndürüldüğünde FragmentManager fragment'ı zaten geri yükler.
        // Bu yüzden önce var mı diye bakıyoruz, yoksa yenisini ekliyoruz (Hafta 4: fragment transactions).
        val fm = supportFragmentManager
        val fragment = fm.findFragmentById(R.id.fragment_container)
        if (fragment == null) {
            fm.beginTransaction()
                .add(R.id.fragment_container, createFragment())
                .commit()
        }
    }
}
