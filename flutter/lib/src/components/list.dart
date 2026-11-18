import 'package:flutter/widgets.dart';

import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart' show CoPressMask;
import 'switch.dart';

final _l = CoTokens.list;

/// 行在卡片分组里的位置（COUICardListHelper）：决定圆角、额外 2dp 内边距和分割线。
enum CoCardPosition { head, middle, tail, full }

/// 行尾部件。
sealed class CoTrailing {
  const CoTrailing();
}

class CoTrailingNone extends CoTrailing {
  const CoTrailingNone();
}

/// 右箭头（COUIJumpPreference 无右侧文字）。
class CoTrailingArrow extends CoTrailing {
  const CoTrailingArrow();
}

/// 跳转行：右侧文字（摘要字号、最多 2 行）+ 右箭头。
class CoTrailingStatus extends CoTrailing {
  const CoTrailingStatus(this.text, {this.arrow = true});

  final String text;
  final bool arrow;
}

/// 点开弹出菜单的行：右侧当前值 + 上下箭头（COUIMenuPreference）。
class CoTrailingMenu extends CoTrailing {
  const CoTrailingMenu(this.text);

  final String text;
}

/// 开关行：整行可切换。
class CoTrailingSwitch extends CoTrailing {
  const CoTrailingSwitch(this.value, this.onChanged);

  final bool value;
  final ValueChanged<bool>? onChanged;
}

/// 自定义行尾内容，与标题之间保留列表的状态间距。
class CoTrailingCustom extends CoTrailing {
  const CoTrailingCustom(this.child);
  final Widget child;
}

ShapeBorder _cardShape(CoCardPosition p) => coSmoothShape(
      _l.cardRadius,
      top: p == CoCardPosition.head || p == CoCardPosition.full,
      bottom: p == CoCardPosition.tail || p == CoCardPosition.full,
    );

/// 卡片化列表的一行（COUIPreference + COUICardListSelectedItemLayout，spec 06 §2–3）。
/// 行铺满宽度，卡片在内部左右缩进 16dp；按压只叠蒙层、不缩放。放进 ListView 时自己传 [position]。
class CoListItem extends StatelessWidget {
  const CoListItem({
    super.key,
    required this.title,
    required this.position,
    this.summary,
    this.leading,
    this.trailing = const CoTrailingNone(),
    this.enabled = true,
    this.onTap,
  });

  final String title;
  final CoCardPosition position;
  final String? summary;
  final Widget? leading;
  final CoTrailing trailing;
  final bool enabled;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final shape = _cardShape(position);
    final sw = trailing is CoTrailingSwitch ? trailing as CoTrailingSwitch : null;
    final tap = !enabled
        ? null
        : sw != null
            ? (sw.onChanged == null ? null : () => sw.onChanged!(!sw.value))
            : onTap;
    final divider = position == CoCardPosition.head || position == CoCardPosition.middle;

