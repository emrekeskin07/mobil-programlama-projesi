package com.ege.sehirrehberi.explore

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.addplace.AddPlaceActivity
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.detail.PlaceDetailActivity
import com.ege.sehirrehberi.model.Category
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.saved.PlaceAdapter
import com.ege.sehirrehberi.util.LocationHelper
import com.ege.sehirrehberi.util.MarkerIcons
import com.ege.sehirrehberi.util.PhotoUtils
import com.ege.sehirrehberi.util.openDirections
import com.ege.sehirrehberi.util.toast
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import java.util.UUID

// Keşfet ekranı: GPS konumu, mekan pinleri, arama, kategori çipleri, filtre paneli ve alttaki kayar kart.
// Fragment OnMapReadyCallback interface'ini uyguluyor. Harita yüklenip kullanıma hazır olunca
// Google Maps bizim onMapReady fonksiyonumuzu çağırıyor, pinleri falan orada çiziyoruz.
class ExploreMapFragment : Fragment(), OnMapReadyCallback {

    // Üst kısım
    private lateinit var topBar: View
    private lateinit var searchField: EditText
    private lateinit var filterButton: ImageButton
    private lateinit var categoryGroup: ChipGroup

    // Sağ alttaki butonlar
    private lateinit var fabColumn: View
    private lateinit var myLocationButton: FloatingActionButton
    private lateinit var addPlaceButton: FloatingActionButton

    // Alttaki kayar kart (BottomSheet)
    private lateinit var placeSheet: View
    private lateinit var sheetBehavior: BottomSheetBehavior<View>

    // Liste görünümü (harita yerine mekanları liste halinde gösterir)
    private lateinit var viewToggleButton: ImageButton
    private lateinit var listContainer: View
    private lateinit var exploreList: RecyclerView
    private lateinit var listEmptyText: TextView
    private var listAdapter: PlaceAdapter? = null
    private var isListMode = false

    // Kategori ikonlu pinler (ilk kullanıldığında oluşturuluyor)
    private val markerIcons by lazy { MarkerIcons(requireContext()) }

    // Yatay ekran düzeni için (bkz. applyLandscapeLayout)
    private var isLandscape = false
    private var landscapePanelWidth = 0
    private lateinit var cardName: TextView
    private lateinit var cardRatingValue: TextView
    private lateinit var cardRating: RatingBar
    private lateinit var cardRatingCount: TextView
    private lateinit var cardInfo: TextView
    private lateinit var cardOpenStatus: TextView
    private lateinit var cardPhoto: ImageView
    private lateinit var cardDescription: TextView
    private lateinit var cardAddress: TextView
    private lateinit var cardHours: TextView
    private lateinit var sheetDetails: View

    private var map: GoogleMap? = null           // harita henüz hazır değilse null
    private var selectedPlaceId: UUID? = null    // alttaki kartta gösterilen mekan
    private var filter = PlaceFilter()           // filtre panelinde seçilenler
    private var savedCameraTarget: LatLng? = null
    private var savedCameraZoom: Float = LocationHelper.DEFAULT_ZOOM

