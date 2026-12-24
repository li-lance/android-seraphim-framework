plugins {
    alias(libs.plugins.seraphim.android.library)
}

android {
    namespace = "com.seraphim.android.core.framework"
}

dependencies {
    api(libs.androidx.lifecycle.viewmodel.core)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}
