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
 * Alttan açılan filtre paneli. BottomSheetDialogFragment, DialogFragment'ın (Hafta 6) alttan kayan hali.
 * Widget'lar: Slider (mesafe), ChipGroup (en az puan), MaterialSwitch (sadece açık olanlar).
 *
 * Sonucu, yorum ve tarih diyaloglarındaki gibi hedef fragment'ın onActivityResult'una gönderiyoruz.
 * Ekran döndürülünce Slider, Chip ve Switch id'li oldukları için seçimleri kendileri saklar.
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

        // İlk açılışta mevcut filtreyi göster (döndürmede view'lar kendi değerlerini geri yükler)
        if (savedInstanceState == null) {
            showFilter(filterFromBundle(requireArguments()))
        }
        updateDistanceLabel()

        distanceSlider.addOnChangeListener { _, _, _ -> updateDistanceLabel() }

        view.findViewById<MaterialButton>(R.id.filter_reset_button).setOnClickListener {
            showFilter(PlaceFilter())
        }
        view.findViewById<MaterialButton>(R.id.filter_apply_button).setOnClickListener {
            sendResult(readFilter())
            dismiss()
        }
        return view
    }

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

    private fun readFilter(): PlaceFilter {
        val distance = distanceSlider.value.toInt()
        return PlaceFilter(
            maxDistanceKm = if (distance >= MAX_DISTANCE) null else distance,   // en sağ = sınırsız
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

    /** Hafta 6: Sonucu hedef fragment'a (harita ekranı) bir Intent içinde gönder. */
    @Suppress("DEPRECATION")
    private fun sendResult(filter: PlaceFilter) {
        val target = targetFragment ?: return
        val intent = Intent().putExtras(filterToBundle(filter))
        target.onActivityResult(targetRequestCode, Activity.RESULT_OK, intent)
    }

    companion object {
        private const val MAX_DISTANCE = 20
        private const val KEY_MAX_DISTANCE = "max_distance"
        private const val KEY_MIN_RATING = "min_rating"
        private const val KEY_ONLY_OPEN = "only_open"

        fun newInstance(current: PlaceFilter): FilterSheetFragment =
            FilterSheetFragment().apply { arguments = filterToBundle(current) }

        /** PlaceFilter -> Bundle. Hem argüman hem sonuç hem de onSaveInstanceState için kullanılıyor. */
        fun filterToBundle(filter: PlaceFilter): Bundle = Bundle().apply {
            putInt(KEY_MAX_DISTANCE, filter.maxDistanceKm ?: -1)   // Bundle'a null Int konamıyor, -1 = sınırsız
            putFloat(KEY_MIN_RATING, filter.minRating)
            putBoolean(KEY_ONLY_OPEN, filter.onlyOpen)
        }

        /** Bundle -> PlaceFilter */
        fun filterFromBundle(bundle: Bundle): PlaceFilter = PlaceFilter(
            maxDistanceKm = bundle.getInt(KEY_MAX_DISTANCE, -1).takeIf { it > 0 },
            minRating = bundle.getFloat(KEY_MIN_RATING, 0f),
            onlyOpen = bundle.getBoolean(KEY_ONLY_OPEN, false)
        )
    }
}
