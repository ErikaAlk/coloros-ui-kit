import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:coloros_ui_kit_example/main.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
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
    await tab('时间');
    expect(find.byType(CoTimeLimitPicker), findsOneWidget);
    await tab('数字键盘');
    expect(find.text('删除'), findsOneWidget);
    await tester.tap(find.text('删除'));
    await tester.pumpAndSettle();
    expect(find.text('输入数字'), findsOneWidget);
  });
}
