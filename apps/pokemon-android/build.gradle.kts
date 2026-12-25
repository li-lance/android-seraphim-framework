plugins {
    alias(libs.plugins.seraphim.android.application)
    alias(libs.plugins.seraphim.android.application.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.seraphim.android.pokemon"

    defaultConfig {
        applicationId = "com.seraphim.pokemon"
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(project(":android:core:framework"))
    implementation(project(":android:core:logging"))
    implementation(project(":android:core:navigation"))
    implementation(project(":android:core:permissions"))
    implementation(project(":android:core:storage-compose"))
    implementation(project(":android:core:ui-components"))
    implementation(project(":apps:pokemon-bootstrap"))
    implementation(project(":shared:i18n"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.work.ktx)
    implementation(libs.coil.kt.compose)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.kotlinx.serialization.core)

    androidTestImplementation(libs.androidx.lifecycle.viewModelCompose)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.compose.ui.test)
    debugImplementation(libs.androidx.compose.ui.testManifest)
}
