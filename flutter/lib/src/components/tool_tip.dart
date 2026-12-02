import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'floating.dart';

final _t = CoTokens.toolTip;

/// 在 [anchor]（全局坐标）上方弹出气泡提示（COUIToolTips，spec 04 §5），放不下就放下方，箭头指向锚点中心。
/// 主题色底白字，距屏幕边 16dp；缩放以箭尖为轴心，进场 scale 弹簧 (0.2, 0.4)、alpha (0.2, 0.3)，出场反向、320ms 后移除，期间不接收点击。
/// 点气泡或外部都会关闭。
void showCoToolTip(BuildContext context, {required Rect anchor, required String text}) {
  late final OverlayEntry entry;
  entry = OverlayEntry(builder: (_) => _ToolTip(anchor: anchor, text: text, onDone: () => entry.remove()));
  Overlay.of(context).insert(entry);
}

class _ToolTip extends StatefulWidget {
  const _ToolTip({required this.anchor, required this.text, required this.onDone});

  final Rect anchor;
  final String text;
  final VoidCallback onDone;

  @override
  State<_ToolTip> createState() => _ToolTipState();
}

class _ToolTipState extends State<_ToolTip> with SingleTickerProviderStateMixin {
  late final _s = CoSprings(this);
  late final _scale = _s.add(0), _alpha = _s.add(0);
  Timer? _timer;
  bool _leaving = false;

  @override
  void initState() {
    super.initState();
    _scale.animateTo(1, _t.enterScale);
    _alpha.animateTo(1, _t.enterAlpha);
  }

  void _leave() {
    if (_leaving) return;
    setState(() => _leaving = true);
    _scale.animateTo(0, _t.enterScale);
    _alpha.animateTo(0, _t.enterAlpha);
    _timer = Timer(_t.exitDuration, widget.onDone);
  }

  @override
  void dispose() {
    _timer?.cancel();
    _s.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final pad = _t.padding, arrowH = _t.arrowHeight;
    final a = widget.anchor;
    // 统一定位规则（spec 12 §2）：可用区扣掉系统栏、键盘与左右 16dp，折叠屏只用锚点所在的一半；箭尖贴锚点，间距就是箭头高
    final bounds = coFloatingBoundsOf(context, a, marginSide: _t.screenMargin);
    final style = CoTokens.type.bodyS.toTextStyle(color: CoThemeColor.of(context).onPrimary.resolve(context));
    final tp = TextPainter(text: TextSpan(text: widget.text, style: style), textDirection: TextDirection.ltr, textScaler: MediaQuery.textScalerOf(context))
      ..layout(maxWidth: math.max(0, bounds.width - 2 * pad));
    final w = tp.width.ceilToDouble() + 2 * pad, bubbleH = tp.height.ceilToDouble() + 2 * pad;
    final placed = coFloatingPlacement(
      anchor: a,
      content: Size(w, bubbleH),
      bounds: bounds,
      side: CoFloatingSide.top,
      gap: arrowH,
      arrowPadding: _t.radius,
      arrowHalf: _t.arrowWidth / 2,
    );
    // 外部点击：关闭，同时让下面的页面照常收到这次点击
    final outside = Positioned.fill(child: GestureDetector(behavior: HitTestBehavior.translucent, onTapDown: (_) => _leave()));
    // 没有可用空间时（键盘盖住了锚点所在的分区）关闭气泡，与菜单一致
    if (placed.hidden) {
      if (!_leaving) {
        _leaving = true;
        WidgetsBinding.instance.addPostFrameCallback((_) => widget.onDone());
      }
      return const SizedBox.shrink();
    }
    final above = placed.side == CoFloatingSide.top;
    final x = placed.offset.dx, arrowX = placed.arrow;
    // 气泡高度不超过所在一侧的可用高度，放不下的长文在气泡里滚动；placed.offset 是气泡本体左上角，箭头在气泡下方时整块从气泡顶开始，在上方时多出箭头高
    final h = math.min(bubbleH, placed.maxHeight);
    return Stack(children: [
      outside,
      Positioned(
        left: x,
        top: above ? placed.offset.dy : placed.offset.dy - arrowH,
        width: w,
        height: h + arrowH,
        child: IgnorePointer(
          ignoring: _leaving,
          child: GestureDetector(
            onTap: _leave,
            child: AnimatedBuilder(
              animation: _s,
              builder: (context, child) => Opacity(
                opacity: _alpha.value.clamp(0.0, 1.0),
                child: Transform.scale(
                  scale: math.max(0, _scale.value),
                  alignment: Alignment(arrowX / w * 2 - 1, above ? 1 : -1),
                  child: child,
                ),
              ),
              child: CustomPaint(
                painter: _TipPainter(above: above, arrowX: arrowX, color: CoThemeColor.of(context).primary.of(dark)), // = toolTip.bg（蓝主题下的值）
                child: Padding(
                  padding: EdgeInsets.fromLTRB(pad, pad + (above ? 0 : arrowH), pad, pad + (above ? arrowH : 0)),
                  child: SingleChildScrollView(child: Text(widget.text, style: style)),
                ),
              ),
            ),
          ),
        ),
      ),
    ]);
  }
}