    // Konum izni isteme. Android 6'dan beri konum izni sadece manifeste yazmakla olmuyor,
    // uygulama çalışırken kullanıcıya ayrıca sorulması gerekiyor.
    // Kullanıcı izin verirse haritada mavi nokta görünür ve kamera konuma gider.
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
        // Ekran döndüyse onSaveInstanceState'te kaydettiğimiz bilgileri geri alıyoruz
        if (savedInstanceState != null) {
            selectedPlaceId = savedInstanceState.getString(KEY_SELECTED_PLACE)?.let { UUID.fromString(it) }
            filter = FilterSheetFragment.filterFromBundle(savedInstanceState)
            isListMode = savedInstanceState.getBoolean(KEY_LIST_MODE)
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

        topBar = view.findViewById(R.id.top_bar)
        searchField = view.findViewById(R.id.search_field)
        filterButton = view.findViewById(R.id.filter_button)
        categoryGroup = view.findViewById(R.id.category_group)
        fabColumn = view.findViewById(R.id.fab_column)
        myLocationButton = view.findViewById(R.id.my_location_button)
        addPlaceButton = view.findViewById(R.id.add_place_button)
        placeSheet = view.findViewById(R.id.place_sheet)
        cardName = view.findViewById(R.id.card_name)
        cardRatingValue = view.findViewById(R.id.card_rating_value)
        cardRating = view.findViewById(R.id.card_rating)
        cardRatingCount = view.findViewById(R.id.card_rating_count)
        cardInfo = view.findViewById(R.id.card_info)
        cardOpenStatus = view.findViewById(R.id.card_open_status)
        cardPhoto = view.findViewById(R.id.card_photo)
        cardDescription = view.findViewById(R.id.card_description)
        cardAddress = view.findViewById(R.id.card_address)
        cardHours = view.findViewById(R.id.card_hours)
        sheetDetails = view.findViewById(R.id.sheet_details)
        viewToggleButton = view.findViewById(R.id.view_toggle_button)
        listContainer = view.findViewById(R.id.list_container)
        exploreList = view.findViewById(R.id.explore_list)
        listEmptyText = view.findViewById(R.id.explore_list_empty)

        // Yatay ekranda öğeleri yeniden yerleştir (bkz. applyLandscapeLayout)
        isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (isLandscape) applyLandscapeLayout()

        // Arama: TextWatcher ile her harf yazıldığında pinleri yeniden çiziyoruz,
        // böylece kullanıcı yazdıkça sonuçlar anında değişiyor.
        searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val places = refreshMarkers()
                // Bir şey yazıldıysa kamerayı bulunan mekanlara götür
                if (!s.isNullOrBlank()) focusCamera(places)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        // Klavyedeki "Ara" tuşu: klavyeyi kapat, tek sonuç varsa kartını aç
        searchField.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            val imm = requireContext().getSystemService(InputMethodManager::class.java)
            imm.hideSoftInputFromWindow(searchField.windowToken, 0)
            searchField.clearFocus()
            val places = currentPlaces()
            if (places.size == 1) showPlaceCard(places.first().id)
            focusCamera(places)
            true
        }

        // Kategori çipi değişince pinleri yeniden çiz
        categoryGroup.setOnCheckedStateChangeListener { _, _ -> refreshMarkers() }

        filterButton.setOnClickListener { showFilterSheet() }
        updateFilterButton()

        // + butonu: explicit intent ile yeni mekan ekleme ekranını açıyor
        addPlaceButton.setOnClickListener {
            startActivity(AddPlaceActivity.newIntent(requireContext(), null))
        }

        // Konumum butonu: izin yoksa izin iste, telefonun konumu kapalıysa uyar, ikisi de tamamsa konuma git
        myLocationButton.setOnClickListener { button ->
            if (!LocationHelper.hasPermission(requireContext())) {
                locationPermissionLauncher.launch(LocationHelper.PERMISSIONS)
            } else if (!LocationHelper.isLocationOn(requireContext())) {
                // İzin var ama telefonun konumu (GPS) kapalı. Kullanıcıya haber veriyoruz,
                // "Aç" butonu örtülü intent ile telefonun konum ayarları ekranını açıyor.
                Snackbar.make(button, R.string.location_off, Snackbar.LENGTH_LONG)
                    .setAction(R.string.location_turn_on) {
                        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                    .show()
            } else {
                enableMyLocation(moveCamera = true, fromButton = true)
            }
        }

        setUpPlaceSheet(view)
        setUpList()

        // Harita da bir fragment. Bu fragment'ın içine "child fragment" olarak ekliyoruz.
        // Önce zaten eklenmiş mi diye bakıyoruz (ekran dönünce tekrar eklenmesin), yoksa ekliyoruz.
        val mapFragment = childFragmentManager.findFragmentById(R.id.map_container) as SupportMapFragment?
            ?: SupportMapFragment.newInstance().also { newFragment ->
                childFragmentManager.beginTransaction()
                    .add(R.id.map_container, newFragment)
                    .commit()
            }
        mapFragment.getMapAsync(this)

        return view
    }

