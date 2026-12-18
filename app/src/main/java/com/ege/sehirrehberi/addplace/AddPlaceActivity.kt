package com.ege.sehirrehberi.addplace

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity
import java.util.UUID

/**
 * 4. ekran: Yeni mekan ekleme. Aynı ekran düzenleme için de kullanılıyor:
 * placeId gönderilirse o mekan düzenlenir, gönderilmezse (null) yeni mekan eklenir.
 */
class AddPlaceActivity : SingleFragmentActivity() {

    override fun createFragment(): Fragment {
        val placeId = intent.getStringExtra(EXTRA_PLACE_ID)?.let { UUID.fromString(it) }
        return AddPlaceFragment.newInstance(placeId)
    }

    companion object {
        private const val EXTRA_PLACE_ID = "com.ege.sehirrehberi.edit_place_id"

        fun newIntent(context: Context, placeId: UUID?): Intent =
            Intent(context, AddPlaceActivity::class.java).apply {
                if (placeId != null) putExtra(EXTRA_PLACE_ID, placeId.toString())
            }
    }
}
