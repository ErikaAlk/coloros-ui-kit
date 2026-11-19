import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:flutter/widgets.dart';

/// 私信：会话列表 → 会话页。布局交互参考 X 私信，视觉用 COUI（spec 10）。

const _gradients = [
  [Color(0xFFFC466B), Color(0xFF3F5EFB)],
  [Color(0xFF11998E), Color(0xFF38EF7D)],
  [Color(0xFFF7971E), Color(0xFFFFD200)],
  [Color(0xFF8E2DE2), Color(0xFF4A00E0)],
  [Color(0xFF2193B0), Color(0xFF6DD5ED)],
];

Widget _avatar(int i) => DecoratedBox(decoration: BoxDecoration(gradient: LinearGradient(colors: _gradients[i % _gradients.length])));

typedef _Thread = ({String name, String? note, String preview, String time, bool unread});

const _threads = <_Thread>[
  (name: '小林', note: '摄影社', preview: '好，那我带咖啡', time: '15:42', unread: true),
  (name: '周末看展小组', note: null, preview: '阿杰：九点门口见', time: '14:08', unread: true),
  (name: '陈老师', note: null, preview: '作业已经批改完了，明天课上讲。', time: '昨天', unread: false),
  (name: '小周', note: '室友', preview: '[图片]', time: '星期一', unread: false),
  (name: '快递驿站', note: null, preview: '您的包裹已到 3 号柜，取件码 4821', time: '11月12日', unread: false),
];

Widget Function(Color) _icon(IconData d) => (t) => Icon(d, size: CoTokens.topBar.iconSize, color: t);

class ChatDemo extends StatefulWidget {
  const ChatDemo({super.key});

  @override
  State<ChatDemo> createState() => _ChatDemoState();
}

class _ChatDemoState extends State<ChatDemo> {
  final _scroll = ScrollController();

  @override
  void dispose() {
    _scroll.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final top = MediaQuery.paddingOf(context).top;
    return ColoredBox(
      color: CoTokens.color.bg.resolve(context),
      child: Stack(children: [
        // 会话行是平铺列表（spec 10 §8），内容从顶栏下面滚过
        ListView(
          controller: _scroll,
          padding: EdgeInsets.only(top: top + CoTokens.topBar.largeTitleHeight, bottom: MediaQuery.paddingOf(context).bottom + CoTokens.list.listBottomPadding),
          children: [
            for (final (i, t) in _threads.indexed)
              CoConversationRow(title: t.name, note: t.note, preview: t.preview, time: t.time, unread: t.unread, avatar: _avatar(i),
                onTap: () => Navigator.of(context).push(CoPageRoute<void>(builder: (_) => _Conversation(name: t.name, avatar: i)))),
          ],
        ),
        Align(alignment: Alignment.topCenter, child: CoTopBar(
          title: '私信', controller: _scroll, largeTitle: true,
          navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop()),
          actions: [CoBarAction(semanticLabel: '新建私信', icon: _icon(Icons.edit_outlined), onTap: () {})],
        )),
      ]),
    );
  }
}

class _Message {
  _Message(this.text, this.mine, {this.meta, this.media = false, List<CoReaction>? reactions}) : reactions = reactions ?? [];
  final String text;
  final bool mine, media;
  final String? meta;
  final List<CoReaction> reactions;
}

class _Conversation extends StatefulWidget {
  const _Conversation({required this.name, required this.avatar});
  final String name;
  final int avatar;

  @override
  State<_Conversation> createState() => _ConversationState();
}

class _ConversationState extends State<_Conversation> {
  final _draft = TextEditingController();
  final _scroll = ScrollController();
  final _composerKey = GlobalKey();
  double _composerHeight = 0;
  bool _awayFromBottom = false;
  _Message? _reply;
  final _messages = [
    _Message('周末去看展吗？', false),
    _Message('新开的那个光影展，听说排队要一小时', false),
    _Message('', false, media: true),
    _Message('去！', true),
    _Message('我早上九点能到，先去排队', true, reactions: [const CoReaction('👍', 1)]),
    _Message('🥳🥳🥳', true, meta: '已读'),
    _Message('好，那我带咖啡', false, reactions: [const CoReaction('❤️', 2, mine: true), const CoReaction('😂', 1)]),
    _Message('😎', false),
  ];

  @override
  void initState() {
    super.initState();
    _scroll.addListener(() {
      // 列表倒序：offset 0 就是最底部
      final away = _scroll.hasClients && _scroll.offset > CoTokens.chat.jumpGap;
      if (away != _awayFromBottom) setState(() => _awayFromBottom = away);
    });
  }

  @override
  void dispose() {
    _draft.dispose();
    _scroll.dispose();
    super.dispose();
  }

  void _measureComposer() {
    final box = _composerKey.currentContext?.findRenderObject() as RenderBox?;
    if (box == null || !box.hasSize || (box.size.height - _composerHeight).abs() < 0.5) return;
    setState(() => _composerHeight = box.size.height);
  }

