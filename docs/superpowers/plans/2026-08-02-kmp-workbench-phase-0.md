# KMP Workbench Phase 0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the legacy repository with a manifest-driven KMP workbench foundation that generates and clean-builds a native-UI Android+iOS local-only product.

**Architecture:** Keep build conventions in an included `platform-kit` build, keep manifest parsing and deterministic rendering in one JVM generator, and treat each generated product as an independent Gradle build. The Phase 0 template contains a pure shared domain module, a separate Android entry point, and a separate SwiftUI/Xcode entry point; later phases add Desktop, Web, data, CLI export, and sync without changing the generator boundary.

**Tech Stack:** Kotlin 2.4.10, Android Gradle Plugin 9.1.0, Gradle 9.3.1, JDK 17, Android SDK 37/minSdk 26, Xcode 26.4.1, Kotlin Multiplatform, Android-KMP library plugin, SwiftUI, XcodeGen, SnakeYAML 2.4, kotlin.test/JUnit 5, GitHub Actions.

## Global Constraints

- Existing applications, modules, build logic, and compatibility boundaries may be discarded; retain Git history, `AGENTS.md`, `LICENSE`, `docs/agents/`, and the approved design/spec files.
- UI code is never shared between platform UI modules.
- Android entry points remain separate from shared KMP modules.
- KMP Android targets use `com.android.kotlin.multiplatform.library` and `kotlin { android { ... } }`.
- Use the Kotlin default hierarchy template; do not add manual `dependsOn` relations for Apple source sets.
- Kotlin is exactly `2.4.10`; AGP is exactly `9.1.0`; Gradle is exactly `9.3.1`; JDK toolchain is `17`.
- Android `compileSdk` and `targetSdk` are `37`; `minSdk` is `26`.
- Phase 0 supports exactly Android+iOS with `local-only`; unsupported manifest combinations fail before the destination changes.
- Generation writes to a sibling temporary directory, verifies structure and token completion, then atomically publishes.
- Generation never overwrites a non-empty product directory.
- Generated product build files are conventional and may be edited without the generator.
- Do not implement Desktop, Web, Ktor, persistence, authentication, synchronization, migration, or standalone CLI export in Phase 0.

References:

