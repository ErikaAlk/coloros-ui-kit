import 'dart:async';

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';

/// 模拟一次模型回答：思考过程和回答都按小片段到达（2～6 个字，间隔 60～140ms），与 Compose 示例同一份脚本。
abstract final class AiScript {
  static const question = '从图书馆走到东门，哪条路最快？';
  static const think = '用户在图书馆，目标是东门。校内有两条路：沿湖边小路，或者穿过教学楼。'
      '湖边小路平坦，约 850 米；教学楼那条近 120 米，但要上下两段台阶，下课时人多。'
      '现在是下午四点，正赶上下课。综合来看湖边小路更稳。';
  static const answer = '建议走湖边小路，步行大约 11 分钟。\n\n出图书馆南门后左转，沿湖边一直走到尽头，看到体育馆再右转就是东门。'
      '穿教学楼那条路更近一些，但现在正好下课，楼梯上人多，反而更慢。';

  static List<String> chunks(String s) {
    final out = <String>[];
    var i = 0, k = 0;
    while (i < s.length) {
      var n = 2 + (k * 7 + 3) % 5;
      if (i + n < s.length && (s.codeUnitAt(i + n - 1) & 0xFC00) == 0xD800) n++;
      out.add(s.substring(i, (i + n).clamp(0, s.length)));
      i += n;
      k++;
    }
    return out;
  }

  static Duration gap(int k) => Duration(milliseconds: 60 + (k * 37) % 80);
}

enum _Phase { thinking, answering, done, stopped }

class AiDemo extends StatefulWidget {
  const AiDemo({super.key});
  @override
  State<AiDemo> createState() => _AiDemoState();
}

class _AiDemoState extends State<AiDemo> {
  final _scroll = ScrollController();
  var _phase = _Phase.thinking;
  var _think = '', _answer = '';
  var _expanded = true;
  var _seconds = 0;
  int _run = 0;

  @override
  void initState() {
    super.initState();
    _start();
  }

  @override
  void dispose() {
    _run++;
    _scroll.dispose();
    super.dispose();
  }

  Future<void> _start() async {
    final run = ++_run;
    setState(() {
      _phase = _Phase.thinking;
      _think = '';
      _answer = '';
      _expanded = true;
    });
    final watch = Stopwatch()..start();
    bool alive() => mounted && run == _run && _phase != _Phase.stopped;
    await Future<void>.delayed(const Duration(milliseconds: 400));
    for (final (k, piece) in AiScript.chunks(AiScript.think).indexed) {
      if (!alive()) return;
      setState(() => _think += piece);
      await Future<void>.delayed(AiScript.gap(k));
    }
    if (!alive()) return;
    setState(() {
      _seconds = (watch.elapsedMilliseconds / 1000).ceil();
      _phase = _Phase.answering;
    });
    await Future<void>.delayed(const Duration(milliseconds: 300));
    for (final (k, piece) in AiScript.chunks(AiScript.answer).indexed) {
      if (!alive()) return;
      setState(() => _answer += piece);
      await Future<void>.delayed(AiScript.gap(k));
    }
    if (alive()) setState(() => _phase = _Phase.done);
  }

  @override
  Widget build(BuildContext context) {
    final pad = MediaQuery.paddingOf(context);
    final title = switch (_phase) {
      _Phase.thinking => '深度思考中…',
      _Phase.stopped when _answer.isEmpty => '思考已停止',
      _ => '已深度思考（用时 $_seconds 秒）',
    };
    final busy = _phase == _Phase.thinking || _phase == _Phase.answering;
    return ColoredBox(color: CoTokens.color.bg.resolve(context), child: Stack(children: [
      ListView(controller: _scroll, padding: EdgeInsets.fromLTRB(16, pad.top + CoTokens.topBar.height + 8, 16, pad.bottom + CoTokens.list.listBottomPadding), children: [
        const CoChatBubble(text: AiScript.question, mine: true),
        const SizedBox(height: 16),
        CoThinkingSection(text: _think, expanded: _expanded, title: title, onExpandedChange: (v) => setState(() => _expanded = v)),
        if (_answer.isNotEmpty) Padding(padding: const EdgeInsets.fromLTRB(4, 12, 4, 0), child: CoStreamingText(_answer)),
        const SizedBox(height: 24),
        Align(alignment: Alignment.centerLeft, child: busy
          ? CoButton(text: '停止', type: CoButtonType.secondary, size: CoButtonSize.small, onPressed: () => setState(() => _phase = _Phase.stopped))
          : CoButton(text: '重新生成', type: CoButtonType.secondary, size: CoButtonSize.small, onPressed: _start)),
      ]),
      Align(alignment: Alignment.topCenter, child: CoTopBar(title: '流式文本与思考过程', controller: _scroll,
        navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop()))),
    ]));
  }
}
