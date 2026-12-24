# 项目架构与跨端验证

[项目首页](../README.md) · [Android 开发指南](android-development.md) · [模块注册表](../settings.gradle.kts)

**先在 Android 上开发并验收功能。凡是进入 Kotlin
Multiplatform（KMP）的共享行为，都要在它支持的每一端验证。**

以图鉴列表为例，先在 Android 确认加载、空结果、失败和刷新时用户看到什么。分页参数、错误码和缓存语义由共享代码实现。Android
页面可用后，仍要用 iOS 模拟器和浏览器验证同一套行为。各端可以有自己的 UI，验收时比较相同输入下的结果和副作用。

## 代码放在哪里

| 要改的内容                                | 位置                                                                                | 例子                                                        |
|-------------------------------------------|-------------------------------------------------------------------------------------|-------------------------------------------------------------|
| 某个产品的 Android 界面、交互和进程初始化 | [apps/pokemon-android](../apps/pokemon-android/)                                    | Compose 首页、主题按钮、应用启动                            |
| 可被多个 Android 应用复用的平台能力       | [android/core](../android/core/)                                                    | Compose 主题、权限请求、日志落盘、按生命周期订阅存储        |
| 同一产品在不同平台共用的业务和依赖组装    | [apps/pokemon-bootstrap](../apps/pokemon-bootstrap/)                                | `PokemonCatalog`、`PokemonPage`、Koin 模块和各端调用入口    |
| 可供多个产品复用的跨端能力                | [shared](../shared/)                                                                | HTTP 请求、可选缓存、数据库、键值存储、日志、文案和工具函数 |
| 模块构建约定和版本                        | [build-logic](../build-logic/README.md) 与 [版本目录](../gradle/libs.versions.toml) | SDK、KMP 目标、Compose、Lint、Spotless                      |

先看现有模块能否承载需求。Android 页面和交互留在 Android 层。多个平台共用的产品规则放在产品的
`commonMain`。通用库接收参数和接口，产品入口负责提供服务地址、缓存策略、具体实现和生命周期。依赖方向保持从产品到基础库，
`shared` 不反向依赖 `apps` 或 `android/core`。

### 在 KMP 模块里选择源集

| 位置                                   | 可以放入的代码                      | 本仓库示例                                                                     |
|----------------------------------------|-------------------------------------|--------------------------------------------------------------------------------|
| `commonMain`、`commonTest`             | 所有目标都能使用的接口、规则和测试  | 网络请求、缓存策略、图鉴分页参数校验                                           |
| `androidMain`、`iosMain`、`wasmJsMain` | 依赖平台 SDK 或运行环境的实现和入口 | Ktor 引擎、iOS 数据库路径、浏览器 IndexedDB                                    |
| `mobileMain`                           | Android 与 iOS 共同使用的实现       | [network-cache](../shared/network-cache/build.gradle.kts) 单独声明的 Room 源集 |

添加依赖前检查它是否支持该源集的全部目标。实现细节用 `implementation`，公开签名需要下游使用的类型用
`api`。例如 `storage-compose` 对外提供 `KvStore` 的扩展函数，因此向调用方导出 `:shared:storage`。

## 当前依赖关系

箭头从使用方指向直接依赖。图中只展开 Pokédex Android 入口可达的项目模块。`:android:core:permissions` 和
`:shared:utils` 可独立接入，当前应用没有直接使用它们。
首页通过 `:android:core:ui-components` 使用[Android 主题模块](../android/core/theme/README.md)。
Android 导航和请求状态分别由两个独立模块提供。[`navigation`](../android/core/navigation/)
管理 Navigation 3 返回栈、状态保存和每个条目的 ViewModel 生命周期。
[`framework`](../android/core/framework/) 提供 `PokemonViewModel`、只读页面状态及请求登记。
路由类型、Koin 参数绑定、业务结果转换和并发取舍留在应用层。两者都不依赖产品层或共享网络模型。
接入示例见 [Android 页面导航与请求状态](android-navigation-and-state.md)。

```mermaid
flowchart TD
    app[":apps:pokemon-android"] --> boot[":apps:pokemon-bootstrap"]
    app --> framework[":android:core:framework"]
    app --> logAndroid[":android:core:logging"]
    app --> nav[":android:core:navigation"]
    app --> kvAndroid[":android:core:storage-compose"]
    app --> ui[":android:core:ui-components"]
    app --> strings[":shared:i18n"]
    ui -->|api| theme[":android:core:theme"]
    theme --> strings
    logAndroid --> log[":shared:logging"]
    kvAndroid --> kv[":shared:storage"]
    boot --> log
    boot --> net[":shared:network"]
    boot --> cache[":shared:network-cache"]
    cache --> net
    cache -->|mobileMain| db[":shared:database"]
    net --> log
```

