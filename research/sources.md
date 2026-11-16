# 设计资料来源

核实日期 2026-11-16。**核实**的意思是这次真的读到了原文（正文或源码），不是只看到标题或二手转述。
自动追踪的来源同时登记在 [watch.json](watch.json)，由 `tools/design_watch.py` 定期比对。

可信度从高到低：**源码 / 资源文件** > **官方规范页（带更新记录）** > **官方发布说明** > **真实产品录屏与截图** > **二手文章**。
二手文章只当线索，结论必须回到前三类核实。

## 一、本库的直接上游：ColorOS / COUI

| 来源 | 状态 | 看什么 | 怎么追踪 |
|---|---|---|---|
| 系统应用里的 COUI（相册、时钟、文档的 APK → jadx） | 本机 `vendor/coloros17-ui/`，当前基线是相册 17.9.24、时钟 17.6.70 | 一切参数的最终依据 | 系统更新后按 CLAUDE.md 流程重新拉取、diff |
| oplus-framework（`framework-jadx`） | 同上 | 系统材质接口 | 同上 |
| [OPPO 发布 ColorOS 17 新闻稿](https://www.oppo.com/en/newsroom/press/oppo-color-os-17/) | **已核实**（2026-11-16 读到正文） | 设计语言命名与方向 | watch.json `coui-baseline`，每周 |

新闻稿的要点：设计语言名为 **Living Flow Design**，由 Luminous Effect（更柔和、半透明的视觉与随触摸变化的光）、
Fluid Motion（元素在状态之间移动、融合、变形，跨系统保持连续）、Flexible Feedback（按钮和工具栏点按时压缩、拉伸、回弹）三部分组成；
渲染层是 Unified Rendering Architecture / Luminous Rendering Engine。10 月 13 日在深圳发布，随 Find X10 首发再逐步推送。
新闻稿**没有给任何参数**，这三点和本库已实现的材质、跟手动画、按压形变方向一致，但正式版有没有改参数只能靠重新逆向确认。

## 二、官方设计系统

| 来源 | 状态 | 看什么 | 追踪方式 |
|---|---|---|---|
| [Apple HIG · Materials](https://developer.apple.com/design/human-interface-guidelines/materials) | **已核实**，经 `.md` 版本读到全文 | Liquid Glass 用法、regular / clear 变体、可读性 | `.md` 页面末尾有更新记录表；watch.json 只比这张表 |
| Apple HIG · Motion、Accessibility | 已加入追踪，正文未细读 | 动效原则、Reduce Motion、触控尺寸 | 同上 |
| [Material 3 · Motion](https://m3.material.io/styles/motion/overview/how-it-works) | 页面是前端渲染，**抓不到正文** | 弹簧体系的设计说明 | 不直接追踪，以 androidx 源码为准 |
| [androidx `ExpressiveMotionTokens.kt` / `StandardMotionTokens.kt`](https://github.com/androidx/androidx/tree/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens) | **已核实**（读到源码常量） | M3 两套弹簧的阻尼与刚度 | watch.json，每周 |
| [Compose Material3 版本记录](https://developer.android.com/jetpack/androidx/releases/compose-material3) | **已核实** | Expressive 组件的稳定状态 | watch.json 只比顶部版本表 |
| [Fluent 2 · What's new](https://fluent2.microsoft.design/get-started/whatisnew) | 读到页面，**没有具体的 2026 更新条目** | 材质、token 结构 | watch.json，每月；与手机端相关度低 |
| [DTCG Design Tokens 2025.10](https://www.designtokens.org/tr/2025.10/) | **已核实**（读到 Format 模块正文） | token 文件格式 | watch.json 追首页，看有没有新版本 |
| HarmonyOS 设计规范、HyperOS 设计资料 | **未核实**（这次没有读） | 国内系统的同类组件（同屏竞品） | 待评估后再决定是否加入 |

## 三、平台与工程

| 来源 | 状态 | 看什么 |
|---|---|---|
| [Android 17 行为变更（targetSdk 37）](https://developer.android.com/about/versions/17/behavior-changes-17) | **已核实** | 大屏（sw ≥ 600dp）上不能再选择不遵守方向 / 尺寸调整 / 宽高比限制；桌面小组件位图内存上限；CJKV 输入法的无障碍事件 |
| [Compose 共享元素转场](https://developer.android.com/develop/ui/compose/animation/shared-elements) | **已核实** | `SharedTransitionLayout`、`sharedElement` / `sharedBounds`；不支持跨 View 互操作（`Dialog`、`ModalBottomSheet` 内不可用），不自动做形状裁剪动画 |
| [Compose Animation 版本记录](https://developer.android.com/jetpack/androidx/releases/compose-animation) | **已核实**：稳定版 1.12.1，1.13.0-rc01（2026-11-04） | 共享元素、可 seek 的转场 |
| [Flutter 版本记录](https://docs.flutter.dev/release/release-notes) | **已核实**：最新稳定版 3.50.0 | 本库工具链是 3.47.5，落后一个版本 |
| [Rive Android](https://github.com/rive-app/rive-android/releases) / [Rive Flutter](https://github.com/rive-app/rive-flutter/releases) | **已核实**：Android 11.16.3（2026-11-11） | 状态机动画运行时 |
| [Lottie Android](https://github.com/airbnb/lottie-android/releases) | **已核实**：6.7.1（2025-10-31），一年没有新版本 | 矢量动画运行时 |

## 四、真实产品与案例库

这些站点首页都打得开；登录和付费情况 2026-11-16 用网页与 AnySearch 核实过（下表）。要登录 / 付费的在 watch.json 里记为 `manual`，按周期提醒人工看，**不用用户的账号自动抓取**（使用条款未核实）。
**它们只提供「谁在用、怎么用」的证据，不提供参数。**

| 来源 | 首页可访问 | 用途 | 周期 |
|---|---|---|---|
| [Mobbin](https://mobbin.com/) | 是；**免费账号只能看部分，完整库、搜索、流程、动效要付费**（官网原话，已核实） | 头部应用的真实界面与完整流程 | 每月 |
| [Refero](https://refero.design/) | 是；**有免费套餐可以先逛，完整内容付费，没有限时试用**（refero.design/pricing，已核实） | 按组件、流程检索 | 每月 |
| [Page Flows](https://pageflows.com/) | 是；**付费**，3 天试用 $2.95（pageflows.com/pricing，已核实） | 引导、权限申请、首屏等完整流程录屏 | 每季度 |
| [60fps.design](https://60fps.design/) | 是；**不用登录**就能看列表（已核实），已改为自动追踪 | 移动端动效录屏 | 每周 |
| [Design Spells](https://www.designspells.com/) | 脚本访问返回 429（限流），浏览器可以打开；公开站点 | 微交互灵感，必须再找到落地产品 | 每月 |
| [Nicelydone](https://nicelydone.club/) | 是；示例页公开 | SaaS / Web 流程，与手机端相关度低 | 每季度 |

## 五、搜索工具

除了 Claude Code 自带的 WebSearch / WebFetch，用户级 MCP 里还有两个搜索（2026-11-16 配置，凭据在 `~/.dsh/.credentials.yaml`）：

| 工具 | 适合 | 实测 |
|---|---|---|
| **Exa**（`web_search_exa`、`web_fetch_exa`、`agent_run`） | 语义搜索，结果带发布时间和摘要，找新闻与发布说明最好用 | 搜到 X Chat 2026-04 上线、2026-08 输入栏改版；读不了 help.x.com |
| **AnySearch**（`search`、`batch_search`、`extract`、按领域路由） | 关键词搜索、价格页、文档；`batch_search` 一次 5 个查询 | 搜到 Refero、Page Flows 的价格页；`extract` 读不了 help.x.com |

做研究时三者并用：先 Exa / AnySearch 找原始链接，再用 WebFetch 或它们的抓取读原文；读不到的照旧标「未读到」。

## 六、这次没能核实的说法（不要当结论用）

- 「WWDC26 对 Liquid Glass 做了可读性、自定义方面的调整」：只有二手媒体报道，HIG Materials 页面的更新记录最后一条是 2025-09-09。
- 「M3 Expressive 在 material3 1.4.0 稳定版里基本没有」：来自社区技能页。官方版本记录能确认的是：
  `MotionScheme` 在 1.5.0-alpha15 转正，`FloatingToolbar`、`ButtonGroup` 在 1.5.0-alpha22 转正，
  `LoadingIndicator` 和 `MaterialShapes` 转正后又撤回；1.5.0 目前是 rc01。
- ColorOS 17 正式版与内测版（本库基线）在组件参数上有没有差异：新闻稿不涉及，需要重新逆向。
