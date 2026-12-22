package com.ege.sehirrehberi.detail

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity
import java.util.UUID

/** Mekan detay ekranı. Hangi mekanın gösterileceği Intent'le gelen id'den belli oluyor. */
class PlaceDetailActivity : SingleFragmentActivity() {

    // Detay ekranının kendi toolbar'ı var (fotoğraflarla birlikte küçülen CollapsingToolbar),
    // o yüzden ortak toolbar'ı gizliyoruz
    override val showToolbar: Boolean = false

    override fun createFragment(): Fragment {
        // Intent'ten mekan id'sini alıp fragment'a argüman olarak veriyoruz
        val placeId = UUID.fromString(intent.getStringExtra(EXTRA_PLACE_ID))
        return PlaceDetailFragment.newInstance(placeId)
    }

    companion object {
        private const val EXTRA_PLACE_ID = "com.ege.sehirrehberi.place_id"

        /**
         * Detay ekranını açmak isteyen her yer bu fonksiyonu kullanıyor.
         * Extra'nın anahtarını sadece bu sınıf bildiği için başka bir yerde yanlış anahtar yazma riski olmuyor.
         * UUID'yi String olarak gönderiyoruz, karşı tarafta tekrar UUID'ye çeviriyoruz.
         */
        fun newIntent(context: Context, placeId: UUID): Intent =
            Intent(context, PlaceDetailActivity::class.java).putExtra(EXTRA_PLACE_ID, placeId.toString())
    }
}
