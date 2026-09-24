import 'package:flutter/painting.dart';

/// ColorOS 17 的平滑圆角（G2）在 Flutter 里用超椭圆近似。
/// ponytail: ColorOS 上的精确曲线来自系统 OplusPathAdapter，Dart 端拿不到；要更像就移植 COUIShapePath 的连续曲率贝塞尔（spec 01 §4）。
ShapeBorder coSmoothShape(double radius, {bool top = true, bool bottom = true}) => RoundedSuperellipseBorder(
      borderRadius: BorderRadius.vertical(
        top: top ? Radius.circular(radius) : Radius.zero,
        bottom: bottom ? Radius.circular(radius) : Radius.zero,
      ),
    );

/// 胶囊（半径取足够大，由边框按短边一半截断）。
const ShapeBorder coCapsuleShape = RoundedSuperellipseBorder(borderRadius: BorderRadius.all(Radius.circular(1000)));
