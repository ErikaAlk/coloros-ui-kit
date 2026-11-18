import 'dart:async';

import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../tokens.g.dart';

/// ChipTab 页面联动容器，保留访问过的页面。页面退场后停用交互、语义和动画，切回时恢复原有状态。
class CoChipTabPages extends StatefulWidget {
  const CoChipTabPages({super.key, required this.selectedIndex, required this.pageCount, required this.pageBuilder});
  final int selectedIndex, pageCount;
  final IndexedWidgetBuilder pageBuilder;
  @override
  State<CoChipTabPages> createState() => _CoChipTabPagesState();
}

class _CoChipTabPagesState extends State<CoChipTabPages> {
  final Set<int> _visited = {};
  late final int _first = widget.selectedIndex;
  @override
  Widget build(BuildContext context) {
    if (widget.pageCount <= 0 || widget.selectedIndex < 0 || widget.selectedIndex >= widget.pageCount) throw ArgumentError('页面数量或选中位置无效');
    _visited.removeWhere((index) => index >= widget.pageCount);
    _visited.add(widget.selectedIndex);
    final indices = [..._visited.where((index) => index != widget.selectedIndex), widget.selectedIndex];
    return Stack(fit: StackFit.expand, children: [for (final index in indices) _ChipPage(key: ValueKey(index),
      active: index == widget.selectedIndex, initial: index == _first, child: widget.pageBuilder(context, index))]);
  }
}

class _ChipPage extends StatefulWidget {
  const _ChipPage({super.key, required this.active, required this.initial, required this.child});
  final bool active, initial;
  final Widget child;
  @override
  State<_ChipPage> createState() => _ChipPageState();
}

class _ChipPageState extends State<_ChipPage> with SingleTickerProviderStateMixin {
  late final _springs = CoSprings(this);
  late final _alpha = _springs.add(widget.initial ? 1 : 0);
  Timer? _pending;
  void _update() {
    _pending?.cancel();
    final t = CoTokens.chipTab;
    if (widget.active) {
      _alpha.snap(0);
      _pending = Timer(t.pageDelay, () { if (mounted) _alpha.animateTo(1, t.pageIn); });
    } else { _alpha.animateTo(0, t.pageOut); }
  }
  @override
  void initState() { super.initState(); if (!widget.initial) _update(); }
  @override
  void didUpdateWidget(_ChipPage oldWidget) { super.didUpdateWidget(oldWidget); if (oldWidget.active != widget.active) _update(); }
  @override
  void dispose() { _pending?.cancel(); _springs.dispose(); super.dispose(); }
  @override
  Widget build(BuildContext context) => AnimatedBuilder(animation: _springs, builder: (context, _) {
    final alpha = _alpha.value.clamp(0.0, 1.0);
    return Offstage(offstage: !widget.active && alpha == 0,
      child: TickerMode(enabled: widget.active || alpha > 0, child: IgnorePointer(ignoring: !widget.active,
        child: ExcludeSemantics(excluding: !widget.active, child: Opacity(opacity: alpha, child: widget.child)))));
  });
}
