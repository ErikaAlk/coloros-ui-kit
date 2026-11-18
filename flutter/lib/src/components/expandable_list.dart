import 'package:flutter/widgets.dart';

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
    return Column(mainAxisSize: MainAxisSize.min, children: [
      Semantics(button: true, expanded: expanded, enabled: enabled,
        child: CoListItem(title: title, position: expanded ? CoCardPosition.head : CoCardPosition.full, enabled: enabled,
          onTap: () => onExpandedChange(!expanded), trailing: CoTrailingCustom(CoExpandArrow(expanded: expanded)))),
      if (expanded) ...children,
    ]);
  }
}
