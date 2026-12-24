# 图鉴 Android UI 组件

在 `PokemonTheme` 内使用 `com.seraphim.android.core.ui.components` 下的 Compose 组件。
由调用方传入本地化文案和状态。组件跟随当前主题，不持有网络请求、筛选条件或页面导航状态。

切到 Debug 构建变体，打开 [PokemonComponentsPreview.kt](src/debug/kotlin/com/seraphim/android/core/ui/components/PokemonComponentsPreview.kt)
即可查看深浅色预览。开启 Android Studio 的交互预览后，可以点「排序」「筛选」或「刷新图鉴」查看对应面板和弹窗。

## 在页面和容器中展示状态

用 `PokemonStateView` 展示加载、空结果或错误。它默认按内容测量，不绘制底色、搜索栏或导航栏。
由父容器提供背景、内边距和系统栏避让。传 `Modifier.fillMaxSize()` 可居中占满分配的区域。
在列表项、卡片或底部面板中可传 `Modifier.fillMaxWidth()`，也可以用 `height` 指定高度。
空态和异常在可用宽度至少为 264 dp 且高度不足 240 dp 时横排。列表项或滚动面板没有高度上限时也按宽度选择横排或竖排，滚动交给父容器。
高度充足的内容区使用居中竖排。窄小区域优先保留说明与操作，长文案在受限高度内可以滚动。
插图和五精灵加载共用主题次要文字色的 60% 不透明度，操作使用品牌色文字按钮。标题、说明和按钮不跟随插图降低不透明度。

| 状态 | 内容 | 可选操作 |
| --- | --- | --- |
| `PokemonPageState.Loading` | 五只精灵的 Lottie 动画，可选提示文字 | 请求完成后由调用方切换 |
| `PokemonPageState.Empty` | 胖丁、标题和可选说明 | 传入 `action` 展示操作按钮 |
| `PokemonPageState.Error` | 耿鬼、标题和可选说明 | 传入 `retry` 展示带刷新图标的重试按钮 |

```kotlin
val pageState = when {
    ui.loading -> PokemonPageState.Loading(labels.loading)
    ui.failed -> PokemonPageState.Error(
        title = labels.failure,
        message = labels.checkConnection,
        retry = PokemonStateAction(labels.retry, onRetry),
    )
    ui.items.isEmpty() -> PokemonPageState.Empty(
        title = labels.noResults,
        message = labels.changeFilters,
        action = PokemonStateAction(labels.reset, onResetFilters),
    )
    else -> null
}
if (pageState == null) {
    CatalogContent(ui)
} else {
    PokemonStateView(pageState, Modifier.fillMaxSize())
}
```

卡片内的紧凑加载可直接写成 `PokemonStateView(PokemonPageState.Loading(), Modifier.fillMaxWidth().height(80.dp))`。
[PokemonStatesPreview.kt](src/debug/kotlin/com/seraphim/android/core/ui/components/PokemonStatesPreview.kt)
提供三种状态的深浅色预览和嵌入卡片的示例。

## 选择加载方式

| 界面 | 组件 | 行为 |
| --- | --- | --- |
| 首次打开图鉴或重载列表 | `PokemonPageLoading` | 使用同一套五精灵动画，占满父容器分配的空间 |
| 必须等待完成的操作 | `PokemonLoadingDialog` | 精灵球弹窗拦截返回和外部点击，由业务状态关闭 |
| 单个按钮提交中 | `PokemonButton(loading = true)` | 显示小进度环并阻止重复点击 |

两份 Lottie 文件均位于 `src/main/res/raw`，每轮 1.8 秒，随组件离开组合停止播放。
页面加载放在 `Scaffold` 的内容区，阻塞弹窗与页面并列。请求成功、失败、取消或超时都应清除阻塞状态。

```kotlin
if (state.isFetching) {
    PokemonPageLoading(message = labels.loading)
} else {
    CatalogContent(state)
}
if (state.isSaving) {
    PokemonLoadingDialog(message = labels.saving)
}
```

## 按钮、弹窗和底部面板

- `PokemonButton` 提供 `Primary`、`Secondary`、`Text` 三种样式，以及 `Regular`、`Compact` 和 `Large` 三种尺寸。可传入前后图标，加载时通过 `text` 提供对应文案。
- `PokemonDialog` 默认显示单个确认按钮。传入 `dismissText` 可增加取消按钮，传入 `icon` 可显示状态图标。确认后由调用方更新显示状态。
- `PokemonBottomSheet` 负责标题栏、关闭操作、滚动内容及可选的固定底栏。使用普通的 Compose 内容，避免在滚动区域中嵌套未限制高度的纵向列表。
- `PokemonSortBottomSheet` 按 `options` 顺序显示单选项。选中后先调用 `onSelect(index)`，再调用 `onDismissRequest`。
- `PokemonFilterBottomSheet` 支持组合 `PokemonTypeFilter`、`PokemonFilterRow` 和 `PokemonFilterToggle`。属性按传入的 Map 顺序展示，`null` 表示不限。重置时仅更新草稿，应用时先调用 `onApply`，再请求关闭。关闭回调只负责收起面板。

```kotlin
if (showFilters) {
    var draft by remember { mutableStateOf(applied) }
    PokemonFilterBottomSheet(
        title = labels.filter,
        closeLabel = labels.close,
        resetText = labels.reset,
        applyText = labels.showResults,
        onReset = { draft = defaults },
        onApply = { applied = draft },
        onDismissRequest = { showFilters = false },
    ) {
        PokemonTypeFilter(
            title = labels.type,
            allText = labels.any,
            labels = labels.types,
            selected = draft.type,
            onSelect = { draft = draft.copy(type = it) },
        )
        PokemonFilterRow(
            label = labels.generation,
            options = labels.generations,
            selectedIndex = draft.generation,
            onSelect = { draft = draft.copy(generation = it) },
        )
        PokemonFilterToggle(
            label = labels.favoritesOnly,
            checked = draft.favoritesOnly,
            onCheckedChange = { draft = draft.copy(favoritesOnly = it) },
        )
    }
}
```
