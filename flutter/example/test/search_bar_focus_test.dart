import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('编辑中禁用后释放焦点，保留搜索词并允许重新启用', (tester) async {
    final controller = TextEditingController(text: '相册');
    final enabled = ValueNotifier(true);
    final changes = <bool>[];
    addTearDown(controller.dispose);
    addTearDown(enabled.dispose);
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) =>
      ValueListenableBuilder<bool>(valueListenable: enabled, builder: (_, value, _) =>
        CoSearchBar(controller: controller, enabled: value, onEditingChange: changes.add))));
    final focus = tester.widget<EditableText>(find.byType(EditableText)).focusNode;
    await tester.tap(find.byType(CoSearchIcon));
    await tester.pumpAndSettle();
    expect(focus.hasFocus, isTrue);
    enabled.value = false;
    await tester.pumpAndSettle();
    expect(focus.hasFocus, isFalse);
    focus.requestFocus();
    await tester.pumpAndSettle();
    expect(focus.hasFocus, isFalse);
    expect(controller.text, '相册');
    enabled.value = true;
    await tester.pumpAndSettle();
    expect(focus.hasFocus, isFalse);
    await tester.tap(find.byType(CoSearchIcon));
    await tester.pumpAndSettle();
    expect(changes, [true, false, true]);
  });

  testWidgets('点空白处返回常态，重新编辑后可以取消', (tester) async {
    final controller = TextEditingController(text: '相册');
    addTearDown(controller.dispose);
    final changes = <bool>[];
    await tester.pumpWidget(WidgetsApp(color: const Color(0xff000000), builder: (_, _) =>
      Column(children: [
        CoSearchBar(controller: controller, onEditingChange: changes.add),
        const Expanded(child: ColoredBox(key: ValueKey('blank'), color: Color(0xffffffff), child: SizedBox.expand())),
      ])));
    await tester.tap(find.byType(CoSearchIcon));
    await tester.pumpAndSettle();
    expect(changes, [true]);
    await tester.tap(find.byKey(const ValueKey('blank')));
    await tester.pumpAndSettle();
    expect(changes, [true, false]);
    expect(controller.text, '相册');
    await tester.tap(find.byType(CoSearchIcon));
    await tester.pumpAndSettle();
    await tester.tap(find.text('取消'));
    await tester.pumpAndSettle();
    expect(changes, [true, false, true, false]);
    expect(controller.text, isEmpty);
  });
}
