plugins {
    alias(libs.plugins.seraphim.kotlin.multiplatform.library)
    alias(libs.plugins.moko.resources)
}

kotlin {
    android {
        namespace = "com.seraphim.shared.i18n"
        androidResources.enable = true
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            api(libs.moko.resources)
        }
    }
}

multiplatformResources {
    resourcesPackage.set("com.seraphim.shared.i18n")
    iosBaseLocalizationRegion.set("en")
}
