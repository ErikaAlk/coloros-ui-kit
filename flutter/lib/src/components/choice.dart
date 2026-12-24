import 'package:flutter/widgets.dart';

import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart' show CoPressMask;
import 'checkbox.dart';
import 'dialog.dart';

final _q = CoTokens.choice;

/// 单选圆（coui_btn_radio，spec 04 §1.1）：24dp；选中为主题色实心圆，圆心取 onPrimary，未选中为 1.3dp 描边圆（label3，禁用 label4）。
/// [onTap] 为 null 时只画、不接点击（放在整行可选的行里）。
class CoRadio extends StatelessWidget {
  const CoRadio({super.key, required this.selected, this.onTap, this.enabled = true});

  final bool selected;
  final VoidCallback? onTap;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final tc = CoThemeColor.of(context);
    final on = (enabled ? tc.primary : tc.primaryDisabled).of(dark);
    final off = (enabled ? CoTokens.color.label3 : CoTokens.color.label4).of(dark);
    final dot = TweenAnimationBuilder<double>(
      tween: Tween(end: selected ? 1 : 0),
      duration: Duration(milliseconds: (_q.radioSpring.response * 1000).round()),
      curve: Curves.easeOut,
      builder: (context, t, _) => CustomPaint(size: Size.square(_q.radioSize), painter: _RadioPainter(t, on, off, tc.onPrimary.resolve(context))),
    );
    if (onTap == null) return dot;
    return Semantics(
      inMutuallyExclusiveGroup: true,
      checked: selected,
      enabled: enabled,
      child: GestureDetector(behavior: HitTestBehavior.opaque, onTap: enabled ? onTap : null, child: dot),
    );
  }
}

class _RadioPainter extends CustomPainter {
  _RadioPainter(this.t, this.on, this.off, this.dot);

  final double t;
  final Color on, off, dot;

  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero);
    if (t < 1) {
      canvas.drawCircle(c, _q.radioOffRadius, Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = _q.radioStroke
        ..color = off.withValues(alpha: off.a * (1 - t)));
    }
    if (t > 0) {
      canvas.drawCircle(c, _q.radioOuter, Paint()..color = on.withValues(alpha: on.a * t));
      // 圆心从满圆收到 r6：选中时像实心圆"挖"出中心
      canvas.drawCircle(c, _q.radioDot + (_q.radioOuter - _q.radioDot) * (1 - t), Paint()..color = dot.withValues(alpha: dot.a * t));
    }
  }

  @override
  bool shouldRepaint(_RadioPainter o) => o.t != t || o.on != on || o.off != off || o.dot != dot;
}

/// 对话框里的单选 / 多选行（coui_select_dialog_singlechoice / multichoice）：标题 16sp medium + 可选摘要 14sp，行尾单选圆或复选框，
/// 左右 24dp、最小高 48dp；整行是一个可选节点，按压只叠蒙层。放在 [showCoDialog] 的 content 里用，或直接用 [showCoChoiceDialog]。
class CoChoiceItem extends StatelessWidget {
  const CoChoiceItem({super.key, required this.title, required this.selected, required this.onTap, this.summary, this.multiple = false, this.enabled = true});

  final String title;
  final String? summary;
  final bool selected, multiple, enabled;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return Semantics(
      checked: selected,
      inMutuallyExclusiveGroup: !multiple,
      enabled: enabled,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: enabled ? onTap : null,
        child: CoPressMask(
          shape: const RoundedRectangleBorder(),
          child: ConstrainedBox(
            constraints: BoxConstraints(minHeight: _q.itemMinHeight),
            child: Padding(
              padding: EdgeInsets.symmetric(horizontal: _q.paddingH),
              child: Row(children: [
                Expanded(
                  child: Padding(
                    padding: EdgeInsets.symmetric(vertical: _q.paddingV),
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
                      Text(title, maxLines: 2, overflow: TextOverflow.ellipsis, style: _q.title.toTextStyle(color: (enabled ? c.label1 : c.label3).of(dark))),
                      if (summary != null)
                        Padding(padding: EdgeInsets.only(top: _q.summaryTop), child: Text(summary!, style: _q.summary.toTextStyle(color: (enabled ? c.label2 : c.label3).of(dark)))),
                    ]),
                  ),
                ),
                SizedBox(width: _q.textGap),
                ExcludeSemantics(
                  child: IgnorePointer(
                    child: multiple ? CoCheckBox.checked(checked: selected, onChanged: null, enabled: enabled) : CoRadio(selected: selected, enabled: enabled),
                  ),
                ),
              ]),
            ),
          ),
        ),
      ),
    );
  }
}

/// 选项。[summary] 是第二行说明。
class CoChoice {
  const CoChoice(this.title, {this.summary, this.enabled = true});

  final String title;
  final String? summary;
  final bool enabled;
}

/// 单选 / 多选对话框（setSingleChoiceItems / setMultiChoiceItems）。返回选中的下标集合，取消返回 null。
/// 单选且不给 [confirmText] 时点一项即关闭并返回（COUI 单选列表的默认行为）；多选时点一项切换勾选，按 [confirmText] 返回。
Future<Set<int>?> showCoChoiceDialog(
  BuildContext context, {
  required List<CoChoice> choices,
  Set<int> selected = const {},
  bool multiple = false,
  String? title,
  String? message,
  String? confirmText,
  String? cancelText,
  CoDialogPlacement placement = CoDialogPlacement.bottom,
}) async {
  final value = ValueNotifier<Set<int>>({...selected});
  Set<int>? result;
  final needConfirm = multiple || confirmText != null;
  final popped = await showCoDialog<Set<int>>(
    context,
    title: title,
    message: message,
    placement: placement,
    content: ConstrainedBox(
      constraints: BoxConstraints(maxHeight: _q.listMaxHeight),
      child: ValueListenableBuilder<Set<int>>(
        valueListenable: value,
        builder: (context, sel, _) => SingleChildScrollView(
          // 没有按钮栏时列表直接到卡片底，留出按钮栏的底边距
          padding: EdgeInsets.only(bottom: needConfirm || cancelText != null ? 0 : CoTokens.dialog.buttonBarBottom),
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            for (var i = 0; i < choices.length; i++)
              CoChoiceItem(
                title: choices[i].title,
                summary: choices[i].summary,
                enabled: choices[i].enabled,
                multiple: multiple,
                selected: sel.contains(i),
                onTap: () {
                  if (multiple) {
                    value.value = sel.contains(i) ? ({...sel}..remove(i)) : {...sel, i};
                  } else {
                    value.value = {i};
                    if (!needConfirm) Navigator.of(context).pop({i});
                  }
                },
              ),
          ]),
        ),
      ),
    ),
    buttons: [
      if (cancelText != null) CoDialogButton(cancelText),
      if (needConfirm) CoDialogButton(confirmText ?? '确定', role: CoDialogButtonRole.recommended, onPressed: () => result = value.value),
    ],
  );
  value.dispose();
  return popped ?? result;
}
