package com.ege.sehirrehberi.detail

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.addplace.AddPlaceActivity
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.util.PhotoUtils
import com.ege.sehirrehberi.util.toast
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * Mekan detay ekranı: fotoğraf, ortalama puan, saatler, adres, yorumlar,
 * "Yol Tarifi Al", "Paylaş", "Yorum Yaz" ve favori butonu.
 */
class PlaceDetailFragment : Fragment() {

    private lateinit var placeId: UUID
    private var place: Place? = null

    private lateinit var photoView: ImageView
    private lateinit var nameText: TextView
    private lateinit var categoryText: TextView
    private lateinit var ratingBar: RatingBar
    private lateinit var ratingSummaryText: TextView
    private lateinit var addressText: TextView
    private lateinit var hoursText: TextView
    private lateinit var eventDateText: TextView
    private lateinit var descriptionText: TextView
    private lateinit var directionsButton: Button
    private lateinit var shareButton: Button
    private lateinit var writeReviewButton: Button
    private lateinit var emptyReviewsText: TextView
    private lateinit var reviewRecyclerView: RecyclerView
    private var adapter: ReviewAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
        // Hafta 5: Retrieving arguments. Mekan id'si fragment'ın argümanlarından geliyor.
        placeId = UUID.fromString(requireArguments().getString(ARG_PLACE_ID))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_place_detail, container, false)

        photoView = view.findViewById(R.id.place_photo)
        nameText = view.findViewById(R.id.place_name)
        categoryText = view.findViewById(R.id.place_category)
        ratingBar = view.findViewById(R.id.place_rating)
        ratingSummaryText = view.findViewById(R.id.place_rating_summary)
        addressText = view.findViewById(R.id.place_address)
        hoursText = view.findViewById(R.id.place_hours)
        eventDateText = view.findViewById(R.id.place_event_date)
        descriptionText = view.findViewById(R.id.place_description)
        directionsButton = view.findViewById(R.id.directions_button)
        shareButton = view.findViewById(R.id.share_button)
        writeReviewButton = view.findViewById(R.id.write_review_button)
        emptyReviewsText = view.findViewById(R.id.empty_reviews_text)
        reviewRecyclerView = view.findViewById(R.id.review_recycler_view)

        // Hafta 4: RecyclerView'a satırları alt alta dizmesini söyleyen LayoutManager
        reviewRecyclerView.layoutManager = LinearLayoutManager(requireContext())

        directionsButton.setOnClickListener { openDirections() }
        shareButton.setOnClickListener { sharePlace() }
        writeReviewButton.setOnClickListener { showReviewDialog() }

        return view
    }

    override fun onResume() {
        super.onResume()
        // Düzenleme ekranından dönünce bilgiler değişmiş olabilir, her seferinde yeniden yükle
        updateUI()
    }

    private fun updateUI() {
        val placeLab = PlaceLab.get(requireContext())
        val current = placeLab.getPlace(placeId)
        if (current == null) {          // mekan silinmişse bu ekranı kapat
            requireActivity().finish()
            return
        }
        place = current

        PhotoUtils.showPhoto(photoView, current.photoPath)
        nameText.text = current.name
        categoryText.text = current.category.label
        addressText.text = getString(R.string.address_format, current.address)
        descriptionText.text = current.description
        hoursText.text = if (current.openingHours.isBlank()) {
            getString(R.string.hours_unknown)
        } else {
            getString(R.string.hours_format, current.openingHours)
        }

        // Etkinlik tarihi sadece konser ve sergilerde var
        val eventDate = current.eventDate
        if (eventDate != null) {
            val dateText = DateFormat.getDateInstance(DateFormat.LONG).format(Date(eventDate))
            eventDateText.text = getString(R.string.event_date_format, dateText)
            eventDateText.visibility = View.VISIBLE
        } else {
            eventDateText.visibility = View.GONE
        }

        // Ortalama puan ve yorum sayısı (Pair'i iki değişkene ayırıyoruz)
        val (average, count) = placeLab.getRatingSummary(placeId)
        ratingBar.rating = average
        ratingSummaryText.text = getString(R.string.rating_summary_format, average, count)

        // Hafta 5: Reloading the list. Adapter yoksa oluştur, varsa sadece veriyi yenile.
        val reviews = placeLab.getReviews(placeId)
        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = ReviewAdapter(reviews)
            reviewRecyclerView.adapter = adapter
        } else {
            currentAdapter.reviews = reviews
            currentAdapter.notifyDataSetChanged()
        }
        emptyReviewsText.visibility = if (reviews.isEmpty()) View.VISIBLE else View.GONE

        // Favori ikonunun güncellenmesi için menüyü yeniden çizdir
        requireActivity().invalidateOptionsMenu()
    }

    // ===================== ÖRTÜLÜ INTENT'LER (Hafta 9: Implicit intents) =====================

    /**
     * "Yol Tarifi Al": telefondaki Google Maps uygulamasını açar.
     * ACTION_VIEW ile "şu adresi göster" diyoruz, hangi uygulamanın açılacağına Android karar veriyor.
     */
    private fun openDirections() {
        val current = place ?: return
        val navigationUri = Uri.parse("google.navigation:q=${current.latitude},${current.longitude}")
        val mapsIntent = Intent(Intent.ACTION_VIEW, navigationUri).setPackage(GOOGLE_MAPS_PACKAGE)
        try {
            startActivity(mapsIntent)
        } catch (e: ActivityNotFoundException) {
            // Google Maps yüklü değilse aynı yol tarifini tarayıcıda aç
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsWebLink(current)))
            try {
                startActivity(webIntent)
            } catch (e2: ActivityNotFoundException) {
                toast(R.string.no_app_found)
            }
        }
    }

    /**
     * "Paylaş": mekanı WhatsApp, e-posta gibi başka bir uygulamaya metin olarak gönderir.
     * Hafta 9: ACTION_SEND ve createChooser. CriminalIntent'teki "suç raporu gönder" ile aynı yapı.
     */
    private fun sharePlace() {
        val current = place ?: return
        val text = getString(
            R.string.share_text_format,
            current.name, current.category.label, current.address, mapsWebLink(current)
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, current.name)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        // Chooser: kullanıcı her seferinde hangi uygulamayla paylaşacağını seçebilsin
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share_chooser_title)))
    }

    private fun mapsWebLink(place: Place): String =
        "https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}"

    // ===================== YORUM DİYALOĞU (Hafta 6: DialogFragment) =====================

    @Suppress("DEPRECATION")
    private fun showReviewDialog() {
        val dialog = ReviewDialogFragment()
        // Hafta 6: Diyaloğun sonucunu bu fragment'a göndermesi için hedef olarak kendimizi veriyoruz
        dialog.setTargetFragment(this, REQUEST_REVIEW)
        dialog.show(parentFragmentManager, DIALOG_REVIEW)
    }

    /**
     * Diyalog "Tamam"a basılınca buraya puan ve yorum metniyle döner (Hafta 6: sending data to the target fragment).
     * Not: Android Studio bu fonksiyonun üstünü çizebilir (deprecated). Derste gösterilen yapı bu,
     * hâlâ çalışıyor. Yeni Android sürümlerinde yerine Fragment Result API kullanılıyor.
     */
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || data == null) return

        if (requestCode == REQUEST_REVIEW) {
            val user = Session.currentUser ?: return
            val review = Review(
                placeId = placeId,
                userId = user.id,
                username = user.username,
                rating = data.getFloatExtra(ReviewDialogFragment.EXTRA_RATING, 0f),
                text = data.getStringExtra(ReviewDialogFragment.EXTRA_TEXT).orEmpty()
            )
            PlaceLab.get(requireContext()).addReview(review)
            toast(R.string.review_added)
            updateUI()
        }
    }

    // ===================== MENÜ: favori ve düzenle (Hafta 6) =====================

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.fragment_place_detail, menu)

        val user = Session.currentUser ?: return
        val isFavorite = PlaceLab.get(requireContext()).isFavorite(user.id, placeId)

        val favoriteItem = menu.findItem(R.id.menu_favorite)
        favoriteItem.setTitle(if (isFavorite) R.string.menu_remove_favorite else R.string.menu_add_favorite)
        favoriteItem.setIcon(if (isFavorite) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off)

        // "Düzenle" sadece mekanı ekleyen kişiye görünsün
        menu.findItem(R.id.menu_edit).isVisible = place?.ownerId == user.id
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.menu_favorite -> {
            toggleFavorite()
            true
        }
        R.id.menu_edit -> {
            startActivity(AddPlaceActivity.newIntent(requireContext(), placeId))
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun toggleFavorite() {
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())
        val makeFavorite = !placeLab.isFavorite(user.id, placeId)
        placeLab.setFavorite(user.id, placeId, makeFavorite)
        toast(if (makeFavorite) R.string.added_to_favorites else R.string.removed_from_favorites)
        requireActivity().invalidateOptionsMenu()
    }

    // ===================== YORUM LİSTESİ (Hafta 4: RecyclerView, Adapter, ViewHolder) =====================

    /** Tek bir yorum satırını tutan ViewHolder. */
    private inner class ReviewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val usernameText: TextView = itemView.findViewById(R.id.review_username)
        private val ratingView: RatingBar = itemView.findViewById(R.id.review_rating)
        private val dateText: TextView = itemView.findViewById(R.id.review_date)
        private val bodyText: TextView = itemView.findViewById(R.id.review_text)

        fun bind(review: Review) {
            usernameText.text = review.username
            ratingView.rating = review.rating
            dateText.text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(review.date))
            bodyText.text = review.text
            bodyText.visibility = if (review.text.isBlank()) View.GONE else View.VISIBLE
        }
    }

    /** Yorum listesini RecyclerView'a bağlayan Adapter. */
    private inner class ReviewAdapter(var reviews: List<Review>) : RecyclerView.Adapter<ReviewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.list_item_review, parent, false)
            return ReviewHolder(view)
        }

        override fun onBindViewHolder(holder: ReviewHolder, position: Int) {
            holder.bind(reviews[position])
        }

        override fun getItemCount(): Int = reviews.size
    }

    companion object {
        private const val ARG_PLACE_ID = "place_id"
        private const val DIALOG_REVIEW = "DialogReview"
        private const val REQUEST_REVIEW = 0
        private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

        /**
         * Hafta 5: Attaching arguments to a fragment (newInstance).
         * Fragment'ı oluşturan kod argümanı nasıl koyacağını bilmek zorunda kalmaz.
         */
        fun newInstance(placeId: UUID): PlaceDetailFragment {
            val args = Bundle().apply { putString(ARG_PLACE_ID, placeId.toString()) }
            return PlaceDetailFragment().apply { arguments = args }
        }
    }
}
