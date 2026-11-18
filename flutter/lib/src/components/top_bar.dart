import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';
import 'popup_menu.dart';

final _t = CoTokens.topBar;

/// 顶栏上的按钮：给 [icon] 画 40dp 圆形图标键，给 [text] 画最小 60×40dp 的胶囊文字键。
class CoBarAction {
  const CoBarAction({required this.semanticLabel, required this.onTap, this.text, this.icon, this.enabled = true}) : menu = null;

  const CoBarAction.menu({required this.semanticLabel, required List<CoMenuItem> items, this.text, this.icon, this.enabled = true,
    this.onTap = _menuOpened}) : menu = items;

  static void _menuOpened() {}

  final String semanticLabel;
  final VoidCallback onTap;
  final String? text;
  final Widget Function(Color tint)? icon;
  final List<CoMenuItem>? menu;
  final bool enabled;

  /// 返回绑定到当前按钮的操作。菜单使用按钮的屏幕边界定位。
  VoidCallback? callbackFor(BuildContext context) {
    if (!enabled) return null;
    if (menu == null) return onTap;
    return () {
      final box = context.findRenderObject()! as RenderBox;
      showCoMenu(context, anchor: box.localToGlobal(Offset.zero) & box.size, items: menu!);
      onTap();
    };
  }
}

/// ColorOS 17 顶栏（COUIToolbar，spec 03 §6）。高 52dp（另加状态栏），导航键和菜单项各自是材质按钮。
/// 放在页面最上层、内容滚到它下面；[controller] 是页面滚动视图的控制器，背景按滚动 30dp 渐显。**必填**（2026-11-17 起）：
/// 不传时顶栏永远没有背景，页面只好把内容 padding 到顶栏下面，违反 DESIGN §8（顶栏背景必须是渐变模糊）。确实不滚动的页面显式传 null。
/// 背景是系统应用用的渐变模糊：比顶栏多出 24dp，模糊和页面底色向下淡出，没有硬边（AppBarBlurHelper）。
///
/// [largeTitle] 为 true 时是大标题（COUICollapsingToolbarLayout）：展开区 110dp，内容顶部要留 状态栏 + `CoTokens.topBar.largeTitleHeight`；
/// 标题 32dp 随滚动上移并缩到 24dp，落进顶栏（有导航键时落在它右边），收完之后背景模糊才开始渐显；停在半收起处会吸附到最近的一端。
class CoTopBar extends StatelessWidget {
  const CoTopBar({super.key, required this.title, required this.controller, this.navigation, this.actions = const [], this.largeTitle = false});

  final String title;
  final CoBarAction? navigation;
  final List<CoBarAction> actions;
  final ScrollController? controller;
  final bool largeTitle;

