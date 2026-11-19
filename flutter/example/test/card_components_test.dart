import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('卡片内外边距、卡片行最小高度和可见边界', (tester) async {
    const body = ValueKey('内容'), surface = ValueKey('卡片边界');
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) => Column(children: [
      const CoCard(child: SizedBox(key: body, height: 20)),
      SizedBox(height: CoTokens.list.cardGapMin),
      CoCardRow(position: CoCardPosition.full, cardBuilder: (_, card) => SizedBox(key: surface, child: card),
        children: const [Text('卡片行')]),
    ])));
    final l = CoTokens.list;
    expect(tester.getTopLeft(find.byKey(body)).dx, l.cardMarginH + l.paddingH);
    expect(tester.getTopLeft(find.byKey(body)).dy, l.paddingH);
    expect(tester.getTopLeft(find.byKey(surface)).dx, l.cardMarginH);
    expect(tester.getSize(find.byKey(surface)).height, l.itemMinHeight + l.edgePadding * 2);
  });

  testWidgets('复选框由整行切换，禁用和长按各自生效', (tester) async {
    final selected = ValueNotifier(false);
    addTearDown(selected.dispose);
    var holds = 0;
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) => Column(children: [
      ValueListenableBuilder<bool>(valueListenable: selected, builder: (_, value, _) => CoCardRow(position: CoCardPosition.head,
        trailing: CoTrailingCheckBox(value, (v) => selected.value = v), children: const [Expanded(child: Text('选择'))])),
      CoCardRow(position: CoCardPosition.middle, enabled: false, onLongPress: () => holds++, children: const [Text('禁用')]),
      CoCardRow(position: CoCardPosition.tail, onLongPress: () => holds++, children: const [Text('长按')]),
    ])));
    await tester.tap(find.text('选择'));
    await tester.pumpAndSettle();
    expect(selected.value, isTrue);
    await tester.tap(find.byType(CoCheckBox));
    await tester.pumpAndSettle();
    expect(selected.value, isFalse);
    await tester.longPress(find.text('禁用'));
    expect(holds, 0);
    await tester.longPress(find.text('长按'));
    expect(holds, 1);
  });

  testWidgets('编辑工具栏隐藏后立即停止响应，重新显示后仍可操作', (tester) async {
    final shown = ValueNotifier(true);
    addTearDown(shown.dispose);
    var count = 0;
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) => Align(
      alignment: Alignment.bottomCenter, child: ValueListenableBuilder<bool>(valueListenable: shown, builder: (_, visible, _) =>
        CoFloatingEditToolbar(visible: visible, items: [CoToolItem(label: '收藏', icon: (_) => const SizedBox(), onTap: () => count++)])))));
    await tester.tap(find.text('收藏'));
    expect(count, 1);
    shown.value = false;
    await tester.pump();
    await tester.tapAt(tester.getCenter(find.text('收藏')));
    expect(count, 1);
    await tester.pumpAndSettle();
    expect(find.text('收藏'), findsNothing);
    shown.value = true;
    await tester.pumpAndSettle();
    await tester.tap(find.text('收藏'));
    expect(count, 2);
  });
}
