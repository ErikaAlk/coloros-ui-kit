import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import '../focus.dart';
import '../material_surface.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'top_bar.dart';

final _s = CoTokens.searchBar;

/// 搜索栏的焦散外阴影（COUISearchBar.updateDropShadow，与顶栏按钮同款：焦散 level2 + 外阴影等级 6）。
/// COUI 默认 [always]；系统设置的搜索页都调用 setNoShadowInNormalState(true)，即 [editOnly]（17.0.1.202 浅色真机截图确认）。
enum CoSearchBarShadow {
  /// 常态和编辑态都有阴影（COUI 默认）。
  always,

  /// 常态没有；进入编辑态时进度过 0.8 后渐显，到 1 时完整（系统设置的做法）。
  editOnly,

  /// 不画阴影。
  none,
}

/// 编辑进度 → 阴影强度。[CoSearchBarShadow.editOnly] 同 COUISearchBar.remapShadowProgress：≤ 0.8 为 0，之后线性到 1。
double coSearchShadowFraction(CoSearchBarShadow mode, double progress) => switch (mode) {
      CoSearchBarShadow.always => 1,
      CoSearchBarShadow.none => 0,
      CoSearchBarShadow.editOnly => ((progress.clamp(0.0, 1.0) - 0.8) / 0.2).clamp(0.0, 1.0),
    };

/// ColorOS 17 搜索栏（COUISearchBar，spec 03 §7）。整高 52dp，40dp 材质胶囊（与顶栏按钮同一套 TOP_BAR 预设、CAPSULE_1 描边）。
///
/// 两个状态：常态是胶囊 + 右侧外部圆钮（[actions]）；点进胶囊进入编辑态，外部钮缩到 0.8 并收起，
/// 右侧“取消”功能键从 0.5 放大进来，弹簧 (0.25, 0.5)。点“取消”清空、收键盘、回常态。
/// [navigation] 是左侧返回键（40dp 圆，距胶囊 10dp），两个状态都在。
/// [shadow] 控制胶囊与按钮的焦散外阴影，默认同系统设置：常态没有，进入编辑态时渐显。
///
/// 编辑中按系统返回要退出编辑：用 `GlobalKey<CoSearchBarState>` 调 [CoSearchBarState.cancel]，
/// 或者在 PopScope 里判断 [onEditingChange] 报告的状态。
class CoSearchBar extends StatefulWidget {
  const CoSearchBar({
    super.key,
    required this.controller,
    this.hint = '搜索',
    this.cancelText = '取消',
    this.onChanged,
    this.onSearch,
    this.onEditingChange,
    this.navigation,
    this.actions = const [],
    this.enabled = true,
    this.shadow = CoSearchBarShadow.editOnly,
  });

  final CoSearchBarShadow shadow;

  final TextEditingController controller;
  final String hint;
  final String cancelText;
  final ValueChanged<String>? onChanged;
  final ValueChanged<String>? onSearch;
  final ValueChanged<bool>? onEditingChange;
  final CoBarAction? navigation;
  final List<CoBarAction> actions;
  final bool enabled;

  @override
  State<CoSearchBar> createState() => CoSearchBarState();
}

class CoSearchBarState extends State<CoSearchBar> with SingleTickerProviderStateMixin {
  late final _focus = FocusNode(canRequestFocus: widget.enabled);
  // 阴影淡入时材质会换外层组件，保留同一个 EditableTextState 和输入法连接。
  final _editorKey = GlobalKey<EditableTextState>();
  final _outside = CoTapOutside();
  late final _springs = CoSprings(this);
  late final _p = _springs.add(0);
  bool _editing = false;

  /// 当前是否在编辑态。
  bool get editing => _editing;

  @override
  void initState() {
    super.initState();
    _focus.addListener(() => _setEditing(_focus.hasFocus));
    widget.controller.addListener(_onText);
  }

