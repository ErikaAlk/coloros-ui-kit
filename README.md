# coloros-ui-kit

ColorOS 17 风格的界面组件库，提供 Jetpack Compose、Flutter、React 和 PySide6 四种实现。颜色、字号、圆角、动效和材质参数来自同一份数据文件。

<p>
  <img src="docs/images/home-light.png" width="250" alt="浅色首页：大标题、卡片、开关、按钮和悬浮底栏">
  <img src="docs/images/dialog-light.png" width="250" alt="浅色底部对话框">
  <img src="docs/images/controls-dark.png" width="250" alt="深色控件：复选框、标签、分段按钮、滑块和输入框">
</p>

截图来自 Compose 示例应用，在 Android 模拟器上运行，显示的是没有系统材质时的外观。

本项目是个人作品，与 OPPO、小米没有关系。设计参数由作者分析系统应用后整理，仓库不包含 OPPO 的代码、图标、字体、图片或音频。

## 包含的内容

| 目录 | 内容 |
|---|---|
| [`android/`](android) | Compose 组件库 `kit`、系统材质接入 `bridge`、示例应用 `sample` |
| [`flutter/`](flutter) | Flutter 包 `coloros_ui_kit` 和示例应用 |
| [`web/`](web/README.md) | React 组件、Storybook 和界面验收脚本 |
| [`desktop/`](desktop) | PySide6 样式、动效和部分控件 |
| [`tokens/`](tokens) | 设计参数，另有 DTCG 和 Penpot 格式 |
| [`spec/`](spec/README.md) | 设计规范，每个参数写明来源和确认程度 |
| [`research/`](research/README.md) | 设计资料的来源、评估和路线 |

Compose 和 Flutter 提供这些组件：

- **导航**：悬浮底栏、侧边导航、顶栏与大标题、标签页、搜索栏、页面转场
- **弹层**：对话框、底部面板、弹出菜单、气泡提示、Snackbar、轻提示
- **控件**：按钮、开关、复选框、单选、标签、分段按钮、滑块、步进器、输入框、数字键盘
- **选择器**：日期、时间、月历、数字滚轮
- **内容**：卡片、列表、左滑操作、拖拽排序、字母索引、下拉刷新、空状态、进度
- **场景**：聊天、流式文本与思考过程、照片转场、列表与详情双栏

## 系统材质

| 设备 | 效果 |
|---|---|
| OPPO、一加、真我（ColorOS 17） | 使用系统的模糊与边缘光。已在一加 PJZ110 上验证 |
| 小米、红米 | 使用澎湃玻璃。代码已实现，尚未在真机上验证 |
| 其他 Android 设备 | 使用普通外观 |

系统材质依赖厂商没有公开的接口，系统更新后可能失效，失效时会显示普通外观。Flutter 默认自己绘制材质，在 `runApp` 之前设置 `CoNative.systemMaterial = true` 可以改用系统材质，屏幕上有材质组件时帧率大约减半。

## 在 Compose 应用中使用

组件库没有发布到 Maven，需要下载源码并放在应用旁边：

```text
code/
  my-app/
  coloros-ui-kit/
```

```bash
git clone https://github.com/ErikaAlk/coloros-ui-kit.git
```

版本要求：AGP 9.4.1、Kotlin 2.4.20、Compose BOM 2026.09.00、`compileSdk` 37、`minSdk` 26 或更高。

```kotlin
// settings.gradle.kts
includeBuild("../coloros-ui-kit/android")
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation("click.erikaalk.coloroskit:kit")
}
```

```kotlin
CoTheme(themeColor = CoThemeColor.Orange) {
    var checked by remember { mutableStateOf(true) }
    CoCard {
        CoSwitch(checked, { checked = it })
        CoButton("完成", onClick = {})
    }
}
```

应用还需要完成以下设置：

