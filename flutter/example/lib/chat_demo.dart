import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:flutter/widgets.dart';

Widget _avatar(BuildContext context) => DecoratedBox(
  decoration: BoxDecoration(color: CoTokens.color.fill8.resolve(context), shape: BoxShape.circle),
  child: Center(child: Icon(Icons.person_outline, size: CoTokens.chat.headerAvatarSize, color: CoTokens.color.label2.resolve(context))));

class ChatDemo extends StatelessWidget {
  const ChatDemo({super.key});

  @override
  Widget build(BuildContext context) => ColoredBox(color: CoTokens.color.bg.resolve(context), child: SafeArea(child: Column(children: [
    CoTopBar(title: '私信', controller: null,
      navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop())),
    CoConversationRow(title: '小林', preview: '明天下午一起去拍照吧。', time: '15:42', note: '摄影社', unread: true,
      avatar: _avatar(context), onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => const _Conversation()))),
  ])));
}

class _Conversation extends StatefulWidget {
  const _Conversation();

  @override
  State<_Conversation> createState() => _ConversationState();
}

class _ConversationState extends State<_Conversation> {
  final _draft = TextEditingController();
  final _messages = <({String text, bool mine})>[
    (text: '明天下午一起去拍照吧。', mine: false),
    (text: '天气预报说下午会有阳光。', mine: false),
    (text: '好呀，我带相机。', mine: true),
    (text: '📷✨', mine: true),
  ];
  final _reactions = <int, String>{};
  int? _reply;

  @override
  void dispose() {
    _draft.dispose();
    super.dispose();
  }

  void _actions(int index) {
    showCoBottomSheet<void>(context, blur: true, builder: (sheet) => CoMessageActionPanel(
      emojis: const ['❤️', '👍', '😂', '😮', '😢', '🙏'],
      onReact: (emoji) {
        setState(() => _reactions[index] = emoji);
        Navigator.of(sheet).pop();
      },
      actions: [
        CoMessageAction('回复', (t) => Icon(Icons.reply, color: t), () {
          setState(() => _reply = index);
          Navigator.of(sheet).pop();
        }),
      ],
    ));
  }

  CoBubbleGroup _group(int index) {
    final mine = _messages[index].mine;
    final before = index > 0 && _messages[index - 1].mine == mine;
    final after = index + 1 < _messages.length && _messages[index + 1].mine == mine;
    return before ? (after ? CoBubbleGroup.middle : CoBubbleGroup.last) : (after ? CoBubbleGroup.first : CoBubbleGroup.single);
  }

  @override
  Widget build(BuildContext context) {
    final h = CoTokens.chat;
    final inset = MediaQuery.viewInsetsOf(context).bottom;
    return ColoredBox(color: CoTokens.color.bg.resolve(context), child: SafeArea(bottom: false, child: Column(children: [
      CoChatHeader(name: '小林', avatar: _avatar(context),
        navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop())),
      Expanded(child: ListView(reverse: true, padding: EdgeInsets.symmetric(horizontal: h.composerPaddingH, vertical: h.dividerPaddingV), children: [
        for (var index = _messages.length - 1; index >= 0; index--)
          Padding(padding: EdgeInsets.only(top: index == 0 ? 0 : coChatGap(_messages[index - 1].mine == _messages[index].mine)),
            child: CoChatBubble(text: _messages[index].text, mine: _messages[index].mine, group: _group(index),
              meta: _messages[index].mine ? '已发送' : '15:42',
              reactions: _reactions.containsKey(index) ? [CoReaction(_reactions[index]!, 1, mine: true)] : const [],
              onReactionTap: (_) => setState(() => _reactions.remove(index)),
              onReply: () => setState(() => _reply = index), onLongPress: () => _actions(index))),
        const CoChatDivider('今天'),
      ])),
      MediaQuery.removeViewInsets(context: context, removeBottom: true, child: CoChatComposer(controller: _draft,
        reply: _reply == null ? null : CoChatReply(sender: _messages[_reply!].mine ? '自己' : '小林', summary: _messages[_reply!].text,
          onCancel: () => setState(() => _reply = null)),
        onSend: () {
          final text = _draft.text.trim();
          if (text.isEmpty) return;
          setState(() {
            _messages.add((text: text, mine: true));
            _reply = null;
            _draft.clear();
          });
        })),
      SizedBox(height: inset),
    ])));
  }
}
