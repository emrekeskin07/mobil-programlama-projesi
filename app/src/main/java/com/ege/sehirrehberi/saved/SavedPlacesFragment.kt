package com.ege.sehirrehberi.saved

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.detail.PlaceDetailActivity
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.util.toast

/**
 * Kaydedilenler ekranı (alt menüdeki ikinci sekme): kullanıcının favoriye aldığı mekanların listesi.
 *
 * Veriler Firestore'dan geliyor. Firestore okuduğu verilerin bir kopyasını telefonda sakladığı için
 * bu ekran internet yokken de çalışıyor, yani favoriler çevrimdışı da görünüyor.
 */
class SavedPlacesFragment : Fragment(), PlaceAdapter.Listener {

    private lateinit var emptyText: TextView
    private lateinit var placeRecyclerView: RecyclerView
    private var adapter: PlaceAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_saved_places, container, false)
        emptyText = view.findViewById(R.id.empty_text)
        placeRecyclerView = view.findViewById(R.id.place_recycler_view)
        // LayoutManager satırların nasıl dizileceğini belirliyor, burada alt alta
        placeRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        return view
    }

    override fun onResume() {
        super.onResume()
        // Detay ekranından geri dönünce (ör. orada favoriden çıkarıldıysa) liste güncel olsun
        updateUI()
    }

    /**
     * Ana ekranda sekmeleri gizleyip gösteriyoruz (bkz. MainActivity). Bu sekmeye geçilince
     * fragment yeniden oluşmuyor, sadece görünür oluyor. O an listeyi yeniliyoruz.
     */
    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) updateUI()
    }

    // Firestore'dan yeni veri gelince listeyi yenilemek için dinleyici (bkz. PlaceLab.Listener)
    private val dataListener = PlaceLab.Listener { updateUI() }

    // Ekran görünürken dinliyoruz, görünmez olunca bırakıyoruz. Yoksa kapalı ekranı boşuna güncellemeye çalışırdık.
    override fun onStart() {
        super.onStart()
        PlaceLab.get(requireContext()).addListener(dataListener)
    }

    override fun onStop() {
        super.onStop()
        PlaceLab.get(requireContext()).removeListener(dataListener)
    }

    /** Favori listesini PlaceLab'dan alıp RecyclerView'a veriyor. */
    private fun updateUI() {
        if (view == null) return
        val places = PlaceLab.get(requireContext()).getFavoritePlaces()

        // Adapter ilk seferde oluşturuluyor. Sonraki seferlerde yenisini oluşturmak yerine
        // sadece listesini değiştirip "veri değişti" diyoruz, kaydırma konumu da korunuyor.
        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = PlaceAdapter(places, PlaceAdapter.Mode.SAVED, listener = this)
            placeRecyclerView.adapter = adapter
        } else {
            currentAdapter.places = places
            @Suppress("NotifyDataSetChanged")
            currentAdapter.notifyDataSetChanged()
        }
        // Hiç favori yoksa liste yerine "henüz favorin yok" anlamındaki yazıyı gösteriyoruz
        emptyText.visibility = if (places.isEmpty()) View.VISIBLE else View.GONE
    }

    // ===================== Listedeki tıklamalar (PlaceAdapter.Listener) =====================

    /** Satıra basınca o mekanın detay ekranını açıyoruz. */
    override fun onPlaceClicked(place: Place) {
        startActivity(PlaceDetailActivity.newIntent(requireContext(), place.id))
    }

    /** Kalbe basınca mekanı favorilerden çıkarıyoruz. Firestore değişikliği haber verince liste kendisi yenileniyor. */
    override fun onFavoriteClicked(place: Place) {
        val user = Session.currentUser ?: return
        PlaceLab.get(requireContext()).setFavorite(user.id, place.id, false)
        toast(R.string.removed_from_favorites)
    }
}