- [KMP compatibility guide](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)
- [Android-KMP library plugin](https://developer.android.com/kotlin/multiplatform/plugin)
- [AGP 9.1 release notes](https://developer.android.com/build/releases/agp-9-1-0-release-notes)
- [Recommended KMP project structure](https://kotlinlang.org/docs/multiplatform/multiplatform-project-recommended-structure.html)

---

## Target File Map

```text
/
├── build.gradle.kts                         # Workbench generator task entry point
├── settings.gradle.kts                      # Includes generator and optional reference product
├── gradle.properties                        # Strict modern AGP/Gradle settings
├── gradle/libs.versions.toml                # Locked workbench toolchain versions
├── gradle/wrapper/gradle-wrapper.properties # Gradle 9.3.1 distribution
├── platform-kit/
│   ├── settings.gradle.kts                  # Included-build dependency resolution
│   ├── build.gradle.kts                     # Convention-plugin implementation dependencies
│   └── src/main/kotlin/com/seraphim/workbench/build/
│       ├── Toolchain.kt                     # Shared numeric/toolchain constants
│       ├── KmpLibraryConventionPlugin.kt    # KMP + Android-KMP defaults
│       └── AndroidApplicationConventionPlugin.kt # Android entry-point defaults
├── tooling/generator/
│   ├── build.gradle.kts                     # Generator JVM application
│   └── src/
│       ├── main/kotlin/com/seraphim/workbench/generator/
│       │   ├── Main.kt                      # CLI-shaped process boundary
│       │   ├── Manifest.kt                  # Schema-v1 typed model
│       │   ├── ManifestLoader.kt            # YAML-to-model adapter
│       │   ├── ManifestValidator.kt         # Phase-0 semantic validation
│       │   ├── TemplatePlan.kt              # Deterministic selected-template model
│       │   ├── TemplateResolver.kt          # Manifest-to-template plan
│       │   ├── ProductRenderer.kt           # Temporary render and atomic publish
│       │   └── GeneratedProductVerifier.kt  # Structural and token checks
│       └── test/kotlin/com/seraphim/workbench/generator/
│           ├── ManifestLoaderTest.kt
│           ├── ManifestValidatorTest.kt
│           ├── TemplateResolverTest.kt
│           ├── ProductRendererTest.kt
│           ├── GeneratorEndToEndTest.kt
│           └── MainTest.kt
├── templates/product-base/                  # Tokenized standalone product source tree
├── products/daily-board/                    # Generated and then maintained reference product
└── .github/workflows/verify-workbench.yml   # Generator, Android, KMP, and iOS clean-build matrix
```

---

### Task 1: Replace Legacy Layout and Lock the Toolchain

**Files:**
- Remove: `apps/`, `shareds/`, `core/`, `utils/`, `build-logic/`, `doc/`, `manifests/`, `scripts/`
- Replace: `README.md`
- Replace: `settings.gradle.kts`
- Replace: `build.gradle.kts`
- Replace: `gradle.properties`
- Replace: `gradle/libs.versions.toml`
- Modify: `.gitignore`
- Modify: `gradle/wrapper/gradle-wrapper.properties`
- Preserve: `AGENTS.md`, `LICENSE`, `docs/agents/`, `docs/superpowers/`

**Interfaces:**
- Produces: a clean Gradle 9.3.1 workbench root with no legacy projects configured.
- Consumes: none.

- [ ] **Step 1: Record the exact deletion boundary**

Run:

```bash
git status --short
git ls-tree --name-only HEAD
```

Expected: legacy paths are visible and the approved spec/plan are present under
`docs/superpowers/`. Stop if an unrelated user file exists outside the explicitly disposable paths.

- [ ] **Step 2: Remove only the approved legacy paths**

Run:

```bash
git rm -r apps shareds core doc manifests scripts README.md build.gradle.kts settings.gradle.kts gradle.properties
rm -rf build-logic utils core .superpowers
rm -f gradle/init.gradle.kts gradle/gradle-daemon-jvm.properties
```

Expected: application and legacy build sources are gone; `AGENTS.md`, `LICENSE`, `docs/`,
`.gitignore`, `gradlew`, and `gradlew.bat` remain. The explicit `rm` targets are authorized by the
approved clean-slate design; do not broaden them with globs or variables.

- [ ] **Step 3: Write the locked version catalog**

Create `gradle/libs.versions.toml`:

```toml
[versions]
kotlin = "2.4.10"
agp = "9.1.0"
snakeyaml = "2.4"

[libraries]
snakeyaml = { module = "org.yaml:snakeyaml", version.ref = "snakeyaml" }

[plugins]
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
```

- [ ] **Step 4: Write the root settings file**

Create `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "seraphim-workbench"

if (file("products/daily-board/settings.gradle.kts").isFile) {
    includeBuild("products/daily-board")
}
```

- [ ] **Step 5: Write minimal root build and strict properties**

Create `build.gradle.kts`:

```kotlin
plugins {
    base
}
```

Create `gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
org.gradle.configuration-cache=true
org.gradle.caching=true
org.gradle.parallel=true
kotlin.code.style=official
android.useAndroidX=true
android.nonTransitiveRClass=true
android.newDsl=true
android.builtInKotlin=true
```

- [ ] **Step 6: Pin the official Gradle distribution and ignore generated state**

Replace `gradle/wrapper/gradle-wrapper.properties` with:

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-9.3.1-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

Run:

```bash
./gradlew wrapper --gradle-version 9.3.1 --distribution-type bin
```

Expected: the wrapper JAR and properties are refreshed and `./gradlew --version` reports Gradle
`9.3.1`.

Append these exact entries to `.gitignore`:

```gitignore

# Workbench-local visual/design sessions
.superpowers/

# Generated product staging
.workbench-tmp/

# Apple
DerivedData/
*.xcworkspace/xcuserdata/
*.xcodeproj/xcuserdata/

# Web
node_modules/
dist/
```

- [ ] **Step 7: Replace the repository README**

Create `README.md`:

```markdown
# Seraphim KMP Workbench

Manifest-driven tooling for products that share Kotlin domain logic while keeping Android,
iOS, Desktop, and Web UI implementations independent.

The approved architecture is documented in
`docs/superpowers/specs/2026-08-02-kmp-multi-project-workbench-design.md`.

Phase 0 supports generating an Android+iOS local-only product:

```bash
./gradlew createProduct \
  -Pmanifest=project.yaml \
  -Poutput=products/daily-board
```

Generated products are normal Gradle/Xcode projects and never share UI code.
```

- [ ] **Step 8: Verify the clean root build**

Run:

```bash
./gradlew help
```

Expected: `BUILD SUCCESSFUL`; no legacy project is configured.

- [ ] **Step 9: Commit the clean foundation**

```bash
git add .gitignore README.md build.gradle.kts settings.gradle.kts gradle.properties
git add gradle/libs.versions.toml gradle/wrapper/gradle-wrapper.jar gradle/wrapper/gradle-wrapper.properties
git add gradlew gradlew.bat
git add -u
git commit -m "build: reset repository for KMP workbench"
```

---

### Task 2: Add Focused Convention Plugins

**Files:**
- Create: `platform-kit/settings.gradle.kts`
- Create: `platform-kit/build.gradle.kts`
- Create: `platform-kit/src/main/kotlin/com/seraphim/workbench/build/Toolchain.kt`
- Create: `platform-kit/src/main/kotlin/com/seraphim/workbench/build/KmpLibraryConventionPlugin.kt`
- Create: `platform-kit/src/main/kotlin/com/seraphim/workbench/build/AndroidApplicationConventionPlugin.kt`
- Create: `platform-kit/src/test/kotlin/com/seraphim/workbench/build/ConventionPluginsTest.kt`

**Interfaces:**
- Produces: plugin IDs `seraphim.kmp-library` and `seraphim.android-application`.
- Produces: Android SDK 37/minSdk 26/JVM 17 defaults without product identifiers.
- Consumes: Kotlin 2.4.10 and AGP 9.1.0 from direct included-build implementation dependencies.

- [ ] **Step 1: Write the failing plugin functional tests**

Create `platform-kit/src/test/kotlin/com/seraphim/workbench/build/ConventionPluginsTest.kt`:

```kotlin
package com.seraphim.workbench.build

import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertTrue
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir

class ConventionPluginsTest {
    @TempDir
    lateinit var projectDir: Path

    @Test
    fun `kmp convention applies current Android KMP plugin`() {
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
            dependencyResolutionManagement { repositories { google(); mavenCentral() } }
            rootProject.name = "fixture"
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins { id("seraphim.kmp-library") }
            kotlin {
                android { namespace = "com.seraphim.fixture" }
                iosArm64()
                iosSimulatorArm64()
            }
            """.trimIndent(),
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withArguments("tasks", "--stacktrace")
            .withPluginClasspath()
            .build()

        assertTrue(result.output.contains("BUILD SUCCESSFUL"))
        assertTrue(result.output.contains("compileKotlinIosArm64"))
    }

    @Test
    fun `android application convention applies application plugin`() {
        projectDir.resolve("src/main").createDirectories()
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
            dependencyResolutionManagement { repositories { google(); mavenCentral() } }
            rootProject.name = "fixture"
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins { id("seraphim.android-application") }
            android { namespace = "com.seraphim.fixture" }
            """.trimIndent(),
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withArguments("tasks", "--stacktrace")
            .withPluginClasspath()
            .build()

        assertTrue(result.output.contains("assembleDebug"))
        assertTrue(result.output.contains("BUILD SUCCESSFUL"))
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run:

```bash
./gradlew -p platform-kit test
```

Expected: FAIL because `platform-kit` and both plugin IDs do not exist.

- [ ] **Step 3: Create the included-build configuration**

Create `platform-kit/settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "platform-kit"
```

Create `platform-kit/build.gradle.kts`:

```kotlin
plugins {
    `kotlin-dsl`
    `java-gradle-plugin`
}

group = "com.seraphim.workbench"
version = "0.1.0"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.10")
    implementation("com.android.tools.build:gradle:9.1.0")
    testImplementation(kotlin("test"))
    testImplementation(gradleTestKit())
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "seraphim.kmp-library"
            implementationClass = "com.seraphim.workbench.build.KmpLibraryConventionPlugin"
        }
        register("androidApplication") {
            id = "seraphim.android-application"
            implementationClass = "com.seraphim.workbench.build.AndroidApplicationConventionPlugin"
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
```

- [ ] **Step 4: Add toolchain constants**

Create `platform-kit/src/main/kotlin/com/seraphim/workbench/build/Toolchain.kt`:

```kotlin
package com.seraphim.workbench.build

internal object Toolchain {
    const val JAVA = 17
    const val COMPILE_SDK = 37
    const val TARGET_SDK = 37
    const val MIN_SDK = 26
}
```

- [ ] **Step 5: Implement the KMP convention plugin**

Create `platform-kit/src/main/kotlin/com/seraphim/workbench/build/KmpLibraryConventionPlugin.kt`:

```kotlin
package com.seraphim.workbench.build

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")

        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(Toolchain.JAVA)

            targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
                compileSdk = Toolchain.COMPILE_SDK
                minSdk = Toolchain.MIN_SDK
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_17)
                }
                withHostTestBuilder {}
            }

            sourceSets.configureEach {
                languageSettings.progressiveMode = true
            }
        }
    }
}
```

- [ ] **Step 6: Implement the Android entry-point convention plugin**

Create `platform-kit/src/main/kotlin/com/seraphim/workbench/build/AndroidApplicationConventionPlugin.kt`:

```kotlin
package com.seraphim.workbench.build

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            compileSdk = Toolchain.COMPILE_SDK

            defaultConfig {
                minSdk = Toolchain.MIN_SDK
                targetSdk = Toolchain.TARGET_SDK
                versionCode = 1
                versionName = "0.1.0"
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
        }
    }
}
```

- [ ] **Step 7: Run convention tests**

Run:

```bash
./gradlew -p platform-kit test
```

Expected: both `ConventionPluginsTest` cases PASS.

- [ ] **Step 8: Commit convention plugins**

```bash
git add platform-kit
git commit -m "build: add KMP workbench conventions"
```

---

### Task 3: Implement Manifest Loading and Semantic Validation

**Files:**
- Modify: `settings.gradle.kts`
- Create: `tooling/generator/build.gradle.kts`
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/Manifest.kt`
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/ManifestLoader.kt`
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/ManifestValidator.kt`
- Create: `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/ManifestLoaderTest.kt`
- Create: `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/ManifestValidatorTest.kt`

