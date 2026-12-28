# coloros-ui-kit

把 ColorOS 17 的设计规范（COUI 组件库 + 系统材质）做成 Compose 库和 Flutter 包，作为我所有应用的统一设计来源。

- 规范从系统应用里的 COUI 逆向整理，每个参数都标了来源和确认程度，见 `spec/`。
- 所有移动应用使用沉浸式系统手势横条。滚动内容延伸到屏幕底边，固定控件避开手势区。Compose 和 Flutter 使用 `coScrollBottomPadding` 设置列表末尾留白，详见[系统手势横条](spec/03-导航与栏.md#系统手势横条)。
- 所有参数只在 `tokens/coloros17.json` 写一次，脚本生成 Kotlin、Dart、TypeScript 和设计工具可读取的 DTCG 文件。
- 按机型使用系统材质：OPPO / 一加 / 真我用 ColorOS 17 材质（反射调用 oplus-framework 的公开类，三方应用可用，已实测），小米 / 红米用澎湃玻璃（[spec 14](spec/14-澎湃材质.md)，尚未真机验证）；其他设备退回 COUI 自身的降级外观。

## 现状

原生应用默认沿用 COUI 主题色、10sp 输入提示与错误文字。需要[增强可读性](spec/01-基础token.md#15-可读性修正)时，Compose 使用 `CoTheme(themeColor = CoThemeColor.Orange, enhancedReadability = true) { … }`，Flutter 在 `CoTheme` 或 `CoTheme.system` 传入 `enhancedReadability: true`。启用后部分内置主题调整文字对比度，输入提示与错误文字放大至 12sp，主要 Compose 控件在键盘聚焦时显示焦点环。网页组件默认采用增强可读性参数。

两端的 `CoStreamingText` 接收持续追加的累计正文。`CoThinkingSection` 提供进行中与完成状态，展开状态由应用保存。Flutter 示例从首页“流式文本与思考过程”进入，Compose 示例从“新组件”进入。[设计来源和接口行为](research/candidates/006-AI原生界面.md)

| 部分 | 状态 |
|---|---|
| token 与生成器 | 可用 |
| 系统材质桥（视图级、窗口级、平滑圆角） | 可用，PJZ110 / ColorOS V17.0.0 实测 |
| 澎湃材质（小米 / 红米机型的玻璃、经典模糊、顶栏渐变模糊） | 已实现并通过编译，还没有在小米真机上运行过 |
| Compose：主题、跟手动画、聚光、材质表面 | 可用 |
| Compose：悬浮底栏（含附属圆钮）、开关、按钮 | 可用，与系统组件 A/B 对比过 |
| Compose：对话框、弹出菜单、列表卡片 | 可用，对照时钟设置页、蓝牙改名对话框验证 |
| Flutter：主题、跟手动画、聚光、材质表面、悬浮底栏、开关、按钮 | 可用，PJZ110 实测（系统材质走平台视图混合组合） |
| Flutter：对话框、弹出菜单（窗口类材质 + 边缘光，按钮走软件材质模式） | 可用，与 Compose 系统模糊版对比过 |
| Flutter：列表卡片（CoListItem、CoCardGroup、CoCategoryTitle） | 可用，对照时钟设置页 |
| 顶栏 CoTopBar（材质圆钮 / 胶囊文字键、滚动模糊背景、大标题收起与吸附） | Compose、Flutter 可用，对照时钟设置页、时钟首页 |
| 面板 CoBottomSheet / showCoBottomSheet（实色或窗口模糊） | Compose、Flutter 可用 |
| 复选框、Chip、分段按钮（段宽分配、指示器宽度弹跳、拖动橡皮筋）、滑块（含甩动、按压光斑） | Compose、Flutter 可用（交互上机验证） |
| 输入框、进度条 / 环形进度 / 加载圈、Snackbar、红点、步进器 | Compose、Flutter 可用（错误态、步进、Snackbar 上机验证） |
| 气泡提示、滚轮选择器、悬浮按钮（含展开子项） | Compose、Flutter 可用（点选、甩动、展开 / 收起顺序上机验证）。Compose 数字滚轮支持无障碍服务直接指定刻度。 |
| 独立卡片 CoCard、自定义卡片行 CoCardRow、面板顶栏 CoPanelTitleBar、顶栏溢出菜单、编辑工具栏 | Compose、Flutter 可用；Flutter 的设置演示使用独立卡片，首页搜索入口使用自定义卡片行 |
| 空状态 CoEmptyState | Compose、Flutter 可用，支持标题、说明、插图和操作 |
| TabLayout CoTabLayout、搜索栏 CoSearchBar、页面转场（CoPageTransitions / CoPageRoute） | Compose 示例从“新组件”进入，Flutter 示例从“搜索闹钟”进入，可按名称、时间和日期分类筛选 |
| 聊天：会话列表行、气泡、回应条、输入栏、正在输入、日期分隔 | Compose、Flutter 均提供组件。Flutter 示例从首页进入私信列表，可打开对话、回复和发送消息 |
| 场景组件：单选 / 多选对话框、日期 / 时间 / 日期时间选择器、页面指示点、展开箭头、加载按钮、左滑操作（含拉到底删除）、字母索引条、可拖动滚动条、下拉刷新、浮动工具栏、侧边导航栏、列表-详情双栏、关于页头、全屏声明页 | Compose、Flutter 可用（2026-11-17）。Compose 版在 PJZ110 上跑过 sample「场景组件」页：对话框、加载、选择器、指示点、左滑展开 / 点删除 / 拉到底删除都验证过；**还没和系统应用逐项 A/B**，Flutter 版只编译和测试过 |
| Chip 标签栏、月历、限时选择器、数字键盘、可展开分组、Lottie 加载 | Compose、Flutter 均提供。Flutter 示例从首页“日期与输入”进入；Lottie 动画由调用方提供。见 [补充控件](spec/11-补充控件.md) |
| 照片转场 CoPhotoTransition | Compose、Flutter 均提供，参数来自相册 17.9.24（spec 07 §10）。两端示例各有“照片转场”页；真机与相册的逐帧对照尚待 |
| 标签 | COUITagView 由应用使用 Box / Container 组合图标、10dp 白字和底色 |
| 轻提示堆叠 CoToastHost、拖拽排序 CoReorderableList、浮层定位 coFloatingPlacement、窗口分级 coWindowClass | Compose、Flutter 可用，行为与网页、桌面一致（[交互规格](spec/12-交互规格.md)、[大屏布局](spec/13-大屏与桌面布局.md)）。两端示例各有“轻提示与排序”页；真机手感尚待验证 |
| 网页组件（React，Radix UI / Motion / Floating UI / Sonner / dnd kit / Recharts / Lucide / Tailwind CSS） | 可用，每个组件有 Storybook 故事，Playwright 五视口验收通过。见 [web/README.md](web/README.md) |
| PySide6 桌面：样式、动效、浮层定位、轻提示、排序列表、Lucide 图标 | 可用，Windows 上测试通过 |
| Penpot 设计变量 `tokens/coloros17.penpot.json` | 可用，Penpot 官方库导入核对通过 |

## 在应用里使用（Compose）

应用的工具链要和本库一致：AGP 9.4.1 / Kotlin 2.4.20 / Compose BOM 2026.09.00。本地引用（Minto 2026-09-24 起这样接入）：

```kotlin
// settings.gradle.kts
includeBuild("../coloros-ui-kit/android")
```

```kotlin
// app/build.gradle.kts
dependencies { implementation("click.erikaalk.coloroskit:kit") }
```

```kotlin
CoTheme {
    CoSwitch(checked, onCheckedChange = { checked = it })
    CoButton("完成", onClick = {})
    CoFloatingNavigationBar(items, selectedIndex, onSelect = { selectedIndex = it })
}
```

宿主 Activity 主题要设 `android:forceDarkAllowed="false"`，深色由 `CoTheme` 自己画。

在宿主 Activity 的清单中声明 `android:windowSoftInputMode="adjustResize"`，让系统从创建窗口时就按键盘高度分发 Insets。对话框、面板、聊天输入栏会让出键盘空间。普通表单的滚动容器使用 `imePadding()`，聚焦的输入框会滚进可见区。`CoTheme` 在点按空白处时清除焦点、收起键盘。

页面切换使用 `CoNavHost(rememberNavController(), startDestination)`，页面用 `coPage` 注册，参数与 Navigation Compose 的 `composable` 相同，也支持类型化路由。打开页面和点按返回按钮使用 COUI 转场，Android 预测性返回手势直接驱动两页的位置和上一页的亮度。转场途中可以随时侧滑或切换到下一页，页面从当前位置继续。自定义 NavHost 可分别使用 `CoPageTransitions.previewEnter()` 和 `previewExit()` 配置预测性返回，并使用 `Modifier.coPageHost()` 提供转场背景。

`CoTopBar` 的 `scrolledPx` 必填：内容滚到顶栏下面，背景随滚动渐显成渐变模糊。

对话框操作通过 `CoAlertDialog.buttons` 传入。`CoDialogButton(enabled = false)` 禁用操作；`dismissOnClick = false` 可执行刷新等保持窗口的动作。两个按钮默认并排，文字放不下时自动改为竖排。

主题色每个应用自己定，默认 COUI 蓝。用现成的 COUI 主题：Compose `CoTheme(themeColor = CoThemeColor.Orange)`，Flutter `CoTheme.system(themeColor: CoThemeColor.orange, child: …)`；用自己的颜色就直接构造 `CoThemeColor(...)`，按 COUI 的比例派生：容器 15%（暗 25%）、禁用 30%、焦点 12%（暗 20%）、焦点描边取 primaryText 的 40%（spec 01 §1.3）。主题色怎么用（每屏只点一处）见全局 DESIGN.md 第 4 章。
自己画的东西要主题色时读 `coThemeColor`（Flutter `CoThemeColor.of(context)`），别读 `CoTokens.Color.primary*`，那是蓝主题的值。

## 在应用里使用（Flutter）

使用 `CoPageRoute(builder: ...)` 打开页面，首页也通过同一路由创建时，两页会共同响应 Android 预测性返回。宿主应用需启用系统预测性返回，页面可以使用 `PopScope` 控制能否返回。

```yaml
# pubspec.yaml
dependencies:
  coloros_ui_kit:
    path: ../coloros-ui-kit/flutter
```

宿主 Android 工程要求：AGP 9.4.1 / Kotlin 2.4.20 / Gradle 9.7.1，`compileSdk = 37`，`minSdk = 26`。插件不自带 AGP，跟随宿主。

```dart
CoTheme.system(
  child: Stack(children: [
    content,
    Align(
      alignment: Alignment.bottomCenter,
      child: CoFloatingNavigationBar(items: items, selectedIndex: i, onSelect: (v) => setState(() => i = v)),
    ),
  ]),
)
```

FlutterActivity 保持默认渲染模式即可。完整示例见 `flutter/example`。

材质默认由 Flutter 自己画（模糊、混色、边缘光、光斑，参数与系统材质相同）。每个材质控件都是一层 BackdropFilter，Impeller 每层都要整屏拷一次背景；同一张卡片里放了多个 `CoButton` 时，用 `BackdropGroup` 包住卡片，让它们共用一次拷贝（互不重叠、卡片背景先画，结果不变）。顶栏、悬浮栏、悬浮按钮内部已经分好组。想改用真系统材质（按机型为 ColorOS 材质或澎湃玻璃），在 `runApp` 前设 `CoNative.systemMaterial = true`；代价是屏幕上有材质组件时 Flutter 帧率大约减半。

## 修改设计参数

```bash
python tools/gen_tokens.py
```

修改 `tokens/coloros17.json` 后运行，重新生成各端代码和 `tokens/coloros17.tokens.json`。设计工具可直接导入后者，明暗主题值分别在 light、dark 子项。`--check` 校验所有产物是否与源文件一致。

Penpot：在“设计变量”面板选“导入”，选 `tokens/coloros17.penpot.json`。文件含 `core`、`mode/light`、`mode/dark` 三个集合和“外观 / 浅色”“外观 / 深色”两个主题，颜色、尺寸、圆角、字号、字体档位、浮层阴影都能导入；时长、弹簧、缓动和混合模式 Penpot 没有对应类型，不导出。从 Penpot 改了变量值后，导出多文件 JSON，把改动抄回 `tokens/coloros17.json` 再运行生成器（token 仍以仓库为准）。`cd web && npm run penpot:verify` 用 Penpot 官方 `@penpot/library` 导入核对，并生成可直接打开的 `web/dist/penpot/coloros17.penpot`。

## 在网页与桌面里使用

网页组件、主题与验收脚本见 [web/README.md](web/README.md)。PySide6：

```bash
uv add --editable ../coloros-ui-kit/desktop
```

```python
from coloros_desktop.theme import apply
from coloros_desktop.widgets import ToastHost, SortableList, place_popup

apply(app)                      # 本库样式，关掉 Qt 自带的菜单动画
toasts = ToastHost(main_window)
toasts.show_toast("已保存", kind="success")
```

## 演示应用

Flutter 示例使用 Flutter 3.50.0、Dart 3.14。独立卡片使用 `CoCard(child: ...)`，卡片行用 `CoCardRow(position: ..., children: [...])`，自定义区域可放置 `Expanded`、文字或其他组件。给卡片行的 `cardBuilder` 传入包装函数即可给可见卡片添加 Hero，左右外边距仍由列表管理。

Compose 和 Flutter 的十种单色主题各有亮暗截图基线。本地校验命令及测试环境见[接入规范](spec/09-三方应用接入.md)。

```bash
cd android && ./gradlew.bat :sample:assembleDebug
```

产物在 `android/sample/build/outputs/apk/debug/`。Flutter 示例：`cd flutter/example && flutter build apk --debug`。

测帧：`flutter build apk --profile -t lib/main_perf.dart`，logcat 里过滤 `PERF`，每行是 vsync 时间与 build / raster 耗时（微秒）。

A/B 对比：Compose 示例加 `--ez bg true` 启动，用 adb push 到应用 `files/bg.png` 的图当背景、只放悬浮栏；Flutter 用 `flutter build apk --profile -t lib/main_ab.dart`，画同样的测试图案（黑、灰阶、色相）。两边同屏截图后逐像素比材质、边缘光、焦散。在 Claude Code 沙箱里构建前要设 `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Windows\Temp`。

## 设计研究与演进

`research/` 记录外部设计资料的来源与核实状态、候选设计的评估、演进路线；`python tools/design_watch.py` 抓取追踪清单里的来源并报告变化。机制说明见 [research/README.md](research/README.md)。

## 注意

- 系统材质接口是 OPPO 和小米未公开的，OTA 可能变化；每次调用都校验返回值，失败就降级。
- 仓库里不包含任何 OPPO 的代码、图标、字体或音频。逆向素材只放在本机 `~\Workspace\vendor\coloros17-ui\`。
- 按用户决定，组件尺寸完全照 COUI，包括低于 48dp 的触控区和不随系统字号缩放的 10dp 文字。
