import 'package:flutter/widgets.dart';

import 'runtime.dart';
import 'scroll.dart';
import 'tokens.g.dart';

/// 应用主题色（spec 01 §1.3）：COUI 会被主题替换的那一族颜色。每个应用自己定，默认 COUI 蓝。
/// 可以用现成的 COUI 主题（[blue]、[orange]），也可以自己构造，按 COUI 的比例派生：容器 15%（暗 25%）、禁用 30%、焦点 12%（暗 20%）、焦点描边取 primaryText 的 40%。
/// 组件的主题色一律从 [CoThemeColor.of] 取。[onPrimary] 是主色底上的文字和图标，默认白。启用增强可读性后，部分内置主题改用 90% 黑（spec 01 §1.5）。
/// 怎么用（每屏只点一处）见全局 DESIGN.md 第 4 章。
@immutable
class CoThemeColor {
  const CoThemeColor({
    required this.primary,
    required this.primaryText,
    required this.primaryContainer,
    required this.primaryDisabled,
    required this.focus,
    required this.focusOutline,
    this.onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF)),
  });

  final Themed<Color> primary, primaryText, primaryContainer, primaryDisabled, focus, focusOutline, onPrimary;

  static final blue = CoThemeColor(
    primary: CoTokens.color.primary,
    primaryText: CoTokens.color.primaryText,
    primaryContainer: CoTokens.color.primaryContainer,
    primaryDisabled: CoTokens.color.primaryDisabled,
    focus: CoTokens.color.focus,
    focusOutline: CoTokens.color.focusOutline,
  );

  /// Theme.COUI.Orange：笔记、指南针、计算器、水平仪。
  static final orange = CoThemeColor(
    primary: CoTokens.themeColor.orange.primary,
    primaryText: CoTokens.themeColor.orange.primaryText,
    primaryContainer: CoTokens.themeColor.orange.primaryContainer,
    primaryDisabled: CoTokens.themeColor.orange.primaryDisabled,
    focus: CoTokens.themeColor.orange.focus,
    focusOutline: CoTokens.themeColor.orange.focusOutline,
    onPrimary: CoTokens.themeColor.orange.onPrimary,
  );

  /// COUIOverlay.Theme.Single，顺序与 coui_theme_arrays_single 一致。
  static final singleFirst = (() { final c = CoTokens.themeColor.singleFirst; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleSecond = (() { final c = CoTokens.themeColor.singleSecond; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleThird = (() { final c = CoTokens.themeColor.singleThird; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleFourth = (() { final c = CoTokens.themeColor.singleFourth; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleFifth = (() { final c = CoTokens.themeColor.singleFifth; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleSixth = (() { final c = CoTokens.themeColor.singleSixth; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleSeventh = (() { final c = CoTokens.themeColor.singleSeventh; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleEighth = (() { final c = CoTokens.themeColor.singleEighth; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleNinth = (() { final c = CoTokens.themeColor.singleNinth; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();
  static final singleTenth = (() { final c = CoTokens.themeColor.singleTenth; return CoThemeColor(primary: c.primary, primaryText: c.primaryText,
    primaryContainer: c.primaryContainer, primaryDisabled: c.primaryDisabled, focus: c.focus, focusOutline: c.focusOutline, onPrimary: c.onPrimary); })();

  static final List<CoThemeColor> singles = List.unmodifiable([
    singleFirst, singleSecond, singleThird, singleFourth, singleFifth, singleSixth, singleSeventh, singleEighth, singleNinth, singleTenth,
  ]);

  CoThemeColor _withText(Themed<Color> text, {Themed<Color>? ink}) => CoThemeColor(
    primary: primary, primaryText: text, primaryContainer: primaryContainer, primaryDisabled: primaryDisabled,
    focus: focus, focusOutline: focusOutline, onPrimary: ink ?? onPrimary,
  );

  static final _text = CoTokens.readability.primaryText;
  static final _ink = CoTokens.readability.onPrimary;
  static final _readable = {
    orange: orange._withText(_text.orange, ink: _ink),
    singleFirst: singleFirst._withText(_text.singleFirst, ink: _ink),
    singleSecond: singleSecond._withText(_text.singleSecond, ink: _ink),
    singleThird: singleThird._withText(_text.singleThird, ink: _ink),
    singleFourth: singleFourth._withText(_text.singleFourth, ink: _ink),
    singleFifth: singleFifth._withText(_text.singleFifth),
    singleSixth: singleSixth._withText(_text.singleSixth),
    singleNinth: singleNinth._withText(_text.singleNinth),
    singleTenth: singleTenth._withText(_text.singleTenth, ink: _ink),
  };

  /// 当前应用的主题色。
  static CoThemeColor of(BuildContext context) {
    final theme = context.dependOnInheritedWidgetOfExactType<CoTheme>();
    final color = theme?.themeColor ?? blue;
    return theme?.enhancedReadability == true ? _readable[color] ?? color : color;
  }
}

/// 应用根部包一层：提供亮暗和主题色。深色背景用 #000000（Theme.COUI.Dark 的做法）。
class CoTheme extends InheritedWidget {
  const CoTheme({super.key, required this.dark, this.themeColor, this.enhancedReadability = false, required super.child});

  /// 跟随系统亮暗，并把滚动行为换成 COUI 回弹（[CoScrollBehavior]）。
  static Widget system({Key? key, CoThemeColor? themeColor, bool enhancedReadability = false, required Widget child}) => Builder(
        builder: (context) => CoTheme(
          key: key,
          dark: MediaQuery.platformBrightnessOf(context) == Brightness.dark,
          themeColor: themeColor,
          enhancedReadability: enhancedReadability,
          child: ScrollConfiguration(behavior: const CoScrollBehavior(), child: child),
        ),
      );

  final bool dark;
  final bool enhancedReadability;

  static bool enhancedReadabilityOf(BuildContext context) => context.dependOnInheritedWidgetOfExactType<CoTheme>()?.enhancedReadability ?? false;

  /// 应用主题色，不传为 COUI 蓝（[CoThemeColor.blue]）。
  final CoThemeColor? themeColor;

  static bool darkOf(BuildContext context) => context.dependOnInheritedWidgetOfExactType<CoTheme>()?.dark ?? false;

  @override
  bool updateShouldNotify(CoTheme oldWidget) => oldWidget.dark != dark || oldWidget.themeColor != themeColor || oldWidget.enhancedReadability != enhancedReadability;
}

extension ThemedResolve<T> on Themed<T> {
  /// 按当前 [CoTheme] 取亮或暗的值。
  T resolve(BuildContext context) => of(CoTheme.darkOf(context));
}

extension CoTypeStyleText on CoTypeStyle {
  /// 转成 TextStyle。550 这类中间字重用可变字体轴 wght 精确表达（ColorOS 的 OPPO Sans 是可变字体）。
  TextStyle toTextStyle({Color? color}) => TextStyle(
        fontSize: size,
        height: lineHeight / size,
        fontWeight: fontWeight,
        fontVariations: [FontVariation('wght', weight.toDouble())],
        color: color,
      );
}
