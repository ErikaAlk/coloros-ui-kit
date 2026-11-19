import 'dart:ui' as ui;

import 'package:flutter/foundation.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import 'native.dart';
import 'runtime.dart';
import 'shadow_edge.dart';
import 'window_material.dart';
import 'theme.dart';
import 'tokens.g.dart';
import 'shader_asset.dart';

/// 视图级材质预设（与原生端 SystemMaterial.Presets 同名）。
/// 顺序有意义：primaryButton 及之后的预设把边缘光画在内容之上。
enum CoMaterialPreset { floatingBar, accessory, primaryButton, secondaryButton, transparentButton, topBarCircle, topBarCapsule, fab, fabLabel, chipTab }

/// 自绘材质的边缘光：用 COUI 喂给软件着色器的预设（带 * 的类型），不是系统原生渲染用的 framework 预设。
/// 附属圆钮、FAB 在 COUI 里没有软件预设，圆形借用顶栏圆钮的 CIRCLE_4，FAB 标签借用主按钮的 CONTENT_4。
CoEdgeSpec _edgeFor(CoMaterialPreset p, bool dark, bool enabled, double fraction) {
  final s = CoTokens.material.softStroke;
  return switch (p) {
    CoMaterialPreset.floatingBar => CoEdgeSpec.capsule(CoStroke.of(s.capsule12, dark)),
    CoMaterialPreset.accessory => CoEdgeSpec.circle(CoStroke.of(s.circle4, dark)),
    CoMaterialPreset.primaryButton => CoEdgeSpec.capsule(CoStroke.of(enabled ? s.content4 : s.content4Disabled, dark)),
    CoMaterialPreset.secondaryButton => CoEdgeSpec.capsule(CoStroke.of(enabled ? s.content5 : s.content5Disabled, dark)),
    CoMaterialPreset.transparentButton => CoEdgeSpec.capsule(CoStroke.of(enabled ? s.content6 : s.content6Disabled, dark)),
    // 顶栏按钮的软件预设（COUI 在窗口内用）：圆 CIRCLE_4，胶囊 CAPSULE_8
    CoMaterialPreset.topBarCircle => CoEdgeSpec.circle(CoStroke.of(s.circle4, dark)),
    CoMaterialPreset.topBarCapsule => CoEdgeSpec.capsule(CoStroke.of(s.capsule8, dark)),
    CoMaterialPreset.fab => CoEdgeSpec.circle(CoStroke.of(s.circle4, dark)),
    CoMaterialPreset.fabLabel => CoEdgeSpec.capsule(CoStroke.of(enabled ? s.content4 : s.content4Disabled, dark)),
    // ChipTab 的原生描边是 FRAMEWORK_CAPSULE_2（暗色 α0.6），那是系统渲染器的尺度；软件着色器用同族的 CAPSULE_8*（暗色 α0.15），
    // 直接把 framework 参数喂给软件着色器会亮约 4 倍（2026-11-17 真机 A/B：自绘选中标签一圈白边，原生几乎看不出）
    CoMaterialPreset.chipTab => CoEdgeSpec.capsule(CoStroke.scaled(s.capsule8, dark, fraction)),
  };
}

/// 外阴影（颜色, 高度 dp）：悬浮栏与附属圆钮为焦散下阴影（等级 7），顶栏按钮为等级 6；材质关闭时悬浮栏退回 fallbackLevel2。FAB 始终是 fallbackLevel2（12dp）。
/// ponytail: 用 Flutter 的 drawShadow（与 Android 同一套 Skia 阴影），没有复现 OplusView 覆盖的光源几何
(Color, double)? _shadowFor(CoMaterialPreset p, bool materialOff, double fraction, bool chipCaustic) {
  final s = CoTokens.shadow;
  switch (p) {
    case CoMaterialPreset.chipTab:
      if (chipCaustic) return (Color.fromARGB(s.causticUpper.alpha, 0, 0, 0), s.causticUpper.elevation * fraction);
      final ordinary = CoTokens.material.chipTab.shadow;
      return (Color.fromARGB(ordinary.alpha, 0, 0, 0), ordinary.elevation * fraction);
    case CoMaterialPreset.floatingBar:
    case CoMaterialPreset.accessory:
      return materialOff ? (s.fallbackLevel2.color, s.fallbackLevel2.elevation) : (Color.fromARGB(s.causticDown.alpha, 0, 0, 0), s.causticDown.elevation);
    case CoMaterialPreset.topBarCircle:
    case CoMaterialPreset.topBarCapsule:
      return materialOff ? null : (Color.fromARGB(s.causticUpper.alpha, 0, 0, 0), s.causticUpper.elevation);
    case CoMaterialPreset.fab:
    case CoMaterialPreset.fabLabel:
      return (s.fallbackLevel2.color, s.fallbackLevel2.elevation);
    default:
      return null;
  }
}

