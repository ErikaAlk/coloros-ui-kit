import 'dart:ui' as ui;

import 'package:flutter/rendering.dart';
import 'package:flutter/widgets.dart';

import '../focus.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _i = CoTokens.input;

/// ColorOS 17 输入框（COUIInputView / COUIEditText 下划线式，spec 05 §10）。
/// [label] 空着且未聚焦时停在文字位置，聚焦或有内容时缩到 10sp 浮到上方（200ms）；聚焦时主题色下划线从左展开（250ms）。
/// [error] 非空时下划线与提示变错误色、文字横向抖动 450ms、下方显示错误说明。聚焦且有内容时右侧出现清除键。
/// 页面没有 Scaffold 时，要自己按 `MediaQuery.viewInsetsOf(context).bottom` 收缩滚动视口，聚焦时才会滚到键盘上方。
class CoTextField extends StatefulWidget {
  const CoTextField({
    super.key,
    required this.controller,
    this.label,
    this.error,
    this.enabled = true,
    this.obscureText = false,
    this.keyboardType,
    this.onChanged,
  });

  final TextEditingController controller;
  final String? label;
  final String? error;
  final bool enabled;
  final bool obscureText;
  final TextInputType? keyboardType;
  final ValueChanged<String>? onChanged;

  @override
  State<CoTextField> createState() => _CoTextFieldState();
}

class _CoTextFieldState extends State<CoTextField> with TickerProviderStateMixin, WidgetsBindingObserver {
  final _focus = FocusNode();
  final _outside = CoTapOutside();
  late final _float = AnimationController(vsync: this, duration: _i.hintDuration, value: widget.controller.text.isEmpty ? 0 : 1);
  late final _line = AnimationController(vsync: this, duration: _i.focusDuration);
  late final _shake = AnimationController(vsync: this, duration: _i.shakeDuration);

  bool get _floated => _focus.hasFocus || widget.controller.text.isNotEmpty;
  bool _focused = false;
  bool _revealing = false;

  @override
  void initState() {
    super.initState();
    _focus.addListener(_sync);
    widget.controller.addListener(_sync);
    WidgetsBinding.instance.addObserver(this);
  }

  void _sync() {
    _floated ? _float.forward() : _float.reverse();
    _focus.hasFocus ? _line.forward() : _line.reverse();
    if (_focus.hasFocus && !_focused) _reveal();
    _focused = _focus.hasFocus;
    setState(() {});
  }

