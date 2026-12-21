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
 * Kaydedilenler ekranı: kullanıcının favoriye aldığı mekanlar (alt menüdeki 2. sekme).
 * Yapı olarak CriminalIntent'teki CrimeListFragment'ın karşılığı (Hafta 4 ve 5).
 *
 * Veriler Firestore'dan geliyor. Firestore okuduğu verilerin kopyasını telefonda sakladığı için
 * bu ekran internet yokken de çalışır (proje şartı: favorileri çevrimdışı görüntüleme).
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
        placeRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        return view
    }

    override fun onResume() {
        super.onResume()
        // Hafta 5: Detay ekranından dönünce liste güncel olsun
        updateUI()
    }

    /** Alt menüden bu sekmeye geçilince (fragment gizliyken görünür olunca) listeyi yenile. */
    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) updateUI()
    }

    // Firestore'dan yeni veri gelince listeyi yenile (bkz. PlaceLab.Listener)
    private val dataListener = PlaceLab.Listener { updateUI() }

    override fun onStart() {
        super.onStart()
        PlaceLab.get(requireContext()).addListener(dataListener)
    }

    override fun onStop() {
        super.onStop()
        PlaceLab.get(requireContext()).removeListener(dataListener)
    }

    private fun updateUI() {
        if (view == null) return
        val places = PlaceLab.get(requireContext()).getFavoritePlaces()

        // Hafta 5: Adapter yoksa oluştur, varsa sadece veriyi yenile
        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = PlaceAdapter(places, showOwnerActions = false, listener = this)
            placeRecyclerView.adapter = adapter
        } else {
            currentAdapter.places = places
            @Suppress("NotifyDataSetChanged")
            currentAdapter.notifyDataSetChanged()
        }
        emptyText.visibility = if (places.isEmpty()) View.VISIBLE else View.GONE
    }

    // ===================== PlaceAdapter.Listener =====================

    override fun onPlaceClicked(place: Place) {
        startActivity(PlaceDetailActivity.newIntent(requireContext(), place.id))
    }

    /** Kalbe basınca favoriden çıkar. Firestore değişikliği bildirince liste kendiliğinden yenilenir. */
    override fun onFavoriteClicked(place: Place) {
        val user = Session.currentUser ?: return
        PlaceLab.get(requireContext()).setFavorite(user.id, place.id, false)
        toast(R.string.removed_from_favorites)
    }
}