/// 焦散（spec 02 §2.5）：悬浮栏 level4、附属圆钮 level5 用 color_2，顶栏按钮 level2 用 color_1；其他预设没有。
({Color color, double bottom, double sdf})? _causticFor(CoMaterialPreset p, bool dark, double fraction, bool chipCaustic) {
  final c = CoTokens.caustic;
  return switch (p) {
    CoMaterialPreset.chipTab when chipCaustic => (color: c.color3.of(dark).withValues(alpha: c.color3.of(dark).a * fraction), bottom: c.level1.bottom, sdf: c.level1.sdf),
    CoMaterialPreset.floatingBar => (color: c.color2.of(dark), bottom: c.level4.bottom, sdf: c.level4.sdf),
    CoMaterialPreset.accessory => (color: c.color2.of(dark), bottom: c.level5.bottom, sdf: c.level5.sdf),
    CoMaterialPreset.topBarCircle || CoMaterialPreset.topBarCapsule => (color: c.color1.of(dark), bottom: c.level2.bottom, sdf: c.level2.sdf),
    _ => null,
  };
}

/// 自绘焦散：在 [child]（自绘材质）下面画 shaders/caustic.frag，BackdropFilter 会把它一起模糊、混色，和系统"焦散在视图下面"一致。
/// 光在轮廓外 bottom 内、轮廓内 bottom + sdf 内衰减到 0，只沿轮廓朝下的部分。
/// ponytail: 用加法混合，没做系统在亮背景（亮度 > 0.45）上的减弱；亮背景上会偏亮一点
class _CausticGlow extends StatefulWidget {
  const _CausticGlow({required this.spec, required this.child});

  final ({Color color, double bottom, double sdf}) spec;
  final Widget child;

  @override
  State<_CausticGlow> createState() => _CausticGlowState();
}

class _CausticGlowState extends State<_CausticGlow> {
  static Future<ui.FragmentProgram>? _program;
  ui.FragmentShader? _shader;

  @override
  void initState() {
    super.initState();
    _program ??= coLoadShader('caustic.frag');
    _program!.then((p) {
      if (mounted) setState(() => _shader = p.fragmentShader());
    });
  }

  @override
  void dispose() {
    _shader?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final shader = _shader;
    if (shader == null) return widget.child;
    // 只随尺寸、主题变化：单独缓存成一层
    final glow = RepaintBoundary(child: CustomPaint(painter: _CausticPainter(shader, widget.spec), child: const SizedBox.expand()));
    return Stack(fit: StackFit.passthrough, clipBehavior: Clip.none, children: [Positioned.fill(child: IgnorePointer(child: glow)), widget.child]);
  }
}

class _CausticPainter extends CustomPainter {
  _CausticPainter(this.shader, this.spec);

  final ui.FragmentShader shader;
  final ({Color color, double bottom, double sdf}) spec;

  @override
  void paint(Canvas canvas, Size size) {
    final c = spec.color, a = c.a * CoTokens.caustic.softPeak;
    final u = [size.width, size.height, 1000.0, spec.bottom, spec.bottom + spec.sdf, c.r * a, c.g * a, c.b * a, a];
    for (var i = 0; i < u.length; i++) {
      shader.setFloat(i, u[i]);
    }
    canvas.drawRect((Offset.zero & size).inflate(spec.bottom), Paint()
      ..shader = shader
      ..blendMode = BlendMode.plus);
  }

  @override
  bool shouldRepaint(_CausticPainter o) => o.spec != spec;
}

class _ShadowPainter extends CustomPainter {
  _ShadowPainter(this.shape, this.color, this.elevation);

  final ShapeBorder shape;
  final Color color;
  final double elevation;

  @override
  void paint(Canvas canvas, Size size) => canvas.drawShadow(shape.getOuterPath(Offset.zero & size), color, elevation, true);

