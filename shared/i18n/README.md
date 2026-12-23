# 共享文案、颜色与尺寸

`:shared:i18n` 集中配置 [MOKO Resources](https://github.com/icerockdev/moko-resources)。 Android、iOS
和 Wasm 浏览器目标使用同一套 XML 文案、颜色和生成的 `com.seraphim.shared.i18n.MR`。

## 维护配色和尺寸

[Pokédex 设计变量](https://www.figma.com/design/5Rkl75XCBKIYXAhBLuNGup/Pokemon?node-id=0-1&view=variables)
的三个集合分别对应以下资源。

| Figma 集合 | 共享定义 | 使用方式 |
|---|---|---|
| 色彩 | [colors.xml](src/commonMain/moko-resources/colors/colors.xml) 中的 62 个双模式色 | 优先按用途读取，如 `MR.colors.pokemon_background_canvas` |
| 品牌与图鉴 | 同一文件中的 116 个基础色与 7 个界面别名 | `pokemon_palette_` 前缀，包含品牌、中性色、5 组图鉴配色和 18 种属性色 |
| 尺寸 | [PokemonSizes.kt](src/commonMain/kotlin/com/seraphim/shared/i18n/PokemonSizes.kt) | 3 个间距、2 个圆角，平台将数值转换为逻辑单位 |

修改颜色时先改基础色。Moko 在同一 XML 中解析 `@color/` 引用。双模式色的 `<light>` 和 `<dark>`
分别引用基础色。指向双模式色的界面别名也要分别引用对应的基础色。带透明度的色值按 `#RRGGBBAA` 填写。
Android 生成日间和夜间资源，iOS 生成颜色资源目录，Wasm 可分别读取 `lightColor` 和 `darkColor`。
Android Compose 的接入方式见[主题模块](../../android/core/theme/README.md)。

## 维护文案

- [base/strings.xml](src/commonMain/moko-resources/base/strings.xml) 定义英文原文和资源键。
- [zh/strings.xml](src/commonMain/moko-resources/zh/strings.xml) 提供中文翻译。
- 新增语言时，在 `src/commonMain/moko-resources/<语言代码>/strings.xml` 中提供与 `base`
  一致的键。将支持的语言同步添加到 [Android 语言列表](src/androidMain/res/xml/seraphim_locales_config.xml)。
- 使用按用途命名的键，例如 `pokemon_empty_title` 和 `theme_switch_to_dark`。无需翻译的应用名称由应用模块维护。

## 接入

Android 模块在 `dependencies` 中添加 `implementation(project(":shared:i18n"))`。 KMP 模块在
`commonMain.dependencies` 中添加同一依赖。生成插件只在本模块配置。

MOKO 生成的字符串是扩展属性。Android Compose 可使用当前配置解析资源。

```kotlin
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_empty_title

@Composable
fun EmptyTitle() {
    Text(stringResource(MR.strings.pokemon_empty_title.resourceId))
}
```

应用清单中的 `android:localeConfig="@xml/seraphim_locales_config"` 启用
[Android 13 及以上的应用语言设置](https://developer.android.com/guide/topics/resources/app-languages)。
未匹配到翻译时，Android 使用英文原文。

iOS 的基础语言设为 `en`。接入静态 Framework 时，按
[MOKO 的 iOS 打包说明](https://github.com/icerockdev/moko-resources#iosmacos-static-kotlin-frameworks-support)
将资源包复制进应用。Wasm 目标生成本地化 JSON，浏览器宿主需随应用分发并加载对应资源。

## 验证

在仓库根目录执行。iOS 编译需要 macOS 和 Xcode，设备测试需要已连接的 Android 设备或模拟器。

```sh
./gradlew :shared:i18n:compileAndroidMain :shared:i18n:compileKotlinWasmJs
./gradlew :shared:i18n:compileKotlinIosArm64 :shared:i18n:compileKotlinIosSimulatorArm64
./gradlew :apps:pokemon-android:connectedDebugAndroidTest
```
