package com.ege.sehirrehberi.explore

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.ege.sehirrehberi.R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider

/**
 * Keşfet ekranındaki filtre ikonuna basınca alttan açılan panel.
 * BottomSheetDialogFragment, DialogFragment'ın ekranın altından kayarak açılan hali.
 *
 * İçinde üç ayar var:
 *  - Slider: en fazla kaç km uzaktaki mekanlar gösterilsin
 *  - ChipGroup: en az kaç puanlı mekanlar gösterilsin (hepsi / 3+ / 4+)
 *  - MaterialSwitch: sadece şu an açık olanlar
 *
 * "Uygula"ya basınca seçilen filtreyi, yorum ve tarih diyaloglarındaki gibi hedef fragment'ın
 * (harita ekranı) onActivityResult fonksiyonuna gönderiyoruz.
 * Ekran döndürülünce Slider, Chip ve Switch'in id'leri olduğu için seçimleri kendileri saklıyor.
 */
class FilterSheetFragment : BottomSheetDialogFragment() {

    private lateinit var distanceLabel: TextView
    private lateinit var distanceSlider: Slider
    private lateinit var ratingGroup: ChipGroup
    private lateinit var openSwitch: MaterialSwitch

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.sheet_filter, container, false)
        distanceLabel = view.findViewById(R.id.distance_label)
        distanceSlider = view.findViewById(R.id.distance_slider)
        ratingGroup = view.findViewById(R.id.rating_group)
        openSwitch = view.findViewById(R.id.open_switch)

        // Panel ilk açıldığında şu an uygulanan filtreyi gösteriyoruz.
        // Ekran döndüyse view'lar zaten kendi değerlerini geri yüklediği için üzerine yazmıyoruz.
        if (savedInstanceState == null) {
            showFilter(filterFromBundle(requireArguments()))
        }
        updateDistanceLabel()

        // Slider kaydırıldıkça üstteki "5 km'ye kadar" yazısını güncelliyoruz
        distanceSlider.addOnChangeListener { _, _, _ -> updateDistanceLabel() }

        view.findViewById<MaterialButton>(R.id.filter_reset_button).setOnClickListener {
            showFilter(PlaceFilter())   // boş filtre = her şey varsayılan haline dönüyor
        }
        view.findViewById<MaterialButton>(R.id.filter_apply_button).setOnClickListener {
            sendResult(readFilter())
            dismiss()
        }
        return view
    }

    /** Verilen filtreyi panelin view'larına yansıtıyor. */
    private fun showFilter(filter: PlaceFilter) {
        distanceSlider.value = (filter.maxDistanceKm ?: MAX_DISTANCE).toFloat()
        ratingGroup.check(
            when {
                filter.minRating >= 4f -> R.id.rating_4
                filter.minRating >= 3f -> R.id.rating_3
                else -> R.id.rating_any
            }
        )
        openSwitch.isChecked = filter.onlyOpen
        updateDistanceLabel()
    }

    /** Paneldeki seçimlerden bir PlaceFilter nesnesi oluşturuyor. */
    private fun readFilter(): PlaceFilter {
        val distance = distanceSlider.value.toInt()
        return PlaceFilter(
            // Slider en sağdaysa "sınırsız" sayıyoruz
            maxDistanceKm = if (distance >= MAX_DISTANCE) null else distance,
            minRating = when (ratingGroup.checkedChipId) {
                R.id.rating_4 -> 4f
                R.id.rating_3 -> 3f
                else -> 0f
            },
            onlyOpen = openSwitch.isChecked
        )
    }

    private fun updateDistanceLabel() {
        val distance = distanceSlider.value.toInt()
        distanceLabel.text = if (distance >= MAX_DISTANCE) {
            getString(R.string.filter_distance_any)
        } else {
            getString(R.string.filter_distance_format, distance)
        }
    }

    /** Seçilen filtreyi bir Intent'e koyup harita ekranına (hedef fragment) gönderiyor. */
    @Suppress("DEPRECATION")
    private fun sendResult(filter: PlaceFilter) {
        val target = targetFragment ?: return
        val intent = Intent().putExtras(filterToBundle(filter))
        target.onActivityResult(targetRequestCode, Activity.RESULT_OK, intent)
    }

    companion object {
        private const val MAX_DISTANCE = 20   // slider'ın en sağı, km
        private const val KEY_MAX_DISTANCE = "max_distance"
        private const val KEY_MIN_RATING = "min_rating"
        private const val KEY_ONLY_OPEN = "only_open"

        /** Paneli oluştururken şu anki filtreyi argüman olarak veriyoruz. */
        fun newInstance(current: PlaceFilter): FilterSheetFragment =
            FilterSheetFragment().apply { arguments = filterToBundle(current) }

        /**
         * Filtreyi Bundle'a çeviriyor. Bunu üç yerde kullanıyoruz: panelin argümanında, panelin sonucunda
         * ve harita ekranının onSaveInstanceState'inde.
         */
        fun filterToBundle(filter: PlaceFilter): Bundle = Bundle().apply {
            // Bundle'a null bir Int koyamıyoruz, o yüzden "sınırsız"ı -1 olarak saklıyoruz
            putInt(KEY_MAX_DISTANCE, filter.maxDistanceKm ?: -1)
            putFloat(KEY_MIN_RATING, filter.minRating)
            putBoolean(KEY_ONLY_OPEN, filter.onlyOpen)
        }

        /** Bundle'dan filtreyi geri oluşturuyor. -1 gelirse tekrar null'a (sınırsız) çeviriyoruz. */
        fun filterFromBundle(bundle: Bundle): PlaceFilter = PlaceFilter(
            maxDistanceKm = bundle.getInt(KEY_MAX_DISTANCE, -1).takeIf { it > 0 },
            minRating = bundle.getFloat(KEY_MIN_RATING, 0f),
            onlyOpen = bundle.getBoolean(KEY_ONLY_OPEN, false)
        )
    }
}
