# Android 页面导航与请求状态

[Android 开发指南](android-development.md) · [项目架构](architecture.md) · [请求 API 设计](superpowers/specs/2026-12-24-pokemon-viewmodel-design.md)

**首页开发从 [PokemonNavigation.kt](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonNavigation.kt) 的
`entry<PokemonHome>` 开始。**

## 正式首页

1. [PokemonApplication](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonApplication.kt)
   注册 `HomeCatalog` 与 `HomeViewModel`。首页条目内用 `koinViewModel` 取得实例，按生命周期收集 `uiState`。
2. [HomeViewModel](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/HomeViewModel.kt)
   首次进入时用 `request` 读取本地索引并调用 `PokemonCatalog.list`。刷新保留已有列表，失败可在「探索」重试。
   收到空列表时展示空态。收藏编号与最近搜索通过 `KvStore` 持久化，主题仍由 Activity 订阅。
3. [HomeCatalog](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/HomeCatalog.kt)
   按接口返回的英文标识关联本地索引。图鉴默认展示 16 个精选条目，探索和搜索使用全部条目。
   选择属性或组合筛选时，图鉴也从全部条目筛选。收藏页只筛选已收藏条目。
4. [PokemonHomeScreen](../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/ui/PokemonHomeScreen.kt)
   接收状态、事件和主题参数。四个底栏入口属于同一根页面，搜索为覆盖视图，排序、筛选和条目摘要使用底部面板。
   返回会先关闭面板和搜索，再从其他栏目回到图鉴。

### 数据与图片

