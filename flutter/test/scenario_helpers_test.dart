import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// 与 Compose 的 ScenarioHelpersTest 同一组用例：两端的纯计算要一致。
void main() {
  testWidgets('删除按钮随行滑出后下一行才上移', (tester) async {
    final controller = CoSwipeController();
    var removals = 0;
    const next = ValueKey('next');
    await tester.pumpWidget(Directionality(textDirection: TextDirection.ltr, child: Column(children: [
      CoSwipeActions(controller: controller, actions: [CoSwipeAction(label: '删除', destructive: true, onTap: () => removals++)],
        child: const SizedBox(width: 300, height: 60)),
      const SizedBox(key: next, height: 60),
    ])));
    controller.open();
    await tester.pumpAndSettle();
    final top = tester.getTopLeft(find.byKey(next)).dy;
    await tester.tap(find.text('删除'));
    await tester.pump();
    final slide = CoTokens.slideView.deleteSlide, collapse = CoTokens.slideView.deleteCollapse;
    await tester.pump(slide ~/ 2);
    expect(tester.getTopLeft(find.byKey(next)).dy, top);
    await tester.pump(slide);
    await tester.pump(collapse ~/ 2);
    expect(tester.getTopRight(find.text('删除')).dx, lessThanOrEqualTo(0));
    expect(tester.getTopLeft(find.byKey(next)).dy, lessThan(top));
    expect(removals, 0);
    await tester.pumpAndSettle();
    expect(removals, 1);
  });

  test('指示点：页少时全是大点，页多时靠边缩小、最多 6 个', () {
    expect(coIndicatorLevels(6, 0), [3, 3, 3, 3, 3, 3]);
    expect(coIndicatorLevels(10, 0), [3, 3, 3, 3, 2, 1, 0, 0, 0, 0]);
    expect(coIndicatorLevels(10, 3), [0, 0, 2, 3, 3, 3, 3, 2, 0, 0]);
  });

  test('指示点窗口只在选中页走出时移动', () {
    expect(coIndicatorWindow(3, 0, 10), 0);
    expect(coIndicatorWindow(4, 0, 10), 1);
    expect(coIndicatorWindow(2, 1, 10), 1);
    expect(coIndicatorWindow(0, 1, 10), 0);
    expect(coIndicatorWindow(9, 0, 10), 6);
  });

  test('加载点透明度按 COUI 时间线', () {
    expect(coLoadingDotAlpha(0), closeTo(0.2, 1e-4));
    expect(coLoadingDotAlpha(133), closeTo(0.5, 1e-4));
    expect(coLoadingDotAlpha(300), closeTo(1, 1e-4));
    expect(coLoadingDotAlpha(534), closeTo(0.5, 1e-4));
    expect(coLoadingDotAlpha(1000), closeTo(0.2, 1e-4));
    expect(coLoadingDotAlpha(-333), closeTo(coLoadingDotAlpha(1332 - 333), 1e-4));
  });

  test('索引条折叠保留首尾、奇数位是圆点', () {
    expect(coIndexSlots(28, 40), List.generate(28, (i) => i));
    final s = coIndexSlots(28, 10);
    expect(s.length, 9);
    expect(s.first, 0);
    expect(s.last, 27);
    expect([for (var i = 1; i < s.length; i += 2) s[i]].every((v) => v == -1), isTrue);
  });

  test('日期列序随语言', () {
    expect(coDateOrder(const Locale('zh')), ['y', 'M', 'd']);
    expect(coDateOrder(const Locale('en', 'US')), ['M', 'd', 'y']);
    expect(coDateOrder(const Locale('de')), ['d', 'M', 'y']);
  });

  testWidgets('双栏断点与主栏宽', (tester) async {
    expect(coIsExpanded(599), isFalse);
    expect(coIsExpanded(600), isTrue);
    expect(coListPaneWidth(600), 280);
    expect(coListPaneWidth(900), 360);
    expect(coListPaneWidth(1400), 412);
  });
}