从根目录重新生成依赖图时，显式包含自定义的 `mobileMain` 配置。结果位于
`apps/pokemon-android/build/mermaid/graph.txt`。

```sh
./gradlew :apps:pokemon-android:graphDump \
  -Pgraph.supportedConfigurations=api,implementation,commonMainApi,commonMainImplementation,androidMainApi,androidMainImplementation,mobileMainApi,mobileMainImplementation
```

### 一次列表请求经过哪些模块

1. Android
   在 [PokemonApplication](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonApplication.kt)
   注册 `pokemonNetworkModule` 和首页模块。进入 `PokemonHome` 后，`HomeViewModel` 先加载随包图鉴，再调用 `PokemonCatalog.list` 同步名称。
2.
调用 [PokemonCatalog.list](../apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/PokemonCatalog.kt)
时，产品层校验分页参数、构造请求、设置 30 分钟缓存和强制刷新选项，最终返回 `PokemonPage`。
3. [network](../shared/network/README.md) 负责请求、解码和缓存规则。普通 GET
   默认跳过应用缓存。[network-cache](../shared/network-cache/build.gradle.kts) 提供可选存储，用
   `mobileMain` 在 Android 和 iOS 复用 Room，在 `wasmJsMain` 接入 IndexedDB。
4. Android 从 Koin 获取 `PokemonCatalog`。iOS
   通过 [PokemonApp](../apps/pokemon-bootstrap/src/iosMain/kotlin/com/seraphim/pokemon/bootstrap/PokemonApp.kt)
   调用并在结束时 `close()`。Web
   通过 [WebBootstrap](../apps/pokemon-bootstrap/src/wasmJsMain/kotlin/com/seraphim/pokemon/bootstrap/WebBootstrap.kt)
   的 `startPokemon`、`loadPokemon`、`closePokemon` 管理实例。

## 哪些端需要验证

[共享库约定](../build-logic/convention/src/main/kotlin/com/seraphim/plugin/KotlinMultiplatform.kt)
提供 Android、`iosArm64` 和 `iosSimulatorArm64`。浏览器目标由各模块显式开启。下表列出当前目标，新增或移除目标时一起更新。

| 模块                                       | Android | iOS | Web（Wasm） | 需要观察的行为                       |
|--------------------------------------------|:-------:|:---:|:-----------:|--------------------------------------|
| `:apps:pokemon-android`、`:android:core:*` |   ✓    |  —  |      —      | 启动、交互、生命周期、权限和平台日志 |
| `:apps:pokemon-bootstrap`                  |   ✓    | ✓  |     ✓      | 参数校验、返回值、依赖初始化和释放   |
| `:shared:network`                          |   ✓    | ✓  |     ✓      | 请求、错误映射、取消和缓存策略       |
| `:shared:network-cache`                    |   ✓    | ✓  |     ✓      | 命中、失效、关闭再打开后的读取       |
| `:shared:logging`                          |   ✓    | ✓  |     ✓      | 日志级别、过滤和各端输出             |
| `:shared:i18n`                             |   ✓    | ✓  |     ✓      | 文案、语言切换、明暗配色和尺寸       |
| `:shared:database`、`:shared:storage`      |   ✓    | ✓  |      —      | Room 建库与重开、MMKV 读写与订阅     |
| `:shared:utils`                            |   ✓    | ✓  |      —      | 空值、单位换算、边界值               |

`✓` 表示已配置目标。验证范围还要看本次修改的源集和调用方。修改 `commonMain` 时覆盖该模块的所有目标。修改
`mobileMain` 时覆盖 Android 和 iOS。只改平台实现时在对应平台验证，同时检查共享接口的其他目标仍能编译。若公共接口或行为也变了，按共享变更验证。

## 如何验证共享功能

先在 `commonTest` 将相同的输入、预期结果和错误写成用例。平台实现涉及持久化、系统语言、设备 API
或宿主调用时，增加对应平台的集成测试。运行命令后检查实际执行的用例和断言。 **编译、链接、打包、`NO-SOURCE`
和跳过的测试都不能单独证明功能通过。**

以下以图鉴列表为例。给测试客户端提供可缓存的成功响应，用相同的分页参数依次执行三次操作。各端都应满足这些断言。

| 操作                   | 开启缓存时的累计请求数 | 关闭缓存时的累计请求数 |
|------------------------|-----------------------:|-----------------------:|
| 清空测试数据后首次加载 |                      1 |                      1 |
| 有效期内再次加载       |                      1 |                      2 |
| 主动刷新               |                      2 |                      3 |