  @override
  void didUpdateWidget(CoSearchBar oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.enabled != widget.enabled) {
      _focus.canRequestFocus = widget.enabled;
    }
    if (oldWidget.controller != widget.controller) {
      oldWidget.controller.removeListener(_onText);
      widget.controller.addListener(_onText);
    }
  }

  void _onText() => setState(() {});

  void _setEditing(bool v) {
    if (_editing == v) return;
    setState(() => _editing = v);
    _p.animateTo(v ? 1 : 0, v ? _s.toEdit : _s.toNormal);
    widget.onEditingChange?.call(v);
  }

  /// 退出编辑：清空输入、收键盘、回到常态。
  void cancel() {
    widget.controller.clear();
    widget.onChanged?.call('');
    _focus.unfocus();
    _setEditing(false);
  }

  @override
  void dispose() {
    widget.controller.removeListener(_onText);
    _focus.dispose();
    _springs.dispose();
    super.dispose();
  }

  /// 按进度 [f]（0 收起、1 展开）缩放、淡入，占位宽度按同一进度收放；弹簧回冲时宽度可以略超，透明度截在 [0, 1]。
  /// [blurFromPx] > 0 时入场过程中模糊半径（物理像素）从它降到 0（取消键，COUISearchBar.updateBlurWithAnimationProgress）。
  Widget _collapse(double f, double scaleFrom, Widget child, {double blurFromPx = 0, double outerWidth = 0}) {
    final r = blurFromPx * (1 - f.clamp(0.0, 1.0));
    Widget c = Transform.scale(scale: scaleFrom + (1 - scaleFrom) * f.clamp(0.0, 1.2), child: child);
    if (r > 0.5 && f > 0) {
      final sigma = (r * 0.57735 + 0.5) / MediaQuery.devicePixelRatioOf(context);
      c = ImageFiltered(imageFilter: ui.ImageFilter.blur(sigmaX: sigma, sigmaY: sigma, tileMode: TileMode.decal), child: c);
    }
    return _CollapseWidth(fraction: f, outerWidth: outerWidth, child: Opacity(opacity: f.clamp(0.0, 1.0), child: c));
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final e = widget.enabled;
    final textColor = (e ? c.label1 : c.label3).of(dark), hintColor = (e ? c.label2 : c.label3).of(dark);
    final accent = CoThemeColor.of(context).primary.of(dark);
    final text = widget.controller.text;
    Widget capsuleWith(double sf) => GestureDetector(
      onTap: e ? _focus.requestFocus : null,
      behavior: HitTestBehavior.opaque,
      child: CoMaterialSurface(
        preset: CoMaterialPreset.topBarCapsule,
        shadowFraction: sf,
        fallbackColor: (dark ? c.fillSolid : c.bar).of(dark),
        shape: coCapsuleShape,
        child: Container(
          height: _s.capsuleHeight,
          padding: EdgeInsetsDirectional.only(start: _s.iconStartGap, end: _s.endGap),
          child: Row(children: [
            SizedBox.square(dimension: _s.iconArea, child: Center(child: CoSearchIcon(hintColor))),
            Expanded(
              child: Stack(alignment: Alignment.centerLeft, children: [
                if (text.isEmpty) IgnorePointer(child: Text(widget.hint, maxLines: 1, style: TextStyle(fontSize: _s.textSize, color: hintColor))),
                EditableText(
                  key: _editorKey,
                  groupId: _focus,
                  controller: widget.controller,
                  focusNode: _focus,
                  readOnly: !e,
                  maxLines: 1,
                  textInputAction: TextInputAction.search,
                  onChanged: widget.onChanged,
                  onSubmitted: widget.onSearch,
                  style: TextStyle(fontSize: _s.textSize, color: textColor),
                  cursorColor: accent,
                  backgroundCursorColor: c.label3.of(dark),
                  selectionColor: accent.withValues(alpha: 0.3),
                  onTapOutside: _outside.down,
                  onTapUpOutside: (e) => _outside.up(e, _focus),
                ),
              ]),
            ),
            if (text.isNotEmpty && e)
              Semantics(
                button: true,
                label: '清除',
                child: GestureDetector(
                  onTap: () {
                    widget.controller.clear();
                    widget.onChanged?.call('');
                  },
                  child: Padding(
                    padding: EdgeInsets.symmetric(horizontal: CoTokens.input.clearGap),
                    child: CustomPaint(size: Size.square(CoTokens.input.clearSize), painter: _ClearPainter(c.label2.of(dark))),
                  ),
                ),
              ),
          ]),
        ),
      ),
    );
    return SizedBox(
      height: _s.height,
      child: Padding(
        padding: EdgeInsets.symmetric(horizontal: _s.paddingH),
        // 返回键、胶囊、外部钮互不重叠，背景在它们之前画好：共用一次背景快照
        child: BackdropGroup(
          child: AnimatedBuilder(
            animation: _springs,
            builder: (context, _) {
              final p = _p.value;
              final sf = coSearchShadowFraction(widget.shadow, p);
              return Row(children: [
                if (widget.navigation != null) ...[CoBarButton(widget.navigation!, shadowFraction: sf), SizedBox(width: _s.buttonGap)],
                Expanded(child: TextFieldTapRegion(groupId: _focus, child: capsuleWith(sf))),
                if (widget.actions.isNotEmpty)
                  _collapse(1 - p, _s.outerScaleEdit, Row(mainAxisSize: MainAxisSize.min, children: [
                    for (final a in widget.actions) ...[SizedBox(width: _s.buttonGap), CoBarButton(a, shadowFraction: sf)],
                  ])),
                // “取消”功能键：顶栏材质胶囊（SearchBarFunctionButton），从 0.5 放大进来
                _collapse(
                  p,
                  _s.functionScaleFrom,
                  ConstrainedBox(
                    constraints: BoxConstraints(maxWidth: _s.functionMaxWidth + _s.buttonGap),
                    child: Padding(
                      padding: EdgeInsets.only(left: _s.buttonGap),
                      child: CoBarButton(
                        // 不判断编辑态：点“取消”会先触发输入框的点外部失焦；收起后宽度为 0，点不到
                        CoBarAction(semanticLabel: widget.cancelText, text: widget.cancelText, onTap: cancel),
                        textStyle: TextStyle(fontSize: _s.functionTextSize, fontWeight: FontWeight.w500,
                            fontVariations: [FontVariation('wght', _s.functionTextWeight.toDouble())]),
                        textPaddingH: _s.functionPaddingH,
                        shadowFraction: sf,
                      ),
                    ),
                  ),
                  blurFromPx: _s.functionBlurFrom,
                  // 外部圆钮组的自然宽度：越过 1 时“取消”扣掉这部分，尾部总宽保持线性（同 COUI 按 max/min 宽度插值胶囊）
                  outerWidth: widget.actions.length * (_s.buttonGap + _s.buttonSize),
                ),
              ]);
            },
          ),
        ),
      ),
    );
  }
}

