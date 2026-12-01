import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/semantics.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

Widget _app(Widget child) => MediaQuery(
      data: const MediaQueryData(size: Size(390, 844)),
      child: Directionality(textDirection: TextDirection.ltr, child: CoTheme.system(child: child)),
    );

void main() {
  testWidgets('轻提示到时关闭，悬停时暂停', (tester) async {
    final toasts = CoToastController();
    await tester.pumpWidget(_app(CoToastHost(controller: toasts, child: const SizedBox.expand())));
    toasts.show('已保存');
    await tester.pump();
    await tester.pump(CoTokens.snackBar.duration - const Duration(milliseconds: 500));
    expect(find.text('已保存'), findsOneWidget);
    await tester.pump(const Duration(seconds: 2));
    await tester.pumpAndSettle();
    expect(find.text('已保存'), findsNothing);
  });

  testWidgets('轻提示左右滑动关闭', (tester) async {
    final toasts = CoToastController();
    await tester.pumpWidget(_app(CoToastHost(controller: toasts, child: const SizedBox.expand())));
    toasts.show('笔记已恢复至原笔记本', sticky: true);
    await tester.pumpAndSettle();
    await tester.fling(find.text('笔记已恢复至原笔记本'), const Offset(120, 0), 800);
    await tester.pumpAndSettle();
    expect(find.text('笔记已恢复至原笔记本'), findsNothing);
  });

  testWidgets('进行中原位换成成功', (tester) async {
    final toasts = CoToastController();
    await tester.pumpWidget(_app(CoToastHost(controller: toasts, child: const SizedBox.expand())));
    final done = toasts.track(Future<void>.delayed(const Duration(milliseconds: 100)), loading: '正在同步…', success: (_) => '已同步', error: (_) => '同步失败，请稍后重试');
    await tester.pump();
    expect(find.text('正在同步…'), findsOneWidget);
    await tester.pump(CoTokens.toast.loadingMin);
    await tester.pump();
    await done;
    await tester.pump();
    expect(find.text('已同步'), findsOneWidget);
    expect(toasts.items, hasLength(1));
    await tester.pump(const Duration(seconds: 5));
    await tester.pumpAndSettle();
  });

  Widget list(List<String> items, ValueChanged<List<String>> onReorder) => _app(CoReorderableList<String>(
        items: items,
        itemKey: (s) => s,
        label: (s) => s,
        onReorder: onReorder,
        itemBuilder: (context, item, reorder) => SizedBox(
          height: 56,
          child: Row(children: [Expanded(child: Text(item)), reorder.handle(SizedBox.square(dimension: 48, key: ValueKey('手柄$item')))]),
        ),
      ));

  testWidgets('拖动手柄排序', (tester) async {
    var items = ['甲', '乙', '丙', '丁'];
    await tester.pumpWidget(list(items, (v) => items = v));
    final gesture = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄甲'))));
    for (var i = 0; i < 14; i++) {
      await gesture.moveBy(const Offset(0, 10));
      await tester.pump(const Duration(milliseconds: 16));
    }
    await gesture.up();
    await tester.pumpAndSettle();
    expect(items, ['乙', '丙', '甲', '丁']);
  });

  testWidgets('键盘提起、移动、放下', (tester) async {
    var items = ['甲', '乙', '丙'];
    await tester.pumpWidget(list(items, (v) => items = v));
    Focus.of(tester.element(find.byKey(const ValueKey('手柄甲')))).requestFocus();
    await tester.pump();
    await tester.sendKeyEvent(LogicalKeyboardKey.space);
    await tester.pump();
    await tester.sendKeyEvent(LogicalKeyboardKey.arrowDown);
    await tester.pumpAndSettle();
    await tester.sendKeyEvent(LogicalKeyboardKey.space);
    await tester.pumpAndSettle();
    expect(items, ['乙', '甲', '丙']);
  });

  testWidgets('无障碍操作移到最前', (tester) async {
    final handle = tester.ensureSemantics();
    var items = ['甲', '乙', '丙'];
    await tester.pumpWidget(list(items, (v) => items = v));
    final node = tester.getSemantics(find.ancestor(of: find.text('丙'), matching: find.byType(Semantics)).first);
    final action = node.getSemanticsData().customSemanticsActionIds!.map(CustomSemanticsAction.getAction).firstWhere((a) => a!.label == '移到最前')!;
    tester.semantics.performAction(find.semantics.byPredicate((n) => n.id == node.id), SemanticsAction.customAction, args: CustomSemanticsAction.getIdentifier(action));
    await tester.pumpAndSettle();
    expect(items, ['丙', '甲', '乙']);
    handle.dispose();
  });
}
