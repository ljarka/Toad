import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.paparazzi)
    alias(libs.plugins.room)
}

// Supabase credentials: local.properties (local builds) or environment (CI). Never committed.
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}
fun secret(prop: String, env: String, default: String): String =
    localProps.getProperty(prop)?.takeIf { it.isNotBlank() }
        ?: System.getenv(env)?.takeIf { it.isNotBlank() }
        ?: default

val supabaseProjectId = secret("supabase.project_id", "SUPABASE_PROJECT_ID", "")
val defaultSupabaseUrl = if (supabaseProjectId.isNotEmpty()) {
    "https://$supabaseProjectId.supabase.co"
} else {
    "https://placeholder.supabase.co"
}

android {
    namespace = "com.github.ljarka.toad"
    // 37 is required by current AndroidX/Compose; targetSdk stays 35 (no behaviour changes).
    compileSdk = 37

    defaultConfig {
        applicationId = "com.github.ljarka.toad"
        minSdk = 26
        targetSdk = 35
        // Set by the release workflow from the VERSION file; local builds are 1 / "dev".
        versionCode = System.getenv("TOAD_VERSION_CODE")?.toInt() ?: 1
        versionName = System.getenv("TOAD_VERSION_NAME") ?: "dev"

        val supabaseKey = secret(
            "supabase.publishable_key",
            "SUPABASE_PUBLISHABLE_KEY",
            secret("supabase.anon_key", "SUPABASE_ANON_KEY", "placeholder"),
        )
        buildConfigField("String", "SUPABASE_URL", "\"${secret("supabase.url", "SUPABASE_URL", defaultSupabaseUrl)}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseKey\"")
    }

    // Release signing comes from the environment (GitHub secrets in the release
    // workflow). Without it, release builds fall back to the debug key so they
    // still build locally.
    val releaseKeystore = System.getenv("TOAD_KEYSTORE_PATH")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("TOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TOAD_KEY_ALIAS")
                keyPassword = System.getenv("TOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.kotlin.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.storage)
    implementation(libs.supabase.realtime)
    implementation(libs.supabase.coil3)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.maplibre.android)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.haze)
    testImplementation(libs.junit)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.room.testing)
    debugImplementation(libs.androidx.ui.tooling)
}

// AGP 9 builds Kotlin itself (no org.jetbrains.kotlin.android plugin).
room {
    schemaDirectory("$projectDir/schemas")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}
