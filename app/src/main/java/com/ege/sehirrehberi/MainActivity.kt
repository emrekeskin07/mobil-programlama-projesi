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
 * Ana ekran. Altta BottomNavigationView var, üç sekme arasında geçiş yapılıyor:
 *   Keşfet (harita) | Kaydedilenler | Profil
 *
 * Her sekme bir Fragment. Hafta 4'teki FragmentManager konusunun devamı:
 * Sekme değişince fragment'ı silip yeniden oluşturmak yerine show/hide yapıyoruz.
 * Böylece harita her sekme değişiminde baştan yüklenmiyor, kaldığı yerden devam ediyor.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Giriş yapılmamışsa giriş ekranına gönder
        if (!Session.restore(this)) {
            startActivity(AuthActivity.newIntent(this))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        bottomNav = findViewById(R.id.bottom_nav)

        bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }

        // Ekran döndürüldüyse fragment'lar ve seçili sekme zaten geri yüklenir.
        // İlk açılışta Keşfet sekmesini göster.
        if (savedInstanceState == null) {
            showTab(R.id.nav_explore)
        }

        // Geri tuşu: başka sekmedeysek önce Keşfet'e dön, Keşfet'teysek uygulamadan çık
        onBackPressedDispatcher.addCallback(this) {
            if (bottomNav.selectedItemId != R.id.nav_explore) {
                bottomNav.selectedItemId = R.id.nav_explore
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    /** Seçilen sekmenin fragment'ını gösterir, diğerlerini gizler. Fragment yoksa oluşturur. */
    private fun showTab(itemId: Int) {
        val tag = tagFor(itemId)
        val fm = supportFragmentManager
        val transaction = fm.beginTransaction()

        for (fragment in fm.fragments) {
            if (fragment.tag in TAB_TAGS && fragment.tag != tag) transaction.hide(fragment)
        }

        val existing = fm.findFragmentByTag(tag)
        if (existing == null) {
            transaction.add(R.id.main_container, createTabFragment(itemId), tag)
        } else {
            transaction.show(existing)
        }
        transaction.commit()
    }

    private fun createTabFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_saved -> SavedPlacesFragment()
        R.id.nav_profile -> ProfileFragment()
        else -> ExploreMapFragment()
    }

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
