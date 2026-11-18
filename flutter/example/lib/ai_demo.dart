import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';

class AiDemo extends StatefulWidget {
  const AiDemo({super.key});
  @override
  State<AiDemo> createState() => _AiDemoState();
}

class _AiDemoState extends State<AiDemo> {
  int _step = 0;
  bool _expanded = true;
  static const _notes = ['读取起点和终点。', '比较两条路线的步行时间。'];
  static const _answer = ['建议步行前往东门。', '沿湖边小路行走约十分钟。'];
  @override
  Widget build(BuildContext context) => ColoredBox(color: CoTokens.color.bgGrouped.resolve(context), child: Column(children: [
    CoTopBar(title: '流式文本与思考过程', controller: null,
      navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop())),
    Expanded(child: ListView(children: [
      CoThinkingSection(text: _notes.take(_step).join(), expanded: _expanded, thinking: _step < _notes.length,
        onExpandedChange: (value) => setState(() => _expanded = value)),
      SizedBox(height: CoTokens.ai.bodyGap),
      CoCard(child: CoStreamingText(_answer.take(_step).join())),
      Padding(padding: EdgeInsets.all(CoTokens.ai.insetH), child: CoButton(text: _step < _notes.length ? '追加片段' : '重新演示',
        onPressed: () => setState(() => _step = _step < _notes.length ? _step + 1 : 0))),
    ])),
  ]));
}