/// 气泡 + 箭头取并集，阴影也按这个外形画。
class _TipPainter extends CustomPainter {
  _TipPainter({required this.above, required this.arrowX, required this.color});

  final bool above;
  final double arrowX;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final h = _t.arrowHeight, w = _t.arrowWidth, embed = _t.arrowEmbed;
    final bubble = coSmoothShape(_t.radius).getOuterPath(Rect.fromLTWH(0, above ? 0 : h, size.width, size.height - h));
    // 箭头底边压进气泡 0.33dp，避免接缝
    final m = Matrix4.identity()
      ..translateByDouble(arrowX - w / 2, above ? size.height - embed : embed, 0, 1)
      ..scaleByDouble(1, above ? -1 : 1, 1, 1);
    final path = Path.combine(PathOperation.union, bubble, _arrowPath(w, h, _t.arrowTipRadius).transform(m.storage));
    canvas.drawShadow(path, _t.shadowColor, _t.shadowElevation, false);
    canvas.drawPath(path, Paint()..color = color);
  }

  @override
  bool shouldRepaint(_TipPainter o) => o.above != above || o.arrowX != arrowX || o.color != color;
}

/// 尖朝上的箭头：宽 [w]、高 [h]，底边在 y = h；两条侧边与尖端圆（半径 [r]，顶点在 y = 0）相切，
/// 侧边落在底边 0.15w 处，并用二次曲线从底边平滑过渡上去（底边两端不出尖角）。与 Compose 的 arrowPath 同一算法。
Path _arrowPath(double w, double h, double r) {
  final bx = 0.15 * w, cx = w / 2;
  // 过 (bx, h) 与圆 (cx, r) 相切的切线方向：连心线向外转 asin(r/D)
  final dx = cx - bx, dy = r - h;
  final dist = math.sqrt(dx * dx + dy * dy);
  final a = -math.asin(r / dist);
  final ux = (dx * math.cos(a) - dy * math.sin(a)) / dist, uy = (dx * math.sin(a) + dy * math.cos(a)) / dist;
  final len = math.sqrt(dist * dist - r * r);
  final tx = bx + ux * len, ty = h + uy * len;
  final start = math.atan2(ty - r, tx - cx);
  return Path()
    ..moveTo(0, h)
    ..quadraticBezierTo(bx, h, bx + ux * bx, h + uy * bx)
    ..lineTo(tx, ty)
    ..arcTo(Rect.fromCircle(center: Offset(cx, r), radius: r), start, 2 * (-math.pi / 2 - start), false)
    ..lineTo(w - bx - ux * bx, h + uy * bx)
    ..quadraticBezierTo(w - bx, h, w, h)
    ..close();
}