从仓库根目录运行下面的命令。其他模块可用 `./gradlew :shared:storage:tasks --all` 等命令查询实际任务。

### Android

```sh
./gradlew :shared:network:testAndroidHostTest :shared:network-cache:testAndroidHostTest \
  :apps:pokemon-bootstrap:testAndroidHostTest
./gradlew :apps:pokemon-android:connectedDebugAndroidTest
```

Host Test 在开发机 JVM
上执行。[BootstrapTest](../apps/pokemon-bootstrap/src/commonTest/kotlin/com/seraphim/pokemon/bootstrap/BootstrapTest.kt)
用模拟响应检查同一页的第二次读取和强制刷新。当前应用设备测试覆盖首页、语言和主题。修改 Android 的 Room
持久化时，另用设备测试或调用入口实测关闭、重开和读取。

### iOS

在 Apple Silicon Mac 上安装 Xcode 和相应的 iOS 模拟器运行时后执行。

```sh
./gradlew :shared:network:iosSimulatorArm64Test :shared:network-cache:iosSimulatorArm64Test \
  :apps:pokemon-bootstrap:iosSimulatorArm64Test
./gradlew :apps:pokemon-bootstrap:linkDebugFrameworkIosSimulatorArm64 \
  :apps:pokemon-bootstrap:linkReleaseFrameworkIosArm64
```

[RoomCacheStoreTest](../shared/network-cache/src/iosTest/kotlin/com/seraphim/shared/network/cache/RoomCacheStoreTest.kt)
验证重开数据库后能读回记录。[IosBootstrapTest](../apps/pokemon-bootstrap/src/iosTest/kotlin/com/seraphim/pokemon/bootstrap/IosBootstrapTest.kt)
检查独立容器和无效分页。变更 Swift 调用约定或真机专属能力时，还要在对应宿主或真机验证。

### Web

根构建使用本机 Node.js 和 Yarn Classic，浏览器测试需要 Chrome。

```sh
./gradlew :shared:network:wasmJsBrowserTest :shared:network-cache:wasmJsBrowserTest \
  :apps:pokemon-bootstrap:wasmJsBrowserTest
./gradlew :apps:pokemon-bootstrap:wasmJsBrowserDistribution
```

[WebBootstrapTest](../apps/pokemon-bootstrap/src/wasmJsTest/kotlin/com/seraphim/pokemon/bootstrap/WebBootstrapTest.kt)
替换 Fetch，验证重新创建入口后的缓存行为。变更 JS 导出时，在浏览器中加载产物，检查返回的 Promise、JSON
内容和关闭后的行为。

### 其他共享模块

| 修改内容                             | 可执行的验证                                                                                                                 | 仍需观察的行为                                      |
|--------------------------------------|------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------|
| 日志级别和过滤规则                   | 依次运行 `:shared:logging:testAndroidHostTest`、`:shared:logging:iosSimulatorArm64Test`、`:shared:logging:wasmJsBrowserTest` | 各端的实际输出，涉及 Android 文件写入时补充设备测试 |
| MMKV 读写和订阅                      | Android 验证设置切换、删除和重启，iOS 运行 `:shared:storage:iosSimulatorArm64Test`                                           | 类型、默认值和订阅结果在两端一致                    |
| [共享文案](../shared/i18n/README.md) | 检查 Android XML、iOS 资源包和 Web JSON，运行 Android 语言测试                                                               | 在各端切换语言，核对文案、无障碍描述和回退结果      |
| [配色与尺寸](../shared/i18n/README.md) | Android 运行 `:android:core:theme:connectedDebugAndroidTest`，iOS 通过 UIKit 读取打包的颜色，Web 在浏览器中读取两种模式 | 对照 Figma 验证明暗色值、透明度、间距与圆角 |

### 验证记录

在变更说明中写明验收场景、改动的模块与源集，以及受影响的调用方。当前仓库的可运行 UI 是 Android 应用。iOS
和 Web 提供调用入口及测试，涉及宿主 UI、资源加载或跨语言调用时，明确记录实际运行的宿主。

| 平台    | 环境与入口                | 命令或操作 | 预期行为与实际结果 | 状态 |
|---------|---------------------------|------------|--------------------|------|
| Android | JVM、模拟器或真机         |            |                    |      |
| iOS     | 模拟器、真机或 Swift 宿主 |            |                    |      |
| Web     | 浏览器与 Wasm 入口        |            |                    |      |

按实际情况填写通过、失败、待验证或不适用。缺少环境、宿主或用例时，写明待验证的行为和原因。目标不适用时注明模块依据。所有适用端验收通过后，再将共享功能标为完成。