/// “取消”槽的宽度比例：p ≤ 1 时就是 p；越过 1 时扣掉外部圆钮组（宽 [outer]）已收到 0 后多出的那份，保持尾部总宽线性。
@visibleForTesting
double coTrailingFraction(double p, double outer, double cancel) =>
    p <= 1 || outer <= 0 || cancel <= 0 ? p : math.max(0, p - (p - 1) * outer / cancel);

/// 按子组件自然宽度的比例占位（左对齐、不裁剪）。宽度比例由 [coTrailingFraction] 给出。
class _CollapseWidth extends SingleChildRenderObjectWidget {
  const _CollapseWidth({required this.fraction, required this.outerWidth, super.child});

  final double fraction;
  final double outerWidth;

  @override
  _RenderCollapseWidth createRenderObject(BuildContext context) => _RenderCollapseWidth(fraction, outerWidth);

  @override
  void updateRenderObject(BuildContext context, _RenderCollapseWidth r) => r
    ..fraction = fraction
    ..outerWidth = outerWidth;
}

class _RenderCollapseWidth extends RenderShiftedBox {
  _RenderCollapseWidth(this._fraction, this._outerWidth) : super(null);

  double _fraction, _outerWidth;
  set fraction(double v) {
    if (v == _fraction) return;
    _fraction = v;
    markNeedsLayout();
  }

  set outerWidth(double v) {
    if (v == _outerWidth) return;
    _outerWidth = v;
    markNeedsLayout();
  }

  @override
  void performLayout() {
    final c = child;
    if (c == null) {
      size = constraints.smallest;
      return;
    }
    c.layout(BoxConstraints(maxHeight: constraints.maxHeight), parentUsesSize: true);
    final f = coTrailingFraction(_fraction, _outerWidth, c.size.width);
    size = constraints.constrain(Size(c.size.width * math.max(0, f), c.size.height));
    (c.parentData! as BoxParentData).offset = Offset(0, (size.height - c.size.height) / 2);
  }
}

/// 搜索图标（24dp 放大镜，线宽 1.8dp）：按常见形状自绘，不含 OPPO 图标资源。
class CoSearchIcon extends StatelessWidget {
  const CoSearchIcon(this.tint, {super.key});

  final Color tint;

  @override
  Widget build(BuildContext context) => CustomPaint(size: Size.square(_s.iconSize), painter: _SearchPainter(tint));
}

class _SearchPainter extends CustomPainter {
  _SearchPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24;
    final p = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.8
      ..strokeCap = StrokeCap.round;
    canvas.drawCircle(Offset(10.5 * u, 10.5 * u), 6.5 * u, p);
    canvas.drawLine(Offset(15.4 * u, 15.4 * u), Offset(19.5 * u, 19.5 * u), p);
  }

  @override
  bool shouldRepaint(_SearchPainter o) => o.color != color;
}

/// 清除键：圆底上一个 ×（同 CoTextField）。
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
