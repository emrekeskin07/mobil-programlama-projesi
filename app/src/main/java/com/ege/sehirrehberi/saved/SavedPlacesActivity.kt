package com.ege.sehirrehberi.saved

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity

/** 5. ekran: Kaydedilenler ve Profil. */
class SavedPlacesActivity : SingleFragmentActivity() {

    override fun createFragment(): Fragment = SavedPlacesFragment()

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, SavedPlacesActivity::class.java)
    }
}
