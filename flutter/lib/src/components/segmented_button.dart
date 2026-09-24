import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _s = CoTokens.segment;

/// ColorOS 17 分段按钮（COUISegmentButtonLayout，spec 05 §5）。高 40dp（[tiny] 32dp），各段等宽、至少 52dp。
/// 指示器位置弹簧 (0.1, 0.4)；按下时高度压到 0.9 倍 (0.5, 0.6)。按住拖动可跨段选中并振动 302，单击不振动。
/// ponytail: 指示器宽度的伸缩过冲和 4dp 橡皮筋没有做，段宽相等时看不出。
class CoSegmentedButton extends StatefulWidget {
  const CoSegmentedButton({super.key, required this.items, required this.selectedIndex, required this.onSelect, this.tiny = false});

  final List<String> items;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final bool tiny;

  @override
  State<CoSegmentedButton> createState() => _CoSegmentedButtonState();
}

class _CoSegmentedButtonState extends State<CoSegmentedButton> with SingleTickerProviderStateMixin {
  late final _sp = CoSprings(this);
  late final _x = _sp.add(widget.selectedIndex.toDouble()), _press = _sp.add(1);
  late int _visual = widget.selectedIndex;
  int? _dragIndex;
  bool _moved = false;

  double get _inset => widget.tiny ? _s.indicatorInsetTiny : _s.indicatorInset;

  int _indexAt(double dx, double width) => ((dx - _inset) / ((width - 2 * _inset) / widget.items.length)).floor().clamp(0, widget.items.length - 1);

  @override
  void didUpdateWidget(CoSegmentedButton old) {
    super.didUpdateWidget(old);
    if (old.selectedIndex != widget.selectedIndex) {
      _visual = widget.selectedIndex;
      _x.animateTo(widget.selectedIndex.toDouble(), _s.move);
    }
  }

  @override
  void dispose() {
    _sp.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final n = widget.items.length;
    return LayoutBuilder(builder: (context, box) {
      final w = box.maxWidth;
      void down(Offset p) {
        _dragIndex = _indexAt(p.dx, w);
        _moved = false;
        _press.animateTo(_s.pressScale, _s.press);
      }

      void move(Offset p) {
        final j = _indexAt(p.dx, w);
        if (j == _dragIndex) return;
        setState(() {
          _dragIndex = j;
          _moved = true;
          _visual = j;
        });
        CoNative.haptic(302); // 拖动跨段振动
        _x.animateTo(j.toDouble(), _s.move);
      }

      void up() {
        _press.animateTo(1, _s.press);
        final i = _dragIndex;
        _dragIndex = null;
        if (i == null) return;
        if (i != widget.selectedIndex) {
          widget.onSelect(i);
        } else if (_moved) {
          _x.animateTo(i.toDouble(), _s.move);
        }
      }

      return Listener(
        onPointerDown: (e) => down(e.localPosition),
        onPointerMove: (e) => move(e.localPosition),
        onPointerUp: (_) => up(),
        onPointerCancel: (_) => up(),
        child: SizedBox(
          height: widget.tiny ? _s.heightTiny : _s.height,
          child: DecoratedBox(
            decoration: ShapeDecoration(color: _s.bg.of(dark), shape: coCapsuleShape),
            child: Stack(fit: StackFit.expand, children: [
              AnimatedBuilder(
                animation: _sp,
                builder: (context, _) => CustomPaint(
                  painter: _IndicatorPainter(_x.value, n, _inset, _press.value, _s.indicator.of(dark), _s.shadow.of(dark)),
                ),
              ),
              Padding(
                padding: EdgeInsets.symmetric(horizontal: _inset),
                child: Row(children: [
                  for (var i = 0; i < n; i++)
                    Expanded(
                      child: Semantics(
                        button: true,
                        selected: i == _visual,
                        onTap: i == widget.selectedIndex ? null : () => widget.onSelect(i),
                        child: ConstrainedBox(
                          constraints: BoxConstraints(minWidth: _s.minSegmentWidth),
                          child: Center(
                            child: Padding(
                              padding: EdgeInsets.symmetric(horizontal: _s.paddingH),
                              child: Text(widget.items[i],
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(fontSize: _s.textSize, fontWeight: FontWeight.w500, color: c.label1.of(dark))),
                            ),
                          ),
                        ),
                      ),
                    ),
                ]),
              ),
            ]),
          ),
        ),
      );
    });
  }
}

class _IndicatorPainter extends CustomPainter {
  _IndicatorPainter(this.x, this.n, this.inset, this.press, this.color, this.shadow);

  final double x, inset, press;
  final int n;
  final Color color, shadow;

  @override
  void paint(Canvas canvas, Size size) {
    final segW = (size.width - 2 * inset) / n;
    final h = (size.height - 2 * inset) * press;
    final top = (size.height - h) / 2;
    final left = inset + x * segW;
    final r = Radius.circular(h / 2);
    // 指示器阴影：从指示器顶部下移 2dp 起画
    canvas.drawRRect(RRect.fromLTRBR(left, top + _s.shadowOffset, left + segW, top + _s.shadowOffset + h, r), Paint()..color = shadow);
    canvas.drawRRect(RRect.fromLTRBR(left, top, left + segW, top + h, r), Paint()..color = color);
  }

  @override
  bool shouldRepaint(_IndicatorPainter o) => true;
}