  @override
  Widget build(BuildContext context) {
    // 导航键和菜单项互不重叠，背景在它们之前画好：共用一次背景快照
    final bar = BackdropGroup(
      child: Padding(
        padding: EdgeInsets.only(top: MediaQuery.paddingOf(context).top),
        child: SizedBox(
          height: _t.height,
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: _t.paddingH),
            child: Row(children: [
              if (navigation != null) ...[CoBarButton(navigation!), SizedBox(width: _t.titleGap)],
              Expanded(
                child: largeTitle
                    ? const SizedBox.shrink()
                    : Text(title, maxLines: 1, overflow: TextOverflow.ellipsis, style: CoTokens.type.headlineS.toTextStyle(color: CoTokens.color.label1.resolve(context))),
              ),
              for (final a in actions) ...[SizedBox(width: _t.buttonGap), CoBarButton(a)],
            ]),
          ),
        ),
      ),
    );
    final c = controller;
    // 大标题先收起（110 − 52 = 58dp），收完再算背景渐显
    final range = largeTitle ? _t.largeTitleHeight - _t.height : 0.0;
    if (c == null) return largeTitle ? Stack(children: [bar, _largeTitle(context, 0)]) : bar;
    final built = AnimatedBuilder(
      animation: c,
      builder: (context, child) {
        final offset = c.hasClients ? c.offset : 0.0;
        // 量化成 10 档，滚动中背景只在档位变化时重建
        final f = (((offset - range) / _t.blurDistance).clamp(0.0, 1.0) * 10).round() / 10;
        final h = MediaQuery.paddingOf(context).top + _t.height;
        return Stack(clipBehavior: Clip.none, children: [
          Positioned(left: 0, right: 0, top: 0, height: h + CoTokens.material.topBarBlur.extraHeight, child: CoBarBackdrop(f, h)),
          child!,
          if (largeTitle) _largeTitle(context, const Cubic(0.33, 0, 0.67, 1).transform((offset / range).clamp(0.0, 1.0))),
        ]);
      },
      child: bar,
    );
    return largeTitle ? _LargeTitleSnap(controller: c, range: range, child: built) : built;
  }

  /// 大标题：按 32dp 排版，收起进度 [t] 只改平移和缩放（绕左侧中点），收起后 24dp 落进顶栏。
  Widget _largeTitle(BuildContext context, double t) {
    final x0 = _t.paddingH, x1 = _t.paddingH + (navigation != null ? _t.buttonSize + _t.titleGap : 0);
    final y0 = _t.largeTitleCenter, y1 = _t.height / 2;
    final scale = 1 + (_t.largeTitleCollapsedSize / _t.largeTitleSize - 1) * t;
    return Positioned(
      left: 0,
      right: 0,
      top: MediaQuery.paddingOf(context).top,
      child: IgnorePointer(
        child: Align(
          alignment: Alignment.topLeft,
          child: Transform.translate(
            offset: Offset(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t),
            child: FractionalTranslation(
              translation: const Offset(0, -0.5),
              child: Transform.scale(
                scale: scale,
                alignment: Alignment.centerLeft,
                child: Padding(
                  padding: EdgeInsets.only(right: _t.paddingH * 2), // 平移 16dp 后右侧仍留 16dp
                  child: Semantics(
                    header: true,
                    child: Text(
                      title,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      textScaler: TextScaler.noScaling,
                      style: TextStyle(
                        fontSize: _t.largeTitleSize,
                        fontWeight: FontWeight.w600,
                        fontVariations: [FontVariation('wght', _t.largeTitleWeight.toDouble())],
                        color: CoTokens.color.label1.resolve(context),
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// 大标题吸附（COUI scrollFlags snap）：滚动停在半收起处时滑到最近的一端，弹簧 (0, 0.25)。
class _LargeTitleSnap extends StatefulWidget {
  const _LargeTitleSnap({required this.controller, required this.range, required this.child});

  final ScrollController controller;
  final double range;
  final Widget child;

  @override
  State<_LargeTitleSnap> createState() => _LargeTitleSnapState();
}

class _LargeTitleSnapState extends State<_LargeTitleSnap> {
  ScrollPosition? _pos;

  void _attach() {
    final p = widget.controller.hasClients ? widget.controller.position : null;
    if (p == _pos) return;
    _pos?.isScrollingNotifier.removeListener(_onScrolling);
    _pos = p?..isScrollingNotifier.addListener(_onScrolling);
  }

  void _onScrolling() {
    final p = _pos;
    if (p == null || p.isScrollingNotifier.value) return;
    final s = p.pixels, r = widget.range;
    // 停在内容末尾时不吸附：标题收不完的短页面，退回展开会把刚滚出来的最后几行又藏回去（与 Compose 同规则）
    if (s > 0 && s < r && s < p.maxScrollExtent) {
      const d = Duration(milliseconds: 300);
      p.animateTo(s < r / 2 ? 0 : math.min(r, p.maxScrollExtent), duration: d, curve: _CriticalSpring(2 * math.pi / _t.largeTitleSnap.response * d.inMilliseconds / 1000));
    }
  }

  @override
  Widget build(BuildContext context) {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _attach();
    });
    return widget.child;
  }

  @override
  void dispose() {
    _pos?.isScrollingNotifier.removeListener(_onScrolling);
    super.dispose();
  }
}

/// 临界阻尼弹簧（bounce 0）的位移曲线，[wt] = ω × 时长；截断到时长并归一化。
class _CriticalSpring extends Curve {
  const _CriticalSpring(this.wt);

  final double wt;

  double _x(double t) => 1 - (1 + wt * t) * math.exp(-wt * t);

  @override
  double transformInternal(double t) => _x(t) / _x(1);
}

/// 顶栏同款渐变模糊背景（系统应用 AppBarBlurHelper 的做法）：模糊半径和页面底色从一端向另一端淡出到 0，没有硬边。
/// 默认自上而下（顶栏，[barHeight] 为顶栏含状态栏的高度，组件高度另含 extraHeight）；[fromBottom] 为自下而上（聊天输入栏托底，铺满自身大小）。
class CoBarBackdrop extends StatefulWidget {
  const CoBarBackdrop(this.fraction, this.barHeight, {super.key, this.fromBottom = false});

  final double fraction;
  final double barHeight;
  final bool fromBottom;

  @override
  State<CoBarBackdrop> createState() => _CoBarBackdropState();
}

class _CoBarBackdropState extends State<CoBarBackdrop> {
  static Future<ui.FragmentProgram>? _program;
  ui.FragmentShader? _h, _v;
  bool _warmUp = false;
  final _box = GlobalKey();
  double _top = 0, _height = 0; // 自下而上时覆盖层在屏幕上的顶边与高度（逻辑像素），布局后回填

  void _measure() {
    if (!widget.fromBottom || !mounted) return;
    final r = _box.currentContext?.findRenderObject() as RenderBox?;
    if (r == null || !r.hasSize) return;
    final top = r.localToGlobal(Offset.zero).dy;
    if ((top - _top).abs() > 0.5 || (r.size.height - _height).abs() > 0.5) {
      setState(() {
        _top = top;
        _height = r.size.height;
      });
    }
  }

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
          return widget.fromBottom
              ? Padding(padding: EdgeInsets.only(top: b.extraHeight), child: ColoredBox(color: page.withValues(alpha: fraction)))
              : Align(alignment: Alignment.topCenter, child: SizedBox(height: widget.barHeight, child: ColoredBox(color: page.withValues(alpha: fraction))));
        }
        Color c(double a) => page.withValues(alpha: page.a * a * fraction);
        // 页面底色自下而上：浅 α 0/0.7/1 于 0/0.4/1，深 α 0/0.4
        final from = widget.fromBottom ? Alignment.topCenter : Alignment.bottomCenter, to = widget.fromBottom ? Alignment.bottomCenter : Alignment.topCenter;
        final gradient = dark
            ? LinearGradient(begin: from, end: to, colors: [c(0), c(b.gradientTopAlpha.of(true))])
            : LinearGradient(
                begin: from,
                end: to,
                colors: [c(0), c(b.gradientMidAlpha), c(b.gradientTopAlpha.of(false))],
                stops: [0, b.gradientMidPos, 1],
              );
        final h = _h, v = _v;
        Widget? blur;
        if (h != null && v != null) {
          // 按行变半径的模糊（shaders/gradient_blur.frag），横竖两遍；半径单位 px，与系统一致。
          // 输入纹理是整屏背景，覆盖层按顶在 Flutter 视图顶部计（CoTopBar 就放在那里）
          final dpr = MediaQuery.devicePixelRatioOf(context);
          final regionH = widget.fromBottom ? _height * dpr : (widget.barHeight + b.extraHeight) * dpr;
          if (widget.fromBottom) WidgetsBinding.instance.addPostFrameCallback((_) => _measure());
          void set(ui.FragmentShader sh, double dx, double dy) => sh
            ..setFloat(2, dx)
            ..setFloat(3, dy)
            ..setFloat(4, b.gradientStart * fraction)
            ..setFloat(5, b.gradientSpeed)
            ..setFloat(6, widget.fromBottom ? _top * dpr : 0)
            ..setFloat(7, regionH)
            ..setFloat(8, widget.fromBottom ? 1 : 0);
          set(h, 1, 0);
          set(v, 0, 1);
          blur = ClipRect(
            child: BackdropFilter(
              filter: ui.ImageFilter.compose(outer: ui.ImageFilter.shader(v), inner: ui.ImageFilter.shader(h)),
              child: const SizedBox.expand(),
            ),
          );
        }
        return Stack(key: _box, fit: StackFit.expand, children: [
          ?blur,
          DecoratedBox(decoration: BoxDecoration(gradient: gradient)),
        ]);
      },
    );
  }
}

/// 顶栏材质按钮（ToolbarMaterialEffectDelegate）：TOP_BAR 材质 + 边缘光，聚光 OPAQUE_SMALL_2（数值同 MEDIUM_2）。
class CoPanelTitleBar extends StatelessWidget {
  const CoPanelTitleBar({super.key, required this.title, required this.dismiss, this.confirm});

  final String title;
  final CoBarAction dismiss;
  final CoBarAction? confirm;

  @override
  Widget build(BuildContext context) => SizedBox(height: _t.height, child: Padding(
    padding: EdgeInsets.symmetric(horizontal: _t.paddingH),
    child: Row(children: [
      CoBarButton(dismiss),
      Expanded(child: Padding(padding: EdgeInsets.symmetric(horizontal: _t.titleGap), child: Semantics(header: true, child:
        Text(title, maxLines: 1, overflow: TextOverflow.ellipsis, textAlign: TextAlign.center,
          style: CoTokens.type.headlineS.toTextStyle(color: CoTokens.color.label1.resolve(context)))))),
      if (confirm != null) CoBarButton(confirm!) else SizedBox(width: _t.textButtonMinWidth),
    ]),
  ));
}

class CoBarButton extends StatelessWidget {
  const CoBarButton(this.action, {super.key});

  final CoBarAction action;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final circle = action.text == null;
    final shape = circle ? const CircleBorder() : coCapsuleShape;
    final tint = (action.enabled ? c.label1 : c.label3).of(dark);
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
      enabled: action.enabled,
      child: CoTouchMotion(
        enabled: action.enabled,
        child: GestureDetector(
          onTap: action.callbackFor(context),
          behavior: HitTestBehavior.opaque,
          child: CoMaterialSurface(
            preset: circle ? CoMaterialPreset.topBarCircle : CoMaterialPreset.topBarCapsule,
            // 无模糊回退：亮 couiColorBar，暗 couiColorFillSolid（spec 02 §5.2）
            fallbackColor: (dark ? c.fillSolid : c.bar).of(dark),
            shape: shape,
            spotlight: action.enabled ? CoSpotlightSpec.opaqueMedium2 : null,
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
