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
    return Column(mainAxisSize: MainAxisSize.min, children: [
      Semantics(button: true, expanded: expanded, enabled: enabled,
        child: CoListItem(title: title, position: expanded ? CoCardPosition.head : CoCardPosition.full, enabled: enabled,
          onTap: () => onExpandedChange(!expanded), trailing: CoTrailingCustom(CoExpandArrow(expanded: expanded)))),
      TweenAnimationBuilder<double>(
        tween: Tween(begin: expanded ? 1 : 0, end: expanded ? 1 : 0),
        duration: CoMotion.reduced ? Duration.zero : CoTokens.expandableList.duration, curve: CoTokens.expandableList.ease.curve,
        builder: (context, height, child) => height == 0 ? const SizedBox.shrink() : ClipRect(child: Align(
          alignment: Alignment.topCenter, heightFactor: height,
          child: IgnorePointer(ignoring: !expanded, child: ExcludeSemantics(excluding: !expanded, child: child)))),
        child: Column(mainAxisSize: MainAxisSize.min, children: children)),
    ]);
  }
}
