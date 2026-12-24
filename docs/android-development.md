# Android 开发指南

[项目首页](../README.md) · [项目架构与跨端验证](architecture.md) · [构建插件](../build-logic/README.md)

**先让 Android 用户能够完成目标操作，再逐端验证其中的 KMP 共享功能。** 只改 Android 页面时，在 Android
验收。改到 `shared/` 或 `apps/pokemon-bootstrap/` 时，按[验证矩阵](architecture.md#哪些端需要验证)
列出受影响的平台。

## 第一次运行

在 Android Studio 中打开包含 [settings.gradle.kts](../settings.gradle.kts) 和 `gradlew`
的仓库根目录。以下命令都从这里执行。

| 准备项      | 当前项目设置                                                                                                                             |
|-------------|------------------------------------------------------------------------------------------------------------------------------------------|
| 多仓工作树  | 根据 [manifest](../manifests/default.xml) 确认 `build-logic/`、`gradle/`、`shared/utils/`、`android/core/permissions/` 均已就位          |
| Gradle      | 使用 [Wrapper](../gradle/wrapper/gradle-wrapper.properties)。[Daemon 配置](../gradle/gradle-daemon-jvm.properties) 指定 JetBrains JDK 21 |
| Android SDK | 安装 API 37.1 和 Platform Tools。在 Android Studio 配置 SDK 路径，或在本地 `local.properties` 设置 `sdk.dir`                             |
| 测试设备    | 使用 64 位 Android 真机或模拟器，最低 API 28。建议 API 33 及以上以覆盖系统应用语言设置                                                   |
| 启动目标    | 选择 `pokemon-android` 的 `debug` 变体。应用 ID 为 `com.seraphim.pokemon`，Kotlin 命名空间为 `com.seraphim.android.pokemon`              |

完成 Gradle Sync 后点击 Run，或使用命令行。下例假设 `adb` 已在 PATH 中，且只连接了一台设备。

```sh
./gradlew --version
./gradlew :apps:pokemon-android:assembleDebug
adb devices
./gradlew :apps:pokemon-android:installDebug
adb shell am start -W -n com.seraphim.pokemon/com.seraphim.android.pokemon.MainActivity
```

调试包位于 `apps/pokemon-android/build/outputs/apk/debug/pokemon-android-debug.apk`。启动后应看到
Pokédex 标题、今日宝可梦、属性筛选和双列图鉴。进入「我的」可切换主题与刷新图鉴。离线时使用随包索引和本地图片。

## 从启动入口找到要改的代码

| 文件                                                                                                                   | 职责                                                           |
|------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------|
| [AndroidManifest.xml](../apps/pokemon-android/src/main/AndroidManifest.xml)                                            | 声明 Application、桌面启动 Activity、应用主题和系统语言配置    |
| [PokemonApplication.kt](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonApplication.kt)    | 在进程启动时初始化日志和 MMKV，再启动 Koin，注册存储与网络依赖 |
| [MainActivity.kt](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/MainActivity.kt)                | 处理系统栏，从 Koin 获取 `KvStore`，订阅主题并传入页面         |
| [PokemonNavigation.kt](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonNavigation.kt) | 管理产品路由和页面组装，当前只有 `PokemonHome` 根页面 |
| [PokemonHomeScreen.kt](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/ui/PokemonHomeScreen.kt)   | 通过参数接收主题和回调，渲染 Compose 首页、文案和横竖屏布局    |
| [MainActivityTest.kt](../apps/pokemon-android/src/androidTest/kotlin/com/seraphim/android/pokemon/MainActivityTest.kt) | 验证首页、语言选择、回退和 Activity 重建后的主题状态           |

### 跟踪一次主题切换

1. `MainActivity` 用 `KvKey("appearance.dark", isSystemInDarkTheme())` 描述偏好。首次启动时没有用户选择，页面跟随系统。
2. [存储适配层](../android/core/storage-compose/src/main/kotlin/com/seraphim/android/core/storage/compose/KvState.kt)
   先读取当前值，再按生命周期订阅 `KvStore.observe`。页面通过 `darkTheme` 和 `onToggleTheme` 处理显示与点击。
3. 点击按钮时，Activity 将新值写回同一个 `KvStore`。订阅触发界面更新。删除该键会恢复系统默认值。已有键保持原来的数据类型。
4. 验收时切换主题、旋转屏幕，再彻底退出并重新打开应用。自动化测试覆盖 Activity 重建，重启进程后的持久化需要单独确认。

如果只改按钮布局，改页面和对应设备测试即可。如果更改 `KvStore` 的默认值或订阅语义，还要运行
`:shared:storage:iosSimulatorArm64Test`。该库当前支持 Android 和 iOS。

## 开发一个新功能

修改首页前先看 [Android 页面导航与请求状态](android-navigation-and-state.md)。其中包含 Navigation 3
类型安全传参、Koin 创建页面 ViewModel、MVI 状态更新、加载与失败展示、重试和设备验收步骤。
正式首页入口为 `PokemonHome`，独立的详情路由示例与可控请求在 `androidTest` 中。

下面以新增列表为例，说明建议的开发顺序。

1. **写出 Android 验收场景。** 首次加载展示进度，成功时显示名称，空结果展示空状态，请求失败时允许重试。明确刷新后是否保留已有内容。
2. **用样例数据跑通 Compose 交互。** 让组件和页面接收状态与事件回调，并分别编写
   [Compose Preview](#组件和页面的-compose-preview)。需要跨重组管理异步请求时，可用 ViewModel 持有状态，避免每次重组都发起请求。
3. **接入产品层。** 从已注册的 Koin
   模块取得 [PokemonCatalog](../apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/PokemonCatalog.kt)
   ，在协程中调用 `list(offset = 0, limit = 20, refresh = false)`。用户主动刷新时传 `true`。先判断
   `page.error`，再根据 `page.names` 是否为空选择界面。将稳定错误码映射到可翻译文案。
4. **按职责处理新增规则。** 列表分页、接口参数及缓存时长归产品层。通用
   HTTP、缓存失效和存储实现归共享库。依赖通过 [NetworkModule](../apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/NetworkModule.kt)
   组装，沿用其中的客户端和关闭逻辑。
5. **先验收 Android，再验证共享变化。** 例如修改刷新策略时，给 `commonTest` 增加请求次数断言，在 Android
   Host Test、iOS 模拟器和浏览器上分别执行。再检查移动端 Room 和浏览器 IndexedDB 是否符合预期。

### 组件和页面的 Compose Preview

**每个新增或修改的 Compose 组件和页面都必须有对应的 `@Preview`。** 已有预览要随界面同步更新。
组件应能独立预览，页面预览应展示完整布局。即使页面预览包含某个组件，也要为该组件单独提供预览。

- 用固定的样例数据和空回调调用实际 UI，避免预览依赖 Koin、真实网络请求或本地存储。
- 按改动选择有代表性的状态，例如按钮的可用和禁用状态、列表的加载中、空结果、加载成功和失败状态。
  涉及主题或布局适配时，补充对应的明暗模式或屏幕尺寸预览。

以 [PokemonHomeScreen.kt](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/ui/PokemonHomeScreen.kt)
为例，下面的预览可放在同一文件中。单独预览 `PokemonHeader` 时用 `PokemonTheme` 提供主题，
而 `PokemonHomeScreen` 内部已经应用主题，直接传入 `darkTheme` 即可。

```kotlin
@Preview(name = "首页标题栏 · 深色", locale = "zh")
@Composable
private fun PokemonHeaderDarkPreview() {
    PokemonTheme(darkTheme = true) {
        Surface {
            PokemonHeader(filtered = false, onRandom = {}, onSearch = {}, onFilter = {})
        }
    }
}

@Preview(name = "首页 · 精选 · 深色", locale = "zh")
@Composable
private fun PokemonHomeDarkPreview() {
    PokemonHomeScreen(previewHome, onIntent = {}, darkTheme = true, onToggleTheme = {})
}
```

### 常用接入点

- **主题。** `:android:core:ui-components` 导出 [theme](../android/core/theme/README.md) 提供的
  `PokemonTheme`、`MaterialTheme.pokemonColors` 和 `PokemonDimensions`。首页把当前的 `darkTheme`
  传给 `PokemonTheme`，由主题统一设置背景、文字和按钮配色。
- **文案。** 在 [i18n](../shared/i18n/README.md) 的 `base/strings.xml` 和 `zh/strings.xml` 添加同名键，导入
  `MR` 和生成的扩展属性。Compose 通过 `stringResource(MR.strings.pokemon_empty_title.resourceId)`
  读取。无障碍描述也使用共享资源。
- **网络。** 新接口先决定是否需要缓存。普通 GET 默认跳过应用缓存，按需声明 `cache { }`
  。与账号或语言相关的响应要区分作用域。见[网络与缓存](../shared/network/README.md)。
- **日志。** 按现有入口使用 `SeraphimLog.withTag("PokemonList").i { "Refresh requested" }`
  。用事件名称、状态和条数定位问题，避免写入令牌、用户隐私和完整请求体。
- **权限。** 当前 Pokédex 未依赖权限库。需要运行时权限时，在使用方引入 `:android:core:permissions`
  ，声明所需权限，并通过 [SeraphimPermissionRequestContract](../android/core/permissions/src/main/kotlin/com/seraphim/android/core/permissions/SeraphimPermissionRequestContract.kt)
  发起请求。验收允许、拒绝和取消三条路径。

### 何时增加模块

单个页面可直接放在 `apps/pokemon-android`。有明确复用方的 Android 能力放在 `android/core/`
。新模块在 [settings.gradle.kts](../settings.gradle.kts) 注册，使用方显式声明
`implementation(project(...))`
。参考 [storage-compose](../android/core/storage-compose/build.gradle.kts) 的 Android 库与 Compose
约定插件。

SDK 和 JVM 配置沿用 [build-logic](../build-logic/README.md)
，第三方依赖由 [libs.versions.toml](../gradle/libs.versions.toml) 管理。当前应用使用 Koin
DSL，添加功能插件前先核对其引入的依赖和注入框架。

## 提交前验证

每次开发完成后都要从仓库根目录运行 `./gradlew spotlessCheck`，全仓通过后才能完成任务。
按改动范围补充 Android Lint、打包和设备测试。

改动 Compose 界面时，在 Android Studio 中逐一打开本次涉及的组件和页面预览，确认能正常渲染，
并检查关键状态下的文字、配色和布局。预览不能替代模拟器或真机上的交互验收。

```sh
./gradlew spotlessCheck :apps:pokemon-android:lintDebug \
  :apps:pokemon-android:assembleDebug

# 检查请求并发、取消和返回栈边界
./gradlew :android:core:framework:testDebugUnitTest :android:core:navigation:testDebugUnitTest

# 连接设备后运行首页、导航传参、页面生命周期和加载交互测试
./gradlew :apps:pokemon-android:connectedDebugAndroidTest

# 变更 Android 日志实现时，分别在 JVM 与设备验证
./gradlew :android:core:logging:testDebugUnitTest
./gradlew :android:core:logging:connectedDebugAndroidTest
```

- 需要自动修正应用格式时执行 `./gradlew :apps:pokemon-android:spotlessApply`，检查差异后重新运行
  `./gradlew spotlessCheck`。
- 检查设备测试报告 `apps/pokemon-android/build/reports/androidTests/connected/debug/index.html`
  中实际执行、跳过和失败的用例。应用 Lint 报告位于
  `apps/pokemon-android/build/reports/lint-results-debug.html`。
- 改动 KMP 代码后，按[项目架构](architecture.md#如何验证共享功能)执行对应端测试并记录结果。缺少环境时写清未验证的平台、场景和原因。
- 涉及多仓工作树时，在各自的 Git 根目录检查差异。若同时改动版本目录、约定插件和使用方，提交说明列出关联变更，便于其他开发者同步。

## 常见问题

遇到 `Timeout waiting to lock build logic queue` 时，先运行 `./gradlew --status`，
再用 `lsof .gradle/noVersion/buildLogic.lock` 核对报错中的持锁进程。升级 Gradle 后首次同步可能仍在下载编译器。
让正在进行的构建结束，或在发起它的终端或 IDE 中取消，再运行 `./gradlew help` 验证配置并重新同步。
下载长时间没有进展时检查 Gradle 代理和仓库连通性。不要删除正在使用的锁文件。

| 现象                                   | 先检查                                                                                              |
|----------------------------------------|-----------------------------------------------------------------------------------------------------|
| 找不到 `seraphim.*` 插件或 `libs` 别名 | 根目录是否正确，`build-logic` 和 `gradle` 工作树是否齐全，版本目录与插件是否同步                    |
| `adb` 找不到或设备离线                 | 检查 SDK 的 `platform-tools` 和 `adb devices` 输出。多设备时为 `adb` 命令指定 `-s` 和目标序列号     |
| Activity 启动失败                      | 对照应用 ID 和完整 Activity 类名，确认使用上面的显式启动命令                                        |
| 新文案无法解析                         | 核对英文资源键、中文翻译和扩展属性导入，运行 `./gradlew :shared:i18n:compileAndroidMain` 后重新同步 |
| 测试任务显示 `NO-SOURCE`               | 确认该模块启用了对应测试目标，检查源集位置及报告中的用例数。需要新增用例或在消费端补测              |