    Widget row = ConstrainedBox(
      constraints: BoxConstraints(minHeight: _l.itemMinHeight),
      child: Padding(
        padding: EdgeInsets.symmetric(horizontal: _l.paddingH),
        child: Row(children: [
          if (leading != null) ...[
            Padding(padding: EdgeInsets.symmetric(vertical: _l.iconPaddingV), child: leading),
            SizedBox(width: _l.iconGap),
          ],
          Expanded(
            child: Padding(
              padding: EdgeInsets.symmetric(vertical: _l.paddingV),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
                Text(title, style: _l.title.toTextStyle(color: (enabled ? c.label1 : c.label3).of(dark))),
                if (summary != null) Text(summary!, style: _l.summary.toTextStyle(color: c.label2.of(dark))),
              ]),
            ),
          ),
          _Trailing(trailing, enabled),
        ]),
      ),
    );
    if (tap != null) row = CoPressMask(shape: const RoundedRectangleBorder(), child: row);

    return Semantics(
      button: tap != null && sw == null,
      toggled: sw?.value,
      enabled: enabled,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: tap,
        child: Padding(
          padding: EdgeInsets.symmetric(horizontal: _l.cardMarginH),
          child: ClipPath(
            clipper: ShapeBorderClipper(shape: shape),
            child: CustomPaint(
              // 分割线：起点对齐标题左缘（跳过图标），终点距卡片右缘 16dp；0.33dp 取整为 1 物理像素
              foregroundPainter: divider ? _DividerPainter(c.divider.of(dark), leading != null, MediaQuery.devicePixelRatioOf(context)) : null,
              child: ColoredBox(
                color: c.card.of(dark),
                child: Padding(
                  padding: EdgeInsets.only(
                    top: position == CoCardPosition.head || position == CoCardPosition.full ? _l.edgePadding : 0,
                    bottom: position == CoCardPosition.tail || position == CoCardPosition.full ? _l.edgePadding : 0,
                  ),
                  child: row,
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _DividerPainter extends CustomPainter {
  _DividerPainter(this.color, this.hasLeading, this.dpr);

  final Color color;
  final bool hasLeading;
  final double dpr;

  @override
  void paint(Canvas canvas, Size size) {
    // ponytail: 有图标时起点按 COUI 常见 24dp 图标估算；图标尺寸不一时改成测量 leading 宽度
    final start = _l.paddingH + (hasLeading ? 24 + _l.iconGap : 0);
    final y = size.height - 0.5 / dpr;
    canvas.drawLine(Offset(start, y), Offset(size.width - _l.paddingH, y), Paint()
      ..color = color
      ..strokeWidth = 1 / dpr);
  }

  @override
  bool shouldRepaint(_DividerPainter o) => o.color != color || o.hasLeading != hasLeading || o.dpr != dpr;
}

class _Trailing extends StatelessWidget {
  const _Trailing(this.t, this.enabled);

  final CoTrailing t;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    return switch (t) {
      CoTrailingNone() => const SizedBox.shrink(),
      CoTrailingArrow() => Row(mainAxisSize: MainAxisSize.min, children: [SizedBox(width: _l.arrowGap), const _Arrow(menu: false)]),
      CoTrailingStatus(:final text, :final arrow) => Row(mainAxisSize: MainAxisSize.min, children: [
          _Assignment(text),
          if (arrow) ...[SizedBox(width: _l.arrowGap), const _Arrow(menu: false)],
        ]),
      CoTrailingMenu(:final text) => Row(mainAxisSize: MainAxisSize.min, children: [
          _Assignment(text),
          SizedBox(width: _l.arrowGap),
          const _Arrow(menu: true),
        ]),
      CoTrailingCustom(:final child) => Padding(padding: EdgeInsets.only(left: _l.statusGap), child: child),
      // 整行是可切换节点，开关本身不单独接收点击、不进无障碍树（COUI 的 Checkable 行转发）
      CoTrailingSwitch(:final value) => Row(mainAxisSize: MainAxisSize.min, children: [
          SizedBox(width: _l.switchGap),
          ExcludeSemantics(child: IgnorePointer(child: CoSwitch(value: value, onChanged: (_) {}, enabled: enabled))),
        ]),
    };
  }
}

/// 右侧文字（COUI 的 assignment）：摘要字号、次级色、最多 2 行、右对齐。
class _Assignment extends StatelessWidget {
  const _Assignment(this.text);

  final String text;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.only(left: _l.statusGap),
      child: ConstrainedBox(
        constraints: BoxConstraints(maxWidth: _l.statusMaxWidth),
        child: Text(text, maxLines: 2, overflow: TextOverflow.ellipsis, textAlign: TextAlign.end, style: _l.summary.toTextStyle(color: CoTokens.color.label2.resolve(context))),
      ),
    );
  }
}

/// 右箭头（12×24）或上下箭头（14×24）：按 COUI 规格的折线自绘，描边 1.4dp、圆头、LabelTertiary。
class _Arrow extends StatelessWidget {
  const _Arrow({required this.menu});

  final bool menu;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(size: Size(menu ? _l.menuArrowWidth : _l.arrowWidth, _l.arrowHeight), painter: _ArrowPainter(CoTokens.color.label3.resolve(context), menu));
  }
}

class _ArrowPainter extends CustomPainter {
  _ArrowPainter(this.color, this.menu);

  final Color color;
  final bool menu;

  @override
  void paint(Canvas canvas, Size size) {
    final k = size.height / 24;
    canvas.scale(k);
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = _l.arrowStroke / k
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    if (menu) {
      canvas.drawPath(Path()..moveTo(4.199, 10)..lineTo(8.328, 5.413)..cubicTo(8.526, 5.192, 8.872, 5.192, 9.071, 5.413)..lineTo(13.199, 10), paint);
      canvas.drawPath(Path()..moveTo(13.199, 14)..lineTo(9.071, 18.587)..cubicTo(8.872, 18.808, 8.526, 18.808, 8.328, 18.587)..lineTo(4.199, 14), paint);
    } else {
      canvas.drawPath(Path()..moveTo(5, 6)..lineTo(10.646, 11.646)..cubicTo(10.842, 11.842, 10.842, 12.158, 10.646, 12.354)..lineTo(5, 18), paint);
    }
  }

  @override
  bool shouldRepaint(_ArrowPainter o) => o.color != color || o.menu != menu;
}

/// 分组标题（COUIPreferenceCategory 默认 small 档）：12sp medium 次级色，左缩进 32dp 与行内文字对齐。
class CoCategoryTitle extends StatelessWidget {
  const CoCategoryTitle(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.fromLTRB(_l.categoryIndent, _l.groupTop + _l.categoryMarginV, _l.categoryIndent, _l.categoryMarginV),
      child: Text(text,
          style: TextStyle(
            fontSize: _l.categorySize,
            height: _l.categoryLineHeight / _l.categorySize,
            fontWeight: FontWeight.w500,
            color: CoTokens.color.label2.resolve(context),
          )),
    );
  }
}

/// 自动算首中尾位置的卡片分组（适合设置页这类非懒加载列表）。[items] 的 position 会被覆盖。
class CoCardGroup extends StatelessWidget {
  const CoCardGroup({super.key, required this.items});

  final List<CoListItem> items;

  @override
  Widget build(BuildContext context) {
    CoCardPosition pos(int i) => items.length == 1
        ? CoCardPosition.full
        : i == 0
            ? CoCardPosition.head
            : i == items.length - 1
                ? CoCardPosition.tail
                : CoCardPosition.middle;
    return Column(mainAxisSize: MainAxisSize.min, children: [
      for (var i = 0; i < items.length; i++)
        CoListItem(
          key: items[i].key,
          title: items[i].title,
          position: pos(i),
          summary: items[i].summary,
          leading: items[i].leading,
          trailing: items[i].trailing,
          enabled: items[i].enabled,
          onTap: items[i].onTap,
        ),
    ]);
  }
}
