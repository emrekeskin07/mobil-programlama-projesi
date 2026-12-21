package com.ege.sehirrehberi

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.auth.AuthActivity
import com.ege.sehirrehberi.data.Session
import com.google.android.material.appbar.MaterialToolbar

/**
 * Hafta 4: An abstract Activity class (SingleFragmentActivity).
 *
 * Projedeki ekranların çoğu aynı yapıda: bir Activity, içinde tek bir Fragment.
 * Fragment'ı FragmentManager'a ekleme kodu her Activity'de aynı olduğu için bu ortak sınıfa taşındı.
 * Alt sınıflar sadece createFragment() ile hangi fragment'ı göstereceğini söyler.
 */
abstract class SingleFragmentActivity : AppCompatActivity() {

    /** Bu Activity'nin göstereceği fragment. */
    protected abstract fun createFragment(): Fragment

    /** Giriş yapmadan açılabilen ekranlar (sadece AuthActivity) bunu false yapar. */
    protected open val requiresLogin: Boolean = true

    /** Kendi toolbar'ı olan ekranlar (detay ekranı) ve toolbar istemeyenler (giriş) false yapar. */
    protected open val showToolbar: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Uygulama arka planda kapatılıp tekrar açılırsa Session boşalır. Firebase oturumu hatırlıyorsa
        // restore() kullanıcıyı geri getirir; hatırlamıyorsa (çıkış yapılmışsa) giriş ekranına dön.
        if (requiresLogin && !Session.restore(this)) {
            startActivity(AuthActivity.newIntent(this))
            finish()
            return
        }

        setContentView(R.layout.activity_fragment)

        // Hafta 6: Toolbar. Tema NoActionBar olduğu için toolbar'ı layout'tan alıp ActionBar yapıyoruz.
        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        if (showToolbar) {
            setSupportActionBar(toolbar)
            supportActionBar?.setDisplayHomeAsUpEnabled(true)   // sol üstteki geri oku
        } else {
            toolbar.visibility = View.GONE
        }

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

    /** Toolbar'daki geri okuna basınca bu ekranı kapat, bir önceki ekrana dön. */
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
