package com.ege.sehirrehberi.saved

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.model.Place
import com.ege.sehirrehberi.util.LocationHelper
import com.ege.sehirrehberi.util.PhotoUtils
import com.google.android.material.button.MaterialButton

/**
 * Mekan listesi için RecyclerView Adapter'ı (Hafta 4: RecyclerView, Adapter, ViewHolder).
 * Keşfet (liste görünümü), Kaydedilenler ve Profil ekranları aynı satır tasarımını kullandığı için
 * ayrı bir sınıf yaptık. Satırda hangi butonların görüneceğini mode belirler:
 *
 * Mode.SAVED  -> Kaydedilenler: kalp görünür (basınca favoriden çıkar)
 * Mode.OWNER  -> Profil: satırda Düzenle / Sil butonları görünür, kalp gizlenir
 * Mode.BROWSE -> Keşfet listesi: buton yok, satıra basınca detay açılır
 *
 * Satıra basılınca ne olacağını adapter bilmez, ekrana Listener ile sorar (Hafta 7 - Lesson 3: Interface).
 */
class PlaceAdapter(
    var places: List<Place>,
    private val mode: Mode,
    private val listener: Listener
) : RecyclerView.Adapter<PlaceAdapter.PlaceHolder>() {

    enum class Mode { SAVED, OWNER, BROWSE }

    interface Listener {
        fun onPlaceClicked(place: Place)
        fun onFavoriteClicked(place: Place) {}
        fun onEditClicked(place: Place) {}
        fun onDeleteClicked(place: Place) {}
    }

    /** Tek bir satırın view'larını tutan ViewHolder. */
    inner class PlaceHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val photoView: ImageView = itemView.findViewById(R.id.item_place_photo)
        private val nameText: TextView = itemView.findViewById(R.id.item_place_name)
        private val ratingValueText: TextView = itemView.findViewById(R.id.item_place_rating_value)
        private val ratingBar: RatingBar = itemView.findViewById(R.id.item_place_rating)
        private val infoText: TextView = itemView.findViewById(R.id.item_place_info)
        private val distanceText: TextView = itemView.findViewById(R.id.item_place_distance)
        private val favoriteButton: ImageButton = itemView.findViewById(R.id.item_favorite_button)
        private val actionButtons: View = itemView.findViewById(R.id.item_action_buttons)
        private val editButton: MaterialButton = itemView.findViewById(R.id.item_edit_button)
        private val deleteButton: MaterialButton = itemView.findViewById(R.id.item_delete_button)
        private lateinit var place: Place

        init {
            itemView.setOnClickListener { listener.onPlaceClicked(place) }
            favoriteButton.setOnClickListener { listener.onFavoriteClicked(place) }
            editButton.setOnClickListener { listener.onEditClicked(place) }
            deleteButton.setOnClickListener { listener.onDeleteClicked(place) }
        }

        fun bind(place: Place) {
            this.place = place
            val context = itemView.context
            val (average, count) = PlaceLab.get(context).getRatingSummary(place.id)

            PhotoUtils.showPhoto(photoView, place.photo, place.category)
            nameText.text = place.name
            if (count == 0) {
                ratingValueText.text = context.getString(R.string.no_rating)
                ratingBar.visibility = View.GONE
            } else {
                ratingValueText.text = context.getString(R.string.rating_value_format, average)
                ratingBar.rating = average
                ratingBar.visibility = View.VISIBLE
            }
            infoText.text = context.getString(R.string.card_info_format, place.category.label, place.address)

            // "1,3 km" (konum bilinmiyorsa satır gizli)
            val distance = LocationHelper.formatDistance(context, place)
            distanceText.text = distance
            distanceText.visibility = if (distance == null) View.GONE else View.VISIBLE

            favoriteButton.visibility = if (mode == Mode.SAVED) View.VISIBLE else View.GONE
            actionButtons.visibility = if (mode == Mode.OWNER) View.VISIBLE else View.GONE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.list_item_place, parent, false)
        return PlaceHolder(view)
    }

    override fun onBindViewHolder(holder: PlaceHolder, position: Int) {
        holder.bind(places[position])
    }

    override fun getItemCount(): Int = places.size
}
