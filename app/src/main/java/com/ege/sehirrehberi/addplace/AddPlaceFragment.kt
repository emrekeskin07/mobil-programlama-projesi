package com.ege.sehirrehberi.addplace

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.model.Category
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
 * Fotoğraf galeriden seçilir (Hafta 9: implicit intent + startActivityForResult,
 * CriminalIntent'te rehberden şüpheli seçmekle aynı yapı).
 */
class AddPlaceFragment : Fragment(), OnMapReadyCallback {

    private lateinit var placeId: UUID
    private var isEditMode = false

    // Ekran döndürülünce kaybolmaması gereken bilgiler (onSaveInstanceState'te saklanıyor)
    private var selectedLatLng: LatLng? = null
    private var eventDate: Long? = null
    private var selectedCategory: Category = Category.KAFE
    private var pendingPhotoPath: String? = null  // yeni seçilen ama henüz kaydedilmemiş fotoğrafın geçici dosyası

    private var placeToEdit: Place? = null        // düzenleme modunda formu doldurmak için
    private var map: GoogleMap? = null
    private var selectionMarker: Marker? = null

    private lateinit var photoPreview: ImageView
    private lateinit var photoPlaceholder: View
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
            pendingPhotoPath = savedInstanceState.getString(KEY_PENDING_PHOTO)
        } else if (argId != null) {
            // Düzenleme modu: mekanı PlaceLab'dan yükle
            placeId = UUID.fromString(argId)
            placeToEdit = PlaceLab.get(requireContext()).getPlace(placeId)?.also { place ->
                selectedLatLng = LatLng(place.latitude, place.longitude)
                eventDate = place.eventDate
                selectedCategory = place.category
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

        photoPreview = view.findViewById(R.id.photo_preview)
        photoPlaceholder = view.findViewById(R.id.photo_placeholder)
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

        view.findViewById<View>(R.id.photo_box).setOnClickListener { pickPhoto() }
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
        showCurrentPhoto()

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

    /** Yeni fotoğraf seçildiyse onu, seçilmediyse mekanın kayıtlı fotoğrafını gösterir. */
    private fun showCurrentPhoto() {
        val pending = pendingPhotoPath
        val savedPhoto = PlaceLab.get(requireContext()).getPlace(placeId)?.photo
        when {
            pending != null -> PhotoUtils.showPhotoFile(photoPreview, pending)
            savedPhoto != null -> PhotoUtils.showPhoto(photoPreview, savedPhoto, selectedCategory)
            else -> photoPreview.setImageDrawable(null)
        }
        // Fotoğraf yoksa ortadaki "Fotoğraf Ekle" yazısı görünsün
        photoPlaceholder.visibility = if (pending == null && savedPhoto == null) View.VISIBLE else View.GONE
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

    @Suppress("DEPRECATION")
    private fun pickPhoto() {
        // "Bana bir resim ver" diyoruz, galeri ya da dosya uygulaması açılıyor
        val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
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
            REQUEST_PHOTO -> {
                val uri = data.data ?: return
                // Önce geçici dosyaya kopyalıyoruz. Kullanıcı "Kaydet"e basmazsa eski fotoğraf bozulmasın.
                val tempFile = File(requireContext().cacheDir, "IMG_${placeId}_tmp.jpg")
                if (PhotoUtils.copyToFile(requireContext(), uri, tempFile)) {
                    pendingPhotoPath = tempFile.path
                    showCurrentPhoto()
                } else {
                    toast(R.string.photo_copy_failed)
                }
            }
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

        // Yeni fotoğraf seçildiyse küçültüp Base64 metnine çevir, seçilmediyse eski fotoğraf kalsın
        var photo = existing?.photo
        pendingPhotoPath?.let { tempPath ->
            photo = PhotoUtils.encodeToBase64(tempPath) ?: photo
            File(tempPath).delete()
        }

        val place = Place(
            id = placeId,
            name = name,
            category = category,
            description = descriptionField.text.toString().trim(),
            address = addressField.text.toString().trim(),
            openingHours = hoursField.text.toString().trim(),
            latitude = latLng.latitude,
            longitude = latLng.longitude,
            photo = photo,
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
        outState.putString(KEY_PENDING_PHOTO, pendingPhotoPath)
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
        private const val KEY_PENDING_PHOTO = "pending_photo"

        /** placeId null ise yeni mekan, değilse düzenleme. */
        fun newInstance(placeId: UUID?): AddPlaceFragment {
            val args = Bundle().apply {
                if (placeId != null) putString(ARG_PLACE_ID, placeId.toString())
            }
            return AddPlaceFragment().apply { arguments = args }
        }
    }
}
