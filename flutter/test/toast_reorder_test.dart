import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/gestures.dart';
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

  testWidgets('被挤出前三条的提示不计时，补位后仍能点它的操作', (tester) async {
    final toasts = CoToastController();
    var undone = false;
    await tester.pumpWidget(_app(CoToastHost(controller: toasts, child: const SizedBox.expand())));
    toasts.show('已归档 3 篇笔记', action: CoToastAction('撤销', () => undone = true));
    final sticky = [for (var i = 1; i <= 3; i++) toasts.show('第$i条通知', sticky: true)];
    await tester.pump();
    await tester.pump(CoTokens.toast.durationAction + const Duration(seconds: 2));
    expect(find.text('已归档 3 篇笔记'), findsOneWidget);
    sticky.forEach(toasts.dismiss);
    await tester.pumpAndSettle();
    await tester.tap(find.text('撤销'));
    await tester.pumpAndSettle();
    expect(undone, isTrue);
    await tester.pump(const Duration(seconds: 5));
    await tester.pumpAndSettle();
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

  /// 可以滚动的长列表，系统触摸 slop 取安卓真机的 8：列表滚动比默认 slop 18 的拖动手势先越过阈值。
  Future<ScrollController> scrollableList(WidgetTester tester, List<String> Function() items, ValueChanged<List<String>> onReorder) async {
    final controller = ScrollController();
    addTearDown(controller.dispose);
    await tester.pumpWidget(MediaQuery(
      data: const MediaQueryData(size: Size(390, 844), gestureSettings: DeviceGestureSettings(touchSlop: 8)),
      child: Directionality(
        textDirection: TextDirection.ltr,
        child: CoTheme.system(
          child: StatefulBuilder(
            builder: (context, setState) => CoReorderableList<String>(
              items: items(),
              itemKey: (s) => s,
              label: (s) => s,
              controller: controller,
              onReorder: (v) => setState(() => onReorder(v)),
              itemBuilder: (context, item, reorder) => SizedBox(
                height: 56,
                child: Row(children: [Expanded(child: Text(item)), reorder.handle(SizedBox.square(dimension: 48, key: ValueKey('手柄$item')))]),
              ),
            ),
          ),
        ),
      ),
    ));
    return controller;
  }

  testWidgets('可以滚动的列表里触摸拖动手柄，松手后提交排序', (tester) async {
    final rest = [for (var i = 5; i <= 20; i++) '第$i项'];
    var items = ['甲', '乙', '丙', '丁', ...rest];
    final controller = await scrollableList(tester, () => items, (v) => items = v);
    final gesture = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄甲'))));
    // 每次移动 4：先越过列表滚动的 slop 8；共 104，越过乙的中线、不到丙的中线
    for (var i = 0; i < 26; i++) {
      await gesture.moveBy(const Offset(0, 4));
      await tester.pump(const Duration(milliseconds: 16));
    }
    await gesture.up();
    await tester.pumpAndSettle();
    expect(items, ['乙', '甲', '丙', '丁', ...rest]);
    expect(controller.offset, 0);
  });

  /// 第一根手指拖着首行越过乙的中线、不松手，[second] 用第二根手指操作别的行；之后第一根手指继续拖过丙的中线再松手。
  Future<void> secondFingerDuringDrag(WidgetTester tester, Future<void> Function() second) async {
    final rest = [for (var i = 5; i <= 20; i++) '第$i项'];
    var items = ['甲', '乙', '丙', '丁', ...rest];
    final commits = <List<String>>[];
    await scrollableList(tester, () => items, (v) {
      commits.add(v);
      items = v;
    });
    final primary = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄甲'))), pointer: 1);
    await primary.moveBy(const Offset(0, 83));
    await tester.pumpAndSettle();
    await second();
    await tester.pumpAndSettle();
    expect(commits, isEmpty, reason: '第一根手指还按着，不能提交');
    await primary.moveBy(const Offset(0, 54));
    await tester.pumpAndSettle();
    await primary.up();
    await tester.pumpAndSettle();
    expect(commits, [
      ['乙', '丙', '甲', '丁', ...rest]
    ]);
  }

  testWidgets('拖动中第二根手指轻点别的手柄，不影响第一根手指的拖动', (tester) async {
    await secondFingerDuringDrag(tester, () async {
      final tap = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄第5项'))), pointer: 2);
      await tester.pump();
      await tap.up();
    });
  });

  testWidgets('拖动中第二根手指拖动别的手柄或长按别的行，不影响第一根手指的拖动', (tester) async {
    await secondFingerDuringDrag(tester, () async {
      final grip = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄第5项'))), pointer: 2);
      for (var i = 0; i < 6; i++) {
        await grip.moveBy(const Offset(0, -10));
        await tester.pump(const Duration(milliseconds: 16));
      }
      await grip.up();
      final press = await tester.startGesture(tester.getCenter(find.text('第6项')), pointer: 3);
      await tester.pump(CoTokens.drag.longPress + const Duration(milliseconds: 100));
      await press.moveBy(const Offset(0, -20));
      await tester.pump(const Duration(milliseconds: 16));
      await press.up();
    });
  });

  testWidgets('两根手指按在同一手柄上，起拖的手指先松开：立即放下，另一根手指之后的移动不拖动也不滚动', (tester) async {
    final rest = [for (var i = 5; i <= 20; i++) '第$i项'];
    var items = ['甲', '乙', '丙', '丁', ...rest];
    final commits = <List<String>>[];
    final controller = await scrollableList(tester, () => items, (v) {
      commits.add(v);
      items = v;
    });
    final start = tester.getCenter(find.byKey(const ValueKey('手柄甲')));
    final primary = await tester.startGesture(start, pointer: 1);
    await tester.pump();
    final other = await tester.startGesture(start + const Offset(-8, 0), pointer: 2);
    await tester.pump();
    await primary.moveBy(const Offset(0, 83));
    await tester.pumpAndSettle();
    await primary.up();
    await tester.pumpAndSettle();
    expect(commits, [
      ['乙', '甲', '丙', '丁', ...rest]
    ]);
    for (var i = 0; i < 8; i++) {
      await other.moveBy(const Offset(0, -10));
      await tester.pump(const Duration(milliseconds: 16));
    }
    await other.up();
    await tester.pumpAndSettle();
    expect(commits, hasLength(1));
    expect(controller.offset, 0);
  });

  /// 起拖的手指拖着甲越过乙的中线，另一根手指按在第5项的行身上，然后起拖的手指松开；返回仍按着的那根手指。
  Future<(ScrollController, List<List<String>>, TestGesture)> restingFingerOnRow(WidgetTester tester) async {
    final rest = [for (var i = 5; i <= 20; i++) '第$i项'];
    var items = ['甲', '乙', '丙', '丁', ...rest];
    final commits = <List<String>>[];
    final controller = await scrollableList(tester, () => items, (v) {
      commits.add(v);
      items = v;
    });
    final primary = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄甲'))), pointer: 1);
    await primary.moveBy(const Offset(0, 83));
    await tester.pumpAndSettle();
    final other = await tester.startGesture(tester.getCenter(find.text('第5项')), pointer: 2);
    await tester.pump();
    await primary.up();
    await tester.pump(const Duration(milliseconds: 32));
    return (controller, commits, other);
  }

  testWidgets('拖动中按在别的行上的手指，起拖的手指松开后移动也不滚动列表', (tester) async {
    final (controller, commits, other) = await restingFingerOnRow(tester);
    await other.moveBy(const Offset(0, -85));
    await tester.pump(const Duration(milliseconds: 16));
    await other.moveBy(const Offset(0, -45));
    await tester.pump(const Duration(milliseconds: 16));
    await other.up();
    await tester.pumpAndSettle();
    expect(commits, [
      ['乙', '甲', '丙', '丁', ...[for (var i = 5; i <= 20; i++) '第$i项']]
    ]);
    expect(controller.offset, 0);
  });

  testWidgets('拖动放下后新按下的手指照常滚动列表', (tester) async {
    final (controller, commits, other) = await restingFingerOnRow(tester);
    await other.up();
    await tester.pumpAndSettle();
    await tester.drag(find.text('第6项'), const Offset(0, -200));
    await tester.pumpAndSettle();
    expect(commits, hasLength(1));
    expect(controller.offset, greaterThan(100));
  });

  testWidgets('两根手指按在同一手柄上，另一根先松开：起拖的手指照常拖动，松开时提交一次', (tester) async {
    final rest = [for (var i = 5; i <= 20; i++) '第$i项'];
    var items = ['甲', '乙', '丙', '丁', ...rest];
    final commits = <List<String>>[];
    await scrollableList(tester, () => items, (v) {
      commits.add(v);
      items = v;
    });
    final start = tester.getCenter(find.byKey(const ValueKey('手柄甲')));
    final primary = await tester.startGesture(start, pointer: 1);
    await tester.pump();
    final other = await tester.startGesture(start + const Offset(-8, 0), pointer: 2);
    await tester.pump();
    await primary.moveBy(const Offset(0, 83));
    await tester.pumpAndSettle();
    await other.up();
    await tester.pumpAndSettle();
    await primary.moveBy(const Offset(0, 54));
    await tester.pumpAndSettle();
    expect(commits, isEmpty);
    await primary.up();
    await tester.pumpAndSettle();
    expect(commits, [
      ['乙', '丙', '甲', '丁', ...rest]
    ]);
  });

  testWidgets('可以滚动的列表里从手柄以外拖动仍然滚动列表', (tester) async {
    final rest = [for (var i = 5; i <= 20; i++) '第$i项'];
    var items = ['甲', '乙', '丙', '丁', ...rest];
    final controller = await scrollableList(tester, () => items, (v) => items = v);
    await tester.drag(find.text('丙'), const Offset(0, -200));
    await tester.pumpAndSettle();
    expect(controller.offset, greaterThan(100));
    expect(items, ['甲', '乙', '丙', '丁', ...rest]);
  });

  for (final change in [
    ['甲', '丙'],
    ['丙', '乙', '甲'],
  ]) {
    testWidgets('拖动中宿主把列表改成 $change：放弃拖动，不写回旧快照', (tester) async {
      var items = ['甲', '乙', '丙'];
      final written = <List<String>>[];
      await tester.pumpWidget(list(items, (v) => written.add(v)));
      final gesture = await tester.startGesture(tester.getCenter(find.byKey(const ValueKey('手柄甲'))));
      for (var i = 0; i < 12; i++) {
        await gesture.moveBy(const Offset(0, 10));
        await tester.pump(const Duration(milliseconds: 16));
      }
      items = change;
      await tester.pumpWidget(list(items, (v) => written.add(v)));
      for (var i = 0; i < 4; i++) {
        await gesture.moveBy(const Offset(0, 10));
        await tester.pump(const Duration(milliseconds: 16));
      }
      await gesture.up();
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull);
      expect(written, isEmpty);
      expect(find.text('乙'), change.contains('乙') ? findsOneWidget : findsNothing);
    });
  }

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
    // 焦点跟着手柄到新位置，可以接着移动
    await tester.pumpWidget(list(items, (v) => items = v));
    expect(Focus.of(tester.element(find.byKey(const ValueKey('手柄甲')))).hasPrimaryFocus, isTrue);
    await tester.sendKeyEvent(LogicalKeyboardKey.space);
    await tester.pump();
    await tester.sendKeyEvent(LogicalKeyboardKey.arrowDown);
    await tester.pumpAndSettle();
    await tester.sendKeyEvent(LogicalKeyboardKey.space);
    await tester.pumpAndSettle();
    expect(items, ['乙', '丙', '甲']);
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
