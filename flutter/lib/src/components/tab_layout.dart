import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import '../native.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _t = CoTokens.tabLayout;

/// ColorOS 17 TabLayout（COUITabLayout，spec 03 §8）。40dp 高，可横向滚动，两端 58dp 渐隐；无材质。
/// 选中项 Medium、PrimaryNeutral，其余 Regular、SecondNeutral；底部 2dp 指示条宽同文字（最小 32dp〔推〕）。
/// 切换时指示条在 min(300, 150 + 50 × 跨越项数) ms 内按 COUIEase 移过去，同时把选中项滚到可见区中间，振动一下。
/// [middle] 为 COUIMiddle 预设（间距 24dp），否则 COUISmall（20dp）。文字 16dp 不随系统字号缩放（照 COUI）。
class CoTabLayout extends StatefulWidget {
  const CoTabLayout({super.key, required this.tabs, required this.selectedIndex, required this.onSelect, this.middle = false, this.enabled = true});

  final List<String> tabs;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final bool middle;
  final bool enabled;

  @override
  State<CoTabLayout> createState() => _CoTabLayoutState();
}

class _CoTabLayoutState extends State<CoTabLayout> with SingleTickerProviderStateMixin {
  final _scroll = ScrollController();
  final _rowKey = GlobalKey();
  late List<GlobalKey> _keys = _makeKeys();
  late final _anim = AnimationController(vsync: this, value: 1);
  ({double x, double w})? _from, _to;

