# 演进路线

按收益、必要性、复杂度、风险排序。来源是 [2026-11-基线评估.md](2026-11-基线评估.md)。完成一项就在这里划掉并写日期。
**「需确认」** 的项影响公开 API、全局视觉或所有组件的行为，动手前要用户拍板。

## 0. 先把这次的改动落地（阻塞后面所有项）

2026-11-16 已通过 Tailscale 在 Windows 上完成第 1–3 步（编译、kit 25 条测试、sample 打包、flutter analyze、flutter test 8 条全过）。剩下：

1. `python tools/gen_tokens.py --check`
2. `cd android && .\gradlew.bat :kit:testDebugUnitTest :sample:assembleDebug`（沙箱里先设 `JAVA_TOOL_OPTIONS`）
3. `cd flutter && flutter analyze && flutter test`
4. 在 sample / example 里加 TabLayout、搜索栏、转场的演示页，上 PJZ110：
   - TabLayout 对照系统里用 COUITabLayout 的页面（如时钟、相册的分类页），比字号、字重、指示条位置和时长；
   - 搜索栏对照设置首页搜索，比胶囊材质、取消键弹出、外部钮收起；
   - 转场对照设置进二级页，120fps 录屏逐帧比位移。

   2026-11-17 已上机（静态截图 + 约 30fps 录屏）：搜索栏、TabLayout 的尺寸和颜色通过，转场确认旧页变暗。动画时长和位移的逐帧对比还没做（见 2.1）。
5. 上机通过后在 CHANGELOG 去掉「未上机」标注。

## 1. 快速改进（每项 ≤ 1 天，低风险）

| 项 | 内容 | 需确认 |
|---|---|---|
| 1.1 CI | GitHub Actions：`gen_tokens.py --check`、kit 单元测试、`flutter analyze` + `flutter test`。私有仓库要算 Actions 分钟数 | 否 |
| 1.2 定时追踪 | 每天跑 `tools/design_watch.py`，有报告时提醒。可以用 Claude 的定时任务，或本机计划任务 | **是**（要在你的机器或账号上开定时任务） |
| 1.3 主题色补齐 | COUI 单色主题 10 种（spec 01 §1.3 已列）进 token `themeColor.*`，按已有比例派生 | 否 |
| 1.4 Flutter 3.50 | 工具链从 3.47.5 升到 3.50.0，先读 breaking changes | 否（但要同步升应用） |
| 1.5 spec 补打断规则 | spec 07 写明弹簧 / 曲线被打断时的行为（两端代码已经这样做） | 否 |

## 2. 中期升级（每项数天，有实现风险）

