import 'dart:ui' as ui;

import 'package:flutter/foundation.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/physics.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import 'native.dart';
import 'runtime.dart';
import 'theme.dart';
import 'tokens.g.dart';

/// 视图级材质预设（与原生端 SystemMaterial.Presets 同名）。
enum CoMaterialPreset { floatingBar, accessory, primaryButton, secondaryButton, transparentButton }

/// 非 ColorOS 设备上用 BackdropFilter 近似的配方：blur 半径（px）+ 两层混色，与系统参数相同。
({double radiusPx, Color c1, BlendMode m1, Color c2, BlendMode m2}) _recipe(CoMaterialPreset p, bool dark) {
  final m = CoTokens.material;
  switch (p) {
    case CoMaterialPreset.floatingBar:
    case CoMaterialPreset.accessory:
      final b = m.bottomBar;
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
    case CoMaterialPreset.primaryButton:
      // ponytail: 主按钮的主题色模糊（层 1 = 主色改 alpha）近似成主色实底上叠第二层，非 ColorOS 才会走到这里
      final b = m.primaryButton;
      final primary = CoTokens.color.primary.of(dark);
      return (radiusPx: b.radius, c1: primary.withAlpha(b.alpha1.of(dark)), m1: BlendMode.srcOver, c2: b.c2.of(dark), m2: b.m2.of(dark));
    case CoMaterialPreset.secondaryButton:
      final b = m.secondaryButton;
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
    case CoMaterialPreset.transparentButton:
      final b = m.transparentButton;
      return (radiusPx: b.radius, c1: b.c1.of(dark), m1: b.m1.of(dark), c2: b.c2.of(dark), m2: b.m2.of(dark));
  }
}

/// 系统材质做背景的容器。
/// - ColorOS 17 且材质开着：原生平台视图承载系统材质（混合组合），[child] 叠在上面。
/// - 非 ColorOS：BackdropFilter 模糊 + 两层混色近似（[approximate] 为 false 时改画实色）。
/// - 用户关了材质或省电：画 [fallbackColor]，与 COUI 自身降级一致。
class CoMaterialSurface extends StatelessWidget {
  const CoMaterialSurface({
    super.key,
    required this.preset,
    required this.fallbackColor,
    required this.shape,
    required this.child,
    this.approximate = true,
    this.enabled = true,
  });

  final CoMaterialPreset preset;
  final Color fallbackColor;
  final ShapeBorder shape;
  final Widget child;
  final bool approximate;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    CoNative.ensureStarted();
    final dark = CoTheme.darkOf(context);
    return ValueListenableBuilder(
      valueListenable: CoNative.materialState,
      builder: (context, s, _) {
        if (s.useNative && defaultTargetPlatform == TargetPlatform.android) {
          return Stack(fit: StackFit.passthrough, clipBehavior: Clip.none, children: [
            Positioned(left: -_outset, top: -_outset, right: -_outset, bottom: -_outset, child: _NativeMaterial(preset: preset, dark: dark, enabled: enabled)),
            child,
          ]);
        }
        final solid = s.viewMaterial || !approximate; // ColorOS 上关了材质 → 实色
        if (solid) return DecoratedBox(decoration: ShapeDecoration(color: fallbackColor, shape: shape), child: child);
        final r = _recipe(preset, dark);
        final sigma = (r.radiusPx * 0.57735 + 0.5) / MediaQuery.devicePixelRatioOf(context);
        return ClipPath(
          clipper: ShapeBorderClipper(shape: shape),
          child: BackdropFilter(
            filter: ui.ImageFilter.compose(
              outer: ui.ColorFilter.mode(r.c2, r.m2),
              inner: ui.ImageFilter.compose(outer: ui.ColorFilter.mode(r.c1, r.m1), inner: ui.ImageFilter.blur(sigmaX: sigma, sigmaY: sigma)),
            ),
            child: child,
          ),
        );
      },
    );
  }
}

/// 平台视图四周多留的余量（dp），容纳材质外阴影（causticDown 高 24dp、光源在上方，阴影向下扩散）。
const double _outset = 40;

class _NativeMaterial extends StatelessWidget {
  const _NativeMaterial({required this.preset, required this.dark, required this.enabled});

