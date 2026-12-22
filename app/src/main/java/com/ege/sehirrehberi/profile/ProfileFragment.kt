package com.ege.sehirrehberi.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RatingBar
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
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.saved.PlaceAdapter
import com.ege.sehirrehberi.util.PhotoUtils
import com.ege.sehirrehberi.util.toast
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import java.text.DateFormat
import java.util.Date

/**
 * Profil ekranı (alt menüdeki 3. sekme).
 *
 * Üstte kullanıcının profil bilgileri (fotoğraf, ad soyad, yaş, hakkımda) ve "Profili Düzenle" butonu,
 * altında istatistikler ve iki sekme:
 *  - Eklediğim Mekanlar: proje şartı "kendi eklediği noktaları yönetebildiği ekran" (Mekanı düzenle / Sil)
 *  - Yorumlarım: kullanıcının yorum yaptığı mekanlar ve yorumları
 *
 * İki sekme aynı RecyclerView'ı kullanıyor, sekme değişince sadece adapter değişiyor.
 */
class ProfileFragment : Fragment(), PlaceAdapter.Listener {

    private lateinit var avatarText: TextView
    private lateinit var photoView: ImageView
    private lateinit var nameText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var bioText: TextView
    private lateinit var statFavorites: TextView
    private lateinit var statPlaces: TextView
    private lateinit var statReviews: TextView
    private lateinit var tabs: TabLayout
    private lateinit var tabHintText: TextView
    private lateinit var emptyText: TextView
    private lateinit var recyclerView: RecyclerView

    private var placeAdapter: PlaceAdapter? = null
    private var reviewAdapter: MyReviewAdapter? = null

    /** Profil fotoğrafı her güncellemede yeniden çözülmesin diye son gösterilen fotoğrafı hatırlıyoruz. */
    private var shownPhoto: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        avatarText = view.findViewById(R.id.profile_avatar)
        photoView = view.findViewById(R.id.profile_photo)
        nameText = view.findViewById(R.id.profile_name)
        subtitleText = view.findViewById(R.id.profile_subtitle)
        bioText = view.findViewById(R.id.profile_bio)
        statFavorites = view.findViewById(R.id.stat_favorites)
        statPlaces = view.findViewById(R.id.stat_places)
        statReviews = view.findViewById(R.id.stat_reviews)
        tabs = view.findViewById(R.id.profile_tabs)
        tabHintText = view.findViewById(R.id.profile_tab_hint)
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

        view.findViewById<MaterialButton>(R.id.edit_profile_button).setOnClickListener {
            startActivity(EditProfileActivity.newIntent(requireContext()))
        }

