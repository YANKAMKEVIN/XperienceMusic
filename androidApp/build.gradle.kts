import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    // Tells the testers a newer version is on Google Play (does nothing outside a Play install).
    implementation(libs.play.appUpdate)
    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

// The release key never enters the repository: its location and passwords come from local.properties
// (git-ignored) or the environment (CI). Without them the release build stays unsigned. See docs/release.md.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun releaseSecret(property: String, env: String): String? =
    (localProperties.getProperty(property) ?: System.getenv(env))?.takeIf { it.isNotBlank() }

val releaseStoreFile = releaseSecret("release.storeFile", "XM_RELEASE_STORE_FILE")
val releaseStorePassword = releaseSecret("release.storePassword", "XM_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = releaseSecret("release.keyAlias", "XM_RELEASE_KEY_ALIAS")
val releaseKeyPassword = releaseSecret("release.keyPassword", "XM_RELEASE_KEY_PASSWORD")
val hasReleaseKey = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { it != null }

android {
    namespace = "com.xperiencemusic.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.xperiencemusic.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // One place for both numbers: gradle.properties. The code goes up by one at every build shared.
        versionCode = providers.gradleProperty("xm.versionCode").get().toInt()
        versionName = providers.gradleProperty("xm.versionName").get()
    }
    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
