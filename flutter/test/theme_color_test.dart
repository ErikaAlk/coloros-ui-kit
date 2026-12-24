import 'dart:io';
import 'dart:ui' as ui;

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

double _contrast(Color fg, Color bg) {
  final a = Color.alphaBlend(fg, bg).computeLuminance(), b = bg.computeLuminance();
  return (a > b ? a + 0.05 : b + 0.05) / (a > b ? b + 0.05 : a + 0.05);
}

void main() {
  testWidgets('按住字母索引时，增强可读性开关改变高亮颜色并触发重绘', (tester) async {
    final selected = <String>[];
    final bar = Directionality(textDirection: TextDirection.ltr, child: Center(child: SizedBox(height: 320, child: CoIndexBar(keys: const ['A'], onSelect: selected.add))));
    Future<CustomPainter> painter(bool enhanced) async {
      await tester.pumpWidget(CoTheme(dark: false, themeColor: CoThemeColor.orange, enhancedReadability: enhanced, child: bar));
      await tester.pumpAndSettle();
      final paint = find.descendant(of: find.byType(CoIndexBar), matching: find.byType(CustomPaint));
      return tester.widget<CustomPaint>(paint).painter!;
    }

    await painter(false);
    final gesture = await tester.startGesture(tester.getCenter(find.byType(CoIndexBar)));
    final before = await painter(false);
    expect(selected, ['A']);
    final after = await painter(true);
    expect(after.shouldRepaint(before), isTrue);
    await gesture.up();
    await tester.pumpAndSettle();
  });

  testWidgets('已选中的单选按钮随增强可读性开关重绘圆心', (tester) async {
    final boundary = GlobalKey();
    final child = Center(child: RepaintBoundary(key: boundary, child: const CoRadio(selected: true)));
    Future<int> centerRed(bool enhanced) async {
      await tester.pumpWidget(CoTheme(dark: false, themeColor: CoThemeColor.orange, enhancedReadability: enhanced, child: child));
      await tester.pumpAndSettle();
      final render = boundary.currentContext!.findRenderObject() as RenderRepaintBoundary;
      return (await tester.runAsync(() async {
        final image = await render.toImage();
        final data = (await image.toByteData(format: ui.ImageByteFormat.rawRgba))!;
        final red = data.getUint8(((image.height ~/ 2) * image.width + image.width ~/ 2) * 4);
        image.dispose();
        return red;
      }))!;
    }

    expect(await centerRed(false), 255);
    expect(await centerRed(true), closeTo(25, 1));
    expect(await centerRed(false), 255);
  });

  test('十种 Single overlay 保留原始亮暗角色', () {
    expect(CoThemeColor.singles, hasLength(10));
    for (final theme in CoThemeColor.singles) {
      expect(theme.primary.dark, theme.primary.light);
      expect(theme.primaryText.light, theme.primary.light);
      expect(theme.primaryText.dark, theme.primary.dark);
      expect(theme.onPrimary.light, const Color(0xFFFFFFFF));
      expect(theme.primaryContainer.light.a, closeTo(0x26 / 255, 1e-8));
      expect(theme.primaryContainer.dark.a, closeTo(0x4D / 255, 1e-8));
      expect(theme.primaryDisabled.light.a, closeTo(0x4D / 255, 1e-8));
      expect(theme.primaryDisabled.dark.a, closeTo(0x4D / 255, 1e-8));
      expect(theme.focus.light.a, closeTo(0x1F / 255, 1e-8));
      expect(theme.focus.dark.a, closeTo(0x33 / 255, 1e-8));
      expect(theme.focusOutline.dark.a, closeTo(0x66 / 255, 1e-8));
    }
  });
  testWidgets('启用增强可读性后，文字对比度不低于 3:1（spec 01 §1.5）', (tester) async {
    late CoThemeColor theme;
    final child = Builder(builder: (context) {
      theme = CoThemeColor.of(context);
      return const SizedBox();
    });
    await tester.pumpWidget(CoTheme(dark: false, themeColor: CoThemeColor.orange, child: child));
    expect(theme.onPrimary.light, const Color(0xFFFFFFFF));
    expect(theme.primaryText.light, const Color(0xFFEB6E00));
    for (final preset in [CoThemeColor.orange, CoThemeColor.blue, ...CoThemeColor.singles]) {
      await tester.pumpWidget(CoTheme(dark: false, enhancedReadability: true, themeColor: preset, child: child));
      for (final dark in [false, true]) {
        expect(_contrast(theme.onPrimary.of(dark), theme.primary.of(dark)), greaterThanOrEqualTo(3));
        expect(_contrast(theme.primaryText.of(dark), dark ? CoTokens.color.surfaceTop.dark : CoTokens.color.bgGrouped.light), greaterThanOrEqualTo(3));
      }
    }
  });
  // 主题色只有一个入口 CoThemeColor.of。组件直接读 CoTokens.color.primary* 不会报错，只会在别的主题色的应用里悄悄画出一块蓝，所以按源码扫一遍。
  test('组件的主题色都从 CoThemeColor.of 取', () {
    final direct = RegExp(r'(CoTokens\.color|\bc)\.(primary|primaryText|primaryContainer|primaryDisabled|focus|focusOutline)\b');
    final offenders = <String>[
      for (final f in Directory('lib/src').listSync(recursive: true).whereType<File>())
        if (f.path.endsWith('.dart') && !f.path.endsWith('tokens.g.dart') && !f.path.endsWith('theme.dart'))
          for (final (i, line) in f.readAsLinesSync().indexed)
            if (direct.hasMatch(line)) '${f.path}:${i + 1}',
    ];
    expect(offenders, isEmpty, reason: '这些地方绕过了主题色');
  });

  testWidgets('CoTheme 传入的主题色能取到，不传为 COUI 蓝', (tester) async {
    CoThemeColor? got;
    Widget probe() => Builder(builder: (context) {
          got = CoThemeColor.of(context);
          return const SizedBox();
        });
    await tester.pumpWidget(CoTheme(dark: false, themeColor: CoThemeColor.orange, child: probe()));
    expect(got!.primary.light, const Color(0xFFFF7700));
    await tester.pumpWidget(CoTheme(dark: false, child: probe()));
    expect(identical(got, CoThemeColor.blue), isTrue);
  });
}
