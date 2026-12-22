package com.ege.sehirrehberi.profile

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.model.UserProfile
import com.ege.sehirrehberi.util.PhotoUtils
import com.ege.sehirrehberi.util.toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.io.File

/**
 * Profil düzenleme ekranı: profil fotoğrafı, ad, soyad, yaş ve "hakkımda".
 *
 * Fotoğrafı mekan ekleme ekranındaki gibi galeriden seçiyoruz. Seçilen resmi önce geçici bir dosyaya
 * kopyalıyoruz, "Kaydet"e basılınca küçültüp Base64 olarak Firestore'a yazıyoruz.
 * Kullanıcı kaydetmeden çıkarsa eski fotoğrafı olduğu gibi kalıyor.
 */
class EditProfileFragment : Fragment() {

    private var pendingPhotoPath: String? = null   // yeni seçilen ama henüz kaydedilmemiş fotoğrafın dosyası
    private var photoRemoved = false               // "Fotoğrafı kaldır"a basıldı mı

    private lateinit var avatarInitial: TextView
    private lateinit var avatarPhoto: ImageView
    private lateinit var removePhotoButton: MaterialButton
    private lateinit var firstNameField: TextInputEditText
    private lateinit var lastNameField: TextInputEditText
    private lateinit var ageLayout: TextInputLayout
    private lateinit var ageField: TextInputEditText
    private lateinit var bioField: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ekran döndüyse seçilen ama kaydedilmemiş fotoğrafı ve "kaldır" bilgisini geri alıyoruz
        if (savedInstanceState != null) {
            pendingPhotoPath = savedInstanceState.getString(KEY_PENDING_PHOTO)
            photoRemoved = savedInstanceState.getBoolean(KEY_PHOTO_REMOVED)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_edit_profile, container, false)
        requireActivity().setTitle(R.string.title_edit_profile)

        avatarInitial = view.findViewById(R.id.edit_avatar_initial)
        avatarPhoto = view.findViewById(R.id.edit_avatar_photo)
        removePhotoButton = view.findViewById(R.id.remove_photo_button)
        firstNameField = view.findViewById(R.id.first_name_field)
        lastNameField = view.findViewById(R.id.last_name_field)
        ageLayout = view.findViewById(R.id.age_layout)
        ageField = view.findViewById(R.id.age_field)
        bioField = view.findViewById(R.id.bio_field)

        // Formu kayıtlı profil bilgileriyle dolduruyoruz. Ekran döndüyse doldurmuyoruz,
        // çünkü id'li alanlar kullanıcının yazdıklarını kendisi saklıyor, üzerine yazarsak onlar silinir.
        if (savedInstanceState == null) {
            val profile = PlaceLab.get(requireContext()).profile
            firstNameField.setText(profile.firstName)
            lastNameField.setText(profile.lastName)
            ageField.setText(profile.age?.toString().orEmpty())
            bioField.setText(profile.bio)
        }

        // Hem yuvarlak fotoğrafa hem "Fotoğrafı değiştir" yazısına basınca galeri açılıyor
        view.findViewById<View>(R.id.edit_photo_box).setOnClickListener { pickPhoto() }
        view.findViewById<MaterialButton>(R.id.change_photo_button).setOnClickListener { pickPhoto() }
        removePhotoButton.setOnClickListener {
            // Yeni seçilmiş bir fotoğraf varsa geçici dosyasını da siliyoruz
            pendingPhotoPath?.let { File(it).delete() }
            pendingPhotoPath = null
            photoRemoved = true
            showCurrentPhoto()
        }
        view.findViewById<MaterialButton>(R.id.save_profile_button).setOnClickListener { saveProfile() }
        // Kullanıcı yaşı düzeltmeye başlayınca alttaki hata yazısını kaldırıyoruz
        ageField.doAfterTextChanged { ageLayout.error = null }

