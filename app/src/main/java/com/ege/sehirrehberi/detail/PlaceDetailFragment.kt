package com.ege.sehirrehberi.detail

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.addplace.AddPlaceActivity
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.model.Review
import com.ege.sehirrehberi.util.PhotoUtils
import com.ege.sehirrehberi.util.openDirections
import com.ege.sehirrehberi.util.sharePlace
import com.ege.sehirrehberi.util.toast
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * Mekan detay ekranı: fotoğraf, ortalama puan, saatler, adres, yorumlar,
 * "Yol Tarifi Al", "Paylaş", "Yorum Yaz" ve favori butonu.
 *
 * Üstteki fotoğraf galerisi CollapsingToolbarLayout içinde: aşağı kaydırınca küçülüp normal toolbar'a dönüşüyor.
 * Galeri ViewPager2 ile yapıldı (Hafta 5: ViewPager). ViewPager2 aslında yatay kayan bir RecyclerView,
 * bu yüzden yorum listesindeki gibi bir Adapter ve ViewHolder ile çalışıyor.
 */
class PlaceDetailFragment : Fragment() {

    private lateinit var placeId: UUID
    private var place: Place? = null

    private lateinit var collapsingToolbar: CollapsingToolbarLayout
    private lateinit var photoPager: ViewPager2
    private lateinit var photoCounter: TextView
    private var shownPhotos: List<String>? = null   // galeride şu an gösterilen fotoğraflar
    private lateinit var categoryChip: Chip
    private lateinit var ratingBar: RatingBar
    private lateinit var ratingSummaryText: TextView
    private lateinit var addressText: TextView
    private lateinit var hoursText: TextView
    private lateinit var eventDateText: TextView
    private lateinit var descriptionText: TextView
    private lateinit var emptyReviewsText: TextView
    private lateinit var reviewRecyclerView: RecyclerView
    private var adapter: ReviewAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Hafta 6: Bu fragment toolbar'a menü (favori, düzenle) ekliyor
        @Suppress("DEPRECATION")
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

        // Bu ekranın toolbar'ı layout'un içinde. Activity'ye "ActionBar olarak bunu kullan" diyoruz,
        // böylece menü ve geri oku bu toolbar'da görünür.
        val toolbar: MaterialToolbar = view.findViewById(R.id.detail_toolbar)
        val activity = requireActivity() as AppCompatActivity
        activity.setSupportActionBar(toolbar)
        activity.supportActionBar?.setDisplayHomeAsUpEnabled(true)

        collapsingToolbar = view.findViewById(R.id.collapsing_toolbar)
        photoPager = view.findViewById(R.id.photo_pager)
        photoCounter = view.findViewById(R.id.photo_counter)
        categoryChip = view.findViewById(R.id.place_category)
        ratingBar = view.findViewById(R.id.place_rating)
        ratingSummaryText = view.findViewById(R.id.place_rating_summary)
        addressText = view.findViewById(R.id.place_address)
        hoursText = view.findViewById(R.id.place_hours)
        eventDateText = view.findViewById(R.id.place_event_date)
        descriptionText = view.findViewById(R.id.place_description)
        emptyReviewsText = view.findViewById(R.id.empty_reviews_text)
        reviewRecyclerView = view.findViewById(R.id.review_recycler_view)

