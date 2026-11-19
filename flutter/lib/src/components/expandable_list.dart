import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../tokens.g.dart';
import 'indicator.dart';
import 'list.dart';

/// 受控展开分组。标题复用列表参数，箭头复用 COUIRotateView，子项由调用方提供。
class CoExpandableListGroup extends StatelessWidget {
  const CoExpandableListGroup({super.key, required this.title, required this.expanded, required this.onExpandedChange, required this.children, this.enabled = true});
  final String title;
  final bool expanded, enabled;
  final ValueChanged<bool> onExpandedChange;
  final List<Widget> children;
  @override
  Widget build(BuildContext context) {
    // 标题行在子项完全收起之后才变回独立卡片（full）：收起途中还是 head，和下面正在收起的行连成一张卡，不会先露出下圆角
    return TweenAnimationBuilder<double>(
      tween: Tween(end: expanded ? 1 : 0),
      duration: CoMotion.reduced ? Duration.zero : CoTokens.expandableList.duration, curve: CoTokens.expandableList.ease.curve,
      child: Column(mainAxisSize: MainAxisSize.min, children: children),
      builder: (context, height, child) => Column(mainAxisSize: MainAxisSize.min, children: [
        Semantics(button: true, expanded: expanded, enabled: enabled,
          child: CoListItem(title: title, position: height > 0 ? CoCardPosition.head : CoCardPosition.full, enabled: enabled,
            onTap: () => onExpandedChange(!expanded), trailing: CoTrailingCustom(CoExpandArrow(expanded: expanded)))),
        if (height > 0) ClipRect(child: Align(alignment: Alignment.topCenter, heightFactor: height,
          child: IgnorePointer(ignoring: !expanded, child: ExcludeSemantics(excluding: !expanded, child: child)))),
      ]),
    );
  }
}
