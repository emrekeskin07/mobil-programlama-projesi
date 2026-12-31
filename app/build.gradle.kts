import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

// Google Maps API anahtarını local.properties dosyasından okuyoruz.
// Böylece anahtar kodun içine yazılmıyor ve zip/GitHub ile paylaşılmıyor.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.ege.sehirrehberi"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ege.sehirrehberi"
        // minSdk 24: uygulama Android 7.0 ve üstünde çalışıyor. targetSdk: test ettiğimiz sürüm
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // AndroidManifest.xml içindeki ${MAPS_API_KEY} buradan dolduruluyor
        manifestPlaceholders["MAPS_API_KEY"] = localProperties.getProperty("MAPS_API_KEY", "")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

// Uygulamanın kullandığı kütüphaneler: AndroidX, Material, Google Maps/konum ve Firebase
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")          // AppCompatActivity, AlertDialog, Toolbar
    implementation("androidx.fragment:fragment-ktx:1.8.5")        // Fragment, DialogFragment, FragmentManager
    implementation("androidx.recyclerview:recyclerview:1.3.2")    // RecyclerView, Adapter, ViewHolder
    implementation("androidx.viewpager2:viewpager2:1.1.0")        // ViewPager2: detaydaki kaydırmalı fotoğraf galerisi
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")

    // Material Design 3 widget'ları: MaterialButton, TextInputLayout, Chip, BottomNavigationView,
    // BottomSheet, FloatingActionButton, CollapsingToolbarLayout, Slider, MaterialSwitch, MaterialCardView ...
    implementation("com.google.android.material:material:1.12.0")

    // Google Maps SDK (harita) ve Play Services Location (GPS ile konum bulma)
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Firebase: BoM (Bill of Materials) bütün Firebase kütüphanelerinin uyumlu sürümlerini seçer,
    // bu yüzden alttaki satırlara sürüm numarası yazmıyoruz.
    // 33.7.0: projedeki Kotlin 2.0 ile uyumlu son sürüm (daha yenileri Kotlin 2.3+ istiyor)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")       // Giriş / kayıt
    implementation("com.google.firebase:firebase-firestore")  // Mekanlar, yorumlar, favoriler
}