        // Sayfa değişince "2 / 3" sayacını güncelle
        photoPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updatePhotoCounter()
            }
        })

        // Hafta 4: RecyclerView'a satırları alt alta dizmesini söyleyen LayoutManager
        reviewRecyclerView.layoutManager = LinearLayoutManager(requireContext())

        view.findViewById<MaterialButton>(R.id.directions_button).setOnClickListener {
            place?.let { openDirections(it) }       // bkz. util/MapsIntents.kt
        }
        view.findViewById<MaterialButton>(R.id.share_button).setOnClickListener {
            place?.let { sharePlace(it) }
        }
        view.findViewById<ExtendedFloatingActionButton>(R.id.write_review_button).setOnClickListener {
            showReviewDialog()
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        // Düzenleme ekranından dönünce bilgiler değişmiş olabilir, her seferinde yeniden yükle
        updateUI()
    }

    // Firestore'dan yeni yorum ya da değişiklik gelince ekranı yenile (bkz. PlaceLab.Listener)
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
        val placeLab = PlaceLab.get(requireContext())
        val current = placeLab.getPlace(placeId)
        if (current == null) {
            // Veriler yüklendiği halde mekan yoksa silinmiştir, ekranı kapat.
            // Veriler henüz yüklenmediyse bekle, gelince dataListener updateUI'ı tekrar çağıracak.
            if (placeLab.isLoaded) requireActivity().finish()
            return
        }
        place = current

        collapsingToolbar.title = current.name
        updateGallery(current)
        categoryChip.text = current.category.label
        categoryChip.setChipIconResource(current.category.iconRes)
        addressText.text = current.address
        // Adres girilmemişse satırı (ikonuyla birlikte) gizle
        addressText.visibility = if (current.address.isBlank()) View.GONE else View.VISIBLE
        descriptionText.text = current.description
        descriptionText.visibility = if (current.description.isBlank()) View.GONE else View.VISIBLE
        hoursText.text = current.openingHours.ifBlank { getString(R.string.hours_unknown) }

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
        if (count == 0) {
            ratingBar.visibility = View.GONE
            ratingSummaryText.text = getString(R.string.no_rating)
        } else {
            ratingBar.visibility = View.VISIBLE
            ratingBar.rating = average
            ratingSummaryText.text = getString(R.string.rating_summary_format, average, count)
        }

        // Hafta 5: Reloading the list. Adapter yoksa oluştur, varsa sadece veriyi yenile.
        val reviews = placeLab.getReviews(placeId)
        val currentAdapter = adapter
        if (currentAdapter == null) {
            adapter = ReviewAdapter(reviews)
            reviewRecyclerView.adapter = adapter
        } else {
            currentAdapter.reviews = reviews
            @Suppress("NotifyDataSetChanged")
            currentAdapter.notifyDataSetChanged()
        }
        emptyReviewsText.visibility = if (reviews.isEmpty()) View.VISIBLE else View.GONE

        // Favori ikonunun güncellenmesi için menüyü yeniden çizdir
        requireActivity().invalidateOptionsMenu()
    }

    // ===================== FOTOĞRAF GALERİSİ (Hafta 5: ViewPager) =====================

    /**
     * Galeriyi sadece fotoğraflar değiştiyse yeniden kurar. updateUI her yeni yorumda da çağrıldığı için
     * her seferinde kursak fotoğraflar tekrar çözülür ve galeri ilk sayfaya atlardı.
     */
    private fun updateGallery(place: Place) {
        if (place.photos == shownPhotos) return
        shownPhotos = place.photos
        photoPager.adapter = PhotoPagerAdapter(place.photos, place.category)
        updatePhotoCounter()
    }

    private fun updatePhotoCounter() {
        val count = shownPhotos?.size ?: 0
        photoCounter.visibility = if (count > 1) View.VISIBLE else View.GONE
        photoCounter.text = getString(R.string.photo_counter_format, photoPager.currentItem + 1, count)
    }

    private class PhotoHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageView: ImageView = view.findViewById(R.id.gallery_photo)
    }

    /**
     * Galerinin Adapter'ı. Fotoğraf yoksa tek sayfa var: kategori ikonu (PhotoUtils.showPhoto bunu kendisi yapıyor).
     * Base64'ten çözülen resimleri bitmaps dizisinde saklıyoruz ki sayfalar arasında gidip gelirken tekrar çözülmesin.
     */
    private class PhotoPagerAdapter(
        private val photos: List<String>,
        private val category: Category
    ) : RecyclerView.Adapter<PhotoHolder>() {

        private val bitmaps = arrayOfNulls<Bitmap>(photos.size)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.list_item_gallery_photo, parent, false)
            return PhotoHolder(view)
        }

        override fun onBindViewHolder(holder: PhotoHolder, position: Int) {
            if (photos.isEmpty()) {
                PhotoUtils.showPhoto(holder.imageView, null, category)
                return
            }
            val bitmap = bitmaps[position] ?: PhotoUtils.decodeBase64(photos[position])?.also { bitmaps[position] = it }
            PhotoUtils.showBitmap(holder.imageView, bitmap, category)
        }

        override fun getItemCount(): Int = maxOf(1, photos.size)
    }

    // ===================== YORUM DİYALOĞU (Hafta 6: DialogFragment) =====================

    @Suppress("DEPRECATION")
    private fun showReviewDialog() {
        val dialog = ReviewDialogFragment()
        // Hafta 6: Diyaloğun sonucunu bu fragment'a göndermesi için hedef olarak kendimizi veriyoruz
        dialog.setTargetFragment(this, REQUEST_REVIEW)
        dialog.show(parentFragmentManager, DIALOG_REVIEW)
    }

    /**
     * Diyalog "Gönder"e basılınca buraya puan ve yorum metniyle döner (Hafta 6: sending data to the target fragment).
     * Not: Android Studio bu fonksiyonun üstünü çizebilir (deprecated). Derste gösterilen yapı bu,
     * hâlâ çalışıyor. Yeni Android sürümlerinde yerine Fragment Result API kullanılıyor.
     */
    @Deprecated("Derste gösterilen target fragment yapısı")
    @Suppress("DEPRECATION")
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
            // updateUI() çağırmaya gerek yok: Firestore yeni yorumu dinleyiciye gönderecek
        }
    }

    // ===================== MENÜ: favori ve düzenle (Hafta 6) =====================

    @Deprecated("Derste gösterilen options menu yapısı")
    @Suppress("DEPRECATION")
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.fragment_place_detail, menu)

        val user = Session.currentUser ?: return
        val isFavorite = PlaceLab.get(requireContext()).isFavorite(placeId)

        val favoriteItem = menu.findItem(R.id.menu_favorite)
        favoriteItem.setTitle(if (isFavorite) R.string.menu_remove_favorite else R.string.menu_add_favorite)
        favoriteItem.setIcon(if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border)

        // "Düzenle" sadece mekanı ekleyen kişiye görünsün
        menu.findItem(R.id.menu_edit).isVisible = place?.ownerId == user.id
    }

    @Deprecated("Derste gösterilen options menu yapısı")
    @Suppress("DEPRECATION")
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
        val makeFavorite = !placeLab.isFavorite(placeId)
        placeLab.setFavorite(user.id, placeId, makeFavorite)
        toast(if (makeFavorite) R.string.added_to_favorites else R.string.removed_from_favorites)
    }

    // ===================== YORUM LİSTESİ (Hafta 4: RecyclerView, Adapter, ViewHolder) =====================

    /** Tek bir yorum satırını tutan ViewHolder. */
    private inner class ReviewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val avatarText: TextView = itemView.findViewById(R.id.review_avatar)
        private val usernameText: TextView = itemView.findViewById(R.id.review_username)
        private val ratingView: RatingBar = itemView.findViewById(R.id.review_rating)
        private val dateText: TextView = itemView.findViewById(R.id.review_date)
        private val bodyText: TextView = itemView.findViewById(R.id.review_text)

        fun bind(review: Review) {
            avatarText.text = review.username.take(1).uppercase()
            usernameText.text = review.username
            ratingView.rating = review.rating
            dateText.text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(review.date))
            bodyText.text = review.text
            bodyText.visibility = if (review.text.isBlank()) View.GONE else View.VISIBLE

            // Kullanıcı kendi yorumuna uzun basınca silebilir. Başkasının yorumunda uzun basma bir şey yapmaz.
            if (review.userId == Session.currentUser?.id) {
                itemView.setOnLongClickListener {
                    confirmDeleteReview(review)
                    true
                }
            } else {
                itemView.setOnLongClickListener(null)
                itemView.isLongClickable = false
            }
        }
    }

    /** Hafta 6: Silmeden önce onay sor (Profil'deki mekan silme diyaloğuyla aynı yapı). */
    private fun confirmDeleteReview(review: Review) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_review_title)
            .setMessage(R.string.delete_review_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                PlaceLab.get(requireContext()).deleteReview(review.id)
                toast(R.string.review_deleted)
                // updateUI() çağırmaya gerek yok: Firestore silinen yorumu dinleyiciye bildirecek
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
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
