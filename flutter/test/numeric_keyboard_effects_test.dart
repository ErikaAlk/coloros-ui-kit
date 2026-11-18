import 'dart:ui' as ui;

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

Widget host(Widget child) => Directionality(textDirection: TextDirection.ltr,
  child: MediaQuery(data: const MediaQueryData(size: Size(400, 400)), child: CoTheme(dark: true,
    child: ColoredBox(color: const Color(0xFF000000), child: Center(child: child)))));

void main() {
  tearDown(() => CoMotion.debugReduced = null);

  testWidgets('径向光照亮当前键与相邻数字，键间空白保持原样', (tester) async {
    var calls = 0;
    final boundary = GlobalKey();
    await tester.pumpWidget(RepaintBoundary(key: boundary, child: host(CoNumericKeyboard(lightEffect: true, onDigit: (_) => calls++))));
    await tester.pumpAndSettle();
    Future<List<int>> pixels() async => (await tester.runAsync(() async {
      final render = boundary.currentContext!.findRenderObject() as RenderRepaintBoundary;
      final image = await render.toImage(pixelRatio: 1);
      final data = (await image.toByteData(format: ui.ImageByteFormat.rawRgba))!;
      final first = tester.getCenter(find.text('1')) + Offset(0, CoTokens.numericKeyboard.numberOffsetY);
      final second = tester.getCenter(find.text('2')) + Offset(0, CoTokens.numericKeyboard.numberOffsetY);
      final radius = CoTokens.numericKeyboard.keySize / 2;
      int red(Offset point) => data.getUint8((point.dy.round() * image.width + point.dx.round()) * 4);
      final result = [red(first + Offset(0, -radius + 4)), red(second + Offset(-radius + 4, 0)), red((first + second) / 2)];
      image.dispose();
      return result;
    }))!;
    final before = await pixels();
    final gesture = await tester.startGesture(tester.getCenter(find.text('1')));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 160));
    final pressed = await pixels();
    expect(pressed[0], greaterThan(before[0]));
    expect(pressed[1], greaterThan(before[1]));
    expect(pressed[2], before[2]);
    expect(calls, 0);
    await gesture.up();
    await tester.pumpAndSettle();
    expect(calls, 1);
    expect(await pixels(), before);
    expect(tester.takeException(), isNull);
  });

  testWidgets('按住时禁用清除光效并阻止本次输入，重新启用后可点击', (tester) async {
    var enabled = true, calls = 0;
    late StateSetter update;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoNumericKeyboard(lightEffect: true, enabled: enabled, onDigit: (_) => calls++);
    })));
    final gesture = await tester.startGesture(tester.getCenter(find.text('1')));
    await tester.pump(const Duration(milliseconds: 100));
    update(() => enabled = false);
    await tester.pump();
    await gesture.up();
    await tester.pumpAndSettle();
    expect(calls, 0);
    update(() => enabled = true);
    await tester.pump();
    await tester.tap(find.text('1'));
    await tester.pumpAndSettle();
    expect(calls, 1);
    expect(tester.takeException(), isNull);
  });

  testWidgets('逐键入场按时序显示，未显示完成的数字不能输入', (tester) async {
    var calls = 0;
    await tester.pumpWidget(host(CoNumericKeyboard(animateEntry: true, onDigit: (_) => calls++)));
    Opacity opacity(String text) => tester.widget<Opacity>(find.ancestor(of: find.text(text), matching: find.byType(Opacity)).first);
    expect(opacity('1').opacity, 0);
    await tester.pump(const Duration(milliseconds: 250));
    expect(opacity('1').opacity, greaterThan(opacity('9').opacity));
    await tester.tap(find.text('1'), warnIfMissed: false);
    await tester.pump();
    expect(calls, 0);
    await tester.pumpAndSettle();
    expect(opacity('0').opacity, 1);
    await tester.tap(find.text('0'));
    await tester.pumpAndSettle();
    expect(calls, 1);
  });

  testWidgets('减少动态时入场立即到达终态，光效正常响应按下与释放', (tester) async {
    CoMotion.debugReduced = true;
    var calls = 0;
    await tester.pumpWidget(host(CoNumericKeyboard(animateEntry: true, lightEffect: true, onDigit: (_) => calls++)));
    final opacity = tester.widget<Opacity>(find.ancestor(of: find.text('0'), matching: find.byType(Opacity)).first);
    expect(opacity.opacity, 1);
    await tester.tap(find.text('0'));
    await tester.pumpAndSettle();
    expect(calls, 1);
    expect(tester.takeException(), isNull);
  });
}
