# Seraphim 日志

`:shared:logging` 使用 Kermit。Android 产品依赖 `:android:core:logging`，它会导出共享日志 API。
[示例 Application](../../apps/pokemon-android/src/main/kotlin/com/seraphim/android/pokemon/PokemonApplication.kt)
在启动时调用一次 `initializeLogging()`，随后再创建网络客户端。

## 业务与接口日志

```kotlin
import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.HttpLogLevel
import com.seraphim.shared.logging.SeraphimLog

val log = SeraphimLog.withTag("Catalog")
log.i { "Refresh started" }
log.e(error) { "Refresh failed" }

SeraphimLog.console.minSeverity = Severity.Warn
SeraphimLog.console.httpLevel = HttpLogLevel.BASIC
SeraphimLog.console.httpFilter = { "/api/v2/" in it }
SeraphimLog.console.tagFilter = { it == "Catalog" }
SeraphimLog.console.enabled = false
```

`createHttpClient()` 自动安装采集插件。自行创建 Ktor 客户端时，在配置块里调用
`installSeraphimHttpLogging()`。避免再装其他 HTTP 日志插件，否则可能重复输出未经脱敏的请求。
网络缓存命中时没有实际 HTTP 请求。只有控制台筛选受上述设置影响。

| HTTP 档位 | 控制台内容                                  |
|-----------|---------------------------------------------|
| NONE      | 关闭 HTTP 展示                              |
| BASIC     | 方法、脱敏 URL、状态码、耗时和失败类型      |
| HEADERS   | 在 BASIC 上增加请求与响应头                 |
| BODY      | 在 HEADERS 上增加完整文本正文，包含错误响应 |

Android Debug 默认显示所有业务日志和 BODY。Release
默认关闭控制台。请求开始时确定档位，下一次请求使用新设置。长消息在控制台分段显示，带分段编号。写入文件的文本保留完整换行和异常栈。

```text
[req=… attempt=1] --> GET https://example.org/items?page=2
Authorization: ██
--> END GET
[req=… attempt=1] <-- 200 OK https://example.org/items?page=2 (86ms)
Content-Type: application/json

{"count":1}
<-- END HTTP
```

## Android 运行时调整

在运行中的 Debug 示例应用上执行。只有 Debug 构建包含接收器，发送方须具备系统 DUMP 权限。
省略的配置保持原值，重启进程恢复默认值。传空字符串清除 url 或 tag 筛选。

```sh
adb shell am broadcast -n com.seraphim.pokemon/com.seraphim.android.core.logging.LogControlReceiver --es http BASIC --es min Warn
adb shell am broadcast -n com.seraphim.pokemon/com.seraphim.android.core.logging.LogControlReceiver --es http BODY --es url /api/v2/
adb shell am broadcast -n com.seraphim.pokemon/com.seraphim.android.core.logging.LogControlReceiver --ez enabled false
adb shell am broadcast -n com.seraphim.pokemon/com.seraphim.android.core.logging.LogControlReceiver --ez enabled true --es min Verbose --es http BODY
adb shell run-as com.seraphim.pokemon cat no_backup/logs/main/current.log
```

## 本地保存范围

两种构建都保存发给 Seraphim 的所有业务级别、异常链和 Ktor 可见的 HTTP
请求与响应。文件、二进制、持续流与一次性通道仅记录可用元信息，multipart 中的普通表单字段仍按文本处理。插件读取
Ktor 已缓存的响应，保留业务读取能力。捕获范围不包括系统和引擎在传输层追加的头。

默认遮盖常见凭证字段，包括 Authorization、Cookie、Token、密码与 API
Key。该规则无法识别全部业务隐私字段。避免将个人信息写入标签、路径和自定义字段。日志不会自动上传。

- **Android** 使用 logback-android，按进程写入 `noBackupFilesDir/logs/<进程>/`。主进程目录为 `main`
  。Debug 使用 JSONL，Release 使用 Android Keystore 和 AES-GCM 逐条加密，密钥不可用时不会回退成明文。按天和
  10 MB 轮转，归档最多 7 天和 100 MB，轮转阈值允许单条完整记录超出。保留 `initializeLogging()` 返回的
  writer，可检查 `failedWrites`、`lastError`，或在用户授权后调用挂起函数 `writer.exportTo(destination)`
  导出解密后的 JSONL 到调用方提供的 Writer。
- **iOS** 通过 `initializeIosLogging()` 使用 kermit-io，写入 Application Support/SeraphimLogs。默认每个文件约
  10 MiB，保留 10 个。控制台默认跟随 Native 二进制的调试标记。
- **Web** 通过 `initializeWebLogging(debug)` 写入 IndexedDB 的 `seraphim-logs/records`，保留最近 5000
  条。示例入口默认关闭浏览器控制台。iOS 和 Web 无额外应用层加密。

移动端使用有界后台队列，饱和时写入方可能等待。进程被强杀、设备存储不足、浏览器清理站点数据或超出保留窗口时，历史记录可能不完整。请按实际流量评估磁盘和内存预算。