  /// 聚焦期间把整块（文字、下划线、错误说明）滚进可见区。放在帧后执行：此时新的视口和错误说明都已布局。
  /// EditableText 自己滚光标时请求的区域由 [_RevealWhole] 扩成整块，两边的目标一致。
  void _reveal() {
    if (_revealing) return;
    _revealing = true;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _revealing = false;
      if (!mounted || !_focus.hasFocus) return;
      context.findRenderObject()!.showOnScreen(duration: _i.revealDuration, curve: Curves.fastOutSlowIn);
    });
  }

  /// 窗口指标变了（键盘升降、旋转、分屏）：滚动视口随之变化。按窗口判断，宿主用 Scaffold 收缩正文（正文拿到的 viewInsets 为 0）
  /// 或自己按 viewInsets 收缩视口都会收到。
  @override
  void didChangeMetrics() {
    if (_focus.hasFocus) _reveal();
  }

  @override
  void didUpdateWidget(CoTextField old) {
    super.didUpdateWidget(old);
    if (old.error == null && widget.error != null) _shake.forward(from: 0);
    if (old.error != widget.error && _focus.hasFocus) _reveal();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    widget.controller.removeListener(_sync);
    _focus.dispose();
    _float.dispose();
    _line.dispose();
    _shake.dispose();
    super.dispose();
  }

  // 抖动关键帧 0 → −1 → 0.5 → −0.5 → 0（83 / 133 / 117 / 117ms）
  double _shakeAt(double t) {
    const k = [0.0, -1.0, 0.5, -0.5, 0.0], ts = [0.0, 83.0, 216.0, 333.0, 450.0];
    final ms = t * 450;
    for (var i = 0; i < 4; i++) {
      if (ms <= ts[i + 1]) return ui.lerpDouble(k[i], k[i + 1], (ms - ts[i]) / (ts[i + 1] - ts[i]))!;
    }
    return 0;
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final enhanced = CoTheme.enhancedReadabilityOf(context);
    final hintSize = enhanced ? CoTokens.readability.input.hintFloatSize : _i.hintFloatSize;
    final errorSize = enhanced ? CoTokens.readability.input.errorTextSize : _i.errorTextSize;
    final error = widget.error;
    final errorColor = c.error.of(dark);
    final accent = error != null ? errorColor : CoThemeColor.of(context).primary.of(dark);
    final textColor = widget.enabled ? c.label1.of(dark) : _i.textDisabled.of(dark);
    final hasLabel = widget.label != null;
    final textTop = hasLabel ? _i.hintTop + 15 : _i.paddingV;
    return Semantics(
      textField: true,
      label: widget.label,
      hint: error,
      child: _RevealWhole(child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, mainAxisSize: MainAxisSize.min, children: [
        AnimatedBuilder(
          animation: Listenable.merge([_float, _shake]),
          builder: (context, _) {
            final f = const Cubic(0.3, 0, 0.1, 1).transform(_float.value);
            return Transform.translate(
              offset: Offset(_shakeAt(_shake.value) * _i.shakeAmplitude, 0),
              child: Stack(children: [
                Padding(
                  padding: EdgeInsets.only(top: textTop, bottom: _i.paddingV),
                  child: Row(children: [
                    Expanded(
                      child: EditableText(
                        controller: widget.controller,
                        focusNode: _focus,
                        readOnly: !widget.enabled,
                        obscureText: widget.obscureText,
                        keyboardType: widget.keyboardType,
                        onChanged: widget.onChanged,
                        style: TextStyle(fontSize: _i.textSize, color: textColor),
                        cursorColor: accent,
                        backgroundCursorColor: c.label3.of(dark),
                        selectionColor: accent.withValues(alpha: 0.3),
                        onTapOutside: _outside.down,
                        onTapUpOutside: (e) => _outside.up(e, _focus),
                      ),
                    ),
                    if (_focus.hasFocus && widget.controller.text.isNotEmpty && widget.enabled) ...[
                      SizedBox(width: _i.clearGap),
                      Semantics(
                        button: true,
                        label: '清除',
                        child: GestureDetector(
                          onTap: () {
                            widget.controller.clear();
                            widget.onChanged?.call('');
                          },
                          child: CustomPaint(size: Size.square(_i.clearSize), painter: _ClearPainter(c.label2.of(dark))),
                        ),
                      ),
                    ],
                  ]),
                ),
                if (hasLabel)
                  IgnorePointer(
                    child: Padding(
                      // 提示：停在文字位置（正文字号）与浮到上方（10sp）之间插值
                      padding: EdgeInsets.only(top: ui.lerpDouble(_i.hintTop + 15, _i.hintTop - 2, f)!),
                      child: Text(widget.label!,
                          maxLines: 1,
                          style: TextStyle(fontSize: ui.lerpDouble(_i.textSize, hintSize, f), color: _floated && error != null ? errorColor : c.label2.of(dark))),
                    ),
                  ),
              ]),
            );
          },
        ),
        // 下划线：常态 1px；聚焦时 1dp 主题色从左向右展开
        AnimatedBuilder(
          animation: _line,
          builder: (context, _) => CustomPaint(
            size: Size(double.infinity, _i.lineFocusWidth),
            painter: _LinePainter(
              base: error != null ? errorColor : (widget.enabled ? _i.line : _i.lineDisabled).of(dark),
              accent: accent,
              progress: error != null ? 0 : const Cubic(0, 0, 0.1, 1).transform(_line.value),
              dpr: MediaQuery.devicePixelRatioOf(context),
            ),
          ),
        ),
        if (error != null)
          Padding(
            padding: EdgeInsets.symmetric(vertical: _i.errorGap),
            child: Text(error, style: TextStyle(fontSize: errorSize, color: errorColor)),
          ),
      ])),
    );
  }
}

/// 输入框里面发起的“滚进可见区”请求（EditableText 聚焦、输入、键盘升起时滚光标所在行）一律扩成整块输入框，
/// 下面的错误说明跟着一起滚进来。
class _RevealWhole extends SingleChildRenderObjectWidget {
  const _RevealWhole({required super.child});

  @override
  RenderObject createRenderObject(BuildContext context) => _RenderRevealWhole();
}

class _RenderRevealWhole extends RenderProxyBox {
  @override
  void showOnScreen({RenderObject? descendant, Rect? rect, Duration duration = Duration.zero, Curve curve = Curves.ease}) {
    final whole = Offset.zero & size;
    final asked = descendant == null ? rect ?? whole : MatrixUtils.transformRect(descendant.getTransformTo(this), rect ?? descendant.paintBounds);
    super.showOnScreen(rect: whole.expandToInclude(asked), duration: duration, curve: curve);
  }
}

class _LinePainter extends CustomPainter {
  _LinePainter({required this.base, required this.accent, required this.progress, required this.dpr});

  final Color base, accent;
  final double progress, dpr;

  @override
  void paint(Canvas canvas, Size size) {
    final y = size.height - 0.5 / dpr;
    canvas.drawLine(Offset(0, y), Offset(size.width, y), Paint()
      ..color = base
      ..strokeWidth = 1 / dpr);
    if (progress > 0) {
      canvas.drawLine(Offset(0, size.height / 2), Offset(size.width * progress, size.height / 2), Paint()
        ..color = accent
        ..strokeWidth = size.height);
    }
  }

  @override
  bool shouldRepaint(_LinePainter o) => o.base != base || o.accent != accent || o.progress != progress;
}

/// 清除键：圆底上一个 ×（自绘）。
class _ClearPainter extends CustomPainter {
  _ClearPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero);
    canvas.drawCircle(c, size.shortestSide / 2, Paint()..color = color.withValues(alpha: color.a * 0.35));
    final r = size.shortestSide * 0.18;
    final p = Paint()
      ..color = color
      ..strokeWidth = 1.5
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(c - Offset(r, r), c + Offset(r, r), p);
    canvas.drawLine(c + Offset(r, -r), c - Offset(r, -r), p);
  }

  @override
  bool shouldRepaint(_ClearPainter o) => o.color != color;
}
