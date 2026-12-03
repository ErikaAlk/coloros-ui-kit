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
}