- 在 Activity 主题中设置 `android:forceDarkAllowed="false"`，深色外观由 `CoTheme` 处理。
- 在清单的 Activity 中声明 `android:windowSoftInputMode="adjustResize"`，对话框和输入栏才能避开键盘。
- 列表末尾用 `coScrollBottomPadding` 留白，内容可以延伸到系统手势横条下方。
- 页面切换使用 `CoNavHost`，页面用 `coPage` 注册，参数与 Navigation Compose 的 `composable` 相同。

主题色默认是蓝色，可以选用内置的 `CoThemeColor`，也可以传入自己的颜色。自己绘制的内容用 `coThemeColor` 读取当前主题色。

## 在 Flutter 应用中使用

版本要求：Flutter 3.47.0 或更高，宿主 Android 工程使用 AGP 9.4.1、Kotlin 2.4.20、Gradle 9.7.1、`compileSdk` 37、`minSdk` 26。

```yaml
# pubspec.yaml
dependencies:
  coloros_ui_kit:
    path: ../coloros-ui-kit/flutter
```

```dart
CoTheme.system(
  themeColor: CoThemeColor.orange,
  child: Stack(children: [
    content,
    Align(
      alignment: Alignment.bottomCenter,
      child: CoFloatingNavigationBar(
        items: items,
        selectedIndex: index,
        onSelect: (value) => setState(() => index = value),
      ),
    ),
  ]),
)
```

用 `CoPageRoute(builder: ...)` 打开页面，可以响应 Android 预测性返回。同一张卡片里有多个 `CoButton` 时，用 `BackdropGroup` 包住卡片，可以减少模糊的绘制开销。

## 在网页和桌面应用中使用

网页组件按 shadcn/ui 的方式复制到应用中，步骤见 [web/README.md](web/README.md)。

PySide6 应用通过本地路径安装：

```bash
uv add --editable ../coloros-ui-kit/desktop
```

```python
from coloros_desktop.theme import apply
from coloros_desktop.widgets import ToastHost

apply(app)
toasts = ToastHost(main_window)
toasts.show_toast("已保存", kind="success")
```

## 运行示例

Compose 示例需要 JDK 17 或更高版本，以及 Android SDK 37：

```bash
cd android
./gradlew :sample:assembleDebug
```

安装包在 `android/sample/build/outputs/apk/debug/`。Windows 上使用 `gradlew.bat`。

Flutter 示例使用 Flutter 3.50.0：

```bash
cd flutter/example
flutter run
```

项目所在的路径只能包含英文字母、数字和常用符号，Android 构建工具不接受中文路径。

## 修改设计参数

参数只写在 `tokens/coloros17.json` 中。修改后运行生成脚本，更新各端代码、DTCG 和 Penpot 文件：

```bash
python tools/gen_tokens.py
```

`python tools/gen_tokens.py --check` 检查生成的文件是否与数据文件一致。在 Penpot 的“设计变量”面板导入 `tokens/coloros17.penpot.json` 即可使用同一套参数。

系统材质的接入细节和截图基线见 [三方应用接入](spec/09-三方应用接入.md)，开发约定和对比方法见 [CLAUDE.md](CLAUDE.md)，版本变化见 [CHANGELOG.md](CHANGELOG.md)。

## 已知限制

- 组件尺寸与 ColorOS 保持一致，部分触控区小于 48dp，底栏文字为 10dp，不随系统字号变化。
- 需要更清晰的文字和键盘焦点时，在 `CoTheme` 中开启 `enhancedReadability`，改动范围见 [可读性修正](spec/01-基础token.md#15-可读性修正)。
- Flutter 的场景组件，以及轻提示、拖拽排序和照片转场，尚未完成真机对照。

## 许可

Copyright 2026 ErikaAlk

本仓库按 [Apache License 2.0](LICENSE) 授权，可以用于个人、商业和闭源应用。分发时请保留许可证和版权声明，并注明修改过的文件。

第三方内容沿用各自的许可证，见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。ColorOS 是 OPPO 的商标，本项目与 OPPO 没有隶属关系，许可证不包含商标授权。
