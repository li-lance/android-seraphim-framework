plugins {
    alias(libs.plugins.seraphim.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "com.seraphim.shared.storage"
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            implementation(libs.mmkv.kmp)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