  final CoMaterialPreset preset;
  final bool dark;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    const viewType = 'coloros_ui_kit/material';
    final params = {'preset': preset.name, 'dark': dark, 'enabled': enabled, 'primary': CoTokens.color.primary.of(dark).toARGB32(), 'outset': _outset};
    return PlatformViewLink(
      key: ValueKey('${preset.name}-$dark-$enabled'),
      viewType: viewType,
      surfaceFactory: (context, controller) => AndroidViewSurface(
        controller: controller as AndroidViewController,
        gestureRecognizers: const <Factory<OneSequenceGestureRecognizer>>{},
        hitTestBehavior: PlatformViewHitTestBehavior.transparent,
      ),
      onCreatePlatformView: (p) {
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
  static final transparentMedium1 = () {
    final s = CoTokens.spotlight.transparentMedium1;
    return CoSpotlightSpec(s.blend, s.intensity, s.radiusStart, s.radiusEnd, s.lightHeight, s.ambient, s.diffuse);
  }();
}

/// 按压时跟手的光斑，画在 [child] 之上并裁剪在 [shape] 内。系统材质模糊关闭时不画（与 COUI 一致）。
class CoSpotlight extends StatefulWidget {
  const CoSpotlight({super.key, required this.spec, required this.shape, required this.child, this.enabled = true});

  final CoSpotlightSpec spec;
  final ShapeBorder shape;
  final Widget child;
  final bool enabled;

  @override
  State<CoSpotlight> createState() => _CoSpotlightState();
}

class _CoSpotlightState extends State<CoSpotlight> with TickerProviderStateMixin {
  static Future<ui.FragmentProgram>? _program;
  ui.FragmentShader? _shader;
  late final _glow = AnimationController.unbounded(vsync: this);
  late final _fade = AnimationController.unbounded(vsync: this);
  late final _x = AnimationController.unbounded(vsync: this, value: 0.5);
  late final _y = AnimationController.unbounded(vsync: this, value: 0.5);
  bool _releasing = false;
  int? _pointer;

  @override
  void initState() {
    super.initState();
    _program ??= ui.FragmentProgram.fromAsset('packages/coloros_ui_kit/shaders/spotlight.frag');
    _program!.then((p) {
      if (mounted) setState(() => _shader = p.fragmentShader());
    });
  }

  void _spring(AnimationController c, double to, CoSpring s, {double? from}) =>
      c.animateWith(SpringSimulation(s.description, from ?? c.value, to, from != null ? 0 : c.velocity));

  Offset _norm(Offset p) {
    final size = (context.findRenderObject() as RenderBox).size;
    return Offset(p.dx / size.width, p.dy / size.height);
  }

  @override
  void dispose() {
    for (final c in [_glow, _fade, _x, _y]) {
      c.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = CoNative.materialState.value;
    final on = widget.enabled && _shader != null && (state.blur || !state.viewMaterial);
    if (!on) return widget.child;
    final sp = CoTokens.spotlight;
    return Listener(
      behavior: HitTestBehavior.translucent,
      onPointerDown: (e) {
        if (_pointer != null) return;
        _pointer = e.pointer;
        _releasing = false;
        final n = _norm(e.localPosition);
        _x.value = n.dx;
        _y.value = n.dy;
        _spring(_glow, 1, sp.glow, from: 0);
      },
      onPointerMove: (e) {
        if (e.pointer != _pointer) return;
        final n = _norm(e.localPosition);
        _spring(_x, n.dx, sp.follow);
        _spring(_y, n.dy, sp.follow);
      },
      onPointerUp: (e) => _release(e.pointer),
      onPointerCancel: (e) => _release(e.pointer),
      child: AnimatedBuilder(
        animation: Listenable.merge([_glow, _fade, _x, _y]),
        builder: (context, child) => CustomPaint(
          foregroundPainter: _SpotPainter(
            shader: _shader!,
            spec: widget.spec,
            dark: CoTheme.darkOf(context),
            dpr: MediaQuery.devicePixelRatioOf(context),
            shape: widget.shape,
            pos: Offset(_x.value, _y.value),
            releasing: _releasing,
            glow: _glow.value,
            fade: _fade.value,
          ),
          child: child,
        ),
        child: widget.child,
      ),
    );
  }

  void _release(int pointer) {
    if (pointer != _pointer) return;
    _pointer = null;
    setState(() => _releasing = true);
    _spring(_fade, 0, CoTokens.spotlight.extinguish, from: _glow.value);
  }
}

class _SpotPainter extends CustomPainter {
  _SpotPainter({
    required this.shader,
    required this.spec,
    required this.dark,
    required this.dpr,
    required this.shape,
    required this.pos,
    required this.releasing,
    required this.glow,
    required this.fade,
  });

  final ui.FragmentShader shader;
  final CoSpotlightSpec spec;
  final bool dark;
  final double dpr, glow, fade;
  final ShapeBorder shape;
  final Offset pos;
  final bool releasing;

  @override
  void paint(Canvas canvas, Size size) {
    final end = spec.intensity.of(dark);
    final double intensity;
    final double radiusPx;
    if (releasing) {
      intensity = end * fade;
      radiusPx = spec.radiusEnd + (1 - fade) * 2 * spec.radiusEnd;
    } else {
      intensity = end * glow;
      radiusPx = spec.radiusStart + (spec.radiusEnd - spec.radiusStart) * glow;
    }
    if (intensity <= 0.001) return;
    shader
      ..setFloat(0, pos.dx * size.width)
      ..setFloat(1, pos.dy * size.height)
      ..setFloat(2, spec.lightHeight / dpr)
      ..setFloat(3, radiusPx / dpr)
      ..setFloat(4, intensity)
      ..setFloat(5, spec.ambient)
      ..setFloat(6, spec.diffuse);
    canvas.save();
    canvas.clipPath(shape.getOuterPath(Offset.zero & size));
    canvas.drawRect(Offset.zero & size, Paint()
      ..shader = shader
      ..blendMode = spec.blend.of(dark));
    canvas.restore();
  }

  @override
  bool shouldRepaint(_SpotPainter o) => true;
}
