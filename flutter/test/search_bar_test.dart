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
}
