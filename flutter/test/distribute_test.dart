import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter_test/flutter_test.dart';

// 段宽分配照 COUI calculateChildrenWidths，与 Compose 版 DistributeTest 同样的用例。
void main() {
  test('都窄于均分就等宽', () => expect(coDistribute([52, 60, 70], 300), [100, 100, 100]));
  test('最宽段保持自身宽度，剩余分给其他段', () => expect(coDistribute([52, 66, 108], 322), [100, 114, 108]));
  test('放不下时宽段平分剩余', () => expect(coDistribute([52, 200, 300], 300), [52, 124, 124]));
}
