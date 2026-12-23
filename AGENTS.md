## 项目开发原则

本仓库的所有开发任务都必须遵循以下规则。开始开发前，先阅读[项目架构与跨端验证](docs/architecture.md)
和 [Android 开发指南](docs/android-development.md)。

1. **Android 优先。** 先在 Android 上开发并验收用户操作、正常结果和异常场景。仅涉及 Android 的改动在
   Android 端验证。
2. **KMP 共享功能逐端验证。**
   根据变更涉及的模块、源集和[验证矩阵](docs/architecture.md#哪些端需要验证)
   确定适用平台。在每个支持该功能的平台上运行测试或实测，核对相同输入下的预期行为。编译、链接、打包、跳过测试或
   `NO-SOURCE` 均不能代替功能验证。
3. **记录验证结果。** 在交付说明中按[验证记录](docs/architecture.md#验证记录)
   列出各端的环境、命令或操作及实际结果。无法验证时标明待验证场景和原因。所有适用端验收通过后，才能将共享功能标为完成。
4. **全仓 Spotless 检查必须通过。** 每次开发完成后，在仓库根目录运行 `./gradlew spotlessCheck`。
   单模块检查不能替代全仓检查。若检查失败，修复后重新运行全仓检查，全部通过后才能将任务标为完成。

## Agent skills

### Issue tracker

Issues and PRDs for this repo live as GitHub issues. Uses the `gh` CLI. See
`docs/agents/issue-tracker.md`.

### Triage labels

Default canonical labels: needs-triage, needs-info, ready-for-agent, ready-for-human, wontfix. See
`docs/agents/triage-labels.md`.

### Domain docs

Single-context repo with `CONTEXT.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
