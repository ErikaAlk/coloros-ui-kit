import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// 与 Compose 的 ScenarioHelpersTest 同一组用例：两端的纯计算要一致。
void main() {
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