**Interfaces:**
- Produces: `ProjectManifest`, `ManifestLoader.load(Path): ProjectManifest`, and `ManifestValidator.validate(ProjectManifest): List<String>`.
- Consumes: schema-v1 YAML and SnakeYAML 2.4.

- [ ] **Step 1: Configure the generator module**

Add this line after `rootProject.name` in `settings.gradle.kts`:

```kotlin
include(":tooling:generator")
```

Create `tooling/generator/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.snakeyaml)
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("com.seraphim.workbench.generator.MainKt")
}

tasks.test {
    useJUnitPlatform()
}
```

- [ ] **Step 2: Write failing loader tests**

Create `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/ManifestLoaderTest.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.io.TempDir

class ManifestLoaderTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `loads schema one manifest`() {
        val file = directory.resolve("project.yaml")
        file.writeText(VALID_MANIFEST)

        val manifest = ManifestLoader.load(file)

        assertEquals(1, manifest.schema)
        assertEquals("daily-board", manifest.product.id)
        assertEquals("com.seraphim.dailyboard", manifest.product.packageName)
        assertEquals(DataStrategy.LOCAL_ONLY, manifest.data.strategy)
        assertEquals(Platforms(android = true, ios = true), manifest.platforms)
    }

    @Test
    fun `rejects missing required key`() {
        val file = directory.resolve("project.yaml")
        file.writeText("schema: 1\n")

        assertFailsWith<ManifestFormatException> { ManifestLoader.load(file) }
    }

    private companion object {
        val VALID_MANIFEST = """
            schema: 1
            product:
              id: daily-board
              package: com.seraphim.dailyboard
            platforms:
              android: true
              ios: true
              desktop: false
              web: false
            server:
              ktor: false
            data:
              strategy: local-only
        """.trimIndent()
    }
}
```

- [ ] **Step 3: Write failing semantic validation tests**

Create `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/ManifestValidatorTest.kt`:

```kotlin
package com.seraphim.workbench.generator

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManifestValidatorTest {
    @Test
    fun `accepts phase zero platform combination`() {
        assertTrue(ManifestValidator.validate(validManifest()).isEmpty())
    }

    @Test
    fun `rejects unsupported schema and capabilities together`() {
        val errors = ManifestValidator.validate(
            validManifest().copy(
                schema = 2,
                platforms = Platforms(android = true, ios = true, desktop = true, web = true),
                server = Server(ktor = true),
                data = Data(DataStrategy.OFFLINE_FIRST),
            ),
        )

        assertEquals(4, errors.size)
        assertTrue(errors.any { it.contains("schema") })
        assertTrue(errors.any { it.contains("Desktop") })
        assertTrue(errors.any { it.contains("Ktor") })
        assertTrue(errors.any { it.contains("local-only") })
    }

    @Test
    fun `rejects unsafe product identity`() {
        val errors = ManifestValidator.validate(
            validManifest().copy(product = Product("../escape", "not a package")),
        )

        assertEquals(2, errors.size)
    }

    private fun validManifest() = ProjectManifest(
        schema = 1,
        product = Product("daily-board", "com.seraphim.dailyboard"),
        platforms = Platforms(android = true, ios = true),
        server = Server(ktor = false),
        data = Data(DataStrategy.LOCAL_ONLY),
    )
}
```

- [ ] **Step 4: Run tests to verify they fail**

Run:

```bash
./gradlew :tooling:generator:test
```

Expected: compilation FAIL because manifest types and services are undefined.

- [ ] **Step 5: Implement the typed manifest model**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/Manifest.kt`:

```kotlin
package com.seraphim.workbench.generator

data class ProjectManifest(
    val schema: Int,
    val product: Product,
    val platforms: Platforms,
    val server: Server,
    val data: Data,
)

data class Product(val id: String, val packageName: String)

data class Platforms(
    val android: Boolean = false,
    val ios: Boolean = false,
    val desktop: Boolean = false,
    val web: Boolean = false,
)

data class Server(val ktor: Boolean = false)

data class Data(val strategy: DataStrategy)

enum class DataStrategy(val wireName: String) {
    LOCAL_ONLY("local-only"),
    OFFLINE_FIRST("offline-first"),
    REMOTE_FIRST("remote-first");

    companion object {
        fun fromWireName(value: String): DataStrategy =
            entries.firstOrNull { it.wireName == value }
                ?: throw ManifestFormatException("Unknown data.strategy: $value")
    }
}

