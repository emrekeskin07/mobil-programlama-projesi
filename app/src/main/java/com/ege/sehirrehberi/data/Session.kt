package com.ege.sehirrehberi.data

import com.ege.sehirrehberi.model.User

/**
 * Giriş yapmış kullanıcıyı bellekte tutar. Hafta 7 - Lesson 3: Object/singleton.
 *
 * Uygulama tamamen kapanırsa (işletim sistemi süreci öldürürse) bu bilgi silinir.
 * O durumda SingleFragmentActivity kullanıcıyı tekrar giriş ekranına yollar.
 */
object Session {
    var currentUser: User? = null
}
