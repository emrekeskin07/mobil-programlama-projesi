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
 * Mekan detay ekranı. Burada mekanın fotoğrafları, ortalama puanı, adresi, çalışma saatleri,
 * açıklaması ve yorumları görünüyor. "Yol Tarifi Al", "Paylaş", "Yorum Yaz" ve favori butonları da burada.
 *
 * Üstteki fotoğraf galerisi CollapsingToolbarLayout'un içinde: sayfa aşağı kaydırılınca fotoğraflar küçülüp
 * normal bir üst çubuğa dönüşüyor. Galeriyi ViewPager2 ile yaptık, sağa sola kaydırınca fotoğraflar değişiyor.
 * ViewPager2 aslında yatay kayan bir RecyclerView olduğu için yorum listesi gibi Adapter ve ViewHolder ile çalışıyor.
 */
class PlaceDetailFragment : Fragment() {

    private lateinit var placeId: UUID
    private var place: Place? = null    // gösterdiğimiz mekan, Firestore'dan gelmediyse henüz null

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
        // Bu ekran üst çubuğa kendi menüsünü (favori kalbi ve düzenle kalemi) ekliyor, bunu Android'e söylüyoruz
        @Suppress("DEPRECATION")
        setHasOptionsMenu(true)
        // Hangi mekanı göstereceğimizi argümanlardan alıyoruz (newInstance'ta koymuştuk)
        placeId = UUID.fromString(requireArguments().getString(ARG_PLACE_ID))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_place_detail, container, false)

        // Bu ekranın toolbar'ı layout'un içinde, fotoğrafların üstünde. Activity'ye "ActionBar olarak bunu kullan"
        // diyoruz, böylece menü ve geri oku bu toolbar'da görünüyor.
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

        // Galeride fotoğraf değişince köşedeki "2 / 3" sayacını güncelliyoruz
        photoPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updatePhotoCounter()
            }
        })

        // Yorumlar alt alta dizilsin
        reviewRecyclerView.layoutManager = LinearLayoutManager(requireContext())

        view.findViewById<MaterialButton>(R.id.directions_button).setOnClickListener {
            place?.let { openDirections(it) }       // Google Maps'i açan kod util/MapsIntents.kt'de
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
        // Düzenleme ekranından dönünce bilgiler değişmiş olabilir, ekran her öne geldiğinde yeniliyoruz
        updateUI()
    }

    // Firestore'dan yeni yorum ya da başka bir değişiklik gelince ekranı yenilemek için.
    // Sadece ekran görünürken (onStart ile onStop arasında) dinliyoruz.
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
            // Veriler yüklendiği halde mekan yoksa silinmiş demektir, ekranı kapatıyoruz.
            // Veriler daha gelmediyse bekliyoruz, gelince dataListener bu fonksiyonu tekrar çağıracak.
            if (placeLab.isLoaded) requireActivity().finish()
            return
        }
        place = current

        collapsingToolbar.title = current.name
        updateGallery(current)
        categoryChip.text = current.category.label
        categoryChip.setChipIconResource(current.category.iconRes)
        addressText.text = current.address
        // Adres girilmemişse satırı ikonuyla birlikte gizliyoruz, yoksa sadece boş bir ikon görünüyordu
        addressText.visibility = if (current.address.isBlank()) View.GONE else View.VISIBLE
        descriptionText.text = current.description
        descriptionText.visibility = if (current.description.isBlank()) View.GONE else View.VISIBLE
        hoursText.text = current.openingHours.ifBlank { getString(R.string.hours_unknown) }

        // Etkinlik tarihi sadece konser ve sergilerde var, diğerlerinde bu satırı gizliyoruz
        val eventDate = current.eventDate
        if (eventDate != null) {
            val dateText = DateFormat.getDateInstance(DateFormat.LONG).format(Date(eventDate))
            eventDateText.text = getString(R.string.event_date_format, dateText)
            eventDateText.visibility = View.VISIBLE
        } else {
            eventDateText.visibility = View.GONE
        }

        // Ortalama puan ve yorum sayısı. getRatingSummary ikisini bir Pair olarak döndürüyor, burada ikiye ayırıyoruz.
        // Hiç yorum yoksa yıldızları gizleyip "Henüz puan yok" yazıyoruz.
        val (average, count) = placeLab.getRatingSummary(placeId)
        if (count == 0) {
            ratingBar.visibility = View.GONE
            ratingSummaryText.text = getString(R.string.no_rating)
        } else {
            ratingBar.visibility = View.VISIBLE
            ratingBar.rating = average
            ratingSummaryText.text = getString(R.string.rating_summary_format, average, count)
        }

        // Yorum listesi. Adapter ilk seferde oluşturuluyor, sonra sadece listesini değiştirip yeniliyoruz.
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

        // Favori kalbi dolu mu boş mu olacak değişmiş olabilir, menüyü yeniden oluşturmasını istiyoruz
        requireActivity().invalidateOptionsMenu()
    }

    // ===================== FOTOĞRAF GALERİSİ =====================

    /**
     * Galeriyi sadece fotoğraflar değiştiyse baştan kuruyoruz. updateUI her yeni yorumda da çağrılıyor,
     * her seferinde kursaydık fotoğraflar tekrar çözülür ve kullanıcı hangi fotoğraftaysa galeri başa atlardı.
     */
    private fun updateGallery(place: Place) {
        if (place.photos == shownPhotos) return
        shownPhotos = place.photos
        photoPager.adapter = PhotoPagerAdapter(place.photos, place.category)
        updatePhotoCounter()
    }

    /** Köşedeki "2 / 3" yazısı. Tek fotoğraf varsa ya da hiç yoksa sayacı gizliyoruz. */
    private fun updatePhotoCounter() {
        val count = shownPhotos?.size ?: 0
        photoCounter.visibility = if (count > 1) View.VISIBLE else View.GONE
        photoCounter.text = getString(R.string.photo_counter_format, photoPager.currentItem + 1, count)
    }

    /** Galerinin bir sayfası. İçinde sadece bir ImageView var. */
    private class PhotoHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageView: ImageView = view.findViewById(R.id.gallery_photo)
    }

    /**
     * Galerinin Adapter'ı. Mekanın fotoğrafı yoksa yine de tek bir sayfa gösteriyoruz, o sayfada kategorinin ikonu var.
     * Base64'ten çözdüğümüz resimleri bitmaps dizisinde saklıyoruz ki sayfalar arasında gidip gelirken tekrar çözülmesin.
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
            // Daha önce çözüldüyse diziden al, çözülmediyse şimdi çöz ve diziye koy
            val bitmap = bitmaps[position] ?: PhotoUtils.decodeBase64(photos[position])?.also { bitmaps[position] = it }
            PhotoUtils.showBitmap(holder.imageView, bitmap, category)
        }

        override fun getItemCount(): Int = maxOf(1, photos.size)   // fotoğraf yoksa da 1 sayfa (ikon)
    }

    // ===================== YORUM DİYALOĞU =====================

    /** "Yorum Yaz" butonu: yıldız ve yorum diyaloğunu açıyor. */
    @Suppress("DEPRECATION")
    private fun showReviewDialog() {
        val dialog = ReviewDialogFragment()
        // Diyalog sonucu (puan ve yorum) bu ekrana göndersin diye kendimizi hedef fragment olarak veriyoruz.
        // REQUEST_REVIEW ile de sonuç geldiğinde bunun yorum diyaloğundan geldiğini anlıyoruz.
        dialog.setTargetFragment(this, REQUEST_REVIEW)
        dialog.show(parentFragmentManager, DIALOG_REVIEW)
    }

    /**
     * Yorum diyaloğunda "Gönder"e basılınca puan ve yorum buraya geliyor. Gelen bilgilerden bir Review
     * oluşturup kaydediyoruz. Android Studio bu fonksiyonun üstünü çiziyor çünkü yeni sürümlerde yerine
     * başka bir yöntem var, ama bu yöntem hâlâ sorunsuz çalışıyor.
     */
    @Deprecated("Diyaloğun hedef fragment'a gönderdiği sonucu alıyor")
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
            // Burada updateUI() çağırmıyoruz: Firestore yeni yorumu dinleyiciye gönderince ekran kendisi yenileniyor
        }
    }

    // ===================== ÜST MENÜ: favori ve düzenle =====================

    /** Üst çubuğa favori kalbini ve düzenle kalemini ekliyor. invalidateOptionsMenu() çağrılınca tekrar çalışıyor. */
    @Deprecated("Fragment'ın üst menüsünü oluşturuyor")
    @Suppress("DEPRECATION")
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.fragment_place_detail, menu)

        val user = Session.currentUser ?: return
        val isFavorite = PlaceLab.get(requireContext()).isFavorite(placeId)

        // Kalp, mekan favorideyse dolu, değilse boş görünüyor
        val favoriteItem = menu.findItem(R.id.menu_favorite)
        favoriteItem.setTitle(if (isFavorite) R.string.menu_remove_favorite else R.string.menu_add_favorite)
        favoriteItem.setIcon(if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border)

        // "Düzenle" kalemi sadece mekanı ekleyen kişiye görünüyor
        menu.findItem(R.id.menu_edit).isVisible = place?.ownerId == user.id
    }

    /** Menüdeki bir şeye basılınca çağrılıyor. Hangisine basıldığını itemId'den anlıyoruz. */
    @Deprecated("Üst menüdeki tıklamaları alıyor")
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

    /** Mekan favorideyse çıkarıyor, değilse ekliyor. */
    private fun toggleFavorite() {
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())
        val makeFavorite = !placeLab.isFavorite(placeId)
        placeLab.setFavorite(user.id, placeId, makeFavorite)
        toast(if (makeFavorite) R.string.added_to_favorites else R.string.removed_from_favorites)
    }

    // ===================== YORUM LİSTESİ =====================

    /** Tek bir yorum satırı: kullanıcının baş harfi, adı, yıldızları, tarihi ve yorumu. */
    private inner class ReviewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val avatarText: TextView = itemView.findViewById(R.id.review_avatar)
        private val usernameText: TextView = itemView.findViewById(R.id.review_username)
        private val ratingView: RatingBar = itemView.findViewById(R.id.review_rating)
        private val dateText: TextView = itemView.findViewById(R.id.review_date)
        private val bodyText: TextView = itemView.findViewById(R.id.review_text)

        fun bind(review: Review) {
            avatarText.text = review.username.take(1).uppercase()   // yuvarlak içindeki baş harf
            usernameText.text = review.username
            ratingView.rating = review.rating
            dateText.text = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(review.date))
            bodyText.text = review.text
            bodyText.visibility = if (review.text.isBlank()) View.GONE else View.VISIBLE

            // Kullanıcı kendi yorumuna uzun basınca silebiliyor. Başkasının yorumunda uzun basmak bir şey yapmıyor.
            // Satırlar tekrar kullanıldığı için else kısmında eski dinleyiciyi de temizlememiz gerekiyor.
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

    /** Yorumu silmeden önce onay soruyoruz. */
    private fun confirmDeleteReview(review: Review) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_review_title)
            .setMessage(R.string.delete_review_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                PlaceLab.get(requireContext()).deleteReview(review.id)
                toast(R.string.review_deleted)
                // updateUI() çağırmıyoruz: Firestore silindiğini haber verince liste ve ortalama kendisi güncelleniyor
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Yorum listesinin Adapter'ı. Ekranda görünen kadar satır oluşturup kaydırdıkça onları tekrar dolduruyor. */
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
         * Detay fragment'ını oluşturup mekan id'sini argüman olarak ekliyor.
         * Argümanlar ekran döndürülünce de kaybolmuyor. Fragment'ı oluşturan yer de anahtarı bilmek zorunda kalmıyor.
         */
        fun newInstance(placeId: UUID): PlaceDetailFragment {
            val args = Bundle().apply { putString(ARG_PLACE_ID, placeId.toString()) }
            return PlaceDetailFragment().apply { arguments = args }
        }
    }
}
