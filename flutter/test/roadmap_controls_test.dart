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
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 100));
    final selectedCell = find.byWidgetPredicate((w) => w is Semantics && w.properties.label == '2028年2月29日');
    final selectionOpacity = tester.widget<Opacity>(find.descendant(of: selectedCell, matching: find.byType(Opacity)));
    expect(selectionOpacity.opacity, greaterThan(0));
    expect(selectionOpacity.opacity, lessThan(1));
    await tester.pumpAndSettle();
    expect(selected, DateTime(2028, 2, 29));
    await tester.tap(find.bySemanticsLabel('上个月'));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 2));
    await tester.tap(find.bySemanticsLabel('下个月'));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 3));
    await tester.tap(find.bySemanticsLabel('下个月'));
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

  testWidgets('标签图标计数和通知组合可点击且图标形态保持32dp', (tester) async {
    var selected = 0;
    await tester.pumpWidget(host(CoChipTabBar(tabs: const ['消息', '收藏'], selectedIndex: 0,
      icons: const [Text('＋'), null], counts: const ['12', null], redDots: const {0}, onSelected: (value) => selected = value)));
    await tester.pumpAndSettle();
    expect(find.text('12'), findsOneWidget);
    expect(find.text('＋'), findsOneWidget);
    await tester.tap(find.text('收藏'));
    await tester.pumpAndSettle();
    expect(selected, 1);
    await tester.pumpWidget(host(CoChipTab(text: '新增', selected: false, onTap: () {}, icon: const Text('＋'), iconOnly: true)));
    await tester.pumpAndSettle();
    expect(tester.getSize(find.descendant(of: find.byType(CoChipTab), matching: find.byType(CoMaterialSurface))).width, CoTokens.chipTab.height);
    expect(find.text('新增'), findsNothing);
    expect(tester.takeException(), isNull);
  });

  testWidgets('页面联动保留页面状态且快速切换只显示最后选中页面', (tester) async {
    var index = 0;
    late StateSetter update;
    await tester.pumpWidget(host(SizedBox(height: 300, child: StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoChipTabPages(selectedIndex: index, pageCount: 3, pageBuilder: (context, page) => _CounterPage(page));
    }))));
    await tester.tap(find.text('页面0：0'));
    await tester.pump();
    expect(find.text('页面0：1'), findsOneWidget);
    update(() => index = 1);
    await tester.pump();
    update(() => index = 2);
    await tester.pumpAndSettle();
    expect(find.text('页面2：0').hitTestable(), findsOneWidget);
    expect(find.text('页面1：0').hitTestable(), findsNothing);
    update(() => index = 0);
    await tester.pumpAndSettle();
    expect(find.text('页面0：1').hitTestable(), findsOneWidget);
    expect(tester.takeException(), isNull);
  });
  testWidgets('日历横向翻页遵守范围，年月日滚轮正确收拢闰日', (tester) async {
    var selected = DateTime(2028, 2, 29), month = DateTime(2028, 2);
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, update) => CoCalendarPicker(
      date: selected, month: month, min: DateTime(2028, 2, 1), max: DateTime(2030, 3, 31),
      onChanged: (value) => update(() => selected = value), onMonthChanged: (value) => update(() => month = value)))));
    await tester.drag(find.byType(PageView), const Offset(-280, 0));
    await tester.pump();
    await tester.pump(CoTokens.calendar.pageDuration);
    final scroll = tester.state<ScrollableState>(find.descendant(of: find.byType(PageView), matching: find.byType(Scrollable)));
    expect(scroll.position.isScrollingNotifier.value, isFalse);
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 3));
    await tester.drag(find.byType(PageView), const Offset(280, 0));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 2));
    await tester.drag(find.byType(PageView), const Offset(280, 0));
    await tester.pumpAndSettle();
    expect(month, DateTime(2028, 2));
    await tester.tap(find.text('2028年2月'));
    await tester.pumpAndSettle();
    final year = find.byWidgetPredicate((w) => w is CoNumberPicker && (w.format?.call(w.value) ?? '').endsWith('年'));
    await tester.tapAt(tester.getCenter(year) + Offset(0, CoTokens.picker.rowHeight));
    await tester.pumpAndSettle();
    expect(selected, DateTime(2029, 2, 28));
    expect(month, DateTime(2029, 2));
    await tester.tap(find.text('2029年2月'));
    await tester.pumpAndSettle();
    expect(find.byType(PageView), findsOneWidget);
    expect(tester.takeException(), isNull);
  });

  testWidgets('时刻标签与单位独立显示，停止后播报组合时刻，禁用后停止交互', (tester) async {
    final semantics = tester.ensureSemantics();
    var hour = 13, minute = 24;
    var showLabels = false, showUnits = true, enabled = true;
    late StateSetter update;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoTimeLimitPicker(hour: hour, minute: minute, use24Hour: false, enabled: enabled,
        showLabels: showLabels, showUnits: showUnits,
        onChanged: (h, m) => setState(() { hour = h; minute = m; }));
    })));
    expect(find.text('小时'), findsNothing);
    expect(tester.widgetList<CoNumberPicker>(find.byType(CoNumberPicker)).map((p) => p.unitText).whereType<String>().toList(), ['时', '分']);
    update(() { showLabels = true; showUnits = false; });
    await tester.pumpAndSettle();
    expect(find.text('小时'), findsOneWidget);
    expect(find.text('分钟'), findsOneWidget);
    expect(tester.widgetList<CoNumberPicker>(find.byType(CoNumberPicker)).every((p) => p.unitText == null), isTrue);
    final wheel = find.byWidgetPredicate((w) => w is CoNumberPicker && w.semanticLabel == '分钟');
    await tester.ensureVisible(wheel);
    await tester.tapAt(tester.getCenter(wheel) + Offset(0, CoTokens.picker.rowHeight));
    await tester.pumpAndSettle();
    expect(minute, 25);
    expect(tester.takeAnnouncements().map((a) => a.message), contains('下午，1时，25分'));
    await tester.tapAt(tester.getCenter(wheel) + Offset(0, CoTokens.picker.rowHeight));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 80));
    update(() => enabled = false);
    await tester.pump();
    final disabledAt = minute;
    await tester.pumpAndSettle();
    await tester.tapAt(tester.getCenter(wheel) + Offset(0, CoTokens.picker.rowHeight));
    await tester.pumpAndSettle();
    expect(minute, disabledAt);
    expect(tester.takeAnnouncements(), isEmpty);
    expect(tester.takeException(), isNull);
    semantics.dispose();
  });

  testWidgets('外部数值覆盖运行中的滚轮动画', (tester) async {
    var value = 4;
    final stops = <int>[];
    late StateSetter update;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoNumberPicker(value: value, min: 0, max: 30,
        onChanged: (next) => setState(() => value = next), onScrollStopped: stops.add);
    })));
    await tester.tapAt(tester.getCenter(find.byType(CoNumberPicker)) + Offset(0, CoTokens.picker.rowHeight));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 80));
    update(() => value = 20);
    await tester.pump();
    await tester.pumpAndSettle();
    expect(value, 20);
    expect(stops, isEmpty);
  });

  testWidgets('外部月份动画被触摸中断后通知实际显示月份', (tester) async {
    var selected = DateTime(2028, 1, 15), month = DateTime(2028, 1);
    late StateSetter update;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoCalendarPicker(date: selected, month: month, min: DateTime(2028, 1, 1), max: DateTime(2028, 12, 31),
        onChanged: (next) => setState(() => selected = next), onMonthChanged: (next) => setState(() => month = next));
    })));
    update(() => month = DateTime(2028, 11));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 16));
    await tester.pump(const Duration(milliseconds: 80));
    await tester.tapAt(tester.getCenter(find.byType(PageView)));
    await tester.pumpAndSettle();
    final pager = tester.widget<PageView>(find.byType(PageView));
    expect(month.month - 1, pager.controller!.page!.round());
    expect(tester.takeException(), isNull);
  });
}

class _CounterPage extends StatefulWidget {
  const _CounterPage(this.index);
  final int index;
  @override
  State<_CounterPage> createState() => _CounterPageState();
}

class _CounterPageState extends State<_CounterPage> {
  var _count = 0;
  @override
  Widget build(BuildContext context) => Center(child: GestureDetector(onTap: () => setState(() => _count++), child: Text('页面${widget.index}：$_count')));
}
