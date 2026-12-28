import 'dart:math' as math;

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:flutter/widgets.dart';

import 'search_demo.dart';
import 'chat_demo.dart';
import 'controls_demo.dart';
import 'interaction_demo.dart';
import 'ai_demo.dart';
import 'photo_demo.dart';

void main() {
  // A/B：flutter run --dart-define=CO_NATIVE=true 改用系统原生材质，和默认的自绘材质在真机上对比
  CoNative.systemMaterial = const bool.fromEnvironment('CO_NATIVE');
  runApp(const DemoApp());
}

class DemoApp extends StatelessWidget {
  const DemoApp({super.key});

  @override
  Widget build(BuildContext context) {
    return WidgetsApp(
      color: const Color(0xFF0080FF),
      debugShowCheckedModeBanner: false,
      // 对话框、菜单是路由，需要 Navigator；CoTheme 包在 Navigator 外面，路由里也能拿到主题
      pageRouteBuilder: <T>(settings, builder) => CoPageRoute<T>(settings: settings, builder: builder),
      home: const DemoScreen(),
      builder: (context, child) => CoTheme.system(child: child!),
    );
  }
}

Widget Function(bool, Color) _icon(IconData on, IconData off) => (selected, tint) => Icon(selected ? on : off, size: 24, color: tint);

final _items = [
  CoNavItem(label: '首页', icon: _icon(Icons.home_rounded, Icons.home_outlined)),
  CoNavItem(label: '收藏', icon: _icon(Icons.favorite_rounded, Icons.favorite_border_rounded)),
  CoNavItem(label: '我的', icon: _icon(Icons.person_rounded, Icons.person_outline_rounded)),
  CoNavItem(label: '设置', icon: _icon(Icons.settings_rounded, Icons.settings_outlined)),
];

const _swatches = [
  [Color(0xFFFF5F6D), Color(0xFFFFC371)],
  [Color(0xFF2193B0), Color(0xFF6DD5ED)],
  [Color(0xFF8E2DE2), Color(0xFF4A00E0)],
  [Color(0xFF11998E), Color(0xFF38EF7D)],
  [Color(0xFFFC466B), Color(0xFF3F5EFB)],
  [Color(0xFFF7971E), Color(0xFFFFD200)],
];

class DemoScreen extends StatefulWidget {
  const DemoScreen({super.key});

  @override
  State<DemoScreen> createState() => _DemoScreenState();
}

class _DemoScreenState extends State<DemoScreen> {
  int _tab = 0;
  bool _accessory = false;
  bool _s1 = true;
  bool _s2 = false;
  int _duration = 1;
  bool _check = true;
  int _chip = 0;
  int _segment = 1;
  int _segment2 = 0;
  double _seek = 0.4;
  int _snooze = 3;
  int _hour = 7;
  int _minute = 30;
  bool _fabOpen = false;
  final _name = TextEditingController();
  final _code = TextEditingController();
  final _scroll = ScrollController();

