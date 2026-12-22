package com.ege.sehirrehberi.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.addplace.AddPlaceActivity
import com.ege.sehirrehberi.auth.AuthActivity
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.detail.PlaceDetailActivity
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.saved.PlaceAdapter
import com.ege.sehirrehberi.util.toast
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Profil ekranı (alt menüdeki 3. sekme): kullanıcı adı, istatistikler ve kullanıcının eklediği mekanlar.
 * Proje şartı: "kendi eklediği noktaları yönetebildiği ekran". Her satırda Düzenle ve Sil butonları var.
 */
class ProfileFragment : Fragment(), PlaceAdapter.Listener {

    private lateinit var avatarText: TextView
    private lateinit var usernameText: TextView
    private lateinit var statFavorites: TextView
    private lateinit var statPlaces: TextView
    private lateinit var statReviews: TextView
    private lateinit var emptyText: TextView
    private lateinit var recyclerView: RecyclerView
    private var adapter: PlaceAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        avatarText = view.findViewById(R.id.profile_avatar)
        usernameText = view.findViewById(R.id.profile_username)
        statFavorites = view.findViewById(R.id.stat_favorites)
        statPlaces = view.findViewById(R.id.stat_places)
        statReviews = view.findViewById(R.id.stat_reviews)
        emptyText = view.findViewById(R.id.empty_my_places_text)
        recyclerView = view.findViewById(R.id.my_places_recycler_view)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        // Hafta 6: Toolbar menüsü. Bu toolbar ActionBar değil, menüyü doğrudan ona ekliyoruz.
        val toolbar: MaterialToolbar = view.findViewById(R.id.profile_toolbar)
        toolbar.inflateMenu(R.menu.fragment_profile)
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.menu_logout) {
                confirmLogout()
                true
            } else {
                false
            }
        }
        return view
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) updateUI()
    }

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
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())
        val myPlaces = placeLab.getPlacesByOwner(user.id)

        avatarText.text = user.username.take(1).uppercase()
        usernameText.text = user.username
        statFavorites.text = placeLab.getFavoritePlaces().size.toString()
        statPlaces.text = myPlaces.size.toString()
        statReviews.text = placeLab.getReviewsByUser(user.id).size.toString()

        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = PlaceAdapter(myPlaces, PlaceAdapter.Mode.OWNER, listener = this)
            recyclerView.adapter = adapter
        } else {
            currentAdapter.places = myPlaces
            @Suppress("NotifyDataSetChanged")
            currentAdapter.notifyDataSetChanged()
        }
        emptyText.visibility = if (myPlaces.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Hafta 6: Çıkmadan önce onay sor (AlertDialog). */
    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_title)
            .setMessage(R.string.logout_message)
            .setPositiveButton(R.string.menu_logout) { _, _ ->
                Session.end(requireContext())
                // AuthActivity.newIntent önceki bütün ekranları kapatır (geri tuşuyla dönülemesin)
                startActivity(AuthActivity.newIntent(requireContext()))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // ===================== PlaceAdapter.Listener =====================

    override fun onPlaceClicked(place: Place) {
        startActivity(PlaceDetailActivity.newIntent(requireContext(), place.id))
    }

    override fun onEditClicked(place: Place) {
        startActivity(AddPlaceActivity.newIntent(requireContext(), place.id))
    }

    /** Hafta 6: Silmeden önce onay sor. */
    override fun onDeleteClicked(place: Place) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, place.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                PlaceLab.get(requireContext()).deletePlace(place.id)
                toast(R.string.place_deleted)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
