package com.ege.sehirrehberi.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.MainActivity
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.SeedData
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.model.User
import com.ege.sehirrehberi.util.toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputLayout

/**
 * Giriş ve kayıt ekranı. Kullanıcıları Firebase Authentication'da tutuyoruz.
 *
 * Üstteki sekmelerle (TabLayout) "Giriş Yap" ile "Kayıt Ol" arasında geçiliyor. İkisi de aynı formu kullanıyor,
 * kayıt sekmesinde sadece "Şifre (tekrar)" alanı çıkıyor ve butonun yazısı değişiyor.
 *
 * Ekran döndürülünce yazılan kullanıcı adı silinmiyor: EditText'lerin id'si olduğu için Android
 * içlerindeki yazıyı kendisi saklayıp geri koyuyor. Hangi sekmede olduğumuzu ise onSaveInstanceState ile biz saklıyoruz.
 */
class AuthFragment : Fragment() {

    // View'ları onCreateView'da bulacağız, o zamana kadar değerleri yok. lateinit ile "sonra dolduracağım" diyoruz.
    private lateinit var tabs: TabLayout
    private lateinit var usernameLayout: TextInputLayout
    private lateinit var usernameField: EditText
    private lateinit var passwordLayout: TextInputLayout
    private lateinit var passwordField: EditText
    private lateinit var passwordConfirmLayout: TextInputLayout
    private lateinit var passwordConfirmField: EditText
    private lateinit var submitButton: MaterialButton
    private lateinit var progress: LinearProgressIndicator
    private lateinit var statusText: TextView

    /** false: Giriş Yap sekmesindeyiz, true: Kayıt Ol sekmesindeyiz */
    private var isRegisterMode = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Ekranın tasarımını XML'den oluşturuyoruz
        val view = inflater.inflate(R.layout.fragment_auth, container, false)

        tabs = view.findViewById(R.id.auth_tabs)
        usernameLayout = view.findViewById(R.id.username_layout)
        usernameField = view.findViewById(R.id.username_field)
        passwordLayout = view.findViewById(R.id.password_layout)
        passwordField = view.findViewById(R.id.password_field)
        passwordConfirmLayout = view.findViewById(R.id.password_confirm_layout)
        passwordConfirmField = view.findViewById(R.id.password_confirm_field)
        submitButton = view.findViewById(R.id.submit_button)
        progress = view.findViewById(R.id.auth_progress)
        statusText = view.findViewById(R.id.auth_status_text)

        // Ekran döndüyse önceki sekmeyi geri seçiyoruz, ilk açılışsa Giriş Yap sekmesi
        isRegisterMode = savedInstanceState?.getBoolean(KEY_REGISTER_MODE) ?: false
        tabs.getTabAt(if (isRegisterMode) 1 else 0)?.select()
        updateMode()

        // Sekme değişince formu ona göre güncelliyoruz
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                isRegisterMode = tab.position == 1
                updateMode()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        // Butonun yaptığı iş hangi sekmede olduğumuza bağlı
        submitButton.setOnClickListener { if (isRegisterMode) register() else login() }

        if (Session.restore(requireContext())) {
            // Kullanıcı daha önce giriş yapmış ve çıkış yapmamış: şifre sormadan ana ekrana geçiyoruz
            openMain()
        } else {
            // Uygulama ilk kez açılıyorsa hazır veriler Firestore'a yükleniyor.
            // Yükleme bitene kadar butonu kapatıp "Hazır veriler yükleniyor" yazıyoruz.
            setLoading(true, R.string.seeding_data)
            SeedData.seedIfNeeded(requireContext()) {
                if (isAdded) setLoading(false)
            }
        }

        return view
    }

    /** Kayıt sekmesinde "Şifre (tekrar)" alanını gösteriyor ve butonun yazısını değiştiriyor. */
    private fun updateMode() {
        passwordConfirmLayout.visibility = if (isRegisterMode) View.VISIBLE else View.GONE
        submitButton.setText(if (isRegisterMode) R.string.register_button else R.string.login_button)
        clearErrors()
    }

    /** Alanların altındaki kırmızı hata yazılarını temizliyor. */
    private fun clearErrors() {
        usernameLayout.error = null
        passwordLayout.error = null
        passwordConfirmLayout.error = null
    }

    private fun login() {
        clearErrors()
        val username = usernameField.text.toString().trim()
        val password = passwordField.text.toString()
        if (username.isEmpty() || password.isEmpty()) {
            toast(R.string.auth_empty_fields)
            return
        }

        // İstek internet üzerinden Firebase'e gidiyor. Cevap gelene kadar butonu kapatıyoruz ki iki kere basılmasın.
        setLoading(true)
        PlaceLab.get(requireContext()).login(username, password) { user, errorMessage ->
            // Cevap gelene kadar kullanıcı ekrandan çıkmış olabilir, o zaman hiçbir şey yapmıyoruz
            if (!isAdded) return@login
            setLoading(false)
            if (user == null) {
                toast(errorMessage ?: R.string.auth_error_generic)
            } else {
                Session.start(requireContext(), user)
                openMain()
            }
        }
    }

    private fun register() {
        clearErrors()
        val username = usernameField.text.toString().trim()
        val password = passwordField.text.toString()

        // Hataları ilgili alanın altında kırmızı yazıyla gösteriyoruz (TextInputLayout.error)
        if (!USERNAME_PATTERN.matches(username)) {
            // Kullanıcı adını arka planda e-posta adresine çevirdiğimiz için içinde sadece
            // harf, rakam, nokta ve alt çizgi olabiliyor
            usernameLayout.error = getString(R.string.auth_username_invalid)
            return
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            passwordLayout.error = getString(R.string.auth_password_short)
            return
        }
        if (password != passwordConfirmField.text.toString()) {
            passwordConfirmLayout.error = getString(R.string.auth_password_mismatch)
            return
        }

        setLoading(true)
        PlaceLab.get(requireContext()).register(username, password) { user: User?, errorMessage ->
            if (!isAdded) return@register
            setLoading(false)
            if (user == null) {
                // Ör. kullanıcı adı alınmışsa ya da internet yoksa
                toast(errorMessage ?: R.string.auth_error_generic)
            } else {
                toast(R.string.auth_register_success)
                Session.start(requireContext(), user)
                openMain()
            }
        }
    }

    /** Yükleniyor çubuğunu gösterip gizliyor. Yükleme sürerken butona basılamıyor. */
    private fun setLoading(loading: Boolean, statusRes: Int = R.string.demo_account_hint) {
        submitButton.isEnabled = !loading
        progress.visibility = if (loading) View.VISIBLE else View.INVISIBLE
        statusText.setText(if (loading) statusRes else R.string.demo_account_hint)
    }

    /** Ana ekrana (harita) geçiyor. */
    private fun openMain() {
        startActivity(MainActivity.newIntent(requireContext()))
        // Giriş ekranını kapatıyoruz ki haritadayken geri tuşuna basınca tekrar buraya dönülmesin
        requireActivity().finish()
    }

    /** Ekran döndürülmeden önce hangi sekmede olduğumuzu kaydediyoruz. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_REGISTER_MODE, isRegisterMode)
    }

    companion object {
        private const val KEY_REGISTER_MODE = "register_mode"
        private const val MIN_PASSWORD_LENGTH = 6   // Firebase şifrenin en az 6 karakter olmasını istiyor
        // Kullanıcı adı kuralı: 3-20 karakter, sadece harf, rakam, nokta ve alt çizgi
        private val USERNAME_PATTERN = Regex("[a-zA-Z0-9._]{3,20}")
    }
}