class ManifestFormatException(message: String) : IllegalArgumentException(message)
```

- [ ] **Step 6: Implement strict YAML loading**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/ManifestLoader.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Path
import kotlin.io.path.inputStream
import org.yaml.snakeyaml.Yaml

object ManifestLoader {
    fun load(path: Path): ProjectManifest {
        val root = path.inputStream().use { input ->
            Yaml().load<Any?>(input).asStringMap("root")
        }
        val product = root.requiredMap("product")
        val platforms = root.requiredMap("platforms")
        val server = root.requiredMap("server")
        val data = root.requiredMap("data")

        return ProjectManifest(
            schema = root.requiredInt("schema"),
            product = Product(
                id = product.requiredString("id"),
                packageName = product.requiredString("package"),
            ),
            platforms = Platforms(
                android = platforms.boolean("android"),
                ios = platforms.boolean("ios"),
                desktop = platforms.boolean("desktop"),
                web = platforms.boolean("web"),
            ),
            server = Server(ktor = server.boolean("ktor")),
            data = Data(DataStrategy.fromWireName(data.requiredString("strategy"))),
        )
    }

    private fun Any?.asStringMap(label: String): Map<String, Any?> {
        val raw = this as? Map<*, *> ?: throw ManifestFormatException("$label must be a map")
        if (raw.keys.any { it !is String }) {
            throw ManifestFormatException("$label keys must be strings")
        }
        @Suppress("UNCHECKED_CAST")
        return raw as Map<String, Any?>
    }

    private fun Map<String, Any?>.requiredMap(key: String): Map<String, Any?> =
        get(key).asStringMap(key)

    private fun Map<String, Any?>.requiredString(key: String): String =
        get(key) as? String ?: throw ManifestFormatException("$key must be a string")

    private fun Map<String, Any?>.requiredInt(key: String): Int =
        get(key) as? Int ?: throw ManifestFormatException("$key must be an integer")

    private fun Map<String, Any?>.boolean(key: String): Boolean = when (val value = get(key)) {
        null -> false
        is Boolean -> value
        else -> throw ManifestFormatException("$key must be a boolean")
    }
}
```

- [ ] **Step 7: Implement Phase 0 semantic validation**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/ManifestValidator.kt`:

```kotlin
package com.seraphim.workbench.generator

object ManifestValidator {
    private val productId = Regex("[a-z][a-z0-9]*(?:-[a-z0-9]+)*")
    private val packageName = Regex("[a-zA-Z_][a-zA-Z0-9_]*(?:\\.[a-zA-Z_][a-zA-Z0-9_]*)+")

    fun validate(manifest: ProjectManifest): List<String> = buildList {
        if (manifest.schema != 1) add("Only manifest schema 1 is supported")
        if (!productId.matches(manifest.product.id)) add("product.id must be lower kebab-case")
        if (!packageName.matches(manifest.product.packageName)) add("product.package must be a JVM package")
        if (!manifest.platforms.android || !manifest.platforms.ios) {
            add("Phase 0 requires Android and iOS")
        }
        if (manifest.platforms.desktop || manifest.platforms.web) {
            add("Desktop and Web are not available until Phase 1")
        }
        if (manifest.server.ktor) add("Ktor is not available until Phase 2")
        if (manifest.data.strategy != DataStrategy.LOCAL_ONLY) {
            add("Phase 0 supports only local-only data")
        }
    }
}
```

- [ ] **Step 8: Run manifest tests**

Run:

```bash
./gradlew :tooling:generator:test --tests '*Manifest*'
```

Expected: all loader and validation tests PASS.

- [ ] **Step 9: Commit the manifest boundary**

```bash
git add settings.gradle.kts tooling/generator
git commit -m "feat: validate workbench project manifests"
```

---

### Task 4: Resolve Templates and Publish Atomically

**Files:**
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/TemplatePlan.kt`
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/TemplateResolver.kt`
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/ProductRenderer.kt`
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/GeneratedProductVerifier.kt`
- Create: `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/TemplateResolverTest.kt`
- Create: `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/ProductRendererTest.kt`

**Interfaces:**
- Produces: `TemplateResolver.resolve(ProjectManifest): TemplatePlan`.
- Produces: `ProductRenderer.render(ProjectManifest, TemplatePlan, Path, Path): Path`.
- Produces: exact tokens `__PRODUCT_ID__`, `__PRODUCT_NAME__`, `__PACKAGE_NAME__`, and `__PACKAGE_PATH__`.
- Consumes: validated Phase-0 manifests and text-only template trees.

- [ ] **Step 1: Write failing resolver tests**

Create `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/TemplateResolverTest.kt`:

```kotlin
package com.seraphim.workbench.generator

import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateResolverTest {
    @Test
    fun `phase zero resolves one deterministic base template`() {
        val plan = TemplateResolver.resolve(
            ProjectManifest(
                1,
                Product("daily-board", "com.seraphim.dailyboard"),
                Platforms(android = true, ios = true),
                Server(),
                Data(DataStrategy.LOCAL_ONLY),
            ),
        )

        assertEquals(listOf("product-base"), plan.templateDirectories)
    }
}
```

- [ ] **Step 2: Write failing renderer tests**

Create `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/ProductRendererTest.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class ProductRendererTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `renders path and content tokens then publishes`() {
        val template = createRequiredTemplateFiles()
        template.resolve("src/__PACKAGE_PATH__").createDirectories()
        template.resolve("src/__PACKAGE_PATH__/Status.kt").writeText(
            "package __PACKAGE_NAME__\nconst val id = \"__PRODUCT_ID__\"",
        )
        val output = directory.resolve("products/daily-board")

        ProductRenderer.render(manifest(), TemplatePlan(listOf("product-base")), directory.resolve("templates"), output)

        val rendered = output.resolve("src/com/seraphim/dailyboard/Status.kt")
        assertTrue(rendered.exists())
        assertEquals(
            "package com.seraphim.dailyboard\nconst val id = \"daily-board\"",
            rendered.readText(),
        )
        assertFalse(directory.resolve("products").toFile().listFiles().orEmpty().any { it.name.startsWith(".daily-board-") })
    }

    @Test
    fun `does not overwrite non-empty output`() {
        val template = createRequiredTemplateFiles()
        template.resolve("README.md").writeText("ok")
        val output = directory.resolve("products/daily-board").createDirectories()
        output.resolve("owned.txt").writeText("keep")

        assertFailsWith<IllegalStateException> {
            ProductRenderer.render(manifest(), TemplatePlan(listOf("product-base")), directory.resolve("templates"), output)
        }
        assertEquals("keep", output.resolve("owned.txt").readText())
    }

    private fun createRequiredTemplateFiles(): Path {
        val template = directory.resolve("templates/product-base").createDirectories()
        listOf(
            "settings.gradle.kts",
            "build.gradle.kts",
            "apps/android/build.gradle.kts",
            "apps/ios/project.yml",
            "shared/domain/build.gradle.kts",
        ).forEach { relative ->
            template.resolve(relative).also { it.parent.createDirectories() }.writeText("generated")
        }
        return template
    }

    private fun manifest() = ProjectManifest(
        1,
        Product("daily-board", "com.seraphim.dailyboard"),
        Platforms(android = true, ios = true),
        Server(),
        Data(DataStrategy.LOCAL_ONLY),
    )
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run:

