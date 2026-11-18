import 'package:flutter/widgets.dart';

import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';
import 'button.dart' show CoPressMask;

/// COUINumericKeyboard 的三列四行数字布局。两侧操作由应用提供，空位不接受点击。
class CoNumericKeyboard extends StatelessWidget {
  const CoNumericKeyboard({super.key, required this.onDigit, this.enabled = true, this.leftAction, this.onLeftAction, this.rightAction, this.onRightAction});
  final ValueChanged<int> onDigit;
  final bool enabled;
  final Widget? leftAction, rightAction;
  final VoidCallback? onLeftAction, onRightAction;
  @override
  Widget build(BuildContext context) {
    if ((leftAction == null) != (onLeftAction == null) || (rightAction == null) != (onRightAction == null)) throw ArgumentError('侧边操作与回调必须同时提供');
    final t = CoTokens.numericKeyboard;
    return SizedBox(width: t.width, height: t.height, child: FittedBox(fit: BoxFit.scaleDown,
      child: SizedBox(width: t.width, height: t.height, child: Column(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
      for (var row = 0; row < t.rows; row++) Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
        for (var col = 0; col < t.columns; col++) _key(context, row, col),
      ]),
    ]))));
  }
  Widget _key(BuildContext context, int row, int col) {
    final t = CoTokens.numericKeyboard;
    final digit = row < t.rows - 1 ? row * t.columns + col + 1 : col == 1 ? 0 : null;
    final action = digit != null ? () => onDigit(digit) : col == 0 ? onLeftAction : onRightAction;
    final active = enabled && action != null;
    final child = digit != null ? Transform.translate(offset: Offset(0, -t.numberOffsetY), child: Text('$digit', textScaler: TextScaler.noScaling,
      style: TextStyle(fontSize: t.numberSize, color: (enabled ? CoTokens.color.label1 : CoTokens.color.label3).resolve(context)))) : col == 0 ? leftAction : rightAction;
    final key = SizedBox(width: t.keySize, height: t.keySize, child: Center(child: child));
    return Semantics(button: action != null, enabled: active, child: CoTouchMotion(enabled: active,
      child: GestureDetector(onTap: active ? () { CoNative.haptic(t.haptic); action(); } : null, behavior: HitTestBehavior.opaque,
        child: active ? CoPressMask(shape: coCapsuleShape, child: key) : key)));
  }
}
