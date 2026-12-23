# Android Compose 主题

`:android:core:theme` 从 [共享资源](../../../shared/i18n/README.md) 读取 Pokédex 配色和尺寸，
提供 Material 3 主题。模块不保存用户偏好。

## 接入

Pokédex 首页通过 `implementation(project(":android:core:ui-components"))` 引入主题。
只需要主题时，也可以直接依赖 `implementation(project(":android:core:theme"))`。
`PokemonTheme` 默认跟随系统外观。应用支持手动切换时，传入当前的 `darkTheme`。
主题按该值解析资源，不修改 Activity 配置。

```kotlin
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors

@Composable
fun GrassTag(label: String, darkTheme: Boolean) {
    PokemonTheme(darkTheme = darkTheme) {
        val grass = MaterialTheme.pokemonColors.types.grass
        Surface(color = grass.background, contentColor = grass.text) {
            Text(label, Modifier.padding(PokemonDimensions.tagGap))
        }
    }
}
```

## 如何选色

- 从 `MaterialTheme.colorScheme` 读取通用角色。主操作对应 `primary`，画布对应 `surface`，
  正文和次要文字分别对应 `onSurface` 和 `onSurfaceVariant`。Figma 未定义的错误色等角色沿用 Material 3 默认值。
- 在 `PokemonTheme` 内使用 `MaterialTheme.pokemonColors` 读取收藏、选中、按下和装饰色。
  `types` 包含 18 种属性的文字和标签底色。只有一般、火、水、电、草有单独的 `cardBackground`，其余返回 `null`。
- `species` 包含皮卡丘、妙蛙种子、小火龙、杰尼龟和伊布的主色、点缀色和随主题切换的背景色。
  如 `MaterialTheme.pokemonColors.species.pikachu.background`。

`PokemonDimensions` 按 1 个设计单位对应 1 dp 转换。页边距、卡片间距、标签间距依次为
`pageMargin`、`cardGap`、`tagGap`，卡片和搜索框圆角为 `cardRadius`、`searchRadius`。

## 验证

连接 Android 设备或模拟器后，从仓库根目录运行以下命令。

```sh
./gradlew :android:core:theme:connectedDebugAndroidTest :android:core:theme:lintDebug
./gradlew spotlessCheck
```

修改共享颜色或尺寸后，按[项目验证矩阵](../../../docs/architecture.md#哪些端需要验证)验证 Android、iOS 和 Web。