  List<GlobalKey> _makeKeys() => List.generate(widget.tabs.length, (_) => GlobalKey());

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _go(0));
  }

  @override
  void didUpdateWidget(CoTabLayout old) {
    super.didUpdateWidget(old);
    if (old.tabs.length != widget.tabs.length) _keys = _makeKeys();
    final span = (widget.selectedIndex - old.selectedIndex).abs();
    // 选中项换字重后宽度会变：等这一帧排完再量
    WidgetsBinding.instance.addPostFrameCallback((_) => _go(old.tabs.length != widget.tabs.length ? 0 : span));
  }

  ({double x, double w})? _measure(int i) {
    final row = _rowKey.currentContext?.findRenderObject() as RenderBox?;
    final box = i >= 0 && i < _keys.length ? _keys[i].currentContext?.findRenderObject() as RenderBox? : null;
    if (row == null || box == null || !box.hasSize) return null;
    final left = box.localToGlobal(Offset.zero, ancestor: row).dx;
    final w = math.max(box.size.width, _t.indicatorMinWidth);
    return (x: left + (box.size.width - w) / 2, w: w);
  }

  ({double x, double w})? get _current {
    final from = _from, to = _to;
    if (to == null) return null;
    if (from == null) return to;
    final f = _t.ease.curve.transform(_anim.value);
    return (x: ui.lerpDouble(from.x, to.x, f)!, w: ui.lerpDouble(from.w, to.w, f)!);
  }

  void _go(int span) {
    if (!mounted) return;
    final target = _measure(widget.selectedIndex);
    if (target == null) return;
    if (span == 0 || _to == null) {
      setState(() {
        _from = null;
        _to = target;
      });
      _anim.value = 1;
    } else {
      final ms = math.min(_t.indicatorMax.inMilliseconds, _t.indicatorBase.inMilliseconds + _t.indicatorPerItem.inMilliseconds * span);
      _from = _current;
      _to = target;
      _anim.duration = Duration(milliseconds: ms);
      _anim.forward(from: 0);
    }
    // 选中项滚到可见区中间（指示条坐标在左右内边距之内，滚动量含内边距）
    if (_scroll.hasClients && span != 0) {
      final pos = _scroll.position;
      final box = _keys[widget.selectedIndex].currentContext?.findRenderObject() as RenderBox?;
      if (box != null) {
        final row = _rowKey.currentContext!.findRenderObject() as RenderBox;
        final center = _t.paddingH + box.localToGlobal(Offset.zero, ancestor: row).dx + box.size.width / 2;
        final dest = (center - pos.viewportDimension / 2).clamp(pos.minScrollExtent, pos.maxScrollExtent);
        _scroll.animateTo(dest, duration: _t.scrollDuration, curve: _t.ease.curve);
      }
    }
  }

  void _tap(int i) {
    if (i == widget.selectedIndex) return;
    CoNative.haptic(302);
    widget.onSelect(i);
  }

  @override
  void dispose() {
    _anim.dispose();
    _scroll.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final gap = widget.middle ? _t.gapMiddle : _t.gapSmall;
    final children = <Widget>[];
    for (var i = 0; i < widget.tabs.length; i++) {
      if (i > 0) children.add(SizedBox(width: gap));
      final selected = i == widget.selectedIndex;
      final color = (!widget.enabled ? _t.disabledText : selected ? _t.selectedText : _t.normalText).of(dark);
      children.add(Semantics(
        selected: selected,
        button: true,
        enabled: widget.enabled,
        label: widget.tabs[i],
        excludeSemantics: true,
        child: GestureDetector(
          key: _keys[i],
          onTap: widget.enabled ? () => _tap(i) : null,
          behavior: HitTestBehavior.opaque,
          child: ConstrainedBox(
            constraints: BoxConstraints(maxWidth: _t.tabMaxWidth),
            child: Center(
              widthFactor: 1,
              child: Text(widget.tabs[i],
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  textScaler: TextScaler.noScaling,
                  style: TextStyle(fontSize: _t.textSize, color: color, fontWeight: FontWeight.values[(selected ? _t.selectedWeight : _t.normalWeight) ~/ 100 - 1])),
            ),
          ),
        ),
      ));
    }
    final row = Padding(
      padding: EdgeInsets.symmetric(horizontal: _t.paddingH),
      child: AnimatedBuilder(
        animation: _anim,
        builder: (context, child) => CustomPaint(foregroundPainter: _IndicatorPainter(_current, _t.indicator.of(dark)), child: child),
        child: Row(key: _rowKey, crossAxisAlignment: CrossAxisAlignment.stretch, children: children),
      ),
    );
    return SizedBox(
      height: _t.height,
      child: AnimatedBuilder(
        animation: _scroll,
        builder: (context, child) {
          final p = _scroll.hasClients && _scroll.position.hasContentDimensions ? _scroll.position : null;
          final fadeStart = p != null && p.pixels > p.minScrollExtent, fadeEnd = p != null && p.pixels < p.maxScrollExtent;
          if (!fadeStart && !fadeEnd) return child!;
          // 两端渐隐：dstIn 是 Porter-Duff 合成，不是高级混合，Impeller 上没有对角线问题
          return ShaderMask(
            blendMode: BlendMode.dstIn,
            shaderCallback: (r) {
              final f = (_t.fadeEdge / r.width).clamp(0.0, 0.5);
              return LinearGradient(colors: [
                fadeStart ? const Color(0x00000000) : const Color(0xFF000000),
                const Color(0xFF000000),
                const Color(0xFF000000),
                fadeEnd ? const Color(0x00000000) : const Color(0xFF000000),
              ], stops: [0, f, 1 - f, 1])
                  .createShader(r);
            },
            child: child,
          );
        },
        child: Semantics(
          container: true,
          explicitChildNodes: true,
          child: SingleChildScrollView(controller: _scroll, scrollDirection: Axis.horizontal, child: row),
        ),
      ),
    );
  }
}

class _IndicatorPainter extends CustomPainter {
  _IndicatorPainter(this.rect, this.color);

  final ({double x, double w})? rect;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final r = rect;
    if (r == null || r.w <= 0) return;
    final h = _t.indicatorHeight;
    // COUI 用 drawRect：直角（2026-11-17 真机对照设置「信任的凭据」确认）
    canvas.drawRect(Rect.fromLTRB(r.x, size.height - h, r.x + r.w, size.height), Paint()..color = color);
  }

  @override
  bool shouldRepaint(_IndicatorPainter o) => o.rect != rect || o.color != color;
}
