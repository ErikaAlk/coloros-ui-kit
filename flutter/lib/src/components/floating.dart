import 'dart:math' as math;
import 'dart:ui' show DisplayFeature, DisplayFeatureState, DisplayFeatureType;

import 'package:flutter/widgets.dart';

import '../tokens.g.dart';

final _f = CoTokens.floating;

enum CoFloatingSide { top, bottom, left, right }

enum CoFloatingAlign { start, center, end }

/// 定位结果：左上角、最终方位、可用高度、箭头中心在交叉轴上离浮层起边的距离、可用宽度。
@immutable
class CoFloatingPlacement {
  const CoFloatingPlacement(this.offset, this.side, this.maxHeight, this.arrow, this.maxWidth);

  final Offset offset;
  final CoFloatingSide side;
  final double maxHeight;
  final double arrow;

  /// 可用宽度：浮层的实际宽度不超过它。
  final double maxWidth;
}

/// 锚定浮层的定位（spec 12 §2，四端同一规则）：间距 → 翻转 → 平移 → 限高 → 箭头，可用区优先。
/// [bounds] 是可用区域（窗口扣掉边缘留白，折叠屏再扣掉铰链另一侧，见 [coFloatingBounds]）。
CoFloatingPlacement coFloatingPlacement({
  required Rect anchor,
  required Size content,
  required Rect bounds,
  CoFloatingSide side = CoFloatingSide.bottom,
  CoFloatingAlign align = CoFloatingAlign.center,
  double? gap,
  double? keepOverlap,
  double? arrowPadding,
  double? arrowHalf,
}) {
  final g = gap ?? _f.gap;
  final vertical = side == CoFloatingSide.top || side == CoFloatingSide.bottom;
  double space(CoFloatingSide s) => switch (s) {
        CoFloatingSide.top => anchor.top - g - bounds.top,
        CoFloatingSide.bottom => bounds.bottom - anchor.bottom - g,
        CoFloatingSide.left => anchor.left - g - bounds.left,
        CoFloatingSide.right => bounds.right - anchor.right - g,
      };
  final opposite = switch (side) {
    CoFloatingSide.top => CoFloatingSide.bottom,
    CoFloatingSide.bottom => CoFloatingSide.top,
    CoFloatingSide.left => CoFloatingSide.right,
    CoFloatingSide.right => CoFloatingSide.left,
  };
  final need = vertical ? content.height : content.width;
  final placed = need <= space(side)
      ? side
      : need <= space(opposite)
          ? opposite
          : space(side) >= space(opposite)
              ? side
              : opposite;
  // 限高、限宽：主轴取所在一侧的空间（键盘压矮时同样缩小），交叉轴取可用区
  final maxHeight = vertical ? space(placed).clamp(0.0, bounds.height) : bounds.height;
  final maxWidth = vertical ? bounds.width : space(placed).clamp(0.0, bounds.width);
  final w = math.min(content.width, maxWidth);
  final h = math.min(content.height, maxHeight);
  // 可用区优先：推回 [low, high] 之内
  double inside(double value, double size, double low, double high) => value.clamp(low, math.max(low, high - size));

  double cross(double start, double end, double size, double low, double high) {
    final wanted = switch (align) {
      CoFloatingAlign.start => start,
      CoFloatingAlign.center => (start + end - size) / 2,
      CoFloatingAlign.end => end - size,
    };
    // 平移后与锚点保持重叠，锚点太小时重叠整个锚点；锚点落在可用区外时以可用区为准
    final keep = math.min(keepOverlap ?? _f.keepOverlap, end - start);
    return inside(inside(wanted, size, low, high).clamp(start + keep - size, end - keep), size, low, high);
  }

  final x = vertical
      ? cross(anchor.left, anchor.right, w, bounds.left, bounds.right)
      : inside(placed == CoFloatingSide.right ? anchor.right + g : anchor.left - g - w, w, bounds.left, bounds.right);
  final y = !vertical
      ? cross(anchor.top, anchor.bottom, h, bounds.top, bounds.bottom)
      : inside(placed == CoFloatingSide.bottom ? anchor.bottom + g : anchor.top - g - h, h, bounds.top, bounds.bottom);
  final (center, length) = vertical ? (anchor.center.dx - x, w) : (anchor.center.dy - y, h);
  final inset = (arrowPadding ?? _f.arrowPadding) + (arrowHalf ?? CoTokens.toolTip.arrowWidth / 2);
  final arrow = length < inset * 2 ? length / 2 : center.clamp(inset, length - inset);
  return CoFloatingPlacement(Offset(x, y), placed, maxHeight, arrow, maxWidth);
}

/// 可用区域：窗口扣掉边缘留白；有铰链时只留锚点中心所在的那一半，并离铰链 hingeGap。
/// 铰链取 [coSeparatingFeature]。
Rect coFloatingBounds(Rect window, Rect anchor, EdgeInsets margin, {Rect? hinge, double? hingeGap}) {
  final area = margin.deflateRect(window);
  if (hinge == null) return area;
  final gap = hingeGap ?? _f.hingeGap;
  if (hinge.height >= hinge.width) {
    return anchor.center.dx <= hinge.center.dx
        ? Rect.fromLTRB(area.left, area.top, math.min(area.right, hinge.left - gap), area.bottom)
        : Rect.fromLTRB(math.max(area.left, hinge.right + gap), area.top, area.right, area.bottom);
  }
  return anchor.center.dy <= hinge.center.dy
      ? Rect.fromLTRB(area.left, area.top, area.right, math.min(area.bottom, hinge.top - gap))
      : Rect.fromLTRB(area.left, math.max(area.top, hinge.bottom + gap), area.right, area.bottom);
}

/// 当前窗口的可用区域：COUI 边缘留白加系统安全区与键盘，并避开铰链。[marginSide] 为左右留白，默认取 floating.marginSide。
Rect coFloatingBoundsOf(BuildContext context, Rect anchor, {double? marginSide}) {
  final side = marginSide ?? _f.marginSide;
  final mq = MediaQuery.of(context);
  final v = mq.viewPadding;
  return coFloatingBounds(
    Offset.zero & mq.size,
    anchor,
    EdgeInsets.fromLTRB(v.left + side, v.top + _f.marginTop, v.right + side, math.max(v.bottom, mq.viewInsets.bottom) + _f.marginBottom),
    hinge: coSeparatingFeature(mq.displayFeatures)?.bounds,
  );
}

/// 把窗口分成两半的显示特征：铰链，或半开时的折叠线（与 Android FoldingFeature.isSeparating 相同）。
/// 摄像头开孔不分屏，由安全区处理；平放的折叠线两侧连成一块屏，也不分屏。
DisplayFeature? coSeparatingFeature(List<DisplayFeature> features) {
  for (final feature in features) {
    final separating = switch (feature.type) {
      DisplayFeatureType.hinge => true,
      DisplayFeatureType.fold => feature.state == DisplayFeatureState.postureHalfOpened,
      DisplayFeatureType.cutout || DisplayFeatureType.unknown => false,
    };
    if (separating) return feature;
  }
  return null;
}
