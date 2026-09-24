import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import 'native.dart';
import 'shadow_edge.dart';
import 'shapes.dart';
import 'theme.dart';
import 'tokens.g.dart';

/// 软件材质模式（COUI 的 drawable material）：对话框、面板、弹出列表这类已经模糊过背后内容的容器里为 true。
/// 里面的按钮等控件不再各自模糊，改画半透明底色 + 软件边缘光。
class CoDrawableMaterial extends InheritedWidget {
  const CoDrawableMaterial({super.key, required super.child});

  static bool of(BuildContext context) => context.dependOnInheritedWidgetOfExactType<CoDrawableMaterial>() != null;

  @override
  bool updateShouldNotify(CoDrawableMaterial oldWidget) => false;
}

enum CoWindowKind { dialog, popup, panel }

/// OplusBlurParam 的混合模式：1 COLORMIX、2 OVERLAY、3 COLORDODGE、4 GLOW_OVERLAY、5 GLOW_COLORDODGE。
/// GLOW 两种没有公开算法，分别按 OVERLAY、COLORDODGE 近似。
BlendMode _mode(int m) => switch (m) {
      2 || 4 => BlendMode.overlay,
      3 || 5 => BlendMode.colorDodge,
      _ => BlendMode.srcOver,
    };

/// 窗口类组件的材质（对话框、弹出列表、面板）。系统在 ColorOS 上用窗口级模糊，这里用 Flutter 自绘同一组参数：
/// 模糊背后内容 → mix 叠色 → blend 按 mode 混合（顺序按真机像素推定），再在内容下方画软件边缘光。
/// 用户关了材质或省电时画实色。[child] 处于软件材质模式（[CoDrawableMaterial]）。
class CoWindowSurface extends StatelessWidget {
  const CoWindowSurface({super.key, required this.kind, required this.radius, required this.weight, required this.child, this.topCornersOnly = false});

  final CoWindowKind kind;
  final double radius;
  final double weight;
  final bool topCornersOnly;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    CoNative.ensureStarted();
    final dark = CoTheme.darkOf(context);
    final shape = coSmoothShape(radius, bottom: !topCornersOnly);
    final content = CoDrawableMaterial(child: child);
    return ValueListenableBuilder(
      valueListenable: CoNative.materialState,
      builder: (context, s, _) {
        final c = CoTokens.color;
        if (s.materialOff) {
          final solid = (kind == CoWindowKind.popup ? c.surfaceTop : c.surface).of(dark);
          return DecoratedBox(decoration: ShapeDecoration(color: solid, shape: shape), child: content);
        }
        final m = CoTokens.material, we = m.windowEdge;
        final (double blurPx, int mode, Color blend, Color mix) = switch (kind) {
          CoWindowKind.dialog => (m.dialogWindow.blurRadius, m.dialogWindow.mode.of(dark), m.dialogWindow.blend.of(dark), m.dialogWindow.mix.of(dark)),
          CoWindowKind.popup => (m.popupWindow.blurRadius, m.popupWindow.mode.of(dark), m.popupWindow.blend.of(dark), m.popupWindow.mix.of(dark)),
          CoWindowKind.panel => (m.panelWindow.blurRadius, m.panelWindow.mode.of(dark), m.panelWindow.blend.of(dark), m.panelWindow.mix.of(dark)),
        };
        final edge = switch (kind) {
          CoWindowKind.dialog => CoEdgeSpec.dialog(CoStroke.of(we.dialog, dark), radius, weight),
          CoWindowKind.popup => CoEdgeSpec.window(CoStroke.of(we.popup, dark), radius, weight),
          CoWindowKind.panel => CoEdgeSpec.window(CoStroke.of(we.panel, dark), radius, weight),
        };
        final sigma = (blurPx * 0.57735 + 0.5) / MediaQuery.devicePixelRatioOf(context);
        return ClipPath(
          clipper: ShapeBorderClipper(shape: shape),
          child: BackdropFilter(
            filter: ui.ImageFilter.compose(
              outer: ui.ColorFilter.mode(blend, _mode(mode)),
              inner: ui.ImageFilter.compose(outer: ui.ColorFilter.mode(mix, BlendMode.srcOver), inner: ui.ImageFilter.blur(sigmaX: sigma, sigmaY: sigma)),
            ),
            // 对话框、弹出列表把边缘光画在内容之下；面板（COUIPanelPercentFrameLayout）画在全部内容之上
            child: s.viewMaterial && !s.stroke
                ? content
                : CoShadowEdge(spec: edge, topCornersOnly: topCornersOnly, foreground: kind == CoWindowKind.panel, child: content),
          ),
        );
      },
    );
  }
}
