import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('返回预览跟随进度，取消保留详情页，完成后回到首页', (tester) async {
    final nav = GlobalKey<NavigatorState>();
    await tester.pumpWidget(WidgetsApp(
      color: const Color(0xff000000),
      navigatorKey: nav,
      pageRouteBuilder: <T>(settings, builder) => CoPageRoute<T>(settings: settings, builder: builder),
      home: const SizedBox.expand(key: ValueKey('首页')),
    ));
    final detail = find.byKey(const ValueKey('详情'));
    final home = find.byKey(const ValueKey('首页'));
    nav.currentState!.push(CoPageRoute<void>(builder: (_) => const SizedBox.expand(key: ValueKey('详情'))));
    await tester.pumpAndSettle();
    final width = tester.getSize(detail).width;
    Future<void> gesture(String method, [double? progress]) async {
      final data = progress == null ? null : {'progress': progress, 'swipeEdge': 0, 'touchOffset': [0.0, 120.0]};
      await tester.binding.defaultBinaryMessenger.handlePlatformMessage(
        'flutter/backgesture', const StandardMethodCodec().encodeMethodCall(MethodCall(method, data)), (_) {},
      );
      await tester.pump();
    }

    for (final commit in [false, true]) {
      await gesture('startBackGesture', 0);
      for (final progress in [0.25, 0.6, 0.4]) {
        await gesture('updateBackGestureProgress', progress);
        expect(tester.getTopLeft(detail).dx, closeTo(width * progress, 0.01));
        expect(tester.getTopLeft(home).dx, closeTo(width * (1 - progress) * CoTokens.pageTransition.exitTo, 0.01));
      }
      await gesture(commit ? 'commitBackGesture' : 'cancelBackGesture');
      await tester.pumpAndSettle();
      expect(tester.getTopLeft(commit ? home : detail).dx, 0);
      expect(nav.currentState!.canPop(), !commit);
    }
  });
}
