import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _t = CoTokens.topBar;

/// 顶栏上的按钮：给 [icon] 画 40dp 圆形图标键，给 [text] 画最小 60×40dp 的胶囊文字键。
class CoBarAction {
  const CoBarAction({required this.semanticLabel, required this.onTap, this.text, this.icon});

  final String semanticLabel;
  final VoidCallback onTap;
  final String? text;
  final Widget Function(Color tint)? icon;
}

/// ColorOS 17 顶栏（COUIToolbar，spec 03 §6）。高 52dp（另加状态栏），导航键和菜单项各自是材质按钮。
/// 放在页面最上层、内容滚到它下面；传 [controller] 后背景按滚动 30dp 渐显为"页面底色 × α + 50px 模糊"。
class CoTopBar extends StatelessWidget {
  const CoTopBar({super.key, required this.title, this.navigation, this.actions = const [], this.controller});

  final String title;
  final CoBarAction? navigation;
  final List<CoBarAction> actions;
  final ScrollController? controller;

  @override
  Widget build(BuildContext context) {
    final bar = Padding(
      padding: EdgeInsets.only(top: MediaQuery.paddingOf(context).top),
      child: SizedBox(
        height: _t.height,
        child: Padding(
          padding: EdgeInsets.symmetric(horizontal: _t.paddingH),
          child: Row(children: [
            if (navigation != null) ...[CoBarButton(navigation!), SizedBox(width: _t.titleGap)],
            Expanded(
              child: Text(title, maxLines: 1, overflow: TextOverflow.ellipsis, style: CoTokens.type.headlineS.toTextStyle(color: CoTokens.color.label1.resolve(context))),
            ),
            for (final a in actions) ...[SizedBox(width: _t.buttonGap), CoBarButton(a)],
          ]),
        ),
      ),
    );
    final c = controller;
    if (c == null) return bar;
    return AnimatedBuilder(
      animation: c,
      builder: (context, child) {
        final offset = c.hasClients ? c.offset : 0.0;
        // 量化成 10 档，滚动中背景只在档位变化时重建
        final f = ((offset / _t.blurDistance).clamp(0.0, 1.0) * 10).round() / 10;
        return Stack(children: [Positioned.fill(child: _TopBarBackground(f)), child!]);
      },
      child: bar,
    );
  }
}

class _TopBarBackground extends StatelessWidget {
  const _TopBarBackground(this.fraction);

  final double fraction;

  @override
  Widget build(BuildContext context) {
    if (fraction <= 0) return const SizedBox.shrink();
    final dark = CoTheme.darkOf(context);
    final page = CoTokens.color.bgGrouped.of(dark);
    final b = CoTokens.material.topBarBlur;
    return ValueListenableBuilder(
      valueListenable: CoNative.materialState,
      builder: (context, s, _) {
        // 模糊不可用时恢复顶栏原实色背景（AppBarBlurHelper），随滚动淡入
        if (s.materialOff) return ColoredBox(color: page.withValues(alpha: fraction));
        final sigma = (b.radius * fraction * 0.57735 + 0.5) / MediaQuery.devicePixelRatioOf(context);
        return ClipRect(
          child: BackdropFilter(
            filter: ui.ImageFilter.blur(sigmaX: sigma, sigmaY: sigma),
            child: ColoredBox(color: page.withValues(alpha: page.a * b.alpha.of(dark) * fraction)),
          ),
        );
      },
    );
  }
}

/// 顶栏材质按钮（ToolbarMaterialEffectDelegate）：TOP_BAR 材质 + 边缘光，聚光 OPAQUE_SMALL_2（数值同 MEDIUM_2）。
class CoBarButton extends StatelessWidget {
  const CoBarButton(this.action, {super.key});

  final CoBarAction action;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final circle = action.text == null;
    final shape = circle ? const CircleBorder() : coCapsuleShape;
    final tint = c.label1.of(dark);
    final Widget inner = circle
        ? SizedBox.square(dimension: _t.buttonSize, child: Center(child: SizedBox.square(dimension: _t.iconSize, child: action.icon?.call(tint))))
        : ConstrainedBox(
            constraints: BoxConstraints(minHeight: _t.buttonSize, minWidth: _t.textButtonMinWidth),
            child: Center(
              widthFactor: 1,
              child: Padding(
                padding: EdgeInsets.symmetric(horizontal: _t.textButtonPaddingH),
                child: Text(action.text!, maxLines: 1, style: CoTokens.type.bodyL.toTextStyle(color: tint)),
              ),
            ),
          );
    return Semantics(
      label: action.semanticLabel,
      button: true,
      child: CoTouchMotion(
        child: GestureDetector(
          onTap: action.onTap,
          behavior: HitTestBehavior.opaque,
          child: CoMaterialSurface(
            preset: circle ? CoMaterialPreset.topBarCircle : CoMaterialPreset.topBarCapsule,
            // 无模糊回退：亮 couiColorBar，暗 couiColorFillSolid（spec 02 §5.2）
            fallbackColor: (dark ? c.fillSolid : c.bar).of(dark),
            shape: shape,
            spotlight: CoSpotlightSpec.opaqueMedium2,
            child: inner,
          ),
        ),
      ),
    );
  }
}

/// 返回箭头（24dp，线宽 1.8dp、圆头）：按常见形状自绘，不含 OPPO 图标资源。
class CoBackIcon extends StatelessWidget {
  const CoBackIcon(this.tint, {super.key});

  final Color tint;

  @override
  Widget build(BuildContext context) => CustomPaint(size: Size.square(_t.iconSize), painter: _BackPainter(tint));
}

class _BackPainter extends CustomPainter {
  _BackPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24;
    canvas.drawPath(
      Path()
        ..moveTo(19.5 * u, 12 * u)
        ..lineTo(5 * u, 12 * u)
        ..moveTo(11 * u, 5.5 * u)
        ..lineTo(4.5 * u, 12 * u)
        ..lineTo(11 * u, 18.5 * u),
      Paint()
        ..color = color
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.8
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
  }

  @override
  bool shouldRepaint(_BackPainter o) => o.color != color;
}
