import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:flutter/widgets.dart';

class SearchDemo extends StatefulWidget {
  const SearchDemo({super.key});

  @override
  State<SearchDemo> createState() => _SearchDemoState();
}

class _SearchDemoState extends State<SearchDemo> {
  static const _tabs = ['全部', '工作日', '周末'];
  static const _alarms = [
    (name: '起床', time: '07:00', days: '工作日'),
    (name: '晨跑', time: '08:30', days: '周末'),
    (name: '午休', time: '12:30', days: '工作日'),
  ];
  final _controller = TextEditingController();
  final _search = GlobalKey<CoSearchBarState>();
  bool _editing = false;
  bool _descending = false;
  int _tab = 0;

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final query = _controller.text.trim();
    final matches = _alarms.where((alarm) => (_tab == 0 || alarm.days == _tabs[_tab]) &&
        (alarm.name.contains(query) || alarm.time.contains(query))).toList();
    final sortLabel = _descending ? '按时间升序' : '按时间降序';
    return PopScope(
      canPop: !_editing,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop && _editing) _search.currentState!.cancel();
      },
      child: ColoredBox(color: CoTokens.color.bgGrouped.resolve(context), child: SafeArea(bottom: false, child: Padding(
        padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
        child: Column(children: [
          CoSearchBar(
            key: _search, controller: _controller, hint: '搜索闹钟',
            onChanged: (_) => setState(() {}),
            onEditingChange: (value) => setState(() => _editing = value),
            navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).maybePop()),
            actions: [CoBarAction(semanticLabel: sortLabel, icon: (t) => Icon(Icons.sort, color: t, size: CoTokens.topBar.iconSize),
                onTap: () => setState(() => _descending = !_descending))],
          ),
          CoTabLayout(tabs: _tabs, selectedIndex: _tab, onSelect: (i) => setState(() => _tab = i)),
          Expanded(child: matches.isEmpty
              ? CoEmptyState(title: '未找到闹钟', actionText: '查看全部闹钟', onAction: () {
                  _search.currentState!.cancel();
                  setState(() => _tab = 0);
                })
              : ListView(padding: EdgeInsets.only(top: CoTokens.list.groupTop, bottom: coScrollBottomPadding(context)), children: [
                  CoCardGroup(items: [
                    for (final alarm in _descending ? matches.reversed : matches)
                      CoListItem(title: alarm.name, summary: alarm.days, position: CoCardPosition.full,
                          trailing: CoTrailingStatus(alarm.time, arrow: false)),
                  ]),
                ])),
        ]),
      ))),
    );
  }
}