        // İstatistik kartları kısayol gibi çalışıyor
        view.findViewById<View>(R.id.stat_favorites_card).setOnClickListener {
            requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav)?.selectedItemId = R.id.nav_saved
        }
        view.findViewById<View>(R.id.stat_places_card).setOnClickListener { tabs.selectTab(tabs.getTabAt(TAB_PLACES)) }
        view.findViewById<View>(R.id.stat_reviews_card).setOnClickListener { tabs.selectTab(tabs.getTabAt(TAB_REVIEWS)) }

        // Döndürmede seçili sekme korunsun (Hafta 2)
        savedInstanceState?.getInt(KEY_TAB)?.let { tabs.getTabAt(it)?.select() }
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = updateList()
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (view != null) outState.putInt(KEY_TAB, tabs.selectedTabPosition)
    }

    private fun updateUI() {
        if (view == null) return
        updateHeader()
        updateList()
    }

    /** Profil bilgileri ve istatistikler. */
    private fun updateHeader() {
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())
        val profile = placeLab.profile

        nameText.text = profile.fullName.ifEmpty { user.username }
        subtitleText.text = profile.age
            ?.let { getString(R.string.profile_username_age_format, user.username, it) }
            ?: getString(R.string.profile_username_format, user.username)

        // Hakkımda yazısı; profil hiç doldurulmadıysa nasıl doldurulacağını anlatan ipucu
        when {
            profile.bio.isNotBlank() -> {
                bioText.text = profile.bio
                bioText.setTextColor(MaterialColors.getColor(bioText, com.google.android.material.R.attr.colorOnSurface))
                bioText.visibility = View.VISIBLE
            }
            profile.isEmpty -> {
                bioText.setText(R.string.profile_empty_hint)
                bioText.setTextColor(MaterialColors.getColor(bioText, com.google.android.material.R.attr.colorOnSurfaceVariant))
                bioText.visibility = View.VISIBLE
            }
            else -> bioText.visibility = View.GONE
        }

        // Fotoğraf varsa baş harfin üstünü kaplar
        avatarText.text = user.username.take(1).uppercase()
        if (profile.photo != shownPhoto) {
            shownPhoto = profile.photo
            val bitmap = profile.photo?.let { PhotoUtils.decodeBase64(it) }
            photoView.setImageBitmap(bitmap)
            photoView.visibility = if (bitmap != null) View.VISIBLE else View.GONE
        }

        statFavorites.text = placeLab.getFavoritePlaces().size.toString()
        statPlaces.text = placeLab.getPlacesByOwner(user.id).size.toString()
        statReviews.text = myReviews().size.toString()
    }

    /** Kullanıcının yorumları. Silinmiş mekanlara ait yorumlar gösterilmiyor. */
    private fun myReviews(): List<Review> {
        val user = Session.currentUser ?: return emptyList()
        val placeLab = PlaceLab.get(requireContext())
        return placeLab.getReviewsByUser(user.id).filter { placeLab.getPlace(it.placeId) != null }
    }

    /** Seçili sekmeye göre listeyi doldurur. Hafta 5: Reloading the list. */
    @Suppress("NotifyDataSetChanged")
    private fun updateList() {
        val user = Session.currentUser ?: return
        val isEmpty: Boolean

        if (tabs.selectedTabPosition == TAB_REVIEWS) {
            val reviews = myReviews()
            val adapter = reviewAdapter ?: MyReviewAdapter(reviews).also { reviewAdapter = it }
            adapter.reviews = reviews
            if (recyclerView.adapter !== adapter) recyclerView.adapter = adapter else adapter.notifyDataSetChanged()
            tabHintText.setText(R.string.my_reviews_hint)
            emptyText.setText(R.string.empty_my_reviews)
            isEmpty = reviews.isEmpty()
        } else {
            val places = PlaceLab.get(requireContext()).getPlacesByOwner(user.id)
            val adapter = placeAdapter
                ?: PlaceAdapter(places, PlaceAdapter.Mode.OWNER, listener = this).also { placeAdapter = it }
            adapter.places = places
            if (recyclerView.adapter !== adapter) recyclerView.adapter = adapter else adapter.notifyDataSetChanged()
            tabHintText.setText(R.string.my_places_hint)
            emptyText.setText(R.string.empty_my_places)
            isEmpty = places.isEmpty()
        }
        emptyText.visibility = if (isEmpty) View.VISIBLE else View.GONE
        tabHintText.visibility = if (isEmpty) View.GONE else View.VISIBLE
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

    private fun confirmDeleteReview(review: Review) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_review_title)
            .setMessage(R.string.delete_review_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                PlaceLab.get(requireContext()).deleteReview(review.id)
                toast(R.string.review_deleted)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // ===================== PlaceAdapter.Listener (Eklediğim Mekanlar) =====================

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

    // ===================== YORUMLARIM LİSTESİ (Hafta 4: RecyclerView, Adapter, ViewHolder) =====================

    private inner class MyReviewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val photoView: ImageView = itemView.findViewById(R.id.my_review_photo)
        private val placeNameText: TextView = itemView.findViewById(R.id.my_review_place_name)
        private val dateText: TextView = itemView.findViewById(R.id.my_review_date)
        private val ratingView: RatingBar = itemView.findViewById(R.id.my_review_rating)
        private val bodyText: TextView = itemView.findViewById(R.id.my_review_text)

        fun bind(review: Review) {
            val place = PlaceLab.get(itemView.context).getPlace(review.placeId) ?: return
            PhotoUtils.showPhoto(photoView, place.photo, place.category)
            placeNameText.text = place.name
            dateText.text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(review.date))
            ratingView.rating = review.rating
            bodyText.text = review.text
            bodyText.visibility = if (review.text.isBlank()) View.GONE else View.VISIBLE

            itemView.setOnClickListener {
                startActivity(PlaceDetailActivity.newIntent(requireContext(), place.id))
            }
            itemView.setOnLongClickListener {
                confirmDeleteReview(review)
                true
            }
        }
    }

    private inner class MyReviewAdapter(var reviews: List<Review>) : RecyclerView.Adapter<MyReviewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyReviewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.list_item_my_review, parent, false)
            return MyReviewHolder(view)
        }

        override fun onBindViewHolder(holder: MyReviewHolder, position: Int) {
            holder.bind(reviews[position])
        }

        override fun getItemCount(): Int = reviews.size
    }

    companion object {
        private const val KEY_TAB = "selected_tab"
        private const val TAB_PLACES = 0
        private const val TAB_REVIEWS = 1
    }
}
