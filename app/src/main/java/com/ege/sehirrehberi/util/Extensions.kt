package com.ege.sehirrehberi.util

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment

/*
 * Bütün fragment'larda tekrar tekrar yazdığımız kısa işler.
 * Hafta 7 - Lesson 3: Extension functions. Fragment sınıfına yeni fonksiyon eklemiş gibi kullanıyoruz.
 */

/** Hafta 1: Making Toasts. Kullanım: toast(R.string.place_added) */
fun Fragment.toast(@StringRes messageId: Int) {
    Toast.makeText(requireContext(), messageId, Toast.LENGTH_SHORT).show()
}

/** İçinde sayı gibi değişen bir kısım olan mesajlar için: toast(getString(R.string.x, 4)) */
fun Fragment.toast(message: CharSequence) {
    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
}

/** Hafta 6: Toolbar'daki alt başlık (subtitle). CriminalIntent'teki updateSubtitle() ile aynı iş. */
fun Fragment.setToolbarSubtitle(subtitle: CharSequence?) {
    (activity as? AppCompatActivity)?.supportActionBar?.subtitle = subtitle
}
