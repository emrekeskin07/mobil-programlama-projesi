package com.ege.sehirrehberi

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.auth.AuthActivity
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.explore.ExploreMapFragment
import com.ege.sehirrehberi.profile.ProfileFragment
import com.ege.sehirrehberi.saved.SavedPlacesFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * Giriş yaptıktan sonra açılan ana ekran. Altta bir menü (BottomNavigationView) var,
 * üç sekme arasında geçiş yapılıyor: Keşfet (harita) | Kaydedilenler | Profil
 *
 * Her sekme ayrı bir Fragment. Sekme değişince fragment'ı silip baştan oluşturmak yerine
 * diğerlerini gizleyip (hide) seçileni gösteriyoruz (show). Böylece harita her sekme değişiminde
 * baştan yüklenmiyor, kullanıcı geri döndüğünde haritayı bıraktığı yerde buluyor.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Giriş yapılmamışsa bu ekranı kapatıp giriş ekranına gidiyoruz
        if (!Session.restore(this)) {
            startActivity(AuthActivity.newIntent(this))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        bottomNav = findViewById(R.id.bottom_nav)

        // Alttaki menüden bir sekme seçilince o sekmenin fragment'ını gösteriyoruz
        bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }

        // Ekran döndürüldüyse fragment'lar ve seçili sekme zaten geri geliyor.
        // Sadece ilk açılışta Keşfet sekmesini biz açıyoruz.
        if (savedInstanceState == null) {
            showTab(R.id.nav_explore)
        }

        // Geri tuşu: başka bir sekmedeysek önce Keşfet'e dönüyoruz, zaten Keşfet'teysek uygulamadan çıkıyoruz
        onBackPressedDispatcher.addCallback(this) {
            if (bottomNav.selectedItemId != R.id.nav_explore) {
                bottomNav.selectedItemId = R.id.nav_explore
            } else {
                // Kendi geri tuşu davranışımızı kapatıp normal davranışın (ekranı kapatma) çalışmasını sağlıyoruz
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    /** Seçilen sekmenin fragment'ını gösterip diğerlerini gizliyor. O sekme ilk kez açılıyorsa fragment'ı oluşturuyor. */
    private fun showTab(itemId: Int) {
        val tag = tagFor(itemId)
        val fm = supportFragmentManager
        val transaction = fm.beginTransaction()

        // Diğer sekmeleri gizle
        for (fragment in fm.fragments) {
            if (fragment.tag in TAB_TAGS && fragment.tag != tag) transaction.hide(fragment)
        }

        // Fragment'ları tag'leriyle buluyoruz. Varsa gösteriyoruz, yoksa ekliyoruz.
        val existing = fm.findFragmentByTag(tag)
        if (existing == null) {
            transaction.add(R.id.main_container, createTabFragment(itemId), tag)
        } else {
            transaction.show(existing)
        }
        transaction.commit()
    }

    /** Menüdeki sekmeye göre hangi fragment oluşturulacak. */
    private fun createTabFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_saved -> SavedPlacesFragment()
        R.id.nav_profile -> ProfileFragment()
        else -> ExploreMapFragment()
    }

    /** Her sekmenin fragment'ına verdiğimiz isim (tag). Sonradan fragment'ı bu isimle buluyoruz. */
    private fun tagFor(itemId: Int): String = when (itemId) {
        R.id.nav_saved -> TAG_SAVED
        R.id.nav_profile -> TAG_PROFILE
        else -> TAG_EXPLORE
    }

    companion object {
        private const val TAG_EXPLORE = "tab_explore"
        private const val TAG_SAVED = "tab_saved"
        private const val TAG_PROFILE = "tab_profile"
        private val TAB_TAGS = listOf(TAG_EXPLORE, TAG_SAVED, TAG_PROFILE)

        fun newIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
    }
}
