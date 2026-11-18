import 'package:flutter/widgets.dart';

import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../card_spacing.dart';
import 'button.dart' show CoPressMask;
import 'checkbox.dart';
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

class CoTrailingCheckBox extends CoTrailing {
  const CoTrailingCheckBox(this.value, this.onChanged);
  final bool value;
  final ValueChanged<bool>? onChanged;
}

class CoTrailingCustom extends CoTrailing {
  const CoTrailingCustom(this.child, {this.arrow = false});
  final Widget child;
  final bool arrow;
}

/// 包装卡片可见区域，可用于 Hero 或测量卡片边界。
typedef CoCardBuilder = Widget Function(BuildContext context, Widget card);

/// 独立卡片，默认内边距与设置列表的水平内边距一致。
class CoCard extends StatelessWidget {
  const CoCard({super.key, required this.child, this.contentPadding});
  final Widget child;
  final EdgeInsetsGeometry? contentPadding;

  @override
  Widget build(BuildContext context) => Padding(
    padding: EdgeInsets.symmetric(horizontal: _l.cardMarginH),
    child: CoCardProbe(position: CoCardPosition.full, child: Container(width: double.infinity, padding: contentPadding ?? EdgeInsets.all(_l.paddingH),
      clipBehavior: Clip.antiAlias, decoration: ShapeDecoration(shape: _cardShape(CoCardPosition.full), color: CoTokens.color.card.resolve(context)),
      child: child)),
  );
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
    this.onLongPress,
    this.cardBuilder,
  });

  final String title;
  final CoCardPosition position;
  final String? summary;
  final Widget? leading;
  final CoTrailing trailing;
  final bool enabled;
  final VoidCallback? onTap, onLongPress;
  final CoCardBuilder? cardBuilder;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return CoCardRow(position: position, trailing: trailing, enabled: enabled, onTap: onTap, onLongPress: onLongPress,
        cardBuilder: cardBuilder, contentPadding: EdgeInsets.symmetric(horizontal: _l.paddingH),
        dividerStart: leading == null ? _l.paddingH : _l.paddingH + CoTokens.topBar.iconSize + _l.iconGap, children: [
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
        ]);
  }
}

/// 自定义卡片行。子项使用 Row 布局，行尾开关或复选框由整行响应点击。
class CoCardRow extends StatelessWidget {
  const CoCardRow({super.key, required this.position, required this.children, this.trailing = const CoTrailingNone(),
    this.enabled = true, this.onTap, this.onLongPress, this.dividerStart, this.cardBuilder, this.contentPadding});

  final CoCardPosition position;
  final List<Widget> children;
  final CoTrailing trailing;
  final bool enabled;
  final VoidCallback? onTap, onLongPress;
  final double? dividerStart;
  final CoCardBuilder? cardBuilder;
  final EdgeInsetsGeometry? contentPadding;

  @override
  Widget build(BuildContext context) {
    final sw = trailing is CoTrailingSwitch ? trailing as CoTrailingSwitch : null;
    final cb = trailing is CoTrailingCheckBox ? trailing as CoTrailingCheckBox : null;
    final toggle = sw != null || cb != null;
    final changed = sw?.onChanged ?? cb?.onChanged;
    final tap = !enabled ? null : !toggle ? onTap : changed == null ? null : () => changed(!(sw?.value ?? cb!.value));
    final hold = enabled && !toggle ? onLongPress : null;
    final head = position == CoCardPosition.head || position == CoCardPosition.full;
    final tail = position == CoCardPosition.tail || position == CoCardPosition.full;
    Widget row = Padding(padding: EdgeInsets.only(top: head ? _l.edgePadding : 0, bottom: tail ? _l.edgePadding : 0),
      child: ConstrainedBox(constraints: BoxConstraints(minHeight: _l.itemMinHeight),
        child: Padding(padding: contentPadding ?? EdgeInsets.symmetric(horizontal: _l.paddingH, vertical: _l.paddingV),
          child: Row(children: [...children, _Trailing(trailing, enabled)]))));
    if (tap != null || hold != null) row = CoPressMask(shape: const RoundedRectangleBorder(), child: row);
    final card = CoCardProbe(position: position, child: ClipPath(clipper: ShapeBorderClipper(shape: _cardShape(position)), child: CustomPaint(
      foregroundPainter: tail ? null : _DividerPainter(CoTokens.color.divider.resolve(context), dividerStart ?? _l.paddingH, MediaQuery.devicePixelRatioOf(context)),
      child: ColoredBox(color: CoTokens.color.card.resolve(context), child: row))));

    return Semantics(
      button: !toggle && (onTap != null || onLongPress != null),
      toggled: sw?.value,
      checked: cb?.value,
      enabled: enabled && (!toggle || changed != null),
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: tap,
        onLongPress: hold,
        child: Padding(
          padding: EdgeInsets.symmetric(horizontal: _l.cardMarginH),
          child: cardBuilder?.call(context, card) ?? card,
        ),
      ),
    );
  }
}

class _DividerPainter extends CustomPainter {
  _DividerPainter(this.color, this.start, this.dpr);

  final Color color;
  final double start;
  final double dpr;

  @override
  void paint(Canvas canvas, Size size) {
    final y = size.height - 0.5 / dpr;
    canvas.drawLine(Offset(start, y), Offset(size.width - _l.paddingH, y), Paint()
      ..color = color
      ..strokeWidth = 1 / dpr);
  }

  @override
  bool shouldRepaint(_DividerPainter o) => o.color != color || o.start != start || o.dpr != dpr;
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
      // 整行是可切换节点，开关本身不单独接收点击、不进无障碍树（COUI 的 Checkable 行转发）
      CoTrailingSwitch(:final value) => Row(mainAxisSize: MainAxisSize.min, children: [
          SizedBox(width: _l.switchGap),
          ExcludeSemantics(child: IgnorePointer(child: CoSwitch(value: value, onChanged: null, enabled: enabled))),
        ]),
      CoTrailingCheckBox(:final value) => Padding(padding: EdgeInsets.only(left: _l.switchGap),
          child: ExcludeSemantics(child: CoCheckBox.checked(checked: value, onChanged: null, enabled: enabled))),
      CoTrailingCustom(:final child, :final arrow) => Row(mainAxisSize: MainAxisSize.min, children: [
        SizedBox(width: _l.statusGap), child, if (arrow) ...[SizedBox(width: _l.arrowGap), const _Arrow(menu: false)],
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
          onLongPress: items[i].onLongPress,
          cardBuilder: items[i].cardBuilder,
        ),
    ]);
  }
}
