import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _c = CoTokens.chip;

/// ColorOS 17 Chip（COUIChip，spec 05 §4）。胶囊；[large] 为可选 / Choice 样式（32dp、14sp），否则默认样式（28dp、12sp）。
/// 选中切换：底色与文字色做弹簧 (0, 0.3)，禁用时瞬切。没有振动。
class CoChip extends StatefulWidget {
  const CoChip({super.key, required this.text, required this.selected, required this.onTap, this.enabled = true, this.large = true});

  final String text;
  final bool selected;
  final VoidCallback? onTap;
  final bool enabled;
  final bool large;

  @override
  State<CoChip> createState() => _CoChipState();
}

class _CoChipState extends State<CoChip> with SingleTickerProviderStateMixin {
  late final _s = CoSprings(this);
  late final _sel = _s.add(widget.selected ? 1 : 0);

  @override
  void didUpdateWidget(CoChip old) {
    super.didUpdateWidget(old);
    if (old.selected == widget.selected) return;
    widget.enabled ? _sel.animateTo(widget.selected ? 1 : 0, _c.colorSpring) : _sel.snap(widget.selected ? 1 : 0);
  }

  @override
  void dispose() {
    _s.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final t = CoThemeColor.of(context);
    final dark = CoTheme.darkOf(context);
    final e = widget.enabled;
    final bgOff = (e ? _c.bg : _c.disabledBg).of(dark), bgOn = (e ? t.primary : t.primaryDisabled).of(dark);
    final fgOff = (e ? _c.text : _c.disabledText).of(dark), fgOn = e ? t.onPrimary.of(dark) :_c.disabledSelectedText.of(dark);
    return Semantics(
      button: true,
      selected: widget.selected,
      enabled: e,
      child: CoTouchMotion(
        enabled: e,
        child: GestureDetector(
          onTap: e ? widget.onTap : null,
          behavior: HitTestBehavior.opaque,
          child: AnimatedBuilder(
            animation: _s,
            builder: (context, _) {
              final t = _sel.value.clamp(0.0, 1.0);
              return ConstrainedBox(
                constraints: BoxConstraints(minHeight: widget.large ? _c.heightLarge : _c.height, minWidth: _c.minWidth, maxWidth: _c.maxWidth),
                child: DecoratedBox(
                  decoration: ShapeDecoration(color: Color.lerp(bgOff, bgOn, t), shape: coCapsuleShape),
                  child: Padding(
                    padding: EdgeInsets.symmetric(horizontal: _c.paddingH),
                    child: Center(
                      widthFactor: 1,
                      child: Text(widget.text,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(fontSize: widget.large ? _c.textSizeLarge : _c.textSize, color: Color.lerp(fgOff, fgOn, t))),
                    ),
                  ),
                ),
              );
            },
          ),
        ),
      ),
    );
  }
}
