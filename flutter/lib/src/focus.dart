import 'package:flutter/gestures.dart';
import 'package:flutter/widgets.dart';

/// 点输入框以外的地方：点按（按下到抬起没有拖动）时失焦并收起键盘，拖动、滚动不算（DESIGN §11.7）。
/// 给 EditableText 的 onTapOutside / onTapUpOutside 用；库里的 CoTextField、CoSearchBar、CoChatComposer 已接上。
/// 同一组里的点按（TextFieldTapRegion 包住的清除键、发送键这类）不算外部。
class CoTapOutside {
  Offset? _down;

  void down(PointerDownEvent e) => _down = e.position;

  void up(PointerUpEvent e, FocusNode focus) {
    final d = _down;
    _down = null;
    if (d != null && (e.position - d).distance <= kTouchSlop) focus.unfocus();
  }
}
