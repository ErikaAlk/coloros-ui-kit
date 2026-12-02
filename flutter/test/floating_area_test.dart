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

  // 同一棵树换一份 MediaQuery（键盘弹起、收起），已经打开的菜单和气泡跟着重建
  Future<void> rebuild(WidgetTester tester, MediaQueryData data, {void Function(BuildContext)? onHome, Widget body = const SizedBox.expand()}) async {
    await tester.pumpWidget(MediaQuery(
      data: data,
      child: Directionality(
        textDirection: TextDirection.ltr,
        child: CoTheme(
          dark: false,
          child: Navigator(onGenerateRoute: (_) => PageRouteBuilder<void>(pageBuilder: (context, _, _) {
            onHome?.call(context);
            return body;
          })),
        ),
      ),
    ));
  }

  Future<BuildContext> pump(WidgetTester tester, MediaQueryData data, {Widget body = const SizedBox.expand()}) async {
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = size;
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(tester.view.resetPhysicalSize);
    late BuildContext home;
    await rebuild(tester, data, onHome: (context) => home = context, body: body);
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

  testWidgets('摄像头开孔和平放的折叠线不分屏，菜单照常跨过屏幕中线', (tester) async {
    // 锚点在中线右侧、右对齐：菜单 168 宽，左边缘落在中线左侧 424 − 168 = 256
    const anchor = Rect.fromLTRB(380, 100, 424, 144);
    for (final feature in const [
      DisplayFeature(bounds: Rect.fromLTRB(340, 0, 380, 40), type: DisplayFeatureType.cutout, state: DisplayFeatureState.unknown),
      DisplayFeature(bounds: Rect.fromLTRB(360, 0, 360, 800), type: DisplayFeatureType.fold, state: DisplayFeatureState.postureFlat),
    ]) {
      // 换下整棵树，让 Navigator 重新生成首页
      await tester.pumpWidget(const SizedBox());
      final home = await pump(tester, MediaQueryData(size: size, displayFeatures: [feature]));
      showCoMenu(home, anchor: anchor, items: items);
      await tester.pumpAndSettle();
      expect(card(tester).left, lessThanOrEqualTo(anchor.right - CoTokens.popupMenu.minWidth + 0.01), reason: '${feature.type}');
      await tester.tap(find.text('删除'));
      await tester.pumpAndSettle();
    }
  });

  testWidgets('铰链与开孔同时存在时按铰链分屏，半开的折叠线也分屏', (tester) async {
    const anchor = Rect.fromLTRB(380, 100, 424, 144);
    for (final features in const [
      [
        DisplayFeature(bounds: hinge, type: DisplayFeatureType.hinge, state: DisplayFeatureState.postureFlat),
        DisplayFeature(bounds: Rect.fromLTRB(100, 0, 140, 40), type: DisplayFeatureType.cutout, state: DisplayFeatureState.unknown),
      ],
      [
        DisplayFeature(bounds: Rect.fromLTRB(100, 0, 140, 40), type: DisplayFeatureType.cutout, state: DisplayFeatureState.unknown),
        DisplayFeature(bounds: Rect.fromLTRB(360, 0, 360, 800), type: DisplayFeatureType.fold, state: DisplayFeatureState.postureHalfOpened),
      ],
    ]) {
      await tester.pumpWidget(const SizedBox());
      final home = await pump(tester, MediaQueryData(size: size, displayFeatures: features));
      showCoMenu(home, anchor: anchor, items: items);
      await tester.pumpAndSettle();
      final split = features.firstWhere((f) => f.type != DisplayFeatureType.cutout).bounds;
      expect(card(tester).left, greaterThanOrEqualTo(split.right + f.hingeGap - 0.01));
      await tester.tap(find.text('删除'));
      await tester.pumpAndSettle();
    }
  });

  testWidgets('键盘盖住锚点所在的折叠分区：菜单与气泡关闭，上半屏的控件照常收到点击和焦点', (tester) async {
    // 横向铰链在 384–400，锚点在下半屏；键盘高 400，加底部留白后下半屏没有可用空间
    const fold = DisplayFeature(bounds: Rect.fromLTRB(0, 384, 720, 400), type: DisplayFeatureType.hinge, state: DisplayFeatureState.postureFlat);
    const anchor = Rect.fromLTRB(300, 500, 344, 540);
    const covered = MediaQueryData(size: size, viewInsets: EdgeInsets.only(bottom: 400), displayFeatures: [fold]);
    const open = MediaQueryData(size: size, displayFeatures: [fold]);
    var taps = 0;
    final focus = FocusNode();
    addTearDown(focus.dispose);
    // 上半屏左上角的按钮，不在键盘下面
    final body = Align(
      alignment: Alignment.topLeft,
      child: Focus(focusNode: focus, child: GestureDetector(behavior: HitTestBehavior.opaque, onTap: () => taps++, child: const SizedBox(width: 120, height: 60))),
    );
    final home = await pump(tester, covered, body: body);

    showCoMenu(home, anchor: anchor, items: items);
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
    expect(find.text('删除'), findsNothing);
    // 第一次点击就交给按钮，没有被看不见的菜单遮罩接走
    await tester.tapAt(const Offset(60, 30));
    expect(taps, 1);
    focus.requestFocus();
    await tester.pump();
    expect(focus.hasFocus, isTrue);

    showCoToolTip(home, anchor: anchor, text: '长按调整顺序');
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
    expect(find.text('长按调整顺序'), findsNothing);
    await tester.tapAt(const Offset(60, 30));
    expect(taps, 2);

    // 键盘收起：关闭的气泡不再出现；重新打开的菜单落在下半屏里
    await rebuild(tester, open, body: body);
    await tester.pumpAndSettle();
    expect(find.text('长按调整顺序'), findsNothing);
    showCoMenu(home, anchor: anchor, items: items);
    await tester.pumpAndSettle();
    expect(card(tester).top, greaterThanOrEqualTo(fold.bounds.bottom + f.hingeGap - 0.01));
    await tester.tap(find.text('删除'));
    await tester.pumpAndSettle();
  });

  testWidgets('折叠屏窄分区比菜单最小宽度还窄时，菜单收窄到分区里', (tester) async {
    // 铰链在 180–196：左半可用宽 180 − 16 − 16 = 148，比菜单最小宽度 168 还窄
    const narrow = Rect.fromLTRB(180, 0, 196, 800);
    final home = await pump(
      tester,
      const MediaQueryData(size: size, displayFeatures: [DisplayFeature(bounds: narrow, type: DisplayFeatureType.hinge, state: DisplayFeatureState.postureFlat)]),
    );
    showCoMenu(home, anchor: const Rect.fromLTRB(100, 100, 144, 144), items: items);
    await tester.pumpAndSettle();
    final rect = card(tester);
    expect(rect.left, greaterThanOrEqualTo(f.marginSide - 0.01));
    expect(rect.right, lessThanOrEqualTo(narrow.left - f.hingeGap + 0.01));
    await tester.tap(find.text('删除'));
    await tester.pumpAndSettle();
  });

  testWidgets('键盘弹起时长气泡限高在可用区里，文字在气泡里滚动', (tester) async {
    const keyboard = 500.0;
    final home = await pump(tester, const MediaQueryData(size: size, viewInsets: EdgeInsets.only(bottom: keyboard)));
    final text = List.filled(60, '仅在连接 Wi-Fi 时同步附件，移动网络下暂停同步').join();
    showCoToolTip(home, anchor: const Rect.fromLTRB(300, 200, 344, 244), text: text);
    await tester.pumpAndSettle();
    // 气泡连同箭头的外形
    final rect = tester.getRect(find.ancestor(of: find.text(text), matching: find.byType(CustomPaint)).first);
    expect(rect.top, greaterThanOrEqualTo(f.marginTop - 0.01));
    expect(rect.bottom, lessThanOrEqualTo(200.01));
    expect(rect.bottom, lessThanOrEqualTo(size.height - keyboard - f.marginBottom + 0.01));
    final scroll = tester.state<ScrollableState>(find.ancestor(of: find.text(text), matching: find.byType(Scrollable)));
    expect(scroll.position.maxScrollExtent, greaterThan(0));
    await tester.tapAt(const Offset(600, 100));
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
