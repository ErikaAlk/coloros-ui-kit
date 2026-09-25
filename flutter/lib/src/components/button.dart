import 'dart:async';

import 'package:flutter/gestures.dart';
import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _b = CoTokens.button;

enum CoButtonType { primary, secondary, transparent }

enum CoButtonSize { large, small }

/// ColorOS 17 按钮（COUIButton，spec 05 §1）。胶囊形；系统材质开着时底色由材质提供，否则实色 + 按压蒙层。
/// 跟手动画三单元全开（与 COUIButton 一致）。触控高度照 COUI：大 44dp、小 28dp。
class CoButton extends StatelessWidget {
  const CoButton({super.key, required this.text, required this.onPressed, this.type = CoButtonType.primary, this.size = CoButtonSize.large, this.textColor});

  final String text;
  final VoidCallback? onPressed;
  final CoButtonType type;
  final CoButtonSize size;
  final Color? textColor;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final enabled = onPressed != null;
    final large = size == CoButtonSize.large;
    final primary = CoThemeColor.of(context).primary.of(dark);
    final bg = switch (type) {
      CoButtonType.primary => enabled ? primary : primary.withAlpha(_b.disabledAlpha),
      CoButtonType.secondary => (enabled ? _b.secondaryBg : _b.secondaryDisabledBg).of(dark),
      CoButtonType.transparent => _b.transparentBg,
    };
    final fg =
        (enabled ? textColor : null) ??
        switch (type) {
          CoButtonType.primary => enabled ? c.onPrimary.of(dark) : _b.onPrimaryDisabled.of(dark),
          CoButtonType.secondary => enabled ? c.label1.of(dark) : _b.secondaryTextDisabled.of(dark),
          CoButtonType.transparent => enabled ? const Color(0xFFFFFFFF) : _b.transparentTextDisabled,
        };
    final preset = switch (type) {
      CoButtonType.primary => CoMaterialPreset.primaryButton,
      CoButtonType.secondary => CoMaterialPreset.secondaryButton,
      CoButtonType.transparent => CoMaterialPreset.transparentButton,
    };
    final spot = switch (type) {
      CoButtonType.primary => CoSpotlightSpec.opaqueMedium1,
      CoButtonType.secondary => CoSpotlightSpec.opaqueMedium2,
      CoButtonType.transparent => CoSpotlightSpec.transparentMedium1,
    };
    final t = large ? _b.largeText : _b.smallText;
    final label = Padding(
      padding: EdgeInsets.symmetric(horizontal: large ? _b.largePaddingH : _b.smallPaddingH, vertical: large ? _b.largePaddingV : _b.smallPaddingV),
      child: Text(
        text,
        maxLines: large ? 1 : 2,
        overflow: TextOverflow.ellipsis,
        textAlign: TextAlign.center,
        // 字号跟随系统缩放，但封顶 1.35 倍（COUIChangeTextUtil G4）
        textScaler: MediaQuery.textScalerOf(context).clamp(maxScaleFactor: _b.fontScaleMax),
        style: t.toTextStyle(color: fg),
      ),
    );

    return Semantics(
      button: true,
      enabled: enabled,
      child: CoTouchMotion(
        enabled: enabled,
        child: GestureDetector(
          onTap: onPressed,
          behavior: HitTestBehavior.opaque,
          child: ConstrainedBox(
            constraints: BoxConstraints(minHeight: large ? _b.largeHeight : _b.smallHeight, minWidth: large ? _b.largeMinWidth : _b.smallMinWidth),
            child: CoMaterialSurface(
              preset: preset,
              fallbackColor: bg,
              shape: coCapsuleShape,
              spotlight: enabled ? spot : null,
              enabled: enabled,
              child: ValueListenableBuilder(
                valueListenable: CoNative.materialState,
                // 材质开启时（系统或自绘）COUI 关闭按压蒙层，由光斑反馈（spec 05）
                builder: (context, s, child) => s.materialOff ? CoPressMask(shape: coCapsuleShape, child: child!) : child!,
                child: Center(widthFactor: 1, heightFactor: 1, child: label),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// COUIMaskEffectDrawable 的按压蒙层：弹簧 (0, 0.3)，松手时若进度不足 70% 先补到 70% 再淡出。
///
/// 按下后等 [kPressTimeout] 才显示，手指移动超过 [kTouchSlop] 就取消、直接淡出不补：
/// 否则在列表里一滑，手指落下的那一行就闪一下（和 Android 在滚动容器里延迟按压态同一规则）。
class CoPressMask extends StatefulWidget {
  const CoPressMask({super.key, required this.shape, required this.child});

  final ShapeBorder shape;
  final Widget child;

  @override
  State<CoPressMask> createState() => _CoPressMaskState();
}

class _CoPressMaskState extends State<CoPressMask> with SingleTickerProviderStateMixin {
  late final _a = AnimationController.unbounded(vsync: this);
  Timer? _pending;
  Offset? _down;

  Future<void> _to(double v) => _a.animateWith(SpringSimulation(_b.pressMask.description, _a.value, v, _a.velocity));

  void _onDown(PointerDownEvent e) {
    _down = e.position;
    _pending?.cancel();
    _pending = Timer(kPressTimeout, () {
      _pending = null;
      _to(1);
    });
  }

  void _onMove(PointerMoveEvent e) {
    final d = _down;
    if (d != null && (e.position - d).distance > kTouchSlop) _cancel();
  }

  void _onUp(PointerUpEvent e) {
    if (_down == null) return; // 已经因为滑动取消了
    _pending?.cancel();
    _pending = null;
    _down = null;
    _release();
  }

  void _cancel() {
    _pending?.cancel();
    _pending = null;
    _down = null;
    _to(0);
  }

  Future<void> _release() async {
    if (_a.value < _b.pressMaskMinProgress) await _to(_b.pressMaskMinProgress);
    await _to(0);
  }

  @override
  void dispose() {
    _pending?.cancel();
    _a.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final mask = CoTokens.color.press.resolve(context);
    return Listener(
      behavior: HitTestBehavior.translucent,
      onPointerDown: _onDown,
      onPointerMove: _onMove,
      onPointerUp: _onUp,
      onPointerCancel: (_) => _cancel(),
      child: AnimatedBuilder(
        animation: _a,
        builder: (context, child) => DecoratedBox(
          position: DecorationPosition.foreground,
          decoration: ShapeDecoration(
            shape: widget.shape,
            color: mask.withValues(alpha: mask.a * _a.value.clamp(0.0, 1.0)),
          ),
          child: child,
        ),
        child: widget.child,
      ),
    );
  }
}