  @override
  bool shouldRepaint(_ShadowPainter o) => o.color != color || o.elevation != elevation || o.shape != shape;
}

/// 自绘材质的配方：blur 半径（px）+ 两层混色，与系统材质参数相同。
({double radiusPx, Color c1, BlendMode m1, Color c2, BlendMode m2}) _recipe(CoMaterialPreset p, bool dark, bool enabled, Color primary, double fraction) {
  final m = CoTokens.material;
  // 主题色模糊（主按钮、FAB）：层 1 = 主色改 alpha 后 SRC_OVER（与 SystemMaterial.Presets.primaryButton / fab 相同）
  ({double radiusPx, Color c1, BlendMode m1, Color c2, BlendMode m2}) theme(double radius, int alpha, Color c2, BlendMode m2) =>
      (radiusPx: radius, c1: primary.withAlpha(alpha), m1: BlendMode.srcOver, c2: c2, m2: m2);
  switch (p) {
    case CoMaterialPreset.chipTab:
      final b = m.chipTab;
      return (radiusPx: b.radius, c1: Color.lerp(b.c1.of(dark), b.selectedC1.of(dark), fraction)!, m1: b.m1.of(dark),
        c2: Color.lerp(b.c2.of(dark), b.selectedC2.of(dark), fraction)!, m2: b.m2.of(dark));
    case CoMaterialPreset.floatingBar:
    case CoMaterialPreset.accessory:
      final b = m.bottomBar;
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
    case CoMaterialPreset.primaryButton:
      final b = m.primaryButton;
      return theme(b.radius, enabled ? b.alpha1.of(dark) : b.disabledAlpha1, enabled ? b.c2.of(dark) : b.disabledC2, b.m2.of(dark));
    case CoMaterialPreset.fab:
    case CoMaterialPreset.fabLabel:
      final b = m.fab;
      return theme(b.radius, enabled ? b.alpha1.of(dark) : b.disabledAlpha1, enabled ? b.c2.of(dark) : b.disabledC2, b.m2.of(dark));
    case CoMaterialPreset.secondaryButton:
      final b = m.secondaryButton;
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
    case CoMaterialPreset.transparentButton:
      final b = m.transparentButton;
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
    case CoMaterialPreset.topBarCircle:
    case CoMaterialPreset.topBarCapsule:
      final b = m.topBar; // 半径 0：只叠两层色
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
  }
}

/// 材质做背景的容器。
/// - 默认：Flutter 自绘，BackdropFilter 模糊 + 两层混色，参数与系统材质相同（[approximate] 为 false 时改画实色）。
/// - [CoNative.systemMaterial] 为 true 且在 ColorOS 17：原生平台视图承载系统材质（混合组合），[child] 叠在上面，光斑在原生侧画。
/// - ColorOS 上用户关了材质或省电：画 [fallbackColor]，与 COUI 自身降级一致，不画光斑。
/// 自绘模糊用 `BackdropFilter.grouped`：放在同一个 [BackdropGroup] 里、互不重叠的材质控件共用一次背景快照。
class CoMaterialSurface extends StatelessWidget {
  const CoMaterialSurface({
    super.key,
    required this.preset,
    required this.fallbackColor,
    required this.shape,
    required this.child,
    this.spotlight,
    this.approximate = true,
    this.enabled = true,
    this.fraction = 1,
    this.shadow = true,
    this.shadowFraction = 1,
  });

  /// false 时不画焦散与外阴影。
  final bool shadow;

  /// 焦散与外阴影的强度（0–1），同 COUISearchBar.updateDropShadow：焦散色 alpha × f，外阴影高度 × f。
  /// 原生材质模式（[CoNative.systemMaterial]）下只按 0.5 切换有无，避免每帧重建平台视图。
  final double shadowFraction;

  final CoMaterialPreset preset;
  final Color fallbackColor;
  final ShapeBorder shape;
  final Widget child;

  /// 按压光斑，null 不画。
  final CoSpotlightSpec? spotlight;
  final bool approximate;
  final bool enabled;
  final double fraction;

