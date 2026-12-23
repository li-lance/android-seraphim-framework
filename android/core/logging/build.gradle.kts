plugins {
    alias(libs.plugins.seraphim.android.library)
}

android {
    namespace = "com.seraphim.android.core.logging"
}

dependencies {
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext)
    api(project(":shared:logging"))
    implementation(libs.logback.android)
    implementation(libs.slf4j.api)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
}
