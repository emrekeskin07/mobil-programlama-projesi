package com.ege.sehirrehberi.detail

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity
import java.util.UUID

/** 3. ekran: Mekan detay. */
class PlaceDetailActivity : SingleFragmentActivity() {

    // Detay ekranının kendi toolbar'ı var (fotoğrafla birlikte küçülen CollapsingToolbar)
    override val showToolbar: Boolean = false

    override fun createFragment(): Fragment {
        // Hafta 3: Intent extra'sından mekan id'sini al, Hafta 5: fragment'a argüman olarak geçir
        val placeId = UUID.fromString(intent.getStringExtra(EXTRA_PLACE_ID))
        return PlaceDetailFragment.newInstance(placeId)
    }

    companion object {
        private const val EXTRA_PLACE_ID = "com.ege.sehirrehberi.place_id"

        /**
         * Hafta 3: Bu ekranı açmak isteyen herkes bu fonksiyonu kullanır.
         * Extra'nın anahtarı sadece bu sınıfta bilindiği için yanlış anahtar kullanma hatası olmaz.
         * UUID'yi String olarak gönderiyoruz, String extra'lar her Android sürümünde sorunsuz.
         */
        fun newIntent(context: Context, placeId: UUID): Intent =
            Intent(context, PlaceDetailActivity::class.java).putExtra(EXTRA_PLACE_ID, placeId.toString())
    }
}
