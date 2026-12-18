package com.ege.sehirrehberi.saved

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.RatingBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.addplace.AddPlaceActivity
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.detail.PlaceDetailActivity
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.util.setToolbarSubtitle
import com.ege.sehirrehberi.util.toast

/**
 * Kaydedilenler ve Profil ekranı. İki liste var, toolbar menüsünden geçiş yapılıyor:
 *   - Favorilerim   : favoriye alınan mekanlar
 *   - Eklediklerim  : kullanıcının eklediği mekanlar (düzenle / sil butonlarıyla)
 *
 * Veriler telefondaki SQLite veritabanından geldiği için bu ekran internet yokken de çalışır.
 * Yapı olarak CriminalIntent'teki CrimeListFragment'ın karşılığı (Hafta 4 ve 5).
 */
class SavedPlacesFragment : Fragment() {

    private lateinit var profileText: TextView
    private lateinit var emptyText: TextView
    private lateinit var placeRecyclerView: RecyclerView
    private var adapter: PlaceAdapter? = null

    /** false: favoriler gösteriliyor, true: kullanıcının eklediği mekanlar gösteriliyor */
    private var showMyPlaces = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
        // Hafta 6'daki "subtitle görünür mü" bilgisinin saklanması gibi: hangi listede olduğumuzu sakla
        showMyPlaces = savedInstanceState?.getBoolean(KEY_SHOW_MY_PLACES) ?: false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_saved_places, container, false)
        profileText = view.findViewById(R.id.profile_text)
        emptyText = view.findViewById(R.id.empty_text)
        placeRecyclerView = view.findViewById(R.id.place_recycler_view)
        placeRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        return view
    }

    override fun onResume() {
        super.onResume()
        // Hafta 5: Detay ya da düzenleme ekranından dönünce liste güncel olsun
        updateUI()
    }

    private fun updateUI() {
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())

        val favorites = placeLab.getFavoritePlaces(user.id)
        val myPlaces = placeLab.getPlacesByOwner(user.id)
        val places = if (showMyPlaces) myPlaces else favorites

        // Profil özeti: kullanıcı adı, favori sayısı, eklenen mekan sayısı
        profileText.text = getString(R.string.profile_summary_format, user.username, favorites.size, myPlaces.size)
        setToolbarSubtitle(getString(if (showMyPlaces) R.string.subtitle_my_places else R.string.subtitle_favorites))

        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = PlaceAdapter(places)
            placeRecyclerView.adapter = adapter
        } else {
            currentAdapter.places = places
            currentAdapter.notifyDataSetChanged()
        }

        emptyText.setText(if (showMyPlaces) R.string.empty_my_places else R.string.empty_favorites)
        emptyText.visibility = if (places.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Hafta 6: Silmeden önce onay sor (AlertDialog). */
    private fun confirmDelete(place: Place) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, place.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                PlaceLab.get(requireContext()).deletePlace(place.id)
                toast(R.string.place_deleted)
                updateUI()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // ===================== MENÜ (Hafta 6) =====================

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.fragment_saved_places, menu)
        // Menüdeki yazı, şu an gösterilmeyen listenin adı olur
        menu.findItem(R.id.menu_toggle_list)
            .setTitle(if (showMyPlaces) R.string.menu_show_favorites else R.string.menu_show_my_places)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.menu_toggle_list -> {
            showMyPlaces = !showMyPlaces
            requireActivity().invalidateOptionsMenu()   // menü yazısını yenile
            updateUI()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOW_MY_PLACES, showMyPlaces)
    }

    // ===================== LİSTE (Hafta 4: RecyclerView, Adapter, ViewHolder) =====================

    private inner class PlaceHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val nameText: TextView = itemView.findViewById(R.id.item_place_name)
        private val infoText: TextView = itemView.findViewById(R.id.item_place_info)
        private val ratingBar: RatingBar = itemView.findViewById(R.id.item_place_rating)
        private val actionButtons: View = itemView.findViewById(R.id.item_action_buttons)
        private val editButton: Button = itemView.findViewById(R.id.item_edit_button)
        private val deleteButton: Button = itemView.findViewById(R.id.item_delete_button)
        private lateinit var place: Place

        init {
            // Satıra basınca detay ekranı açılır
            itemView.setOnClickListener {
                startActivity(PlaceDetailActivity.newIntent(requireContext(), place.id))
            }
            editButton.setOnClickListener {
                startActivity(AddPlaceActivity.newIntent(requireContext(), place.id))
            }
            deleteButton.setOnClickListener { confirmDelete(place) }
        }

        fun bind(place: Place) {
            this.place = place
            nameText.text = place.name
            infoText.text = getString(R.string.card_info_format, place.category.label, place.address)
            val (average, _) = PlaceLab.get(requireContext()).getRatingSummary(place.id)
            ratingBar.rating = average
            // Düzenle / Sil sadece "Eklediklerim" listesinde görünür
            actionButtons.visibility = if (showMyPlaces) View.VISIBLE else View.GONE
        }
    }

    private inner class PlaceAdapter(var places: List<Place>) : RecyclerView.Adapter<PlaceHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.list_item_place, parent, false)
            return PlaceHolder(view)
        }

        override fun onBindViewHolder(holder: PlaceHolder, position: Int) {
            holder.bind(places[position])
        }

        override fun getItemCount(): Int = places.size
    }

    companion object {
        private const val KEY_SHOW_MY_PLACES = "show_my_places"
    }
}
