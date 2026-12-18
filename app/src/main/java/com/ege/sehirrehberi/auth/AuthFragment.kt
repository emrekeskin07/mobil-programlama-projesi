package com.ege.sehirrehberi.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.R
import com.ege.sehirrehberi.data.PlaceLab
import com.ege.sehirrehberi.data.Session
import com.ege.sehirrehberi.explore.ExploreMapActivity
import com.ege.sehirrehberi.model.User
import com.ege.sehirrehberi.util.toast

/**
 * Giriş ve kayıt ekranı.
 *
 * Ekran döndürülünce yazılan kullanıcı adı silinmez: EditText'lerin id'si olduğu için
 * Android yazıyı kendisi saklayıp geri yükler (Hafta 2: rotation and saving state).
 */
class AuthFragment : Fragment() {

    // Hafta 7 - Lesson 4: lateinit. View'lar onCreateView'da bulunacak, o zamana kadar boş.
    private lateinit var usernameField: EditText
    private lateinit var passwordField: EditText
    private lateinit var loginButton: Button
    private lateinit var registerButton: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Hafta 4: Fragment'ın görünümü onCreateView içinde inflate edilir
        val view = inflater.inflate(R.layout.fragment_auth, container, false)

        usernameField = view.findViewById(R.id.username_field)
        passwordField = view.findViewById(R.id.password_field)
        loginButton = view.findViewById(R.id.login_button)
        registerButton = view.findViewById(R.id.register_button)

        // Hafta 7 - Lesson 4: View.OnClickListener, lambda olarak (SAM)
        loginButton.setOnClickListener { login() }
        registerButton.setOnClickListener { register() }

        return view
    }

    private fun login() {
        val username = usernameField.text.toString().trim()
        val password = passwordField.text.toString()
        if (username.isEmpty() || password.isEmpty()) {
            toast(R.string.auth_empty_fields)
            return
        }

        val user = PlaceLab.get(requireContext()).login(username, password)
        if (user == null) {
            toast(R.string.auth_wrong_credentials)
            return
        }
        openExplore(user)
    }

    private fun register() {
        val username = usernameField.text.toString().trim()
        val password = passwordField.text.toString()
        if (username.isEmpty() || password.isEmpty()) {
            toast(R.string.auth_empty_fields)
            return
        }
        if (password.length < 4) {
            toast(R.string.auth_password_short)
            return
        }

        val user = User(username = username, password = password)
        if (!PlaceLab.get(requireContext()).addUser(user)) {
            toast(R.string.auth_username_taken)
            return
        }
        toast(R.string.auth_register_success)
        openExplore(user)
    }

    /** Kullanıcıyı oturuma kaydeder ve harita ekranına geçer. */
    private fun openExplore(user: User) {
        Session.currentUser = user
        startActivity(ExploreMapActivity.newIntent(requireContext()))
        // Giriş ekranını kapatıyoruz ki haritadayken geri tuşuna basınca tekrar buraya gelinmesin
        requireActivity().finish()
    }
}
