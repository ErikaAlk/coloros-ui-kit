import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';
import '../lib/main.dart';

Widget host(Widget child) => CoTheme.system(child: Directionality(textDirection: TextDirection.ltr,
  child: MediaQuery(data: const MediaQueryData(), child: child)));

void main() {
  testWidgets('侧边窗格在大屏推开内容，中屏遮罩接收关闭', (tester) async {
    tester.view.physicalSize = const Size(1000, 1000);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    var open = true;
    late StateSetter update;
    Widget page(bool overlay) => host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return CoSidePane(open: open, overlay: overlay, onOpenChange: (value) => setState(() => open = value),
        pane: const ColoredBox(key: ValueKey('pane'), color: Color(0xFFFFFFFF)),
        content: (_, inset) => const SizedBox.expand(key: ValueKey('content')));
    }));
    await tester.pumpWidget(page(false));
    expect(tester.getTopLeft(find.byKey(const ValueKey('content'))).dx, CoTokens.adaptive.sidePaneWidth);
    update(() => open = false);
    await tester.pumpAndSettle();
    expect(find.byKey(const ValueKey('pane')), findsNothing);
    expect(tester.getTopLeft(find.byKey(const ValueKey('content'))).dx, 0);
    open = true;
    await tester.pumpWidget(page(true));
    await tester.pumpAndSettle();
    expect(tester.getTopLeft(find.byKey(const ValueKey('content'))).dx, 0);
    await tester.tapAt(const Offset(700, 500));
    await tester.pumpAndSettle();
    expect(open, isFalse);
  });

  testWidgets('工具栏预备阶段保留旧项，弹簧结束后移除并支持中断', (tester) async {
    var labels = ['复制', '分享'];
    late StateSetter update;
    await tester.pumpWidget(host(StatefulBuilder(builder: (context, setState) {
      update = setState;
      return Align(alignment: Alignment.bottomCenter, child: CoFloatingToolbar(groups: [
        [for (final label in labels) CoToolbarAction(label: label, onTap: () {})],
      ]));
    })));
    await tester.pumpAndSettle();
    update(() => labels = ['复制']);
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 100));
    expect(find.text('分享'), findsOneWidget);
    await tester.pump(const Duration(milliseconds: 150));
    update(() => labels = ['复制', '收藏']);
    await tester.pumpAndSettle();
    expect(find.text('分享'), findsNothing);
    expect(find.text('收藏'), findsOneWidget);
    expect(tester.takeException(), isNull);
  });

  testWidgets('示例入口进入会话并发送消息、选择回复和取消回复', (tester) async {
    // 会话页底部有一直在动的输入提示，不能 pumpAndSettle：按时间推进
    Future<void> settle() async {
      for (var i = 0; i < 20; i++) {
        await tester.pump(const Duration(milliseconds: 50));
      }
    }
    await tester.pumpWidget(const DemoApp());
    await tester.pumpAndSettle();
    await tester.ensureVisible(find.text('私信'));
    await tester.tap(find.ancestor(of: find.text('私信'), matching: find.byType(CoListItem)));
    await tester.pumpAndSettle();
    await tester.tap(find.byType(CoConversationRow).first);
    await settle();
    await tester.enterText(find.byType(EditableText), '明天见');
    await settle();
    await tester.tap(find.bySemanticsLabel('发送'));
    await settle();
    expect(find.text('明天见'), findsOneWidget);
    expect(tester.widget<EditableText>(find.byType(EditableText)).controller.text, isEmpty);
    await tester.longPress(find.text('明天见'));
    await settle();
    await tester.tap(find.text('回复'));
    await settle();
    expect(find.text('回复给 自己'), findsOneWidget);
    await tester.tap(find.bySemanticsLabel('取消回复'));
    await settle();
    expect(find.text('回复给 自己'), findsNothing);
    expect(tester.takeException(), isNull);
  });
}