```bash
./gradlew :tooling:generator:test --tests '*TemplateResolverTest' --tests '*ProductRendererTest'
```

Expected: compilation FAIL because resolver, plan, and renderer types are undefined.

- [ ] **Step 4: Implement deterministic template resolution**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/TemplatePlan.kt`:

```kotlin
package com.seraphim.workbench.generator

data class TemplatePlan(val templateDirectories: List<String>)
```

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/TemplateResolver.kt`:

```kotlin
package com.seraphim.workbench.generator

object TemplateResolver {
    fun resolve(manifest: ProjectManifest): TemplatePlan {
        val errors = ManifestValidator.validate(manifest)
        require(errors.isEmpty()) { errors.joinToString(separator = "\n") }
        return TemplatePlan(templateDirectories = listOf("product-base"))
    }
}
```

- [ ] **Step 5: Implement generated-tree verification**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/GeneratedProductVerifier.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText

object GeneratedProductVerifier {
    private val requiredFiles = listOf(
        "settings.gradle.kts",
        "build.gradle.kts",
        "apps/android/build.gradle.kts",
        "apps/ios/project.yml",
        "shared/domain/build.gradle.kts",
    )

    fun verify(root: Path) {
        requiredFiles.forEach { relative ->
            check(root.resolve(relative).isRegularFile()) { "Missing generated file: $relative" }
        }
        Files.walk(root).use { paths ->
            val unresolved = paths
                .filter { it.isRegularFile() }
                .filter { it.readText().contains("__") }
                .toList()
            check(unresolved.isEmpty()) { "Unresolved template token in: ${unresolved.joinToString()}" }
        }
    }
}
```

- [ ] **Step 6: Implement temporary rendering and atomic publication**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/ProductRenderer.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteExisting
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText

object ProductRenderer {
    fun render(manifest: ProjectManifest, plan: TemplatePlan, templatesRoot: Path, output: Path): Path {
        requireWritableDestination(output)
        output.parent.createDirectories()
        val temporary = Files.createTempDirectory(output.parent, ".${output.name}-")

        try {
            plan.templateDirectories.forEach { templateName ->
                copyTemplate(templatesRoot.resolve(templateName), temporary, tokens(manifest))
            }
            GeneratedProductVerifier.verify(temporary)
            if (output.exists()) output.deleteExisting()
            Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE)
            return output
        } catch (failure: Throwable) {
            temporary.toFile().deleteRecursively()
            throw failure
        }
    }

    private fun requireWritableDestination(output: Path) {
        if (!output.exists()) return
        check(output.isDirectory()) { "Output exists and is not a directory: $output" }
        Files.list(output).use { entries ->
            check(entries.findAny().isEmpty) { "Output directory is not empty: $output" }
        }
    }

    private fun copyTemplate(source: Path, destination: Path, tokens: Map<String, String>) {
        check(source.isDirectory()) { "Template directory does not exist: $source" }
        Files.walk(source).use { paths ->
            paths.sorted().forEach { path ->
                val relative = source.relativize(path)
                val targetRelative = tokens.entries.fold(relative.toString()) { value, token ->
                    value.replace(token.key, token.value)
                }
                val target = destination.resolve(targetRelative)
                when {
                    path.isDirectory() -> target.createDirectories()
                    path.isRegularFile() -> {
                        target.parent.createDirectories()
                        val rendered = tokens.entries.fold(path.readText(StandardCharsets.UTF_8)) { value, token ->
                            value.replace(token.key, token.value)
                        }
                        target.writeText(rendered, StandardCharsets.UTF_8)
                    }
                }
            }
        }
    }

    private fun tokens(manifest: ProjectManifest): Map<String, String> = mapOf(
        "__PRODUCT_ID__" to manifest.product.id,
        "__PRODUCT_NAME__" to manifest.product.id.split('-').joinToString("") { it.replaceFirstChar(Char::uppercase) },
        "__PACKAGE_NAME__" to manifest.product.packageName,
        "__PACKAGE_PATH__" to manifest.product.packageName.replace('.', '/'),
    )
}
```

- [ ] **Step 7: Run resolver and renderer tests**

Run:

```bash
./gradlew :tooling:generator:test --tests '*TemplateResolverTest' --tests '*ProductRendererTest'
```

Expected: all resolver and atomic-publication tests PASS.

- [ ] **Step 8: Commit rendering**

```bash
git add tooling/generator
git commit -m "feat: render workbench products atomically"
```

---

### Task 5: Add the Android+iOS Product Template

**Files:**
- Create: `templates/product-base/project.yaml`
- Create: `templates/product-base/settings.gradle.kts`
- Create: `templates/product-base/build.gradle.kts`
- Create: `templates/product-base/gradle.properties`
- Create: `templates/product-base/shared/domain/build.gradle.kts`
- Create: `templates/product-base/shared/domain/src/commonMain/kotlin/__PACKAGE_PATH__/domain/WorkbenchStatus.kt`
- Create: `templates/product-base/shared/domain/src/commonTest/kotlin/__PACKAGE_PATH__/domain/WorkbenchStatusTest.kt`
- Create: `templates/product-base/apps/android/build.gradle.kts`
- Create: `templates/product-base/apps/android/src/main/AndroidManifest.xml`
- Create: `templates/product-base/apps/android/src/main/res/values/styles.xml`
- Create: `templates/product-base/apps/android/src/main/kotlin/__PACKAGE_PATH__/android/MainActivity.kt`
- Create: `templates/product-base/apps/ios/project.yml`
- Create: `templates/product-base/apps/ios/Sources/__PRODUCT_NAME__App.swift`
- Create: `templates/product-base/apps/ios/Sources/ContentView.swift`
- Create: `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/GeneratorEndToEndTest.kt`

**Interfaces:**
- Produces: a generated composite-ready product using `../../platform-kit`.
- Produces: framework `SharedDomain` for `iosArm64` and `iosSimulatorArm64`.
- Produces: Android application ID `__PACKAGE_NAME__.android` and SwiftUI bundle ID `__PACKAGE_NAME__.ios`.
- Consumes: the four renderer tokens and convention plugin IDs from Tasks 2 and 4.

- [ ] **Step 1: Write the failing end-to-end generation test**

