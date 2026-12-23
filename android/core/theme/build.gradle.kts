plugins {
    alias(libs.plugins.seraphim.android.library)
    alias(libs.plugins.seraphim.android.library.compose)
}

android {
    namespace = "com.seraphim.android.core.theme"
}

dependencies {
    api(libs.androidx.compose.material3)
    implementation(project(":shared:i18n"))

    androidTestImplementation(libs.androidx.activity.compose)
    androidTestImplementation(libs.androidx.compose.ui.test)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.runner)
}
