import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// DESIGN §6.1：框和框不许贴在一起。
void main() {
  Rect card(double top, double h, {double left = 16, double right = 344}) => Rect.fromLTRB(left, top, right, top + h);

  test('两张独立卡片贴着或间距不足 12dp 都报', () {
    expect(coCardSpacingViolations({'a': (CoCardPosition.full, card(0, 52)), 'b': (CoCardPosition.full, card(52, 52))}).$1, {'a', 'b'});
    expect(coCardSpacingViolations({'a': (CoCardPosition.full, card(0, 52)), 'b': (CoCardPosition.full, card(60, 52))}).$1, hasLength(2));
    expect(coCardSpacingViolations({'a': (CoCardPosition.full, card(0, 52)), 'b': (CoCardPosition.full, card(64, 52))}).$1, isEmpty);
  });

  test('同一组的行可以贴着；尾接头是两张卡', () {
    expect(coCardSpacingViolations({
      'h': (CoCardPosition.head, card(0, 50)), 'm': (CoCardPosition.middle, card(50, 48)), 't': (CoCardPosition.tail, card(98, 50)),
    }).$1, isEmpty);
    expect(coCardSpacingViolations({'t': (CoCardPosition.tail, card(0, 50)), 'h': (CoCardPosition.head, card(50, 50))}).$1, hasLength(2));
  });

  test('重叠的卡片（不同层）不比较，并排至少 8dp', () {
    expect(coCardSpacingViolations({'a': (CoCardPosition.full, card(0, 200)), 'b': (CoCardPosition.full, card(100, 200))}).$1, isEmpty);
    expect(coCardSpacingViolations({
      'l': (CoCardPosition.full, card(0, 80, left: 16, right: 176)), 'r': (CoCardPosition.full, card(0, 80, left: 180, right: 344)),
    }).$1, hasLength(2));
  });

  testWidgets('真组件：叠在一起的卡片被报出来，隔开后不再报', (tester) async {
    final reports = <String>[];
    final old = CoCardSpacing.onViolation;
    CoCardSpacing.onViolation = reports.add;
    addTearDown(() => CoCardSpacing.onViolation = old);
    final gap = ValueNotifier(0.0);
    addTearDown(gap.dispose);
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) => ValueListenableBuilder<double>(valueListenable: gap,
      builder: (_, g, _) => Column(children: [
        const CoCard(child: Text('一')),
        SizedBox(height: g),
        const CoListItem(title: '二', position: CoCardPosition.full),
      ]))));
    await tester.pumpAndSettle();
    expect(reports, hasLength(1));
    reports.clear();
    gap.value = 12;
    await tester.pumpAndSettle();
    expect(reports, isEmpty);
  });

  testWidgets('对话框、面板里放卡片直接报', (tester) async {
    final reports = <String>[];
    final old = CoCardSpacing.onViolation;
    CoCardSpacing.onViolation = reports.add;
    addTearDown(() => CoCardSpacing.onViolation = old);
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) =>
      const CoNoCardZone(name: '面板', child: CoListItem(title: '选项', position: CoCardPosition.full))));
    await tester.pumpAndSettle();
    expect(reports.single, contains('面板'));
  });

  testWidgets('展开分组收起、展开途中逐帧都不报（被裁掉的行不算贴在一起）', (tester) async {
    final reports = <String>[];
    final old = CoCardSpacing.onViolation;
    CoCardSpacing.onViolation = reports.add;
    addTearDown(() => CoCardSpacing.onViolation = old);
    final expanded = ValueNotifier(true);
    addTearDown(expanded.dispose);
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) => ValueListenableBuilder<bool>(valueListenable: expanded,
      builder: (_, e, _) => ListView(children: [
        CoExpandableListGroup(title: '当前选择', expanded: e, onExpandedChange: (v) => expanded.value = v, children: const [
          CoListItem(title: '日期', position: CoCardPosition.middle),
          CoListItem(title: '时刻', position: CoCardPosition.tail),
        ]),
        SizedBox(height: CoTokens.list.cardGapMin),
        const CoCard(child: Text('下面的卡片')),
      ]))));
    await tester.pumpAndSettle();
    for (final target in [false, true, false]) {
      expanded.value = target;
      for (var i = 0; i < 30; i++) {
        await tester.pump(const Duration(milliseconds: 16));
      }
      await tester.pumpAndSettle();
    }
    expect(reports, isEmpty);
  });
}