        showCurrentPhoto()
        return view
    }

    /**
     * Yuvarlak alanda hangi resim görünecek? Sırasıyla: yeni seçilen fotoğraf, kayıtlı fotoğraf,
     * ikisi de yoksa kullanıcı adının baş harfi.
     */
    private fun showCurrentPhoto() {
        val pending = pendingPhotoPath
        val savedPhoto = if (photoRemoved) null else PlaceLab.get(requireContext()).profile.photo
        val bitmap = when {
            pending != null -> PhotoUtils.getScaledBitmap(pending, PROFILE_PHOTO_SIZE)
            savedPhoto != null -> PhotoUtils.decodeBase64(savedPhoto)
            else -> null
        }
        avatarPhoto.setImageBitmap(bitmap)
        avatarPhoto.visibility = if (bitmap != null) View.VISIBLE else View.GONE
        avatarInitial.text = Session.currentUser?.username?.take(1)?.uppercase().orEmpty()
        // Kaldırılacak bir fotoğraf yoksa "Fotoğrafı kaldır" butonunu göstermiyoruz
        removePhotoButton.visibility = if (bitmap != null) View.VISIBLE else View.GONE
    }

    /** Galeriyi açıyor. "Bana bir resim ver" diyen örtülü bir intent gönderiyoruz. */
    @Suppress("DEPRECATION")
    private fun pickPhoto() {
        val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
        try {
            startActivityForResult(Intent.createChooser(pickIntent, getString(R.string.pick_photo)), REQUEST_PHOTO)
        } catch (e: ActivityNotFoundException) {
            // Telefonda resim seçebilecek bir uygulama yoksa
            toast(R.string.no_app_found)
        }
    }

    /** Galeriden resim seçilince buraya dönüyoruz. Seçilen resmi geçici dosyaya kopyalayıp önizlemede gösteriyoruz. */
    @Deprecated("startActivityForResult ile açılan galeriden dönen sonucu alıyor")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_PHOTO || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        val tempFile = File(requireContext().cacheDir, "IMG_profile_tmp.jpg")
        if (PhotoUtils.copyToFile(requireContext(), uri, tempFile)) {
            pendingPhotoPath = tempFile.path
            photoRemoved = false
            showCurrentPhoto()
        } else {
            toast(R.string.photo_copy_failed)
        }
    }

    private fun saveProfile() {
        val user = Session.currentUser ?: return
        val placeLab = PlaceLab.get(requireContext())

        // Yaş boş bırakılabilir ama yazıldıysa mantıklı bir sayı olmalı
        val ageText = ageField.text.toString().trim()
        val age = ageText.toIntOrNull()
        ageLayout.error = null
        if (ageText.isNotEmpty() && (age == null || age !in MIN_AGE..MAX_AGE)) {
            ageLayout.error = getString(R.string.error_age_invalid, MIN_AGE, MAX_AGE)
            return
        }

        // Fotoğraf: yeni seçildiyse küçültüp Base64'e çeviriyoruz, kaldırıldıysa null,
        // hiç dokunulmadıysa eski fotoğraf kalıyor
        var photo = if (photoRemoved) null else placeLab.profile.photo
        pendingPhotoPath?.let { tempPath ->
            photo = PhotoUtils.encodeToBase64(tempPath, PROFILE_PHOTO_SIZE) ?: photo
            File(tempPath).delete()
        }

        val profile = UserProfile(
            firstName = firstNameField.text.toString().trim(),
            lastName = lastNameField.text.toString().trim(),
            age = age,
            bio = bioField.text.toString().trim(),
            photo = photo
        )
        placeLab.updateProfile(user.id, profile)
        toast(R.string.profile_saved)
        requireActivity().finish()
    }

    /** Ekran dönmeden önce seçilen fotoğrafın yolunu ve "kaldır" bilgisini Bundle'a koyuyoruz. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PENDING_PHOTO, pendingPhotoPath)
        outState.putBoolean(KEY_PHOTO_REMOVED, photoRemoved)
    }

    companion object {
        private const val REQUEST_PHOTO = 0
        private const val KEY_PENDING_PHOTO = "pending_photo"
        private const val KEY_PHOTO_REMOVED = "photo_removed"

        /** Profil fotoğrafı küçük bir dairede görünüyor, 400 piksel yetiyor (yaklaşık 30 KB). */
        private const val PROFILE_PHOTO_SIZE = 400
        private const val MIN_AGE = 13
        private const val MAX_AGE = 120
    }
}
