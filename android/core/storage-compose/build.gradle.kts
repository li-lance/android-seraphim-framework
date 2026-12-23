plugins {
    alias(libs.plugins.seraphim.android.library)
    alias(libs.plugins.seraphim.android.library.compose)
}

android {
    namespace = "com.seraphim.android.core.storage.compose"
}

dependencies {
    api(project(":shared:storage"))
    api(libs.androidx.compose.runtime)
    implementation(libs.androidx.lifecycle.runtimeCompose)
}