  @override
  Widget build(BuildContext context) {
    CoNative.ensureStarted();
    final dark = CoTheme.darkOf(context);
    final sf = shadowFraction.clamp(0.0, 1.0);
    return ValueListenableBuilder(
      valueListenable: CoNative.materialState,
      builder: (context, s, _) {
        if (s.useNative && defaultTargetPlatform == TargetPlatform.android && !CoDrawableMaterial.of(context)) {
          // 统一圆角的圆角矩形把半径传给原生材质（否则原生按胶囊画）；其他形状照旧
          final sh = shape;
          final radius = sh is RoundedRectangleBorder && sh.borderRadius is BorderRadius ? (sh.borderRadius as BorderRadius).topLeft.x : null;
          return _NativeMaterial(key: ValueKey(s.stroke), preset: preset, dark: dark, enabled: enabled, spotlight: spotlight, cornerRadius: radius,
              fallbackColor: fallbackColor, fraction: fraction, shadow: shadow && shadowFraction >= 0.5, child: child);
        }
        final Widget surface;
        if (!s.materialOff && CoDrawableMaterial.of(context)) {
          // 软件材质模式（对话框等窗口内）：窗口已模糊过，不再叠模糊，画半透明底色 + 文字之上的软件边缘光（COUIButton.mIsDrawMaterialEffect）
          final b = CoTokens.button;
          final fill = !enabled
              ? fallbackColor
              : switch (preset) {
                  CoMaterialPreset.primaryButton => CoThemeColor.of(context).primary.of(dark),
                  CoMaterialPreset.secondaryButton => b.drawableSecondaryBg.of(dark),
                  CoMaterialPreset.transparentButton => b.drawableTransparentBg.of(dark),
                  _ => fallbackColor,
                };
          final filled = DecoratedBox(decoration: ShapeDecoration(color: fill, shape: shape), child: child);
          surface = s.viewMaterial && !s.stroke || preset == CoMaterialPreset.chipTab && fraction == 0
              ? filled
              : CoShadowEdge(spec: _edgeFor(preset, dark, enabled, fraction), foreground: preset.index >= CoMaterialPreset.primaryButton.index, child: filled);
        } else if (s.materialOff || !approximate) {
          surface = DecoratedBox(decoration: ShapeDecoration(color: fallbackColor, shape: shape), child: child);
        } else {
          // 边缘光：按钮画在文字之上，悬浮栏画在图标之下（COUI 的绘制时机，spec 02 §5.3）；ColorOS 上随系统描边开关
          final edged = s.viewMaterial && !s.stroke || preset == CoMaterialPreset.chipTab && fraction == 0
              ? child
              : CoShadowEdge(spec: _edgeFor(preset, dark, enabled, fraction), foreground: preset.index >= CoMaterialPreset.primaryButton.index, child: child);
          final r = _recipe(preset, dark, enabled, CoThemeColor.of(context).primary.of(dark), fraction);
          final sigma = r.radiusPx == 0 ? 0.0 : (r.radiusPx * 0.57735 + 0.5) / MediaQuery.devicePixelRatioOf(context);
          // 有 BackdropGroup 祖先时共用一次背景快照（同一张卡片里互不重叠的材质控件），省掉逐个整屏拷贝
          final colors = ui.ImageFilter.compose(outer: ui.ColorFilter.mode(r.c2, r.m2), inner: ui.ColorFilter.mode(r.c1, r.m1));
          // 半径 0（顶栏按钮）只叠两层色、不模糊，也不进 BackdropGroup：Flutter 3.50 / Impeller 下这种纯混色滤镜共用快照时，
          // 转场结束后整颗按钮会变亮（暗色 30 → 89，二级页的顶栏与搜索栏，2026-11-18 PJZ110 实测；单独快照正常）
          final blurred = ClipPath(
            clipper: ShapeBorderClipper(shape: shape),
            child: r.radiusPx <= 0
                ? BackdropFilter(filter: colors, child: edged)
                : BackdropFilter.grouped(filter: ui.ImageFilter.compose(outer: colors, inner: ui.ImageFilter.blur(sigmaX: sigma, sigmaY: sigma)), child: edged),
          );
          // 焦散跟描边开关走（isCausticShadowEffectEnable：描边开且 OS ≥ 40.12）
          final cs = !shadow || sf <= 0 || s.viewMaterial && !s.stroke ? null : _causticFor(preset, dark, fraction, !s.viewMaterial || s.chipTabCaustic);
          final caustic = cs == null || sf >= 1 ? cs : (color: cs.color.withValues(alpha: cs.color.a * sf), bottom: cs.bottom, sdf: cs.sdf);
          surface = caustic == null ? blurred : _CausticGlow(spec: caustic, child: blurred);
        }
        final independentCaustic = preset == CoMaterialPreset.chipTab && s.chipTabCaustic && (s.materialOff || !approximate || CoDrawableMaterial.of(context));
        final layered = independentCaustic ? _CausticGlow(spec: _causticFor(preset, dark, fraction, true)!, child: surface) : surface;
        final outer = shadow && sf > 0 ? _shadowFor(preset, s.materialOff, fraction, s.chipTabCaustic) : null;
        final shadowed = outer == null ? layered : CustomPaint(painter: _ShadowPainter(shape, outer.$1, outer.$2 * sf), child: layered);
        final spot = spotlight;
        if (spot == null || s.materialOff) return shadowed;
        return CoSpotlight(spec: spot, shape: shape, child: shadowed);
      },
    );
  }
}

