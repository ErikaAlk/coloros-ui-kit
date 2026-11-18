import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('回复预览显示在输入行上方，取消后保留草稿', (tester) async {
    final controller = TextEditingController(text: '草稿');
    addTearDown(controller.dispose);
    var replying = true;
    final summary = '这是需要省略显示的长消息' * 5;
    await tester.pumpWidget(WidgetsApp(color: const Color(0xffffffff), builder: (context, _) =>
      Center(child: SizedBox(width: 320, child: StatefulBuilder(builder: (context, setState) =>
        CoChatComposer(controller: controller, onSend: () {}, reply: replying
            ? CoChatReply(sender: '对方', summary: summary, onCancel: () => setState(() => replying = false))
            : null))))));
    final quote = find.text(summary);
    expect(tester.widget<Text>(quote).overflow, TextOverflow.ellipsis);
    expect(tester.getBottomLeft(quote).dy, lessThan(tester.getTopLeft(find.byType(EditableText)).dy));
    await tester.tap(find.bySemanticsLabel('取消回复'));
    await tester.pump();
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
