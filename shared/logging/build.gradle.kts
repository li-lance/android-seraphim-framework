plugins {
    alias(libs.plugins.seraphim.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "com.seraphim.shared.logging"
        withHostTestBuilder {}.configure {}
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }
    sourceSets {
        commonMain.dependencies {
            api(libs.kermit.asProvider())
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        iosMain.dependencies {
            implementation(libs.kermit.io)
            implementation(libs.kotlinx.io.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
