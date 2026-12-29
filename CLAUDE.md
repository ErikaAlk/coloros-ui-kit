# CLAUDE.md — coloros-ui-kit

用户所有应用的**唯一设计来源**：把 ColorOS 17（COUI）的设计规范做成 Compose 库和 Flutter 包，小米 / 红米机型的材质换成澎湃玻璃。ColorOS 17 还在内测，之后会更新；更新时只改这个仓库，应用升级依赖即可。

## 用户已拍板的决定（2026-09-24）

- **所有移动应用使用沉浸式系统手势横条**（2026-12-28）。页面和滚动区域延伸到屏幕底边，手势区保持透明。固定控件单独避让，列表用 `coScrollBottomPadding` 留出末尾空间。接入和验收见 [spec 03](spec/03-导航与栏.md#系统手势横条)。

- **系统“移除动画”时本库所有动画都直接到位**（2026-11-18 用户决定）：COUI 的组件弹簧不受动画缩放影响照常播放，本库有意不照做，见 spec 07 §7.5。
- **完全照 COUI 原样**，包括低于通用无障碍底线的地方：按钮触控区 44dp、开关 44×24dp、底栏文字 10dp 不随系统字号缩放。这是用户的明确选择，不要"顺手"改成 48dp 或 sp。
- **可读性修正**：Compose 和 Flutter 通过 `enhancedReadability` 显式启用，网页组件默认采用。全部列在 spec 01 §1.5，新增这类修正要有数值依据，并写进同一张表。
- **系统材质按机型选择**（2026-12-22 用户决定）：小米 / 红米用澎湃玻璃，OPPO / 一加 / 真我用 ColorOS 材质，其他机型画降级外观。判定在 `MaterialVendor`，两家的参数各写各的（澎湃在 token 的 `material.hyper`，spec 14），只换材质这一层，尺寸、圆角、文字、颜色和动效仍照 COUI。
- 平台：Compose + Flutter。仓库在 `~\Workspace\code\coloros-ui-kit`，GitHub `ErikaAlk/coloros-ui-kit` 是公开仓库，设备序列号、内网地址和个人截图不要提交。
- 这个库是参数和组件的唯一来源。全局 `~\.claude\DESIGN.md`（Codex 副本 `~\.codex\DESIGN.md`，两份保持一致）是入口，并收录从 7 个系统应用浓缩的应用层设计语言：页面组织、小字注释、交互状态、文案（2026-09-24 用户要求）。它引用的数值以 token 为准，spec 改动影响到这些规则时同步更新。

## 结构与不变量

```
spec/                 规范文档（逆向整理，每个参数带来源和确认程度）+ 参照截图
tokens/coloros17.json 唯一数据源：颜色、字体、圆角、阴影、材质、弹簧、组件参数
tools/gen_tokens.py   由 tokens 生成 Kotlin、Dart、TypeScript、CSS 与 Tailwind 主题、PySide6、DTCG 与 Penpot；--check 校验生成物没被手改
research/             设计研究：来源、候选评估、路线（机制见 research/README.md）；tools/design_watch.py 追踪来源变化
web/                  React 网页组件、Storybook、Playwright 验收脚本；tokens.g.ts 与 src/styles/tokens.g.css 为生成物（见 web/README.md）
desktop/              PySide6 实现（tokens_g.py 生成）
spec/fixtures/        四端共用的行为样例，Compose、Flutter、桌面测试都读它
android/bridge/       系统材质桥（纯 Android View，反射调用 oplus-framework 或澎湃的 View 接口），:kit 和 Flutter 插件共用这份源码
android/kit/          Compose 组件库
android/sample/       Compose 演示应用（真机 A/B 用）
flutter/              Dart 包 coloros_ui_kit + example
```

- **参数只在 `tokens/coloros17.json` 里写一次。** 组件代码不许出现魔法数，全部引用生成的 token。生成物（`*Tokens.kt`、`tokens.g.dart`、`tokens.g.ts`、`tokens.g.css`、`tokens_g.py`、`*.tokens.json`、`*.penpot.json`）不许手改，改 JSON 后重新生成。
- **桥只有一份。** Flutter 插件通过 `sourceSets` 引用 `android/bridge` 的源码，不复制。
- 反射调用的系统接口一律 try/catch，以返回值判断是否生效，失败走 token 里定义的降级外观。遵守系统材质开关（见 spec 09 §5、spec 14 §4）。
- **澎湃的渐变模糊只配置一次，滚动时只改 View 的透明度**：频繁改参数在部分 Adreno 机型上会让渲染线程崩溃（spec 14 §5）。
- 不内置任何 OPPO 资产（图标、字体、图片）。图标由应用传入；字体走系统默认（ColorOS 上即 OPPO Sans）。
- 逆向素材（OPPO 的 APK、jar、jadx 结果）只在 `~\Workspace\vendor\coloros17-ui\`，**永远不进这个仓库**。spec 里只写参数和行为描述。
- **卡片不许贴在一起有代码约束**（DESIGN §6.1，用户 2026-11-17 第二次提）：`CoCardSpacing`（Compose `components/CardSpacing.kt`、Flutter `card_spacing.dart`）在 debug 构建里检查。改示例或加卡片类组件后跑 `CardSpacingTest` 和 example 的 `demo_card_spacing_test.dart`；新的卡片外观组件要包 `coCardProbe` / `CoCardProbe`，对话框、面板内容区要包 `CoNoCardZone`。不要为了过检查关掉它。
- **Compose 组件的 `pointerInput` 里不要直接读会变的参数**：手势协程第一次触摸时启动，之后只在 key 变化时重启（Compose 1.12 里 lambda 换了实例不算），读到的一直是旧值，经局部函数间接读的也算。几何、范围这类重启手势无妨的进 key，回调和选中状态走 `rememberUpdatedState`。2026-09-26 开关、滑条、滚轮、底栏都踩过，`StaleGestureTest` 守着。

## ColorOS 更新时的跟进流程

1. 从手机重新拉 APK/jar 到 `vendor\coloros17-ui\`，按 `adb shell dumpsys package <包名> | grep versionName` 记下版本，用 jadx 重新反编译（Gallery 的 COUI 最新且混淆最少，首选；oplus-framework 看系统材质接口）。
2. 与上一版逐组件 diff（资源 values、`COUIMaterial*`、组件包），把变化写进 spec 对应小节，更新 `tokens/coloros17.json`，`python tools/gen_tokens.py` 重新生成。
3. 真机 A/B：sample 里的组件与系统应用同款组件放在同一背景上截图对比（做法见 spec 09），视觉一致才算完成。
4. CHANGELOG 记录"对应 ColorOS 版本 + 改了哪些参数"，抬版本号，再让应用升级。

## 外部设计研究

- **视觉与材质的基底永远是 COUI；具体布局和交互可以参考其他应用**（用户 2026-11-16 定的长期原则）。参考别家应用时只取布局结构、信息层级、手势和交互流程；颜色、字体、圆角、材质、弹簧、按压反馈一律用本库 token。第一个这样做的是聊天（参考 X 私信，spec 10）。
- 外部资料（Apple HIG、M3、Fluent、案例库）在这几处起作用：发现 ColorOS 新版本、补 COUI 没有的场景（布局与交互可参考别家）、工程与无障碍。**不拿别家系统的视觉参数改 COUI 的 token**（澎湃玻璃是独立的 `material.hyper`，只在小米 / 红米机型生效），也不把 Liquid Glass / M3 Expressive 的视觉混进 COUI。
- 候选设计按 `research/README.md` 的模板写进 `research/candidates/`，状态改到「采纳」前，影响公开 API、全局视觉或所有组件行为的要先问用户。
- 写结论前回到原始资料核实（源码 > 带更新记录的官方规范 > 官方发布说明 > 产品录屏 > 二手文章），没核实的写明「未核实」。Apple HIG 页面加 `.md` 后缀能读到全文；m3.material.io 是前端渲染，读 androidx 源码。

## 环境坑

- 项目路径必须纯 ASCII（AGP 拒绝非 ASCII 路径）。
- Claude Code 沙箱里跑 Gradle 前要设 `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Windows\Temp`，否则 `Unable to establish loopback connection`。
- Android 使用 AGP 9.4.1、Kotlin 2.4.20、Compose BOM 2026.09.00、Gradle 9.7.1，compileSdk/targetSdk 37。AGP 9 内置 Kotlin，KGP 版本在根工程以 `apply false` 声明。Minto、拾笺、Cadence 均已接入。Flutter 示例使用 3.50.0，库的最低约束见 `flutter/pubspec.yaml`。本机独立 SDK 在 `C:/dev/flutter-3.50.0`。
- Flutter 默认用自绘材质（BackdropFilter + 两层混色 + 边缘光 + 光斑，参数同 token），保持满帧；系统材质是可选项 `CoNative.systemMaterial = true`，因为混合组合会让 Flutter 在 120Hz 下掉到约一半帧率（spec 09 §3）。
- 系统材质模式走平台视图混合组合（`initExpensiveAndroidView`），默认 surface 模式即可（实测）。平台视图四边比材质大 `_outset`（40dp）给外阴影留位置，删掉会出现齐边黑框。把原生 View 直接叠在 FlutterView 上则必须 `RenderMode.texture`。
- Flutter 光斑在原生侧画：由材质 View 自己的 onDraw 绘制（插件 `MaterialView` + `Spotlight`），Dart 只转发触点。画在 Flutter 图层只剩白光；画在兄弟 View 里混合丢失；给父容器开硬件层会让材质退化（spec 09 §3）。
- Flutter 跟手类动画用 `CoSprings`（runtime.dart），不要每个触摸事件调一次 `AnimationController.animateWith`：它从 t=0 重启，事件和帧一样密时值卡住不动（2026-09-24 光斑、跟手、开关拖动都因此卡顿）。
- Flutter 自绘材质每个 BackdropFilter 都要整屏拷一次背景（1440×3168），示例页顶部十几个材质按钮时滚动掉帧 22%、raster p90 13ms；关掉自绘模糊只剩 2–4%。同一容器里互不重叠、背景先画的材质控件用 `BackdropGroup` + `BackdropFilter.grouped` 共用一次快照，降到约 6%、raster p90 9.4ms（2026-09-24 实测）。不要给整页包一个组：快照在组内第一个滤镜处拍，之后画的内容进不了后面滤镜的输入。顶栏渐变模糊 2026-11-18 起是 6 条等半径 `ImageFilter.blur` 横条（原来的按行变半径着色器采样太稀，文字出小方格），每多一条约 +0.25ms 光栅。之前以为的“冷启动第一次滚动卡”其实是不同区域内容成本不同，同一段反复滚结果一样。
- Flutter（Impeller）用 OVERLAY 这类高级混合绘制时，会在覆盖区域（几何包围盒与父级裁剪的交集）的对角线上多混一次，露出一条细线；和几何怎么剖分无关。自绘光斑因此改成 BackdropFilter + `ImageFilter.shader`，在着色器里读背后像素自己算混合（`shaders/spotlight.frag`）。新写的 Flutter 效果不要用 `Paint.blendMode` 的高级混合（2026-09-24 实测）。
- **Impeller 的 `BackdropFilter.grouped` 配纯混色滤镜（不带模糊）会出错**：二级页转场结束后，顶栏按钮和搜索胶囊整颗变亮（暗色 30 → 89），换成单独的 `BackdropFilter` 就正常（2026-11-18，Flutter 3.50）。顶栏按钮材质因此不进组；新的纯混色材质也别进组。
- **示例测性能要用 profile 包**：debug 包（JIT）滑动本来就卡，不代表真实表现。`lab/coui-scan/flutter_build.ps1`、`flutter_perf.ps1` 构建 `main_perf.dart` 并统计帧耗时；ssh 上构建前先 `gradlew --stop`，否则复用的 daemon 会按 `C:\Users\...\Workspace` 联接路径建目录而失败。
- 与系统组件对比：Compose 示例加 `--ez bg true` 启动，用 adb push 到应用 `files/bg.png` 的图当背景、只放悬浮栏；Flutter 用 `flutter build apk --profile -t lib/main_ab.dart`，画同样的测试图案（黑、灰阶、色相）。两边同屏截图后逐像素比材质、边缘光、焦散。
- 测帧：`flutter build apk --profile -t lib/main_perf.dart`，logcat 里过滤 `PERF`，每行是 vsync 时间与 build / raster 耗时（微秒）。
- Penpot 变量改动要抄回 `tokens/coloros17.json` 再运行生成器。时长、弹簧、缓动和混合模式 Penpot 没有对应类型，不导出。`cd web && npm run penpot:verify` 用官方 `@penpot/library` 导入核对。
- Dart 代码是手写的 160 列紧凑风格，仓库不用 `dart format`：别对文件跑它，会把整份重排成 tall 风格、diff 爆掉（2026-09-24 两次误跑）。
- Git Bash 里 `adb pull /product/...` 会把路径改写成 Windows 路径，命令前加 `MSYS_NO_PATHCONV=1`。
- kit 的测试：在 `android/` 下 `.\gradlew.bat :kit:testDebugUnitTest`。Compose 手势测试在 Robolectric 上跑，固定 `@Config(sdk = [36])`；测试 JVM 要 `--add-opens java.base/jdk.internal.access`，否则每条都报 `Failed to interact with raw FileDescriptor internals`（已写在 `kit/build.gradle.kts`）。写这类测试要先摸一次把手势协程起起来、再改参数、再摸，否则测不出陈旧捕获。
- 测试机 PJZ110（ColorOS V17.0.0，API 37），在 Windows 上 USB 连接（同时常开着一个模拟器，adb 要加 `-s <序列号>`）。2026-11-17 起屏幕分辨率设成 1080×2376、density 3.0（原生 1440×3168、4.0），宽度仍是 360dp，截图量像素时按 1dp = 3px 换算。
- `adb shell input swipe` 一步就跨过 touch slop，**测不出手势判定类的 bug**。模拟真手指要用 `input motionevent DOWN/MOVE/UP`，起手先走几步 1–3px（2026-11-17 Cadence 列表划不动的问题就是这样复现的）。
- **键盘**：宿主 Activity 在清单中声明 `android:windowSoftInputMode="adjustResize"`。在 PJZ110 上用 `dumpsys window windows` 核对当前窗口的 `sim=`，结合截图、输入框坐标和可见 IME 的边界检查位置。`dumpsys input_method` 的 `mInputShown` 在 ColorOS 17 上不可靠。Robolectric 不在触摸模式，`clearFocus` 后焦点会被还给第一个可聚焦控件，测失焦要看 onFocusChanged 有没有丢过（2026-11-17）。
- **顶栏按钮材质（FRAMEWORK_TOP_BAR）不模糊**，只叠色，必须有顶栏渐变模糊托底；浮在内容上、底下没托底的控件用悬浮底栏 / 附属圆钮材质，否则后面的内容会清晰透出（2026-11-17 聊天输入栏）。
- 录屏逐帧分析：Windows 上 `py -3.12 D:\Workspace\lab\coui-scan\frames.py <mp4> <输出目录>` 打印每帧亮度并导出帧（OpenCV 已装）。全屏闪烁、转场问题先量亮度曲线。
- 应用里给二级页挡手势（防止点穿到底下那页）**不要 consume 事件**：拖动检测在越过 touch slop 之前看到事件被父级消费，就会放弃这次拖动，真手指划长列表时经常划不动。只放一个不 consume 的 `pointerInput` 占住命中区域就够了，Compose 的命中测试停在最上层的兄弟节点（2026-11-17 Cadence #32、Minto #45）。