| 项 | 内容 | 需确认 |
|---|---|---|
| 2.1 跟进 ColorOS 17 正式版 | 按 CLAUDE.md 流程从手机重新拉相册、时钟、设置的 APK 和 oplus-framework，与内测基线逐组件 diff，改 spec 与 token，真机 A/B。**这是「跟上最新设计」最重要的一项**。2026-11-16 进度：已拉取 17.0.0.103 的 426 个系统包和 27 个第一方用户包。COUI 资源对 145 个应用取多数值，与基准相册 17.9.24 只有 Snackbar 5 项不一致，都是相册自己的覆盖，spec 没用到。相册 17.10.41、便签、日历、健康、设置的 3663 个 COUI 常量中，真实变化只有面板导航栏衬底渐变，已写进 spec 04 §2。**结论：正式版 COUI 参数与基线一致，token 不用改。** oplus-framework 的材质接口也没变。之后已做：组件研究（spec 05 §8、§15–17，06 §11–13），聊天对照（10 §10），AI（候选 006），系统转场（07 §7.1）。2026-11-17 真机 A/B：搜索栏、TabLayout 静态对照通过（补了搜索栏内 4dp 留白、指示条改直角）；转场逐帧看过，系统转场里旧页**会**变暗，`dim` 默认改回 true。**还剩**：搜索栏进编辑态、Tab 切换、转场位移的录屏逐帧对比（需要 120fps 录屏，`screenrecord` 只有约 30fps），搜索栏外阴影差异 | 否（流程已定），但参数变化大时先汇报 |
| ~~2.2 减弱动画~~ | 候选 001，2026-11-16 完成（Flutter `CoSprings`；Compose 框架本身已遵从），待 `flutter test` 与真机核对 | 已确认 |
| 2.3 大屏三件套（2026-11-17 列表-详情、侧边导航栏已做；侧边窗格未做） | 列表-详情双栏、侧边导航栏、侧边窗格（spec 06 §1.4、03 §9 参数已有）。targetSdk 37 后大屏上一定会出现横屏和分屏 | 否 |
| 2.4 Flutter 补齐 | `CoCard`、`CoCardRow`、`CoEmptyState`、`CoPanelTitleBar`、溢出菜单、`CoFloatingEditToolbar`、`cardModifier` | 否 |
| ~~2.5 剩余 spec 已有的件~~（2026-11-17 完成，浮动工具栏增删项的两段动画未做） | 浮动工具栏（03 §3）、可拖动滚动条（06 §6）、关于页与全屏声明（06 §7）、加载按钮、对话框单选 / 多选列表 | 否 |
| 2.6 新逆向的件（2026-11-17 日期时间选择器、左滑、字母索引、指示点、展开箭头、下拉刷新已做；Lottie 加载、Chip 标签栏、数字键盘、可展开列表、日历、限时选择器未做） | 2026-11-16 spec 已写：日期 / 时间选择器（05 §8）、左滑操作、字母索引条（06 §11、§12）、页面指示点、展开箭头、Lottie 加载（05 §15–17）。下拉刷新、拖动排序、Toast、骨架屏在 COUI 里没有（06 §13）。待实现。系统应用里还有用得多、spec 没写的：Chip 标签栏 `COUIChipTabLayout`、数字键盘 `COUINumericKeyboard`、可展开列表 `COUIExpandableRecyclerView`、日历选择器 `COUICalendarPicker`、限时选择器 `COUITimeLimitPicker`（统计见 `lab/coui-scan/results/usage.json`） | 否 |
| 2.6b 聊天收尾 | spec 10 里〔待对照〕的布局拿 X 截图核对；补会话列表行；sample / example 加聊天演示页 | 否 |
| 2.7 Cadence 接入 | 升 AGP 9 / Kotlin 2.4，接入本库，用它验证 2.3–2.6 | 否 |

## 2.8 应用按设计库重新设计（待办，等设计库完善后由用户发起）

用户 2026-11-17 定：设计库足够完善之后，再让 Claude 按设计库把各应用逐个重新设计，在那之前不单独改应用。届时一并处理：

- NavHost / AnimatedContent 加 `Modifier.coPageHost()`（旧页变暗衬黑）。截至 2026-11-17 用户在这些应用里还没看到闪屏：页面宿主后面是深色或有底色时不明显，sample 是浅色窗口背景才暴露。
- 对照 DESIGN §6.1（容器间距）、§8.1（页面 / 面板 / 对话框怎么选）、§11.7（选择控件）逐页检查。已知：Cadence 校园卡充值应为面板（钱包、支付方式用分段按钮），现在是对话框里堆卡片。
- 涉及：bird_alarm、Cadence、Minto、拾笺、NanoMuse、Happiest。

## 3. 长期探索

| 项 | 内容 | 需确认 |
|---|---|---|
| ~~3.1 动效语义层~~ | 候选 002，2026-11-16 完成六档 token；别名引用暂缓 | 已确认 |
| 3.2 容器变换 | 候选 004：先逆向相册打开照片的转场 | 否（先研究） |
| 3.3 AI 原生界面 | 候选 006：先看小布助手、AI Mind Space 用了哪些组件 | 否（先研究） |
| 3.4 DTCG 导出 | 候选 007：有设计工具需求时做 | 否 |
| 3.5 截图回归测试 | Compose 用 Roborazzi 或 Paparazzi 一类工具，Flutter 用 golden；材质部分只能测降级外观 | 否 |

## 建议的执行顺序

0 → 1.1 → 2.1 → 2.3 → 2.4 → 2.5 → 1.3 / 1.4 / 1.5 穿插 → 2.6 → 长期项。

2.1 放在新组件之前：如果正式版改了材质或弹簧参数，先改基线可以少返工一次。
