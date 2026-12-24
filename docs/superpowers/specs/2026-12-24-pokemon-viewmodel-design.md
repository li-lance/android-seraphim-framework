# PokemonViewModel 与 Android 页面请求设计

2026-12-24 · API 评审稿 · 范围仅含设计与示例

> 后续已实现 Android 框架和导航模块。接入首页请使用[开发指南与可运行示例](../../android-navigation-and-state.md)。

**页面通过 `dispatch(intent)` 上报操作，订阅一份只读 `uiState`。业务 ViewModel 通过一个
`request` 入口提交挂起操作，逐次指定加载形式和失败行为。每次调用独立登记，并发决策归业务开发者。**

目标模块为 `:android:core:framework`。下文的 Kotlin 片段是拟议 API 和调用示例。
本轮不注册模块、不引入 Mavericks 依赖、不改首页，也不改变现有 KMP 返回值、缓存、Swift 入口或 Web JSON。

## 1. 借鉴 Mavericks 的哪些设计

| 参考 | 项目中的约定 |
| --- | --- |
| [MavericksViewModel](https://github.com/airbnb/mavericks/blob/main/mvrx/src/main/kotlin/com/airbnb/mvrx/MavericksViewModel.kt) 的 `setState`、`withState` | 用接收者为当前业务状态的纯函数更新数据。需要据当前状态决定下一步操作时读取一个完整快照 |
| [Async](https://github.com/airbnb/mavericks/blob/main/mvrx-common/src/main/java/com/airbnb/mvrx/Async.kt) | 业务字段表达未请求、加载、成功、失败，加载和失败期间可以携带上次的数据。项目额外区分取消 |
| [MavericksRepository](https://github.com/airbnb/mavericks/blob/main/mvrx-common/src/main/java/com/airbnb/mvrx/MavericksRepository.kt) 的 `execute` 和 `retainValue` | 统一在 `request` 内将一次调用的各阶段交给同一个 reducer。通过字段选择器显式保留数据 |
| [CoroutinesStateStore](https://github.com/airbnb/mavericks/blob/main/mvrx-common/src/main/java/com/airbnb/mvrx/CoroutinesStateStore.kt) | 读取与更新有明确顺序。网络调用可以并发，状态变更按顺序提交 |

本项目继续使用 AndroidX ViewModel、协程和只读 `StateFlow`。下文的 `request`、请求登记表、失败展示规则和
`Cancelled` 都是本项目的约定。业务可以直接写 `copy(...)` 形式的 reducer，不要求每个请求再声明一套
`Started`、`Succeeded`、`Failed` 事件类。

## 2. 页面分层与状态归属

| 位置 | 负责的内容 |
| --- | --- |
| `:android:core:framework` | `PokemonViewModel`、状态读写、请求执行、逐次登记与清理。依赖 AndroidX ViewModel 和协程 |
| `:apps:pokemon-android` | 页面 Intent、业务状态、Reducer、接口适配和 Koin 组装。Route 收集状态，Screen 渲染和派发意图 |
| [ui-components](../../../android/core/ui-components/README.md) | 页面加载、阻塞弹窗、空态与错误组件。由调用方传入文案和回调 |
| [pokemon-bootstrap](../../../apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/PokemonCatalog.kt) | 现有 `PokemonCatalog.list`、分页校验、产品缓存配置和 `PokemonPage` |
| [shared/network](../../../shared/network/README.md) | HTTP、解码、网络错误和缓存执行。无需了解页面或弹窗 |

以用户点击「刷新图鉴」为例，Screen 发出意图，业务 ViewModel 选择 `Dialog` 和 `KeepContent`。
框架登记请求并执行挂起操作，Android 适配器把 `PokemonPage` 转换成成功或失败。Reducer 基于最新状态更新图鉴，
Route 收集新的快照。网络等待期间用户已改变的其他字段随快照保留。

### 一份 UiState，两个不同的问题

| 数据 | 回答的问题 | 写入方 |
| --- | --- | --- |
| `content: S` | 当前展示哪些数据、各区域采纳了哪些结果、选中了什么 | 业务 Reducer |
| `activeRequests: Map<RequestId, RequestInfo<I>>` | 哪几次调用仍在运行，各自请求哪种加载形式 | 框架 |
| `pageRequests`、`dialogRequests` | 当前有哪些页面加载或弹窗加载 | 从同一张登记表按 `loading` 派生的只读 `List<RequestInfo<I>>` |

`PokemonUiState<S, I>` 将前两项放在一起发布。`S` 是页面自己的不可变数据类，`I` 是该页的意图类型。
只使用一个可观察的状态出口。UI 不额外订阅可写的加载标记、网络结果或独立的弹窗流。

**字段结果与活跃请求可以同时存在。** 一个请求已经返回数据时，另一个请求仍可能在运行。
页面通过活跃记录判断是否仍有加载，通过字段的 `Async` 判断当前有什么数据可画。
不通过某个字段的 `is Loading` 推断整个页面是否空闲。

## 3. PokemonViewModel API

拟议基类为 `PokemonViewModel<S : Any, I : Any>(initialState: S)`。下表和签名只描述对外契约。

| 成员 | 可见性 | 契约 |
| --- | --- | --- |
| `val uiState: StateFlow<PokemonUiState<S, I>>` | 公开只读 | 初始快照包含 `initialState` 和空登记表 |
| `fun dispatch(intent: I)` | 公开，由业务实现 | 页面输入。选择纯状态变更、读取快照或提交请求 |
| `fun setState(reducer: S.() -> S)` | 受保护 | 从最新 `content` 计算新值，保留框架的请求记录 |
| `fun <R> withState(read: (PokemonUiState<S, I>) -> R): R` | 受保护 | 读取已提交的完整快照，不订阅后续更新 |
| `fun request(...): Job` | 受保护 | 在 `viewModelScope` 中执行一次调用，返回该次调用的可取消句柄 |

`setState` 提交后返回。同一调用方紧接着使用 `withState` 能读到这次更新或之后的更新。
快照可用于构造请求参数。异步返回后始终从 reducer 的接收者取最新数据，不能复制请求开始前的整份快照。
Reducer 只计算数据，不发起请求、写日志、操作控件或导航。

### 单一 request 签名

```kotlin
protected fun <T : Any> request(
    operation: I,
    loading: LoadingMode,
    onFailure: FailureMode,
    retainValue: ((S) -> Async<T>)? = null,
    execute: suspend () -> RequestResult<T>,
    reducer: S.(RequestInfo<I>, Async<T>) -> S,
): Job
```

- `operation` 是描述本次操作的不可变意图，包含重试所需参数。每次调用另有唯一的 `RequestId`。
  `RequestInfo<I>` 保存 `id`、`operation`、`loading`、`onFailure`。相同的意图可以发起多次请求。
- `loading` 必填，可选 `LoadingMode.Page` 或 `LoadingMode.Dialog`。
- `onFailure` 必填，可选 `FailureMode.ShowErrorPage` 或 `FailureMode.KeepContent`。它描述失败如何展示。
- `retainValue` 决定从哪个业务字段取得已有数据。例如 `CatalogState::names`。未指定时旧值为 `null`。
  加载、失败或取消时，在对应的状态归并时刻读取最新字段的 `value`。成功时始终交付本次数据。
- `execute` 由业务提供。`RequestResult<T>` 只有 `Success(data)` 和 `Failure(problem)`。
  `RequestProblem(code)` 使用稳定错误码，不携带原始响应体、异常对象或本地化字符串。
- `reducer` 接收本次调用的元数据和字段变化，返回新的 `S`。即使业务返回原状态，框架仍要正确更新本次登记。

`KeepContent` 表达展示意图，`retainValue` 表达数据来源。如果原数据就存在同一个 `Async` 字段，
保留内容时要传入该字段的选择器。若页面将数据独立存储，则由业务 reducer 保留对应字段。
框架不根据加载形式猜测这两个参数。

### Async 字段和请求生命周期

`Async<out T : Any>` 有统一的 `value: T?` 读取入口。`T : Any` 使「尚无值」和「成功得到空集合」可区分。
`Async.Uninitialized` 使用 `Async<Nothing>`。`RequestResult<out T : Any>` 的失败分支同样通过 `Nothing`
适配各种返回类型。无数据的成功操作可使用 `Unit`。

| 变化 | 交给业务的字段值 | 同一快照中的登记表变化 |
| --- | --- | --- |
| 初始 | `Async.Uninitialized`，没有数据 | 无记录 |
| 开始 | `Async.Loading(value)` | 加入本次记录 |
| 成功 | `Async.Success(value)`，包含本次数据 | 移除本次记录 |
| 失败或超时 | `Async.Fail(problem, value)` | 移除本次记录 |
| 协程取消 | `Async.Cancelled(value)`，允许业务继续展示保留值 | 移除本次记录，并继续传播取消 |

每次开始后只交付一个终态。登记变更和业务归并在一次状态提交中完成。`Cancelled` 仅代表本次调用停止，
不触发错误页、成功提示或自动重试。网络层返回的超时错误走 `Fail`，协程的 `CancellationException`
保持取消语义。执行操作抛出的其他普通异常在执行边界转为 `unexpected`，诊断信息只进入脱敏日志。
Reducer 本身出现的程序错误不能伪装成接口失败。

`StateFlow` 用于呈现当前快照。快速完成时 UI 可能只观察到最终值，测试应在操作挂起时检查加载状态。

## 4. 图鉴页如何调用

下面的示例只处理同一页的普通读取、强制刷新、重试和选中项变化。采用已有
[PokemonCatalog](../../../apps/pokemon-bootstrap/src/commonMain/kotlin/com/seraphim/pokemon/bootstrap/PokemonCatalog.kt)，
不在 ViewModel 拼 URL、初始化客户端或重复设置 30 分钟缓存。

### 页面契约

```kotlin
sealed interface CatalogIntent {
    data class Read(val offset: Int, val limit: Int, val refresh: Boolean) : CatalogIntent
    data class Select(val name: String?) : CatalogIntent
    data object Retry : CatalogIntent
}

data class CatalogState(
    val names: Async<List<String>> = Async.Uninitialized,
    val selectedName: String? = null,
    val failedCall: RequestInfo<CatalogIntent>? = null,
)

typealias CatalogUiState = PokemonUiState<CatalogState, CatalogIntent>
```

`names.value` 是本例唯一的列表数据来源。`failedCall` 仅在该字段失败时记录调用信息，
用于读取 `onFailure` 和重试参数。若页面需要独立展示多个区域的结果，每个区域声明自己的 `Async` 字段。

### 业务适配

```kotlin
suspend fun PokemonCatalog.readNames(
    input: CatalogIntent.Read,
): RequestResult<List<String>> {
    val page = list(input.offset, input.limit, input.refresh)
    val code = page.error
    return if (code != null) {
        RequestResult.Failure(RequestProblem(code))
    } else {
        RequestResult.Success(page.names)
    }
}
```

**先判断错误码，再判断列表是否为空。** 现有 `PokemonPage` 在请求失败时也会返回空列表。
`invalid_page`、`connection`、`timeout`、`http_*`、`invalid_response`、`cache_miss` 等由业务识别。
框架不会解析 `PokemonPage`、`NetworkResult` 或旧的 `BffResult`。其他接口只需提供对应的适配函数。

### ViewModel 调用示例

```kotlin
class CatalogViewModel(
    private val catalog: PokemonCatalog,
) : PokemonViewModel<CatalogState, CatalogIntent>(CatalogState()) {

    override fun dispatch(intent: CatalogIntent) {
        when (intent) {
            is CatalogIntent.Select -> setState { copy(selectedName = intent.name) }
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
        execute = { catalog.readNames(input) },
    ) { call, result ->
        copy(
            names = result,
            failedCall = call.takeIf { result is Async.Fail },
        )
    }
}
```

这里由图鉴页选择展示方式。首次读取派发 `Read(0, 20, false)`，主动刷新派发 `Read(0, 20, true)`。
`Select` 只更新选中项，不触发网络。`Retry` 复用失败操作的分页参数和刷新标志。
示例只展示单次调用的归并。若多个调用写同一字段，业务可根据 `call.id`、`call.operation` 和最新状态
决定采纳哪些变化。框架中没有隐式选择规则。

### 一次刷新失败时，用户实际看到什么

假设已有名称列表 L，用户选中了其中一项后点击刷新。下表仅跟踪刷新调用 R 及其重试。

| 时点 | `names` | 活跃记录 | 可见结果 |
| --- | --- | --- | --- |
| 刷新前 | `Success(L)` | 空 | 列表 L |
| R 开始 | `Loading(L)` | R，Dialog | 保留 L，显示阻塞弹窗 |
| R 超时 | `Fail(timeout, L)` | 空 | 弹窗关闭，L 和选中项保留，展示刷新失败及重试入口 |
| 用户重试 | `Loading(L)` | 新调用 R2，Dialog | 原参数重新请求 |
| R2 成功返回空集合 | `Success(emptyList())` | 空 | 展示成功空态，旧列表和失败信息均已清除 |

## 5. Compose 展示契约

在 Route 中获取业务 ViewModel，生命周期感知地收集状态。Screen 只接收 `CatalogUiState` 和事件回调。
示例中的 `CatalogScreen` 是拟议的展示入口，现有空图鉴首页不发生变化。

```kotlin
val state by viewModel.uiState.collectAsStateWithLifecycle()
CatalogScreen(state = state, onIntent = viewModel::dispatch)
```

进入页面由业务在约定的生命周期节点发出首次读取意图。重组和重新订阅只负责渲染。
Screen 通过 `state.content.names.value` 取得数据，按 `failedCall?.onFailure` 选择失败展示方式。
加载组件根据 `pageRequests` 和 `dialogRequests` 展示。表中每行只描述单次调用的组合。

| `loading` | `onFailure` | 等待期间 | 失败后 |
| --- | --- | --- | --- |
| `Page` | `ShowErrorPage` | `PokemonPageLoading` 占用内容区，导航仍可用 | `PokemonStateView` 渲染 `PokemonPageState.Error` |
| `Page` | `KeepContent` | 暂时遮住内容，保留原数据 | 恢复已有内容并显示失败提示 |
| `Dialog` | `KeepContent` | 在原页面上展示 `PokemonLoadingDialog` | 保留原页面并提示操作失败 |
| `Dialog` | `ShowErrorPage` | 在原页面上展示阻塞弹窗 | 展示阻断原因和后续操作 |

- `PokemonLoadingDialog` 拦截返回和外部点击。结束某次请求只能清理该次记录，不能无条件关闭其他请求的弹窗。
- `KeepContent` 遇到无旧值时，由页面明确提供占位和失败反馈。`null` 不能当作成功空集合。
- `Async.Success(emptyList())` 才代表本例中的成功空列表，可映射为 `PokemonPageState.Empty`。
- 使用 Moko 资源将错误码映射为可翻译文案。页面决定哪些错误允许重试，按钮只派发 `CatalogIntent.Retry`。
  `PokemonPageState` 包含文案和回调，仅在展示层构造。
- 如果需要一次性提示，可在页面状态中保存带标识的消息，展示后由 UI 派发确认意图。
  不根据某个成功或失败值在重组时重复弹提示或导航。状态中不保存 Job、Context、异常或 UI 回调。

## 6. 并发边界

**框架登记和交付每次调用，开发者决定怎样处理并发。** 不同接口可以并发，同一操作也可以并发。
框架不提供默认去重、排队、互斥、自动取消、只接受最新结果或 Page 与 Dialog 的优先级。

以下只检查请求记录和 reducer 输入，不指定最终展示哪份业务数据。

| 顺序 | 交付给业务的变化 | 活跃记录 |
| --- | --- | --- |
| A 开始 | A，`Loading` | A |
| B 开始 | B，`Loading` | A、B |
| B 先成功 | B，`Success` | A |
| A 后失败 | A，`Fail` | 空 |

即使 A 和 B 的 `operation` 完全相同，各自的 `id` 也不同。B 成功后 A 仍在等待。
页面可使用本次调用信息和自己的业务状态决定如何合并结果。框架不会用 A 发起时的快照回滚 B 已提交的更新。
若 A 被取消，只交付 A 的取消变化并移除 A。混合加载时，两个请求集合都可被页面观察，具体组合由业务页面决定。

## 7. 实现阶段的验收标准

| 场景 | 可验证结果 |
| --- | --- |
| 状态读写 | `setState` 更新选中项后，紧接着的 `withState` 读到新值。请求完成时只更新业务指定字段 |
| 单次请求 | 用可控挂起操作观察开始与结束。四种展示组合分别覆盖成功、业务失败、异常、超时、取消 |
| 保留值 | 在刷新挂起期间改变已有数据，失败或取消时选择器读取最新数据。未传选择器时旧值为空 |
| 并发请求 | 相同和不同操作都可同时登记。分别正序、逆序结束，验证每个 ID 只结束一次。业务忽略某个结果时该次加载仍清理 |
| 图鉴适配 | 空列表带错误码走失败，有效空列表走成功。重试携带原分页参数和刷新标志 |
| Android 设备 | 首次加载保留导航，弹窗阻塞输入，结束后释放。刷新失败后仍可看到旧列表。旋转不因重组重复请求或重新消费已确认的提示 |

实施时遵循 [Android 开发指南](../../android-development.md)，新增或修改的 Compose 页面和组件需提供预览。
首版仅设计 Android 层。以后涉及共享行为或共享文案变更时，按[跨端验证矩阵](../../architecture.md#哪些端需要验证)
完成适用端的功能验证。每次开发结束在仓库根目录运行 `./gradlew spotlessCheck`。
