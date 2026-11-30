import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Upload-key details live in keystore.properties at the project root (git-ignored):
// storeFile and keyAlias. Passwords can be left out of the file; release.sh asks for
// the password and passes it in TOOLBOX_STORE_PASSWORD / TOOLBOX_KEY_PASSWORD.
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use(::load) }
fun secret(property: String, env: String): String? =
    keystore.getProperty(property)?.takeIf { it.isNotBlank() } ?: System.getenv(env)?.takeIf { it.isNotBlank() }

android {
    // Kotlin package for the code; the Play Store ID is applicationId below.
    namespace = "com.toolbox.calculator"
    compileSdk = 37

    defaultConfig {
        // Permanent once published on Google Play.
        applicationId = "in.toolbox.calculator"
        minSdk = 26
        targetSdk = 36
        // Raise versionCode by 1 for every upload to Play.
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("upload") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = secret("storePassword", "TOOLBOX_STORE_PASSWORD")
                keyAlias = keystore.getProperty("keyAlias")
                // keytool uses the store password for the key unless you set a separate one.
                keyPassword = secret("keyPassword", "TOOLBOX_KEY_PASSWORD") ?: storePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("upload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
