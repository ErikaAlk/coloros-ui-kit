import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import 'tokens.g.dart';

// 着色器样式常量来自 token（material.shadowEdge）；生成的每个预设是独立类型，这里转成统一结构。
class _Edge {
  _Edge(dynamic e)
      : refW = e.refW, refH = e.refH, nearSolid = e.nearSolid, nearFade = e.nearFade, farSolid = e.farSolid, farFade = e.farFade,
        alphaNear = e.alphaNear, alphaFar = e.alphaFar, nearFull = e.nearFull, nearTail = e.nearTail, farFull = e.farFull, farTail = e.farTail;
  final double refW, refH, nearSolid, nearFade, farSolid, farFade, alphaNear, alphaFar, nearFull, nearTail, farFull, farTail;
}

class _Glow {
  _Glow(dynamic g)
      : refW = g.refW, refH = g.refH, alpha = g.alpha, offsetY = g.offsetY, scaleX = g.scaleX, scaleY = g.scaleY, fadeIn = g.fadeIn, curveMix = g.curveMix;
  final double refW, refH, alpha, offsetY, scaleX, scaleY, fadeIn, curveMix;
}

final _s = CoTokens.material.shadowEdge;
final _edge0 = _Edge(_s.edge0), _edge1 = _Edge(_s.edge1), _edge2 = _Edge(_s.edge2);
final _glow0 = _Glow(_s.glow0), _glow1 = _Glow(_s.glow1), _glow2 = _Glow(_s.glow2);

/// 一组描边参数（StrokeEffectParams 里给着色器用的四项），取自 token 的 softStroke / windowEdge。
class CoStroke {
  CoStroke.of(dynamic preset, bool dark)
      : alpha = preset.edgeAlpha.of(dark), widthDp = preset.edgeWidth.of(dark), fadeIn = preset.fadeIn.of(dark), fadeScale = preset.fadeScale.of(dark);

  CoStroke.scaled(dynamic preset, bool dark, double fraction)
      : alpha = preset.edgeAlpha.of(dark) * fraction, widthDp = preset.edgeWidth.of(dark) * fraction,
        fadeIn = preset.fadeIn.of(dark) * fraction, fadeScale = preset.fadeScale.of(dark) * fraction;

  final double alpha, widthDp, fadeIn, fadeScale;
}

/// 边缘光的形状与样式组合（spec 02 §5.3）。
class CoEdgeSpec {
  const CoEdgeSpec._(this._edge, this._glow, this.weight, this.radius, this.stroke);

  /// 胶囊：EDGE_0 + SHADOW_0，weight 1（半径取短边一半）。
  factory CoEdgeSpec.capsule(CoStroke stroke) => CoEdgeSpec._(_edge0, _glow0, 1, 0, stroke);

  /// 圆：EDGE_1 + SHADOW_1，weight 2。
  factory CoEdgeSpec.circle(CoStroke stroke) => CoEdgeSpec._(_edge1, _glow1, 2, -1, stroke);

  /// 对话框：EDGE_2 + SHADOW_0。
  factory CoEdgeSpec.dialog(CoStroke stroke, double radius, double weight) => CoEdgeSpec._(_edge2, _glow0, weight, radius, stroke);

  /// 面板、弹出列表：EDGE_2 + SHADOW_2。
  factory CoEdgeSpec.window(CoStroke stroke, double radius, double weight) => CoEdgeSpec._(_edge2, _glow2, weight, radius, stroke);

  final _Edge _edge;
  final _Glow _glow;
  final double weight;
  final double radius; // -1 = 边长一半（圆）
  final CoStroke stroke;

