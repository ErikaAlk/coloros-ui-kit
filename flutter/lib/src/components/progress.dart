import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../theme.dart';
import '../tokens.g.dart';

final _p = CoTokens.progress;

/// 水平进度条（COUIHorizontalProgressBar，spec 05 §7）：胶囊，轨道 divider 色、进度主题色，无动画。[value] 0..1。
class CoProgressBar extends StatelessWidget {
  const CoProgressBar({super.key, required this.value, this.height});

  final double value;
  final double? height;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    return Semantics(
      value: '${(value * 100).round()}%',
      child: CustomPaint(
        size: Size(double.infinity, height ?? _p.barHeight),
        painter: _BarPainter(value.clamp(0.0, 1.0), _p.track.of(dark), CoThemeColor.of(context).primary.of(dark)),
      ),
    );
  }
}

class _BarPainter extends CustomPainter {
  _BarPainter(this.value, this.track, this.progress);

  final double value;
  final Color track, progress;

  @override
  void paint(Canvas canvas, Size size) {
    final r = Radius.circular(size.height / 2);
    canvas.drawRRect(RRect.fromRectAndRadius(Offset.zero & size, r), Paint()..color = track);
    canvas.drawRRect(RRect.fromRectAndRadius(Offset.zero & Size(size.width * value, size.height), r), Paint()..color = progress);
  }

  @override
  bool shouldRepaint(_BarPainter o) => o.value != value || o.track != track || o.progress != progress;
}

/// 环形进度（COUICircleProgressBar）：底环 ringTrack，进度主题色，12 点方向起顺时针。[large] 26dp，否则 18dp。
class CoCircleProgress extends StatelessWidget {
  const CoCircleProgress({super.key, required this.value, this.large = false});

  final double value;
  final bool large;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    return Semantics(
      value: '${(value * 100).round()}%',
      child: CustomPaint(
        size: Size.square(large ? _p.ringLarge : _p.ringSmall),
        painter: _RingPainter(-math.pi / 2, 2 * math.pi * value.clamp(0.0, 1.0), large ? _p.ringLargeStroke : _p.ringSmallStroke,
            CoThemeColor.of(context).primaryContainer.of(dark), CoThemeColor.of(context).primary.of(dark)), // 底环 = ringTrack（蓝主题下的值）
      ),
    );
  }
}

/// 加载圈（COUILoadingView）：底环 + 旋转的圆头弧，1000ms 一圈，弧长在 60°–120° 间往复。[large] 26dp，否则 18dp。
/// spec 里另有"6 个点、一圈 480ms"的常量，未能确认对应哪种样式，这里用弧线版。
class CoLoading extends StatefulWidget {
  const CoLoading({super.key, this.large = false});

  final bool large;

  @override
  State<CoLoading> createState() => _CoLoadingState();
}

class _CoLoadingState extends State<CoLoading> with SingleTickerProviderStateMixin {
  late final _c = AnimationController(vsync: this, duration: _p.spinDuration)..repeat();

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    return Semantics(
      label: '加载中',
      child: AnimatedBuilder(
        animation: _c,
        builder: (context, _) {
          final t = _c.value;
          final tri = 1 - (2 * t - 1).abs(); // 半圈往、半圈返
          final sweep = (_p.arcMin + (_p.arcMax - _p.arcMin) * Curves.easeInOut.transform(tri)) * math.pi / 180;
          return CustomPaint(
            size: Size.square(widget.large ? _p.ringLarge : _p.ringSmall),
            painter: _RingPainter(2 * math.pi * t - math.pi / 2, sweep, widget.large ? _p.ringLargeStroke : _p.ringSmallStroke,
                CoThemeColor.of(context).primaryContainer.of(dark), CoThemeColor.of(context).primary.of(dark)),
          );
        },
      ),
    );
  }
}

class _RingPainter extends CustomPainter {
  _RingPainter(this.start, this.sweep, this.stroke, this.track, this.progress);

  final double start, sweep, stroke;
  final Color track, progress;

  @override
  void paint(Canvas canvas, Size size) {
    final rect = (Offset.zero & size).deflate(stroke / 2);
    canvas.drawArc(rect, 0, 2 * math.pi, false, Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = stroke
      ..color = track);
    canvas.drawArc(rect, start, sweep, false, Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = stroke
      ..strokeCap = StrokeCap.round
      ..color = progress);
  }

  @override
  bool shouldRepaint(_RingPainter o) => true;
}
