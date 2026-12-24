import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

// spec 05 §10：聚焦的输入框连同下方错误说明一起留在滚动容器可见区。
// 2026-12-02 OPD2413 上键盘升起后“至少 4 位”藏在键盘后面：EditableText 只滚光标所在行加 20px。
void main() {
  testWidgets('输入框默认使用 10sp，启用增强可读性后切换为 12sp', (tester) async {
    final controller = TextEditingController(text: '12');
    addTearDown(controller.dispose);
    final child = Directionality(textDirection: TextDirection.ltr, child: CoTextField(controller: controller, label: '验证码', error: '至少 4 位'));
    await tester.pumpWidget(CoTheme(dark: false, child: child));
    expect(tester.widget<Text>(find.text('验证码')).style!.fontSize, 10);
    expect(tester.widget<Text>(find.text('至少 4 位')).style!.fontSize, 10);
    await tester.pumpWidget(CoTheme(dark: false, enhancedReadability: true, child: child));
    expect(tester.widget<Text>(find.text('验证码')).style!.fontSize, 12);
    expect(tester.widget<Text>(find.text('至少 4 位')).style!.fontSize, 12);
  });

  const screen = 640.0, keyboard = 240.0;

  Future<(TextEditingController, ScrollController)> pump(WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, screen * 3);
    tester.view.devicePixelRatio = 3;
    addTearDown(tester.view.reset);
    final code = TextEditingController(), scroll = ScrollController();
    addTearDown(code.dispose);
    addTearDown(scroll.dispose);
    await tester.pumpWidget(CoTheme(dark: false, child: Directionality(textDirection: TextDirection.ltr,
      child: Builder(builder: (context) => Padding(
        // 页面没有 Scaffold：自己按键盘高度收缩滚动视口
        padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
        child: ListView(controller: scroll, children: [
          const SizedBox(height: 600),
          ValueListenableBuilder(valueListenable: code,
            builder: (context, value, _) => CoTextField(controller: code, label: '验证码', error: value.text.isNotEmpty && value.text.length < 4 ? '至少 4 位' : null)),
          const SizedBox(height: 600),
        ]),
      )))));
    return (code, scroll);
  }

  /// 把输入框底边滚到 [bottom]，此时错误说明一出现就落在可见区外。
  Future<void> fieldAt(WidgetTester tester, ScrollController scroll, double bottom) async {
    scroll.jumpTo(scroll.offset + tester.getRect(find.byType(CoTextField)).bottom - bottom);
    await tester.pump();
    expect(tester.getRect(find.byType(CoTextField)).bottom, moreOrLessEquals(bottom));
  }

  void expectVisible(WidgetTester tester, double visible) {
    final box = tester.getRect(find.byType(EditableText)), error = tester.getRect(find.text('至少 4 位'));
    expect(box.top, greaterThanOrEqualTo(0));
    expect(box.bottom, lessThanOrEqualTo(visible));
    expect(error.bottom, lessThanOrEqualTo(visible), reason: '错误说明 ${error.top}..${error.bottom} 应在可见区 0..$visible');
  }

  testWidgets('错误说明出现时滚进可见区', (tester) async {
    final (_, scroll) = await pump(tester);
    await fieldAt(tester, scroll, screen);
    await tester.tap(find.byType(EditableText));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(EditableText), '12');
    await tester.pumpAndSettle();
    expectVisible(tester, screen);
  });

  testWidgets('键盘升起后输入框和错误说明都在键盘上方', (tester) async {
    final (_, scroll) = await pump(tester);
    await fieldAt(tester, scroll, screen - keyboard / 2);
    await tester.tap(find.byType(EditableText));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(EditableText), '12');
    await tester.pumpAndSettle();
    // 和系统一样经窗口指标传入：EditableText 的 didChangeMetrics 和 MediaQuery 同时收到
    tester.view.viewInsets = const FakeViewPadding(bottom: keyboard * 3);
    await tester.pumpAndSettle();
    expectVisible(tester, screen - keyboard);
  });

  testWidgets('窗口变矮（分屏、旋转）后输入框和错误说明仍在可见区', (tester) async {
    final (_, scroll) = await pump(tester);
    await fieldAt(tester, scroll, screen - keyboard / 2);
    await tester.tap(find.byType(EditableText));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(EditableText), '12');
    await tester.pumpAndSettle();
    // 键盘高度不变，EditableText 不会自己滚光标
    tester.view.physicalSize = const Size(1080, (screen - keyboard) * 3);
    await tester.pumpAndSettle();
    expectVisible(tester, screen - keyboard);
  });

  testWidgets('Scaffold 收缩正文时，键盘升起后输入框和错误说明都在键盘上方', (tester) async {
    tester.view.physicalSize = const Size(1080, screen * 3);
    tester.view.devicePixelRatio = 3;
    addTearDown(tester.view.reset);
    final code = TextEditingController(), scroll = ScrollController();
    addTearDown(code.dispose);
    addTearDown(scroll.dispose);
    var bodyInset = -1.0;
    await tester.pumpWidget(MaterialApp(home: CoTheme(dark: false, child: Scaffold(
      body: Builder(builder: (context) {
        bodyInset = MediaQuery.viewInsetsOf(context).bottom;
        return ListView(controller: scroll, children: [
          const SizedBox(height: 600),
          ValueListenableBuilder(valueListenable: code,
            builder: (context, value, _) => CoTextField(controller: code, label: '验证码', error: value.text.isNotEmpty && value.text.length < 4 ? '至少 4 位' : null)),
          const SizedBox(height: 600),
        ]);
      }),
    ))));
    await tester.ensureVisible(find.byType(CoTextField));
    await tester.pumpAndSettle();
    await fieldAt(tester, scroll, screen - keyboard / 2);
    await tester.tap(find.byType(EditableText));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(EditableText), '12');
    await tester.pumpAndSettle();
    expectVisible(tester, screen);
    tester.view.viewInsets = const FakeViewPadding(bottom: keyboard * 3);
    await tester.pumpAndSettle();
    // Scaffold 已经按键盘收缩正文，正文里的 MediaQuery 不再带键盘高度
    expect(bodyInset, 0);
    expectVisible(tester, screen - keyboard);
  });
}
