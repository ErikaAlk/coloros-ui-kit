import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:coloros_ui_kit_example/main.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('闹钟面板显示即时修改，完成保存，取消放弃修改', (tester) async {
    await tester.pumpWidget(const DemoApp());
    Future<void> open() async {
      await tester.tap(find.bySemanticsLabel('更多').last);
      await tester.pumpAndSettle();
      await tester.tap(find.text('设置闹钟').last);
      await tester.pumpAndSettle();
    }
    bool gradual() => (tester.widget<CoListItem>(find.ancestor(of: find.text('铃声渐响').last, matching: find.byType(CoListItem))).trailing as CoTrailingSwitch).value;
    await open();
    final initial = gradual();
    await tester.tap(find.text('铃声渐响').last);
    await tester.pumpAndSettle();
    expect(gradual(), !initial);
    await tester.tap(find.text('完成').last);
    await tester.pumpAndSettle();
    await open();
    expect(gradual(), !initial);
    await tester.tap(find.text('铃声渐响').last);
    await tester.pumpAndSettle();
    await tester.tap(find.text('取消').last);
    await tester.pumpAndSettle();
    await open();
    expect(gradual(), !initial);
  });

  testWidgets('首页进入日期与输入，切换标签后保留输入的数字', (tester) async {
    await tester.pumpWidget(const DemoApp());
    await tester.tap(find.text('日期与输入'));
    await tester.pumpAndSettle();
    expect(find.byType(CoCalendarPicker), findsOneWidget);
    Future<void> tab(String label) async {
      await tester.tap(find.descendant(of: find.byType(CoChipTabBar), matching: find.text(label)));
      await tester.pumpAndSettle();
    }
    await tab('数字键盘');
    await tester.tap(find.descendant(of: find.byType(CoNumericKeyboard), matching: find.text('5')));
    await tester.pumpAndSettle();
    expect(find.bySemanticsLabel('已输入 1 位'), findsOneWidget);
    await tab('时刻');
    expect(find.byType(CoTimeLimitPicker), findsOneWidget);
    await tab('数字键盘');
    await tester.tap(find.bySemanticsLabel('删除'));
    await tester.pumpAndSettle();
    expect(find.bySemanticsLabel('已输入 0 位'), findsOneWidget);
  });
}
