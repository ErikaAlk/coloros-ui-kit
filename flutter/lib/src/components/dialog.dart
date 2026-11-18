import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../card_spacing.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../window_material.dart';
import 'button.dart';

final _d = CoTokens.dialog;

enum CoDialogPlacement { bottom, center }

enum CoDialogButtonRole { normal, recommended, danger }

class CoDialogButton {
  const CoDialogButton(this.text, {this.role = CoDialogButtonRole.normal, this.onPressed});

  final String text;
  final CoDialogButtonRole role;
  final VoidCallback? onPressed;
}

/// ColorOS 17 对话框（COUIAlertDialogBuilder，spec 04 §1）。默认底部浮卡（COUI 的构造默认 BottomWarning），可选居中。
/// 卡片是窗口类材质 + 软件边缘光；里面的按钮走软件材质模式。点按钮先关闭再回调。
Future<T?> showCoDialog<T>(
  BuildContext context, {
  String? title,
  String? message,
  Widget? content,
  List<CoDialogButton> buttons = const [],
  CoDialogPlacement placement = CoDialogPlacement.bottom,
  bool barrierDismissible = true,
}) {
  final dark = CoTheme.darkOf(context);
  return Navigator.of(context).push<T>(_CoDialogRoute<T>(
    dark: dark,
    placement: placement,
    dismissible: barrierDismissible,
    builder: (context) => _DialogCard(title: title, message: message, content: content, buttons: buttons),
  ));
}

class _CoDialogRoute<T> extends PopupRoute<T> {
  _CoDialogRoute({required this.dark, required this.placement, required this.dismissible, required this.builder});

  final bool dark;
  final CoDialogPlacement placement;
  final bool dismissible;
  final WidgetBuilder builder;
  late final _progress = CurvedAnimation(parent: animation!, curve: _d.enterCurve.curve, reverseCurve: _d.exitCurve.curve.flipped);
  double? _exitScaleProgress;

  @override
  bool didPop(T? result) {
    _exitScaleProgress = _progress.value;
    return super.didPop(result);
  }

  @override
  void dispose() {
    _progress.dispose();
    super.dispose();
  }

  @override
  Color? get barrierColor => Color.fromRGBO(0, 0, 0, _d.dim.of(dark));

  @override
  bool get barrierDismissible => dismissible;

  @override
  String? get barrierLabel => '关闭对话框';

  @override
  Duration get transitionDuration => _d.enterDuration;

  @override
  Duration get reverseTransitionDuration => placement == CoDialogPlacement.center ? _d.exitDurationCenter : _d.exitDurationBottom;

  @override
  Widget buildPage(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation) {
    final mq = MediaQuery.of(context);
    final card = ConstrainedBox(
      constraints: BoxConstraints(maxWidth: _d.maxWidth, maxHeight: _d.maxHeight),
      child: Semantics(scopesRoute: true, namesRoute: true, explicitChildNodes: true, child: builder(context)),
    );
    return Padding(
      // 左右 16dp；底部 32dp 加导航条高度（与 Compose 版相同）
      // 键盘弹起时整张卡随键盘上移（viewInsets 逐帧跟随系统键盘动画），收起时回到导航条上方
      padding: EdgeInsets.fromLTRB(_d.insetH, mq.viewPadding.top + _d.insetBottom, _d.insetH, math.max(mq.viewPadding.bottom, mq.viewInsets.bottom) + _d.insetBottom),
      child: Align(
        alignment: placement == CoDialogPlacement.center ? Alignment.center : Alignment.bottomCenter,
        child: AnimatedBuilder(
          animation: _progress,
          child: card,
          builder: (context, child) {
            final p = _progress.value;
            if (placement == CoDialogPlacement.center) {
              return Opacity(opacity: p, child: Transform.scale(scale: _d.enterScale + (1 - _d.enterScale) * (_exitScaleProgress ?? p), child: child));
            }
            final remaining = 1 - p;
            return Transform.translate(offset: Offset(0, remaining * _d.insetBottom),
                child: FractionalTranslation(translation: Offset(0, remaining), child: child));
          },
        ),
      ),
    );
  }

}

class _DialogCard extends StatelessWidget {
  const _DialogCard({this.title, this.message, this.content, required this.buttons});

  final String? title;
  final String? message;
  final Widget? content;
  final List<CoDialogButton> buttons;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return CoWindowSurface(
      kind: CoWindowKind.dialog,
      radius: _d.cornerRadius,
      weight: _d.cornerWeight,
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          if (title != null)
            Padding(
              padding: EdgeInsets.fromLTRB(_d.paddingH, _d.titleTop, _d.paddingH, _d.titleBottom),
              child: Text(title!,
                  textAlign: TextAlign.center,
                  style: TextStyle(fontSize: _d.titleSize, height: _d.titleLineHeight / _d.titleSize, fontWeight: FontWeight.w600, color: c.label1.of(dark))),
            ),
          if (message != null)
            Padding(
              padding: EdgeInsets.fromLTRB(_d.paddingH, title == null ? _d.titleTop : 0, _d.paddingH, _d.messageBottom),
              child: Text(message!,
                  textAlign: TextAlign.center,
                  style: TextStyle(fontSize: _d.messageSize, height: _d.messageLineHeight / _d.messageSize, color: c.label2.of(dark))),
            ),
          if (content != null) CoNoCardZone(name: '对话框', child: content!),
          if (buttons.isNotEmpty)
            Padding(
              padding: EdgeInsets.fromLTRB(_d.buttonBarH, _d.buttonBarTop, _d.buttonBarH, _d.buttonBarBottom),
              child: _ButtonBar(buttons),
            ),
        ],
      ),
    );
  }
}

/// 恰好 2 个按钮时并排，任一文字放不下就竖排；1 或 3 个按钮竖排（COUIButtonBarLayout）。
class _ButtonBar extends StatelessWidget {
  const _ButtonBar(this.buttons);

  final List<CoDialogButton> buttons;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    Widget button(CoDialogButton b) => CoButton(
          text: b.text,
          type: b.role == CoDialogButtonRole.recommended ? CoButtonType.primary : CoButtonType.secondary,
          textColor: switch (b.role) {
            CoDialogButtonRole.danger => _d.buttonTextDanger.of(dark),
            CoDialogButtonRole.normal => CoThemeColor.of(context).primaryText.of(dark), // = buttonTextColor（蓝主题下的值）
            CoDialogButtonRole.recommended => null,
          },
          onPressed: () {
            Navigator.of(context).pop();
            b.onPressed?.call();
          },
        );
    return LayoutBuilder(builder: (context, box) {
      final half = (box.maxWidth - _d.buttonGap) / 2;
      final bt = CoTokens.button;
      final scaler = MediaQuery.textScalerOf(context).clamp(maxScaleFactor: bt.fontScaleMax);
      double need(CoDialogButton b) {
        final tp = TextPainter(text: TextSpan(text: b.text, style: TextStyle(fontSize: bt.largeText.size)), textScaler: scaler, textDirection: TextDirection.ltr)..layout();
        return math.max(bt.largeMinWidth, tp.width + bt.largePaddingH * 2);
      }

      if (buttons.length == 2 && buttons.every((b) => need(b) <= half)) {
        return Row(children: [
          Expanded(child: button(buttons[0])),
          SizedBox(width: _d.buttonGap),
          Expanded(child: button(buttons[1])),
        ]);
      }
      return Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        for (var i = 0; i < buttons.length; i++) ...[
          if (i > 0) SizedBox(height: _d.buttonGap),
          button(buttons[i]),
        ],
      ]);
    });
  }
}
