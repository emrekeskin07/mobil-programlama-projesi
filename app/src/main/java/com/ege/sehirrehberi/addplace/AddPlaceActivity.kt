package com.ege.sehirrehberi.addplace

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity
import java.util.UUID

/**
 * Mekan ekleme ekranı. Düzenleme için de aynı ekranı kullanıyoruz:
 * Intent'le bir mekan id'si gelirse o mekanı düzenliyoruz, gelmezse yeni mekan ekliyoruz.
 */
class AddPlaceActivity : SingleFragmentActivity() {

    override fun createFragment(): Fragment {
        // Id varsa String'den UUID'ye çeviriyoruz, yoksa null kalıyor (yeni mekan)
        val placeId = intent.getStringExtra(EXTRA_PLACE_ID)?.let { UUID.fromString(it) }
        return AddPlaceFragment.newInstance(placeId)
    }

    companion object {
        private const val EXTRA_PLACE_ID = "com.ege.sehirrehberi.edit_place_id"

        /** Bu ekranı açan Intent. Yeni mekan için placeId olarak null gönderiliyor. */
        fun newIntent(context: Context, placeId: UUID?): Intent =
            Intent(context, AddPlaceActivity::class.java).apply {
                if (placeId != null) putExtra(EXTRA_PLACE_ID, placeId.toString())
            }
    }
}
