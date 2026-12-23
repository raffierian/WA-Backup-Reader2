plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android { namespace = "id.wabackup.reader"; compileSdk = 35
 defaultConfig { applicationId = "id.wabackup.reader"; minSdk = 26; targetSdk = 35; versionCode = 2; versionName = "0.2" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation("org.bouncycastle:bcprov-jdk18on:1.80") }
