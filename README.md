# Seraphim Framework

Seraphim 提供可按需接入的 Kotlin Multiplatform 基础库，涵盖网络、缓存、存储、国际化和日志。随附的 [Pokédex Android 应用](apps/pokemon-android/) 使用 Jetpack Compose 构建，支持离线浏览图鉴、搜索和收藏。

[快速开始](#快速开始) · [模块索引](#模块索引) · [开发与验证](#开发与验证) · [Android 指南](docs/android-development.md)

## Pokédex 效果图

应用内置 **1,025 条图鉴记录**。首页默认展示 16 只精选宝可梦，在「探索」中可以浏览全部条目，也可以用中文名、英文名或编号搜索。点击截图可查看原图。

| 今日宝可梦 | 能力雷达图 | 进化对比 |
| :---: | :---: | :---: |
| [![浅色首页，展示皮卡丘推荐卡、属性筛选和双列图鉴](docs/screenshots/home-light.webp)](docs/screenshots/home-light.webp) | [![妙蛙种子的六项种族值及进化家族总和对比](docs/screenshots/stats-light.webp)](docs/screenshots/stats-light.webp) | [![在妙蛙种子的进化路线中选择妙蛙花，查看能力变化](docs/screenshots/evolution-light.webp)](docs/screenshots/evolution-light.webp) |

| 快捷预览 | 精灵资料 | 属性克制 |
| :---: | :---: | :---: |
| [![深色首页，长按妙蛙种子后展开底部预览面板](docs/screenshots/preview-dark.webp)](docs/screenshots/preview-dark.webp) | [![深色模式下皮卡丘的图鉴介绍、身高、体重和能力条](docs/screenshots/pikachu-dark.webp)](docs/screenshots/pikachu-dark.webp) | [![妙蛙种子面对 18 种属性攻击时的伤害倍率](docs/screenshots/matchups-dark.webp)](docs/screenshots/matchups-dark.webp) |

[详情转场录屏（MP4，16 秒）](docs/screenshots/detail-transition.mp4) · [共享元素实现](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/ui/DetailMotion.kt)

- **抽卡与预览**　左滑今日卡片或点击「随机一只」翻出下一张。轻触卡片进入详情，长按可先查看摘要、加入收藏。
- **完整详情示例**　打开妙蛙种子 `#0001`，可切换资料、能力、克制、进化和招式。在进化页点名称对比能力，点头像进入对应详情。其他条目提供基础资料和六项种族值。
- **主题与通知**　在「我的」切换深浅色或开启「每日宝可梦」。应用默认跟随系统主题，支持中文和英文。点击每日通知可直接打开对应详情。

## 快速开始

### 1. 准备工作区

首次检出需要 Git、Google 的 `repo` 工具和 GitHub SSH 访问权限。先克隆主仓库，再按[多仓清单](manifests/default.xml)同步独立工作树。已有完整工作区可跳过此步。

```sh
git clone git@github.com:li-lance/android-seraphim-framework.git
cd android-seraphim-framework
repo init -u git@github.com:li-lance/android-seraphim-framework.git -b master -m manifests/default.xml
repo sync -j4
```

同步后检查根目录下的 `build-logic/`、`gradle/`、`shared/utils/` 和 `android/core/permissions/`。

### 2. 配置 Android 环境

| 项目 | 配置 |
| --- | --- |
| 构建工具 | 使用仓库的 Gradle Wrapper。启动 Gradle 至少需要 JDK 17，Daemon 使用 JetBrains JDK 21。 |
| Android Studio | 使用支持 AGP 9.4.1 的版本，打开包含 `settings.gradle.kts` 的根目录。 |
| Android SDK | 安装 API 37.1 和 Platform Tools，配置 SDK 路径。当前 `targetSdk` 为 36。 |
| 运行设备 | 64 位 Android 真机或模拟器，最低 API 28。建议 API 33 及以上，便于验证通知权限和应用语言。 |

### 3. 构建并启动

Android Studio 同步后，选择 `pokemon-android` 的 `debug` 变体运行。也可以在根目录执行下列命令。命令行示例假设 `adb` 已加入 PATH，且只连接了一台设备。

```sh
./gradlew :apps:pokemon-android:assembleDebug
adb devices
./gradlew :apps:pokemon-android:installDebug
adb shell am start -W -n com.seraphim.pokemon/com.seraphim.android.pokemon.MainActivity
```

调试包位于 `apps/pokemon-android/build/outputs/apk/debug/pokemon-android-debug.apk`。遇到同步或设备连接问题，可查阅[常见问题](docs/android-development.md#常见问题)。

## 模块索引

完整图鉴界面运行在 Android 上。iOS 和 Web 提供共享逻辑的调用入口与测试。下表按 Gradle 路径前缀分组，各端支持范围见[架构与跨端验证](docs/architecture.md)。

| 应用与产品层 `:apps` | 功能与入口 |
| --- | --- |
| [`pokemon-android`](apps/pokemon-android/) | Compose [首页](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/ui/PokemonHomeScreen.kt)与[详情](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/ui/PokemonDetailScreen.kt)、Coil 图片加载、WorkManager [每日提醒](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/DailyPokemon.kt) |
| [`pokemon-bootstrap`](apps/pokemon-bootstrap/) | Koin 组装、[图鉴分页与刷新](apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/PokemonCatalog.kt)、Swift 和 Web 调用入口 |

| Android 基础库 `:android:core` | 功能与入口 |
| --- | --- |
| [`framework`](android/core/framework/) · [`navigation`](android/core/navigation/) | [页面状态与请求生命周期](docs/android-navigation-and-state.md)、[Navigation 3 路由与返回栈](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonNavigation.kt) |
| [`theme`](android/core/theme/README.md) · [`ui-components`](android/core/ui-components/README.md) | 明暗主题、属性配色、按钮、弹窗、底部面板、状态页和 Lottie 加载动画 |
| [`permissions`](https://github.com/li-lance/permissions) · [`logging`](android/core/logging/) · [`storage-compose`](android/core/storage-compose/) | [通知权限请求](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/MainActivity.kt)、日志落盘、按生命周期订阅键值变化 |

| 跨端基础库 `:shared` | 功能与入口 |
| --- | --- |
| [`network`](shared/network/README.md) · [`network-cache`](shared/network-cache/) | Ktor 请求与可选 GET 缓存。移动端使用 Room，浏览器使用 IndexedDB |
| [`database`](shared/database/) · [`storage`](shared/storage/) | Room 数据库工厂、SQLite 驱动、MMKV 键值读写与 Flow 订阅 |
| [`i18n`](shared/i18n/README.md) · [`logging`](shared/logging/README.md) · [`utils`](https://github.com/li-lance/utils) | MOKO 资源、日志与敏感信息过滤、空值处理及单位换算 |

模块注册见 [settings.gradle.kts](settings.gradle.kts)。构建配置由[约定插件](https://github.com/li-lance/build-logic)和[版本目录](https://github.com/li-lance/gradle/blob/master/libs.versions.toml)统一管理。

<details>
<summary>接入说明 · 网络缓存、数据库与运行时权限</summary>

- **网络缓存**　`NetworkClient.get<T>()` 默认跳过应用缓存。需要缓存时，在请求里声明 `cache { }`。图鉴列表的缓存时长和强制刷新选项由产品层设置，具体用法见[缓存策略](shared/network/README.md#缓存与失效)。
- **数据库**　Android 使用 `AndroidDatabaseFactory(context)`，iOS 使用 `NativeDatabaseFactory.forDatabase<AppDatabase>()`。把平台工厂传给 [`DatabaseBuilder.build(factory, AppDatabase::class, "app.db")`](shared/database/src/commonMain/kotlin/com/seraphim/shared/database/DatabaseBuilder.kt)。应用负责定义具体的 Room 数据库。
- **运行时权限**　通过 `SeraphimPermissionRequestContract` 请求权限。Pokédex 在用户确认开启每日提醒后再请求通知权限，相关场景见[通知设置测试](apps/pokemon-android/src/androidTest/kotlin/com/seraphim/android/pokemon/NotificationPreferenceTest.kt)。

</details>

<details>
<summary>接入示例 · 在 Compose 中保存主题偏好</summary>

Android 应用依赖 `:android:core:storage-compose` 即可使用共享的 `KvStore`。在 `Application.onCreate()` 中调用 `initMMKV(this)`，再将 `defaultKvStore` 注入页面。示例见 [PokemonApplication.kt](apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonApplication.kt)。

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

`store[key]` 同步读取，`store.observe(key)` 返回 Flow。调用 `store.remove(key)` 后，开关恢复为系统主题。每个键名对应一种固定类型，订阅只跟踪同一实例发起的变更。旧的 `safeKvSave()`、`safeKvGet()` 等函数与新接口共用默认实例。

iOS 在主线程调用 `initMMKV()`。项目使用的 MMKV KMP 已包含 MMKV Core，迁移时请检查重复链接，并用存量安装包验证升级后的数据读取。

</details>

## 开发与验证

先在 Android 上验收实际交互。修改 KMP 共享行为时，按[平台验证矩阵](docs/architecture.md#哪些端需要验证)在所有受影响的平台验证相同输入下的结果和副作用。

```sh
# 全仓格式检查与 Android Lint
./gradlew spotlessCheck :apps:pokemon-android:lintDebug

# 页面状态与返回栈单元测试
./gradlew :android:core:framework:testDebugUnitTest :android:core:navigation:testDebugUnitTest

# 在测试设备或模拟器上运行图鉴交互测试
./gradlew :apps:pokemon-android:connectedDebugAndroidTest
```

[详情导航测试](apps/pokemon-android/src/androidTest/kotlin/com/seraphim/android/pokemon/DetailNavigationTest.kt)覆盖原画的移动和缩放、返回原卡、进化对比状态恢复及收藏同步。设备测试报告位于 `apps/pokemon-android/build/reports/androidTests/connected/debug/index.html`。

- 共享模块的 Android、iOS 和 Web 测试命令见[跨端验证步骤](docs/architecture.md#如何验证共享功能)。
- 格式规则见 [.editorconfig](.editorconfig)。按模块修复可运行 `./gradlew :shared:network:spotlessApply`，之后重新执行全仓检查。
- 修改构建插件时运行 `./gradlew -p build-logic :convention:check`。生成模块依赖图可运行 `./gradlew graphDump`。

## 许可证与素材

Copyright 2024 The Seraphim Framework Authors

框架代码采用 [Apache License 2.0](LICENSE)。图鉴数据、原画、图标和叫声的来源见[数据与图片](docs/android-navigation-and-state.md#数据与图片)。Pokémon 相关名称和素材归各自权利人所有。Nunito 字体许可见 [OFL](apps/pokemon-android/src/main/assets/licenses/Nunito-OFL.txt)。