Create `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/GeneratorEndToEndTest.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class GeneratorEndToEndTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `real template generates native UI product`() {
        val repository = repositoryRoot()
        val manifest = ProjectManifest(
            1,
            Product("daily-board", "com.seraphim.dailyboard"),
            Platforms(android = true, ios = true),
            Server(),
            Data(DataStrategy.LOCAL_ONLY),
        )
        val output = directory.resolve("daily-board")

        ProductRenderer.render(manifest, TemplateResolver.resolve(manifest), repository.resolve("templates"), output)

        assertTrue(output.resolve("apps/android/src/main/kotlin/com/seraphim/dailyboard/android/MainActivity.kt").readText().contains("WorkbenchStatus"))
        assertTrue(output.resolve("apps/ios/Sources/ContentView.swift").readText().contains("import SharedDomain"))
        assertTrue(output.resolve("shared/domain/build.gradle.kts").readText().contains("iosSimulatorArm64"))
    }

    private fun repositoryRoot(): Path {
        val current = Path(System.getProperty("user.dir")).toAbsolutePath()
        return generateSequence(current) { it.parent }
            .first { it.resolve("templates/product-base").toFile().isDirectory }
    }
}
```

- [ ] **Step 2: Run the end-to-end test to verify it fails**

Run:

```bash
./gradlew :tooling:generator:test --tests '*GeneratorEndToEndTest'
```

Expected: FAIL because `templates/product-base` does not exist.

- [ ] **Step 3: Add product-level Gradle files and manifest**

Create `templates/product-base/project.yaml`:

```yaml
schema: 1
product:
  id: __PRODUCT_ID__
  package: __PACKAGE_NAME__
platforms:
  android: true
  ios: true
  desktop: false
  web: false
server:
  ktor: false
data:
  strategy: local-only
```

Create `templates/product-base/settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("../../platform-kit")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "__PRODUCT_ID__"
include(":shared:domain", ":apps:android")
```

Create `templates/product-base/build.gradle.kts`:

```kotlin
plugins {
    base
}
```

Create `templates/product-base/gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
org.gradle.configuration-cache=true
org.gradle.caching=true
kotlin.code.style=official
android.useAndroidX=true
android.nonTransitiveRClass=true
android.newDsl=true
android.builtInKotlin=true
```

- [ ] **Step 4: Add the pure shared domain module and test**

Create `templates/product-base/shared/domain/build.gradle.kts`:

```kotlin
plugins {
    id("seraphim.kmp-library")
}

kotlin {
    android {
        namespace = "__PACKAGE_NAME__.domain"
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "SharedDomain"
            isStatic = true
        }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
```

Create
`templates/product-base/shared/domain/src/commonMain/kotlin/__PACKAGE_PATH__/domain/WorkbenchStatus.kt`:

```kotlin
package __PACKAGE_NAME__.domain

class WorkbenchStatus {
    fun message(): String = "__PRODUCT_ID__ ready"
}
```

Create
`templates/product-base/shared/domain/src/commonTest/kotlin/__PACKAGE_PATH__/domain/WorkbenchStatusTest.kt`:

```kotlin
package __PACKAGE_NAME__.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class WorkbenchStatusTest {
    @Test
    fun reportsProductReadiness() {
        assertEquals("__PRODUCT_ID__ ready", WorkbenchStatus().message())
    }
}
```

- [ ] **Step 5: Add the separate Android entry-point module**

Create `templates/product-base/apps/android/build.gradle.kts`:

```kotlin
plugins {
    id("seraphim.android-application")
}

android {
    namespace = "__PACKAGE_NAME__.android"

    defaultConfig {
        applicationId = "__PACKAGE_NAME__.android"
    }
}

dependencies {
    implementation(project(":shared:domain"))
}
```

Create `templates/product-base/apps/android/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="__PRODUCT_ID__"
        android:supportsRtl="true"
        android:theme="@style/AppTheme">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `templates/product-base/apps/android/src/main/res/values/styles.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="AppTheme" parent="android:style/Theme.Material.Light.NoActionBar">
        <item name="android:fontFamily">sans</item>
        <item name="android:colorAccent">#4455AA</item>
    </style>
</resources>
```

Create
`templates/product-base/apps/android/src/main/kotlin/__PACKAGE_PATH__/android/MainActivity.kt`:

```kotlin
package __PACKAGE_NAME__.android

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import __PACKAGE_NAME__.domain.WorkbenchStatus

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = WorkbenchStatus().message() })
    }
}
```

The Phase 0 shell intentionally uses a platform-native `TextView`; Phase 1 replaces this smoke UI
with the independently implemented Jetpack Compose task-board UI.

- [ ] **Step 6: Add the separate SwiftUI/XcodeGen entry point**

Create `templates/product-base/apps/ios/project.yml`:

```yaml
name: __PRODUCT_NAME__
options:
  bundleIdPrefix: __PACKAGE_NAME__
  deploymentTarget:
    iOS: "17.0"
targets:
  __PRODUCT_NAME__:
    type: application
    platform: iOS
    sources:
      - Sources
    settings:
      base:
        PRODUCT_BUNDLE_IDENTIFIER: __PACKAGE_NAME__.ios
        PRODUCT_NAME: __PRODUCT_NAME__
        SWIFT_VERSION: "6.0"
        GENERATE_INFOPLIST_FILE: YES
        FRAMEWORK_SEARCH_PATHS: "$(SRCROOT)/../../shared/domain/build/bin/iosSimulatorArm64/debugFramework"
        OTHER_LDFLAGS: "$(inherited) -framework SharedDomain"
    dependencies:
      - framework: ../../shared/domain/build/bin/iosSimulatorArm64/debugFramework/SharedDomain.framework
        embed: false
```

Create `templates/product-base/apps/ios/Sources/__PRODUCT_NAME__App.swift`:

```swift
import SwiftUI

@main
struct __PRODUCT_NAME__App: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
```

Create `templates/product-base/apps/ios/Sources/ContentView.swift`:

```swift
import SharedDomain
import SwiftUI

