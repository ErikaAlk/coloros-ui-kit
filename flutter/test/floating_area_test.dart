import 'dart:ui';

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// 菜单与气泡要扣掉键盘、系统栏，并且不跨折叠铰链（spec 12 §2）。窗口 720×800，密度 1。
void main() {
  const size = Size(720, 800);
  const hinge = Rect.fromLTRB(352, 0, 368, 800);
  final f = CoTokens.floating;
  final items = [for (final name in ['重命名', '移动到', '复制链接', '分享', '删除']) CoMenuItem(name, onTap: () {})];

  Future<BuildContext> pump(WidgetTester tester, MediaQueryData data) async {
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = size;
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(tester.view.resetPhysicalSize);
    late BuildContext home;
    await tester.pumpWidget(MediaQuery(
      data: data,
      child: Directionality(
        textDirection: TextDirection.ltr,
        child: CoTheme(
          dark: false,
          child: Navigator(onGenerateRoute: (_) => PageRouteBuilder<void>(pageBuilder: (context, _, _) {
            home = context;
            return const SizedBox.expand();
          })),
        ),
      ),
    ));
    return home;
  }

  Rect card(WidgetTester tester) => tester.getRect(find.ancestor(of: find.text('删除'), matching: find.byType(CoWindowSurface)));

  testWidgets('键盘弹起时菜单翻到锚点上方，不落到键盘后面', (tester) async {
    const keyboard = 320.0;
    final home = await pump(tester, const MediaQueryData(size: size, viewInsets: EdgeInsets.only(bottom: keyboard)));
    showCoMenu(home, anchor: const Rect.fromLTRB(300, 260, 344, 304), items: items);
    await tester.pumpAndSettle();
    final rect = card(tester);
    expect(rect.bottom, lessThanOrEqualTo(size.height - keyboard - f.marginBottom + 0.01));
    expect(rect.top, greaterThanOrEqualTo(f.marginTop - 0.01));
    await tester.tap(find.text('删除'));
    await tester.pumpAndSettle();
  });

  testWidgets('折叠屏上菜单与气泡只用锚点所在的一半', (tester) async {
    final home = await pump(
      tester,
      const MediaQueryData(size: size, displayFeatures: [DisplayFeature(bounds: hinge, type: DisplayFeatureType.hinge, state: DisplayFeatureState.postureFlat)]),
    );
    showCoMenu(home, anchor: const Rect.fromLTRB(380, 100, 424, 144), items: items);
    await tester.pumpAndSettle();
    expect(card(tester).left, greaterThanOrEqualTo(hinge.right + f.hingeGap - 0.01));
    await tester.tap(find.text('删除'));
    await tester.pumpAndSettle();

    const text = '仅在连接 Wi-Fi 时同步附件，移动网络下暂停同步';
    showCoToolTip(home, anchor: const Rect.fromLTRB(320, 300, 344, 324), text: text);
    await tester.pumpAndSettle();
    expect(tester.getRect(find.text(text)).right, lessThanOrEqualTo(hinge.left - f.hingeGap + 0.01));
    await tester.tapAt(const Offset(600, 700));
    await tester.pumpAndSettle();
  });

  testWidgets('键盘弹起时气泡在锚点上方，不落到键盘后面', (tester) async {
    const keyboard = 320.0;
    final home = await pump(tester, const MediaQueryData(size: size, viewInsets: EdgeInsets.only(bottom: keyboard)));
    const text = '长按列表项可调整顺序';
    // 锚点贴着键盘顶，下方已经没有空间
    showCoToolTip(home, anchor: const Rect.fromLTRB(300, 420, 344, 450), text: text);
    await tester.pumpAndSettle();
    final rect = tester.getRect(find.text(text));
    expect(rect.bottom, lessThanOrEqualTo(420));
    await tester.tapAt(const Offset(600, 100));
    await tester.pumpAndSettle();
  });
}
