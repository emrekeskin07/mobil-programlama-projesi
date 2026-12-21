// Proje geneli build dosyası. Asıl ayarlar app/build.gradle.kts içinde.
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    // google-services.json dosyasını okuyup Firebase'i uygulamaya bağlayan eklenti
    id("com.google.gms.google-services") version "4.6.0" apply false
}