struct ContentView: View {
    var body: some View {
        Text(WorkbenchStatus().message())
            .padding()
    }
}
```

- [ ] **Step 7: Run the end-to-end template test**

Run:

```bash
./gradlew :tooling:generator:test --tests '*GeneratorEndToEndTest'
```

Expected: PASS; all tokens are replaced and the Android, iOS, and shared files exist.

- [ ] **Step 8: Commit the Phase 0 product template**

```bash
git add templates tooling/generator/src/test
git commit -m "feat: add native UI Android and iOS template"
```

---

### Task 6: Expose the Gradle Generator and Create the Reference Product

**Files:**
- Create: `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/Main.kt`
- Modify: `build.gradle.kts`
- Create: `project.yaml`
- Generate: `products/daily-board/`
- Test: `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/MainTest.kt`

**Interfaces:**
- Produces: `./gradlew createProduct -Pmanifest=<path> -Poutput=<path>`.
- Produces: process exit `0` on success and non-zero with concise diagnostics on invalid input.
- Consumes: generator runtime classpath, external `templates/`, and schema-v1 manifest.

- [ ] **Step 1: Write failing command-boundary tests**

Create `tooling/generator/src/test/kotlin/com/seraphim/workbench/generator/MainTest.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class MainTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `run generates product from explicit paths`() {
        val repository = repositoryRoot()
        val output = directory.resolve("daily-board")

        val result = GeneratorCommand.run(
            listOf(
                "--manifest", repository.resolve("templates/product-base/project.yaml").toString(),
                "--templates", repository.resolve("templates").toString(),
                "--output", output.toString(),
            ),
        )

        assertEquals(0, result)
        assertTrue(output.resolve("settings.gradle.kts").toFile().isFile)
    }

    @Test
    fun `run rejects invalid manifest without touching output`() {
        val manifest = directory.resolve("invalid.yaml")
        manifest.writeText("schema: 1")
        val output = directory.resolve("product")

        val result = GeneratorCommand.run(
            listOf("--manifest", manifest.toString(), "--templates", directory.toString(), "--output", output.toString()),
        )

        assertEquals(2, result)
        assertTrue(!output.toFile().exists())
    }

    private fun repositoryRoot(): Path {
        val current = Path(System.getProperty("user.dir")).toAbsolutePath()
        return generateSequence(current) { it.parent }
            .first { it.resolve("templates/product-base").toFile().isDirectory }
    }
}
```

- [ ] **Step 2: Run the command tests to verify they fail**

Run:

```bash
./gradlew :tooling:generator:test --tests '*MainTest'
```

Expected: compilation FAIL because `GeneratorCommand` is undefined.

- [ ] **Step 3: Implement the command boundary**

Create `tooling/generator/src/main/kotlin/com/seraphim/workbench/generator/Main.kt`:

```kotlin
package com.seraphim.workbench.generator

import java.nio.file.Path
import kotlin.io.path.Path

fun main(args: Array<String>) {
    kotlin.system.exitProcess(GeneratorCommand.run(args.toList()))
}

object GeneratorCommand {
    fun run(arguments: List<String>): Int = try {
        val options = parse(arguments)
        val manifest = ManifestLoader.load(options.getValue("manifest"))
        val errors = ManifestValidator.validate(manifest)
        if (errors.isNotEmpty()) {
            System.err.println(errors.joinToString(separator = "\n"))
            2
        } else {
            val output = ProductRenderer.render(
                manifest = manifest,
                plan = TemplateResolver.resolve(manifest),
                templatesRoot = options.getValue("templates"),
                output = options.getValue("output"),
            )
            println("Generated ${manifest.product.id} at $output")
            0
        }
    } catch (failure: IllegalArgumentException) {
        System.err.println(failure.message ?: "Invalid generator input")
        2
    } catch (failure: IllegalStateException) {
        System.err.println(failure.message ?: "Generation failed")
        3
    }

    private fun parse(arguments: List<String>): Map<String, Path> {
        require(arguments.size == 6) { usage() }
        val pairs = arguments.chunked(2).associate { pair ->
            require(pair.size == 2 && pair[0].startsWith("--")) { usage() }
            pair[0].removePrefix("--") to Path(pair[1]).toAbsolutePath().normalize()
        }
        require(pairs.keys == setOf("manifest", "templates", "output")) { usage() }
        return pairs
    }

    private fun usage(): String =
        "Usage: --manifest <project.yaml> --templates <templates-dir> --output <empty-dir>"
}
```

- [ ] **Step 4: Run command tests**

Run:

```bash
./gradlew :tooling:generator:test --tests '*MainTest'
```

Expected: both command-boundary tests PASS.

- [ ] **Step 5: Register the root Gradle entry point**

Replace `build.gradle.kts` with:

```kotlin
plugins {
    base
}

val generatorRuntime by configurations.creating

dependencies {
    generatorRuntime(project(":tooling:generator"))
}

tasks.register<JavaExec>("createProduct") {
    group = "workbench"
    description = "Generates a validated product into an empty directory"
    classpath = generatorRuntime
    mainClass.set("com.seraphim.workbench.generator.MainKt")
    args(
        "--manifest",
        providers.gradleProperty("manifest").orElse("project.yaml").get(),
        "--templates",
        layout.projectDirectory.dir("templates").asFile.absolutePath,
        "--output",
        providers.gradleProperty("output").orElse("products/daily-board").get(),
    )
}
```

- [ ] **Step 6: Add the reference-product manifest**

Create `project.yaml`:

```yaml
schema: 1
product:
  id: daily-board
  package: com.seraphim.dailyboard
platforms:
  android: true
  ios: true
  desktop: false
  web: false
server:
  ktor: false
data:
  strategy: local-only
```

- [ ] **Step 7: Generate the reference product**

Run:

```bash
./gradlew createProduct -Pmanifest=project.yaml -Poutput=products/daily-board
```

Expected: `Generated daily-board at .../products/daily-board`; no unresolved `__...__` token is
present.

- [ ] **Step 8: Build and test shared/Android output**

Run:

```bash
./gradlew -p products/daily-board :shared:domain:allTests :apps:android:assembleDebug
```

Expected: `BUILD SUCCESSFUL`; `apps/android/build/outputs/apk/debug/android-debug.apk` exists.

- [ ] **Step 9: Verify non-overwrite behavior through the public task**

Run:

```bash
./gradlew createProduct -Pmanifest=project.yaml -Poutput=products/daily-board
```

Expected: task FAILS with `Output directory is not empty`; the existing generated product remains
unchanged.

- [ ] **Step 10: Commit the entry point and reference product**

```bash
git add build.gradle.kts project.yaml products/daily-board tooling/generator
git commit -m "feat: generate daily board reference product"
```

---

### Task 7: Verify iOS Generation and Native Build

**Files:**
- Create: `products/daily-board/apps/ios/README.md`
- Modify: `README.md`
- Verify: `products/daily-board/apps/ios/project.yml`
- Verify: `products/daily-board/shared/domain/build.gradle.kts`

**Interfaces:**
- Produces: reproducible `xcodegen` and `xcodebuild` commands for the generated SwiftUI app.
- Consumes: `SharedDomain.framework` from `iosSimulatorArm64` and XcodeGen available on `PATH`.

- [ ] **Step 1: Link the iOS simulator framework**

Run on macOS with Xcode 26.4.1 selected:

```bash
./gradlew -p products/daily-board :shared:domain:linkDebugFrameworkIosSimulatorArm64
```

Expected: `SharedDomain.framework` exists at
`products/daily-board/shared/domain/build/bin/iosSimulatorArm64/debugFramework/SharedDomain.framework`.

- [ ] **Step 2: Generate the Xcode project**

Run:

```bash
xcodegen generate --spec products/daily-board/apps/ios/project.yml
```

Expected: `products/daily-board/apps/ios/DailyBoard.xcodeproj` is created.

- [ ] **Step 3: Build the SwiftUI application**

Run:

```bash
xcodebuild \
  -project products/daily-board/apps/ios/DailyBoard.xcodeproj \
  -scheme DailyBoard \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO \
  build
