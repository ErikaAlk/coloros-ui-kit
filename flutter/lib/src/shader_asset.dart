import 'dart:ui' as ui;

/// 载入本包的着色器。应用里资源键带 `packages/coloros_ui_kit/` 前缀；
/// 本包自己跑 `flutter test` 时资源按本包根目录登记，没有前缀，所以失败后再按无前缀的键试一次。
Future<ui.FragmentProgram> coLoadShader(String name) =>
    ui.FragmentProgram.fromAsset('packages/coloros_ui_kit/shaders/$name').catchError((Object _) => ui.FragmentProgram.fromAsset('shaders/$name'));
