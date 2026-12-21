package com.ege.sehirrehberi.addplace

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.DatePicker
import androidx.fragment.app.DialogFragment
import com.ege.sehirrehberi.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Konser ve sergiler için tarih seçme diyaloğu.
 * Hafta 6'daki CriminalIntent DatePickerFragment'ın neredeyse aynısı.
 * Tarih Long (milisaniye) olarak gidip geliyor.
 */
class DatePickerFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        // Başlangıç tarihi argümandan geliyor (Hafta 5/6: fragment arguments)
        val calendar = Calendar.getInstance().apply {
            timeInMillis = requireArguments().getLong(ARG_DATE)
        }

        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_date, null)
        val datePicker: DatePicker = view.findViewById(R.id.dialog_date_picker)
        datePicker.init(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
            null
        )

        // MaterialAlertDialogBuilder: AlertDialog.Builder'ın Material tasarımlı hali, kullanımı aynı
        return MaterialAlertDialogBuilder(requireContext())
            .setView(view)
            .setTitle(R.string.date_picker_title)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val date = GregorianCalendar(datePicker.year, datePicker.month, datePicker.dayOfMonth).timeInMillis
                sendResult(date)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    @Suppress("DEPRECATION")
    private fun sendResult(date: Long) {
        val target = targetFragment ?: return
        val intent = Intent().putExtra(EXTRA_DATE, date)
        target.onActivityResult(targetRequestCode, Activity.RESULT_OK, intent)
    }

    companion object {
        const val EXTRA_DATE = "com.ege.sehirrehberi.date"
        private const val ARG_DATE = "date"

        fun newInstance(date: Long): DatePickerFragment {
            val args = Bundle().apply { putLong(ARG_DATE, date) }
            return DatePickerFragment().apply { arguments = args }
        }
    }
}
