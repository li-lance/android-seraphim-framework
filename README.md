# Seraphim Framework

> 基于 Kotlin Multiplatform 的基础库。网络与可选 GET 缓存支持 Android、iOS 和 Web。

## 项目简介

当前仓库提供网络、数据库、国际化、键值存储、日志、权限和工具库，以及可直接启动的
[Pokédex Android 应用](apps/pokemon-android/)。各产品可以复用这些模块和
[构建约定](build-logic/README.md)。

## 开发原则

**先在 Android 上开发和验收功能。KMP 共享功能需要在其支持的每一端验证。**

- [项目架构与跨端验证](docs/architecture.md) 说明模块边界、依赖方向、各端测试命令和验证记录。
- [Android 开发指南](docs/android-development.md) 从首次运行 Pokédex 开始，介绍 Compose 页面、依赖接入和设备验收。

## 技术栈

| 类别             | 技术选型                                  | 版本           |
|------------------|-------------------------------------------|----------------|
| **语言**         | Kotlin (Multiplatform)                    | 2.5.0          |
| **Android 构建** | AGP (Android Gradle Plugin)               | 9.4.1          |
| **UI 框架**      | Jetpack Compose + Material3               | BOM 2026.12.00 |
| **依赖注入**     | Koin（示例应用使用 DSL）                  | 4.2.2          |
| **网络请求**     | Ktor (多平台 HTTP 客户端)                 | 3.6.3          |
| **本地数据库**   | Room (KMP, Bundled SQLite)                | 2.8.5          |
| **KV 存储**      | 腾讯 MMKV KMP                             | 2.5.0          |
| **国际化**       | MOKO Resources                            | 0.27.1         |
| **序列化**       | Kotlinx Serialization                     | 1.13.0         |
| **协程**         | Kotlinx Coroutines                        | 1.11.0         |
| **图片加载**     | Coil                                      | 2.7.0          |
| **导航**         | Jetpack Navigation + Compose Destinations | 2.10.2         |
| **API 代码生成** | OpenAPI Generator                         | 7.28.0         |
| **代码格式化**   | Spotless + ktlint                         | 8.12.0 / 1.8.0 |
| **测试**         | JUnit4, Robolectric, Roborazzi (截图测试) | —              |
| **覆盖率**       | Jacoco                                    | 0.8.16         |
| **Firebase**     | Analytics, Crashlytics, Performance       | BOM 35.3.0     |
| **构建工具**     | Gradle (Kotlin DSL)                       | 9.6.0 / JDK 21 |

---

## 模块总览

`shared/` 下的库按需开启平台目标。`android/core/` 存放仅依赖 Android 平台的模块。

| Gradle 路径                                   | Kotlin 包名                                 | 用途                                       |
|-----------------------------------------------|---------------------------------------------|--------------------------------------------|
| `:apps:pokemon-android`                       | `com.seraphim.android.pokemon`              | Pokédex Android 入口与 Compose 首页        |
| `:apps:pokemon-bootstrap`                     | `com.seraphim.pokemon.bootstrap`            | Koin 组装、图鉴列表请求、Swift 和 Web 入口 |
| `:shared:network`                             | `com.seraphim.shared.network`               | Ktor 客户端、响应解析、按接口声明 GET 缓存 |
| `:shared:network-cache`                       | `com.seraphim.shared.network.cache`         | 可选的 Room、IndexedDB 和内存缓存实现      |
| `:shared:database`                            | `com.seraphim.shared.database`              | Room 数据库工厂和 SQLite 驱动配置          |
| [`:shared:i18n`](shared/i18n/README.md)       | `com.seraphim.shared.i18n`                  | Android、iOS 和 Web 的共享文案与语言配置   |
| [`:shared:logging`](shared/logging/README.md) | `com.seraphim.shared.logging`               | 跨端日志、输出控制和敏感信息过滤           |
| `:shared:storage`                             | `com.seraphim.shared.storage`               | MMKV 初始化、类型化键值读写和 Flow 订阅    |
| `:shared:utils`                               | `com.seraphim.shared.utils`                 | 空值处理、类型转换和单位换算               |
| `:android:core:logging`                       | `com.seraphim.android.core.logging`         | Android 日志初始化和文件写入               |
| `:android:core:permissions`                   | `com.seraphim.android.core.permissions`     | Android 运行时权限管理                     |
| `:android:core:storage-compose`               | `com.seraphim.android.core.storage.compose` | 在 Compose 中按生命周期订阅键值            |
| `:android:core:theme`                         | `com.seraphim.android.core.theme`           | Pokédex 明暗主题与属性配色                 |
| `:android:core:ui-components`                 | `com.seraphim.android.core.ui.components`   | Android Compose 组件库，导出主题模块       |

