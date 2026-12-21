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
 * Yorum yazma ve 1-5 yıldız verme diyaloğu.
 * Hafta 6: DialogFragment + AlertDialog.Builder. CriminalIntent'teki DatePickerFragment ile aynı yapı.
 * MaterialAlertDialogBuilder, AlertDialog.Builder'ın Material tasarımlı (yuvarlak köşeli) hali.
 *
 * Neden düz AlertDialog değil de DialogFragment? Ekran döndürülünce düz AlertDialog kaybolur,
 * DialogFragment ise FragmentManager tarafından geri yüklenir. Yazılan yorum ve verilen yıldız da korunur.
 */
class ReviewDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_review, null)
        val ratingBar: RatingBar = view.findViewById(R.id.dialog_rating_bar)
        val reviewField: EditText = view.findViewById(R.id.dialog_review_text)

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.review_dialog_title)
            .setView(view)
            .setPositiveButton(R.string.review_send) { _, _ ->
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
     * Hafta 6: Passing data back to the target fragment.
     * Sonucu bir Intent'in içine koyup hedef fragment'ın onActivityResult fonksiyonunu çağırıyoruz.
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
        const val EXTRA_RATING = "com.ege.sehirrehberi.rating"
        const val EXTRA_TEXT = "com.ege.sehirrehberi.review_text"
    }
}
