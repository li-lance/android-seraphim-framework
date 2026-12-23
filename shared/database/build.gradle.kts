plugins {
    alias(libs.plugins.seraphim.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "com.seraphim.shared.database"
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.room.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
