import 'dart:math' as math;

import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../tokens.g.dart';
import 'progress.dart';

final _pr = CoTokens.pullRefresh;

/// 下拉刷新（COUI 没有，本库自有规范，spec 06 §13.1）：列表到顶后继续下拉，越界阻力与 COUI 回弹相同（CoScrollPhysics）；
/// 顶部露出的空间里画环形进度，拉过 72dp 进度满、振动一次，松手即回调 [onRefresh]，内容停在 64dp 处显示加载圈；
/// [refreshing] 变回 false 后弹回原位（过阻尼，无回冲）。没拉够松手直接弹回。包一个纵向滚动视图，要求它的 physics 允许顶部越界
/// （CoTheme.system 默认的 CoScrollPhysics 即可）。
class CoPullRefresh extends StatefulWidget {
  const CoPullRefresh({super.key, required this.refreshing, required this.onRefresh, required this.child, this.enabled = true, this.indicatorTop = 0});

  final bool refreshing, enabled;

  /// 和顶栏一起用时传 状态栏 + 顶栏高度：内容照常滚到顶栏下面，拉开的空间和加载圈从顶栏下缘开始算。
  final double indicatorTop;
  final VoidCallback onRefresh;
  final Widget child;

  @override
  State<CoPullRefresh> createState() => _CoPullRefreshState();
}

class _CoPullRefreshState extends State<CoPullRefresh> with SingleTickerProviderStateMixin {
  late final _hold = AnimationController.unbounded(vsync: this, value: widget.refreshing ? _pr.hold : 0);
  double _pull = 0;
  bool _dragging = false, _crossed = false;

  void _animateHold(double to) {
    if (CoMotion.reduced) {
      _hold.value = to;
    } else {
      _hold.animateWith(SpringSimulation(_pr.settle.description, _hold.value, to, _hold.velocity));
    }
  }

  @override
  void didUpdateWidget(CoPullRefresh old) {
    super.didUpdateWidget(old);
    if (old.refreshing != widget.refreshing) _animateHold(widget.refreshing ? _pr.hold : 0);
  }

  @override
  void dispose() {
    _hold.dispose();
    super.dispose();
  }

  void _release() {
    _dragging = false;
    _crossed = false;
    if (widget.enabled && !widget.refreshing && _pull >= _pr.trigger) {
      widget.onRefresh();
      _animateHold(_pr.hold);
    }
  }

  bool _onScroll(ScrollNotification n) {
    if (n.depth != 0 || n.metrics.axis != Axis.vertical) return false;
    if (n is ScrollUpdateNotification) {
      final pull = math.max(0.0, n.metrics.minScrollExtent - n.metrics.pixels);
      if (n.dragDetails != null) {
        _dragging = true;
        if (!_crossed && pull >= _pr.trigger && widget.enabled && !widget.refreshing) {
          _crossed = true;
          CoNative.haptic(308);
        } else if (pull < _pr.trigger) {
          _crossed = false;
        }
      } else if (_dragging) {
        _release();
      }
      setState(() => _pull = pull);
    } else if (n is ScrollEndNotification) {
      if (_dragging) _release();
      setState(() => _pull = math.max(0.0, n.metrics.minScrollExtent - n.metrics.pixels));
    }
    return false;
  }

  @override
  Widget build(BuildContext context) {
    return NotificationListener<ScrollNotification>(
      onNotification: _onScroll,
      child: AnimatedBuilder(
        animation: _hold,
        builder: (context, child) {
          final hold = math.max(0.0, _hold.value);
          final gap = _pull + hold; // 顶部露出的高度
          final ring = _pr.trigger <= 0 ? 1.0 : (_pull / _pr.trigger).clamp(0.0, 1.0);
          return Stack(children: [
            Padding(padding: EdgeInsets.only(top: hold), child: child),
            if (gap > 0 || widget.refreshing)
              Positioned(
                top: widget.indicatorTop + gap / 2 - CoTokens.progress.ringLarge / 2,
                left: 0,
                right: 0,
                child: IgnorePointer(
                  child: Opacity(
                    opacity: (gap / _pr.hold).clamp(0.0, 1.0),
                    child: Semantics(
                      label: widget.refreshing ? '正在刷新' : '下拉刷新',
                      child: Center(child: widget.refreshing ? const CoLoading(large: true) : CoCircleProgress(value: ring, large: true)),
                    ),
                  ),
                ),
              ),
          ]);
        },
        child: widget.child,
      ),
    );
  }
}
