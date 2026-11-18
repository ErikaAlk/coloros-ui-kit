import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

Widget host(Widget child, {double width = 360}) => Directionality(textDirection: TextDirection.ltr,
  child: MediaQuery(data: const MediaQueryData(size: Size(360, 800)), child: CoTheme(dark: false,
    child: Center(child: SizedBox(width: width, child: child)))));

void main() {
  testWidgets('数字键盘数字和侧边操作回调各自触发', (tester) async {
    int? digit;
    var deleted = false;
    await tester.pumpWidget(host(CoNumericKeyboard(onDigit: (value) => digit = value,
      rightAction: const Text('删除'), onRightAction: () => deleted = true)));
    await tester.tap(find.text('9'));
    await tester.pump();
    expect(digit, 9);
    await tester.tap(find.text('0'));
    await tester.pump();
    expect(digit, 0);
    await tester.tap(find.text('删除'));
    await tester.pump();
    expect(deleted, isTrue);
    expect(tester.takeException(), isNull);
  });

  testWidgets('展开分组按外部状态显示与隐藏子项', (tester) async {
    var expanded = false;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, update) => CoExpandableListGroup(
      title: '分组', expanded: expanded, onExpandedChange: (value) => update(() => expanded = value), children: const [Text('子项')]))));
    expect(find.text('子项'), findsNothing);
    await tester.tap(find.text('分组'));
    await tester.pumpAndSettle();
    expect(find.text('子项'), findsOneWidget);
    await tester.tap(find.text('分组'));
    await tester.pumpAndSettle();
    expect(find.text('子项'), findsNothing);
  });

  testWidgets('月历闰日可选且月份导航遵守范围', (tester) async {
    var selected = DateTime(2028, 2, 28), month = DateTime(2028, 2);
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, update) => CoCalendarPicker(
      date: selected, month: month, min: DateTime(2028, 2, 1), max: DateTime(2028, 3, 31), today: DateTime(2028, 2, 1),
      onChanged: (value) => update(() => selected = value), onMonthChanged: (value) => update(() => month = value)))));
    await tester.tap(find.text('29'));
    await tester.pumpAndSettle();
    expect(selected, DateTime(2028, 2, 29));
    await tester.tap(find.text('上个月'));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 2));
    await tester.tap(find.text('下个月'));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 3));
    await tester.tap(find.text('下个月'));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 3));
    expect(tester.takeException(), isNull);
  });

  testWidgets('Chip 标签栏保持受控选中状态并显示末项', (tester) async {
    var selected = 0;
    final labels = List.generate(8, (index) => '标签$index');
    late StateSetter update;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoChipTabBar(tabs: labels, selectedIndex: selected, onSelected: (value) => setState(() => selected = value));
    })));
    update(() => selected = 7);
    await tester.pumpAndSettle();
    expect(find.text('标签7').hitTestable(), findsOneWidget);
    await tester.tap(find.text('标签7'));
    await tester.pumpAndSettle();
    expect(selected, 7);
    update(() => selected = 0);
    await tester.pumpAndSettle();
    expect(find.text('标签0').hitTestable(), findsOneWidget);
    expect(tester.takeException(), isNull);
  });

  testWidgets('窄区域保持月历和数字键盘可用且没有布局溢出', (tester) async {
    await tester.pumpWidget(host(CoCalendarPicker(date: DateTime(2028, 2, 15), month: DateTime(2028, 2),
      min: DateTime(2028, 2, 10), max: DateTime(2028, 3, 20), onChanged: (_) {}, onMonthChanged: (_) {}), width: 180));
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
    int? digit;
    await tester.pumpWidget(host(CoNumericKeyboard(onDigit: (value) => digit = value), width: 180));
    await tester.pumpAndSettle();
    await tester.tap(find.text('9'));
    await tester.pump();
    expect(digit, 9);
    expect(tester.takeException(), isNull);
  });
}
