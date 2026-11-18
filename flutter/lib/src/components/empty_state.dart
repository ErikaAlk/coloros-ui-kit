import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';

/// 列表或页面的空状态（spec 06 §5）。插图由应用提供。
class CoEmptyState extends StatelessWidget {
  const CoEmptyState({super.key, required this.title, this.subtitle, this.image, this.actionText, this.onAction})
      : assert((actionText == null) == (onAction == null));

  final String title;
  final String? subtitle, actionText;
  final Widget? image;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) {
    final e = CoTokens.emptyState;
    final c = CoTokens.color;
    Widget label(String value, CoTypeStyle style, Color color, int lines) => ConstrainedBox(
      constraints: BoxConstraints(maxWidth: e.titleMaxWidth),
      child: Text(value, textAlign: TextAlign.center, maxLines: lines, overflow: TextOverflow.ellipsis, style: style.toTextStyle(color: color)),
    );
    return LayoutBuilder(builder: (context, constraints) {
      final content = Column(mainAxisSize: MainAxisSize.min, children: [
        if (image != null && constraints.maxHeight >= e.imageMinContainer)
          SizedBox(width: e.imageWidth, height: e.imageHeight, child: Center(child: image)),
        label(title, e.title, c.label1.resolve(context), 2),
        if (subtitle != null) Padding(padding: EdgeInsets.only(top: e.subtitleTop), child: label(subtitle!, e.subtitle, c.label2.resolve(context), 3)),
        if (actionText != null && onAction != null) Padding(padding: EdgeInsets.only(top: e.actionTop),
          child: Semantics(button: true, child: GestureDetector(onTap: onAction, child: Text(actionText!, textAlign: TextAlign.center,
            style: e.action.toTextStyle(color: CoThemeColor.of(context).primaryText.resolve(context)))))),
      ]);
      if (!constraints.hasBoundedHeight) return Padding(padding: EdgeInsets.symmetric(vertical: e.unboundedPaddingV), child: Center(child: content));
      return SingleChildScrollView(child: ConstrainedBox(constraints: BoxConstraints(minHeight: constraints.maxHeight),
        child: Align(alignment: Alignment(0, 2 * e.topRatio - 1), child: content)));
    });
  }
}
