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
/// 放在页面最上层、内容滚到它下面；传 [controller] 后背景按滚动 30dp 渐显。
/// 背景是系统应用用的渐变模糊：比顶栏多出 24dp，模糊和页面底色向下淡出，没有硬边（AppBarBlurHelper）。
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
        final h = MediaQuery.paddingOf(context).top + _t.height;
        return Stack(clipBehavior: Clip.none, children: [
          Positioned(left: 0, right: 0, top: 0, height: h + CoTokens.material.topBarBlur.extraHeight, child: _TopBarBackground(f, h)),
          child!,
        ]);
      },
      child: bar,
    );
  }
}

class _TopBarBackground extends StatefulWidget {
  const _TopBarBackground(this.fraction, this.barHeight);

  final double fraction;
  final double barHeight;

  @override
  State<_TopBarBackground> createState() => _TopBarBackgroundState();
}

class _TopBarBackgroundState extends State<_TopBarBackground> {
  static Future<ui.FragmentProgram>? _program;
  ui.FragmentShader? _h, _v;
  bool _warmUp = false;

  @override
  void initState() {
    super.initState();
    if (!ui.ImageFilter.isShaderFilterSupported) return;
    _program ??= ui.FragmentProgram.fromAsset('packages/coloros_ui_kit/shaders/gradient_blur.frag');
    _program!.then((p) {
      if (!mounted) return;
      setState(() {
        _h = p.fragmentShader();
        _v = p.fragmentShader();
        _warmUp = true;
      });
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted) setState(() => _warmUp = false);
      });
    });
  }

  @override
  void dispose() {
    _h?.dispose();
    _v?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final fraction = widget.fraction;
    // 未滚动时不画；但着色器加载后的第一帧用半径 0 跑一次，让 Impeller 提前编译管线，免得第一次滚动时卡顿
    if (fraction <= 0 && !_warmUp) return const SizedBox.shrink();
    final dark = CoTheme.darkOf(context);
    final page = CoTokens.color.bgGrouped.of(dark);
    final b = CoTokens.material.topBarBlur;
    return ValueListenableBuilder(
      valueListenable: CoNative.materialState,
      builder: (context, s, _) {
        // 模糊不可用时恢复顶栏原实色背景（AppBarBlurHelper），随滚动淡入
        if (s.materialOff) {
          return Align(alignment: Alignment.topCenter, child: SizedBox(height: widget.barHeight, child: ColoredBox(color: page.withValues(alpha: fraction))));
        }
        Color c(double a) => page.withValues(alpha: page.a * a * fraction);
        // 页面底色自下而上：浅 α 0/0.7/1 于 0/0.4/1，深 α 0/0.4
        final gradient = dark
            ? LinearGradient(begin: Alignment.bottomCenter, end: Alignment.topCenter, colors: [c(0), c(b.gradientTopAlpha.of(true))])
            : LinearGradient(
                begin: Alignment.bottomCenter,
                end: Alignment.topCenter,
                colors: [c(0), c(b.gradientMidAlpha), c(b.gradientTopAlpha.of(false))],
                stops: [0, b.gradientMidPos, 1],
              );
        final h = _h, v = _v;
        Widget? blur;
        if (h != null && v != null) {
          // 按行变半径的模糊（shaders/gradient_blur.frag），横竖两遍；半径单位 px，与系统一致。
          // 输入纹理是整屏背景，覆盖层按顶在 Flutter 视图顶部计（CoTopBar 就放在那里）
          final dpr = MediaQuery.devicePixelRatioOf(context);
          final regionH = (widget.barHeight + b.extraHeight) * dpr;
          void set(ui.FragmentShader sh, double dx, double dy) => sh
            ..setFloat(2, dx)
            ..setFloat(3, dy)
            ..setFloat(4, b.gradientStart * fraction)
            ..setFloat(5, b.gradientSpeed)
            ..setFloat(6, 0)
            ..setFloat(7, regionH);
          set(h, 1, 0);
          set(v, 0, 1);
          blur = ClipRect(
            child: BackdropFilter(
              filter: ui.ImageFilter.compose(outer: ui.ImageFilter.shader(v), inner: ui.ImageFilter.shader(h)),
              child: const SizedBox.expand(),
            ),
          );
        }
        return Stack(fit: StackFit.expand, children: [
          ?blur,
          DecoratedBox(decoration: BoxDecoration(gradient: gradient)),
        ]);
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
