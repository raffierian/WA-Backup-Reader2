plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android { namespace = "id.wabackup.reader"; compileSdk = 35
 defaultConfig { applicationId = "id.wabackup.reader"; minSdk = 26; targetSdk = 35; versionCode = 3; versionName = "1.0" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation("org.bouncycastle:bcprov-jdk18on:1.80") }
