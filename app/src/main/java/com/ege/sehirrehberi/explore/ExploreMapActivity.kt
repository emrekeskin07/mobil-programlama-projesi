package com.ege.sehirrehberi.explore

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity

/** 2. ekran: Keşfet (harita). Uygulamanın ana ekranı. */
class ExploreMapActivity : SingleFragmentActivity() {

    override fun createFragment(): Fragment = ExploreMapFragment()

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, ExploreMapActivity::class.java)
    }
}
