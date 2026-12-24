plugins {
    alias(libs.plugins.seraphim.android.application)
    alias(libs.plugins.seraphim.android.application.compose)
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
    implementation(project(":android:core:logging"))
    implementation(project(":apps:pokemon-bootstrap"))
    implementation(project(":android:core:storage-compose"))
    implementation(project(":android:core:ui-components"))
    implementation(project(":shared:i18n"))
    implementation(libs.koin.android)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.compose.ui.test)
}
