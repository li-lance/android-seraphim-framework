plugins {
    alias(libs.plugins.seraphim.android.library)
    alias(libs.plugins.seraphim.android.library.compose)
}

android {
    namespace = "com.seraphim.android.core.navigation"
}

dependencies {
    api(libs.androidx.compose.ui.core)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    debugImplementation(libs.androidx.compose.material3)
}