  void _send() {
    final text = _draft.text.trim();
    if (text.isEmpty) return;
    setState(() {
      _messages.add(_Message(text, true));
      _reply = null;
      _draft.clear();
    });
    if (_scroll.hasClients) _scroll.animateTo(0, duration: CoTokens.expandableList.duration, curve: CoTokens.expandableList.ease.curve);
  }

  void _actions(int index) {
    showCoBottomSheet<void>(context, blur: true, builder: (sheet) => CoMessageActionPanel(
      emojis: const ['❤️', '👍', '🎉', '🔥', '🤠', '💯', '🤔', '😭', '😂', '👎', '😮'],
      onReact: (emoji) {
        setState(() => _messages[index].reactions.add(CoReaction(emoji, 1, mine: true)));
        Navigator.of(sheet).pop();
      },
      onMoreEmoji: () {},
      moreIcon: (t) => Icon(Icons.add, color: t),
      actions: [
        CoMessageAction('回复', (t) => Icon(Icons.reply, color: t), () {
          setState(() => _reply = _messages[index]);
          Navigator.of(sheet).pop();
        }),
        CoMessageAction('复制', (t) => Icon(Icons.copy, color: t), () => Navigator.of(sheet).pop()),
        CoMessageAction('仅删除我的', (t) => Icon(Icons.delete_outline, color: t), () {
          setState(() => _messages.removeAt(index));
          Navigator.of(sheet).pop();
        }, danger: true),
      ],
    ));
  }

  CoBubbleGroup _group(int i) {
    final mine = _messages[i].mine;
    final before = i > 0 && _messages[i - 1].mine == mine && !_messages[i - 1].media;
    final after = i + 1 < _messages.length && _messages[i + 1].mine == mine && !_messages[i + 1].media;
    return before ? (after ? CoBubbleGroup.middle : CoBubbleGroup.last) : (after ? CoBubbleGroup.first : CoBubbleGroup.single);
  }

  Widget _message(int i) {
    final m = _messages[i];
    if (m.media) {
      return CoChatMedia(mine: m.mine, onLongPress: () => _actions(i), child: const SizedBox(height: 200,
        child: DecoratedBox(decoration: BoxDecoration(gradient: LinearGradient(colors: [Color(0xFF2193B0), Color(0xFF6DD5ED)])))));
    }
    return CoChatBubble(text: m.text, mine: m.mine, group: _group(i), meta: m.meta, reactions: m.reactions,
      onReactionTap: (r) => setState(() => m.reactions.remove(r)),
      onReply: () => setState(() => _reply = m), onLongPress: () => _actions(i));
  }

  @override
  Widget build(BuildContext context) {
    final h = CoTokens.chat, t = CoTokens.topBar;
    final top = MediaQuery.paddingOf(context).top + t.height + h.headerNameHeight;
    WidgetsBinding.instance.addPostFrameCallback((_) => _measureComposer());
    return ColoredBox(
      color: CoTokens.color.bg.resolve(context),
      child: Stack(children: [
        // 列表铺满整页：从顶部的渐变模糊和底部的输入栏后面滚过，输入栏下面不垫实色（spec 10 §1）
        Positioned.fill(child: ListView(
          controller: _scroll,
          reverse: true,
          padding: EdgeInsets.fromLTRB(h.composerPaddingH, top + 8, h.composerPaddingH, _composerHeight + h.jumpGap),
          children: [
            const Align(alignment: Alignment.centerLeft, child: Padding(padding: EdgeInsets.only(top: 12), child: CoTypingIndicator())),
            for (var i = _messages.length - 1; i >= 0; i--)
              Padding(padding: EdgeInsets.only(top: i == 0 ? 0 : coChatGap(_messages[i - 1].mine == _messages[i].mine)), child: _message(i)),
            const CoChatDivider('今天'),
          ],
        )),
        Positioned(left: 0, right: 0, bottom: 0, child: Column(key: _composerKey, mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.end, children: [
          // 回到底部：往上翻过才出现（同 X）
          if (_awayFromBottom) Padding(padding: EdgeInsets.only(right: h.composerPaddingH),
            child: CoChatRoundButton(CoBarAction(semanticLabel: '回到底部', icon: (c) => CoDownIcon(c),
              onTap: () => _scroll.animateTo(0, duration: CoTokens.expandableList.duration, curve: CoTokens.expandableList.ease.curve)))),
          CoChatComposer(
            controller: _draft,
            onSend: _send,
            attach: CoBarAction(semanticLabel: '附件', icon: _icon(Icons.add), onTap: () {}),
            voice: CoBarAction(semanticLabel: '语音', icon: _icon(Icons.mic_none), onTap: () {}),
            reply: _reply == null ? null : CoChatReply(sender: _reply!.mine ? '自己' : widget.name, summary: _reply!.media ? '图片' : _reply!.text,
              onCancel: () => setState(() => _reply = null)),
          ),
        ])),
        Align(alignment: Alignment.topCenter, child: CoChatHeader(
          name: widget.name, avatar: _avatar(widget.avatar),
          navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop()),
          actions: [CoBarAction(semanticLabel: '更多', icon: _icon(Icons.more_vert), onTap: () {})],
        )),
      ]),
    );
  }
}
