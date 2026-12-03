import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  // 真机设置搜索量得“取消”胶囊 60×40dp（SearchBarFunctionButton）；搜索栏行高 52dp，胶囊不能被拉到行高。
  testWidgets('编辑态“取消”胶囊高 40dp，不随搜索栏行高拉伸', (tester) async {
    final controller = TextEditingController();
    addTearDown(controller.dispose);
    await tester.pumpWidget(Directionality(textDirection: TextDirection.ltr,
      child: MediaQuery(data: const MediaQueryData(size: Size(360, 800)), child: CoTheme(dark: false,
        child: Align(alignment: Alignment.topCenter, child: SizedBox(width: 360, child: CoSearchBar(controller: controller,
          navigation: CoBarAction(semanticLabel: '返回', icon: (_) => const SizedBox(), onTap: () {}))))))));
    await tester.tap(find.byType(EditableText));
    await tester.pumpAndSettle();
    final cancel = find.byWidgetPredicate((w) => w is CoBarButton && w.action.text == '取消');
    expect(tester.getSize(cancel).height, CoTokens.searchBar.capsuleHeight);
    expect(tester.getSize(find.byWidgetPredicate((w) => w is CoBarButton && w.action.text == null)), const Size.square(40));
  });

  testWidgets('搜索胶囊显示阴影后保留原输入框与键盘', (tester) async {
    final controller = TextEditingController();
    addTearDown(controller.dispose);
    await tester.pumpWidget(WidgetsApp(
      color: const Color(0xFFFFFFFF),
      builder: (context, _) => CoTheme(dark: false, child: Align(
        alignment: Alignment.topCenter,
        child: SizedBox(width: 360, child: CoSearchBar(controller: controller)),
      )),
    ));
    await tester.pumpAndSettle();

    final field = find.byType(EditableText);
    final editor = tester.state<EditableTextState>(field);
    await tester.tap(field);
    await tester.pumpAndSettle();

    expect(tester.state<EditableTextState>(field), same(editor));
    expect(tester.widget<EditableText>(field).focusNode.hasFocus, isTrue);
    expect(tester.testTextInput.isVisible, isTrue);
    tester.testTextInput.enterText('07');
    await tester.pump();
    expect(controller.text, '07');

    await tester.tap(find.byWidgetPredicate((widget) => widget is CoBarButton && widget.action.text == '取消'));
    await tester.pumpAndSettle();
    expect(tester.testTextInput.isVisible, isFalse);
    expect(controller.text, isEmpty);
  });

  // 17.0.1.202 真机：COUI 按 max/min 宽度插值胶囊，弹簧过冲时尾部总宽仍随进度线性变化
  test('编辑态过冲时外部圆钮组与“取消”的总宽随进度线性变化', () {
    const outer = 100.0, cancel = 140.0;
    for (final p in [0.0, 0.4, 1.0, 1.028, 1.1]) {
      final total = outer * (1 - p).clamp(0.0, 1.0) + cancel * coTrailingFraction(p, outer, cancel);
      expect(total, closeTo(outer + (cancel - outer) * p, 1e-9));
    }
    expect(coTrailingFraction(1.028, 0, cancel), 1.028);
  });

  test('搜索栏阴影：editOnly 在进度 0.8 之后渐显', () {
    expect(coSearchShadowFraction(CoSearchBarShadow.editOnly, 0), 0);
    expect(coSearchShadowFraction(CoSearchBarShadow.editOnly, 0.9), closeTo(0.5, 1e-9));
    expect(coSearchShadowFraction(CoSearchBarShadow.editOnly, 1.03), closeTo(1, 1e-9));
    expect(coSearchShadowFraction(CoSearchBarShadow.always, 0), 1);
    expect(coSearchShadowFraction(CoSearchBarShadow.none, 1), 0);
  });
}