    // Alttaki kart: BottomSheetBehavior ile alttan çıkan, yukarı çekilince büyüyen,
    // aşağı çekilince kapanan kart. Kart hareket ettikçe sağdaki butonları da onunla birlikte kaydırıyoruz.
    private fun setUpPlaceSheet(view: View) {
        sheetBehavior = BottomSheetBehavior.from(placeSheet)
        sheetBehavior.isHideable = true
        sheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
        // Yatayda yarı açık (peek) durum yok: kart ya tam açık ya kapalı
        if (isLandscape) sheetBehavior.skipCollapsed = true

        sheetBehavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                // Kullanıcı kartı aşağı çekip kapattıysa seçimi de kaldır
                if (newState == BottomSheetBehavior.STATE_HIDDEN) selectedPlaceId = null
                updateOverlayPositions()
                updateSheetDetails()
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                updateOverlayPositions()
                updateSheetDetails(slideOffset)
            }
        })

        // Karta ya da "Detaylar" butonuna basınca detay ekranı açılır
        val openDetail = View.OnClickListener {
            selectedPlaceId?.let { startActivity(PlaceDetailActivity.newIntent(requireContext(), it)) }
        }
        view.findViewById<View>(R.id.sheet_summary).setOnClickListener(openDetail)
        view.findViewById<MaterialButton>(R.id.card_details_button).setOnClickListener(openDetail)

        // "Yol Tarifi Al": Google Maps'i açar (örtülü intent, bkz. MapsIntents.kt)
        view.findViewById<MaterialButton>(R.id.card_directions_button).setOnClickListener {
            val place = selectedPlaceId?.let { PlaceLab.get(requireContext()).getPlace(it) }
            place?.let { openDirections(it) }
        }

        // Görünüm yerleşince butonların ve haritanın kenar boşluklarını ayarla
        view.post { if (isAdded) updateOverlayPositions() }

        // Buton satırının yeri değişince kapalı kart yüksekliğini yeniden hesapla. Değeri layout sırasında
        // değiştirmemek için post ile hemen sonrasına bırakıyoruz.
        view.findViewById<View>(R.id.card_button_row).addOnLayoutChangeListener { row, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (top != oldTop || bottom != oldBottom) row.post { updatePeekHeight() }
        }
    }

    // Kartın alt kısmındaki ek bilgilerin (açıklama, adres, saat) saydamlığı.
    // slideOffset: kart kapalıyken (peek) 0, tamamen açıkken 1. Yazılar kart yukarı çekildikçe belirginleşir,
    // kapalıyken hiç görünmez (önceden açıklamanın ilk satırı kartın altından ucundan görünüyordu).
    // Yatayda kart hep tam açık olduğu için yazılar hep görünür.
    private fun updateSheetDetails(slideOffset: Float? = null) {
        sheetDetails.alpha = when {
            isLandscape -> 1f
            slideOffset != null -> slideOffset.coerceIn(0f, 1f)
            sheetBehavior.state == BottomSheetBehavior.STATE_EXPANDED -> 1f
            else -> 0f
        }
    }

    // Kapalı (peek) kartın yüksekliğini içeriğe göre ayarlar: butonların altında 24dp boşluk kalsın.
    // Sabit bir değer verince uzun isimli (iki satır) mekanlarda ya da telefonun yazı boyutu büyütülünce
    // butonlar alt menünün arkasına giriyordu.
    // Ölçüler ancak görünüm yerleştikten (layout) sonra doğru olduğu için bu fonksiyon buton satırının
    // OnLayoutChangeListener'ından çağrılıyor (bkz. setUpPlaceSheet): satırın yeri her değiştiğinde
    // (başka mekan, iki satırlık isim, yazı boyutu) yeniden hesaplanıyor.
    private fun updatePeekHeight() {
        if (isLandscape || !isAdded) return     // yatayda kapalı durum yok (skipCollapsed)
        val buttonRow = placeSheet.findViewById<View>(R.id.card_button_row)
        // Satırın kartın üstüne göre alt kenarı (iç içe görünümlerin top değerlerini topluyoruz)
        var bottom = buttonRow.bottom
        var parent = buttonRow.parent as? View
        while (parent != null && parent !== placeSheet) {
            bottom += parent.top
            parent = parent.parent as? View
        }
        val peek = bottom + (24 * resources.displayMetrics.density).toInt()
        if (sheetBehavior.peekHeight != peek) {
            sheetBehavior.peekHeight = peek
            updateOverlayPositions()
        }
    }

    // Liste görünümü: RecyclerView + Kaydedilenler/Profil'deki ortak PlaceAdapter (Mode.BROWSE).
    // Haritayla aynı arama, kategori ve filtreler uygulanıyor; satıra basınca detay ekranı açılıyor.
    private fun setUpList() {
        exploreList.layoutManager = LinearLayoutManager(requireContext())

        // Liste arama çubuğunun altında kalmasın (çubuğun boyu yerleşince belli oluyor):
        //  - Dikeyde: liste arama çubuğu + çiplerin altından başlar
        //  - Yatayda: arama ve çipler solda dar bir sütun olduğu için liste onların sağına, tam boy yerleşir
        val gap = (8 * resources.displayMetrics.density).toInt()
        topBar.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            val (startPadding, topPadding) =
                if (isLandscape) Pair(right - left + gap, gap) else Pair(exploreList.paddingEnd, bottom - top + gap)
            if (exploreList.paddingStart != startPadding || exploreList.paddingTop != topPadding) {
                exploreList.setPaddingRelative(startPadding, topPadding, exploreList.paddingEnd, exploreList.paddingBottom)
            }
        }

        viewToggleButton.setOnClickListener {
            isListMode = !isListMode
            applyViewMode()
        }
        applyViewMode()
    }

    // Seçili görünüme (harita / liste) göre ekranı düzenler.
    private fun applyViewMode() {
        listContainer.visibility = if (isListMode) View.VISIBLE else View.GONE
        // Listede "konumum" butonunun anlamı yok; + butonu iki görünümde de kalıyor
        myLocationButton.visibility = if (isListMode) View.GONE else View.VISIBLE
        if (isListMode) hidePlaceCard()

        // Buton, geçilecek görünümün ikonunu gösteriyor
        viewToggleButton.setImageResource(if (isListMode) R.drawable.ic_map else R.drawable.ic_list)
        viewToggleButton.contentDescription = getString(
            if (isListMode) R.string.show_map_description else R.string.show_list_description
        )
    }

    // Listeyi verilen mekanlarla günceller. Konum biliniyorsa en yakın mekan en üstte.
    private fun updateList(places: List<Place>) {
        val sorted = places.sortedBy { LocationHelper.distanceTo(it) ?: Float.MAX_VALUE }
        val adapter = listAdapter
        if (adapter == null) {
            listAdapter = PlaceAdapter(sorted, PlaceAdapter.Mode.BROWSE, object : PlaceAdapter.Listener {
                override fun onPlaceClicked(place: Place) {
                    startActivity(PlaceDetailActivity.newIntent(requireContext(), place.id))
                }
            })
            exploreList.adapter = listAdapter
        } else {
            adapter.places = sorted
            adapter.notifyDataSetChanged()   // liste küçük, hepsini yeniden çizmek sorun değil
        }
        listEmptyText.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
    }

    // Yatay ekranda yükseklik çok az olduğu için dikey düzen sığmıyor
    // (alttaki kart ekranı kaplıyor, butonlar arama çubuğuna biniyor).
    // Ayrı bir layout-land dosyası yazmak yerine aynı görünümleri kodda yeniden yerleştiriyoruz:
    //  - Arama çubuğu: sol üstte dar (en fazla 360dp)
    //  - Kategori çipleri: arama çubuğunun altında, kaydırmadan hepsi görünsün diye 2 sıraya sarılıyor
    //  - Mekan kartı: sağ tarafta panel, tam açılınca ekranın üstüne kadar çıkabilir
    //  - Konumum ve + butonları: sağ altta; kart açılınca kartın soluna kayıyor (updateOverlayPositions)
    private fun applyLandscapeLayout() {
        val density = resources.displayMetrics.density
        val screenWidthPx = (resources.configuration.screenWidthDp * density).toInt()
        // Kart en fazla 360dp, küçük ekranlarda ekranın yarısı
        landscapePanelWidth = minOf((360 * density).toInt(), screenWidthPx / 2)

        topBar.layoutParams = (topBar.layoutParams as CoordinatorLayout.LayoutParams).apply {
            width = landscapePanelWidth
            gravity = Gravity.TOP or Gravity.START
        }

        // Çipler dikeyde tek satır ve yatay kaydırmalı (HorizontalScrollView içinde).
        // Kaydırma alanının içinde satır sarmak mümkün olmadığı için ChipGroup'u oradan çıkarıp
        // doğrudan arama çubuğunun altına koyuyoruz ve birden fazla satıra izin veriyoruz.
        val chipScroll = categoryGroup.parent as ViewGroup
        val padding = (16 * density).toInt()
        chipScroll.removeView(categoryGroup)
        val topBarGroup = topBar as ViewGroup
        val index = topBarGroup.indexOfChild(chipScroll)
        topBarGroup.removeView(chipScroll)
        categoryGroup.isSingleLine = false
        categoryGroup.chipSpacingVertical = 0     // iki sıra arası fazla açılmasın
        categoryGroup.setPadding(padding, 0, padding, 0)
        topBarGroup.addView(
            categoryGroup, index,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        placeSheet.layoutParams = (placeSheet.layoutParams as CoordinatorLayout.LayoutParams).apply {
            width = landscapePanelWidth
            gravity = Gravity.BOTTOM or Gravity.END
        }
    }

    // Kart ne kadar açıksa sağ alttaki butonları o kadar yukarı kaydırır.
    // Haritaya da kenar boşluğu (padding) veriyoruz ki Google logosu ve pinler kartın altında kalmasın.
    private fun updateOverlayPositions() {
        if (isLandscape) {
            // Yatayda kart sağda açılıyor. Kart açıkken (bir mekan seçiliyken) sağ alttaki butonlar
            // kartın soluna kayıyor, haritaya da sağdan kart genişliği kadar boşluk veriliyor
            // (pin kartın altında kalmasın, boş alanın ortasına gelsin).
            val rightPadding = if (selectedPlaceId != null) landscapePanelWidth else 0
            fabColumn.translationY = 0f
            fabColumn.translationX = -rightPadding.toFloat()
            map?.setPadding(0, topBar.height, rightPadding, 0)
            return
        }
        val parentHeight = (placeSheet.parent as View).height
        val visibleSheetHeight = (parentHeight - placeSheet.top).coerceIn(0, parentHeight)
        fabColumn.translationY = -visibleSheetHeight.toFloat()
        map?.setPadding(0, topBar.height, 0, visibleSheetHeight)
    }

    // Harita kullanıma hazır olduğunda çağrılır.
    override fun onMapReady(googleMap: GoogleMap) {
        if (!isAdded) return    // harita hazır olana kadar kullanıcı ekrandan çıkmış olabilir
        map = googleMap
        // Kendi "konumum" butonumuz var, haritanın kendi butonlarını kapatıyoruz
        googleMap.uiSettings.isMyLocationButtonEnabled = false
        googleMap.uiSettings.isMapToolbarEnabled = false
        // Karanlık temadaysak haritayı da koyu stile çeviriyoruz, yoksa ekranın ortasında bembeyaz harita kalıyor
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (isNight) {
            googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_night))
        }
        updateOverlayPositions()

        // Pine basınca alttaki kartı göster ve kamerayı pine kaydır
        googleMap.setOnMarkerClickListener { marker ->
            val placeId = marker.tag as? UUID
            if (placeId != null) {
                showPlaceCard(placeId)
                googleMap.animateCamera(CameraUpdateFactory.newLatLng(marker.position))
            }
            true    // true: haritanın kendi isim balonunu açma, kartı biz gösteriyoruz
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
        selectedPlaceId?.let { showPlaceCard(it) }
    }

    // Haritada kullanıcının konumunu (mavi nokta) açar ve konumu bulur.
    // moveCamera true ise kamerayı GPS konumuna götürür.
    // fromButton true ise (Konumum butonuna basıldıysa) konum bulunamayınca kullanıcıya uyarı gösterir.
    @SuppressLint("MissingPermission") // hasPermission ile kontrol ediliyor
    private fun enableMyLocation(moveCamera: Boolean, fromButton: Boolean = false) {
        val googleMap = map ?: return
        if (!LocationHelper.hasPermission(requireContext())) return

        googleMap.isMyLocationEnabled = true
        LocationHelper.getCurrentLocation(requireContext()) { latLng ->
            // Konum gelene kadar kullanıcı ekrandan çıkmış olabilir, kontrol et
            if (!isAdded) return@getCurrentLocation
            if (latLng == null) {
                // Konum bulunamadı (sinyal yok). Sadece kullanıcı Konumum butonuna bastıysa haber veriyoruz,
                // uygulama açılırken her seferinde uyarı çıkmasın.
                if (fromButton) toast(R.string.location_not_found)
                return@getCurrentLocation
            }
            if (moveCamera) {
                map?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, LocationHelper.DEFAULT_ZOOM))
            }
            // Konum artık biliniyor: mesafe filtresi ve karttaki "350 m" yazısı güncellensin
            refreshMarkers()
            selectedPlaceId?.let { showPlaceCard(it) }
        }
    }

    // Firestore'dan yeni veri gelince (bu telefonda ya da başka bir telefonda mekan/yorum eklenince)
    // pinleri ve kartı yenile. Ekran görünürken dinliyoruz, ekrandan çıkınca dinlemeyi bırakıyoruz.
    private val dataListener = PlaceLab.Listener {
        refreshMarkers()
        selectedPlaceId?.let { showPlaceCard(it) }
    }

    override fun onStart() {
        super.onStart()
        PlaceLab.get(requireContext()).addListener(dataListener)
    }

    override fun onStop() {
        super.onStop()
        PlaceLab.get(requireContext()).removeListener(dataListener)
    }

    override fun onResume() {
        super.onResume()
        // Ekrana geri dönülünce pinleri yeniliyoruz, çünkü başka ekranda mekan eklenmiş,
        // silinmiş ya da yorum yazılmış olabilir.
        refreshMarkers()
        selectedPlaceId?.let { showPlaceCard(it) }
    }

    // Seçili kategori, arama metni ve filtrelere uyan mekanlar.
    private fun currentPlaces(): List<Place> {
        val placeLab = PlaceLab.get(requireContext())
        return placeLab.getPlaces(selectedCategory(), searchField.text.toString())
            .filter { filter.matches(it, placeLab.getRatingSummary(it.id).first) }
    }

    // Kamerayı mekanlara götürür: tek mekan varsa ona yakınlaşır,
    // birden fazlaysa hepsini ekrana sığdırır (LatLngBounds). Liste boşsa kamera yerinde kalır.
    private fun focusCamera(places: List<Place>) {
        val googleMap = map ?: return
        when (places.size) {
            0 -> return
            1 -> {
                val place = places.first()
                googleMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(place.latitude, place.longitude), PLACE_ZOOM)
                )
            }
            else -> {
                val bounds = LatLngBounds.builder()
                places.forEach { bounds.include(LatLng(it.latitude, it.longitude)) }
                val padding = (64 * resources.displayMetrics.density).toInt()   // kenarlarda 64dp boşluk
                googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), padding))
            }
        }
    }

    // Seçili kategori, arama metni ve filtrelere göre listeyi günceller ve pinleri baştan çizer.
    // Gösterilen mekanları döndürür (arama kamerayı bunlara götürmek için kullanıyor).
    private fun refreshMarkers(): List<Place> {
        val places = currentPlaces()
        updateList(places)

        val googleMap = map ?: return places   // harita hazır değilse pinleri sonra çizeriz (onMapReady)
        googleMap.clear()

        // Kartta gösterilen mekan filtreye takıldıysa kartı da gizle
        if (selectedPlaceId != null && places.none { it.id == selectedPlaceId }) hidePlaceCard()

        for (place in places) {
            val marker = googleMap.addMarker(
                MarkerOptions()
                    .position(LatLng(place.latitude, place.longitude))
                    .title(place.name)
                    // Her kategoriye kendi renginde ve ikonunda pin (bkz. MarkerIcons.kt)
                    .icon(markerIcons.forCategory(place.category))
            )
            // Pine mekanın id'sini iliştiriyoruz, tıklanınca hangi mekan olduğunu buradan anlıyoruz
            marker?.tag = place.id
        }
        return places
    }

    // Seçili çipe göre kategori. "Tümü" seçiliyse null.
    private fun selectedCategory(): Category? = when (categoryGroup.checkedChipId) {
        R.id.filter_kafe -> Category.KAFE
        R.id.filter_calisma -> Category.CALISMA_ALANI
        R.id.filter_konser -> Category.KONSER
        R.id.filter_sergi -> Category.SERGI
        else -> null
    }

    // Alttaki kartı seçilen mekanın bilgileriyle doldurur ve açar.
    private fun showPlaceCard(placeId: UUID) {
        val placeLab = PlaceLab.get(requireContext())
        val place = placeLab.getPlace(placeId)
        if (place == null) {        // mekan silinmiş olabilir
            if (placeLab.isLoaded) hidePlaceCard()
            return
        }
        val (average, count) = placeLab.getRatingSummary(placeId)

        selectedPlaceId = placeId
        cardName.text = place.name
        if (count == 0) {
            // Hiç yorum yoksa "0.0" ve boş yıldızlar yerine "Henüz puan yok"
            cardRatingValue.text = getString(R.string.no_rating)
            cardRating.visibility = View.GONE
            cardRatingCount.visibility = View.GONE
        } else {
            cardRatingValue.text = getString(R.string.rating_value_format, average)
            cardRating.rating = average
            cardRatingCount.text = getString(R.string.rating_count_format, count)
            cardRating.visibility = View.VISIBLE
            cardRatingCount.visibility = View.VISIBLE
        }

        // "Kafe · 350 m" (konum bilinmiyorsa "Kafe · adres")
        val distance = LocationHelper.formatDistance(requireContext(), place)
        cardInfo.text = getString(R.string.card_info_format, place.category.label, distance ?: place.address)

        // Açık / kapalı (saat biçimi tanınmazsa gizli)
        when (place.isOpenNow()) {
            true -> showOpenStatus(R.string.open_now, R.color.open_status)
            false -> showOpenStatus(R.string.closed_now, R.color.error)
            null -> cardOpenStatus.visibility = View.GONE
        }

        PhotoUtils.showPhoto(cardPhoto, place.photo, place.category)
        cardDescription.text = place.description
        cardAddress.text = place.address
        cardHours.text = place.openingHours.ifBlank { getString(R.string.hours_unknown) }

        if (isLandscape) {
            // Yatayda kart yan panel: doğrudan tam açılır (içerik sığmazsa kaydırılır)
            sheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
            updateOverlayPositions()    // pin, kartın solundaki boş alanda ortalansın
        } else if (sheetBehavior.state != BottomSheetBehavior.STATE_EXPANDED) {
            // Kart kapalıysa ya da kapanma animasyonunun ortasındaysa (SETTLING) yarı açık hale getir.
            // Sadece HIDDEN'a baksaydık, kart kapanırken başka mekan seçilince kart açılmıyordu.
            sheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        }
        updateSheetDetails()
    }

    private fun showOpenStatus(textRes: Int, colorRes: Int) {
        cardOpenStatus.setText(textRes)
        cardOpenStatus.setTextColor(ContextCompat.getColor(requireContext(), colorRes))
        cardOpenStatus.visibility = View.VISIBLE
    }

    private fun hidePlaceCard() {
        selectedPlaceId = null
        sheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
    }

    // Filtre paneli (BottomSheetDialogFragment)

    @Suppress("DEPRECATION")
    private fun showFilterSheet() {
        val sheet = FilterSheetFragment.newInstance(filter)
        // Panel seçilen filtreleri geri göndersin diye bu fragment'ı hedef (target) olarak veriyoruz
        sheet.setTargetFragment(this, REQUEST_FILTER)
        sheet.show(parentFragmentManager, DIALOG_FILTER)
    }

    // Filtre ikonu, filtre seçiliyse ana renkte görünür.
    private fun updateFilterButton() {
        val colorRes = if (filter.isActive) R.color.primary else R.color.on_surface_variant
        filterButton.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), colorRes))
    }

    // Filtre paneli "Uygula"ya basılınca seçilen filtreleri buraya gönderiyor.
    // Android Studio bu fonksiyonun üstünü çiziyor (deprecated), ama hâlâ çalışıyor.
    @Deprecated("Filtre panelinden dönen sonucu alıyor")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || data == null) return
        if (requestCode == REQUEST_FILTER) {
            filter = FilterSheetFragment.filterFromBundle(data.extras ?: Bundle())
            if (filter.maxDistanceKm != null && LocationHelper.lastLocation == null) {
                toast(R.string.filter_needs_location)
            }
            updateFilterButton()
            refreshMarkers()
        }
    }

    // Ekran dönünce durumu kaydetme (onSaveInstanceState)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Arama metni ve seçili çip id'li view'lar olduğu için otomatik saklanır.
        // Kart, filtre ve kamera konumunu biz saklıyoruz.
        selectedPlaceId?.let { outState.putString(KEY_SELECTED_PLACE, it.toString()) }
        outState.putBoolean(KEY_LIST_MODE, isListMode)
        outState.putAll(FilterSheetFragment.filterToBundle(filter))
        map?.cameraPosition?.let {
            outState.putDouble(KEY_CAMERA_LAT, it.target.latitude)
            outState.putDouble(KEY_CAMERA_LNG, it.target.longitude)
            outState.putFloat(KEY_CAMERA_ZOOM, it.zoom)
        }
    }

    companion object {
        private const val KEY_SELECTED_PLACE = "selected_place"
        private const val KEY_LIST_MODE = "list_mode"
        private const val KEY_CAMERA_LAT = "camera_lat"
        private const val KEY_CAMERA_LNG = "camera_lng"
        private const val KEY_CAMERA_ZOOM = "camera_zoom"
        private const val DIALOG_FILTER = "DialogFilter"
        private const val PLACE_ZOOM = 16f      // aramada tek mekan bulununca sokak düzeyinde yakınlaş
        private const val REQUEST_FILTER = 0
    }
}
