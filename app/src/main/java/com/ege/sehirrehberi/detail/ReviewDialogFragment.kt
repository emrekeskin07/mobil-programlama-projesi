package com.ege.sehirrehberi.detail

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.RatingBar
import androidx.fragment.app.DialogFragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.util.toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Yorum yazma ve 1-5 arası yıldız verme diyaloğu. Detay ekranındaki "Yorum Yaz" butonuyla açılıyor.
 *
 * Diyaloğu DialogFragment içinde gösteriyoruz. Düz bir AlertDialog kullansaydık ekran döndürülünce
 * diyalog kaybolurdu. DialogFragment'ı ise FragmentManager döndürmeden sonra geri getiriyor,
 * yazılan yorum ve verilen yıldızlar da kaybolmuyor.
 * MaterialAlertDialogBuilder, AlertDialog.Builder'ın Material tasarımlı hali, kullanımı aynı.
 */
class ReviewDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        // Diyaloğun içindeki yıldızlar ve yazı kutusu ayrı bir layout dosyasında (dialog_review.xml)
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_review, null)
        val ratingBar: RatingBar = view.findViewById(R.id.dialog_rating_bar)
        val reviewField: EditText = view.findViewById(R.id.dialog_review_text)

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.review_dialog_title)
            .setView(view)
            .setPositiveButton(R.string.review_send) { _, _ ->
                // Yıldız vermeden gönderilmesin. Yorum yazmak ise isteğe bağlı.
                if (ratingBar.rating < 1f) {
                    toast(R.string.review_rating_required)
                } else {
                    sendResult(ratingBar.rating, reviewField.text.toString().trim())
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    /**
     * Verilen puanı ve yazılan yorumu detay ekranına geri gönderiyor.
     * Detay ekranı bu diyaloğu açarken kendini "hedef fragment" olarak ayarlamıştı.
     * Sonucu bir Intent'e koyup o fragment'ın onActivityResult fonksiyonunu çağırıyoruz.
     */
    @Suppress("DEPRECATION")
    private fun sendResult(rating: Float, text: String) {
        val target = targetFragment ?: return
        val intent = Intent()
            .putExtra(EXTRA_RATING, rating)
            .putExtra(EXTRA_TEXT, text)
        target.onActivityResult(targetRequestCode, Activity.RESULT_OK, intent)
    }

    companion object {
        // Detay ekranı Intent'ten değerleri bu anahtarlarla okuyor
        const val EXTRA_RATING = "com.ege.sehirrehberi.rating"
        const val EXTRA_TEXT = "com.ege.sehirrehberi.review_text"
    }
}
