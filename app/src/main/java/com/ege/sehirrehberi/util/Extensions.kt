package com.ege.sehirrehberi.util

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment

/*
 * Fragment'larda sürekli tekrar yazdığımız küçük işler.
 * Bunları extension function olarak yazdık: Fragment sınıfına sanki yeni bir fonksiyon eklemişiz gibi
 * her fragment'ın içinden direkt toast(...) diye çağırabiliyoruz.
 */

/** Kısa bir bilgi mesajı (Toast) gösteriyor. Kullanımı: toast(R.string.place_added) */
fun Fragment.toast(@StringRes messageId: Int) {
    Toast.makeText(requireContext(), messageId, Toast.LENGTH_SHORT).show()
}

/** İçinde değişen bir kısım (ör. bir sayı) olan mesajlar için: toast(getString(R.string.x, 4)) */
fun Fragment.toast(message: CharSequence) {
    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
}

/** Toolbar'daki başlığın altındaki küçük yazıyı (subtitle) değiştiriyor. Fragment'ın bağlı olduğu Activity'nin ActionBar'ına ulaşıyor. */
fun Fragment.setToolbarSubtitle(subtitle: CharSequence?) {
    (activity as? AppCompatActivity)?.supportActionBar?.subtitle = subtitle
}