/// 平台视图四周多留的余量（dp），容纳材质外阴影（causticDown 高 24dp、光源在上方，阴影向下扩散）。
const double _outset = 40;

class _NativeMaterial extends StatefulWidget {
  const _NativeMaterial({super.key, required this.preset, required this.dark, required this.enabled, required this.spotlight, required this.child,
    required this.fallbackColor, this.cornerRadius, this.fraction = 1, this.shadow = true});

  final bool shadow;

  final CoMaterialPreset preset;
  final Color fallbackColor;
  final bool dark;
  final bool enabled;
  final CoSpotlightSpec? spotlight;
  final Widget child;
  final double? cornerRadius;
  final double fraction;

  @override
  State<_NativeMaterial> createState() => _NativeMaterialState();
}

class _NativeMaterialState extends State<_NativeMaterial> {
  int? _id;
  int? _pointer;
  bool _hasSpot = false;

  @override
  void didUpdateWidget(_NativeMaterial oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.preset == CoMaterialPreset.chipTab && _id != null) {
      const MethodChannel('coloros_ui_kit').invokeMethod<void>('chipTabFraction', [_id, widget.fraction, widget.fallbackColor.toARGB32()]);
    }
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (ModalRoute.isCurrentOf(context) == false && _hasSpot) {
      _hasSpot = false;
      _pointer = null;
      if (_id case final id?) CoNative.spot(id, 3, Offset.zero);
    }
  }

  // 光斑的弹簧在原生侧跑，这里只转发触点（相对材质左上角的逻辑像素）
  void _send(int type, PointerEvent e) {
    final id = _id;
    if (id != null) CoNative.spot(id, type, e.localPosition);
  }

  void _up(PointerEvent e) {
    if (e.pointer != _pointer) return;
    _pointer = null;
    _send(2, e);
  }

  @override
  Widget build(BuildContext context) {
    const viewType = 'coloros_ui_kit/material';
    final dark = widget.dark, spot = widget.spotlight;
    final primary = CoThemeColor.of(context).primary.of(dark);
    final params = {
      'preset': widget.preset.name,
      'dark': dark,
      'enabled': widget.enabled,
      'primary': primary.toARGB32(),
      'fallbackColor': widget.fallbackColor.toARGB32(),
      'outset': _outset,
      'fraction': widget.fraction,
      if (spot != null) 'spot': spot._toNative(dark),
      if (widget.cornerRadius != null) 'cornerRadius': widget.cornerRadius,
      if (!widget.shadow) 'shadow': false,
    };
    final content = Stack(fit: StackFit.passthrough, clipBehavior: Clip.none, children: [
      Positioned(
        left: -_outset,
        top: -_outset,
        right: -_outset,
        bottom: -_outset,
        child: PlatformViewLink(
          key: ValueKey((widget.preset, dark, widget.enabled, widget.preset == CoMaterialPreset.chipTab ? spot != null : spot,
            primary, widget.cornerRadius, widget.preset == CoMaterialPreset.chipTab ? null : widget.fallbackColor, widget.shadow)),
          viewType: viewType,
          surfaceFactory: (context, controller) => AndroidViewSurface(
            controller: controller as AndroidViewController,
            gestureRecognizers: const <Factory<OneSequenceGestureRecognizer>>{},
            hitTestBehavior: PlatformViewHitTestBehavior.transparent,
          ),
          onCreatePlatformView: (p) {
            _id = p.id;
            // 混合组合：原生 View 真正进入窗口视图层级，系统材质才能采样到背后的 Flutter 内容
            final c = PlatformViewsService.initExpensiveAndroidView(
              id: p.id,
              viewType: viewType,
              layoutDirection: TextDirection.ltr,
              creationParams: params,
              creationParamsCodec: const StandardMessageCodec(),
            );
            c.addOnPlatformViewCreatedListener(p.onPlatformViewCreated);
            c.create();
            return c;
          },
        ),
      ),
      widget.child,
    ]);
    if (spot == null) return content;
    return Listener(
      behavior: HitTestBehavior.translucent,
      onPointerDown: (e) {
        if (_pointer != null) return;
        _pointer = e.pointer;
        _hasSpot = true;
        _send(0, e);
      },
      onPointerMove: (e) {
        if (e.pointer == _pointer) _send(1, e);
      },
      onPointerUp: _up,
      onPointerCancel: _up,
      child: content,
    );
  }
}

