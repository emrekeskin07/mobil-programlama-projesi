package com.ege.sehirrehberi.addplace

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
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
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * Yeni mekan ekleme ve düzenleme ekranı.
 *
 * Konum iki yoldan seçilir: haritaya dokunmak ya da "Mevcut Konumumu Kullan".
 * Fotoğraf galeriden seçilir (Hafta 9: implicit intent + startActivityForResult,
 * CriminalIntent'te rehberden şüpheli seçmekle aynı yapı).
 */
class AddPlaceFragment : Fragment(), OnMapReadyCallback {

    private lateinit var placeId: UUID
    private var isEditMode = false

    // Ekran döndürülünce kaybolmaması gereken bilgiler (onSaveInstanceState'te saklanıyor)
    private var selectedLatLng: LatLng? = null
    private var eventDate: Long? = null
    private var savedPhotoPath: String? = null    // mekanın kayıtlı fotoğrafı (düzenleme modunda)
    private var pendingPhotoPath: String? = null  // yeni seçilen ama henüz kaydedilmemiş fotoğraf

    private var placeToEdit: Place? = null        // düzenleme modunda formu doldurmak için
    private var map: GoogleMap? = null
    private var selectionMarker: Marker? = null

    private lateinit var locationText: TextView
    private lateinit var useLocationButton: Button
    private lateinit var nameField: EditText
    private lateinit var categorySpinner: Spinner
    private lateinit var addressField: EditText
    private lateinit var hoursField: EditText
    private lateinit var descriptionField: EditText
    private lateinit var eventDateButton: Button
    private lateinit var photoView: ImageView
    private lateinit var pickPhotoButton: Button
    private lateinit var saveButton: Button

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
            savedPhotoPath = savedInstanceState.getString(KEY_SAVED_PHOTO)
            pendingPhotoPath = savedInstanceState.getString(KEY_PENDING_PHOTO)
        } else if (argId != null) {
            // Düzenleme modu: mekanı veritabanından yükle
            placeId = UUID.fromString(argId)
            placeToEdit = PlaceLab.get(requireContext()).getPlace(placeId)?.also { place ->
                selectedLatLng = LatLng(place.latitude, place.longitude)
                eventDate = place.eventDate
                savedPhotoPath = place.photoPath
            }
        } else {
            // Yeni mekan: id'yi baştan oluşturuyoruz, fotoğraf dosyasının adı bu id'den geliyor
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

        locationText = view.findViewById(R.id.location_text)
        useLocationButton = view.findViewById(R.id.use_location_button)
        nameField = view.findViewById(R.id.place_name_field)
        categorySpinner = view.findViewById(R.id.category_spinner)
        addressField = view.findViewById(R.id.address_field)
        hoursField = view.findViewById(R.id.hours_field)
        descriptionField = view.findViewById(R.id.description_field)
        eventDateButton = view.findViewById(R.id.event_date_button)
        photoView = view.findViewById(R.id.photo_preview)
        pickPhotoButton = view.findViewById(R.id.pick_photo_button)
        saveButton = view.findViewById(R.id.save_button)

        // Kategori listesi enum'dan geliyor. Yeni kategori eklenirse burası kendiliğinden güncellenir.
        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            Category.values().map { it.label }
        )
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = categoryAdapter
        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateEventDateButton()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Düzenleme modunda formu doldur. Ekran döndüyse doldurmuyoruz, çünkü kullanıcının
        // yazdıkları id'li view'lar sayesinde zaten geri yükleniyor.
        if (savedInstanceState == null) {
            placeToEdit?.let { place ->
                nameField.setText(place.name)
                categorySpinner.setSelection(place.category.ordinal)
                addressField.setText(place.address)
                hoursField.setText(place.openingHours)
                descriptionField.setText(place.description)
            }
        }

        useLocationButton.setOnClickListener {
            if (LocationHelper.hasPermission(requireContext())) {
                useCurrentLocation()
            } else {
                locationPermissionLauncher.launch(LocationHelper.PERMISSIONS)
            }
        }
        eventDateButton.setOnClickListener { showDatePicker() }
        pickPhotoButton.setOnClickListener { pickPhoto() }
        saveButton.setOnClickListener { savePlace() }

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
        PhotoUtils.showPhoto(photoView, pendingPhotoPath ?: savedPhotoPath)

        return view
    }

    override fun onMapReady(googleMap: GoogleMap) {
        if (!isAdded) return
        map = googleMap
        googleMap.uiSettings.isZoomControlsEnabled = true

        val start = selectedLatLng ?: LocationHelper.DEFAULT_LOCATION
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(start, 15f))
        selectedLatLng?.let { setSelectedLocation(it, moveCamera = false) }

        // Haritaya dokunulan nokta mekanın konumu olur
        googleMap.setOnMapClickListener { latLng -> setSelectedLocation(latLng, moveCamera = false) }
    }

    private fun setSelectedLocation(latLng: LatLng, moveCamera: Boolean) {
        selectedLatLng = latLng
        selectionMarker?.remove()
        selectionMarker = map?.addMarker(MarkerOptions().position(latLng))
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
        eventDateButton.visibility = if (selectedCategory().isEvent) View.VISIBLE else View.GONE
        val date = eventDate
        eventDateButton.text = if (date == null) {
            getString(R.string.event_date_button)
        } else {
            getString(R.string.event_date_format, DateFormat.getDateInstance(DateFormat.LONG).format(Date(date)))
        }
    }

    private fun selectedCategory(): Category = Category.values()[categorySpinner.selectedItemPosition.coerceAtLeast(0)]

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
                val tempFile = File(requireContext().filesDir, "IMG_${placeId}_tmp.jpg")
                if (PhotoUtils.copyToFile(requireContext(), uri, tempFile)) {
                    pendingPhotoPath = tempFile.path
                    PhotoUtils.showPhoto(photoView, pendingPhotoPath)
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
        val category = selectedCategory()

        // Basit kontroller
        if (name.isEmpty()) {
            nameField.error = getString(R.string.error_name_required)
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

        // Yeni fotoğraf seçildiyse geçici dosyayı asıl dosyanın yerine koy
        var photoPath = savedPhotoPath
        pendingPhotoPath?.let { tempPath ->
            val finalFile = placeLab.getPhotoFile(placeId)
            File(tempPath).copyTo(finalFile, overwrite = true)
            File(tempPath).delete()
            photoPath = finalFile.path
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
            photoPath = photoPath,
            eventDate = if (category.isEvent) eventDate else null,
            // Düzenlemede mekanın sahibi değişmesin
            ownerId = if (isEditMode) placeLab.getPlace(placeId)?.ownerId ?: user.id else user.id
        )

        if (isEditMode) {
            placeLab.updatePlace(place)
            toast(R.string.place_updated)
        } else {
            placeLab.addPlace(place)
            toast(R.string.place_added)
        }
        // Ekranı kapat, bir önceki ekran onResume'da listeyi/haritayı yenileyecek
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
        outState.putString(KEY_SAVED_PHOTO, savedPhotoPath)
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
        private const val KEY_SAVED_PHOTO = "saved_photo"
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
