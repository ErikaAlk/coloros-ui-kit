import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  testWidgets('跨片段字素保持完整，动画途中替换或移除动画时立即显示正文', (tester) async {
    final value = ValueNotifier('你👩');
    addTearDown(value.dispose);
    var reduced = false;
    Widget view() => WidgetsApp(color: const Color(0xff000000), builder: (_, _) => MediaQuery(
      data: MediaQueryData(disableAnimations: reduced),
      child: ValueListenableBuilder<String>(valueListenable: value, builder: (_, text, _) => CoStreamingText(text))));
    await tester.pumpWidget(view());
    await tester.pump(const Duration(milliseconds: 40));
    value.value += '\u200d💻好';
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 10));
    final spans = tester.widget<Text>(find.byType(Text)).textSpan! as TextSpan;
    expect(spans.toPlainText(), '你👩‍💻好');
    expect(spans.children!.whereType<TextSpan>().map((s) => s.text), contains('👩‍💻'));
    value.value = '替换后的正文';
    await tester.pump();
    expect(find.text(value.value), findsOneWidget);
    reduced = true;
    value.value += '立即显示';
    await tester.pumpWidget(view());
    expect(tester.widget<Text>(find.byType(Text)).data, value.value);
  });
}
