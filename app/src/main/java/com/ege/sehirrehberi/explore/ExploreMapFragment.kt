package com.ege.sehirrehberi.explore

import android.annotation.SuppressLint
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioGroup
import android.widget.RatingBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.addplace.AddPlaceActivity
import com.ege.sehirrehberi.auth.AuthActivity
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.detail.PlaceDetailActivity
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.saved.SavedPlacesActivity
import com.ege.sehirrehberi.util.LocationHelper
import com.ege.sehirrehberi.util.setToolbarSubtitle
import com.ege.sehirrehberi.util.toast
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.util.UUID

/**
 * Keşfet ekranı: GPS konumu, mekan pinleri, arama, kategori filtresi ve alttaki bilgi kartı.
 *
 * OnMapReadyCallback bir interface (Hafta 7 - Lesson 3). Harita hazır olunca onMapReady çağrılır.
 */
class ExploreMapFragment : Fragment(), OnMapReadyCallback {

    private lateinit var searchField: EditText
    private lateinit var categoryGroup: RadioGroup
    private lateinit var placeCard: View
    private lateinit var cardName: TextView
    private lateinit var cardInfo: TextView
    private lateinit var cardRating: RatingBar
    private lateinit var cardRatingCount: TextView
    private lateinit var addPlaceButton: ImageButton

    private var map: GoogleMap? = null       // harita henüz hazır değilse null
    private var selectedPlaceId: UUID? = null // alttaki kartta gösterilen mekan
    private var savedCameraTarget: LatLng? = null
    private var savedCameraZoom: Float = LocationHelper.DEFAULT_ZOOM

