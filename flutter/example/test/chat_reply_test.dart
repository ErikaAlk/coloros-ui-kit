import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('回复预览显示在输入行上方，取消后保留草稿', (tester) async {
    final controller = TextEditingController(text: '草稿');
    addTearDown(controller.dispose);
    String? sender;
    late StateSetter update;
    final summary = '这是需要省略显示的长消息' * 5;
    await tester.pumpWidget(WidgetsApp(color: const Color(0xffffffff), builder: (context, _) =>
      Align(alignment: Alignment.bottomCenter, child: SizedBox(width: 320, child: StatefulBuilder(builder: (context, setState) {
        update = setState;
        return CoChatComposer(controller: controller, onSend: () {}, reply: sender == null ? null
            : CoChatReply(sender: sender!, summary: summary, onCancel: () => setState(() => sender = null)));
      })))));
    await tester.pumpAndSettle();
    final composer = find.byType(CoChatComposer);
    double height() => tester.getSize(composer).height;
    final closed = height();
    final inputY = tester.getBottomLeft(find.byType(EditableText)).dy;
    update(() => sender = '对方');
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 64));
    final opening = height();
    await tester.pumpAndSettle();
    final expanded = height();
    expect(opening, greaterThan(closed));
    expect(opening, lessThan(expanded));
    update(() => sender = '自己');
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 64));
    expect(find.text('回复给 对方'), findsOneWidget);
    expect(find.text('回复给 自己'), findsOneWidget);
    expect(height(), expanded);
    await tester.pumpAndSettle();
    final quote = find.text(summary);
    expect(tester.widget<Text>(quote).overflow, TextOverflow.ellipsis);
    expect(tester.getBottomLeft(quote).dy, lessThan(tester.getTopLeft(find.byType(EditableText)).dy));
    await tester.tap(find.bySemanticsLabel('取消回复'));
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 64));
    expect(height(), greaterThan(closed));
    expect(height(), lessThan(expanded));
    expect(tester.getBottomLeft(find.byType(EditableText)).dy, inputY);
    await tester.pumpAndSettle();
    expect(height(), closed);
    expect(quote, findsNothing);
    expect(controller.text, '草稿');
  });

  testWidgets('只有向内滑动并松手才触发回复', (tester) async {
    final replies = <String>[];
    await tester.pumpWidget(Directionality(textDirection: TextDirection.ltr, child: Column(children: [
      for (final mine in [false, true])
        CoChatBubble(text: mine ? '自己' : '对方', mine: mine, onReply: () => replies.add(mine ? '自己' : '对方')),
    ])));
    for (final name in ['对方', '自己']) {
      final inward = Offset(name == '对方' ? 180 : -180, 0);
      final bubble = find.text(name);
      await tester.drag(bubble, -inward);
      await tester.pumpAndSettle();
      final gesture = await tester.startGesture(tester.getCenter(bubble));
      await gesture.moveBy(inward / 2);
      await gesture.moveBy(inward / 2);
      await gesture.cancel();
      await tester.pumpAndSettle();
      expect(replies, isNot(contains(name)));
      await tester.drag(bubble, inward);
      await tester.pumpAndSettle();
      expect(replies.last, name);
    }
    expect(replies, ['对方', '自己']);
  });
}
