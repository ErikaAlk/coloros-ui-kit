import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  for (final dark in [false, true]) {
    testWidgets('增强可读性下单色主题${dark ? "暗色" : "亮色"}离屏截图', (tester) async {
      tester.view.devicePixelRatio = 1;
      tester.view.physicalSize = const Size(360, 520);
      addTearDown(tester.view.resetDevicePixelRatio);
      addTearDown(tester.view.resetPhysicalSize);
      const surface = ValueKey('主题表面');
      await tester.pumpWidget(Directionality(
        textDirection: TextDirection.ltr,
        child: RepaintBoundary(
          key: surface,
          child: ColoredBox(
            color: CoTokens.color.bg.of(dark),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                for (final (index, theme) in CoThemeColor.singles.indexed)
                  CoTheme(dark: dark, themeColor: theme, enhancedReadability: true, child: Padding(
                    padding: const EdgeInsets.only(bottom: 8),
                    child: Row(children: [
                      CoCheckBox.checked(checked: true, onChanged: null),
                      const SizedBox(width: 16),
                      CoChip(text: '主题 ${index + 1}', selected: true, onTap: () {}),
                      const SizedBox(width: 16),
                      CoChip(text: '未选择', selected: false, onTap: () {}),
                    ]),
                  )),
              ]),
            ),
          ),
        ),
      ));
      await tester.pumpAndSettle();
      expect(find.byType(CoChip), findsNWidgets(20));
      expect(tester.getSize(find.byKey(surface)), const Size(360, 520));
      await expectLater(find.byKey(surface), matchesGoldenFile('goldens/single_themes_${dark ? "dark" : "light"}.png'));
    });
  }
}
