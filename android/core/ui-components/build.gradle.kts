plugins {
    alias(libs.plugins.seraphim.android.library)
    alias(libs.plugins.seraphim.android.library.compose)
}

android {
    namespace = "com.seraphim.android.core.ui.components"
}

dependencies {
    api(project(":android:core:theme"))
    implementation(libs.lottie.compose)

    androidTestImplementation(libs.androidx.activity.compose)
    androidTestImplementation(libs.androidx.compose.ui.test)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.runner)
}