### 接入与迁移

使用方需要同时更新 Gradle 的 `project(...)` 依赖路径和 Kotlin 导入。数据库与键值存储可以分别依赖。
使用方式如下。

- **网络**使用 `NetworkClient.get<DTO>()`，默认跳过应用缓存。需要缓存的 GET 显式添加 `cache { }`。 旧的
  `receiveBffResult<DTO>()` 仍可使用。详见[网络与缓存接入](shared/network/README.md)。
- **数据库**在 Android 端使用 `AndroidDatabaseFactory(context)`，在 iOS 端使用
  `NativeDatabaseFactory.forDatabase<AppDatabase>()`。将对应工厂传给
  `DatabaseBuilder.build(factory, AppDatabase::class, "app.db")`。具体数据库和 Room 生成代码由使用方提供。
- **键值存储**在 Android 的 `Application.onCreate()` 调用 `initMMKV(this)`，iOS 在启动时从主线程调用
  `initMMKV()`。
- **工具库**提供 `defaultIfNull()`、`defaultIfEmpty()` 和 `unitconversion` 子包。
- **权限**通过 `SeraphimPermissionRequestContract` 发起请求。权限 Activity 已在库的清单中声明。

### MMKV 与 Compose

共享代码依赖 `:shared:storage`，通过 `KvStore` 读写。Android Compose 应用可直接依赖
`:android:core:storage-compose`
，它已导出共享存储模块。[示例应用](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonApplication.kt)
在 Koin 中使用 `single<KvStore> { defaultKvStore }`，也可以将实例直接传给使用方。

```kotlin
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.seraphim.android.core.storage.compose.collectAsStateWithLifecycle
import com.seraphim.shared.storage.KvKey
import com.seraphim.shared.storage.KvStore

@Composable
fun ThemeSwitch(store: KvStore) {
    val key = KvKey("appearance.dark", isSystemInDarkTheme())
    val dark by store.collectAsStateWithLifecycle(key)
    Switch(checked = dark, onCheckedChange = { store[key] = it })
}
```

`store[key]` 同步读取，`store.observe(key)` 返回 `Flow`。键不存在时使用默认值，例如 `store.remove(key)`
后主题恢复为跟随系统。同一个键名应固定使用一种类型，支持 `Boolean`、`Int`、`Long`、`Float`、`Double` 和
`String`。 旧的 `safeKvSave()`、`safeKvGet()`、`kvRemove()`、`kvContains()`、`kvClearAll()` 共用默认实例。
订阅只跟踪经该实例发起的变更，直接调用原生 SDK 或跨进程写入不会主动通知。写入失败会抛出
`IllegalStateException`。

