import 'dart:math' as math;

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('入口的按压高光不会延续到页面返回', (tester) async {
    final nav = GlobalKey<NavigatorState>();
    var openPage = true;
    final entry = GestureDetector(
      onTap: () {
        if (openPage) nav.currentState!.push(CoPageRoute<void>(builder: (_) => const SizedBox.expand()));
      },
      child: const CoPressMask(shape: RoundedRectangleBorder(), child: Text('打开')),
    );
    await tester.pumpWidget(WidgetsApp(
      navigatorKey: nav, color: const Color(0xff000000),
      pageRouteBuilder: <T>(settings, builder) => CoPageRoute<T>(settings: settings, builder: builder),
      home: Center(child: entry),
    ));
    double maskAlpha() {
      final mask = find.descendant(of: find.byType(CoPressMask), matching: find.byType(DecoratedBox));
      return (tester.widget<DecoratedBox>(mask).decoration as ShapeDecoration).color!.a;
    }
    await tester.tap(find.text('打开'));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 120));
    nav.currentState!.pop();
    await tester.pump();
    expect(maskAlpha(), 0);
    await tester.pump(const Duration(milliseconds: 32));
    expect(maskAlpha(), 0);
    await tester.pumpAndSettle();
    openPage = false;
    await tester.tap(find.text('打开'));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 80));
    expect(maskAlpha(), greaterThan(0));
  });

  testWidgets('点按打开采用系统滑动弹簧，中途返回从当前显示位置继续', (tester) async {
    final nav = GlobalKey<NavigatorState>();
    await tester.pumpWidget(WidgetsApp(
      color: const Color(0xff000000), navigatorKey: nav,
      pageRouteBuilder: <T>(settings, builder) => CoPageRoute<T>(settings: settings, builder: builder),
      home: const SizedBox.expand(),
    ));
    const key = ValueKey('新页面');
    nav.currentState!.push(CoPageRoute<void>(builder: (_) => const SizedBox.expand(key: key)));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 100));
    final page = find.byKey(key);
    final width = tester.getSize(page).width;
    final wt = math.sqrt(CoTokens.pageTransition.slideStiffness) * 0.1;
    final left = tester.getTopLeft(page).dx;
    expect(left, closeTo(width * (1 + wt) * math.exp(-wt), 1));
    nav.currentState!.pop();
    await tester.pump();
    expect(tester.getTopLeft(page).dx, closeTo(left, 1));
    await tester.pumpAndSettle();
    expect(page, findsNothing);
  });

  testWidgets('页面移动途中可以接住，松手后立刻能侧滑下一页', (tester) async {
    final nav = GlobalKey<NavigatorState>();
    await tester.pumpWidget(WidgetsApp(
      color: const Color(0xff000000), navigatorKey: nav,
      pageRouteBuilder: <T>(settings, builder) => CoPageRoute<T>(settings: settings, builder: builder),
      home: const SizedBox.expand(key: ValueKey('首页')),
    ));
    final home = find.byKey(const ValueKey('首页'));
    Finder page(String name) => find.byKey(ValueKey(name));
    void open(String name) => nav.currentState!.push(CoPageRoute<void>(builder: (_) => SizedBox.expand(key: ValueKey(name))));
    final width = tester.getSize(home).width;
    Future<void> gesture(String method, [double? x]) async {
      final data = x == null ? null : {'progress': x / width, 'swipeEdge': 0, 'touchOffset': [x * tester.view.devicePixelRatio, 120.0]};
      await tester.binding.defaultBinaryMessenger.handlePlatformMessage(
        'flutter/backgesture', const StandardMethodCodec().encodeMethodCall(MethodCall(method, data)), (_) {},
      );
    }
    double left(Finder finder) => tester.getTopLeft(finder).dx;

    open('甲');
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 100));
    final caught = left(page('甲'));
    final behind = left(home);
    expect(caught, greaterThan(width * 0.2));
    await gesture('startBackGesture', 5);
    await tester.pump();
    expect(left(page('甲')), closeTo(caught, 1));
    expect(left(home), closeTo(behind, 1));
    await gesture('updateBackGestureProgress', 45);
    await tester.pumpAndSettle();
    expect(left(page('甲')), closeTo(caught + 40, 1));
    await gesture('cancelBackGesture');
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 60));
    final returning = left(page('甲'));
    expect(returning, inExclusiveRange(1, caught + 40));
    await gesture('startBackGesture', 5);
    await tester.pump();
    expect(left(page('甲')), closeTo(returning, 1));
    await gesture('cancelBackGesture');
    await tester.pumpAndSettle();
    expect(left(page('甲')), 0);

    open('乙');
    await tester.pumpAndSettle();
    await gesture('startBackGesture', 5);
    await gesture('updateBackGestureProgress', width * 0.3);
    await tester.pumpAndSettle();
    await gesture('commitBackGesture');
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 32));
    final leaving = left(page('乙'));
    expect(leaving, lessThan(width));
    await gesture('startBackGesture', 5);
    await gesture('updateBackGestureProgress', width * 0.2);
    await tester.pump(const Duration(milliseconds: 32));
    expect(left(page('乙')), greaterThan(leaving));
    await gesture('commitBackGesture');
    await tester.pumpAndSettle();
    expect(page('甲'), findsNothing);
    expect(page('乙'), findsNothing);
    expect(left(home), 0);
    expect(nav.currentState!.canPop(), isFalse);
  });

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
    Future<void> open() async {
      nav.currentState!.push(CoPageRoute<void>(builder: (_) => const SizedBox.expand(key: ValueKey('详情'))));
      await tester.pumpAndSettle();
    }
    await open();
    final width = tester.getSize(detail).width;
    Future<void> gesture(String method, [double? progress]) async {
      final data = progress == null ? null : {'progress': progress, 'swipeEdge': 0, 'touchOffset': [width * tester.view.devicePixelRatio * progress, 120.0]};
      await tester.binding.defaultBinaryMessenger.handlePlatformMessage(
        'flutter/backgesture', const StandardMethodCodec().encodeMethodCall(MethodCall(method, data)), (_) {},
      );
      await tester.pump();
    }

    for (final commit in [false, true]) {
      await gesture('startBackGesture', 0);
      for (final progress in [0.25, 0.6, 0.4]) {
        await gesture('updateBackGestureProgress', progress);
        await tester.pumpAndSettle();
        expect(tester.getTopLeft(detail).dx, closeTo(width * progress, 0.01));
        expect(tester.getTopLeft(home).dx, closeTo(-width * (1 - progress) * CoTokens.pageTransition.predictive.parallax, 0.01));
      }
      await gesture(commit ? 'commitBackGesture' : 'cancelBackGesture');
      expect(tester.getTopLeft(detail).dx, closeTo(width * 0.4, 0.01));
      await tester.pumpAndSettle();
      expect(tester.getTopLeft(commit ? home : detail).dx, 0);
      expect(nav.currentState!.canPop(), !commit);
    }

    Future<double> firstReleaseFrame(Duration interval) async {
      await open();
      await gesture('startBackGesture', 0);
      for (final progress in [0.1, 0.2, 0.3, 0.4]) {
        await tester.pump(interval);
        await gesture('updateBackGestureProgress', progress);
      }
      final before = tester.getTopLeft(detail).dx;
      await gesture('commitBackGesture');
      expect(tester.getTopLeft(detail).dx, closeTo(before, 0.01));
      await tester.pump(const Duration(milliseconds: 16));
      final distance = tester.getTopLeft(detail).dx - before;
      await tester.pumpAndSettle();
      expect(nav.currentState!.canPop(), isFalse);
      return distance;
    }
    final slow = await firstReleaseFrame(const Duration(milliseconds: 32));
    final fast = await firstReleaseFrame(const Duration(milliseconds: 8));
    expect(slow, greaterThan(0));
    expect(fast, greaterThan(slow));
  });
}
