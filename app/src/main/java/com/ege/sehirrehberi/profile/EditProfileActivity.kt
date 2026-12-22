package com.ege.sehirrehberi.profile

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import com.ege.sehirrehberi.SingleFragmentActivity

/** Profili düzenleme ekranı. Profil sekmesindeki "Profili Düzenle" butonuyla açılır. */
class EditProfileActivity : SingleFragmentActivity() {

    override fun createFragment(): Fragment = EditProfileFragment()

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, EditProfileActivity::class.java)
    }
}