从携程封装迁移时保留默认目录和默认实例。发布前请用存量安装包验证升级读取。
[腾讯官方 KMP 2.5.0](https://github.com/Tencent/MMKV/wiki/kotlin_multiplatform) 仍为实验性版本， 要求
64 位 Android 和 iOS 15+。iOS 的 KLIB 已包含 MMKV Core，请移除同一二进制中单独链接的 MMKV Pod 或
SwiftPM 依赖。

---

## 构建系统

### Convention Plugins（约定插件）

[build-logic/convention](build-logic/README.md) 提供以下插件。框架和使用它的产品按模块选择所需配置。

| 插件 ID                                 | 用途                                                                     |
|-----------------------------------------|--------------------------------------------------------------------------|
| `seraphim.root`                         | 根构建脚本格式化和模块依赖图                                             |
| `seraphim.android.application`          | Android Application 基础配置（compileSdk、minSdk、Lint、APK 元数据校验） |
| `seraphim.android.application.compose`  | 为 Application 模块启用 Jetpack Compose                                  |
| `seraphim.android.application.firebase` | 集成 Firebase Analytics / Crashlytics / Performance                      |
| `seraphim.android.application.flavors`  | 配置 demo / prod 产品变体                                                |
| `seraphim.android.application.jacoco`   | Application 模块代码覆盖率                                               |
| `seraphim.android.library`              | Android Library 基础配置                                                 |
| `seraphim.android.library.compose`      | 为 Library 模块启用 Jetpack Compose                                      |
| `seraphim.android.library.jacoco`       | Library 模块代码覆盖率                                                   |
| `seraphim.android.feature.api`          | 功能导航契约与序列化                                                     |
| `seraphim.android.feature.impl`         | 功能实现、Hilt、Lifecycle 与 Navigation 3                                |
| `seraphim.android.feature`              | Feature 模块（自动引入 Hilt + 序列化 + 导航）                            |
| `seraphim.android.room`                 | Room 数据库配置（KSP + 自动迁移）                                        |
| `seraphim.android.lint`                 | Lint 检查配置（XML + SARIF 报告）                                        |
| `seraphim.android.test`                 | 测试模块配置                                                             |
| `seraphim.hilt`                         | Hilt 依赖注入（支持 JVM 与 Android）                                     |
| `seraphim.koin`                         | Koin 依赖注入（支持 KSP 注解处理）                                       |
| `seraphim.jvm.library`                  | 纯 JVM/Kotlin 库                                                         |
| `seraphim.kotlin.multiplatform.library` | KMP 库配置（Android、iOS 真机和 Apple Silicon 模拟器）                   |
| `seraphim.openapi.generator`            | OpenAPI 代码生成（Kotlin 多平台客户端）                                  |
| `seraphim.spring.boot`                  | Spring Boot 服务端配置                                                   |
| `seraphim.vmaven`                       | Maven 发布与 GitHub Packages 配置                                        |

### SDK 版本

| 配置项               | 值   |
|----------------------|------|
| compileSdk           | 37.1 |
| targetSdk            | 36   |
| minSdk               | 28   |
| JVM Target (Android) | 11   |
| JVM Toolchain (KMP)  | 21   |

### KMP 目标平台

| 平台    | Target                                                        |
|---------|---------------------------------------------------------------|
| Android | `android { ... }`                                             |
| iOS     | `iosArm64()`, `iosSimulatorArm64()`                           |
| Web     | 网络、缓存、国际化、日志和产品入口使用 `wasmJs { browser() }` |

### 多仓管理

项目支持通过 Google `repo` 工具进行多仓管理（`manifests/default.xml`），可将 `build-logic`、`gradle`、
`shared/utils`、`android/core/permissions` 等模块拆分为独立 Git 仓库。

---

## 环境要求

| 依赖               | 最低版本                                            |
|--------------------|-----------------------------------------------------|
| **JDK**            | 17+（推荐 21，Gradle Daemon 使用 JetBrains JDK 21） |
| **Android Studio** | 需支持 AGP 9.4.1                                    |
| **Gradle**         | 使用项目自带 Wrapper（`gradlew`）                   |
| **Android SDK**    | API 37.1 (compileSdk)                               |

---

## 快速开始

先按 [多仓清单](manifests/default.xml) 准备 `build-logic`、`gradle`、`shared/utils` 和
`android/core/permissions` 工作树。 在 Android Studio 同步后，选择 `pokemon-android` 运行。也可以在根目录执行以下命令。

### Pokédex Android

应用 ID 沿用 `com.seraphim.pokemon`。当前首页离线展示空图鉴，支持中文和英文。
首页与主题按钮使用 [MOKO 共享文案](shared/i18n/README.md)。Android 13 及以上可在系统设置中单独选择应用语言。
主题默认跟随系统，可在右上角切换。MMKV 保存用户的选择，旋转屏幕或重启应用后仍然生效。

```bash
# 构建调试 APK
./gradlew :apps:pokemon-android:assembleDebug

# 使用已连接的设备或模拟器安装、启动
./gradlew :apps:pokemon-android:installDebug
adb shell am start -n com.seraphim.pokemon/com.seraphim.android.pokemon.MainActivity

# 验证首页和主题状态恢复
./gradlew :apps:pokemon-android:connectedDebugAndroidTest
```

### 框架构建与检查

```bash
# 检查约定插件并运行测试
./gradlew -p build-logic :convention:check

# 构建 Android 库和 KMP 模块的 Android 目标
./gradlew :android:core:permissions:assembleDebug :android:core:storage-compose:assembleDebug compileAndroidMain

# 在安装 Xcode 的 macOS 上编译 KMP 库的 iOS 目标
./gradlew compileKotlinIosArm64 compileKotlinIosSimulatorArm64

# 在 Apple Silicon 模拟器上验证 MMKV 读写和 Flow 订阅
./gradlew :shared:storage:iosSimulatorArm64Test

# 检查构建脚本、约定插件和所有模块的格式
./gradlew spotlessCheck

# 为各模块生成 Mermaid 依赖图
./gradlew graphDump
```

## 代码规范

- Android Studio 和 Spotless 调用的 ktlint 共用根目录的 [.editorconfig](.editorconfig)。在这里调整 Kotlin
  格式和规则例外。[Spotless 约定插件](build-logic/convention/src/main/kotlin/com/seraphim/plugin/Spotless.kt)
  负责选择检查范围和版本目录中的 ktlint 版本。
- `./gradlew spotlessCheck` 检查所有模块，`./gradlew :shared:network:spotlessApply` 可按模块修复格式。
- `seraphim.android.lint` 统一配置 Lint，输出 XML 和 SARIF 报告。

---

## 许可证

```
Copyright 2024 The Seraphim Framework Authors

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
