import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:coloros_ui_kit_example/main.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('照片网格点缩略图放大到全屏，点照片缩回，返回键先关照片再退页', (tester) async {
    tester.view.physicalSize = const Size(1080, 2376);
    tester.view.devicePixelRatio = 3;
    addTearDown(tester.view.reset);
    await tester.pumpWidget(const DemoApp());
    await tester.pumpAndSettle();
    await tester.tap(find.text('照片转场').first);
    await tester.pumpAndSettle();
    final grid = find.byType(GridView);
    final thumb = find.descendant(of: grid, matching: find.byType(ClipRRect)).first;
    final thumbRect = tester.getRect(thumb);
    await tester.tap(thumb);
    await tester.pump();
    expect(find.byType(CoPhotoTransition), findsOneWidget);
    await tester.pumpAndSettle();
    // 第一张是 16:10 浅色图：铺满 360dp 宽
    final photo = find.descendant(of: find.byType(CoPhotoTransition), matching: find.byType(DecoratedBox));
    expect(tester.getRect(photo).width, closeTo(360, 0.5));
    expect(tester.getRect(photo).height, closeTo(225, 0.5));
    await tester.tap(photo);
    await tester.pump(const Duration(milliseconds: 100));
    expect(find.byType(CoPhotoTransition), findsOneWidget);
    await tester.pumpAndSettle();
    expect(find.byType(CoPhotoTransition), findsNothing);
    expect(tester.getRect(thumb), thumbRect);

    // 返回键：照片打开时只关照片
    await tester.tap(thumb);
    await tester.pumpAndSettle();
    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    expect(find.byType(CoPhotoTransition), findsNothing);
    expect(find.byType(GridView), findsOneWidget);
  });
}
