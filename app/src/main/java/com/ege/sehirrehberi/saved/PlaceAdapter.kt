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
 * Mekan listeleri için RecyclerView Adapter'ı.
 *
 * Keşfet'in liste görünümü, Kaydedilenler ve Profil ekranları aynı satır tasarımını kullanıyor.
 * Her ekranda ayrı adapter yazmak yerine tek bir sınıf yaptık. Satırda hangi butonların
 * görüneceğine mode karar veriyor:
 *
 * Mode.SAVED  -> Kaydedilenler: sağda kalp var, basınca mekan favorilerden çıkıyor
 * Mode.OWNER  -> Profil: altta Düzenle ve Sil butonları var, kalp gizli
 * Mode.BROWSE -> Keşfet listesi: buton yok, satıra basınca detay açılıyor
 *
 * Bir satıra basılınca ne olacağına adapter karar vermiyor, listeyi gösteren ekrana Listener arayüzüyle
 * haber veriyor. Böylece aynı adapter farklı ekranlarda farklı işler yapabiliyor.
 */
class PlaceAdapter(
    var places: List<Place>,
    private val mode: Mode,
    private val listener: Listener
) : RecyclerView.Adapter<PlaceAdapter.PlaceHolder>() {

    enum class Mode { SAVED, OWNER, BROWSE }

    /**
     * Listeyi kullanan ekranın uygulaması gereken arayüz. Sadece onPlaceClicked zorunlu,
     * diğerlerinin boş varsayılan hali var, ekran hangisini kullanıyorsa onu yazıyor.
     */
    interface Listener {
        fun onPlaceClicked(place: Place)
        fun onFavoriteClicked(place: Place) {}
        fun onEditClicked(place: Place) {}
        fun onDeleteClicked(place: Place) {}
    }

    /** Tek bir satırın view'larını tutan ViewHolder. findViewById'ı her satır için sadece bir kere yapıyoruz. */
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
        private lateinit var place: Place   // bu satırda şu an hangi mekan gösteriliyor

        init {
            // Tıklama dinleyicilerini bir kere burada kuruyoruz. Satır başka bir mekan için tekrar kullanılınca
            // place değişkeni güncellendiği için doğru mekan gönderiliyor.
            itemView.setOnClickListener { listener.onPlaceClicked(place) }
            favoriteButton.setOnClickListener { listener.onFavoriteClicked(place) }
            editButton.setOnClickListener { listener.onEditClicked(place) }
            deleteButton.setOnClickListener { listener.onDeleteClicked(place) }
        }

        /** Satırı verilen mekanın bilgileriyle dolduruyor. */
        fun bind(place: Place) {
            this.place = place
            val context = itemView.context
            val (average, count) = PlaceLab.get(context).getRatingSummary(place.id)

            PhotoUtils.showPhoto(photoView, place.photo, place.category)
            nameText.text = place.name
            if (count == 0) {
                // Hiç yorum yoksa "0.0" ve boş yıldızlar yerine "Henüz puan yok" yazıyoruz
                ratingValueText.text = context.getString(R.string.no_rating)
                ratingBar.visibility = View.GONE
            } else {
                ratingValueText.text = context.getString(R.string.rating_value_format, average)
                ratingBar.rating = average
                ratingBar.visibility = View.VISIBLE
            }
            infoText.text = context.getString(R.string.card_info_format, place.category.label, place.address)

            // Mekana uzaklık ("1,3 km"). Kullanıcının konumu bilinmiyorsa bu satırı gizliyoruz.
            val distance = LocationHelper.formatDistance(context, place)
            distanceText.text = distance
            distanceText.visibility = if (distance == null) View.GONE else View.VISIBLE

            // Hangi butonlar görünecek, ekrana (mode) göre
            favoriteButton.visibility = if (mode == Mode.SAVED) View.VISIBLE else View.GONE
            actionButtons.visibility = if (mode == Mode.OWNER) View.VISIBLE else View.GONE
        }
    }

    /** Yeni bir satır görünümü lazım olunca çağrılıyor. Ekranda görünen satır sayısı kadar oluşturuluyor. */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.list_item_place, parent, false)
        return PlaceHolder(view)
    }

    /** Var olan bir satırı listedeki başka bir mekanla doldurmak için çağrılıyor (kaydırırken satırlar tekrar kullanılıyor). */
    override fun onBindViewHolder(holder: PlaceHolder, position: Int) {
        holder.bind(places[position])
    }

    override fun getItemCount(): Int = places.size
}
