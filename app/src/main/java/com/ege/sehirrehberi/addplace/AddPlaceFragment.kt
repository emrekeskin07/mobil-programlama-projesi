package com.ege.sehirrehberi.addplace

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.MAX_PLACE_PHOTOS
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.util.LocationHelper
import com.ege.sehirrehberi.util.PhotoUtils
import com.ege.sehirrehberi.util.toast
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputLayout
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * Yeni mekan ekleme ve düzenleme ekranı.
 *
 * Konum iki yoldan seçilir: haritaya dokunmak ya da "Mevcut Konumumu Kullan".
 * Kategori, açılır menüden (exposed dropdown: TextInputLayout + AutoCompleteTextView) seçilir.
 * Fotoğraflar galeriden seçilir (Hafta 9: implicit intent + startActivityForResult,
 * CriminalIntent'te rehberden şüpheli seçmekle aynı yapı). En fazla MAX_PLACE_PHOTOS fotoğraf eklenebilir,
 * seçilenler yatay bir RecyclerView'da (Hafta 4) küçük resim olarak görünür.
 *
 * Fotoğraflar kaydedilene kadar uygulamanın geçici klasöründe dosya olarak duruyor. Düzenleme modunda
 * mekanın kayıtlı fotoğrafları da açılışta dosyaya yazılıyor; böylece hepsi aynı şekilde işleniyor
 * ve ekran dönünce Bundle'a sadece dosya yollarını koymak yetiyor (fotoğrafın kendisi Bundle'a sığmaz).
 */
class AddPlaceFragment : Fragment(), OnMapReadyCallback {

    private lateinit var placeId: UUID
    private var isEditMode = false

    // Ekran döndürülünce kaybolmaması gereken bilgiler (onSaveInstanceState'te saklanıyor)
    private var selectedLatLng: LatLng? = null
    private var eventDate: Long? = null
    private var selectedCategory: Category = Category.KAFE
    private var photoPaths = ArrayList<String>()  // şeritteki fotoğrafların geçici dosyaları, ilki kapak

    private var placeToEdit: Place? = null        // düzenleme modunda formu doldurmak için
    private var map: GoogleMap? = null
    private var selectionMarker: Marker? = null

    private lateinit var photoRecyclerView: RecyclerView
    private lateinit var photoAdapter: PhotoStripAdapter
    private lateinit var categoryDropdown: AutoCompleteTextView
    private lateinit var nameLayout: TextInputLayout
    private lateinit var nameField: EditText
    private lateinit var addressField: EditText
    private lateinit var hoursField: EditText
    private lateinit var descriptionField: EditText
    private lateinit var eventDateButton: MaterialButton
    private lateinit var locationText: TextView

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (results.values.any { it }) useCurrentLocation() else toast(R.string.location_not_found)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val argId = arguments?.getString(ARG_PLACE_ID)
        isEditMode = argId != null

        if (savedInstanceState != null) {
            // Hafta 2: Ekran döndü, sakladıklarımızı geri al
            placeId = UUID.fromString(savedInstanceState.getString(KEY_PLACE_ID))
            if (savedInstanceState.containsKey(KEY_LAT)) {
                selectedLatLng = LatLng(savedInstanceState.getDouble(KEY_LAT), savedInstanceState.getDouble(KEY_LNG))
            }
            if (savedInstanceState.containsKey(KEY_EVENT_DATE)) {
                eventDate = savedInstanceState.getLong(KEY_EVENT_DATE)
            }
            selectedCategory = Category.valueOf(savedInstanceState.getString(KEY_CATEGORY, Category.KAFE.name))
            photoPaths = savedInstanceState.getStringArrayList(KEY_PHOTO_PATHS) ?: ArrayList()
        } else if (argId != null) {
            // Düzenleme modu: mekanı PlaceLab'dan yükle
            placeId = UUID.fromString(argId)
            placeToEdit = PlaceLab.get(requireContext()).getPlace(placeId)?.also { place ->
                selectedLatLng = LatLng(place.latitude, place.longitude)
                eventDate = place.eventDate
                selectedCategory = place.category
                // Kayıtlı fotoğrafları dosyaya aç (bkz. sınıfın açıklaması)
                for (photo in place.photos) {
                    val file = newPhotoFile()
                    if (PhotoUtils.writeBase64ToFile(photo, file)) photoPaths += file.path
                }
            }
        } else {
            // Yeni mekan: id'yi baştan oluşturuyoruz
            placeId = UUID.randomUUID()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_add_place, container, false)
        requireActivity().setTitle(if (isEditMode) R.string.title_edit_place else R.string.title_add_place)

