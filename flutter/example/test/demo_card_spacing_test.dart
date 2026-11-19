import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:coloros_ui_kit_example/main.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// 示例的每一页都过一遍卡片间距检查（DESIGN §6.1）：有卡片贴在一起，CoCardSpacing 会报错，测试直接失败。
void main() {
  testWidgets('示例各页没有贴在一起的卡片', (tester) async {
    final reports = <String>[];
    final old = CoCardSpacing.onViolation;
    CoCardSpacing.onViolation = reports.add;
    addTearDown(() => CoCardSpacing.onViolation = old);
    tester.view.physicalSize = const Size(1080, 2376);
    tester.view.devicePixelRatio = 3;
    addTearDown(tester.view.reset);
    await tester.pumpWidget(const DemoApp());
    await tester.pumpAndSettle();
    expect(reports, isEmpty, reason: '首页');
    for (final page in ['私信', '日期与输入', '流式文本与思考过程', '照片转场']) {
      await tester.tap(find.text(page).first);
      // 私信有一直在动的输入提示、AI 页在流式输出：不等 settle，按时间推进
      for (var i = 0; i < 30; i++) {
        await tester.pump(const Duration(milliseconds: 100));
      }
      expect(reports, isEmpty, reason: page);
      await tester.tap(find.bySemanticsLabel('返回').last);
      for (var i = 0; i < 20; i++) {
        await tester.pump(const Duration(milliseconds: 100));
      }
    }
    // 首页往下滚到底，懒加载出来的卡片也要检查
    await tester.drag(find.byType(ListView).first, const Offset(0, -3000));
    await tester.pumpAndSettle();
    expect(reports, isEmpty, reason: '首页底部');
  });
}
