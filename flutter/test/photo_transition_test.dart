import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  const container = Size(1000, 2000);
  const image = Size(400, 300); // 横图，fit 后 1000 × 750，上下居中
  const thumb = Rect.fromLTWH(100, 200, 200, 200);

  test('照片转场从 centerCrop 缩略图开始，结束于整图 fit', () {
    final start = coPhotoTransitionFrame(0, thumb, image, container, 24);
    expect(start.clip, thumb);
    expect(start.cornerRadius, 24);
    expect(start.image.height, closeTo(200, 0.01));
    expect(start.image.width, closeTo(266.67, 0.01));
    expect(start.image.center, thumb.center);
    final end = coPhotoTransitionFrame(1, thumb, image, container, 24);
    expect(end.image, const Rect.fromLTRB(0, 625, 1000, 1375));
    expect(end.clip, end.image);
    expect(end.cornerRadius, 0);
    final none = coPhotoTransitionFrame(0, null, image, container, 24);
    expect(none.clip, none.image);
  });

  test('相册多项式曲线首尾为 0 和 1、单调，t = 0.5 约 0.834', () {
    for (final c in [CoTokens.photoTransition.enterCurve.curve, CoTokens.photoTransition.exitCurve.curve]) {
      expect(c.transform(0), closeTo(0, 1e-6));
      expect(c.transform(1), closeTo(1, 1e-6));
      var last = 0.0;
      for (var i = 1; i <= 100; i++) {
        final v = c.transform(i / 100);
        expect(v, greaterThanOrEqualTo(last - 1e-6));
        last = v;
      }
    }
    expect(CoTokens.photoTransition.enterCurve.curve.transform(0.5), closeTo(0.834, 0.002));
  });

  testWidgets('打开 288ms 后到位，关闭 300ms 后移除并回调', (tester) async {
    final settled = <bool>[];
    Widget build(bool expanded) => Directionality(textDirection: TextDirection.ltr,
      child: CoPhotoTransition(expanded: expanded, sourceBounds: const Rect.fromLTWH(10, 10, 100, 100), imageSize: const Size(4, 3),
        onSettled: settled.add, child: const SizedBox(key: Key('photo'))));
    await tester.pumpWidget(build(true));
    await tester.pump(const Duration(milliseconds: 150));
    final mid = tester.getRect(find.byKey(const Key('photo')));
    await tester.pumpAndSettle();
    final end = tester.getRect(find.byKey(const Key('photo')));
    expect(end.width, 800); // 测试视图 800 × 600，4:3 正好铺满
    expect(mid.width, lessThan(end.width));
    expect(settled, [true]);
    await tester.pumpWidget(build(false));
    await tester.pump(const Duration(milliseconds: 100));
    expect(find.byKey(const Key('photo')), findsOneWidget);
    await tester.pumpAndSettle();
    expect(find.byKey(const Key('photo')), findsNothing);
    expect(settled, [true, false]);
  });
}
