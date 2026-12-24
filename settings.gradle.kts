@file:Suppress("UnstableApiUsage")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Kotlin/Wasm tooling uses Ivy archives. Keep their repositories centralized.
        exclusiveContent {
            forRepository {
                ivy("https://github.com/WebAssembly/binaryen/releases/download") {
                    patternLayout { artifact("version_[revision]/binaryen-version_[revision]-[classifier].[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("com.github.webassembly", "binaryen") }
        }
        maven("https://repo.platform.here.com/artifactory/open-location-platform") {
            credentials {
                username = providers.gradleProperty("HERE_ACCESS_KEY_ID").orNull ?: ""
                password = providers.gradleProperty("HERE_ACCESS_KEY_SECRET").orNull ?: ""
            }
        }
        maven("https://maven.pkg.github.com/li-lance/android-seraphim-map") {
            credentials {
                username = providers.gradleProperty("GITHUB_PACKAGES_USER").orNull ?: ""
                password = providers.gradleProperty("GITHUB_PACKAGES_TOKEN").orNull ?: ""
            }
        }
        // AMap SDK repository
        maven("https://oss.sonatype.org/content/repositories/snapshots/")
        maven("https://repository.innovation.com.cn/repository/maven-public/")
    }
}

rootProject.name = "android-seraphim-framework"
include(
    ":android:core:framework",
    ":android:core:logging",
    ":android:core:navigation",
    ":android:core:permissions",
    ":android:core:storage-compose",
    ":android:core:theme",
    ":android:core:ui-components",
    ":apps:pokemon-android",
    ":apps:pokemon-bootstrap",
    ":shared:database",
    ":shared:i18n",
    ":shared:logging",
    ":shared:network",
    ":shared:network-cache",
    ":shared:storage",
    ":shared:utils",
)

check(JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_17)) {
    """
    Seraphim requires JDK 17+ but it is currently using JDK ${JavaVersion.current()}.
    Java Home: [${System.getProperty("java.home")}]
    https://developer.android.com/build/jdks#jdk-config-in-studio
    """.trimIndent()
}
