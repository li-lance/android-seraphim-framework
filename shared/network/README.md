# GET 请求与可选缓存

只依赖 `:shared:network` 即可使用网络。需要持久化时再引入 `:shared:network-cache`。 两个库都不依赖
Koin。产品入口负责创建、复用并关闭 `HttpClient` 和缓存实例。

`createHttpClient()` 会安装接口日志插件。自建客户端可在配置块内调用 `installSeraphimHttpLogging()`。
宿主初始化日志后，控制台的四档设置和本地保存互相独立。详见[日志接入与 ADB 调试](../logging/README.md)。

## 在接口上选择缓存

```kotlin
import com.seraphim.shared.network.NetworkClient
import com.seraphim.shared.network.cache.CachePolicy
import com.seraphim.shared.network.cache.cache
import io.ktor.client.request.parameter
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

// 普通 GET 不查询、不写入应用缓存。
suspend fun profile(network: NetworkClient) = network.get<UserDto>("/profile")

suspend fun list(network: NetworkClient, page: Int, refresh: Boolean) =
    network.get<PageDto>("/items") {
        parameter("page", page)
        cache {
            policy = CachePolicy.CacheFirst
            ttl = 30.minutes
            tag = "items"
            forceRefresh = refresh
        }
    }

// 网络失败时最多再使用 2 小时的过期数据。
suspend fun detail(network: NetworkClient, id: Int) =
    network.get<ItemDto>("/items/$id") {
        cache {
            policy = CachePolicy.NetworkFirst
            ttl = 10.minutes
            maxStale = 2.hours
        }
    }
```

DTO 使用 Kotlin Serialization。每次调用返回一个 `NetworkResult<T>`。非 GET 可用
`request<T>(HttpMethod.Post, path) { setBody(dto) }` 等 Ktor 请求配置，始终跳过应用缓存。 旧的
`receiveBffResult` 保留原有 BFF 错误协议，不自动参与新缓存。

| 选项                               | 行为                                                                         |
|------------------------------------|------------------------------------------------------------------------------|
| 省略 `cache` 或 `Disabled`         | 不访问应用缓存。操作系统和浏览器仍可按 HTTP 规则缓存                         |
| `cache {}` 或 `CacheFirst`         | 有效期默认 5 分钟，有效时直接返回，否则请求网络                              |
| `NetworkFirst`                     | 优先联网。连接失败、超时或 HTTP 5xx 时，才尝试在有效期和允许的过期窗口内回退 |
| `CacheOnly`                        | 仅返回有效缓存。没有可用记录或没有注册存储时返回 `NetworkError.CacheMiss`    |
| `Refresh` 或 `forceRefresh = true` | 跳过本地命中并向服务器重新校验。不能与 `CacheOnly` 同时设置                  |

`maxStale` 默认是零。希望先展示旧数据时，使用 `getFlow<T>` 配合 `CacheFirst` 与非零
`maxStale`。在允许的窗口内会先发出旧数据，再发出刷新结果。有效缓存只发出一次。
刷新失败时由调用方决定如何呈现错误。协程取消向上传播。

## 缓存与失效

- 仅写入通过 DTO 解码的 HTTP 200 JSON。可用的 ETag 用于条件请求，304 复用原数据。 遵守 `no-store`、
  `no-cache`、`must-revalidate` 和 `max-age` 等约束。 对于无法匹配的 `Vary`，跳过保存。Web
  的跨域响应需要服务端允许读取相应响应头。
- 缓存键包含完整 URL（保留查询参数顺序）、显式请求头、用户作用域及 `schemaVersion`。
  `Authorization`、`Cookie` 和 `Cache-Control` 不参与键计算。存储使用键的 SHA-256 摘要。
  `scope` 和 `tag` 是明文管理字段，不能放令牌。响应体本身没有额外加密，敏感接口请保持禁用。
- 登录态或语言可能改变响应时，在入口传入 `scope = { currentAccountKey }` 和
  `language = { currentLanguage }`。尤其注意由 Ktor 插件或浏览器自动附加的身份信息，
  需要产品显式提供隔离值。手动设置认证头且未指定作用域时跳过缓存。
- 调用 `network.invalidate("/items") { parameter("page", 1) }` 删除单一请求，
  使用与原请求一致的参数、请求头和版本。更改数据后可调用 `network.clearTag("items")`
  清理当前作用域内的相关请求。退出登录时调用 `network.clearScope(oldAccountKey)`。 业务写请求与 GET
  之间的关联由产品声明。
- 持久化实现最多保留 512 条记录。读取、写入失败时通过 `onCacheIssue` 通知调用方，
  允许联网的策略仍可返回网络结果。主动清理失败会抛出异常，调用方可以重试。

## 三端入口

[组装示例](../../apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/NetworkModule.kt)
使用 Koin DSL。仅图鉴列表主动开启 30 分钟缓存。注册依赖不会发起请求。
`cacheEnabled = false` 关闭产品缓存。仅需内存时可改用 `MemoryCacheStore()`。

- Android 在已有的 `PokemonApplication` 里注册 `pokemonNetworkModule(this@PokemonApplication)`， 使用
  OkHttp 和 Room。业务代码通过构造函数获取 `PokemonCatalog`。
- iOS 使用 Darwin 和 Room。将 `PokemonBootstrap.framework` 接入 Xcode，应用持有
  `let app = PokemonApp()`，通过 `try await app.loadPokemon(offset: 0, limit: 20, refresh: false)`
  读取图鉴。释放时调用 `app.close()`。
- Web 使用 Fetch 和 IndexedDB。构建生产版后，将
  `apps/pokemon-bootstrap/build/compileSync/wasmJs/main/productionExecutable/kotlin/`
  的 ES 模块、类型声明及 Wasm 文件一起交付给 TypeScript 项目。通过 HTTP 提供 Wasm 文件， MIME 类型为
  `application/wasm`。

```ts
import { startPokemon, loadPokemon, closePokemon } from "./android-seraphim-framework-apps-pokemon-bootstrap.mjs"

startPokemon("https://pokeapi.co", true)
try {
    const page = JSON.parse(await loadPokemon(0, 20, false))
    console.log(page.names, page.error)
} finally {
    closePokemon()
}
```

## 验证

浏览器测试需要本机 Node.js、Yarn Classic 和 Chrome。iOS 测试需要 Xcode 和 Apple Silicon 模拟器。

```sh
./gradlew :apps:pokemon-android:assembleDebug :shared:network:testAndroidHostTest :shared:network-cache:testAndroidHostTest :apps:pokemon-bootstrap:testAndroidHostTest
./gradlew :shared:network:iosSimulatorArm64Test :shared:network-cache:iosSimulatorArm64Test :apps:pokemon-bootstrap:iosSimulatorArm64Test :apps:pokemon-bootstrap:linkDebugFrameworkIosSimulatorArm64
./gradlew :shared:network:wasmJsBrowserTest :shared:network-cache:wasmJsBrowserTest :apps:pokemon-bootstrap:wasmJsBrowserTest :apps:pokemon-bootstrap:wasmJsBrowserDistribution
```
