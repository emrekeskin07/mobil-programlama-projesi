package com.ege.sehirrehberi

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.auth.AuthActivity
import com.ege.sehirrehberi.data.Session
import com.google.android.material.appbar.MaterialToolbar

/**
 * Tek bir fragment gösteren ekranların ortak Activity sınıfı.
 *
 * Bizim ekranlarımızın çoğu aynı şekilde çalışıyor: bir Activity var ve içinde tek bir Fragment duruyor.
 * Fragment'ı ekrana ekleme kodu her Activity'de aynı olacağı için bu kodu bir kere buraya yazdık.
 * Diğer Activity'ler bu sınıftan türüyor ve sadece createFragment() ile hangi fragment'ı göstereceğini söylüyor.
 * Sınıf abstract, çünkü kendi başına bir ekran değil, sadece diğer ekranlara temel oluyor.
 */
abstract class SingleFragmentActivity : AppCompatActivity() {

    /** Bu ekranda hangi fragment gösterilecek. Her alt sınıf kendisi yazıyor. */
    protected abstract fun createFragment(): Fragment

    /** Giriş yapmadan açılabilen tek ekran giriş ekranı, o bunu false yapıyor. */
    protected open val requiresLogin: Boolean = true

    /** Kendi toolbar'ı olan (detay) ya da toolbar istemeyen (giriş) ekranlar bunu false yapıyor. */
    protected open val showToolbar: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Uygulama arka planda kapatılıp tekrar açılırsa Session'daki kullanıcı silinmiş oluyor.
        // Firebase oturumu hâlâ hatırlıyorsa restore() kullanıcıyı geri getiriyor.
        // Hatırlamıyorsa (kullanıcı çıkış yapmışsa) bu ekranı kapatıp giriş ekranına gidiyoruz.
        if (requiresLogin && !Session.restore(this)) {
            startActivity(AuthActivity.newIntent(this))
            finish()
            return
        }

        setContentView(R.layout.activity_fragment)

        // Temamız NoActionBar olduğu için üst çubuğu kendimiz layout'a koyduk.
        // Burada onu bulup Activity'nin ActionBar'ı olarak ayarlıyoruz, menüler ve başlık orada görünüyor.
        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        if (showToolbar) {
            setSupportActionBar(toolbar)
            supportActionBar?.setDisplayHomeAsUpEnabled(true)   // sol üstteki geri oku
        } else {
            toolbar.visibility = View.GONE
        }

        // Ekran döndürülünce Activity baştan oluşuyor ama FragmentManager eski fragment'ı kendisi geri koyuyor.
        // Bu yüzden önce container'da fragment var mı diye bakıyoruz, yoksa yenisini ekliyoruz.
        // Böyle yapmasaydık döndürmede üst üste iki fragment olurdu.
        val fm = supportFragmentManager
        val fragment = fm.findFragmentById(R.id.fragment_container)
        if (fragment == null) {
            fm.beginTransaction()
                .add(R.id.fragment_container, createFragment())
                .commit()
        }
    }

    /** Toolbar'daki geri okuna basılınca bu ekranı kapatıp bir önceki ekrana dönüyoruz. */
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