```

Expected: `** BUILD SUCCEEDED **` and Swift resolves `WorkbenchStatus` from `SharedDomain`.

- [ ] **Step 4: Document the generated iOS workflow**

Create `products/daily-board/apps/ios/README.md`:

```markdown
# iOS entry point

The SwiftUI application is independent from every other platform UI. Generate its Xcode project
after linking the KMP framework:

```bash
../../../../gradlew -p ../.. :shared:domain:linkDebugFrameworkIosSimulatorArm64
xcodegen generate --spec project.yml
open DailyBoard.xcodeproj
```

`project.yml` is the source of truth. Generated `.xcodeproj` files are not committed.
```

Add this prerequisite section to root `README.md`:

```markdown
## Phase 0 prerequisites

- JDK 17
- Android SDK 37
- Xcode 26.4.1 on macOS
- XcodeGen for materializing the generated SwiftUI project
```

- [ ] **Step 5: Confirm generated Xcode state is ignored**

Run:

```bash
git status --short
```

Expected: no generated `DailyBoard.xcodeproj` files appear; only the two README changes are
uncommitted.

- [ ] **Step 6: Commit iOS build documentation**

```bash
git add README.md products/daily-board/apps/ios/README.md
git commit -m "docs: document generated iOS build"
```

---

### Task 8: Add Clean-Generation CI and Phase 0 Acceptance Checks

**Files:**
- Create: `.github/workflows/verify-workbench.yml`
- Create: `scripts/verify-generated-product.sh`
- Modify: `README.md`

**Interfaces:**
- Produces: Linux generator/Android verification and macOS iOS verification.
- Produces: one local command, `scripts/verify-generated-product.sh`, matching CI generation checks.
- Consumes: root Gradle generator entry point and generated product build interfaces.

- [ ] **Step 1: Write the local acceptance script**

Create `scripts/verify-generated-product.sh`:

```bash
#!/usr/bin/env bash
set -euo pipefail

repository_root="$(cd "$(dirname "$0")/.." && pwd)"
fixture_root="$repository_root/build/generated-ci"

rm -rf "$fixture_root"
"$repository_root/gradlew" \
  -p "$repository_root" \
  createProduct \
  -Pmanifest="$repository_root/project.yaml" \
  -Poutput="$fixture_root"
"$repository_root/gradlew" \
  -p "$fixture_root" \
  :shared:domain:allTests \
  :apps:android:assembleDebug
```

Make it executable:

```bash
chmod +x scripts/verify-generated-product.sh
```

- [ ] **Step 2: Run the script before CI exists**

Run:

```bash
scripts/verify-generated-product.sh
```

Expected: the clean product is regenerated under `build/generated-ci`; shared tests and Android
assembly PASS.

- [ ] **Step 3: Add the CI workflow**

Create `.github/workflows/verify-workbench.yml`:

```yaml
name: Verify workbench

on:
  pull_request:
  push:
    branches: [master]

permissions:
  contents: read

jobs:
  generator-and-android:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v6
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: "17"
      - uses: android-actions/setup-android@v3
      - name: Install Android SDK 37
        run: sdkmanager "platforms;android-37" "build-tools;36.0.0"
      - uses: gradle/actions/setup-gradle@v6
      - name: Test build conventions
        run: ./gradlew -p platform-kit test
      - name: Test generator
        run: ./gradlew :tooling:generator:test
      - name: Generate and build clean product
        run: scripts/verify-generated-product.sh

  ios:
    runs-on: macos-26
    steps:
      - uses: actions/checkout@v6
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: "17"
      - uses: gradle/actions/setup-gradle@v6
      - name: Install XcodeGen
        run: brew install xcodegen
      - name: Generate clean product
        run: ./gradlew createProduct -Pmanifest=project.yaml -Poutput=build/generated-ios
      - name: Link shared framework
        run: ./gradlew -p build/generated-ios :shared:domain:linkDebugFrameworkIosSimulatorArm64
      - name: Generate Xcode project
        run: xcodegen generate --spec build/generated-ios/apps/ios/project.yml
      - name: Build SwiftUI app
        run: >-
          xcodebuild
          -project build/generated-ios/apps/ios/DailyBoard.xcodeproj
          -scheme DailyBoard
          -sdk iphonesimulator
          -destination 'generic/platform=iOS Simulator'
          CODE_SIGNING_ALLOWED=NO
          build
```

- [ ] **Step 4: Add acceptance commands to the README**

Append to `README.md`:

```markdown
## Verify Phase 0

```bash
./gradlew -p platform-kit test
./gradlew :tooling:generator:test
scripts/verify-generated-product.sh
./gradlew -p products/daily-board :shared:domain:allTests :apps:android:assembleDebug
```

On macOS, also link the simulator framework and run the XcodeGen/xcodebuild commands documented in
`products/daily-board/apps/ios/README.md`.
```

- [ ] **Step 5: Run all local non-Xcode checks**

Run:

```bash
./gradlew -p platform-kit test
./gradlew :tooling:generator:test
scripts/verify-generated-product.sh
./gradlew -p products/daily-board :shared:domain:allTests :apps:android:assembleDebug
```

Expected: every command exits `0`; tests PASS; both generated and reference Android APKs build.

- [ ] **Step 6: Run the final repository hygiene check**

Run:

```bash
git diff --check
git status --short
rg -n '__[A-Z_]+__' products/daily-board tooling platform-kit || true
```

Expected: no whitespace errors; no unexpected files; no unresolved template tokens outside
`templates/product-base`.

- [ ] **Step 7: Commit CI and acceptance verification**

```bash
git add .github/workflows/verify-workbench.yml scripts/verify-generated-product.sh README.md
git commit -m "ci: verify generated KMP products"
```

- [ ] **Step 8: Record Phase 0 completion evidence**

Run:

```bash
git log --oneline -8
git status --short
```

Expected: the Phase 0 task commits are present and the worktree is clean. Capture the successful
local command output and the GitHub Actions run URL in the implementation handoff; do not claim
Phase 0 complete until both CI jobs pass.

---

## Phase 0 Completion Boundary

Phase 0 is complete only when all eight tasks are committed, all local checks pass, and both CI jobs
pass. The implementation must stop at that point for architecture review. Phase 1 receives a new
plan for Desktop, Web/Wasm, the four native UI task-board shells, local persistence, and standalone
CLI export based on the verified APIs produced here.