        photoRecyclerView = view.findViewById(R.id.photo_recycler_view)
        categoryDropdown = view.findViewById(R.id.category_dropdown)
        nameLayout = view.findViewById(R.id.place_name_layout)
        nameField = view.findViewById(R.id.place_name_field)
        addressField = view.findViewById(R.id.address_field)
        hoursField = view.findViewById(R.id.hours_field)
        descriptionField = view.findViewById(R.id.description_field)
        eventDateButton = view.findViewById(R.id.event_date_button)
        locationText = view.findViewById(R.id.location_text)

        // Açılır kategori menüsü. Liste enum'dan geliyor, yeni kategori eklenirse burası kendiliğinden güncellenir.
        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            Category.values().map { it.label }
        )
        categoryDropdown.setAdapter(categoryAdapter)
        categoryDropdown.setOnItemClickListener { _, _, position, _ ->
            selectedCategory = Category.values()[position]
            updateEventDateButton()
        }

        // Düzenleme modunda formu doldur. Ekran döndüyse doldurmuyoruz, çünkü kullanıcının
        // yazdıkları id'li view'lar sayesinde zaten geri yükleniyor.
        if (savedInstanceState == null) {
            placeToEdit?.let { place ->
                nameField.setText(place.name)
                addressField.setText(place.address)
                hoursField.setText(place.openingHours)
                descriptionField.setText(place.description)
            }
        }

        // Hafta 4: RecyclerView. Bu sefer satırları yan yana dizen (HORIZONTAL) bir LayoutManager kullanıyoruz.
        view.findViewById<TextView>(R.id.photos_hint).text = getString(R.string.photos_hint, MAX_PLACE_PHOTOS)
        photoRecyclerView.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        photoAdapter = PhotoStripAdapter()
        photoRecyclerView.adapter = photoAdapter
        view.findViewById<MaterialButton>(R.id.use_location_button).setOnClickListener {
            if (LocationHelper.hasPermission(requireContext())) {
                useCurrentLocation()
            } else {
                locationPermissionLauncher.launch(LocationHelper.PERMISSIONS)
            }
        }
        eventDateButton.setOnClickListener { showDatePicker() }
        view.findViewById<MaterialButton>(R.id.save_button).setOnClickListener { savePlace() }

        // Küçük harita, keşfet ekranındaki gibi child fragment olarak ekleniyor
        val mapFragment = childFragmentManager.findFragmentById(R.id.add_map_container) as SupportMapFragment?
            ?: SupportMapFragment.newInstance().also { newFragment ->
                childFragmentManager.beginTransaction()
                    .add(R.id.add_map_container, newFragment)
                    .commit()
            }
        mapFragment.getMapAsync(this)

        updateLocationText()
        updateEventDateButton()

        return view
    }

    /**
     * AutoCompleteTextView, ekran döndürülünce yazısını geri yüklerken listeyi o yazıya göre süzüyor
     * ve diğer kategoriler kayboluyor. Bu yüzden yazıyı kendimiz, süzme yapmadan (false) koyuyoruz.
     */
    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        categoryDropdown.setText(selectedCategory.label, false)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        if (!isAdded) return
        map = googleMap
        googleMap.uiSettings.isZoomControlsEnabled = true
        googleMap.uiSettings.isMapToolbarEnabled = false

        val start = selectedLatLng ?: LocationHelper.lastLocation ?: LocationHelper.DEFAULT_LOCATION
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(start, 15f))
        selectedLatLng?.let { setSelectedLocation(it, moveCamera = false) }

        // Haritaya dokunulan nokta mekanın konumu olur
        googleMap.setOnMapClickListener { latLng -> setSelectedLocation(latLng, moveCamera = false) }
    }

    private fun setSelectedLocation(latLng: LatLng, moveCamera: Boolean) {
        selectedLatLng = latLng
        selectionMarker?.remove()
        selectionMarker = map?.addMarker(
            MarkerOptions()
                .position(latLng)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        )
        if (moveCamera) map?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
        updateLocationText()
    }

    private fun useCurrentLocation() {
        LocationHelper.getCurrentLocation(requireContext()) { latLng ->
            if (!isAdded) return@getCurrentLocation
            if (latLng == null) {
                toast(R.string.location_not_found)
            } else {
                setSelectedLocation(latLng, moveCamera = true)
            }
        }
    }

    private fun updateLocationText() {
        val latLng = selectedLatLng
        locationText.text = if (latLng == null) {
            getString(R.string.location_not_selected)
        } else {
            getString(R.string.location_selected_format, latLng.latitude, latLng.longitude)
        }
    }

    /** Tarih butonu sadece konser ve sergide görünür, seçilmiş tarih varsa butonun üstünde yazar. */
    private fun updateEventDateButton() {
        eventDateButton.visibility = if (selectedCategory.isEvent) View.VISIBLE else View.GONE
        val date = eventDate
        eventDateButton.text = if (date == null) {
            getString(R.string.event_date_button)
        } else {
            getString(R.string.event_date_format, DateFormat.getDateInstance(DateFormat.LONG).format(Date(date)))
        }
    }

    // ===================== TARİH (Hafta 6: DialogFragment + target fragment) =====================

    @Suppress("DEPRECATION")
    private fun showDatePicker() {
        val dialog = DatePickerFragment.newInstance(eventDate ?: System.currentTimeMillis())
        dialog.setTargetFragment(this, REQUEST_DATE)
        dialog.show(parentFragmentManager, DIALOG_DATE)
    }

    // ===================== FOTOĞRAF (Hafta 9: implicit intent ile başka uygulamadan veri alma) =====================

    /** Geçici klasörde yeni, benzersiz adlı bir fotoğraf dosyası. */
    private fun newPhotoFile(): File {
        val folder = File(requireContext().cacheDir, PHOTO_FOLDER).apply { mkdirs() }
        return File(folder, "IMG_${UUID.randomUUID()}.jpg")
    }

    @Suppress("DEPRECATION")
    private fun pickPhoto() {
        if (photoPaths.size >= MAX_PLACE_PHOTOS) {
            toast(getString(R.string.photo_limit_reached, MAX_PLACE_PHOTOS))
            return
        }
        // "Bana bir resim ver" diyoruz, galeri ya da dosya uygulaması açılıyor.
        // EXTRA_ALLOW_MULTIPLE: galeri izin veriyorsa birden fazla fotoğraf aynı anda seçilebilir.
        val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        try {
            startActivityForResult(Intent.createChooser(pickIntent, getString(R.string.pick_photo)), REQUEST_PHOTO)
        } catch (e: ActivityNotFoundException) {
            toast(R.string.no_app_found)
        }
    }

    /**
     * Diyalogdan (tarih) ve galeriden (fotoğraf) gelen sonuçlar buraya düşer.
     * Hangi istekten geldiğini requestCode söyler (Hafta 3 ve 6).
     * Not: Android Studio bu fonksiyonun üstünü çizebilir (deprecated). Derste gösterilen yapı bu, çalışıyor.
     */
    @Deprecated("Derste gösterilen startActivityForResult / target fragment yapısı")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || data == null) return

        when (requestCode) {
            REQUEST_DATE -> {
                eventDate = data.getLongExtra(DatePickerFragment.EXTRA_DATE, System.currentTimeMillis())
                updateEventDateButton()
            }
            REQUEST_PHOTO -> addPickedPhotos(data)
        }
    }

    /**
     * Galeriden dönen fotoğrafları şeride ekler. Tek fotoğraf seçildiyse adresi data.data'da,
     * birden fazla seçildiyse data.clipData'da geliyor.
     */
    private fun addPickedPhotos(data: Intent) {
        val uris = mutableListOf<Uri>()
        val clipData = data.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) uris += clipData.getItemAt(i).uri
        } else {
            data.data?.let { uris += it }
        }

        val freeSlots = MAX_PLACE_PHOTOS - photoPaths.size
        if (uris.size > freeSlots) toast(getString(R.string.photo_limit_reached, MAX_PLACE_PHOTOS))

        for (uri in uris.take(freeSlots)) {
            // Önce geçici dosyaya kopyalıyoruz. Kullanıcı "Kaydet"e basmazsa mekanın fotoğrafları değişmesin.
            val file = newPhotoFile()
            if (PhotoUtils.copyToFile(requireContext(), uri, file)) {
                photoPaths += file.path
            } else {
                toast(R.string.photo_copy_failed)
            }
        }
        photoAdapter.notifyDataSetChanged()
        photoRecyclerView.scrollToPosition(photoAdapter.itemCount - 1)
    }

    private fun removePhoto(position: Int) {
        File(photoPaths.removeAt(position)).delete()
        photoAdapter.notifyDataSetChanged()
    }

    /** Uzun basılan fotoğrafı başa alır: kapak fotoğrafı olur. */
    private fun makeCover(position: Int) {
        if (position == 0) return
        photoPaths.add(0, photoPaths.removeAt(position))
        photoAdapter.notifyDataSetChanged()
        photoRecyclerView.scrollToPosition(0)
    }

    // ===================== FOTOĞRAF ŞERİDİ (Hafta 4: RecyclerView, Adapter, ViewHolder) =====================

    /** Şeritteki bir fotoğraf: küçük resim, kaldır butonu ve ilk fotoğrafta "Kapak" etiketi. */
    private inner class PhotoHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val imageView: ImageView = view.findViewById(R.id.thumb_photo)
        private val coverLabel: View = view.findViewById(R.id.thumb_cover_label)

        init {
            // bindingAdapterPosition: satırın listedeki güncel sırası (silme ve taşımadan sonra da doğru)
            view.findViewById<ImageButton>(R.id.thumb_remove_button).setOnClickListener {
                bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let { removePhoto(it) }
            }
            view.setOnLongClickListener {
                bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let { makeCover(it) }
                true
            }
        }

        fun bind(bitmap: Bitmap?, isCover: Boolean) {
            imageView.setImageBitmap(bitmap)
            coverLabel.visibility = if (isCover) View.VISIBLE else View.GONE
        }
    }

    /**
     * Şeridin Adapter'ı. İki çeşit satır var (view type): fotoğraflar ve en sondaki "Fotoğraf Ekle" kutusu.
     * Sınıra ulaşılınca ekleme kutusu gösterilmiyor.
     */
    private inner class PhotoStripAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        // Küçük resimleri her kaydırmada dosyadan tekrar açmamak için: dosya yolu -> küçük resim
        private val thumbnails = HashMap<String, Bitmap?>()

        private val showAddButton: Boolean
            get() = photoPaths.size < MAX_PLACE_PHOTOS

        override fun getItemCount(): Int = photoPaths.size + if (showAddButton) 1 else 0

        override fun getItemViewType(position: Int): Int =
            if (position < photoPaths.size) TYPE_PHOTO else TYPE_ADD

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == TYPE_PHOTO) {
                PhotoHolder(inflater.inflate(R.layout.list_item_photo_thumb, parent, false))
            } else {
                val view = inflater.inflate(R.layout.list_item_photo_add, parent, false)
                view.setOnClickListener { pickPhoto() }
                object : RecyclerView.ViewHolder(view) {}
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            if (holder !is PhotoHolder) return
            val path = photoPaths[position]
            val bitmap = thumbnails.getOrPut(path) { PhotoUtils.getScaledBitmap(path, THUMBNAIL_SIZE) }
            holder.bind(bitmap, isCover = position == 0)
        }
    }

    // ===================== KAYDET =====================

    private fun savePlace() {
        val name = nameField.text.toString().trim()
        val latLng = selectedLatLng
        val category = selectedCategory

        // Basit kontroller. Hata, alanın altında kırmızı yazıyla görünür (TextInputLayout.error)
        nameLayout.error = null
        if (name.isEmpty()) {
            nameLayout.error = getString(R.string.error_name_required)
            return
        }
        if (latLng == null) {
            toast(R.string.error_location_required)
            return
        }
        if (category.isEvent && eventDate == null) {
            toast(R.string.error_event_date_required)
            return
        }
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())
        val existing = placeLab.getPlace(placeId)   // düzenleme modunda mekanın kayıtlı hali

        // Şeritteki fotoğrafları sırasıyla küçültüp Base64 metnine çevir (ilki kapak olur)
        val photos = photoPaths.mapNotNull { PhotoUtils.encodeToBase64(it) }
        deletePhotoFiles()

        val place = Place(
            id = placeId,
            name = name,
            category = category,
            description = descriptionField.text.toString().trim(),
            address = addressField.text.toString().trim(),
            openingHours = hoursField.text.toString().trim(),
            latitude = latLng.latitude,
            longitude = latLng.longitude,
            photos = photos,
            eventDate = if (category.isEvent) eventDate else null,
            // Düzenlemede mekanın sahibi değişmesin
            ownerId = existing?.ownerId ?: user.id
        )

        if (isEditMode) {
            placeLab.updatePlace(place)
            toast(R.string.place_updated)
        } else {
            placeLab.addPlace(place)
            toast(R.string.place_added)
        }
        // Ekranı kapat, önceki ekran Firestore'dan gelen güncellemeyle kendini yenileyecek
        requireActivity().finish()
    }

    // ===================== DÖNDÜRME (Hafta 2) =====================

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PLACE_ID, placeId.toString())
        selectedLatLng?.let {
            outState.putDouble(KEY_LAT, it.latitude)
            outState.putDouble(KEY_LNG, it.longitude)
        }
        eventDate?.let { outState.putLong(KEY_EVENT_DATE, it) }
        outState.putString(KEY_CATEGORY, selectedCategory.name)
        outState.putStringArrayList(KEY_PHOTO_PATHS, photoPaths)
    }

    /**
     * Ekran kapanıyorsa (geri tuşu ya da kaydet) geçici fotoğraf dosyalarını sil.
     * Ekran sadece döndürülüyorsa silmiyoruz, çünkü yeni fragment aynı dosyaları kullanacak.
     */
    override fun onDestroy() {
        super.onDestroy()
        if (requireActivity().isFinishing) deletePhotoFiles()
    }

    private fun deletePhotoFiles() {
        photoPaths.forEach { File(it).delete() }
    }

    companion object {
        private const val ARG_PLACE_ID = "place_id"
        private const val DIALOG_DATE = "DialogDate"
        private const val REQUEST_DATE = 0
        private const val REQUEST_PHOTO = 1

        private const val KEY_PLACE_ID = "place_id"
        private const val KEY_LAT = "lat"
        private const val KEY_LNG = "lng"
        private const val KEY_EVENT_DATE = "event_date"
        private const val KEY_CATEGORY = "category"
        private const val KEY_PHOTO_PATHS = "photo_paths"

        private const val PHOTO_FOLDER = "place_photos"   // cacheDir içindeki geçici klasör
        private const val THUMBNAIL_SIZE = 300             // şeritteki küçük resimlerin piksel boyutu
        private const val TYPE_PHOTO = 0
        private const val TYPE_ADD = 1

        /** placeId null ise yeni mekan, değilse düzenleme. */
        fun newInstance(placeId: UUID?): AddPlaceFragment {
            val args = Bundle().apply {
                if (placeId != null) putString(ARG_PLACE_ID, placeId.toString())
            }
            return AddPlaceFragment().apply { arguments = args }
        }
    }
}
