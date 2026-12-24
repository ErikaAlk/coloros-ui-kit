import 'dart:ui' show Tristate;

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:coloros_ui_kit_example/main.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('tablet home scrolls from both content gutters and keeps sidebar gestures separate', (tester) async {
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = const Size(1292, 914);
    addTearDown(tester.view.reset);
    await tester.pumpWidget(const DemoApp());
    await tester.pumpAndSettle();

    final controller = tester.widget<ListView>(find.byType(ListView).first).controller!;
    await tester.dragFrom(const Offset(100, 650), const Offset(0, -180));
    await tester.pumpAndSettle();
    expect(controller.offset, 0);

    for (final x in [248.0, 1268.0]) {
      await tester.dragFrom(Offset(x, 650), const Offset(0, -180));
      await tester.pumpAndSettle();
      expect(controller.offset, greaterThan(0), reason: 'swipe starting at x=$x');
      controller.jumpTo(0);
      await tester.pumpAndSettle();
    }
  });

  testWidgets('tablet sidebar can collapse and expand without resetting navigation or scroll', (tester) async {
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = const Size(1292, 914);
    addTearDown(tester.view.reset);
    await tester.pumpWidget(const DemoApp());
    await tester.pumpAndSettle();

    final sidebar = find.byType(CoNavigationSidebar);
    final favorites = find.descendant(of: sidebar, matching: find.bySemanticsLabel('收藏'));
    await tester.tap(favorites);
    await tester.pumpAndSettle();
    final list = find.byType(ListView).first;
    final controller = tester.widget<ListView>(list).controller!;
    controller.jumpTo(120);
    await tester.pumpAndSettle();
    expect(tester.getSize(sidebar).width, 224);

    await tester.tap(find.bySemanticsLabel('折叠侧栏'));
    await tester.pumpAndSettle();
    expect(tester.getSize(sidebar).width, 72);
    expect(controller.offset, 120);
    expect(tester.getSemantics(favorites).flagsCollection.isSelected, Tristate.isTrue);

    tester.view.physicalSize = const Size(760, 914);
    await tester.pumpAndSettle();
    expect(find.byType(CoNavigationRail), findsOneWidget);
    expect(find.bySemanticsLabel('展开侧栏'), findsNothing);

    tester.view.physicalSize = const Size(914, 1292);
    // The taller viewport brings the demo's looping loading animation into view.
    await tester.pump();
    expect(tester.getSize(sidebar).width, 72);
    await tester.tap(find.bySemanticsLabel('展开侧栏'));
    await tester.pump();
    expect(tester.getSize(sidebar).width, 224);
    expect(controller.offset, 120);
  });
}