  void _openSearch() => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const SearchDemo()));

  void _openSheet({bool blur = false}) {
    var duration = _duration, gradual = _s2;
    showCoBottomSheet(context, blur: blur, grouped: true, builder: (sheet) => StatefulBuilder(builder: (context, update) => Column(mainAxisSize: MainAxisSize.min, children: [
      CoPanelTitleBar(title: '设置闹钟',
        dismiss: CoBarAction(semanticLabel: '取消', text: '取消', onTap: () => Navigator.of(sheet).pop()),
        confirm: CoBarAction(semanticLabel: '完成', text: '完成', onTap: () {
          setState(() { _duration = duration; _s2 = gradual; });
          Navigator.of(sheet).pop();
        })),
      Builder(builder: (row) => CoListItem(title: '响铃时长', position: CoCardPosition.head, trailing: CoTrailingMenu(_durations[duration]), onTap: () {
        final box = row.findRenderObject()! as RenderBox;
        showCoMenu(row, anchor: box.localToGlobal(Offset.zero) & box.size, items: [
          for (var i = 0; i < _durations.length; i++) CoMenuItem(_durations[i], checked: i == duration, onTap: () => update(() => duration = i)),
        ]);
      })),
      CoListItem(title: '铃声渐响', summary: '闹钟响铃时逐渐增大至设定音量', position: CoCardPosition.tail,
        trailing: CoTrailingSwitch(gradual, (v) => update(() => gradual = v))),
    ])));
  }

  @override
  void dispose() {
    _scroll.dispose();
    _name.dispose();
    _code.dispose();
    super.dispose();
  }
  static const _durations = ['1 分钟', '5 分钟', '10 分钟', '15 分钟', '20 分钟', '30 分钟'];

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final text = CoTokens.type;
    final dark = CoTheme.darkOf(context);
    Widget row(String label, Widget trailing, {bool dim = false}) => Row(children: [
          Expanded(child: Text(label, style: text.bodyL.toTextStyle(color: (dim ? c.label3 : c.label1).of(dark)))),
          trailing,
        ]);
    // 每张卡片一个 BackdropGroup：卡片里的材质按钮共用一次背景快照
    Widget card(List<Widget> children) => BackdropGroup(
          child: CoCard(
            contentPadding: EdgeInsets.symmetric(horizontal: CoTokens.list.paddingH, vertical: CoTokens.list.categoryMarginV),
            child: Column(children: [for (final w in children) Padding(padding: const EdgeInsets.symmetric(vertical: 8), child: w)]),
          ),
        );
    final items = _accessory ? _items.take(3).toList() : _items;
    final tab = _tab.clamp(0, items.length - 1);
    Widget page(BuildContext context, double width) => LayoutBuilder(builder: (context, pane) {
      final compact = coWindowClass(width) == CoWindowClass.compact;
      // 按钮定宽（spec 13 §2）：手机填满卡片，中等 245、展开 320，靠起始边
      Widget wide(Widget button) => Align(alignment: AlignmentDirectional.centerStart, child: SizedBox(width: coButtonWidth(width) ?? double.infinity, child: button));
      final cardMargin = CoTokens.list.cardMarginH;
      final columnWidth = CoTokens.layout.contentMax + cardMargin * 2;
      // 把留白留在列表的触摸区域里，内容和顶栏仍然居中限宽。
      final gutter = math.max(coPageMargin(width) - cardMargin, (pane.maxWidth - columnWidth) / 2);
      return Stack(children: [
        // 没有 Scaffold：键盘弹出时自己收缩视口，聚焦的输入框才会被滚到可见处
        Padding(
          padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
          child: ListView(
            controller: _scroll,
            padding: EdgeInsets.fromLTRB(
              gutter, MediaQuery.paddingOf(context).top + CoTokens.topBar.largeTitleHeight + 8, gutter,
              coScrollBottomPadding(context, floatingNavigation: compact, spacing: compact ? 80 : 96),
            ),
            children: [
              // 入口是同一组跳转行：拼成一张卡（CoCardGroup 自动算首中尾），不要一行一张 full 卡叠在一起（DESIGN §6.1）
              CoCardGroup(items: [
                CoListItem(title: '搜索闹钟', position: CoCardPosition.full, trailing: const CoTrailingArrow(), onTap: _openSearch),
                CoListItem(title: '私信', position: CoCardPosition.full, trailing: const CoTrailingArrow(),
                  onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const ChatDemo()))),
                CoListItem(title: '日期与输入', position: CoCardPosition.full, trailing: const CoTrailingArrow(),
                  onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const ControlsDemo()))),
                CoListItem(title: '轻提示与排序', position: CoCardPosition.full, trailing: const CoTrailingArrow(),
                  onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const InteractionDemo()))),
                CoListItem(title: '流式文本与思考过程', position: CoCardPosition.full, trailing: const CoTrailingArrow(),
                  onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const AiDemo()))),
                CoListItem(title: '照片转场', position: CoCardPosition.full, trailing: const CoTrailingArrow(),
                  onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const PhotoDemo()))),
                CoListItem(
                  title: '页面转场', position: CoCardPosition.full, trailing: const CoTrailingArrow(),
                  onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (page) => ColoredBox(
                    color: c.bgGrouped.of(CoTheme.darkOf(page)),
                    child: Align(alignment: Alignment.topCenter, child: CoTopBar(
                      title: '页面预览', controller: null,
                      navigation: CoBarAction(semanticLabel: '返回', onTap: () => Navigator.of(page).pop(), icon: (t) => CoBackIcon(t)),
                    )),
                  ))),
                ),
              ]),
              const SizedBox(height: 12),
              card([
                row('相册样式（两侧圆钮）', CoSwitch(value: _accessory, onChanged: (v) => setState(() => _accessory = v))),
                row('开关', CoSwitch(value: _s1, onChanged: (v) => setState(() => _s1 = v))),
                row('另一个开关', CoSwitch(value: _s2, onChanged: (v) => setState(() => _s2 = v))),
                row(
                  '禁用',
                  const Row(mainAxisSize: MainAxisSize.min, children: [
                    CoSwitch(value: true, onChanged: null, enabled: false),
                    SizedBox(width: 12),
                    CoSwitch(value: false, onChanged: null, enabled: false),
                  ]),
                  dim: true,
                ),
              ]),
              const SizedBox(height: 12),
              card([
                wide(CoButton(text: '主按钮', onPressed: () {})),
                wide(CoButton(text: '次按钮', type: CoButtonType.secondary, onPressed: () {})),
                Row(children: [
                  CoButton(text: '小按钮', size: CoButtonSize.small, onPressed: () {}),
                  const SizedBox(width: 8),
                  CoButton(text: '小次按钮', type: CoButtonType.secondary, size: CoButtonSize.small, onPressed: () {}),
                  const SizedBox(width: 8),
                  const CoButton(text: '禁用', size: CoButtonSize.small, onPressed: null),
                ]),
              ]),
              const SizedBox(height: 12),
              card([
                wide(CoButton(
                  text: '底部对话框',
                  type: CoButtonType.secondary,
                  onPressed: () => showCoDialog(context, title: '删除这条闹钟？', message: '删除后无法恢复。', buttons: [
                    const CoDialogButton('删除', role: CoDialogButtonRole.danger),
                    const CoDialogButton('取消'),
                  ]),
                )),
                wide(CoButton(
                  text: '居中对话框',
                  type: CoButtonType.secondary,
                  onPressed: () => showCoDialog(context, placement: CoDialogPlacement.center, title: '开启位置信息', message: '用于显示所在城市的天气。', buttons: [
                    const CoDialogButton('不允许'),
                    const CoDialogButton('允许', role: CoDialogButtonRole.recommended),
                  ]),
                )),
                wide(CoButton(text: '面板', type: CoButtonType.secondary, onPressed: _openSheet)),
                wide(CoButton(text: '模糊面板', type: CoButtonType.secondary, onPressed: () => _openSheet(blur: true))),
                row(
                  '响铃时长',
                  CoMenuAnchor(
                    items: [
                      for (var i = 0; i < _durations.length; i++) CoMenuItem(_durations[i], checked: i == _duration, onTap: () => setState(() => _duration = i)),
                    ],
                    child: Text(_durations[_duration], style: text.bodyL.toTextStyle(color: c.label2.of(dark))),
                  ),
                ),
              ]),
              const SizedBox(height: 12),
              card([
                Row(children: [
                  CoCheckBox.checked(checked: _check, onChanged: (v) => setState(() => _check = v)),
                  const SizedBox(width: 16),
                  CoCheckBox(state: CoCheckState.partial, onTap: () {}),
                  const SizedBox(width: 16),
                  CoCheckBox.checked(checked: true, onChanged: null, enabled: false),
                  const SizedBox(width: 16),
                  CoCheckBox.checked(checked: false, onChanged: null, enabled: false),
                ]),
                SizedBox(width: double.infinity, child: Wrap(spacing: 8, children: [
                  for (final (i, t) in ['全部', '闹钟', '计时', '禁用'].indexed) CoChip(text: t, selected: _chip == i, enabled: i != 3, onTap: () => setState(() => _chip = i)),
                ])),
                SizedBox(
                width: double.infinity,
                child: CoSegmentedButton(items: const ['日', '周', '月'], selectedIndex: _segment, onSelect: (i) => setState(() => _segment = i)),
              ),
              Align(
                alignment: Alignment.centerLeft,
                child: CoSegmentedButton(items: const ['全部', '进行中', '已完成的闹钟'], selectedIndex: _segment2, onSelect: (i) => setState(() => _segment2 = i)),
              ),
                CoSeekBar(value: _seek, onChanged: (v) => setState(() => _seek = v)),
              ]),
              const SizedBox(height: 12),
              card([
                CoTextField(controller: _name, label: '闹钟名称'),
                CoTextField(
                  controller: _code,
                  label: '验证码',
                  error: _code.text.isNotEmpty && _code.text.length < 4 ? '至少 4 位' : null,
                  onChanged: (_) => setState(() {}),
                ),
                CoProgressBar(value: _seek),
                Row(children: [
                  const CoLoading(),
                  const SizedBox(width: 16),
                  const CoLoading(large: true),
                  const SizedBox(width: 16),
                  CoCircleProgress(value: _seek, large: true),
                  SizedBox(width: CoTokens.list.paddingH),
                  const CoLottieLoading(lightAsset: 'assets/loading/light.json', darkAsset: 'assets/loading/dark.json'),
                  const SizedBox(width: 16),
                  const CoRedDot(),
                  const SizedBox(width: 16),
                  const CoRedDot(count: 3),
                  const SizedBox(width: 16),
                  const CoRedDot(count: 42),
                  const SizedBox(width: 16),
                  const CoRedDot(count: 1200),
                ]),
                row('贪睡次数', CoStepper(value: _snooze, min: 0, max: 10, onChanged: (v) => setState(() => _snooze = v))),
                wide(CoButton(
                  text: '显示 Snackbar',
                  type: CoButtonType.secondary,
                  onPressed: () => showCoSnackBar(context, '已删除 1 个闹钟', actionText: '撤销', onAction: () {}),
                )),
              ]),
              const SizedBox(height: 12),
              card([
                row(
                  '气泡提示',
                  Builder(
                    builder: (context) => CoButton(
                      text: '显示',
                      type: CoButtonType.secondary,
                      size: CoButtonSize.small,
                      onPressed: () {
                        final box = context.findRenderObject()! as RenderBox;
                        showCoToolTip(context, anchor: box.localToGlobal(Offset.zero) & box.size, text: '长按卡片可以拖动排序');
                      },
                    ),
                  ),
                ),
                Row(children: [
                  Expanded(
                      child: CoNumberPicker(
                          value: _hour, min: 0, max: 23, wrap: true, format: (v) => v.toString().padLeft(2, '0'), onChanged: (v) => setState(() => _hour = v))),
                  Expanded(
                      child: CoNumberPicker(
                          value: _minute, min: 0, max: 59, wrap: true, format: (v) => v.toString().padLeft(2, '0'), onChanged: (v) => setState(() => _minute = v))),
                ]),
              ]),
              const CoCategoryTitle('闹钟'),
              Builder(
                builder: (context) => CoListItem(
                  title: '响铃时长',
                  position: CoCardPosition.head,
                  trailing: CoTrailingMenu(_durations[_duration]),
                  onTap: () {
                    final box = context.findRenderObject()! as RenderBox;
                    showCoMenu(context, anchor: box.localToGlobal(Offset.zero) & box.size, items: [
                      for (var i = 0; i < _durations.length; i++) CoMenuItem(_durations[i], checked: i == _duration, onTap: () => setState(() => _duration = i)),
                    ]);
                  },
                ),
              ),
              CoListItem(title: '默认铃声', position: CoCardPosition.middle, trailing: const CoTrailingStatus('Cloudscape'), onTap: () {}),
              CoListItem(title: '铃声渐响', summary: '闹钟响铃时逐渐增大至设定音量', position: CoCardPosition.middle, trailing: CoTrailingSwitch(_s2, (v) => setState(() => _s2 = v))),
              CoListItem(title: '日期和时间', summary: '系统时间、双时钟', position: CoCardPosition.tail, trailing: const CoTrailingArrow(), onTap: () {}),
              for (var i = 0; i < _swatches.length * 3; i++)
                Container(
                  margin: const EdgeInsets.fromLTRB(16, 12, 16, 0),
                  height: 120,
                  alignment: i % 3 == 1 ? Alignment.center : Alignment.bottomLeft,
                  padding: const EdgeInsets.all(16),
                  decoration: ShapeDecoration(gradient: LinearGradient(colors: _swatches[i % _swatches.length]), shape: coSmoothShape(20)),
                  child: i % 3 == 1
                      ? CoButton(text: '透明按钮', type: CoButtonType.transparent, onPressed: () {})
                      : Text('卡片 ${i + 1}', style: text.headlineM.toTextStyle(color: const Color(0xFFFFFFFF))),
                ),
            ],
          ),
        ),
        Align(
          alignment: Alignment.topCenter,
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: gutter),
            child: CoTopBar(
              title: items[tab].label,
              controller: _scroll,
              largeTitle: true,
              navigation: CoBarAction(semanticLabel: '返回', onTap: () {}, icon: (t) => CoBackIcon(t)),
              actions: [CoBarAction.menu(semanticLabel: '更多', icon: (t) => Icon(Icons.more_vert, size: CoTokens.topBar.iconSize, color: t),
                items: [CoMenuItem('搜索闹钟', onTap: _openSearch), CoMenuItem('设置闹钟', onTap: _openSheet)])],
            ),
          ),
        ),
        // 手机上停在悬浮底栏上方；竖栏、侧栏布局没有底栏，按页边距贴右下
        PositionedDirectional(
          end: coPageMargin(width),
          bottom: MediaQuery.paddingOf(context).bottom + (compact ? 88 : coPageMargin(width)),
          child: CoFloatingButton(
            onPressed: () => setState(() => _fabOpen = !_fabOpen),
            expanded: _fabOpen,
            items: [
              CoFabItem(label: '新建闹钟', icon: (t) => Icon(Icons.edit, color: t), onTap: () => setState(() => _fabOpen = false)),
              CoFabItem(label: '分享', icon: (t) => Icon(Icons.share, color: t), onTap: () => setState(() => _fabOpen = false)),
            ],
          ),
        ),
      ]);
    });

    return ColoredBox(
      color: c.bgGrouped.of(dark),
      // 一级导航按窗口宽度换（spec 13 §1）：手机悬浮底栏，中等窗口竖栏，平板横竖屏与电脑侧栏
      child: CoAdaptiveNavigation(
        items: items,
        selectedIndex: tab,
        onSelect: (i) => setState(() => _tab = i),
        compactBar: CoFloatingNavigationBar(
          items: items,
          selectedIndex: tab,
          onSelect: (i) => setState(() => _tab = i),
          startAccessory: _accessory ? CoAccessory(semanticLabel: '菜单', onTap: () {}, icon: (t) => Icon(Icons.menu, color: t)) : null,
          endAccessory: _accessory ? CoAccessory(semanticLabel: '搜索', onTap: _openSearch, icon: (t) => Icon(Icons.search, color: t)) : null,
        ),
        builder: page,
      ),
    );
  }
}