`res/raw/pokedex.tsv` 取自 [PokeAPI CSV](https://github.com/PokeAPI/pokeapi/tree/master/data/v2/csv)，
按全国编号收录 1–1025。每行依次是编号、接口标识、英中名称、世代、身高（分米）、体重（百克）、六项基础能力总和、
传说标记和一至两个属性。更新索引时同时核对 `PokemonTypeStyle` 映射和缩略图覆盖范围。

Coil 读取 Figma 精选原画与 [宝可梦官网原画](https://www.pokemon.com/us/pokedex)。
网络图在加载期间或失败时使用本地 [Pokémon Showdown 图标表](https://play.pokemonshowdown.com/sprites/pokemonicons-sheet.png)。
每行 12 格，从 0 开始按编号取图。4 段叫声使用已有 PokeAPI 素材。Nunito 字体许可见 `assets/licenses/Nunito-OFL.txt`。

### 测试示例

以下独立路由和可控响应示例对应 [CatalogFixture](../apps/pokemon-android/src/androidTest/kotlin/com/seraphim/android/pokemon/fixture/CatalogFixture.kt)
与 [PokemonNavigationTest](../apps/pokemon-android/src/androidTest/kotlin/com/seraphim/android/pokemon/PokemonNavigationTest.kt)。

## 从列表把名称传给详情 ViewModel

[导航模块](../android/core/navigation/src/main/kotlin/com/seraphim/android/core/navigation/PokemonNavigator.kt)
负责返回栈和条目作用域。业务在应用模块定义 `@Serializable` 的 `NavKey`，只带重建页面所需的 ID、
名称或筛选参数。避免传入完整响应、图片、Context 或回调。

```kotlin
@Serializable
internal data class PokemonDetail(val name: String) : NavKey

internal val pageModule = module {
    viewModel { CatalogViewModel(catalog = get()) }
    viewModel { (name: String) -> PokemonDetailViewModel(name = name) }
}
```

将 `pageModule` 加入现有的 `modules(...)`。在 `PokemonNavigation` 内扩展已有的图，复用同一个
`navigator`。下面的 `CatalogScreen` 和 `DetailScreen` 表示后续要实现的页面。

```kotlin
val navigator = rememberPokemonNavigator(PokemonHome)
val currentTheme by rememberUpdatedState(darkTheme)
val toggleTheme by rememberUpdatedState(onToggleTheme)
PokemonNavDisplay(navigator) {
    entry<PokemonHome> {
        val model = koinViewModel<CatalogViewModel>()
        val state by model.uiState.collectAsStateWithLifecycle()
        CatalogScreen(
            state = state,
            onIntent = model::dispatch,
            onOpenDetail = { name -> navigator.navigate(PokemonDetail(name)) },
            darkTheme = currentTheme,
            onToggleTheme = toggleTheme,
        )
    }
    entry<PokemonDetail> { route ->
        val model = koinViewModel<PokemonDetailViewModel> { parametersOf(route.name) }
        val state by model.uiState.collectAsStateWithLifecycle()
        DetailScreen(state = state, onBack = { navigator.goBack() })
    }
}
```

`entry` 直接拿到类型化参数。Koin 的 `parametersOf` 把它传给构造函数，详情 ViewModel 可以用
`PokemonViewModel<DetailState, DetailIntent>(DetailState(name))` 设置初始状态。多个可选参数可以合成
一个不可变参数对象。`SavedStateHandle` 可保存搜索词等用户输入，路由参数在这里由构造函数显式提供。

| 用户操作 | 页面和状态的生命周期 |
| --- | --- |
| 依次打开 pikachu、squirtle | 两个不同的条目各有自己的 ViewModel。需要同时打开多个完全相同的详情时，在路由里带上可保存的页面实例 ID，区分内容键 |
| 返回上一页 | 系统返回和页面返回都由导航宿主管理。出栈条目释放后清理其 ViewModel 和请求，前一页保持原实例。根页调用 `goBack()` 返回 `false` |
| 旋转或 Activity 重建 | 复用条目 ViewModel。首次读取可以放在 ViewModel 的 `init` 中，重组、重新订阅都不会触发新请求 |
| 系统恢复已保存的返回栈 | 用恢复的路由重建 ViewModel，重新加载业务数据。`rememberSaveable` 可恢复局部界面状态，普通内存字段和运行中的 Job 不会复活 |

ViewModel 应在 `entry` 内取得。把 `koinViewModel()` 提到宿主外层会改变作用域。主题、外部回调等会变化的值，
在条目内读取最新的 Compose 状态，参考现有 `rememberUpdatedState` 的用法。

## 用一个 request 处理首次加载和刷新

[PokemonViewModel](../android/core/framework/src/main/kotlin/com/seraphim/android/core/framework/PokemonViewModel.kt)
提供只读 `uiState` 和 `dispatch(intent)`。`state.content` 保存不可变业务字段，`state.activeRequests`
记录正在执行的每次调用。`setState { copy(...) }` 同步更新业务内容，`withState { ... }` 读取完整快照。
Reducer 应保持纯函数，原子更新发生竞争时可以重新求值。

下面的片段放在业务 ViewModel 中。`CatalogIntent.Read` 保存 offset、limit 和 refresh，`CatalogState`
包含 `names: Async<List<String>>` 和 `failedCall: RequestInfo<CatalogIntent>?`。测试中用
`TestCatalog` 控制完成顺序，正式接入时调用已有的 `PokemonCatalog`。

```kotlin
init {
    dispatch(CatalogIntent.Read(offset = 0, limit = 20, refresh = false))
}

override fun dispatch(intent: CatalogIntent) {
    when (intent) {
        is CatalogIntent.Read -> read(intent)
        CatalogIntent.Retry -> {
            val input = withState { it.content.failedCall?.operation }
            if (input is CatalogIntent.Read) read(input)
        }
    }
}

private fun read(input: CatalogIntent.Read) = request(
    operation = input,
    loading = if (input.refresh) LoadingMode.Dialog else LoadingMode.Page,
    onFailure = if (input.refresh) FailureMode.KeepContent else FailureMode.ShowErrorPage,
    retainValue = CatalogState::names,
    execute = {
        val page = catalog.list(input.offset, input.limit, input.refresh)
        val code = page.error
        if (code != null) {
            RequestResult.Failure(RequestProblem(code))
        } else {
            RequestResult.Success(page.names)
        }
    },
) { call, result ->
    copy(names = result, failedCall = call.takeIf { result is Async.Fail })
}
```

- 先判断 `page.error`。带错误码的空列表属于失败，`Success(emptyList())` 才进入成功空态。
- `loading` 和 `onFailure` 分别指定等待时和失败后的展示。`KeepContent` 由页面执行，
  `retainValue` 指定从哪个字段保留数据。加载、失败和取消时都会从最新的业务状态取值。
- `Retry` 复用失败请求的分页参数和刷新标志。业务决定哪些错误允许重试。
  把稳定错误码映射到 Moko 文案，避免把异常或响应体直接展示给用户。
- 每次调用获得独立的 `RequestId`，返回可取消的 `Job`。相同操作可以并发。若多个请求更新同一字段，
  业务按 `call.id`、`call.operation` 和当前内容决定如何合并。框架只移除本次记录，不去重、不排队、不自动取消。
- 网络层返回的 `timeout` 和普通业务失败进入 `Async.Fail`。执行时抛出的普通异常映射为 `unexpected`。
  协程取消进入 `Async.Cancelled` 并继续传播取消，页面无需展示错误。

## 渲染与验收

Route 使用 `collectAsStateWithLifecycle()`。Screen 根据同一快照渲染
[通用 UI 组件](../android/core/ui-components/README.md)。把页面导航留在加载区域外。

| 判断依据 | 示例处理 |
| --- | --- |
| `state.pageRequests.isNotEmpty()` | 内容区显示 `PokemonPageLoading`，保留导航 |
| `state.dialogRequests.isNotEmpty()` | 保留当前界面并显示 `PokemonLoadingDialog`，拦截返回和外部点击 |
| `failedCall?.onFailure == FailureMode.ShowErrorPage` | 使用 `PokemonStateView` 的 `PokemonPageState.Error`，重试派发 `Retry` |
| `failedCall?.onFailure == FailureMode.KeepContent` | 展示 `names.value` 及刷新失败提示。没有保留值时提供占位和重试 |
| `Async.Success` 且列表为空 | 展示成功空态，清除之前的失败信息 |

同一时刻可能存在多个页面或弹窗请求。按页面需要组合两组记录，不能用单个字段的 `is Loading` 代替整页的判断。

```sh
./gradlew :android:core:framework:testDebugUnitTest :android:core:navigation:testDebugUnitTest
./gradlew :apps:pokemon-android:connectedDebugAndroidTest :android:core:ui-components:connectedDebugAndroidTest
./gradlew spotlessCheck
```

设备测试覆盖参数隔离、返回、出栈、Activity 重建、替换 ViewModel 存储后的保存状态恢复，以及加载、刷新失败、
重试和空结果。保存状态测试使用 `StateRestorationTester`，正式首页另用 `MainActivityTest` 验证搜索、筛选、排序、收藏及主题恢复。
只改 Android 时按 Android 范围验收。改动共享请求、缓存或文案时，按[跨端验证矩阵](architecture.md#哪些端需要验证)
逐端验证。
