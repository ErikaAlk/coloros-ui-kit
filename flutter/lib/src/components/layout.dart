import 'package:flutter/widgets.dart';

import '../tokens.g.dart';

final _l = CoTokens.layout;

/// 窗口分级（spec 13 §1）：按窗口或容器宽度判断，不按设备名。
enum CoWindowClass { compact, medium, expanded, wide }

CoWindowClass coWindowClass(double width) => width >= _l.wide
    ? CoWindowClass.wide
    : width >= _l.expanded
        ? CoWindowClass.expanded
        : width >= _l.medium
            ? CoWindowClass.medium
            : CoWindowClass.compact;

/// 页边距：16 / 24 / 40。
double coPageMargin(double width) => switch (coWindowClass(width)) {
      CoWindowClass.compact => _l.marginCompact,
      CoWindowClass.medium => _l.marginMedium,
      _ => _l.marginExpanded,
    };

/// 栅格列数：4 / 8 / 12。
int coColumns(double width) => switch (coWindowClass(width)) {
      CoWindowClass.compact => _l.columnsCompact,
      CoWindowClass.medium => _l.columnsMedium,
      _ => _l.columnsExpanded,
    };

/// 按钮宽度（spec 13 §2）：紧凑窗口返回 null（按钮填满所在行），中等 245，展开及以上 320。
double? coButtonWidth(double width) => switch (coWindowClass(width)) {
      CoWindowClass.compact => null,
      CoWindowClass.medium => _l.buttonMedium,
      _ => _l.buttonExpanded,
    };

/// 属性区能否常驻：宽屏，且扣掉属性区后主内容不少于 480。
bool coShowsInspector(double width) => coWindowClass(width) == CoWindowClass.wide && width - _l.inspector >= _l.mainMin;

/// 内容列：居中，最宽 [max]（设置与详情 720、长文 640、表格与看板 1440）。
class CoContentColumn extends StatelessWidget {
  const CoContentColumn({super.key, this.max, required this.child});

  final double? max;
  final Widget child;

  @override
  Widget build(BuildContext context) => Align(
        alignment: Alignment.topCenter,
        child: ConstrainedBox(constraints: BoxConstraints(maxWidth: max ?? _l.contentMax), child: child),
      );
}