    /*
     * Konum izni isteme. Slaytlarda yok; Android 6'dan beri konum izni çalışma anında kullanıcıya sorulmak zorunda.
     * Kullanıcı izin verirse haritada mavi nokta görünür ve kamera konuma gider.
     */
    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (results.values.any { it }) {
                enableMyLocation(moveCamera = true)
            } else {
                toast(R.string.location_permission_denied)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Hafta 6: Bu fragment toolbar'a menü ekliyor
        setHasOptionsMenu(true)

        // Hafta 2: Ekran döndüyse kaydettiğimiz bilgileri geri al
        if (savedInstanceState != null) {
            selectedPlaceId = savedInstanceState.getString(KEY_SELECTED_PLACE)?.let { UUID.fromString(it) }
            if (savedInstanceState.containsKey(KEY_CAMERA_LAT)) {
                savedCameraTarget = LatLng(
                    savedInstanceState.getDouble(KEY_CAMERA_LAT),
                    savedInstanceState.getDouble(KEY_CAMERA_LNG)
                )
                savedCameraZoom = savedInstanceState.getFloat(KEY_CAMERA_ZOOM)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_explore_map, container, false)

        searchField = view.findViewById(R.id.search_field)
        categoryGroup = view.findViewById(R.id.category_group)
        placeCard = view.findViewById(R.id.place_card)
        cardName = view.findViewById(R.id.card_name)
        cardInfo = view.findViewById(R.id.card_info)
        cardRating = view.findViewById(R.id.card_rating)
        cardRatingCount = view.findViewById(R.id.card_rating_count)
        addPlaceButton = view.findViewById(R.id.add_place_button)

        // Arama: her harf yazıldığında pinleri yeniden çiz.
        // Hafta 4: TextWatcher (CriminalIntent'te başlık alanı için kullanılmıştı)
        searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshMarkers()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Kategori filtresi değişince pinleri yeniden çiz
        categoryGroup.setOnCheckedChangeListener { _, _ -> refreshMarkers() }

        // + butonu: yeni mekan ekleme ekranı (Hafta 3: explicit intent)
        addPlaceButton.setOnClickListener {
            startActivity(AddPlaceActivity.newIntent(requireContext(), null))
        }

        // Alttaki karta basınca detay ekranı açılır
        placeCard.setOnClickListener {
            selectedPlaceId?.let { startActivity(PlaceDetailActivity.newIntent(requireContext(), it)) }
        }

        // Harita da bir fragment. Bu fragment'ın içine "child fragment" olarak ekliyoruz.
        // Hafta 4'teki FragmentManager mantığının aynısı: önce var mı bak, yoksa ekle.
        val mapFragment = childFragmentManager.findFragmentById(R.id.map_container) as SupportMapFragment?
            ?: SupportMapFragment.newInstance().also { newFragment ->
                childFragmentManager.beginTransaction()
                    .add(R.id.map_container, newFragment)
                    .commit()
            }
        mapFragment.getMapAsync(this)

        return view
    }

    /** Harita kullanıma hazır olduğunda çağrılır. */
    override fun onMapReady(googleMap: GoogleMap) {
        if (!isAdded) return    // harita hazır olana kadar kullanıcı ekrandan çıkmış olabilir
        map = googleMap
        googleMap.uiSettings.isZoomControlsEnabled = true

        // Pine basınca alttaki kartı göster. false döndürmek, haritanın kendi davranışı da
        // çalışsın demek (kamera pine kayar ve pinin üstünde isim balonu çıkar).
        googleMap.setOnMarkerClickListener { marker ->
            val placeId = marker.tag as? UUID
            if (placeId != null) showPlaceCard(placeId)
            false
        }
        // Haritanın boş bir yerine basınca kartı gizle
        googleMap.setOnMapClickListener { hidePlaceCard() }

        refreshMarkers()

        val restoredTarget = savedCameraTarget
        if (restoredTarget != null) {
            // Ekran döndürüldü: kamerayı kullanıcının bıraktığı yere koy
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(restoredTarget, savedCameraZoom))
            enableMyLocation(moveCamera = false)
        } else {
            // İlk açılış: önce İzmir'i göster, sonra konum izni varsa kullanıcının konumuna git
            googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(LocationHelper.DEFAULT_LOCATION, LocationHelper.DEFAULT_ZOOM)
            )
            if (LocationHelper.hasPermission(requireContext())) {
                enableMyLocation(moveCamera = true)
            } else {
                locationPermissionLauncher.launch(LocationHelper.PERMISSIONS)
            }
        }
    }

    /**
     * Haritada kullanıcının konumunu (mavi nokta) açar.
     * moveCamera true ise kamerayı GPS konumuna götürür.
     */
    @SuppressLint("MissingPermission") // hasPermission ile kontrol ediliyor
    private fun enableMyLocation(moveCamera: Boolean) {
        val googleMap = map ?: return
        if (!LocationHelper.hasPermission(requireContext())) return

        googleMap.isMyLocationEnabled = true
        if (moveCamera) {
            LocationHelper.getCurrentLocation(requireContext()) { latLng ->
                // Konum gelene kadar kullanıcı ekrandan çıkmış olabilir, kontrol et
                if (!isAdded || latLng == null) return@getCurrentLocation
                map?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, LocationHelper.DEFAULT_ZOOM))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Hafta 5: Reloading the list. Başka ekranda mekan eklenmiş, silinmiş ya da yorum yazılmış olabilir.
        refreshMarkers()
        selectedPlaceId?.let { showPlaceCard(it) }
        Session.currentUser?.let { setToolbarSubtitle(getString(R.string.hello_user, it.username)) }
    }

    /** Seçili kategori ve arama metnine göre pinleri baştan çizer. */
    private fun refreshMarkers() {
        val googleMap = map ?: return   // harita hazır değilse bir şey yapma
        googleMap.clear()

        val places = PlaceLab.get(requireContext()).getPlaces(selectedCategory(), searchField.text.toString())

        // Kartta gösterilen mekan filtreye takıldıysa kartı da gizle
        if (places.none { it.id == selectedPlaceId }) hidePlaceCard()

        for (place in places) {
            val marker = googleMap.addMarker(
                MarkerOptions()
                    .position(LatLng(place.latitude, place.longitude))
                    .title(place.name)
                    .snippet(place.category.label)
                    // Her kategoriye farklı renkte pin. Özel ikon için BitmapDescriptorFactory.fromResource(R.drawable.xxx)
                    .icon(BitmapDescriptorFactory.defaultMarker(place.category.markerHue))
            )
            // Pine mekanın id'sini iliştiriyoruz, tıklanınca hangi mekan olduğunu buradan anlıyoruz
            marker?.tag = place.id
        }
    }

    /** RadioGroup'ta seçili butona göre kategori. "Tümü" seçiliyse null. */
    private fun selectedCategory(): Category? = when (categoryGroup.checkedRadioButtonId) {
        R.id.filter_kafe -> Category.KAFE
        R.id.filter_calisma -> Category.CALISMA_ALANI
        R.id.filter_konser -> Category.KONSER
        R.id.filter_sergi -> Category.SERGI
        else -> null
    }

    private fun showPlaceCard(placeId: UUID) {
        val placeLab = PlaceLab.get(requireContext())
        val place = placeLab.getPlace(placeId)
        if (place == null) {        // mekan silinmiş olabilir
            hidePlaceCard()
            return
        }
        val (average, count) = placeLab.getRatingSummary(placeId)

        selectedPlaceId = placeId
        cardName.text = place.name
        cardInfo.text = getString(R.string.card_info_format, place.category.label, place.address)
        cardRating.rating = average
        cardRatingCount.text = getString(R.string.rating_count_format, count)
        placeCard.visibility = View.VISIBLE
    }

    private fun hidePlaceCard() {
        selectedPlaceId = null
        placeCard.visibility = View.GONE
    }

    // ===================== MENÜ (Hafta 6: Toolbar ve menüler) =====================

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.fragment_explore_map, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.menu_saved -> {
            startActivity(SavedPlacesActivity.newIntent(requireContext()))
            true
        }
        R.id.menu_logout -> {
            Session.currentUser = null
            startActivity(AuthActivity.newIntent(requireContext()))
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    // ===================== DÖNDÜRME (Hafta 2: onSaveInstanceState) =====================

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Arama metni ve seçili kategori id'li view'lar olduğu için otomatik saklanır.
        // Kart ve kamera konumunu biz saklıyoruz.
        selectedPlaceId?.let { outState.putString(KEY_SELECTED_PLACE, it.toString()) }
        map?.cameraPosition?.let {
            outState.putDouble(KEY_CAMERA_LAT, it.target.latitude)
            outState.putDouble(KEY_CAMERA_LNG, it.target.longitude)
            outState.putFloat(KEY_CAMERA_ZOOM, it.zoom)
        }
    }

    companion object {
        private const val KEY_SELECTED_PLACE = "selected_place"
        private const val KEY_CAMERA_LAT = "camera_lat"
        private const val KEY_CAMERA_LNG = "camera_lng"
        private const val KEY_CAMERA_ZOOM = "camera_zoom"
    }
}