/// 聚光参数（COUISpotLightEffect 的一档）。半径与光高单位 px（物理像素）。
class CoSpotlightSpec {
  const CoSpotlightSpec(this.blend, this.intensity, this.radiusStart, this.radiusEnd, this.lightHeight, this.ambient, this.diffuse);

  final Themed<BlendMode> blend;
  final Themed<double> intensity;
  final double radiusStart, radiusEnd, lightHeight, ambient, diffuse;

  static final opaqueMedium2 = () {
    final s = CoTokens.spotlight.opaqueMedium2;
    return CoSpotlightSpec(s.blend, s.intensity, s.radiusStart, s.radiusEnd, s.lightHeight, s.ambient, s.diffuse);
  }();
  static final opaqueMedium1 = () {
    final s = CoTokens.spotlight.opaqueMedium1;
    return CoSpotlightSpec(s.blend, s.intensity, s.radiusStart, s.radiusEnd, s.lightHeight, s.ambient, s.diffuse);
  }();
  Map<String, Object> _toNative(bool dark) {
    final sp = CoTokens.spotlight;
    List<double> spring(CoSpring s) => [s.bounce, s.response];
    return {
      'blend': blend.of(dark).name,
      'intensity': intensity.of(dark),
      'radiusStart': radiusStart,
      'radiusEnd': radiusEnd,
      'lightHeight': lightHeight,
      'ambient': ambient,
      'diffuse': diffuse,
      'glow': spring(sp.glow),
      'extinguish': spring(sp.extinguish),
      'follow': spring(sp.follow),
    };
  }

  static final transparentMedium1 = () {
    final s = CoTokens.spotlight.transparentMedium1;
    return CoSpotlightSpec(s.blend, s.intensity, s.radiusStart, s.radiusEnd, s.lightHeight, s.ambient, s.diffuse);
  }();
}

/// 按压时跟手的光斑（COUISpotLightEffectDrawable）：画在 [child] 之上并裁剪在 [shape] 内。
/// [shape] 按胶囊 / 圆 / 圆角矩形处理：取它的包围盒，圆角为短边一半。
/// 光斑亮着时挂一层 BackdropFilter（shaders/spotlight.frag 读背后像素自己算 OVERLAY / PLUS），平时没有额外开销；
/// 放在 Opacity 这类离屏图层里时位置会对不上。ColorOS 上用户关了材质或省电时不画。
/// [CoMaterialSurface] 已自带，单独用于滑块这类不是材质表面的控件。
class CoSpotlight extends StatefulWidget {
  const CoSpotlight({super.key, required this.spec, required this.shape, required this.child});

  final CoSpotlightSpec spec;
  final ShapeBorder shape;
  final Widget child;

  @override
  State<CoSpotlight> createState() => _CoSpotlightState();
}

