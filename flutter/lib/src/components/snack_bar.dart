import 'dart:async';

import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _n = CoTokens.snackBar;

/// 在当前页面底部显示一条 ColorOS 17 Snackbar（COUISnackBar，spec 04 §4），[CoTokens.snackBar] 的时长后自动消失。
/// 普通浮层（不是窗口）、底部居中、不用模糊；单行为胶囊，多行圆角 16dp。进场 0.8→1 同时淡入 (0, 0.3)，出场反向 (0, 0.25)。
void showCoSnackBar(BuildContext context, String text, {String? actionText, VoidCallback? onAction}) {
  final overlay = Overlay.of(context);
  late final OverlayEntry entry;
  entry = OverlayEntry(builder: (_) => _SnackBar(text: text, actionText: actionText, onAction: onAction, onDone: () => entry.remove()));
  overlay.insert(entry);
}

class _SnackBar extends StatefulWidget {
  const _SnackBar({required this.text, this.actionText, this.onAction, required this.onDone});

  final String text;
  final String? actionText;
  final VoidCallback? onAction;
  final VoidCallback onDone;

  @override
  State<_SnackBar> createState() => _SnackBarState();
}

class _SnackBarState extends State<_SnackBar> with SingleTickerProviderStateMixin {
  late final _s = CoSprings(this)..addListener(_onTick);
  late final _p = _s.add(0);
  Timer? _timer;
  bool _leaving = false;

  @override
  void initState() {
    super.initState();
    _p.animateTo(1, _n.enter);
    _timer = Timer(_n.duration, _leave);
  }

  void _leave() {
    if (_leaving) return;
    _leaving = true;
    _p.animateTo(0, _n.exit);
  }

  void _onTick() {
    if (_leaving && _p.value <= 0.001) widget.onDone();
  }

  @override
  void dispose() {
    _timer?.cancel();
    _s.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final style = TextStyle(fontSize: _n.textSize, fontWeight: FontWeight.w500, color: c.label1.of(dark));
    return Positioned(
      left: 16,
      right: 16,
      bottom: MediaQuery.viewPaddingOf(context).bottom + _n.marginBottom,
      child: Center(
        child: AnimatedBuilder(
          animation: _s,
          builder: (context, child) => Opacity(
            opacity: _p.value.clamp(0.0, 1.0),
            child: Transform.scale(scale: _n.scaleFrom + (1 - _n.scaleFrom) * _p.value, child: child),
          ),
          child: Semantics(
            liveRegion: true,
            child: LayoutBuilder(builder: (context, box) {
              // 单行胶囊、多行圆角 16dp：按文字能否一行排下决定
              final tp = TextPainter(text: TextSpan(text: widget.text, style: style), textDirection: TextDirection.ltr, maxLines: 1)
                ..layout(maxWidth: box.maxWidth - 2 * _n.paddingH - (widget.actionText != null ? _n.actionMaxWidth + 16 : 0));
              final shape = tp.didExceedMaxLines ? RoundedSuperellipseBorder(borderRadius: BorderRadius.circular(_n.multiLineRadius)) : coCapsuleShape;
              return DecoratedBox(
                decoration: ShapeDecoration(
                  color: _n.bg.of(dark),
                  shape: shape,
                  shadows: [BoxShadow(color: _n.shadowColor.withValues(alpha: 0.12), blurRadius: _n.shadowElevation, offset: const Offset(0, 4))],
                ),
                child: Padding(
                  padding: EdgeInsets.symmetric(horizontal: _n.paddingH, vertical: _n.paddingV),
                  child: Row(mainAxisSize: MainAxisSize.min, children: [
                    Flexible(child: Text(widget.text, style: style)),
                    if (widget.actionText != null) ...[
                      const SizedBox(width: 16),
                      ConstrainedBox(
                        constraints: BoxConstraints(maxWidth: _n.actionMaxWidth),
                        child: GestureDetector(
                          onTap: () {
                            widget.onAction?.call();
                            _leave();
                          },
                          child: Text(widget.actionText!, maxLines: 1, overflow: TextOverflow.ellipsis, style: style.copyWith(color: CoThemeColor.of(context).primaryText.of(dark))),
                        ),
                      ),
                    ],
                  ]),
                ),
              );
            }),
          ),
        ),
      ),
    );
  }
}
