# 更新记录

## Unreleased

对应 ColorOS V17.0.0（PJZ110，Android 17），COUI 取自相册 17.9.24、时钟 17.6.70。

- token 单一数据源 `tokens/coloros17.json` 与生成器（Kotlin Compose、材质桥、Dart）。
- 系统材质桥：视图级材质（模糊 + 双层混色、边缘光、内阴影、平滑圆角、焦散、外阴影光源）、窗口级模糊、G2 平滑圆角路径、系统材质开关与省电状态监听。
- Compose：`CoTheme`、`CoText`、跟手动画 `coTouchMotion`、聚光 `coSpotlight`、`CoMaterialSurface`、`CoSmoothShape`。
- Compose 组件：`CoFloatingNavigationBar`（时钟样式、相册附属圆钮样式、滑动切换）、`CoSwitch`、`CoButton`（主、次、透明，大小两档）。
- Compose 组件（已写，未上机验证）：`CoAlertDialog`（底部、居中，窗口级模糊）、`CoPopupMenu`、`CoListItem` / `CoCardGroup` / `CoCategoryTitle`。
- Flutter 包 `coloros_ui_kit`：`CoTheme`、`CoTouchMotion`、`CoSpotlight`（GLSL）、`CoMaterialSurface`（ColorOS 上走平台视图混合组合调用系统材质，其他设备用 BackdropFilter 近似）、`CoFloatingNavigationBar`、`CoSwitch`、`CoButton`；Android 端直接编译 `android/bridge` 源码。示例应用 `flutter/example`。