class _CoSpotlightState extends State<CoSpotlight> with SingleTickerProviderStateMixin {
  static Future<ui.FragmentProgram>? _program;
  ui.FragmentShader? _shader;
  late final _s = CoSprings(this);
  late final _glow = _s.add(0), _fade = _s.add(0), _x = _s.add(0.5), _y = _s.add(0.5);
  bool _releasing = false;
  int? _pointer;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (ModalRoute.isCurrentOf(context) == false && (_pointer != null || _releasing)) {
      _pointer = null;
      _releasing = false;
      _glow.snap(0);
      _fade.snap(0);
    }
  }

  @override
  void initState() {
    super.initState();
    _program ??= coLoadShader('spotlight.frag');
    _program!.then((p) {
      if (mounted) setState(() => _shader = p.fragmentShader());
    });
  }

  Offset _norm(Offset p) {
    final size = (context.findRenderObject() as RenderBox).size;
    return Offset(p.dx / size.width, p.dy / size.height);
  }

  void _release(int pointer) {
    if (pointer != _pointer) return;
    _pointer = null;
    _releasing = true;
    _fade.snap(_glow.value);
    _fade.animateTo(0, CoTokens.spotlight.extinguish, fromRest: true);
  }

  @override
  void dispose() {
    _s.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final shader = _shader;
    if (shader == null || !ui.ImageFilter.isShaderFilterSupported || CoNative.materialState.value.materialOff) return widget.child;
    final sp = CoTokens.spotlight;
    return Listener(
      behavior: HitTestBehavior.translucent,
      onPointerDown: (e) {
        if (_pointer != null) return;
        _pointer = e.pointer;
        _releasing = false;
        final n = _norm(e.localPosition);
        _x.snap(n.dx);
        _y.snap(n.dy);
        _glow.snap(0);
        _glow.animateTo(1, sp.glow);
      },
      onPointerMove: (e) {
        if (e.pointer != _pointer) return;
        final n = _norm(e.localPosition);
        _x.animateTo(n.dx, sp.follow);
        _y.animateTo(n.dy, sp.follow);
      },
      onPointerUp: (e) => _release(e.pointer),
      onPointerCancel: (e) => _release(e.pointer),
      child: Stack(fit: StackFit.passthrough, children: [
        widget.child,
        Positioned.fill(child: IgnorePointer(child: AnimatedBuilder(animation: _s, builder: (context, _) => _spot(shader)))),
      ]),
    );
  }

  /// 光斑亮着时才挂 BackdropFilter。输入纹理是整屏物理像素，按控件在屏幕上的实际位置（含按压缩放）换算。
  Widget _spot(ui.FragmentShader shader) {
    final spec = widget.spec, dark = CoTheme.darkOf(context);
    final intensity = spec.intensity.of(dark) * (_releasing ? _fade.value : _glow.value);
    final box = context.findRenderObject() as RenderBox?;
    if (intensity <= 0.001 || box == null || !box.hasSize) return const SizedBox.shrink();
    final dpr = MediaQuery.devicePixelRatioOf(context);
    Offset g(Offset local) => box.localToGlobal(local) * dpr;
    final size = box.size;
    final clip = widget.shape.getOuterPath(Offset.zero & size).getBounds();
    final tl = g(clip.topLeft), br = g(clip.bottomRight);
    final scale = (br.dx - tl.dx) / (clip.width * dpr); // 按压缩放；光斑参数本来就是 px
    final radius = _releasing
        ? spec.radiusEnd + (1 - _fade.value) * 2 * spec.radiusEnd
        : spec.radiusStart + (spec.radiusEnd - spec.radiusStart) * _glow.value;
    final light = g(Offset(_x.value * size.width, _y.value * size.height));
    shader
      ..setFloat(2, light.dx)
      ..setFloat(3, light.dy)
      ..setFloat(4, spec.lightHeight * scale)
      ..setFloat(5, radius * scale)
      ..setFloat(6, intensity)
      ..setFloat(7, spec.ambient)
      ..setFloat(8, spec.diffuse)
      ..setFloat(9, tl.dx)
      ..setFloat(10, tl.dy)
      ..setFloat(11, br.dx)
      ..setFloat(12, br.dy)
      ..setFloat(13, (br - tl).dx.abs() < (br - tl).dy.abs() ? (br.dx - tl.dx) / 2 : (br.dy - tl.dy) / 2)
      ..setFloat(14, switch (spec.blend.of(dark)) { BlendMode.overlay => 0, BlendMode.plus => 1, BlendMode.srcOver => 2,
        _ => throw StateError('不支持的光斑混合模式') });
    return ClipRect(child: BackdropFilter(filter: ui.ImageFilter.shader(shader), child: const SizedBox.expand()));
  }
}