  /// 着色器的 30 个 float，顺序同 shadow_edge.frag 的 uniform 声明。长度为逻辑像素。
  List<double> uniforms(Size size, double dpr, {bool topCornersOnly = false}) {
    final w = size.width, h = size.height, e = _edge, g = _glow;
    final unit = 0.34 * math.max(1.0, dpr) / dpr; // 1 设计单位（0.34dp）
    final wu = math.max(1.0, w) / unit, hu = math.max(1.0, h) / unit;

    // 高光段按实际尺寸拉伸：多出的宽度加到满值段，渐隐尾巴保持绝对长度。返回 (满值止点, 归零点)，单位为 w + h 的倍数
    List<double> fade(double full, double tail) {
      final refPerim = 2 * (e.refW + e.refH), perim = 2 * (wu + hu);
      final total = full + tail, len = total * refPerim;
      if (len > e.refW) {
        final t = tail * refPerim;
        final f = (len - e.refW + wu - t) / perim;
        return [f, f + t / perim];
      }
      if (total <= 0) return [full, full + tail];
      final k = (wu - (e.refW - len)) / perim;
      return [full * k / total, (full + tail) * k / total];
    }

    final ref = math.max(e.nearSolid + e.nearFade, e.farSolid + e.farFade);
    final k = stroke.widthDp > 0 ? stroke.widthDp / ref : 1 / dpr;
    final minW = 2 / dpr; // 每段至少 2 物理像素
    final nearS = math.max(e.nearSolid * k, minW), farS = math.max(e.farSolid * k, minW);
    final nf = fade(e.nearFull, e.nearTail), ff = fade(e.farFull, e.farTail);
    final r = radius < 0 ? math.min(w, h) / 2 : radius;
    final rb = topCornersOnly ? 0.0 : r;
    return [
      w, h,
      r, r, rb, rb, // 左上、右上、右下、左下
      weight, dpr,
      nearS, nearS + math.max(e.nearFade * k, minW),
      farS, farS + math.max(e.farFade * k, minW),
      e.alphaNear * stroke.alpha, e.alphaFar * stroke.alpha,
      nf[0], nf[1], ff[0], ff[1],
      0, // angle：COUI 预设全为 0
      4, 0.8, // 边缘截面曲线
      g.alpha * stroke.fadeIn, 0,
      g.fadeIn * stroke.fadeScale * unit,
      0, g.offsetY * unit,
      (g.scaleX - 1) * g.refW / wu + 1, (g.scaleY - 1) * g.refH / hu + 1,
      4, g.curveMix,
    ];
  }
}

/// 在 [child] 之下（[foreground] 为 false）或之上画边缘光与内发光。放在材质模糊层里面，别包在 BackdropFilter 外面。
class CoShadowEdge extends StatefulWidget {
  const CoShadowEdge({super.key, required this.spec, required this.child, this.foreground = false, this.topCornersOnly = false});

  final CoEdgeSpec spec;
  final Widget child;
  final bool foreground;
  final bool topCornersOnly;

  @override
  State<CoShadowEdge> createState() => _CoShadowEdgeState();
}

class _CoShadowEdgeState extends State<CoShadowEdge> {
  static Future<ui.FragmentProgram>? _program;
  ui.FragmentShader? _shader;

  @override
  void initState() {
    super.initState();
    _program ??= ui.FragmentProgram.fromAsset('packages/coloros_ui_kit/shaders/shadow_edge.frag');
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
    final painter = _EdgePainter(shader, widget.spec, MediaQuery.devicePixelRatioOf(context), widget.topCornersOnly);
    // 边缘光只随尺寸、主题变化：单独缓存成一层，滚动、动画时不再每帧重跑着色器
    final edge = RepaintBoundary(child: CustomPaint(painter: painter, child: const SizedBox.expand()));
    return Stack(fit: StackFit.passthrough, children: widget.foreground ? [widget.child, Positioned.fill(child: IgnorePointer(child: edge))] : [Positioned.fill(child: edge), widget.child]);
  }
}

class _EdgePainter extends CustomPainter {
  _EdgePainter(this.shader, this.spec, this.dpr, this.topCornersOnly);

  final ui.FragmentShader shader;
  final CoEdgeSpec spec;
  final double dpr;
  final bool topCornersOnly;

  @override
  void paint(Canvas canvas, Size size) {
    final u = spec.uniforms(size, dpr, topCornersOnly: topCornersOnly);
    for (var i = 0; i < u.length; i++) {
      shader.setFloat(i, u[i]);
    }
    canvas.drawRect(Offset.zero & size, Paint()..shader = shader);
  }

  @override
  bool shouldRepaint(_EdgePainter o) => o.spec != spec || o.dpr != dpr || o.topCornersOnly != topCornersOnly;
}
